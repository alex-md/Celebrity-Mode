package com.celebritymode.movement;

import com.celebritymode.fan.*;
import com.celebritymode.util.OrientationUtil;

import net.runelite.api.*;
import net.runelite.api.coords.*;

import java.util.*;

import javax.inject.*;

@Singleton
public final class FanMovementController {
    private static final int MAX_ASTAR_NODES = 240;
    private static final int CARDINAL_COST = 10;
    private static final int DIAGONAL_COST = 14;
    private static final double CORNER_ROUNDING_WEIGHT = 0.30;

    private final CollisionService collision;
    private final FanAnimations animations;
    private final Map<FanEntity, MotionState> motionStates = new WeakHashMap<>();

    @Inject
    public FanMovementController(CollisionService collision, FanAnimations animations) {
        this.collision = collision;
        this.animations = animations;
    }

    public void plan(
            FanEntity fan,
            WorldPoint target,
            MovementTrail trail,
            boolean playerRunning,
            WorldView view,
            int cycle) {
        plan(fan, target, trail, playerRunning, view, cycle, false);
    }

    public void plan(
            FanEntity fan,
            WorldPoint target,
            MovementTrail trail,
            boolean playerRunning,
            WorldView view,
            int cycle,
            boolean stoppedCrowd) {
        render(fan, view, cycle, true);
        fan.target = target;
        fan.socialMovement = stoppedCrowd;

        MotionState motion = motionState(fan);

        // Logical position is already the end of the active segment. Finish rendering it
        // before routing from that tile, even when GameTick arrives a little early.
        if (fan.movementPath != null || cycle < fan.nextMovementCycle) return;

        if (target == null || fan.position == null) {
            motion.resetReaction();
            motion.recoverEnergy(0.08);
            if (fan.state != FanState.REACTION) animations.setState(fan, FanState.IDLE);
            return;
        }
        if (fan.position.getPlane() != target.getPlane()) {
            fan.stalledTicks++;
            fan.movementPath = null;
            motion.resetReaction();
            if (fan.state != FanState.REACTION) animations.setState(fan, FanState.IDLE);
            return;
        }
        if (fan.position.equals(target)) {
            fan.catchingUp = false;
            fan.movementPath = null;
            fan.stalledTicks = 0;
            motion.resetReaction();
            motion.walkCooldown = Math.max(0, motion.walkCooldown - 1);
            motion.recoverEnergy(0.10);
            if (fan.state != FanState.REACTION) animations.setState(fan, FanState.IDLE);
            return;
        }

        int distanceToTarget = fan.position.distanceTo(target);

        // Subtle human click-reaction ripple when waking from a standstill.
        // Mid-stride fans never pause, and distant fans bypass the hold to avoid lagging behind.
        boolean startingFromIdle = fan.state == FanState.IDLE;
        if (startingFromIdle && distanceToTarget <= 6) {
            if (!motion.reactionArmed) {
                int delay = computeReactionDelayCycles(fan, stoppedCrowd, playerRunning);
                if (delay > 0) {
                    motion.reactionArmed = true;
                    motion.reactionHoldUntilCycle = cycle + delay;
                    fan.nextMovementCycle = motion.reactionHoldUntilCycle;
                    return;
                }
            } else if (cycle < motion.reactionHoldUntilCycle) {
                return;
            }
        }
        // Keep an acknowledged reaction while retrying a blocked route.
        // Otherwise every GameTick re-arms the delay and the fan never retries.

        WorldPoint waypoint = selectWaypoint(fan, target, trail, playerRunning, stoppedCrowd, distanceToTarget);

        // Core followers use player breadcrumbs around bends/walls, but naturally cut open corners.
        List<WorldPoint> route = null;
        if (!stoppedCrowd) {
            List<WorldPoint> crumbs = breadcrumbSteps(fan.position, target, trail);
            if (crumbs != null && !shouldCutCorner(fan.position, target, crumbs, distanceToTarget)) {
                route = crumbs;
            }
        }

        if (route == null) {
            boolean cachedInvalid = !waypoint.equals(fan.routeGoal)
                    || fan.routeSteps == null
                    || fan.routeSteps.isEmpty()
                    || !collision.canStep(fan.position, fan.routeSteps.get(0))
                    || (fan.routeSteps.size() > 1
                            && !collision.canStep(fan.routeSteps.get(0), fan.routeSteps.get(1)));
            if (cachedInvalid) {
                fan.routeGoal = waypoint;
                fan.routeSteps = route(fan.position, waypoint, motion.lateralBypassBias);
            }
            route = fan.routeSteps;
        } else {
            fan.routeGoal = null;
            fan.routeSteps = Collections.emptyList();
        }

        if (route == null || route.isEmpty()) {
            fan.stalledTicks++;
            fan.movementPath = null;
            // Flip obstacle bypass bias when blocked so the next attempt tries the other side.
            motion.lateralBypassBias = -motion.lateralBypassBias;
            motion.recoverEnergy(0.05);
            if (fan.state != FanState.REACTION) animations.setState(fan, FanState.IDLE);
            return;
        }

        fan.stalledTicks = 0;
        motion.resetReaction();

        boolean run = decideGait(fan, motion, target, trail, playerRunning, stoppedCrowd, distanceToTarget);
        int steps = Math.min(run ? 2 : 1, route.size());
        LocalPoint[] path = new LocalPoint[steps + 1];
        path[0] = fan.renderLocation;
        for (int i = 0; i < steps; i++) {
            path[i + 1] = LocalPoint.fromWorld(view, route.get(i));
            if (path[i + 1] == null) {
                fan.stalledTicks = 21;
                return;
            }
            path[i + 1] = path[i + 1].plus(fan.tileJitterX, fan.tileJitterY);
        }
        if (path[0] == null) {
            fan.stalledTicks = 21;
            return;
        }

        WorldPoint end = route.get(steps - 1);
        boolean willStopAtEnd = end.equals(target);

        motion.easeIn = startingFromIdle;
        motion.easeOut = willStopAtEnd;
        if (run && steps > 1) {
            motion.drainEnergy(0.045);
        } else {
            motion.recoverEnergy(0.06);
            if (motion.walkCooldown > 0) motion.walkCooldown--;
        }

        fan.movementPath = path;
        fan.movementStartCycle = cycle;
        fan.lastRenderCycle = cycle;
        fan.targetOrientation =
                OrientationUtil.facing(
                        route.get(0).getX() - fan.position.getX(),
                        route.get(0).getY() - fan.position.getY());
        fan.position = end;
        if (route == fan.routeSteps) {
            fan.routeSteps = steps < route.size()
                    ? new ArrayList<>(route.subList(steps, route.size()))
                    : Collections.emptyList();
        }
        animations.setState(fan, run && steps > 1 ? FanState.RUNNING : FanState.WALKING);
    }

    private WorldPoint selectWaypoint(
            FanEntity fan,
            WorldPoint target,
            MovementTrail trail,
            boolean playerRunning,
            boolean stoppedCrowd,
            int distanceToTarget) {
        if (stoppedCrowd || distanceToTarget <= 3 || trail == null || trail.size() <= 1) {
            return target;
        }
        // If there is a clean, short direct line across open ground, cut the corner directly.
        if (distanceToTarget <= 6 && hasClearStepLine(fan.position, target)) {
            return target;
        }

        WorldPoint latest = trail.getLatest();
        if (latest == null || latest.getPlane() != fan.position.getPlane()) {
            return target;
        }

        int closest = -1;
        int bestDistance = Integer.MAX_VALUE;
        for (int i = 0; i < trail.size(); i++) {
            WorldPoint point = trail.getDelayedPoint(i);
            if (point == null || point.getPlane() != fan.position.getPlane()) continue;
            int d = point.distanceTo(fan.position);
            // Prefer a trail point that does not require crossing a wall to reach.
            int effective = (d <= 4 && !hasClearStepLine(fan.position, point)) ? d + 4 : d;
            if (effective < bestDistance) {
                bestDistance = effective;
                closest = i;
            }
        }
        if (closest <= 0) return target;

        WorldPoint near = trail.getDelayedPoint(closest);
        if (near == null
                || near.equals(target)
                || near.distanceTo(target) <= 1
                || target.distanceTo(latest) >= near.distanceTo(latest)) {
            return target;
        }

        int rawDistance = near.distanceTo(fan.position);
        if (rawDistance <= 2) {
            int lookahead = (playerRunning || distanceToTarget >= 5) ? 3 : (distanceToTarget >= 4 ? 2 : 1);
            WorldPoint ahead = trail.getDelayedPoint(Math.max(0, closest - lookahead));
            return ahead != null ? ahead : near;
        }
        return near;
    }

    private boolean shouldCutCorner(
            WorldPoint start, WorldPoint target, List<WorldPoint> crumbs, int distanceToTarget) {
        if (distanceToTarget > 5 || crumbs.isEmpty()) return false;
        WorldPoint firstCrumb = crumbs.get(0);
        // Only cut corners when the breadcrumb visibly bends away from the direct chord
        // and the direct chord is completely unobstructed.
        int directDx = Integer.signum(target.getX() - start.getX());
        int directDy = Integer.signum(target.getY() - start.getY());
        int crumbDx = Integer.signum(firstCrumb.getX() - start.getX());
        int crumbDy = Integer.signum(firstCrumb.getY() - start.getY());
        if (directDx == crumbDx && directDy == crumbDy) return false;
        return hasClearStepLine(start, target);
    }

    private boolean decideGait(
            FanEntity fan,
            MotionState motion,
            WorldPoint target,
            MovementTrail trail,
            boolean playerRunning,
            boolean stoppedCrowd,
            int distanceToTarget) {
        // Stopped crowd mingling is always a relaxed walk unless catching up from far out.
        if (stoppedCrowd) {
            fan.catchingUp = distanceToTarget >= 6;
            return fan.catchingUp;
        }

        WorldPoint latest = trail != null ? trail.getLatest() : null;
        boolean emergencyCatchUp = distanceToTarget >= 7
                || (latest != null && latest.getPlane() == fan.position.getPlane()
                        && fan.position.distanceTo(latest) >= 9);

        if (emergencyCatchUp) {
            fan.catchingUp = true;
            motion.walkCooldown = 0;
            return true;
        }

        if (motion.walkCooldown > 0) {
            fan.catchingUp = false;
            return false;
        }

        boolean calm = fan.personality == FanPersonality.QUIET
                || fan.personality == FanPersonality.SCREENSHOTTER;
        boolean eager = !calm && unit(fan.id, 7) < 0.35;

        int runThreshold;
        if (calm) {
            runThreshold = 4 + Math.floorMod(fan.id * 13, 3);
        } else if (eager) {
            runThreshold = 2 + Math.floorMod(fan.id * 13, 2);
        } else {
            runThreshold = 3 + Math.floorMod(fan.id * 13, 3);
        }
        if (playerRunning && runThreshold > 2) {
            runThreshold--;
        }

        // Low stamina causes a brief, realistic jog-to-walk breather when not far behind.
        if (fan.catchingUp && motion.runEnergy < 0.14 && !playerRunning && distanceToTarget < 6) {
            motion.walkCooldown = 2 + Math.floorMod(fan.id * 5, 3);
            fan.catchingUp = false;
            return false;
        }

        // Separate start/stop distances prevent alternating gaits around one threshold.
        int threshold = fan.catchingUp ? 2 : runThreshold;
        fan.catchingUp = distanceToTarget >= threshold;
        return fan.catchingUp;
    }

    private int computeReactionDelayCycles(FanEntity fan, boolean stoppedCrowd, boolean playerRunning) {
        boolean calm = fan.personality == FanPersonality.QUIET
                || fan.personality == FanPersonality.SCREENSHOTTER;
        boolean eager = !calm && unit(fan.id, 7) < 0.35;
        double jitter = unit(fan.id, fan.nextMovementCycle * 31 + 19);
        int base;
        if (eager && !stoppedCrowd) {
            base = (int) Math.round(jitter * 4.0);
        } else if (calm) {
            base = 3 + (int) Math.round(jitter * 8.0);
        } else {
            base = 1 + (int) Math.round(jitter * 7.0);
        }
        if (stoppedCrowd) base += 2;
        if (playerRunning && !stoppedCrowd) base = Math.max(0, base - 2);
        return Math.min(12, base);
    }

    /** Core followers traverse the actual visited tiles, including both legs of a running turn. */
    private List<WorldPoint> breadcrumbSteps(WorldPoint start, WorldPoint target, MovementTrail trail) {
        if (trail == null) return null;
        int from = -1, to = -1;
        for (int i = 0; i < trail.size(); i++) {
            WorldPoint point = trail.getDelayedPoint(i);
            if (point == null) continue;
            if (from < 0 && point.equals(start)) from = i;
            if (to < 0 && point.equals(target)) to = i;
        }
        if (to < 0 || from <= to) return null;
        List<WorldPoint> steps = new ArrayList<>(2);
        WorldPoint previous = start;
        for (int i = from - 1; i >= to && steps.size() < 2; i--) {
            WorldPoint next = trail.getDelayedPoint(i);
            if (next == null) break;
            if (!collision.canStep(previous, next)) {
                return steps.isEmpty() ? route(start, next) : steps;
            }
            steps.add(next);
            previous = next;
        }
        return steps;
    }

    /**
     * Straight segments first; bounded octile A* detours navigate around buildings, trees,
     * and corners while retaining at most 240 nearby tiles.
     */
    public List<WorldPoint> route(WorldPoint start, WorldPoint goal) {
        return route(start, goal, 0);
    }

    private List<WorldPoint> route(WorldPoint start, WorldPoint goal, int lateralBypassBias) {
        if (start == null || goal == null || start.getPlane() != goal.getPlane()
                || start.equals(goal)) {
            return Collections.emptyList();
        }

        // Fast path: take up to 2 greedy steps only when they make clean progress
        // without walking blindly into a 1-tile dead-end wall.
        List<WorldPoint> direct = new ArrayList<>(2);
        WorldPoint cursor = start;
        for (int i = 0; i < 2 && !cursor.equals(goal); i++) {
            WorldPoint next =
                    FormationPlanner.offset(
                            cursor,
                            Integer.signum(goal.getX() - cursor.getX()),
                            Integer.signum(goal.getY() - cursor.getY()));
            if (!collision.canStep(cursor, next)) break;
            direct.add(next);
            cursor = next;
        }
        if (cursor.equals(goal)) return direct;
        if (direct.size() == 2) {
            WorldPoint probe =
                    FormationPlanner.offset(
                            cursor,
                            Integer.signum(goal.getX() - cursor.getX()),
                            Integer.signum(goal.getY() - cursor.getY()));
            if (collision.canStep(cursor, probe)) return direct;
        }

        int maxRadius = Math.max(10, Math.min(16, start.distanceTo(goal) + 6));
        int goalDx = goal.getX() - start.getX();
        int goalDy = goal.getY() - start.getY();

        PriorityQueue<RouteNode> queue = new PriorityQueue<>(
                Comparator.comparingInt((RouteNode n) -> n.fScore)
                        .thenComparingInt(n -> n.heuristic));
        Map<WorldPoint, WorldPoint> parent = new HashMap<>(64);
        Map<WorldPoint, Integer> costs = new HashMap<>(64);

        int startH = octileHeuristic(start, goal);
        queue.add(new RouteNode(start, 0, startH, startH));
        parent.put(start, null);
        costs.put(start, 0);

        WorldPoint best = start;
        int bestDistScore = startH * 100;
        int explored = 0;

        while (!queue.isEmpty() && explored++ < MAX_ASTAR_NODES) {
            RouteNode node = queue.remove();
            WorldPoint p = node.point;
            Integer recorded = costs.get(p);
            if (recorded == null || node.cost != recorded) continue;

            int distScore = node.heuristic * 100 + node.cost;
            if (distScore < bestDistScore) {
                bestDistScore = distScore;
                best = p;
            }
            if (p.equals(goal)) {
                best = p;
                break;
            }

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (dx == 0 && dy == 0) continue;
                    WorldPoint next = FormationPlanner.offset(p, dx, dy);
                    if (next.distanceTo(start) > maxRadius) continue;
                    if (!parent.containsKey(next) && parent.size() >= MAX_ASTAR_NODES) continue;
                    if (!collision.canStep(p, next)) continue;

                    int stepCost = (dx != 0 && dy != 0) ? DIAGONAL_COST : CARDINAL_COST;
                    int nextCost = node.cost + stepCost;
                    Integer existing = costs.get(next);
                    if (existing != null && existing <= nextCost) continue;

                    parent.put(next, p);
                    costs.put(next, nextCost);

                    int h = octileHeuristic(next, goal);
                    // Subtle chord alignment + per-fan left/right obstacle bypass bias
                    // so crowds split naturally around trees, stalls, and fountains.
                    int cross = (next.getX() - start.getX()) * goalDy
                            - (next.getY() - start.getY()) * goalDx;
                    int biasPenalty = 0;
                    if (lateralBypassBias != 0 && cross != 0) {
                        biasPenalty = (Integer.signum(cross) == lateralBypassBias) ? 0 : 2;
                    }
                    queue.add(new RouteNode(next, nextCost, h, nextCost + h + biasPenalty));
                }
            }
        }

        if (best.equals(start)) return Collections.emptyList();
        List<WorldPoint> result = new ArrayList<>();
        for (WorldPoint p = best; p != null && !p.equals(start); p = parent.get(p)) {
            result.add(p);
        }
        Collections.reverse(result);
        return result;
    }

    private boolean hasClearStepLine(WorldPoint from, WorldPoint to) {
        if (from == null || to == null || from.getPlane() != to.getPlane()) return false;
        WorldPoint p = from;
        for (int i = 0; i < 10 && !p.equals(to); i++) {
            WorldPoint next =
                    FormationPlanner.offset(
                            p,
                            Integer.signum(to.getX() - p.getX()),
                            Integer.signum(to.getY() - p.getY()));
            if (!collision.canStep(p, next)) return false;
            p = next;
        }
        return p.equals(to);
    }

    private static int octileHeuristic(WorldPoint a, WorldPoint b) {
        int dx = Math.abs(a.getX() - b.getX());
        int dy = Math.abs(a.getY() - b.getY());
        int min = Math.min(dx, dy);
        int max = Math.max(dx, dy);
        return CARDINAL_COST * max + (DIAGONAL_COST - CARDINAL_COST) * min;
    }

    private static final class RouteNode {
        final WorldPoint point;
        final int cost;
        final int heuristic;
        final int fScore;

        RouteNode(WorldPoint point, int cost, int heuristic, int fScore) {
            this.point = point;
            this.cost = cost;
            this.heuristic = heuristic;
            this.fScore = fScore;
        }
    }

    /** Continue this person's click on client cycles, even between server updates. */
    public void advance(
            FanEntity fan,
            MovementTrail trail,
            boolean playerRunning,
            WorldView view,
            int cycle) {
        // Planning renders and continues atomically so animation frames survive segment boundaries.
        // A blocked click retries on GameTick, rather than searching on every client cycle.
        if (fan.target != null
                && fan.position != null
                && !fan.position.equals(fan.target)
                && fan.stalledTicks == 0
                && fan.state != FanState.REACTION) {
            plan(fan, fan.target, trail, playerRunning, view, cycle, fan.socialMovement);
        } else {
            render(fan, view, cycle);
        }
    }

    public void render(FanEntity fan, WorldView view, int cycle) {
        render(fan, view, cycle, false);
    }

    private void render(FanEntity fan, WorldView view, int cycle, boolean planning) {
        if (fan.object == null || fan.renderLocation == null) return;
        if (fan.lastRenderCycle < 0) fan.lastRenderCycle = cycle;
        if (cycle < fan.lastRenderCycle) return;

        MotionState motion = motionStates.get(fan);
        boolean easeIn = motion != null && motion.easeIn;
        boolean easeOut = motion != null && motion.easeOut;
        int duration = Math.max(1, fan.movementDurationCycles);

        // Replay client cycles, not paint calls. The bound covers a complete segment and
        // a half-turn after a stall, without making a long pause an unbounded loop.
        for (int step = Math.max(fan.lastRenderCycle + 1, cycle - 63); step <= cycle; step++) {
            if (fan.movementPath != null) {
                double rawProgress =
                        Math.max(0.0, Math.min(1.0, (step - fan.movementStartCycle) / (double) duration));
                int count = fan.movementPath.length - 1;
                if (rawProgress >= 1.0) {
                    LocalPoint prev = fan.movementPath[Math.max(0, count - 1)];
                    LocalPoint end = fan.movementPath[count];
                    int dx = end.getX() - prev.getX();
                    int dy = end.getY() - prev.getY();
                    if (dx != 0 || dy != 0) {
                        fan.targetOrientation = OrientationUtil.facing(dx, dy);
                    }
                    fan.renderLocation = end;
                    fan.movementPath = null;
                    if (motion != null) {
                        motion.easeIn = false;
                        motion.easeOut = false;
                    }
                } else {
                    double progress = applyEase(rawProgress, easeIn, easeOut);
                    interpolatePath(fan, view, count, progress);
                }
            }
            if (fan.state != FanState.REACTION) {
                fan.orientation = OrientationUtil.approach(fan.orientation, fan.targetOrientation);
            }
        }
        fan.lastRenderCycle = cycle;
        // Let GameTick install a continuing segment without inserting idle and restarting
        // the walk/run sequence between otherwise continuous steps.
        if (!planning
                && fan.movementPath == null
                && cycle > fan.movementStartCycle + duration
                && (fan.state == FanState.WALKING || fan.state == FanState.RUNNING)) {
            fan.state = FanState.IDLE;
        }
        animations.updatePose(fan);
        fan.object.setOrientation(fan.orientation);
        fan.object.setLocation(fan.renderLocation, view.getPlane());
    }

    private static void interpolatePath(FanEntity fan, WorldView view, int count, double progress) {
        LocalPoint[] path = fan.movementPath;
        if (count == 2) {
            LocalPoint p0 = path[0], p1 = path[1], p2 = path[2];
            long cross = (long) (p1.getX() - p0.getX()) * (p2.getY() - p1.getY())
                    - (long) (p1.getY() - p0.getY()) * (p2.getX() - p1.getX());
            if (cross != 0L) {
                double x = evalBlendedCoord(p0.getX(), p1.getX(), p2.getX(), progress);
                double y = evalBlendedCoord(p0.getY(), p1.getY(), p2.getY(), progress);
                double lookahead = Math.min(1.0, progress + 0.08);
                double nx = evalBlendedCoord(p0.getX(), p1.getX(), p2.getX(), lookahead);
                double ny = evalBlendedCoord(p0.getY(), p1.getY(), p2.getY(), lookahead);
                int fdx = (int) Math.round(nx - x);
                int fdy = (int) Math.round(ny - y);
                if (fdx != 0 || fdy != 0) {
                    fan.targetOrientation = OrientationUtil.facing(fdx, fdy);
                }
                fan.renderLocation = new LocalPoint((int) Math.round(x), (int) Math.round(y), view);
                return;
            }
        }

        double scaled = progress * count;
        int segment = Math.min(count - 1, (int) scaled);
        double fraction = scaled - segment;
        LocalPoint a = path[segment], b = path[segment + 1];
        int dx = b.getX() - a.getX();
        int dy = b.getY() - a.getY();
        if (dx != 0 || dy != 0) {
            fan.targetOrientation = OrientationUtil.facing(dx, dy);
        }
        fan.renderLocation = new LocalPoint(
                (int) Math.round(a.getX() + dx * fraction),
                (int) Math.round(a.getY() + dy * fraction),
                view);
    }

    /** Blends piecewise-linear segment travel with subtle quadratic corner rounding. */
    private static double evalBlendedCoord(int p0, int p1, int p2, double t) {
        double linear;
        if (t <= 0.5) {
            linear = p0 + (p1 - p0) * (t * 2.0);
        } else {
            linear = p1 + (p2 - p1) * ((t - 0.5) * 2.0);
        }
        double u = 1.0 - t;
        double bezier = u * u * p0 + 2.0 * u * t * p1 + t * t * p2;
        return linear * (1.0 - CORNER_ROUNDING_WEIGHT) + bezier * CORNER_ROUNDING_WEIGHT;
    }

    /**
     * Velocity-matched cubic Hermite easing:
     * cruising steps stay linear (zero hitch across tick boundaries), while starting from rest
     * and arriving to a stop accelerate/decelerate smoothly.
     */
    private static double applyEase(double t, boolean easeIn, boolean easeOut) {
        if (!easeIn && !easeOut) return t;
        double t2 = t * t;
        double t3 = t2 * t;
        if (easeIn && !easeOut) {
            return -0.6 * t3 + 1.2 * t2 + 0.4 * t;
        }
        if (!easeIn) {
            return -0.75 * t3 + 0.75 * t2 + t;
        }
        return -1.4 * t3 + 2.05 * t2 + 0.35 * t;
    }

    private MotionState motionState(FanEntity fan) {
        MotionState state = motionStates.get(fan);
        if (state == null) {
            state = new MotionState(fan.id);
            motionStates.put(fan, state);
        }
        return state;
    }

    private static double unit(int id, int salt) {
        int hash = id * 0x45d9f3b + salt * 0x119de1f3;
        hash = (hash ^ (hash >>> 16)) * 0x45d9f3b;
        hash ^= hash >>> 16;
        return (hash & 0x7fffffff) / (double) Integer.MAX_VALUE;
    }

    private static final class MotionState {
        double runEnergy;
        int reactionHoldUntilCycle = -1;
        boolean reactionArmed;
        int lateralBypassBias;
        int walkCooldown;
        boolean easeIn;
        boolean easeOut;

        MotionState(int id) {
            this.runEnergy = 0.70 + unit(id, 11) * 0.30;
            this.lateralBypassBias = (id & 1) == 0 ? 1 : -1;
        }

        void resetReaction() {
            reactionArmed = false;
            reactionHoldUntilCycle = -1;
        }

        void drainEnergy(double amount) {
            runEnergy = Math.max(0.0, runEnergy - amount);
        }

        void recoverEnergy(double amount) {
            runEnergy = Math.min(1.0, runEnergy + amount);
        }
    }
}

package com.celebritymode.movement;

import com.celebritymode.CelebrityModeConfig;
import com.celebritymode.fan.FanEntity;
import com.celebritymode.fan.FanPersonality;
import com.celebritymode.fan.FanState;

import net.runelite.api.coords.WorldPoint;

import java.util.*;

import javax.inject.*;

@Singleton
public class FormationPlanner {
    private static final double GOLDEN_ANGLE = 2.399963229728653;

    private final CelebrityModeConfig config;
    private final CollisionService collision;
    private final Map<FanEntity, FanProfile> profiles = new WeakHashMap<>();

    private int lastHeadingX = 0;
    private int lastHeadingY = -1;
    private WorldPoint lastPlayerPos;
    private int travelPhase = 0;

    @Inject
    public FormationPlanner(CelebrityModeConfig config, CollisionService collision) {
        this.config = config;
        this.collision = collision;
    }

    public void reassignSlots(List<FanEntity> fans) {
        if (fans == null || fans.isEmpty()) return;
        // Assign inner/front slots to superfans and escorts, outer/rear slots to quiet onlookers,
        // without mutating the caller's list order.
        List<FanEntity> ranked = new ArrayList<>(fans);
        ranked.sort(
                Comparator.comparingInt((FanEntity f) -> profile(f).archetype.slotPriority)
                        .thenComparingInt(f -> f.id));
        for (int i = 0; i < ranked.size(); i++) {
            ranked.get(i).formationSlot = i;
        }
    }

    public WorldPoint chooseTarget(
            FanEntity fan,
            WorldPoint player,
            int dx,
            int dy,
            MovementTrail trail,
            Set<WorldPoint> reserved) {
        return chooseTarget(fan, player, dx, dy, trail, reserved, 0);
    }

    public WorldPoint chooseTarget(
            FanEntity fan,
            WorldPoint player,
            int dx,
            int dy,
            MovementTrail trail,
            Set<WorldPoint> reserved,
            int stationaryTicks) {
        if (player == null) return fan.position;
        updateLeaderMotion(player, dx, dy, trail);

        int spread = spread();
        FanProfile prof = profile(fan);
        FormationStyle style = config.formationStyle();
        boolean train = style == FormationStyle.TRAIL;
        String styleName = style == null ? "" : style.name().toUpperCase(Locale.ROOT);

        boolean followingRoute = stationaryTicks == 0 && trail != null && trail.size() > 1;
        if (stationaryTicks > 0 && !followingRoute) {
            return chooseStoppedTarget(fan, prof, player, reserved, stationaryTicks, spread, styleName);
        }
        return chooseMovingTarget(fan, prof, player, dx, dy, trail, reserved, spread, train, styleName, followingRoute);
    }

    private WorldPoint chooseMovingTarget(
            FanEntity fan,
            FanProfile prof,
            WorldPoint player,
            int dx,
            int dy,
            MovementTrail trail,
            Set<WorldPoint> reserved,
            int spread,
            boolean train,
            String styleName,
            boolean followingRoute) {
        int fx = dx != 0 || dy != 0 ? Integer.signum(dx) : lastHeadingX;
        int fy = dx != 0 || dy != 0 ? Integer.signum(dy) : lastHeadingY;

        // If the celebrity walks back into the crowd, fans directly in the lane part to the sides
        // while fans already off to the side pause naturally to let the celebrity pass.
        if (fan.position != null && fan.position.getPlane() == player.getPlane()) {
            int relX = fan.position.getX() - player.getX();
            int relY = fan.position.getY() - player.getY();
            int forwardDot = relX * fx + relY * fy;
            int perpDot = -fy * relX + fx * relY;
            int norm = Math.max(1, Math.abs(fx) + Math.abs(fy));
            int perpDist = Math.abs(perpDot) / norm;

            if (forwardDot >= 0 && forwardDot <= 3 && perpDist <= 1 && (fx != 0 || fy != 0)) {
                WorldPoint sidestep = chooseYieldSidestep(fan, prof, player, fx, fy, perpDot, reserved);
                if (sidestep != null) {
                    reserved.add(sidestep);
                    return sidestep;
                }
            }
        }

        int baseDelay;
        if (train) {
            baseDelay = 1 + fan.trailOffset;
        } else {
            int archetypeDepth = prof.archetype.movingDepthBias;
            baseDelay = Math.max(1, 1 + fan.trailOffset / 2 + archetypeDepth);
        }

        WorldPoint anchor = trail != null ? trail.getFollowingPoint(baseDelay) : player;
        if (anchor == null) anchor = player;

        // Orient offsets along this bend of the route, not the leader's latest turn.
        WorldPoint behind = trail != null ? trail.getFollowingPoint(baseDelay + 1) : null;
        int hx = behind == null ? fx : Integer.signum(anchor.getX() - behind.getX());
        int hy = behind == null ? fy : Integer.signum(anchor.getY() - behind.getY());
        if (hx == 0 && hy == 0) {
            hx = fx;
            hy = fy;
        }

        // Probe walkable corridor width on both flanks so crowds funnel cleanly through alleys
        // and drift away from walls instead of slamming into them.
        int maxProbe = train ? 1 : spread;
        int openLeft = probeClearWidth(anchor, -hy, hx, maxProbe);
        int openRight = probeClearWidth(anchor, hy, -hx, maxProbe);
        int localWidth = openLeft + openRight;

        double desiredLateral;
        if (train) {
            boolean allowWeave = localWidth >= 2 && fan.formationSlot >= 4 && unit(fan.id, 13) >= 0.78;
            desiredLateral = allowWeave ? prof.preferredSide : 0.0;
        } else {
            // Teardrop / V-wake: tight shoulders near the celebrity, wider fan-out deeper in the crowd.
            double depthFactor = Math.min(1.0, 0.45 + baseDelay * 0.14);
            double breath = Math.sin(travelPhase * 0.22 + fan.id * 1.17) * 0.45;
            double rawLateral = prof.preferredLateral * spread * depthFactor + breath;
            if (styleName.contains("SCATTER") || styleName.contains("SWARM")) {
                rawLateral *= 1.25;
            }
            // Gently shift away from one-sided walls toward open space.
            if (openLeft == 0 && openRight > 0 && rawLateral > 0) {
                rawLateral = -Math.min(openRight, Math.abs(rawLateral));
            } else if (openRight == 0 && openLeft > 0 && rawLateral < 0) {
                rawLateral = Math.min(openLeft, Math.abs(rawLateral));
            }
            desiredLateral = Math.max(-openRight, Math.min(openLeft, rawLateral));
        }

        int lateral = (int) Math.round(desiredLateral);
        WorldPoint preferred = offset(anchor, -hy * lateral, hx * lateral);

        // If already ahead of our trailing spot and off to the side, wait briefly as the celebrity passes.
        if (fan.position != null
                && fan.position.getPlane() == player.getPlane()
                && (preferred.getX() - fan.position.getX()) * fx
                        + (preferred.getY() - fan.position.getY()) * fy < 0
                && collision.canOccupy(fan.position)
                && (!config.respectPersonalSpace() || !fan.position.equals(player))) {
            reserved.add(fan.position);
            return fan.position;
        }

        WorldPoint best = null;
        double bestScore = Double.MAX_VALUE;
        int search = (train || localWidth <= 1) ? 1 : 2;
        int widthBound = Math.max(1, train ? 1 : Math.min(spread, Math.max(openLeft, openRight) + 1));

        for (int x = -search; x <= search; x++) {
            for (int y = -search; y <= search; y++) {
                WorldPoint candidate = offset(preferred, x, y);
                if (!collision.canOccupy(candidate) || !connected(anchor, candidate)) continue;
                if (followingRoute) {
                    int aheadDot = (candidate.getX() - player.getX()) * fx
                            + (candidate.getY() - player.getY()) * fy;
                    if (aheadDot > 0) continue;
                }
                int lateralDist = Math.abs(-hy * (candidate.getX() - anchor.getX())
                        + hx * (candidate.getY() - anchor.getY()));
                if (lateralDist > widthBound * Math.max(1, Math.abs(hx) + Math.abs(hy))) continue;

                double score = x * x + y * y + unit(fan.id, x * 31 + y * 101) * 0.28;
                if (candidate.equals(fan.followTarget)) score -= 0.85;
                if (candidate.equals(player)) {
                    score += config.respectPersonalSpace() ? 10000.0 : 12.0;
                }
                if (reserved.contains(candidate)) {
                    score += config.respectPersonalSpace() ? 2.4 : 0.85;
                }
                int neighbors = countAdjacentReserved(candidate, reserved);
                score += neighbors * (prof.personalSpaceWeight * 0.25);

                if (score < bestScore) {
                    bestScore = score;
                    best = candidate;
                }
            }
        }

        if (best == null && collision.canOccupy(anchor)) best = anchor;
        if (best == null && collision.canOccupy(player)) best = player;
        if (best != null) reserved.add(best);
        return best;
    }

    private WorldPoint chooseStoppedTarget(
            FanEntity fan,
            FanProfile prof,
            WorldPoint player,
            Set<WorldPoint> reserved,
            int stationaryTicks,
            int spread,
            String styleName) {
        // Early stop deceleration: well-positioned fans settle smoothly where they stopped
        // instead of reshuffling unnecessarily.
        if (fan.position != null
                && validSettledTarget(fan.position, player)
                && collision.canOccupy(fan.position)
                && hasLineOfSight(fan.position, player)
                && !reserved.contains(fan.position)) {
            double holdChance = stationaryTicks <= 4 ? 0.55 : (prof.archetype == Archetype.QUIET ? 0.48 : 0.30);
            if (unit(fan.id, 307) < holdChance) {
                reserved.add(fan.position);
                return fan.position;
            }
        }

        double facingAngle = Math.atan2(lastHeadingY, lastHeadingX);
        double desiredAngle = computeViewingAngle(fan, prof, player, facingAngle, styleName);
        double desiredRadius = computeViewingRadius(prof, spread, styleName);

        int prefX = (int) Math.round(Math.cos(desiredAngle) * desiredRadius);
        int prefY = (int) Math.round(Math.sin(desiredAngle) * desiredRadius);
        if (prefX == 0 && prefY == 0) {
            prefX = lastHeadingX != 0 ? lastHeadingX : 1;
            prefY = lastHeadingY;
        }
        WorldPoint preferred = offset(player, prefX, prefY);

        WorldPoint best = null;
        double bestScore = Double.MAX_VALUE;
        boolean hasFanPos = fan.position != null && fan.position.getPlane() == player.getPlane();

        for (int x = -spread; x <= spread; x++) {
            for (int y = -spread; y <= spread; y++) {
                if (x * x + y * y > spread * spread) continue;
                WorldPoint candidate = offset(player, x, y);
                if (!collision.canOccupy(candidate) || !connected(player, candidate)) continue;
                if (config.respectPersonalSpace() && candidate.equals(player)) continue;

                double distToPrefSq = distSq(candidate, preferred);
                double rad = Math.hypot(x, y);
                double radialError = Math.abs(rad - desiredRadius);

                double score = distToPrefSq * 0.55 + radialError * 1.4
                        + unit(fan.id, x * 31 + y * 101) * 0.35;

                // Prefer unobstructed sightlines so fans don't stand behind walls, trees, or stalls.
                if (!hasLineOfSight(candidate, player)) {
                    score += 8.0;
                }

                // Soft front-of-celebrity amphitheater bias so fans face the celebrity naturally.
                if (rad > 0.01) {
                    double candAngle = Math.atan2(y, x);
                    double angleDiff = Math.abs(wrapAngle(candAngle - facingAngle));
                    double frontWeight = (prof.archetype == Archetype.SCREENSHOTTER
                                    || prof.archetype == Archetype.SUPERFAN)
                            ? 1.15
                            : (styleName.contains("RING") || styleName.contains("CIRCLE") ? 0.15 : 0.45);
                    score += (angleDiff / Math.PI) * frontWeight;
                }

                // Approach continuity: avoid making fans walk awkwardly across the celebrity's body.
                if (hasFanPos) {
                    int travel = candidate.distanceTo(fan.position);
                    score += travel * (stationaryTicks <= 4 ? 0.45 : 0.25);
                    if (crossesThroughPoint(fan.position, candidate, player)) {
                        score += 3.2;
                    }
                }

                // Hysteresis for already-chosen resting spots to avoid nervous fidgeting.
                if (candidate.equals(fan.position) && validSettledTarget(candidate, player)) {
                    score -= 0.75;
                } else if (candidate.equals(fan.followTarget) && validSettledTarget(candidate, player)) {
                    score -= 0.55;
                }

                // Personal space & natural crowd-density gradient.
                if (candidate.equals(player)) {
                    score += 10000.0;
                }
                if (reserved.contains(candidate)) {
                    score += config.respectPersonalSpace() ? 3.5 : 1.15;
                }
                int neighbors = countAdjacentReserved(candidate, reserved);
                score += neighbors * prof.personalSpaceWeight;

                if (score < bestScore) {
                    bestScore = score;
                    best = candidate;
                }
            }
        }

        if (best == null && collision.canOccupy(player) && !config.respectPersonalSpace()) {
            best = player;
        }
        if (best == null && fan.position != null && collision.canOccupy(fan.position)) {
            best = fan.position;
        }
        if (best == null && collision.canOccupy(player)) {
            best = player;
        }
        if (best != null) reserved.add(best);
        return best;
    }

    /** Part the crowd smoothly when the celebrity walks directly toward a fan. */
    private WorldPoint chooseYieldSidestep(
            FanEntity fan,
            FanProfile prof,
            WorldPoint player,
            int fx,
            int fy,
            int perpDot,
            Set<WorldPoint> reserved) {
        int preferredSide = perpDot != 0 ? Integer.signum(perpDot) : prof.preferredSide;
        int[] sides = {preferredSide, -preferredSide};
        for (int side : sides) {
            int sx = -fy * side;
            int sy = fx * side;
            for (int dist = 1; dist <= 2; dist++) {
                WorldPoint candidate = offset(fan.position, sx * dist, sy * dist);
                if (!candidate.equals(player)
                        && collision.canOccupy(candidate)
                        && connected(fan.position, candidate)
                        && (!config.respectPersonalSpace() || !reserved.contains(candidate))) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private double computeViewingAngle(
            FanEntity fan,
            FanProfile prof,
            WorldPoint player,
            double facingAngle,
            String styleName) {
        double spreadArc;
        if (styleName.contains("SEMICIRCLE") || styleName.contains("ARC")) {
            spreadArc = Math.PI * 0.62;
        } else if (styleName.contains("RING") || styleName.contains("CIRCLE") || styleName.contains("SURROUND")) {
            spreadArc = Math.PI;
        } else {
            switch (prof.archetype) {
                case SCREENSHOTTER:
                    spreadArc = Math.PI * 0.55;
                    break;
                case SUPERFAN:
                    spreadArc = Math.PI * 0.68;
                    break;
                case ESCORT:
                    spreadArc = Math.PI * 0.80;
                    break;
                default:
                    spreadArc = Math.PI * 0.92;
                    break;
            }
        }

        double signedUnit = (unit(fan.id, 17) - unit(fan.id, 43)); // in (-1, 1)
        double archetypeAngle = facingAngle + signedUnit * spreadArc;

        // Blend with the fan's actual approach side so fans fan out around the side they arrived from.
        if (fan.position != null
                && fan.position.getPlane() == player.getPlane()
                && !fan.position.equals(player)
                && fan.position.distanceTo(player) <= 10) {
            double approachAngle =
                    Math.atan2(fan.position.getY() - player.getY(), fan.position.getX() - player.getX());
            double delta = wrapAngle(approachAngle - archetypeAngle);
            double blend = prof.archetype == Archetype.SCREENSHOTTER ? 0.35 : 0.55;
            return archetypeAngle + delta * blend;
        }
        return archetypeAngle;
    }

    private double computeViewingRadius(FanProfile prof, int spread, String styleName) {
        double minR = 1.15;
        double maxR = Math.max(minR, spread * 0.94);
        double ratio = prof.viewingRadiusRatio;
        if (styleName.contains("RING") || styleName.contains("CIRCLE")) {
            ratio = 0.65 + (ratio - 0.5) * 0.35;
        }
        return minR + (maxR - minR) * Math.max(0.0, Math.min(1.0, ratio));
    }

    private int probeClearWidth(WorldPoint origin, int stepX, int stepY, int maxDist) {
        if (stepX == 0 && stepY == 0) return 0;
        WorldPoint cur = origin;
        int clear = 0;
        for (int i = 1; i <= maxDist; i++) {
            WorldPoint next = offset(origin, stepX * i, stepY * i);
            if (!collision.canOccupy(next) || !collision.canStep(cur, next)) break;
            clear = i;
            cur = next;
        }
        return clear;
    }

    private void updateLeaderMotion(WorldPoint player, int dx, int dy, MovementTrail trail) {
        if (dx != 0 || dy != 0) {
            lastHeadingX = Integer.signum(dx);
            lastHeadingY = Integer.signum(dy);
        } else if (trail != null && trail.size() >= 2) {
            WorldPoint latest = trail.getDelayedPoint(0);
            WorldPoint prev = trail.getDelayedPoint(1);
            if (latest != null && prev != null && latest.getPlane() == prev.getPlane()) {
                int tdx = Integer.signum(latest.getX() - prev.getX());
                int tdy = Integer.signum(latest.getY() - prev.getY());
                if (tdx != 0 || tdy != 0) {
                    lastHeadingX = tdx;
                    lastHeadingY = tdy;
                }
            }
        }
        if (lastPlayerPos == null || !lastPlayerPos.equals(player)) {
            lastPlayerPos = player;
            travelPhase++;
        }
    }

    private static double unit(int id, int salt) {
        int hash = id * 0x45d9f3b + salt * 0x119de1f3;
        hash = (hash ^ (hash >>> 16)) * 0x45d9f3b;
        hash ^= hash >>> 16;
        return (hash & 0x7fffffff) / (double) Integer.MAX_VALUE;
    }

    /** Some watch from their spot; others gradually join small social groups after a pause. */
    public boolean shouldGather(FanEntity fan, int stationaryTicks) {
        FanProfile prof = profile(fan);
        int bucket = Math.floorMod(fan.id * 37, 100);
        switch (prof.archetype) {
            case SOCIAL:
                return bucket < 85 && stationaryTicks >= 18 + Math.floorMod(fan.id * 17, 38);
            case SCREENSHOTTER:
                return bucket < 35 && stationaryTicks >= 45 + Math.floorMod(fan.id * 23, 50);
            case QUIET:
                return bucket < 30 && stationaryTicks >= 50 + Math.floorMod(fan.id * 29, 55);
            default:
                return bucket < 62 && stationaryTicks >= 25 + Math.floorMod(fan.id * 19, 50);
        }
    }

    /** Stable groups of up to four share a loose walkable patch with a sightline to the celebrity. */
    WorldPoint idleGroupCenter(FanEntity fan, WorldPoint player) {
        int group = fan.id / 4;
        int reach = spread();
        double facingAngle = Math.atan2(lastHeadingY, lastHeadingX);
        double groupAngle = facingAngle + (unit(group, 107) - unit(group, 131)) * Math.PI * 0.85;
        double groupRadius = Math.max(1.5, reach * (0.45 + unit(group, 157) * 0.45));
        int gx = (int) Math.round(Math.cos(groupAngle) * groupRadius);
        int gy = (int) Math.round(Math.sin(groupAngle) * groupRadius);
        WorldPoint raw = offset(player, gx, gy);

        if (collision.canOccupy(raw) && !raw.equals(player) && insideSocialPatch(raw, player)
                && connected(player, raw)) {
            return raw;
        }

        // Snap the clique center to the nearest valid walkable viewing spot so groups never form in walls.
        WorldPoint best = raw;
        double bestDist = Double.MAX_VALUE;
        for (int x = -reach; x <= reach; x++) {
            for (int y = -reach; y <= reach; y++) {
                if (x == 0 && y == 0) continue;
                if (x * x + y * y > reach * reach) continue;
                WorldPoint candidate = offset(player, x, y);
                if (!collision.canOccupy(candidate) || !connected(player, candidate)) continue;
                double d = distSq(candidate, raw) + (hasLineOfSight(candidate, player) ? 0.0 : 9.0);
                if (d < bestDist) {
                    bestDist = d;
                    best = candidate;
                }
            }
        }
        return best;
    }

    /** Each fan owns its destination and pause; personality drives realistic idle micro-behaviors. */
    public WorldPoint chooseIdleTarget(
            FanEntity fan, WorldPoint player, Set<WorldPoint> reserved, Random random, int tick) {
        if (fan.position == null) return null;
        if (fan.state == FanState.REACTION) return fan.position;
        if (fan.stalledTicks >= 3) {
            fan.idleTarget = null;
            fan.nextWanderTick = 0;
        }
        if (fan.idleTarget != null
                && collision.canOccupy(fan.idleTarget)
                && (validSettledTarget(fan.idleTarget, player)
                        || (fan.position.getPlane() == player.getPlane()
                                && fan.idleTarget.distanceTo(player) < fan.position.distanceTo(player)))) {
            // Finish this person's click before considering another destination.
            if (!fan.idleTarget.equals(fan.position) || tick < fan.nextWanderTick) {
                return holdIdleTarget(fan, reserved);
            }
        }

        boolean correcting = !validSettledTarget(fan.position, player);
        if (!correcting && tick < fan.nextWanderTick) {
            reserved.add(fan.position);
            return fan.position;
        }

        FanProfile prof = profile(fan);
        int pause = computeIdlePause(prof, random);
        fan.nextWanderTick = tick + pause;

        WorldPoint center = idleGroupCenter(fan, player);
        WorldPoint home = offset(
                center,
                (int) Math.round(unit(fan.id, 211) * 2 - 1),
                (int) Math.round(unit(fan.id, 239) * 2 - 1));

        // Watching is the default once comfortable. Personality adjusts how often someone shifts spots.
        int stayChanceDenom = (prof.archetype == Archetype.QUIET || prof.archetype == Archetype.SCREENSHOTTER)
                ? 5
                : (prof.archetype == Archetype.SOCIAL ? 3 : 4);
        boolean goodSpot = hasLineOfSight(fan.position, player)
                && (!config.respectPersonalSpace() || !reserved.contains(fan.position));
        if (!correcting && goodSpot && fan.position.distanceTo(home) <= 2 && random.nextInt(stayChanceDenom) != 0) {
            fan.idleTarget = fan.position;
            return holdIdleTarget(fan, reserved);
        }

        WorldPoint best = fan.position;
        double bestScore = Double.MAX_VALUE;
        int search = correcting ? 3 : 2;
        double desiredRadius = computeViewingRadius(prof, spread(), "");

        for (int x = -search; x <= search; x++) {
            for (int y = -search; y <= search; y++) {
                WorldPoint candidate = offset(fan.position, x, y);
                if (candidate.equals(fan.position) || candidate.equals(player)) continue;
                if (!insideSocialPatch(candidate, player)
                        && candidate.distanceTo(player) >= fan.position.distanceTo(player)) {
                    continue;
                }
                if (!correcting
                        && prof.archetype != Archetype.SCREENSHOTTER
                        && candidate.distanceTo(home) > Math.max(2, fan.position.distanceTo(home))) {
                    continue;
                }
                if (!collision.canOccupy(candidate) || !connected(fan.position, candidate)) continue;

                double score = candidate.distanceTo(fan.position) * 0.3 + random.nextDouble() * 1.8;

                if (prof.archetype == Archetype.SCREENSHOTTER) {
                    // Screenshotters step along a clean medium-range viewing arc for a better angle.
                    double rad = Math.hypot(
                            candidate.getX() - player.getX(), candidate.getY() - player.getY());
                    score += Math.abs(rad - desiredRadius) * 1.6;
                    if (!hasLineOfSight(candidate, player)) score += 9.0;
                    score += countAdjacentReserved(candidate, reserved) * 1.1;
                } else {
                    score += candidate.distanceTo(home) * 1.25;
                    if (!hasLineOfSight(candidate, player)) score += 5.5;
                    int neighbors = countAdjacentReserved(candidate, reserved);
                    if (prof.archetype == Archetype.SOCIAL) {
                        // Social fans like standing beside 1-2 buddies, but avoid tight mosh pits.
                        if (neighbors == 1 || neighbors == 2) {
                            score -= 0.75;
                        } else if (neighbors >= 3) {
                            score += (neighbors - 2) * 1.1;
                        }
                    } else {
                        score += neighbors * prof.personalSpaceWeight;
                    }
                }

                if (candidate.distanceTo(player) > spread()) score += 100.0;
                if (reserved.contains(candidate)) {
                    score += config.respectPersonalSpace() ? 3.2 : 1.05;
                }
                if (score < bestScore) {
                    bestScore = score;
                    best = candidate;
                }
            }
        }
        fan.idleTarget = best;
        return holdIdleTarget(fan, reserved);
    }

    private int computeIdlePause(FanProfile prof, Random random) {
        switch (prof.archetype) {
            case SCREENSHOTTER:
                return 75 + random.nextInt(90);
            case QUIET:
                return 70 + random.nextInt(85);
            case SOCIAL:
                return 30 + random.nextInt(55);
            default:
                return 38 + random.nextInt(68);
        }
    }

    private int spread() {
        return Math.max(1, Math.min(8, config.maxSpread()));
    }

    public boolean validSettledTarget(WorldPoint target, WorldPoint player) {
        return target != null
                && player != null
                && insideSocialPatch(target, player)
                && (!config.respectPersonalSpace() || !target.equals(player));
    }

    private boolean insideSocialPatch(WorldPoint target, WorldPoint player) {
        int x = target.getX() - player.getX();
        int y = target.getY() - player.getY();
        return target.getPlane() == player.getPlane() && x * x + y * y <= spread() * spread();
    }

    /** Old clicks can finish while noticing the stop; chosen viewing spots stay local. */
    public boolean validFollowingStop(FanEntity fan, WorldPoint player) {
        return fan.followTarget != null
                && player != null
                && (fan.stopTargetChosen
                        ? validSettledTarget(fan.followTarget, player)
                        : fan.followTarget.distanceTo(player) <= Math.max(spread(), 12)
                                && (!config.respectPersonalSpace() || !fan.followTarget.equals(player)));
    }

    public WorldPoint chooseDeparturePoint(FanEntity fan, WorldPoint player) {
        if (player == null) return null;
        WorldPoint origin = fan.position != null && fan.position.getPlane() == player.getPlane()
                ? fan.position
                : player;

        // Depart outward along the fan's current side relative to the celebrity so they walk away naturally.
        double outwardAngle = !origin.equals(player)
                ? Math.atan2(origin.getY() - player.getY(), origin.getX() - player.getX())
                : fan.id * GOLDEN_ANGLE;

        int outerRadius = Math.max(9, spread() + 3);
        for (int attempt = 0; attempt < 32; attempt++) {
            int sign = (attempt & 1) == 0 ? 1 : -1;
            double offsetAngle = ((attempt + 1) / 2) * 0.24 * sign;
            double angle = outwardAngle + offsetAngle;
            int radius = attempt < 20 ? outerRadius : Math.max(spread() + 2, outerRadius - 2);
            WorldPoint point = offset(
                    player,
                    (int) Math.round(Math.cos(angle) * radius),
                    (int) Math.round(Math.sin(angle) * radius));
            if (collision.canOccupy(point) && connected(origin, point)) {
                return point;
            }
        }
        // Fallback: allow departures around corners in towns/buildings via bounded reachability.
        WorldPoint reachable = findReachableRingPoint(origin, player, Math.max(6, spread() + 2), outerRadius, outwardAngle, null);
        return reachable;
    }

    private WorldPoint holdIdleTarget(FanEntity fan, Set<WorldPoint> reserved) {
        reserved.add(fan.idleTarget);
        return fan.idleTarget;
    }

    /**
     * Fans enter on the outskirts and approach on foot, rather than materializing on the player.
     */
    public WorldPoint chooseArrivalPoint(
            FanEntity fan, WorldPoint player, WorldPoint fallback, Set<WorldPoint> reserved) {
        if (player == null) return fallback;
        double baseAngle = fan.id * GOLDEN_ANGLE;
        for (int attempt = 0; attempt < 28; attempt++) {
            int radius = attempt < 16 ? (5 + (fan.id + attempt) % 3) : (4 + (fan.id + attempt) % 2);
            double heading = baseAngle + attempt * 0.42;
            WorldPoint candidate = offset(
                    player,
                    (int) Math.round(Math.cos(heading) * radius),
                    (int) Math.round(Math.sin(heading) * radius));
            if (collision.canOccupy(candidate)
                    && !reserved.contains(candidate)
                    && connected(player, candidate)) {
                reserved.add(candidate);
                return candidate;
            }
        }
        // Obstacle-aware fallback so fans can still arrive around corners in cities or interiors.
        WorldPoint reachable = findReachableRingPoint(player, player, 4, 7, baseAngle, reserved);
        if (reachable != null) {
            reserved.add(reachable);
            return reachable;
        }
        return fallback;
    }

    /** Bounded BFS fallback for locating a genuinely reachable arrival/departure tile around corners. */
    private WorldPoint findReachableRingPoint(
            WorldPoint origin,
            WorldPoint center,
            int minRadius,
            int maxRadius,
            double preferredAngle,
            Set<WorldPoint> reserved) {
        if (origin == null || center == null || origin.getPlane() != center.getPlane()) return null;
        Queue<WorldPoint> queue = new ArrayDeque<>();
        Set<WorldPoint> visited = new HashSet<>(128);
        queue.add(origin);
        visited.add(origin);

        WorldPoint best = null;
        double bestScore = Double.MAX_VALUE;
        int explored = 0;

        while (!queue.isEmpty() && explored++ < 140) {
            WorldPoint p = queue.remove();
            int distFromCenter = p.distanceTo(center);
            if (distFromCenter >= minRadius
                    && distFromCenter <= maxRadius
                    && collision.canOccupy(p)
                    && (reserved == null || !reserved.contains(p))) {
                double angle = Math.atan2(p.getY() - center.getY(), p.getX() - center.getX());
                double angleErr = Math.abs(wrapAngle(angle - preferredAngle));
                double score = angleErr * 3.0 + Math.abs(distFromCenter - (minRadius + maxRadius) * 0.5);
                if (score < bestScore) {
                    bestScore = score;
                    best = p;
                }
            }
            if (distFromCenter >= maxRadius) continue;

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (dx == 0 && dy == 0) continue;
                    WorldPoint next = offset(p, dx, dy);
                    if (visited.contains(next) || next.distanceTo(center) > maxRadius) continue;
                    if (!collision.canStep(p, next)) continue;
                    visited.add(next);
                    queue.add(next);
                }
            }
        }
        return best;
    }

    private boolean hasLineOfSight(WorldPoint from, WorldPoint to) {
        if (from == null || to == null || from.getPlane() != to.getPlane()) return false;
        WorldPoint p = from;
        for (int i = 0; i < 12 && !p.equals(to); i++) {
            WorldPoint next = offset(
                    p,
                    Integer.signum(to.getX() - p.getX()),
                    Integer.signum(to.getY() - p.getY()));
            if (!collision.canStep(p, next)) return false;
            p = next;
        }
        return p.equals(to);
    }

    private boolean connected(WorldPoint from, WorldPoint to) {
        if (from == null || to == null || from.getPlane() != to.getPlane()) return false;
        WorldPoint p = from;
        for (int i = 0; i < 16 && !p.equals(to); i++) {
            WorldPoint next = offset(
                    p,
                    Integer.signum(to.getX() - p.getX()),
                    Integer.signum(to.getY() - p.getY()));
            if (!collision.canStep(p, next)) return false;
            p = next;
        }
        return p.equals(to);
    }

    private static int countAdjacentReserved(WorldPoint point, Set<WorldPoint> reserved) {
        if (reserved == null || reserved.isEmpty()) return 0;
        int count = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) continue;
                if (reserved.contains(offset(point, dx, dy))) count++;
            }
        }
        return count;
    }

    /** True when moving straight from `from` to `to` passes directly across `through`. */
    private static boolean crossesThroughPoint(WorldPoint from, WorldPoint to, WorldPoint through) {
        int vx = to.getX() - from.getX();
        int vy = to.getY() - from.getY();
        int lenSq = vx * vx + vy * vy;
        if (lenSq == 0) return false;
        int wx = through.getX() - from.getX();
        int wy = through.getY() - from.getY();
        int dot = wx * vx + wy * vy;
        if (dot <= 0 || dot >= lenSq) return false;
        long cross = (long) wx * vy - (long) wy * vx;
        return cross * cross <= (long) lenSq;
    }

    private static double distSq(WorldPoint a, WorldPoint b) {
        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        return dx * dx + dy * dy;
    }

    private static double wrapAngle(double angle) {
        while (angle > Math.PI) angle -= 2.0 * Math.PI;
        while (angle < -Math.PI) angle += 2.0 * Math.PI;
        return angle;
    }

    public static WorldPoint offset(WorldPoint p, int x, int y) {
        return new WorldPoint(p.getX() + x, p.getY() + y, p.getPlane());
    }

    private FanProfile profile(FanEntity fan) {
        FanProfile prof = profiles.get(fan);
        if (prof == null || prof.personality != fan.personality) {
            prof = new FanProfile(fan);
            profiles.put(fan, prof);
        }
        return prof;
    }

    private enum Archetype {
        SUPERFAN(0, 0),
        ESCORT(1, 0),
        SCREENSHOTTER(2, 1),
        SOCIAL(3, 1),
        STRAGGLER(4, 2),
        QUIET(5, 2);

        final int slotPriority;
        final int movingDepthBias;

        Archetype(int slotPriority, int movingDepthBias) {
            this.slotPriority = slotPriority;
            this.movingDepthBias = movingDepthBias;
        }
    }

    private static final class FanProfile {
        final FanPersonality personality;
        final Archetype archetype;
        final int preferredSide;
        final double preferredLateral;
        final double viewingRadiusRatio;
        final double personalSpaceWeight;

        FanProfile(FanEntity fan) {
            this.personality = fan.personality;
            this.archetype = classify(fan);
            this.preferredSide = unit(fan.id, 61) < 0.5 ? -1 : 1;

            double spreadNoise = unit(fan.id, 29) - unit(fan.id, 53); // (-1, 1)
            switch (archetype) {
                case SUPERFAN:
                    this.preferredLateral = spreadNoise * 0.55;
                    this.viewingRadiusRatio = 0.12 + unit(fan.id, 73) * 0.28;
                    this.personalSpaceWeight = 0.18;
                    break;
                case ESCORT:
                    this.preferredLateral = preferredSide * (0.45 + unit(fan.id, 79) * 0.40);
                    this.viewingRadiusRatio = 0.28 + unit(fan.id, 83) * 0.30;
                    this.personalSpaceWeight = 0.35;
                    break;
                case SCREENSHOTTER:
                    this.preferredLateral = spreadNoise * 0.85;
                    this.viewingRadiusRatio = 0.45 + unit(fan.id, 89) * 0.32;
                    this.personalSpaceWeight = 0.85;
                    break;
                case QUIET:
                    this.preferredLateral = spreadNoise * 0.95;
                    this.viewingRadiusRatio = 0.65 + unit(fan.id, 97) * 0.32;
                    this.personalSpaceWeight = 0.90;
                    break;
                case SOCIAL:
                    this.preferredLateral = spreadNoise * 0.85;
                    this.viewingRadiusRatio = 0.35 + unit(fan.id, 103) * 0.42;
                    this.personalSpaceWeight = 0.32;
                    break;
                default: // STRAGGLER
                    this.preferredLateral = spreadNoise * 0.90;
                    this.viewingRadiusRatio = 0.52 + unit(fan.id, 109) * 0.38;
                    this.personalSpaceWeight = 0.45;
                    break;
            }
        }

        private static Archetype classify(FanEntity fan) {
            if (fan.personality == FanPersonality.SCREENSHOTTER) return Archetype.SCREENSHOTTER;
            if (fan.personality == FanPersonality.QUIET) return Archetype.QUIET;
            double roll = unit(fan.id, 41);
            if (roll < 0.25) return Archetype.SUPERFAN;
            if (roll < 0.48) return Archetype.ESCORT;
            if (roll < 0.78) return Archetype.SOCIAL;
            return Archetype.STRAGGLER;
        }
    }
}

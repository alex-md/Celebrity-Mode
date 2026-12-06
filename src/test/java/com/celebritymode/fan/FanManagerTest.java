package com.celebritymode.fan;

import static org.junit.Assert.*;

import com.celebritymode.TestScene;
import com.celebritymode.movement.*;

import net.runelite.api.*;
import net.runelite.api.coords.*;

import org.junit.Test;

import java.util.*;

public class FanManagerTest {
    @Test
    public void distantOnSceneFollowerCatchesUpOnFootInsteadOfRepairingToDestination() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 1;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.tick();
        FanEntity fan = scene.manager.getFans().get(0);
        fan.position = FormationPlanner.offset(scene.playerPosition, 35, 0);
        fan.renderLocation = LocalPoint.fromWorld(scene.view, fan.position).plus(fan.tileJitterX, fan.tileJitterY);
        fan.orientation = fan.targetOrientation = 512;
        RuneLiteObject object = fan.object;
        for (int tick = 0; tick < 25; tick++) {
            WorldPoint before = fan.position;
            scene.tick();
            assertSame(object, fan.object);
            assertTrue("At most two running segments across a server interval", before.distanceTo(fan.position) <= 4);
        }
        assertTrue(fan.position.distanceTo(scene.playerPosition) <= scene.config.spread);
        scene.manager.cleanup();
    }

    @Test
    public void initialArrivalsUseMovementHeadingsInsteadOfArbitraryLookAtAngles() {
        TestScene scene = new TestScene();
        scene.config.size = 100;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.tick();
        for (FanEntity fan : scene.manager.getFans()) {
            assertEquals(0, fan.orientation % 256);
            assertEquals(fan.orientation, fan.targetOrientation);
        }
        scene.manager.cleanup();
    }

    @Test
    public void stationaryFansDoNotTrackPlayerOrCompanionWithTheirBodies() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 1;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.tick();
        FanEntity fan = scene.manager.getFans().get(0);
        fan.position = FormationPlanner.offset(scene.playerPosition, 1, 1);
        fan.renderLocation = LocalPoint.fromWorld(scene.view, fan.position).plus(fan.tileJitterX, fan.tileJitterY);
        fan.target = fan.followTarget = fan.idleTarget = fan.position;
        fan.stopTargetChosen = true;
        fan.nextWanderTick = Integer.MAX_VALUE;
        fan.orientation = fan.targetOrientation = 1280; // Last step was NE, player is SW.
        scene.animations.setState(fan, FanState.IDLE);
        for (int tick = 0; tick < 100; tick++) {
            scene.tick();
            scene.manager.onClientTick();
            assertNull(fan.movementPath);
            assertEquals(1280, fan.orientation);
            assertEquals(1280, fan.targetOrientation);
        }
    }

    @Test
    public void blockedFollowersWaitAndResumeWithoutRespawningThroughTheWall() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 1;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.tick();
        FanEntity fan = scene.manager.getFans().get(0);
        WorldPoint trapped = FormationPlanner.offset(scene.playerPosition, 4, 0);
        fan.position = trapped;
        fan.renderLocation = LocalPoint.fromWorld(scene.view, trapped).plus(fan.tileJitterX, fan.tileJitterY);
        fan.followTarget = scene.playerPosition;
        fan.stopTargetChosen = true;
        fan.orientation = fan.targetOrientation = 512;
        RuneLiteObject object = fan.object;
        LocalPoint local = LocalPoint.fromWorld(scene.view, trapped);
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++)
                if (dx != 0 || dy != 0)
                    scene.flags[local.getSceneX() + dx][local.getSceneY() + dy] = CollisionDataFlag.BLOCK_MOVEMENT_FULL;
        int longestStall = 0;
        for (int tick = 0; tick < 65; tick++) {
            scene.tick();
            assertSame(object, fan.object);
            assertEquals("No visible teleport after the stall timeout", trapped, fan.position);
            longestStall = Math.max(longestStall, fan.stalledTicks);
        }
        assertTrue("Exercised the old visible-repair threshold", longestStall > 20);
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++) scene.flags[local.getSceneX() + dx][local.getSceneY() + dy] = 0;
        for (int tick = 0; tick < 8; tick++) scene.tick();
        assertSame(object, fan.object);
        assertTrue(fan.position.distanceTo(scene.playerPosition) <= scene.config.spread);
    }

    @Test
    public void idleVisitsReplaceIdentitiesWithWalkedDeparturesAndStaggeredNewcomers() {
        TestScene scene = new TestScene();
        scene.config.size = 20;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.tick();
        Set<Integer> originals = new HashSet<>(), seen = new HashSet<>();
        for (FanEntity fan : scene.manager.getFans()) originals.add(fan.id);
        Map<Integer, WorldPoint> leavingFrom = new HashMap<>();
        Map<Integer, RuneLiteObject> leavingObjects = new HashMap<>();
        int walked = 0, belowTarget = 0, full = 0;
        for (int tick = 0; tick < 2200; tick++) {
            scene.tick();
            assertTrue(scene.manager.getFans().size() <= 20);
            assertTrue(scene.active.size() <= 20);
            if (scene.active.size() < 20) belowTarget++; else full++;
            Set<String> names = new HashSet<>();
            for (FanEntity fan : scene.manager.getFans()) {
                seen.add(fan.id);
                assertTrue(names.add(fan.displayName));
                if (fan.departing && fan.position != null) {
                    WorldPoint start = leavingFrom.putIfAbsent(fan.id, fan.position);
                    leavingObjects.put(fan.id, fan.object);
                    if (start != null && !start.equals(fan.position)) walked++;
                    assertNull("Departing fans stop unrelated chatter", fan.overheadText);
                }
            }
        }
        assertTrue("Identity churn happens even while idle", seen.size() > 60);
        assertTrue("People visibly walk away", walked > 20);
        assertTrue("Brief gaps and returns", belowTarget > 0 && full > 0);
        assertTrue("All original visits eventually finish", scene.manager.getFans().stream().noneMatch(f -> originals.contains(f.id)));
        Set<RuneLiteObject> survivors = new HashSet<>();
        for (FanEntity fan : scene.manager.getFans()) survivors.add(fan.object);
        for (RuneLiteObject departed : leavingObjects.values())
            if (!survivors.contains(departed)) assertFalse(departed.isActive());
        scene.manager.cleanup();
        assertTrue(scene.active.isEmpty());
    }

    @Test
    public void changingIdleSpreadRepositionsExistingObjectsAndBoundsSubsequentWandering() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 12;
        scene.config.spread = 8;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.populate();
        Map<Integer, RuneLiteObject> objects = new HashMap<>();
        for (FanEntity fan : scene.manager.getFans()) objects.put(fan.id, fan.object);
        scene.config.spread = 2;
        scene.manager.onConfigChanged("maxSpread");
        for (int tick = 0; tick < 200; tick++) {
            scene.tick();
            if (tick < 30) continue;
            for (FanEntity fan : scene.manager.getFans()) {
                assertSame(objects.get(fan.id), fan.object);
                assertTrue(fan.position.distanceTo(scene.playerPosition) <= 2);
                assertNotEquals(scene.playerPosition, fan.target);
            }
        }
    }

    @Test
    public void sizesResizeAndCleanShutdown() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        for (int size : new int[] {1, 8, 30, 60, 100, 8, 1}) {
            scene.config.size = size;
            scene.populate();
            assertEquals(size, scene.active.size());
            assertEquals(size, scene.manager.getFans().size());
        }
        scene.manager.cleanup();
        assertTrue(scene.active.isEmpty());
        assertTrue(scene.manager.getFans().isEmpty());
        assertNull(scene.manager.getView());
    }

    @Test
    public void hiddenCrowdUnregistersObjectsAndReturnsWithSavedSettings() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 100;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.tick();
        assertEquals(100, scene.active.size());
        int builds = scene.modelBuilds;
        scene.config.show = false;
        scene.manager.onConfigChanged("showCrowd");
        assertTrue(scene.active.isEmpty());
        for (int i = 0; i < 10; i++) {
            scene.tick();
            scene.manager.onClientTick();
            assertTrue(scene.active.isEmpty());
        }
        scene.config.size = 60;
        scene.manager.onConfigChanged("crowdSize");
        assertEquals(60, scene.manager.getFans().size());
        scene.config.show = true;
        scene.manager.onConfigChanged("showCrowd");
        scene.tick();
        assertEquals(60, scene.active.size());
        assertEquals("Hiding preserves the models", builds, scene.modelBuilds);
        scene.config.size = Integer.MAX_VALUE;
        scene.manager.onConfigChanged("crowdSize");
        assertEquals(CrowdArrival.MAX_FANS, scene.manager.getFans().size());
        scene.manager.cleanup();
        assertTrue(scene.active.isEmpty());
    }

    @Test
    public void persistentModelsAndTargetedConfigChanges() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.populate();
        int builds = scene.modelBuilds;
        RuneLiteObject object = scene.manager.getFans().get(0).object;
        for (int i = 0; i < 20; i++) scene.tick();
        assertEquals(builds, scene.modelBuilds);
        scene.manager.onConfigChanged("customQuotes");
        scene.manager.onConfigChanged("formationStyle");
        scene.tick();
        assertSame(object, scene.manager.getFans().get(0).object);
        assertEquals(builds, scene.modelBuilds);
        scene.config.size = 30;
        scene.manager.onConfigChanged("crowdSize");
        scene.tick();
        assertEquals(8, scene.active.size());
        scene.populate();
        assertEquals(30, scene.active.size());
        assertEquals(30, scene.modelBuilds);
        scene.manager.onConfigChanged("crowdGearTier");
        assertTrue(scene.active.isEmpty());
        scene.tick();
        assertEquals(30, scene.active.size());
        assertEquals(60, scene.modelBuilds);
        scene.manager.cleanup();
        assertTrue(scene.active.isEmpty());
    }

    @Test
    public void settledFollowersApplyLayoutSettingsWithoutPlayerMovement() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.populate();
        FanEntity follower = scene.manager.getFans().stream().filter(f -> !new FormationPlanner(scene.config, scene.collision).shouldGather(f, 1000)).findFirst().get();
        RuneLiteObject object = follower.object;
        scene.config.space = false;
        scene.config.formation = FormationStyle.TRAIL;
        scene.manager.onConfigChanged("formationStyle");
        assertNull(follower.followTarget);
        for (int i = 0; i < 5; i++) scene.tick();
        assertTrue(follower.stopTargetChosen);
        assertSame(object, follower.object);
        scene.manager.onConfigChanged("maxSpread");
        for (FanEntity fan : scene.manager.getFans()) assertNull(fan.followTarget);
        scene.tick();
        scene.config.space = true;
        scene.manager.onConfigChanged("respectPersonalSpace");
        for (FanEntity fan : scene.manager.getFans()) {
            assertNull(fan.followTarget);
            assertNull(fan.idleTarget);
        }
        for (int i = 0; i < 5; i++) scene.tick();
        assertNotEquals(scene.playerPosition, follower.target);
        scene.manager.cleanup();
    }

    @Test
    public void teleportPlaneAndWorldViewChanges() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.populate();
        for (int transition = 0; transition < 4; transition++) {
            List<RuneLiteObject> old = new ArrayList<>();
            for (FanEntity fan : scene.manager.getFans()) old.add(fan.object);
            if (transition == 0)
                scene.playerPosition = FormationPlanner.offset(scene.playerPosition, 20, 0);
            if (transition == 1) {
                scene.plane = 1;
                scene.playerPosition =
                        new WorldPoint(scene.playerPosition.getX(), scene.playerPosition.getY(), 1);
            }
            if (transition == 2)
                scene.playerPosition = FormationPlanner.offset(scene.playerPosition, 15, 0);
            if (transition == 3) scene.viewId = 7;
            scene.tick();
            assertTrue(scene.active.isEmpty());
            assertEquals(1, scene.manager.getBreadcrumbs().size());
            for (RuneLiteObject object : old) assertFalse(object.isActive());
            scene.populate();
            assertEquals(scene.manager.getFans().size(), scene.active.size());
            assertTrue(scene.active.size() >= 6 && scene.active.size() <= 8);
            for (FanEntity fan : scene.manager.getFans())
                assertEquals(scene.viewId, fan.renderLocation.getWorldView());
        }
        scene.state = GameState.HOPPING;
        scene.manager.onClientTick();
        assertTrue(scene.active.isEmpty());
        for (FanEntity fan : scene.manager.getFans()) {
            assertNull(fan.renderLocation);
            assertNull(fan.movementPath);
        }
        scene.state = GameState.LOGGED_IN;
        scene.tick();
        assertTrue(scene.active.isEmpty());
        scene.populate();
        assertEquals(scene.manager.getFans().size(), scene.active.size());
        assertTrue(scene.active.size() >= 6 && scene.active.size() <= 8);
        scene.manager.onGameTick(null);
        assertTrue(scene.active.isEmpty());
        scene.populate();
        assertEquals(scene.manager.getFans().size(), scene.active.size());
        assertTrue(scene.active.size() >= 6 && scene.active.size() <= 8);
    }

    @Test
    public void regionLoadingRebasesWithoutReplacingObjectsOrRestartingArrival() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 30;
        scene.populate();
        List<RuneLiteObject> objects = new ArrayList<>();
        List<Integer> deadlines = new ArrayList<>();
        List<WorldPoint> positions = new ArrayList<>();
        for (FanEntity fan : scene.manager.getFans()) {
            objects.add(fan.object);
            deadlines.add(fan.arrivalTick);
            positions.add(fan.position);
        }
        int history = scene.manager.getBreadcrumbs().size(), builds = scene.modelBuilds;
        scene.state = GameState.LOADING;
        scene.manager.onGameStateChanged(GameState.LOADING);
        assertTrue(scene.active.isEmpty());
        for (FanEntity fan : scene.manager.getFans()) {
            assertTrue(fan.arrived);
            assertNull(fan.renderLocation);
            assertNotNull(fan.position);
        }
        scene.baseX += 8;
        scene.playerPosition = FormationPlanner.offset(scene.playerPosition, 2, 0);
        scene.state = GameState.LOGGED_IN;
        scene.tick();
        assertEquals(30, scene.active.size());
        assertTrue(scene.manager.getBreadcrumbs().size() > history);
        assertEquals(builds, scene.modelBuilds);
        for (int i = 0; i < 30; i++) {
            FanEntity fan = scene.manager.getFans().get(i);
            assertSame(objects.get(i), fan.object);
            assertEquals((int) deadlines.get(i), fan.arrivalTick);
            assertEquals(
                    LocalPoint.fromWorld(scene.view, positions.get(i)).getSceneX(),
                    fan.renderLocation.getSceneX());
        }
        // A base shift noticed first on ClientTick follows the same preservation path.
        scene.baseY += 8;
        scene.manager.onClientTick();
        assertTrue(scene.active.isEmpty());
        scene.tick();
        assertEquals(30, scene.active.size());
        for (int i = 0; i < 30; i++)
            assertSame(objects.get(i), scene.manager.getFans().get(i).object);
        scene.manager.cleanup();
        assertTrue(scene.active.isEmpty());
    }

    @Test
    public void longRunAcrossRepeatedRegionBoundariesKeepsTheSameCrowd() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 30;
        scene.populate();
        List<RuneLiteObject> objects = new ArrayList<>();
        for (FanEntity fan : scene.manager.getFans()) objects.add(fan.object);
        int builds = scene.modelBuilds;
        for (int tick = 0; tick < 100; tick++) {
            scene.playerPosition = FormationPlanner.offset(scene.playerPosition, 2, 0);
            if (tick % 4 == 3) {
                scene.state = GameState.LOADING;
                scene.manager.onGameStateChanged(GameState.LOADING);
                scene.baseX += 8;
                scene.state = GameState.LOGGED_IN;
            }
            scene.tick();
            assertEquals(30, scene.active.size());
            for (int i = 0; i < 30; i++)
                assertSame(
                        "tick="
                                + tick
                                + " fan="
                                + i
                                + " pos="
                                + scene.manager.getFans().get(i).position
                                + " target="
                                + scene.manager.getFans().get(i).target,
                        objects.get(i),
                        scene.manager.getFans().get(i).object);
        }
        assertEquals(builds, scene.modelBuilds);
        assertEquals(80, scene.manager.getBreadcrumbs().size());
        scene.manager.cleanup();
        assertTrue(scene.active.isEmpty());
    }

    @Test
    public void aRealTeleportAfterLoadingStillRestartsArrivals() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.populate();
        scene.state = GameState.LOADING;
        scene.manager.onGameStateChanged(GameState.LOADING);
        scene.baseX += 8;
        scene.playerPosition = FormationPlanner.offset(scene.playerPosition, 30, 0);
        scene.state = GameState.LOGGED_IN;
        scene.tick();
        assertTrue(scene.active.isEmpty());
        assertEquals(1, scene.manager.getBreadcrumbs().size());
        scene.populate();
        assertEquals(8, scene.active.size());
    }

    @Test
    public void inactiveIndividualRepairsWithoutReplacingCrowd() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.populate();
        RuneLiteObject survivor = scene.manager.getFans().get(1).object;
        scene.manager.getFans().get(0).object.setActive(false);
        scene.tick();
        assertEquals(8, scene.active.size());
        assertSame(survivor, scene.manager.getFans().get(1).object);
    }

    @Test
    public void cacheRetryAndEquipmentFallback() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.bodyCacheReady = false;
        for (int i = 0; i < 8; i++) scene.tick();
        assertTrue(scene.active.isEmpty());
        scene.bodyCacheReady = true;
        scene.populate();
        assertEquals(8, scene.active.size());
        scene.config.gear = com.celebritymode.appearance.FanGearTier.BRONZE_NOOB;
        scene.unsupportedEquipment = true;
        scene.manager.onConfigChanged("crowdGearTier");
        scene.tick();
        assertEquals(8, scene.active.size());
        scene.manager.cleanup();
        assertTrue(scene.active.isEmpty());
    }

    @Test
    public void animationsReuseControllerAndCompleteReactions() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.tick(); // Isolate the cache check before random idle emotes can preload the wave.

        FanEntity fan = scene.manager.getFans().get(0);
        scene.animations.setState(fan, FanState.IDLE);
        AnimationController controller = fan.animation;
        controller.setFrame(1);
        int resources = scene.loadedAnimations.size();
        scene.animations.setState(fan, FanState.IDLE);
        assertEquals(1, controller.getFrame());
        assertEquals(resources, scene.loadedAnimations.size());
        scene.animations.react(fan, false);
        assertEquals(FanState.REACTION, fan.state);
        assertSame(controller, fan.animation);
        assertTrue(
                scene.loadedAnimations.contains(net.runelite.api.gameval.AnimationID.EMOTE_WAVE));
        fan.object.tick(250);
        assertEquals(FanState.IDLE, fan.state);
        assertSame(controller, fan.animation);
        assertEquals(resources + 1, scene.loadedAnimations.size());
        scene.manager.cleanup();
    }

    @Test
    public void sustainedThirtyFanScene() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 30;
        scene.populate();
        for (int x = 35; x < 45; x++) scene.flags[x][43] = CollisionDataFlag.BLOCK_MOVEMENT_FULL;
        for (int round = 0; round < 4; round++) {
            int[][] corners = {{3242, 3232}, {3242, 3242}, {3232, 3242}, {3232, 3232}};
            for (int[] corner : corners)
                while (scene.playerPosition.getX() != corner[0]
                        || scene.playerPosition.getY() != corner[1]) {
                    int speed = round % 2 + 1;
                    int dx = Integer.signum(corner[0] - scene.playerPosition.getX()),
                            dy = Integer.signum(corner[1] - scene.playerPosition.getY());
                    int steps =
                            Math.min(
                                    speed,
                                    Math.max(
                                            Math.abs(corner[0] - scene.playerPosition.getX()),
                                            Math.abs(corner[1] - scene.playerPosition.getY())));
                    scene.playerPosition =
                            FormationPlanner.offset(scene.playerPosition, dx * steps, dy * steps);
                    scene.tick();
                    int cycle = scene.cycle;
                    for (int frame = 1; frame < 30; frame++) {
                        scene.cycle = cycle + frame;
                        scene.manager.onClientTick();
                    }
                    scene.cycle = cycle;
                    assertEquals(30, scene.active.size());
                    assertTrue(scene.manager.getBreadcrumbs().size() <= 80);
                    for (FanEntity fan : scene.manager.getFans())
                        assertTrue(scene.collision.canOccupy(fan.position));
                }
        }
        for (int i = 0; i < 100; i++) scene.tick();
        assertEquals(30, scene.modelBuilds);
        for (FanEntity fan : scene.manager.getFans())
            assertTrue(fan.position.distanceTo(scene.playerPosition) <= 12);
        scene.manager.cleanup();
        assertTrue(scene.active.isEmpty());
    }

    @Test
    public void hundredFansMoveAndGatherAcrossAllFormations() {
        for (FormationStyle style : FormationStyle.values()) {
            TestScene scene = new TestScene();
        scene.holdVisitors = true;
            scene.config.size = 100;
            scene.config.arrival = ArrivalPace.INSTANT;
            scene.config.formation = style;
            scene.populate();
            for (int x = 35; x < 45; x++) scene.flags[x][43] = CollisionDataFlag.BLOCK_MOVEMENT_FULL;
            for (int tick = 0; tick < 60; tick++) {
                int direction = tick % 20 < 10 ? 1 : -1;
                scene.playerPosition = FormationPlanner.offset(scene.playerPosition, direction, 0);
                scene.tick();
                scene.manager.onClientTick();
                assertEquals("Active fans in " + style, 100, scene.active.size());
                assertTrue(scene.manager.getBreadcrumbs().size() <= 80);
                for (FanEntity fan : scene.manager.getFans())
                    assertTrue(scene.collision.canOccupy(fan.position));
            }
            for (int i = 0; i < 60; i++) scene.tick();
            assertEquals(100, scene.modelBuilds);
            Set<WorldPoint> occupied = new HashSet<>();
            for (FanEntity fan : scene.manager.getFans()) {
                assertTrue(fan.position.distanceTo(scene.playerPosition) <= 12);
                occupied.add(fan.position);
            }
            assertTrue("Following allows tile sharing without allocating a square", occupied.size() >= 4 && occupied.size() < 70);
            scene.manager.cleanup();
            assertTrue(scene.active.isEmpty());
        }
    }

    @Test
    public void wordOfMouthArrivalsApproachFromOutsideAndRestartOnEnable() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 30;
        scene.tick(); // The cascade begins at tick 1.
        assertTrue(scene.active.isEmpty());
        int early = 0;
        for (int elapsed = 1; elapsed <= 85; elapsed++) {
            scene.tick();
            int due = 0;
            for (int ordinal = 0; ordinal < 30; ordinal++)
                if (CrowdArrival.dueTick(0, ordinal) <= elapsed) due++;
            assertEquals("Visible arrivals after " + elapsed + " ticks", due, scene.active.size());
            if (elapsed == 4) {
                assertEquals(1, due);
                assertTrue(
                        scene.manager.getFans().get(0).position.distanceTo(scene.playerPosition)
                                >= 4);
            }
            if (elapsed == 15) assertEquals(1, due);
            if (elapsed == 30) {
                early = due;
                assertEquals(3, due);
            }
            if (elapsed == 60) assertTrue(due >= 7 && due < 20);
        }
        assertEquals(30, scene.active.size());
        assertTrue(30 - early > early);
        scene.manager.cleanup();
        scene.tick();
        assertTrue(scene.active.isEmpty());
        scene.populate();
        assertEquals(30, scene.active.size());
    }

    @Test
    public void regionReloadPreservesThePendingWordOfMouthCascade() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 30;
        for (int i = 0; i < 10; i++) scene.tick();
        assertEquals(1, scene.active.size());
        RuneLiteObject spotter = scene.manager.getFans().get(0).object;
        int[] deadlines =
                scene.manager.getFans().stream().mapToInt(fan -> fan.arrivalTick).toArray();
        scene.state = GameState.LOADING;
        scene.manager.onGameStateChanged(scene.state);
        scene.baseX += 8;
        scene.playerPosition = new WorldPoint(3234, 3232, 0);
        scene.state = GameState.LOGGED_IN;
        scene.tick();
        assertSame(spotter, scene.manager.getFans().get(0).object);
        assertEquals(1, scene.active.size());
        for (int i = 0; i < 30; i++)
            assertEquals(deadlines[i], scene.manager.getFans().get(i).arrivalTick);
        scene.populate();
        assertEquals(30, scene.active.size());
    }

    @Test
    public void idleCrowdsMostlyHoldPositionInEveryModeWithRareEmotes() {
        for (FormationStyle style : FormationStyle.values()) {
            TestScene scene = new TestScene();
        scene.holdVisitors = true;
            scene.config.size = 30;
            scene.config.formation = style;
            scene.populate();
            int steps = 0, reactions = 0;
            Map<Integer, Integer> walks = new HashMap<>();
            boolean front = false, back = false;
            Map<Integer, FanState> prior = new HashMap<>();
            for (int tick = 0; tick < 400; tick++) {
                Map<Integer, WorldPoint> before = new HashMap<>();
                for (FanEntity fan : scene.manager.getFans()) before.put(fan.id, fan.position);
                scene.tick();
                int moving = 0;
                for (FanEntity fan : scene.manager.getFans()) {
                    if (!fan.position.equals(before.get(fan.id))) {
                        steps++;
                        moving++;
                        walks.merge(fan.id, 1, Integer::sum);
                        assertEquals("Idle movement always walks", FanState.WALKING, fan.state);
                        assertTrue("No cross-crowd idle targets",
                                fan.position.distanceTo(fan.target) <= 1);
                    }
                    if (fan.state == FanState.REACTION && prior.get(fan.id) != FanState.REACTION)
                        reactions++;
                    prior.put(fan.id, fan.state);
                    assertTrue(fan.position.distanceTo(scene.playerPosition) <= 6);
                    // Passing through another player tile is normal OSRS movement; resting targets
                    // avoid it.
                    assertNotEquals(scene.playerPosition, fan.target);
                    if (fan.position.getY() > scene.playerPosition.getY()) front = true;
                    if (fan.position.getY() < scene.playerPosition.getY()) back = true;
                }
                assertTrue("At least 90% remain still each tick in " + style, moving <= 3);
            }
            assertTrue("Balanced activity in " + style + ": " + steps, steps > 10 && steps < 200);
            assertTrue("Several fans reposition without requiring everyone to pace",
                    walks.size() >= 8);
            long gathering = scene.manager.getFans().stream().filter(f -> f.idleTarget != null).count();
            assertTrue(gathering >= 15 && gathering <= 20);
            assertTrue(front && back);
            assertTrue("Rare crowd-wide emotes", reactions <= 4);
        }
    }

    @Test
    public void attendanceTurnoverPreservesSurvivorsAndUnregistersDepartures() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 100;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.tick();
        boolean joined = false, left = false;
        for (int tick = 0; tick < 10000; tick++) {
            Map<Integer, RuneLiteObject> before = new HashMap<>();
            for (FanEntity fan : scene.manager.getFans()) before.put(fan.id, fan.object);
            int prior = before.size();
            scene.tick();
            int count = scene.manager.getFans().size();
            assertTrue(count >= 80 && count <= 100);
            assertTrue(Math.abs(count - prior) <= 1);
            assertEquals(count, scene.active.size());
            joined |= count > prior;
            left |= count < prior;
            for (FanEntity fan : scene.manager.getFans()) {
                RuneLiteObject previous = before.remove(fan.id);
                if (previous != null) assertSame("Survivors retain their objects", previous, fan.object);
            }
            for (RuneLiteObject departed : before.values()) assertFalse(departed.isActive());
        }
        assertTrue("Attendance decreases and recovers", joined && left);
        scene.config.size = 20;
        scene.manager.onConfigChanged("crowdSize");
        scene.tick();
        assertEquals(20, scene.active.size());
        scene.manager.cleanup();
        assertTrue(scene.active.isEmpty());
    }

    @Test
    public void settledFollowersDoNotRunBackThroughOldBreadcrumbsWhenTravelResumes() {
        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1},
                {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        for (int speed : new int[] {1, 2}) {
            for (FormationStyle style : FormationStyle.values()) {
                for (int[] direction : directions) {
                    TestScene scene = new TestScene();
        scene.holdVisitors = true;
                    scene.config.formation = style;
                    scene.config.size = 8;
                    // Isolate stale destinations from legitimate personal-space repositioning.
                    scene.config.space = false;
                    scene.config.arrival = ArrivalPace.INSTANT;
                    scene.tick();
                    for (int i = 0; i < 8; i++) {
                        scene.playerPosition = FormationPlanner.offset(scene.playerPosition,
                                direction[0] * speed, direction[1] * speed);
                        scene.tick();
                    }
                    for (int i = 0; i < 20; i++) scene.tick();
                    for (int i = 0; i < 5; i++) {
                        Map<Integer, WorldPoint> before = new HashMap<>();
                        for (FanEntity fan : scene.manager.getFans()) before.put(fan.id, fan.position);
                        scene.playerPosition = FormationPlanner.offset(scene.playerPosition,
                                direction[0] * speed, direction[1] * speed);
                        scene.tick();
                        for (FanEntity fan : scene.manager.getFans()) {
                            WorldPoint start = before.get(fan.id);
                            int forward = (fan.position.getX() - start.getX()) * direction[0]
                                    + (fan.position.getY() - start.getY()) * direction[1];
                            assertTrue("Follower " + fan.id + " backtracks in " + style
                                    + " heading " + Arrays.toString(direction) + " speed " + speed
                                    + " tick " + i + " from " + start + " to " + fan.position
                                    + " target " + fan.target, forward >= 0);
                        }
                    }
                    scene.manager.cleanup();
                }
            }
        }
    }

    @Test
    public void runningCrowdHasStableDestinationsAndNoStopStartCatchup() {
        for (FormationStyle style : FormationStyle.values()) {
            TestScene scene = new TestScene();
        scene.holdVisitors = true;
            scene.config.formation = style;
            scene.config.size = 30;
            scene.config.arrival = ArrivalPace.INSTANT;
            scene.tick();
            for (int i = 0; i < 8; i++) {
                scene.playerPosition = FormationPlanner.offset(scene.playerPosition, 0, 2);
                scene.tick();
            }
            Map<Integer, WorldPoint> destinations = new HashMap<>();
            int advances = 0;
            for (int i = 0; i < 23; i++) {
                Map<Integer, WorldPoint> positions = new HashMap<>();
                for (FanEntity fan : scene.manager.getFans()) positions.put(fan.id, fan.position);
                scene.tick();
                for (FanEntity fan : scene.manager.getFans()) {
                    if (destinations.containsKey(fan.id))
                        assertEquals("Once chosen, a stop destination stays fixed in " + style,
                                destinations.get(fan.id), fan.target);
                    if (fan.stopTargetChosen) destinations.put(fan.id, fan.target);
                    WorldPoint prior = positions.get(fan.id);
                    if (!prior.equals(fan.target)) {
                        assertTrue("Catchup advances or is already rendering a step in " + style,
                                !prior.equals(fan.position) || fan.movementPath != null
                                        || fan.nextMovementCycle > scene.cycle);
                        advances++;
                    } else assertEquals("Settled followers stay put", prior, fan.position);
                }
            }
            assertEquals("Each fan eventually makes its own stop decision", 30, destinations.size());
            assertTrue("Exercise catching up in " + style, advances > 0);
            scene.manager.cleanup();
        }
    }

    @Test
    public void recentlyStoppedCrowdFinishesApproachThenGathersByPersonalityAndResumes() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 100;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.tick();
        for (int tick = 0; tick < 12; tick++) {
            scene.playerPosition = FormationPlanner.offset(scene.playerPosition, 0, 1);
            scene.tick();
        }
        Map<Integer, WorldPoint> stopped = new HashMap<>();
        for (FanEntity fan : scene.manager.getFans()) stopped.put(fan.id, fan.position);
        int catchup = 0;
        FormationPlanner policy = new FormationPlanner(scene.config, scene.collision);
        for (int tick = 1; tick <= 20; tick++) {
            scene.tick();
            for (FanEntity fan : scene.manager.getFans())
                if (!policy.shouldGather(fan, tick)) assertNull(fan.idleTarget);
        }
        for (FanEntity fan : scene.manager.getFans())
            if (!fan.position.equals(stopped.get(fan.id))) catchup++;
        assertTrue("Some followers still finish their approach", catchup > 0);
        for (FanEntity fan : scene.manager.getFans()) {
            if (!policy.shouldGather(fan, 20)) {
                assertEquals("Followers settle at their own destination", fan.target, fan.position);
                assertNull(fan.movementPath);
            }
        }
        for (int tick = 0; tick < 120; tick++) scene.tick();
        long gathering = scene.manager.getFans().stream().filter(f -> f.idleTarget != null).count();
        long expectedGathering = scene.manager.getFans().stream()
                .filter(f -> policy.shouldGather(f, 140)).count();
        assertEquals(expectedGathering, gathering);
        assertTrue("Some watch while others join their friends", gathering > 0 && gathering < 100);
        Map<Integer, WorldPoint> settled = new HashMap<>();
        for (FanEntity fan : scene.manager.getFans())
            if (fan.idleTarget == null) settled.put(fan.id, fan.position);
        for (int tick = 0; tick < 100; tick++) scene.tick();
        for (FanEntity fan : scene.manager.getFans())
            if (settled.containsKey(fan.id)) assertEquals(settled.get(fan.id), fan.position);
        scene.playerPosition = FormationPlanner.offset(scene.playerPosition, 0, 1);
        scene.tick();
        for (FanEntity fan : scene.manager.getFans()) assertNull(fan.idleTarget);
        scene.manager.cleanup();
    }

    @Test
    public void movingCrowdDoesNotStartEmotesAndStationaryReactionHoldsItsTile() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 8;
        scene.populate();
        for (int i = 0; i < 500; i++) {
            int offset = i % 20;
            scene.playerPosition =
                    new WorldPoint(3232 + (offset < 10 ? offset : 20 - offset), 3232, 0);
            scene.tick();
            for (FanEntity fan : scene.manager.getFans())
                assertNotEquals(FanState.REACTION, fan.state);
        }
        FanEntity fan = scene.manager.getFans().get(0);
        scene.animations.setState(fan, FanState.IDLE);
        fan.movementPath = null;
        fan.orientation = fan.targetOrientation; // A settled fan, rather than one still finishing a turn.
        scene.animations.react(fan, false);
        WorldPoint position = fan.position;
        for (int i = 0; i < 3; i++) {
            scene.tick();
            assertEquals(position, fan.position);
            assertEquals(FanState.REACTION, fan.state);
        }
        scene.manager.cleanup();
    }

    @Test
    public void settledCrowdReactsToDepartureAcrossSeveralTicks() {
        for (FormationStyle style : FormationStyle.values()) {
            TestScene scene = new TestScene();
        scene.holdVisitors = true;
            scene.config.size = 30;
            scene.config.formation = style;
            scene.config.arrival = ArrivalPace.INSTANT;
            scene.populate();
            for (int i = 0; i < 200; i++) scene.tick();
            Map<Integer, WorldPoint> starts = new HashMap<>();
            for (FanEntity fan : scene.manager.getFans()) starts.put(fan.id, fan.position);
            Set<Integer> firstSteps = new HashSet<>();
            Set<Integer> moved = new HashSet<>();
            for (int i = 0; i < 12; i++) {
                scene.playerPosition = FormationPlanner.offset(scene.playerPosition, 0, 1);
                scene.tick();
                for (FanEntity fan : scene.manager.getFans()) {
                    if (!fan.position.equals(starts.get(fan.id)) && moved.add(fan.id))
                        firstSteps.add(i);
                }
                if (i == 0) assertTrue("Some fans are still noticing the departure", moved.size() < 20);
            }
            assertTrue("Fans begin following on different ticks in " + style, firstSteps.size() >= 3);
            assertTrue("The pack catches up", moved.size() >= 25);
            scene.manager.cleanup();
        }
    }

    @Test
    public void runningTurnsRoundTheCornerAndReachTheEndpoint() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 1;
        scene.populate();
        FanEntity fan = scene.manager.getFans().get(0);
        LocalPoint start = fan.renderLocation;
        fan.movementPath =
                new LocalPoint[] {
                    start,
                    new LocalPoint(start.getX() + 128, start.getY(), scene.view),
                    new LocalPoint(start.getX() + 128, start.getY() + 128, scene.view)
                };
        fan.movementStartCycle = scene.cycle;
        fan.movementDurationCycles = 30;
        scene.movement.render(fan, scene.view, scene.cycle + 15);
        assertEquals(start.getX() + 118, fan.renderLocation.getX());
        assertEquals(start.getY() + 10, fan.renderLocation.getY());
        scene.movement.render(fan, scene.view, scene.cycle + 23);
        assertTrue(fan.renderLocation.getX() > start.getX() + 118);
        assertTrue(fan.renderLocation.getY() > start.getY() + 10);
        scene.movement.render(fan, scene.view, scene.cycle + 30);
        assertEquals(start.getX() + 128, fan.renderLocation.getX());
        assertEquals(start.getY() + 128, fan.renderLocation.getY());
    }

    @Test
    public void walkRunAndInterpolation() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 1;
        scene.populate();
        FanEntity fan = scene.manager.getFans().get(0);
        // Isolate a standard 30-cycle step from the manager's personal pace and pending clicks.
        int cycle = scene.cycle + 30;
        scene.movement.render(fan, scene.view, cycle);
        fan.nextMovementCycle = 0;
        scene.animations.setState(fan, FanState.WALKING);
        fan.movementDurationCycles = 30;
        WorldPoint start = fan.position;
        MovementTrail trail = new MovementTrail();
        trail.update(start);
        scene.movement.plan(
                fan, FormationPlanner.offset(start, 1, 0), trail, false, scene.view, cycle);
        assertEquals(FanState.WALKING, fan.state);
        int x = fan.renderLocation.getX();
        scene.movement.render(fan, scene.view, cycle + 15);
        assertEquals(x + 76, fan.renderLocation.getX());
        scene.movement.render(fan, scene.view, cycle + 30);
        assertEquals(x + 128, fan.renderLocation.getX());
        start = fan.position;
        fan.catchingUp = true;
        scene.movement.plan(
                fan,
                FormationPlanner.offset(start, 3, 0),
                trail,
                true,
                scene.view,
                cycle + 30);
        assertEquals(FanState.RUNNING, fan.state);
        assertEquals(3, fan.movementPath.length);
        scene.movement.render(fan, scene.view, cycle + 60);
        assertEquals(x + 384, fan.renderLocation.getX());
    }
    @Test
    public void travellingFollowersRefreshReachedClicksBeforeTheirTimerExpires() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 1;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.populate();
        for (int i = 0; i < 12; i++) {
            scene.playerPosition = FormationPlanner.offset(scene.playerPosition, 0, 1);
            scene.tick();
        }
        FanEntity fan = scene.manager.getFans().get(0);
        fan.movementPath = null;
        fan.followTarget = fan.position;
        fan.nextFollowTick = Integer.MAX_VALUE;
        WorldPoint before = fan.position;
        scene.playerPosition = FormationPlanner.offset(scene.playerPosition, 0, 1);
        scene.tick();
        assertNotEquals("Reached clicks do not impose another idle tick", before, fan.position);
        assertTrue(fan.nextFollowTick < Integer.MAX_VALUE);
        scene.manager.cleanup();
    }

    @Test
    public void unevenServerTicksDoNotMakeTheRunningCrowdFreezeInWaves() {
        TestScene scene = new TestScene();
        scene.holdVisitors = true;
        scene.config.size = 30;
        scene.config.arrival = ArrivalPace.INSTANT;
        scene.populate();
        int longestWholeCrowdPause = 0, pause = 0;
        Set<Integer> phases = new HashSet<>();
        Set<Integer> paces = new HashSet<>();
        for (int tick = 0; tick < 28; tick++) {
            scene.playerPosition = FormationPlanner.offset(scene.playerPosition, 0, 2);
            for (int cycle = 0; cycle < (tick % 2 == 0 ? 29 : 31); cycle++) {
                List<LocalPoint> before = new ArrayList<>();
                for (FanEntity fan : scene.manager.getFans()) before.add(fan.renderLocation);
                scene.clientCycles(1);
                int movers = 0;
                for (int j = 0; j < before.size(); j++) {
                    FanEntity fan = scene.manager.getFans().get(j);
                    if (!before.get(j).equals(fan.renderLocation)) movers++;
                    if (tick > 8 && fan.movementPath != null) {
                        phases.add(Math.floorMod(fan.movementStartCycle, 30));
                        paces.add(fan.movementDurationCycles);
                    }
                }
                if (tick > 8) {
                    pause = movers == 0 ? pause + 1 : 0;
                    longestWholeCrowdPause = Math.max(longestWholeCrowdPause, pause);
                }
            }
            scene.manager.onGameTick(scene.player);
        }
        assertTrue("No recurring whole-tick group freeze: " + longestWholeCrowdPause,
                longestWholeCrowdPause < 5);
        assertTrue("Individuals have different step phases", phases.size() >= 10);
        assertTrue("Individual pace variation survives continuous travel", paces.size() >= 3);
        scene.manager.cleanup();
    }

}

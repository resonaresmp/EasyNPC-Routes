package org.resonaresmp.easynpcroutes.route;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.resonaresmp.easynpcroutes.chunk.NpcChunkLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Walking state for one NPC on a Route: current waypoint, pause timer, ping-pong direction. Drives
// the mob through its own navigation; mirrors that navigation's path for the client route line.
public class RouteRunner {

    private static final int REISSUE_INTERVAL = 20;   // ticks between re-issuing the move order
    private static final double REACH = 0.7;          // distance that counts as "arrived"
    private static final double REACH_GIVEUP = 1.3;   // accept arrival here once navigation can't get closer
    private static final double SPEED = 1.0;          // navigation speed modifier (× the NPC's attribute)

    public final Route route;
    private int waypointIndex = 0;
    private int direction = 1;          // ping-pong direction
    private boolean finished = false;   // ONCE reached the end

    private List<Vec3> path = List.of(); // mirror of the navigation path, for the client route line
    private int pauseTimer = 0;
    private int reissueTimer = 0;

    // stuck detection
    private Vec3 lastPos = Vec3.ZERO;
    private int stuckTicks = 0;

    public RouteRunner(Route route) {
        this.route = route;
    }

    public int waypointIndex() {
        return waypointIndex;
    }

    public List<Vec3> path() {
        return path;
    }

    public boolean paused() {
        return pauseTimer > 0;
    }

    public void tick(PathfinderMob mob, ServerLevel level, UUID npcUuid) {
        NpcChunkLoader.get().update(level, npcUuid, mob.chunkPosition());

        // Switching away from ONCE clears the finished flag and resumes walking.
        if (finished && route.mode != RouteMode.ONCE) {
            finished = false;
        }
        if (route.size() < 2 || finished) {
            return;
        }
        if (pauseTimer > 0) {
            pauseTimer--;
            mob.getNavigation().stop();
            return;
        }

        int idx = Math.min(waypointIndex, route.size() - 1);
        Vec3 target = route.waypoints.get(idx).pos;
        double d2 = mob.position().distanceToSqr(target);

        // Arrived: standing on the point, or navigation finished and can't get any closer.
        boolean arrived = d2 <= REACH * REACH
                || (mob.getNavigation().isDone() && d2 <= REACH_GIVEUP * REACH_GIVEUP);
        if (arrived) {
            pauseTimer = route.waypoints.get(idx).pauseTicks;
            advanceWaypoint();
            mob.getNavigation().stop();
            path = List.of();
            reissueTimer = 0;
            return;
        }

        // Re-issue the move order when navigation finished its leg, periodically, or when stuck.
        reissueTimer--;
        if (mob.getNavigation().isDone() || reissueTimer <= 0) {
            reissueTimer = REISSUE_INTERVAL;
            BlockPos goal = BlockPos.containing(target.x, target.y, target.z);
            // accuracy 0 = walk onto the exact block; fall back to a looser path, then a plain moveTo.
            Path navPath = mob.getNavigation().createPath(goal, 0);
            if (navPath == null) {
                navPath = mob.getNavigation().createPath(goal, 1);
            }
            if (navPath != null) {
                mob.getNavigation().moveTo(navPath, SPEED);
            } else {
                mob.getNavigation().moveTo(target.x, target.y, target.z, SPEED);
            }
            path = pathToVecs(mob.getNavigation().getPath());
        }
        handleStuck(mob);
    }

    // Converts the navigation's current path into stand-on positions for the client to draw.
    private static List<Vec3> pathToVecs(Path navPath) {
        if (navPath == null) {
            return List.of();
        }
        List<Vec3> list = new ArrayList<>(navPath.getNodeCount());
        for (int i = 0; i < navPath.getNodeCount(); i++) {
            Node n = navPath.getNode(i);
            list.add(new Vec3(n.x + 0.5, n.y, n.z + 0.5));
        }
        return list;
    }

    // Watches for the NPC barely moving: nudges it after ~1.5s, skips the waypoint after ~4.5s.
    private void handleStuck(PathfinderMob mob) {
        if (mob.position().distanceToSqr(lastPos) < 0.0016) {
            stuckTicks++;
            if (stuckTicks == 30) {
                reissueTimer = 0;
            } else if (stuckTicks > 90) {
                stuckTicks = 0;
                mob.getNavigation().stop();
                advanceWaypoint();
                path = List.of();
                reissueTimer = 0;
            }
        } else {
            stuckTicks = 0;
        }
        lastPos = mob.position();
    }

    // Moves waypointIndex to the next point according to the mode.
    private void advanceWaypoint() {
        int size = route.size();
        if (size <= 1) {
            return;
        }
        switch (route.mode) {
            case LOOP -> waypointIndex = (waypointIndex + 1) % size;
            case ONCE -> {
                if (waypointIndex < size - 1) {
                    waypointIndex++;
                } else {
                    finished = true;
                }
            }
            case PING_PONG -> {
                if (waypointIndex + direction < 0 || waypointIndex + direction >= size) {
                    direction = -direction;
                }
                waypointIndex += direction;
            }
        }
        if (waypointIndex >= size) {
            waypointIndex = size - 1;
        }
    }
}

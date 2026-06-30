package org.resonaresmp.easynpcroutes.route;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.resonaresmp.easynpcroutes.chunk.NpcChunkLoader;
import org.resonaresmp.easynpcroutes.pathfinding.AStar;

import java.util.List;
import java.util.UUID;

/**
 * Runtime walking state for one NPC following a {@link Route}: tracks the current waypoint, pause
 * timers and ping-pong direction, and drives the mob.
 *
 * <p>Movement runs through the mob's own {@link net.minecraft.world.entity.ai.navigation.PathNavigation}
 * (which reliably walks EasyNPC mobs the full distance to a target and is re-issued as the NPC
 * advances). The custom {@link AStar} path is computed only for the route line drawn to clients; walk
 * speed comes from the NPC's EasyNPC movement-speed attribute.</p>
 */
public class RouteRunner {

    private static final int MAX_PATH_NODES = 1200;
    private static final int REISSUE_INTERVAL = 20;   // ticks between re-issuing the move order
    private static final double REACH = 0.7;          // stand this close before counting arrived
    private static final double REACH_GIVEUP = 1.3;   // if navigation can't get closer, accept here
    private static final double SPEED = 1.0;          // navigation speed modifier (× the NPC's attribute)

    public final Route route;
    private int waypointIndex = 0;
    private int direction = 1;          // ping-pong direction
    private boolean finished = false;   // ONCE mode reached the end

    private List<Vec3> path = List.of(); // A* path, only for the client route line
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

        // ONCE finishes at the last point; switching to another mode must resume the NPC.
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

        // Arrived if we're standing on the point, or the navigation has finished and simply can't
        // get any closer (it stopped a block short at the nearest reachable node).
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

        // (Re)issue the move order when navigation finished its leg, periodically, or when stuck.
        // The navigation computes and walks the full path; we just keep it pointed at the waypoint.
        reissueTimer--;
        if (mob.getNavigation().isDone() || reissueTimer <= 0) {
            reissueTimer = REISSUE_INTERVAL;
            BlockPos goal = BlockPos.containing(target.x, target.y, target.z);
            // accuracy 0 = walk onto the exact block (vanilla moveTo(x,y,z) uses accuracy 1, which
            // is why the NPC stopped a block short). Fall back to a looser path if the exact one
            // can't be found, so it still heads toward the point.
            Path navPath = mob.getNavigation().createPath(goal, 0);
            if (navPath == null) {
                navPath = mob.getNavigation().createPath(goal, 1);
            }
            if (navPath != null) {
                mob.getNavigation().moveTo(navPath, SPEED);
            } else {
                mob.getNavigation().moveTo(target.x, target.y, target.z, SPEED);
            }
            path = AStar.findPath(level, mob.blockPosition(), goal, MAX_PATH_NODES);
        }
        handleStuck(mob);
    }

    private void handleStuck(PathfinderMob mob) {
        if (mob.position().distanceToSqr(lastPos) < 0.0016) { // barely moved (~0.04 block)
            stuckTicks++;
            if (stuckTicks == 30) {
                reissueTimer = 0; // first response: re-issue the move order
            } else if (stuckTicks > 90) {
                // Still stuck after ~4.5s — give up on this waypoint and head to the next one so the
                // route keeps flowing instead of freezing on an unreachable point.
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

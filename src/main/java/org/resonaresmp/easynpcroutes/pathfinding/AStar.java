package org.resonaresmp.easynpcroutes.pathfinding;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * A custom A* pathfinder over the block grid for ground NPCs.
 *
 * <p>Finds the shortest walkable path between two block positions, avoiding obstacles, stepping up
 * one block and dropping a few, moving diagonally without cutting corners. It only explores loaded
 * chunks (callers force-load around the NPC); if the goal can't be reached within the node budget it
 * returns the best partial path toward the goal, so the NPC can progress and re-path as it advances.</p>
 */
public final class AStar {

    private static final int[][] DIRS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
    };
    private static final int MAX_STEP_DOWN = 3;

    private AStar() {
    }

    private static final class Node {
        final BlockPos pos;
        final double g;
        final double f;
        final Node parent;

        Node(BlockPos pos, double g, double f, Node parent) {
            this.pos = pos;
            this.g = g;
            this.f = f;
            this.parent = parent;
        }
    }

    /**
     * @param maxNodes node-expansion budget (keeps it cheap; e.g. 1500).
     * @return a list of standing positions (block-centre, feet height) from start toward goal, or an
     *         empty list if start itself is unwalkable. The last element is the goal if reachable.
     */
    public static List<Vec3> findPath(Level level, BlockPos start, BlockPos goal, int maxNodes) {
        if (!canStand(level, start)) {
            // Try to snap the start down to the ground (NPC slightly above a block).
            BlockPos snapped = snapToGround(level, start);
            if (snapped == null) {
                return List.of();
            }
            start = snapped;
        }

        PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Double.compare(a.f, b.f));
        Map<Long, Double> bestG = new HashMap<>();
        Node startNode = new Node(start, 0, heuristic(start, goal), null);
        open.add(startNode);
        bestG.put(start.asLong(), 0.0);

        Node closest = startNode;
        double closestH = heuristic(start, goal);
        int expanded = 0;

        while (!open.isEmpty() && expanded < maxNodes) {
            Node current = open.poll();
            expanded++;

            if (current.pos.equals(goal) || current.pos.distSqr(goal) <= 1) {
                return reconstruct(current);
            }
            double h = heuristic(current.pos, goal);
            if (h < closestH) {
                closestH = h;
                closest = current;
            }

            for (int[] d : DIRS) {
                BlockPos next = step(level, current.pos, d[0], d[1]);
                if (next == null) {
                    continue;
                }
                boolean diagonal = d[0] != 0 && d[1] != 0;
                double cost = diagonal ? 1.414 : 1.0;
                if (next.getY() != current.pos.getY()) {
                    cost += 0.6; // gently discourage hopping up/down
                }
                double g = current.g + cost;
                long key = next.asLong();
                Double prev = bestG.get(key);
                if (prev != null && g >= prev) {
                    continue;
                }
                bestG.put(key, g);
                open.add(new Node(next, g, g + heuristic(next, goal), current));
            }
        }
        // Goal not reached within budget — return the best partial path toward it.
        return reconstruct(closest);
    }

    private static List<Vec3> reconstruct(Node node) {
        List<Vec3> path = new ArrayList<>();
        for (Node n = node; n != null; n = n.parent) {
            path.add(new Vec3(n.pos.getX() + 0.5, n.pos.getY(), n.pos.getZ() + 0.5));
        }
        java.util.Collections.reverse(path);
        return path;
    }

    /** Returns the standable neighbour block in horizontal direction (dx,dz), or null. */
    private static BlockPos step(Level level, BlockPos from, int dx, int dz) {
        boolean diagonal = dx != 0 && dz != 0;
        // Try same level first, then up one (only orthogonal), then drop down a few.
        for (int dy : (diagonal ? new int[]{0, -1, -2} : new int[]{0, 1, -1, -2, -MAX_STEP_DOWN})) {
            BlockPos np = from.offset(dx, dy, dz);
            if (!canStand(level, np)) {
                continue;
            }
            if (dy == 1 && !passable(level, from.above(2))) {
                continue; // need headroom to climb
            }
            if (diagonal && cutsCorner(level, from, dx, dz)) {
                continue; // don't squeeze through a diagonal gap
            }
            return np;
        }
        return null;
    }

    private static boolean cutsCorner(Level level, BlockPos from, int dx, int dz) {
        BlockPos a = from.offset(dx, 0, 0);
        BlockPos b = from.offset(0, 0, dz);
        return !(passable(level, a) && passable(level, a.above())
                && passable(level, b) && passable(level, b.above()));
    }

    private static BlockPos snapToGround(Level level, BlockPos pos) {
        for (int i = 0; i <= MAX_STEP_DOWN + 1; i++) {
            BlockPos p = pos.below(i);
            if (canStand(level, p)) {
                return p;
            }
        }
        return null;
    }

    /** Feet may occupy {@code pos}: pos + head are passable and the block below is solid. */
    private static boolean canStand(Level level, BlockPos pos) {
        if (!level.isLoaded(pos) || !level.isLoaded(pos.below())) {
            return false; // never path into unloaded chunks
        }
        return passable(level, pos) && passable(level, pos.above()) && solid(level, pos.below());
    }

    private static boolean passable(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.getCollisionShape(level, pos).isEmpty();
    }

    private static boolean solid(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return !s.getCollisionShape(level, pos).isEmpty();
    }

    private static double heuristic(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz) + Math.abs(dy);
    }
}

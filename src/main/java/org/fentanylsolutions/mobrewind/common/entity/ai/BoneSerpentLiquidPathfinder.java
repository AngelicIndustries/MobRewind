package org.fentanylsolutions.mobrewind.common.entity.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;

final class BoneSerpentLiquidPathfinder {

    private static final int MAXIMUM_VISITED_CELLS = 768;
    private static final int MAXIMUM_HORIZONTAL_RANGE = 16;
    private static final int MAXIMUM_VERTICAL_RANGE = 8;
    private static final int[][] NEIGHBORS = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 },
        { 0, 0, -1 } };

    private BoneSerpentLiquidPathfinder() {}

    static List<Waypoint> findPath(EntityBoneSerpent serpent, double goalX, double goalY, double goalZ) {
        int startX = MathHelper.floor_double(serpent.posX);
        int startY = MathHelper.floor_double(serpent.posY);
        int startZ = MathHelper.floor_double(serpent.posZ);
        int goalCellX = MathHelper.floor_double(goalX);
        int goalCellY = MathHelper.floor_double(goalY);
        int goalCellZ = MathHelper.floor_double(goalZ);
        CellValidator validator = new CellValidator() {

            @Override
            public boolean canOccupy(int x, int y, int z) {
                return BoneSerpentSwimPathing.canOccupyLiquidAt(serpent, x + 0.5D, y + 0.05D, z + 0.5D);
            }
        };
        List<GridCell> cells = findGridPath(startX, startY, startZ, goalCellX, goalCellY, goalCellZ, validator);
        if (cells.isEmpty()) return Collections.emptyList();

        List<Waypoint> result = new ArrayList<>(cells.size());
        for (int index = 1; index < cells.size(); ++index) {
            GridCell cell = cells.get(index);
            result.add(new Waypoint(cell.x + 0.5D, cell.y + 0.05D, cell.z + 0.5D));
        }
        if (result.isEmpty()) {
            result.add(new Waypoint(goalX, goalY, goalZ));
        } else {
            result.set(result.size() - 1, new Waypoint(goalX, goalY, goalZ));
        }
        return result;
    }

    static List<GridCell> findGridPath(int startX, int startY, int startZ, int goalX, int goalY, int goalZ,
        CellValidator validator) {
        if (!withinSearchBounds(startX, startY, startZ, goalX, goalY, goalZ)) return Collections.emptyList();

        PriorityQueue<SearchNode> open = new PriorityQueue<>(32, new Comparator<SearchNode>() {

            @Override
            public int compare(SearchNode first, SearchNode second) {
                return Integer.compare(first.totalCost, second.totalCost);
            }
        });
        Map<Long, SearchNode> nodes = new HashMap<>();
        SearchNode start = new SearchNode(
            startX,
            startY,
            startZ,
            null,
            0,
            heuristic(startX, startY, startZ, goalX, goalY, goalZ));
        nodes.put(key(startX, startY, startZ), start);
        open.add(start);

        int visited = 0;
        while (!open.isEmpty() && visited++ < MAXIMUM_VISITED_CELLS) {
            SearchNode current = open.poll();
            if (current.closed) continue;
            current.closed = true;
            if (current.x == goalX && current.y == goalY && current.z == goalZ) return reconstruct(current);

            for (int[] neighbor : NEIGHBORS) {
                int x = current.x + neighbor[0];
                int y = current.y + neighbor[1];
                int z = current.z + neighbor[2];
                if (!withinSearchBounds(startX, startY, startZ, x, y, z) || !validator.canOccupy(x, y, z)) {
                    continue;
                }

                long key = key(x, y, z);
                int pathCost = current.pathCost + 1;
                SearchNode existing = nodes.get(key);
                if (existing != null && pathCost >= existing.pathCost) continue;

                SearchNode next = new SearchNode(
                    x,
                    y,
                    z,
                    current,
                    pathCost,
                    pathCost + heuristic(x, y, z, goalX, goalY, goalZ));
                nodes.put(key, next);
                open.add(next);
            }
        }
        return Collections.emptyList();
    }

    private static boolean withinSearchBounds(int originX, int originY, int originZ, int x, int y, int z) {
        return Math.abs(x - originX) <= MAXIMUM_HORIZONTAL_RANGE && Math.abs(y - originY) <= MAXIMUM_VERTICAL_RANGE
            && Math.abs(z - originZ) <= MAXIMUM_HORIZONTAL_RANGE;
    }

    private static int heuristic(int x, int y, int z, int goalX, int goalY, int goalZ) {
        return Math.abs(goalX - x) + Math.abs(goalY - y) + Math.abs(goalZ - z);
    }

    private static List<GridCell> reconstruct(SearchNode goal) {
        List<GridCell> result = new ArrayList<>();
        for (SearchNode node = goal; node != null; node = node.previous) {
            result.add(new GridCell(node.x, node.y, node.z));
        }
        Collections.reverse(result);
        return result;
    }

    private static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFFL) << 35 | ((long) y & 0x1FFL) << 26 | (long) z & 0x3FFFFFFL;
    }

    interface CellValidator {

        boolean canOccupy(int x, int y, int z);
    }

    static final class GridCell {

        final int x;
        final int y;
        final int z;

        GridCell(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    static final class Waypoint {

        final double x;
        final double y;
        final double z;

        Waypoint(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final class SearchNode {

        final int x;
        final int y;
        final int z;
        final SearchNode previous;
        final int pathCost;
        final int totalCost;
        boolean closed;

        SearchNode(int x, int y, int z, SearchNode previous, int pathCost, int totalCost) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.previous = previous;
            this.pathCost = pathCost;
            this.totalCost = totalCost;
        }
    }
}

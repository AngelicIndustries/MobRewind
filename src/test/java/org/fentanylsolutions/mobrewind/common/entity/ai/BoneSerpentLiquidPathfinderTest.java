package org.fentanylsolutions.mobrewind.common.entity.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class BoneSerpentLiquidPathfinderTest {

    @Test
    public void pathRoutesAroundSolidWallThroughGap() {
        List<BoneSerpentLiquidPathfinder.GridCell> path = BoneSerpentLiquidPathfinder
            .findGridPath(0, 0, 0, 4, 0, 0, new BoneSerpentLiquidPathfinder.CellValidator() {

                @Override
                public boolean canOccupy(int x, int y, int z) {
                    return y == 0 && x >= 0 && x <= 4 && z >= 0 && z <= 4 && (x != 2 || z == 4);
                }
            });

        assertFalse(path.isEmpty());
        assertEquals(0, path.get(0).x);
        assertEquals(4, path.get(path.size() - 1).x);
        boolean usedGap = false;
        for (BoneSerpentLiquidPathfinder.GridCell cell : path) {
            if (cell.x == 2 && cell.z == 4) usedGap = true;
        }
        assertTrue(usedGap);
    }

    @Test
    public void pathCanChangeDepthToPassObstacle() {
        List<BoneSerpentLiquidPathfinder.GridCell> path = BoneSerpentLiquidPathfinder
            .findGridPath(0, 0, 0, 3, 0, 0, new BoneSerpentLiquidPathfinder.CellValidator() {

                @Override
                public boolean canOccupy(int x, int y, int z) {
                    return z == 0 && x >= 0 && x <= 3 && (y == -1 || y == 0 && x != 2);
                }
            });

        assertFalse(path.isEmpty());
        boolean changedDepth = false;
        for (BoneSerpentLiquidPathfinder.GridCell cell : path) {
            if (cell.y == -1) changedDepth = true;
        }
        assertTrue(changedDepth);
    }

    @Test
    public void pathIsEmptyWhenGoalIsSealed() {
        List<BoneSerpentLiquidPathfinder.GridCell> path = BoneSerpentLiquidPathfinder
            .findGridPath(0, 0, 0, 2, 0, 0, new BoneSerpentLiquidPathfinder.CellValidator() {

                @Override
                public boolean canOccupy(int x, int y, int z) {
                    return x == 0 && y == 0 && z == 0;
                }
            });

        assertTrue(path.isEmpty());
    }
}

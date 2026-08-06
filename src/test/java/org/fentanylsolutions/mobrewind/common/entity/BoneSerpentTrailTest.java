package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BoneSerpentTrailTest {

    private static final double EPSILON = 1.0E-8D;

    private final double[] result = new double[3];

    @Test
    public void followsStraightPathAtExactArcLength() {
        BoneSerpentTrail trail = new BoneSerpentTrail();
        trail.update(0, 0, 0);
        trail.update(2, 0, 0);

        trail.sample(2, 0, 0, 0.9D, -1, 0, 0, result);

        assertPoint(1.1D, 0, 0);
    }

    @Test
    public void followsTravelledCornerInsteadOfCuttingAcrossIt() {
        BoneSerpentTrail trail = new BoneSerpentTrail();
        trail.update(0, 0, 0);
        trail.update(1, 0, 0);
        trail.update(1, 0, 1);

        trail.sample(1, 0, 1, 1.5D, 0, 0, -1, result);

        assertPoint(0.5D, 0, 0);
    }

    @Test
    public void extendsOldestDirectionWhenHistoryIsStillShort() {
        BoneSerpentTrail trail = new BoneSerpentTrail();
        trail.update(0, 0, 0);

        trail.sample(0, 0, 0, 1.8D, 0, 0, -1, result);

        assertPoint(0, 0, -1.8D);
    }

    @Test
    public void teleportDiscardsUnrelatedHistory() {
        BoneSerpentTrail trail = new BoneSerpentTrail();
        trail.update(0, 0, 0);
        trail.update(2, 0, 0);
        trail.update(20, 4, 10);

        trail.sample(20, 4, 10, 0.9D, 0, 0, -1, result);

        assertPoint(20, 4, 9.1D);
    }

    @Test
    public void ringRetainsMoreThanTheLongestSerpent() {
        BoneSerpentTrail trail = new BoneSerpentTrail();
        trail.update(0, 0, 0);
        for (int x = 1; x <= 40; ++x) trail.update(x, 0, 0);

        trail.sample(40, 0, 0, EntityBoneSerpent.MAX_SEGMENTS * 0.9D, -1, 0, 0, result);

        assertPoint(27.4D, 0, 0);
    }

    @Test
    public void shortHistoryNeverExtendsAStaleVerticalEdge() {
        BoneSerpentTrail trail = new BoneSerpentTrail();
        trail.update(0, 1, 0);
        trail.update(0, 0, 0);

        trail.sample(0, 0, 0, 3, 0, 0, -1, result);

        assertPoint(0, 1, -2);
    }

    @Test
    public void coldTrailRejectsVerticalFallback() {
        BoneSerpentTrail trail = new BoneSerpentTrail();
        trail.update(4, 7, 2);

        trail.sample(4, 7, 2, 3, 0, 1, 0, result);

        assertPoint(4, 7, -1);
    }

    @Test
    public void resetAllowsAuthoritativePolylineToReplaceOldHistory() {
        BoneSerpentTrail trail = new BoneSerpentTrail();
        trail.update(0, 0, 0);
        trail.update(0, 4, 0);

        trail.reset();
        trail.update(3, -2, 0);
        trail.update(2, -2, 0);
        trail.update(1, -2, 0);

        trail.sample(1, -2, 0, 1.5D, -1, 0, 0, result);

        assertPoint(2.5D, -2, 0);
    }

    private void assertPoint(double x, double y, double z) {
        assertEquals(x, result[0], EPSILON);
        assertEquals(y, result[1], EPSILON);
        assertEquals(z, result[2], EPSILON);
    }
}

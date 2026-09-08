package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.*;

import java.util.Arrays;

import org.junit.Test;

public class VoidWormFollowTest {

    @Test
    public void ordinaryVerticalMotionKeepsTheOriginalOneTickTrail() {
        assertEquals(100, VoidWormMath.followY(100.5, 100, 1), .000001);
        assertEquals(100, VoidWormMath.followY(99.5, 100, 1), .000001);
    }

    @Test
    public void crossingTheStretchLimitDoesNotJumpOneWholeSegmentHeight() {
        for (float scale : new float[] { .85F, 1, 1.3F, 1.5F }) {
            double limit = 1.2 * (scale + .5);
            for (int sign : new int[] { -1, 1 }) {
                double before = VoidWormMath.followY(100 + sign * (limit - .000001), 100, scale);
                double after = VoidWormMath.followY(100 + sign * (limit + .000001), 100, scale);
                assertTrue(Math.abs(after - before) <= .000002);
                assertEquals(100 + sign * .5, VoidWormMath.followY(100 + sign * (limit + .5), 100, scale), .000001);
            }
        }
    }

    @Test
    public void verticalSpeedCannotAmplifyDownTheLongestChain() {
        double[] y = new double[64];
        Arrays.fill(y, 100);
        double headY = 100;
        for (int t = 0; t < 4000; t++) {
            double previous = headY;
            headY += 2.4 * Math.sin(t * .1);
            double parentY = headY;
            for (int i = 0; i < y.length; i++) {
                double oldY = y[i];
                y[i] = VoidWormMath.followY(parentY, previous, 1 + i / 128F);
                assertTrue("tick=" + t + " segment=" + i, Math.abs(y[i] - oldY) <= 2.400001);
                previous = oldY;
                parentY = y[i];
            }
        }
    }
}

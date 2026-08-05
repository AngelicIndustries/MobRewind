package org.fentanylsolutions.mobrewind.common.entity.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BoneSerpentSteeringTest {

    private static final double EPSILON = 1.0E-8D;

    @Test
    public void seekNeverExceedsAccelerationLimit() {
        double[] result = new double[3];
        BoneSerpentSteering.seek(0.31D, 0, 0, -10, 4, 0, 0.46D, 0.075D, result);

        double changeX = result[0] - 0.31D;
        double changeY = result[1];
        double changeZ = result[2];
        assertTrue(length(changeX, changeY, changeZ) <= 0.075D + EPSILON);
    }

    @Test
    public void seekConvergesToConstantRequestedSpeed() {
        double[] result = new double[3];
        double velocityX = 0;
        double velocityY = 0;
        double velocityZ = 0;
        for (int tick = 0; tick < 20; ++tick) {
            BoneSerpentSteering.seek(velocityX, velocityY, velocityZ, 10, 0, 0, 0.31D, 0.075D, result);
            velocityX = result[0];
            velocityY = result[1];
            velocityZ = result[2];
            assertTrue(length(velocityX, velocityY, velocityZ) <= 0.31D + EPSILON);
        }

        assertEquals(0.31D, velocityX, EPSILON);
        assertEquals(0, velocityY, EPSILON);
        assertEquals(0, velocityZ, EPSILON);
    }

    @Test
    public void hardTurnPreservesBoundedContinuousVelocity() {
        double[] result = new double[3];
        BoneSerpentSteering.seek(0.31D, 0, 0, 0, 0, -10, 0.31D, 0.075D, result);

        assertTrue(result[0] > 0);
        assertTrue(result[2] < 0);
        assertEquals(0.075D, length(result[0] - 0.31D, result[1], result[2]), EPSILON);
    }

    private static double length(double x, double y, double z) {
        return Math.sqrt(x * x + y * y + z * z);
    }
}

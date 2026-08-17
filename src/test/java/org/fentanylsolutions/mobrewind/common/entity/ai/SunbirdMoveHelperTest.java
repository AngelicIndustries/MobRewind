package org.fentanylsolutions.mobrewind.common.entity.ai;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SunbirdMoveHelperTest {

    @Test
    public void accelerationAndStoppingDistanceMatchSourceController() {
        assertEquals(0.05D, SunbirdMoveHelper.acceleration(1), 1.0E-9D);
        assertEquals(0.04D, SunbirdMoveHelper.acceleration(0.8D), 1.0E-9D);
        assertEquals(7D / 3D, SunbirdMoveHelper.averageSize(2.75F, 1.5F), 1.0E-9D);
    }

    @Test
    public void motionYawUsesTheSourceCoordinateConvention() {
        assertEquals(0, SunbirdMoveHelper.yawForMotion(0, 1), 1.0E-5F);
        assertEquals(-90, SunbirdMoveHelper.yawForMotion(1, 0), 1.0E-5F);
        assertEquals(90, SunbirdMoveHelper.yawForMotion(-1, 0), 1.0E-5F);
    }

    @Test
    public void bodyYawUsesControllerIntentInsteadOfExternalKnockbackVelocity() {
        assertEquals(-156.0375F, SunbirdMoveHelper.yawForIntent(3.376D, -7.597D, 40), 0.01F);
        assertEquals(40, SunbirdMoveHelper.yawForIntent(0, 0, 40), 0);
    }
}

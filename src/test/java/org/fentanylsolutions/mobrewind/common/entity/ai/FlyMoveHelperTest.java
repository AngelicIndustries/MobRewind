package org.fentanylsolutions.mobrewind.common.entity.ai;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FlyMoveHelperTest {

    @Test
    public void aerialAndGroundControllerSpeedsRemainDistinct() {
        assertEquals(0.2D, FlyMoveHelper.desiredVelocity(1, false), 1.0E-9D);
        assertEquals(0.0625D, FlyMoveHelper.desiredVelocity(1, true), 1.0E-9D);
    }

    @Test
    public void angularInterpolationWrapsAndClamps() {
        assertEquals(190, FlyMoveHelper.limitAngle(170, -170, 90), 0);
        assertEquals(20, FlyMoveHelper.limitAngle(0, 80, 20), 0);
        assertEquals(-20, FlyMoveHelper.limitAngle(0, -80, 20), 0);
    }
}

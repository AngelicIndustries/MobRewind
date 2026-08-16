package org.fentanylsolutions.mobrewind.common.entity.ai;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class HummingbirdMoveHelperTest {

    @Test
    public void sourceFlightAccelerationUsesIndependentControllerConstant() {
        assertEquals(0.075D, HummingbirdMoveHelper.acceleration(1), 1.0E-9D);
        assertEquals(0.0225D, HummingbirdMoveHelper.acceleration(0.3D), 1.0E-9D);
    }

    @Test
    public void yawFacesVelocityVector() {
        assertEquals(-90, HummingbirdMoveHelper.yawForMotion(1, 0), 0);
        assertEquals(90, HummingbirdMoveHelper.yawForMotion(-1, 0), 0);
        assertEquals(0, HummingbirdMoveHelper.yawForMotion(0, 1), 0);
    }
}

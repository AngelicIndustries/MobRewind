package org.fentanylsolutions.mobrewind.common.entity.ai;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class CrimsonMosquitoMoveHelperTest {

    @Test
    public void accelerationAndSickCapMatchSource() {
        assertEquals(0.05D, CrimsonMosquitoMoveHelper.acceleration(1, false), 0);
        assertEquals(0.0175D, CrimsonMosquitoMoveHelper.acceleration(1, true), 0.0000001D);
        assertEquals(0.025D, CrimsonMosquitoMoveHelper.acceleration(0.5D, true), 0);
        assertEquals(1.4D, CrimsonMosquitoMoveHelper.averageSize(1.2F, 1.8F), 0.000001D);
    }

    @Test
    public void yawFacesIntentWithoutVelocitySignOscillation() {
        assertEquals(0, CrimsonMosquitoMoveHelper.yawForIntent(0, 1, 37), 0);
        assertEquals(-90, CrimsonMosquitoMoveHelper.yawForIntent(1, 0, 37), 0);
        assertEquals(90, CrimsonMosquitoMoveHelper.yawForIntent(-1, 0, 37), 0);
        assertEquals(37, CrimsonMosquitoMoveHelper.yawForIntent(0, 0, 37), 0);
    }
}

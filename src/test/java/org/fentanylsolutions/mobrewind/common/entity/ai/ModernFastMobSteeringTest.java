package org.fentanylsolutions.mobrewind.common.entity.ai;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ModernFastMobSteeringTest {

    @Test
    public void preservesMomentumForOrdinaryTurns() {
        assertEquals(1, ModernFastMobSteering.momentumRetention(45), 0);
    }

    @Test
    public void brakesAsTurnsBecomeSharper() {
        assertEquals(0.5D, ModernFastMobSteering.momentumRetention(90), 0);
        assertEquals(0, ModernFastMobSteering.momentumRetention(135), 0);
    }

    @Test
    public void measuresWrappedTurnDifference() {
        assertEquals(20, ModernFastMobSteering.turnDifference(170, -170), 0);
    }
}

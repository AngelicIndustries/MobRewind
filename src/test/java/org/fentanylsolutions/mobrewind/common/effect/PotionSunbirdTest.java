package org.fentanylsolutions.mobrewind.common.effect;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PotionSunbirdTest {

    @Test
    public void blessingDampsFallingAndCurseAcceleratesItEveryTick() {
        assertEquals(-0.3D, PotionSunbird.blessedMotion(-0.5D), 1.0E-9D);
        assertEquals(-0.7D, PotionSunbird.cursedMotion(-0.5D), 1.0E-9D);
        assertEquals(0.1D, PotionSunbird.blessedMotion(1D / 6D), 1.0E-9D);
    }
}

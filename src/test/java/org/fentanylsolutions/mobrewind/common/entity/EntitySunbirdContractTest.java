package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EntitySunbirdContractTest {

    @Test
    public void auraAndEffectTimingMatchSource() {
        assertEquals(100, EntitySunbird.AURA_INTERVAL);
        assertEquals(600, EntitySunbird.BLESSING_DURATION);
        assertEquals(600, EntitySunbird.CURSE_DURATION);
        assertEquals(20, EntitySunbird.SCORCH_CHARGE_TICKS);
        assertEquals(5, EntitySunbird.SCORCH_PULSE_INTERVAL);
        assertEquals(30, EntitySunbird.SCORCH_FULL_TICKS);
        assertEquals(200, EntitySunbird.SCORCH_CURSE_DURATION);
        assertEquals(64, EntitySunbird.BEACON_RANGE);
    }

    @Test
    public void highFlightBandIsAbsoluteAndClampedBelowLegacyBuildLimit() {
        assertEquals(230, EntitySunbird.highFlightTargetY(90, 256, 0));
        assertEquals(253, EntitySunbird.highFlightTargetY(90, 256, 23));
        assertEquals(230, EntitySunbird.highFlightTargetY(220, 256, 0));
        assertEquals(253, EntitySunbird.highFlightTargetY(255, 256, 39));
        assertEquals(125, EntitySunbird.highFlightTargetY(80, 128, 39));
    }
}

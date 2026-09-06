package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EntityCrimsonMosquitoContractTest {

    @Test
    public void sourceTimingsAndProjectilePhysicsRemainPinned() {
        assertEquals(20, EntityCrimsonMosquito.DRINK_INTERVAL);
        assertEquals(4, EntityCrimsonMosquito.FULL_BLOOD_LEVEL);
        assertEquals(5, EntityCrimsonMosquito.SHOOT_WINDUP_TICKS);
        assertEquals(301, EntityCrimsonMosquito.FLY_CONVERSION_TICKS);
        assertEquals(200, EntityCrimsonMosquito.IDLE_FLIGHT_TICKS);
        assertEquals(4, EntityMosquitoSpit.DAMAGE, 0);
        assertEquals(0.06F, EntityMosquitoSpit.GRAVITY, 0);
    }

    @Test
    public void fourLootProfilesMatchPinnedTables() {
        assertEquals(0.10F, EntityCrimsonMosquito.proboscisChance(false, false, 0), 0.0001F);
        assertEquals(0.13F, EntityCrimsonMosquito.proboscisChance(false, true, 3), 0.0001F);
        assertEquals(0.30F, EntityCrimsonMosquito.proboscisChance(true, false, 0), 0.0001F);
        assertEquals(0.39F, EntityCrimsonMosquito.proboscisChance(true, false, 3), 0.0001F);
        assertEquals(0.50F, EntityCrimsonMosquito.proboscisChance(true, true, 0), 0.0001F);
        assertEquals(0.59F, EntityCrimsonMosquito.proboscisChance(true, true, 3), 0.0001F);
        assertEquals(0, EntityCrimsonMosquito.bloodSacChance(false, false, 9), 0);
        assertEquals(0.13F, EntityCrimsonMosquito.bloodSacChance(true, false, 3), 0.0001F);
        assertEquals(0.83F, EntityCrimsonMosquito.bloodSacChance(false, true, 3), 0.0001F);
        assertEquals(1, EntityCrimsonMosquito.bloodSacChance(true, true, 0), 0);
        assertTrue(EntityCrimsonMosquito.rollDrop(0.099F, 0.1F));
        assertFalse(EntityCrimsonMosquito.rollDrop(0.1F, 0.1F));
    }
}

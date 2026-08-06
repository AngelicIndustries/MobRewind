package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EntityCrocodileContractTest {

    @Test
    public void legacyNavigationMatingRangeAccommodatesAdultCollisionSize() {
        assertTrue(EntityCrocodile.isWithinMatingDistance(9));
        assertTrue(EntityCrocodile.isWithinMatingDistance(15.99D));
        assertFalse(EntityCrocodile.isWithinMatingDistance(16));
    }

    @Test
    public void lungeUsesOnlyThreeContactTicks() {
        assertFalse(EntityCrocodile.isLungeContactTick(5));
        assertTrue(EntityCrocodile.isLungeContactTick(6));
        assertTrue(EntityCrocodile.isLungeContactTick(7));
        assertTrue(EntityCrocodile.isLungeContactTick(8));
        assertFalse(EntityCrocodile.isLungeContactTick(9));
    }

    @Test
    public void deathRollDamagesEveryTenTicks() {
        assertTrue(EntityCrocodile.isDeathRollDamageTick(0));
        assertTrue(EntityCrocodile.isDeathRollDamageTick(10));
        assertTrue(EntityCrocodile.isDeathRollDamageTick(40));
        assertFalse(EntityCrocodile.isDeathRollDamageTick(9));
    }

    @Test
    public void negativeLootRangesClampOnlyAfterLooting() {
        assertEquals(0, EntityCrocodile.lootCount(0, -1, 1));
        assertEquals(1, EntityCrocodile.lootCount(0, -1, 2));
        assertEquals(0, EntityCrocodile.lootCount(0, -2, 1));
        assertEquals(2, EntityCrocodile.lootCount(3, -2, 1));
    }

    @Test
    public void crownEasterEggMatchesAuditedNames() {
        assertTrue(EntityCrocodile.isCrownedName("§6River King"));
        assertTrue(EntityCrocodile.isCrownedName("crowned"));
        assertTrue(EntityCrocodile.isCrownedName("Rool"));
        assertFalse(EntityCrocodile.isCrownedName("Crocodile"));
        assertFalse(EntityCrocodile.isCrownedName(null));
    }
}

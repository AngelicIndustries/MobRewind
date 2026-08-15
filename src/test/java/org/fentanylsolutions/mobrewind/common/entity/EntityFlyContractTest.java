package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EntityFlyContractTest {

    @Test
    public void maggotLootClampsAfterLootingBonus() {
        assertEquals(0, EntityFly.maggotDropCount(0, 0));
        assertEquals(2, EntityFly.maggotDropCount(2, 0));
        assertEquals(5, EntityFly.maggotDropCount(2, 3));
        assertEquals(0, EntityFly.maggotDropCount(-1, 0));
    }

    @Test
    public void maggotLootingUsesRoundedUniformFloat() {
        assertEquals(0, EntityFly.maggotLootingBonus(0.24F, 2));
        assertEquals(1, EntityFly.maggotLootingBonus(0.25F, 2));
        assertEquals(1, EntityFly.maggotLootingBonus(0.49F, 3));
        assertEquals(2, EntityFly.maggotLootingBonus(0.50F, 3));
        assertEquals(3, EntityFly.maggotLootingBonus(1, 3));
    }
}

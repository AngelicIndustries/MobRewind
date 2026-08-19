package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EntityGorillaContractTest {

    @Test
    public void pinnedBehaviorTimingsRemainStable() {
        assertEquals(100, EntityGorilla.EATING_DURATION);
        assertEquals(10, EntityGorilla.ATTACK_HIT_TICK);
        assertEquals(20, EntityGorilla.FORAGE_BREAK_TICKS);
        assertEquals(1_500, EntityGorilla.RANDOM_SIT_CHANCE);
        assertEquals(800, EntityGorilla.RANDOM_POUND_CHANCE);
    }

    @Test
    public void sourceDimensionsArePreserved() {
        assertEquals(1.15F, EntityGorilla.calculateWidth(false, false), 0);
        assertEquals(1.35F, EntityGorilla.calculateHeight(false, false), 0);
        assertEquals(1.35F, EntityGorilla.calculateWidth(true, false), 0);
        assertEquals(1.95F, EntityGorilla.calculateHeight(true, false), 0);
        assertEquals(0.575F, EntityGorilla.calculateWidth(true, true), 0);
        assertEquals(0.675F, EntityGorilla.calculateHeight(true, true), 0);
    }

    @Test
    public void namedTextureEasterEggsMatchSourceRules() {
        assertTrue(EntityGorilla.isDonkeyKongName("Donkey Kong"));
        assertTrue(EntityGorilla.isDonkeyKongName("DK"));
        assertTrue(EntityGorilla.isFunkyKongName("Funky Kong"));
        assertFalse(EntityGorilla.isDonkeyKongName("Donkey"));
        assertFalse(EntityGorilla.isFunkyKongName("Funky"));
    }

    @Test
    public void matingTakesPrecedenceOverFoodDistractions() {
        assertTrue(EntityGorilla.canPursueFoodDistraction(false));
        assertFalse(EntityGorilla.canPursueFoodDistraction(true));
    }

    @Test
    public void missedStareScanRetriesPromptly() {
        assertEquals(6, EntityGorilla.FAILED_STARE_RETRY_CHECKS);
    }
}

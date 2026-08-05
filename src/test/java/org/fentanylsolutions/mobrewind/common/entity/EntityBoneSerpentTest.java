package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EntityBoneSerpentTest {

    @Test
    public void struggleChanceUsesOneServerRollPerAttempt() {
        assertFalse(EntityBoneSerpent.struggleSucceeds(0, 0));
        assertTrue(EntityBoneSerpent.struggleSucceeds(0.19D, 0.2D));
        assertFalse(EntityBoneSerpent.struggleSucceeds(0.2D, 0.2D));
    }
}

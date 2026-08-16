package org.fentanylsolutions.mobrewind.common.entity;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EntityHummingbirdContractTest {

    @Test
    public void feederOnlyDrainsAfterThreePollinationsAndWinningRoll() {
        assertFalse(EntityHummingbird.shouldDrainFeeder(2, 0));
        assertFalse(EntityHummingbird.shouldDrainFeeder(3, 1));
        assertTrue(EntityHummingbird.shouldDrainFeeder(3, 0));
        assertTrue(EntityHummingbird.shouldDrainFeeder(20, 0));
    }
}

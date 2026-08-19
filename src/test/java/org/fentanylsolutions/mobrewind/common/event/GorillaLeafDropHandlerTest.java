package org.fentanylsolutions.mobrewind.common.event;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class GorillaLeafDropHandlerTest {

    @Test
    public void fortuneMatchesPinnedGlobalLootModifier() {
        assertEquals(200, GorillaLeafDropHandler.bananaDropRarity(200, 0));
        assertEquals(180, GorillaLeafDropHandler.bananaDropRarity(200, 1));
        assertEquals(140, GorillaLeafDropHandler.bananaDropRarity(200, 3));
        assertEquals(0, GorillaLeafDropHandler.bananaDropRarity(200, 10));
        assertEquals(0, GorillaLeafDropHandler.bananaDropRarity(0, 0));
    }
}

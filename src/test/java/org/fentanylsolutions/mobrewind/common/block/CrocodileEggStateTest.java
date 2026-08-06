package org.fentanylsolutions.mobrewind.common.block;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class CrocodileEggStateTest {

    @Test
    public void allTwelveStatesRoundTrip() {
        for (int hatch = 0; hatch <= 2; ++hatch) {
            for (int eggs = 1; eggs <= 4; ++eggs) {
                int metadata = BlockCrocodileEgg.metadata(hatch, eggs);
                assertEquals(hatch, BlockCrocodileEgg.getHatch(metadata));
                assertEquals(eggs, BlockCrocodileEgg.getEggCount(metadata));
            }
        }
    }

    @Test
    public void valuesAreClampedToMetadataContract() {
        assertEquals(0, BlockCrocodileEgg.metadata(-1, 0));
        assertEquals(11, BlockCrocodileEgg.metadata(3, 5));
    }
}

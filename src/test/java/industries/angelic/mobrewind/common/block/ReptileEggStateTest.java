package industries.angelic.mobrewind.common.block;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ReptileEggStateTest {

    @Test
    public void allTwelveStatesRoundTrip() {
        for (int hatch = 0; hatch <= 2; ++hatch) {
            for (int eggs = 1; eggs <= 4; ++eggs) {
                int metadata = BlockReptileEgg.metadata(hatch, eggs);
                assertEquals(hatch, BlockReptileEgg.getHatch(metadata));
                assertEquals(eggs, BlockReptileEgg.getEggCount(metadata));
            }
        }
    }

    @Test
    public void valuesAreClampedToMetadataContract() {
        assertEquals(0, BlockReptileEgg.metadata(-1, 0));
        assertEquals(11, BlockReptileEgg.metadata(3, 5));
    }
}

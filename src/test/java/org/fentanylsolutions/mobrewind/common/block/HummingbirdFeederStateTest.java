package org.fentanylsolutions.mobrewind.common.block;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.util.AxisAlignedBB;

import org.junit.Test;

public class HummingbirdFeederStateTest {

    @Test
    public void allEightMetadataStatesRoundTrip() {
        for (int contents = 0; contents <= 3; ++contents) {
            for (boolean hanging : new boolean[] { false, true }) {
                int metadata = BlockHummingbirdFeeder.metadata(contents, hanging);
                assertEquals(contents, BlockHummingbirdFeeder.getContents(metadata));
                assertEquals(hanging, BlockHummingbirdFeeder.isHanging(metadata));
            }
        }
    }

    @Test
    public void waterAndSugarFillInEitherOrder() {
        assertEquals(1, BlockHummingbirdFeeder.nextContents(0, false, true));
        assertEquals(2, BlockHummingbirdFeeder.nextContents(0, true, false));
        assertEquals(3, BlockHummingbirdFeeder.nextContents(1, true, false));
        assertEquals(3, BlockHummingbirdFeeder.nextContents(2, false, true));
        assertEquals(-1, BlockHummingbirdFeeder.nextContents(3, true, true));
    }

    @Test
    public void metadataClampCannotCorruptHangingBit() {
        int metadata = BlockHummingbirdFeeder.metadata(9, true);
        assertEquals(3, BlockHummingbirdFeeder.getContents(metadata));
        assertTrue(BlockHummingbirdFeeder.isHanging(metadata));
        assertFalse(BlockHummingbirdFeeder.isHanging(BlockHummingbirdFeeder.metadata(-1, false)));
    }

    @Test
    public void waterAndNectarUseTheLiquidRenderPath() {
        assertFalse(BlockHummingbirdFeeder.hasLiquid(BlockHummingbirdFeeder.metadata(0, false)));
        assertTrue(BlockHummingbirdFeeder.hasLiquid(BlockHummingbirdFeeder.metadata(1, false)));
        assertFalse(BlockHummingbirdFeeder.hasNectar(BlockHummingbirdFeeder.metadata(1, true)));
        assertFalse(BlockHummingbirdFeeder.hasLiquid(BlockHummingbirdFeeder.metadata(2, true)));
        assertTrue(BlockHummingbirdFeeder.hasLiquid(BlockHummingbirdFeeder.metadata(3, true)));
        assertTrue(BlockHummingbirdFeeder.hasNectar(BlockHummingbirdFeeder.metadata(3, false)));
    }

    @Test
    public void narrowCenterPostsSupportFloorAndHangingPlacement() {
        AxisAlignedBB fencePost = AxisAlignedBB.getBoundingBox(0.375D, 1, 0.375D, 0.625D, 2.5D, 0.625D);
        assertTrue(BlockHummingbirdFeeder.collisionSupportsCenter(fencePost, 0.5D, 1, 0.5D, false));
        assertTrue(BlockHummingbirdFeeder.collisionSupportsCenter(fencePost, 0.5D, 2, 0.5D, true));

        AxisAlignedBB edgeOnly = AxisAlignedBB.getBoundingBox(0, 1, 0, 0.25D, 2, 1);
        assertFalse(BlockHummingbirdFeeder.collisionSupportsCenter(edgeOnly, 0.5D, 1, 0.5D, false));
    }
}

package org.fentanylsolutions.mobrewind.common.block;

import static org.junit.Assert.assertEquals;

import net.minecraft.util.ChunkCoordinates;

import org.junit.Test;

public class TileEntityHummingbirdFeederTest {

    @Test
    public void packedPoiCoordinatesRoundTripAcrossWorldLimits() {
        assertRoundTrip(0, 0, 0);
        assertRoundTrip(30_000_000, 255, -30_000_000);
        assertRoundTrip(-30_000_000, 1, 30_000_000);
    }

    private static void assertRoundTrip(int x, int y, int z) {
        ChunkCoordinates result = TileEntityHummingbirdFeeder
            .unpackPosition(TileEntityHummingbirdFeeder.packPosition(x, y, z));
        assertEquals(x, result.posX);
        assertEquals(y, result.posY);
        assertEquals(z, result.posZ);
    }
}

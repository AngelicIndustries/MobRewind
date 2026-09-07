package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Small-mob-safe material queries and metadata-aware surface heights without chunk loads. */
public final class StraddlerLiquids {

    public static boolean liquid(World w, int x, int y, int z) {
        if (!w.blockExists(x, y, z)) return false;
        Material m = w.getBlock(x, y, z)
            .getMaterial();
        return m == Material.water || m == Material.lava;
    }

    public static double depth(Entity e, Material m) {
        double top = Double.NEGATIVE_INFINITY;
        for (int x = MathHelper.floor_double(e.boundingBox.minX + .001); x
            <= MathHelper.floor_double(e.boundingBox.maxX - .001); x++)
            for (int z = MathHelper.floor_double(e.boundingBox.minZ + .001); z
                <= MathHelper.floor_double(e.boundingBox.maxZ - .001); z++)
                for (int y = Math.max(0, MathHelper.floor_double(e.boundingBox.minY)); y
                    <= Math.min(255, MathHelper.floor_double(e.boundingBox.maxY)); y++) {
                        if (!e.worldObj.blockExists(x, y, z) || e.worldObj.getBlock(x, y, z)
                            .getMaterial() != m) continue;
                        double surface = y + 1
                            - BlockLiquid.getLiquidHeightPercent(e.worldObj.getBlockMetadata(x, y, z));
                        if (e.worldObj.blockExists(x, y + 1, z) && e.worldObj.getBlock(x, y + 1, z)
                            .getMaterial() == m) surface = y + 1;
                        if (surface > e.boundingBox.minY && y < e.boundingBox.maxY) top = Math.max(top, surface);
                    }
        return Math.max(0, top - e.boundingBox.minY);
    }

    private StraddlerLiquids() {}
}

package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.api.tiger.TigerRegistry;

/** Block-only collision query shared by foliage-aware physics and navigation. Never edits terrain. */
public final class TigerFoliage {

    public static boolean passes(Block b, World w, int x, int y, int z) {
        return b.isLeaves(w, x, y, z) || TigerRegistry.bamboo(b);
    }

    public static List<AxisAlignedBB> collisions(EntityTiger a, AxisAlignedBB box) {
        List<AxisAlignedBB> out = new ArrayList<>();
        World w = a.worldObj;
        int x0 = MathHelper.floor_double(box.minX), x1 = MathHelper.floor_double(box.maxX + 1),
            y0 = Math.max(0, MathHelper.floor_double(box.minY) - 1),
            y1 = Math.min(256, MathHelper.floor_double(box.maxY + 1)), z0 = MathHelper.floor_double(box.minZ),
            z1 = MathHelper.floor_double(box.maxZ + 1);
        if ((long) (x1 - x0) * (y1 - y0) * (z1 - z0) > 4096) {
            out.add(box);
            return out;
        }
        for (int x = x0; x < x1; x++) for (int z = z0; z < z1; z++) {
            if (!w.blockExists(x, Math.max(1, y0), z)) {
                out.add(box);
                return out;
            }
            for (int y = y0; y < y1; y++) {
                Block b = w.getBlock(x, y, z);
                if (!passes(b, w, x, y, z)) b.addCollisionBoxesToList(w, x, y, z, box, out, a);
            }
        }
        return out;
    }

    private TigerFoliage() {}
}

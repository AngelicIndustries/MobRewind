package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;

/** Wading ground/shore paths, not a diving navigator; reuse the collision-tested amphibious solver. */
public final class ShoebillPathNavigator extends AmphibiousPathNavigator {

    private final World world;

    public ShoebillPathNavigator(EntityLiving bird, World world) {
        super(bird, world);
        this.world = world;
    }

    @Override
    public boolean isFluid(int x, int y, int z) {
        return world.getBlock(x, y, z)
            .getMaterial() == Material.water;
    }

    @Override
    public boolean clearWater(int x, int y, int z) {
        if (world.getBlock(x, y, z)
            .getMaterial() == Material.lava || isFluid(x, y + 1, z)) return false;
        if (world.isAirBlock(x, y, z) && isFluid(x, y - 1, z)) return false;
        return super.clearWater(x, y, z);
    }
}

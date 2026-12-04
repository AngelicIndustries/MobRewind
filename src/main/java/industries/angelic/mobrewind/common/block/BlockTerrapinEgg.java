/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import industries.angelic.mobrewind.common.entity.EntityTerrapin;

/**
 * Alex's Mobs' terrapin eggs: a reptile egg clutch whose young take after the parents its tile entity remembers, or
 * look as wild ones do when it remembers none.
 */
public final class BlockTerrapinEgg extends BlockReptileEgg {

    public BlockTerrapinEgg() {
        super("terrapin_egg", EntityTerrapin.class, (world, x, y, z) -> {
            EntityTerrapin baby = new EntityTerrapin(world);
            TileEntity tile = world.getTileEntity(x, y, z);
            if (tile instanceof TileEntityTerrapinEgg && ((TileEntityTerrapinEgg) tile).parent1 != null)
                ((TileEntityTerrapinEgg) tile).addAttributesToOffspring(baby, world.rand);
            else baby.randomizeLooks();
            return baby;
        });
    }

    @Override
    public boolean hasTileEntity(int metadata) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return new TileEntityTerrapinEgg();
    }
}

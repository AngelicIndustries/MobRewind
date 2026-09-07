/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;

public final class BlockStraddlite extends Block {

    public BlockStraddlite() {
        super(Material.rock);
        setBlockName("straddlite_block");
        setBlockTextureName("mobrewind:straddlite_block");
        setCreativeTab(CreativeTabs.tabBlock);
        setHardness(1);
        // Legacy setResistance multiplies by 3 and explosion queries divide by 5.
        setResistance(2000);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
    }
}

/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Alex's Mobs' bison fur block: nine bison furs, shaggy on top. */
public final class BlockBisonFur extends Block {

    private IIcon top;

    public BlockBisonFur() {
        super(Material.cloth);
        setBlockName("bison_fur_block");
        setBlockTextureName("mobrewind:bison_fur");
        setCreativeTab(CreativeTabs.tabBlock);
        setHardness(.8F);
        setStepSound(soundTypeCloth);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        super.registerBlockIcons(register);
        top = register.registerIcon("mobrewind:bison_fur_top");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 1 ? top : blockIcon;
    }
}

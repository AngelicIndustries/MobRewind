/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import java.awt.Color;
import java.util.Random;

import net.minecraft.block.BlockBreakable;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.world.IBlockAccess;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' rainbow glass: glowing glass whose colour drifts through the rainbow across space, by smooth noise of
 * where it stands, so a wall of it shows the whole spectrum. Alex's Mobs edges its faces with a frame where no rainbow
 * glass adjoins; this one shows the glass alone.
 */
public final class BlockRainbowGlass extends BlockBreakable {

    public BlockRainbowGlass() {
        super("mobrewind:rainbow_glass", Material.glass, false);
        setBlockName("rainbow_glass");
        setHardness(.2F);
        setLightLevel(11 / 15F);
        setStepSound(soundTypeGlass);
        setCreativeTab(CreativeTabs.tabDecorations);
    }

    @Override
    public int quantityDropped(Random random) {
        return 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
        return color(x, y, z);
    }

    /** In hand and in the inventory it runs through the colours. */
    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderColor(int meta) {
        return Color.HSBtoRGB((Minecraft.getSystemTime() % 6000L) / 6000F, 1, 1) & 0xFFFFFF;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getBlockColor() {
        return getRenderColor(0);
    }

    /** Alex's Mobs' {@code calculateGlassColor}: a hue from 3D noise at its spot, a fidelity of blocks apart. */
    public static int color(int x, int y, int z) {
        double f = MobConfig.rainbowGlassFidelity;
        float hue = (float) ((SimplexNoise.noise((x + f) / f, (y + f) / f, (z + f) / f) + 1) * .5);
        return Color.HSBtoRGB(hue, 1, 1) & 0xFFFFFF;
    }
}

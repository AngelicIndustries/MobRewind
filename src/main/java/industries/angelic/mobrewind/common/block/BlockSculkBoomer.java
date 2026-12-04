/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Alex's Mobs' sculk boomer: made of skreecher souls, it hears roars nearby and screams back, a ring of sound four
 * blocks out that hurts and throws back what it catches. Powered, it is locked and stays quiet. Its metadata: 1
 * powered, 2 open.
 * <p>
 * 1.7.10 has no vibrations: it hears the roars of Mob Rewind's own: a murmur's head turning on its quarry and a
 * skreecher clapping.
 */
public final class BlockSculkBoomer extends BlockContainer {

    static final int POWERED = 1, OPEN = 2;
    @SideOnly(Side.CLIENT)
    private IIcon top, bottom, closed, open, locked;

    public BlockSculkBoomer() {
        super(Material.rock);
        setBlockName("sculk_boomer");
        setHardness(3);
        setResistance(12);
        setStepSound(soundTypeStone);
        setCreativeTab(CreativeTabs.tabRedstone);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        top = register.registerIcon("mobrewind:skulk_boomer_top");
        bottom = Loader.isModLoaded("etfuturum") ? register.registerIcon("minecraft:sculk_catalyst_bottom") : top;
        closed = register.registerIcon("mobrewind:skulk_boomer_closed");
        open = register.registerIcon("mobrewind:skulk_boomer_open");
        locked = register.registerIcon("mobrewind:skulk_boomer_locked");
        blockIcon = closed;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (side == 1) return top;
        if (side == 0) return bottom;
        return (meta & POWERED) != 0 ? locked : (meta & OPEN) != 0 ? open : closed;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntitySculkBoomer();
    }

    @Override
    public int getRenderType() {
        return 0;
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        updatePower(world, x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        updatePower(world, x, y, z);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        updatePower(world, x, y, z);
    }

    private void updatePower(World world, int x, int y, int z) {
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        boolean powered = world.isBlockIndirectlyGettingPowered(x, y, z);
        if (powered != ((meta & POWERED) != 0))
            world.setBlockMetadataWithNotify(x, y, z, powered ? meta | POWERED : meta & ~POWERED, 3);
    }

    /** Its scream: a ring of particles running out from it. */
    @Override
    public boolean onBlockEventReceived(World world, int x, int y, int z, int id, int data) {
        if (id != 1) return super.onBlockEventReceived(world, x, y, z, id, data);
        if (world.isRemote) for (int i = 0; i < 32; i++) {
            double angle = i * Math.PI * 2 / 32;
            world.spawnParticle("cloud", x + .5, y + .5, z + .5, Math.cos(angle) * .35, 0, Math.sin(angle) * .35);
        }
        return true;
    }

    /** A roar at a spot: every unlocked boomer within eight blocks that it isn't muffled from screams. */
    public static void hear(World world, double x, double y, double z) {
        if (world.isRemote) return;
        for (Object o : world.loadedTileEntityList) {
            if (!(o instanceof TileEntitySculkBoomer)) continue;
            TileEntitySculkBoomer boomer = (TileEntitySculkBoomer) o;
            double dx = boomer.xCoord + .5 - x, dy = boomer.yCoord + .5 - y, dz = boomer.zCoord + .5 - z;
            if (dx * dx + dy * dy + dz * dz <= 64) boomer.hear(x, y, z);
        }
    }
}

/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.block;

import java.util.Random;

import net.minecraft.block.BlockGlass;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.mobrewind.api.voidworm.VoidWormActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.voidworm.VoidWormRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Four-stage temporary loot refuge; metadata0..3 age and bit4 slow decay. */
public final class BlockEnderResidue extends BlockGlass {

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public BlockEnderResidue() {
        super(Material.glass, false);
        setBlockName("ender_residue");
        setHardness(.2F);
        setStepSound(soundTypeGlass);
        setLightLevel(.2F);
        setTickRandomly(true);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        icons = new IIcon[4];
        for (int i = 0; i < 4; i++) icons[i] = r.registerIcon("mobrewind:ender_residue_" + i);
        blockIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[meta & 3];
    }

    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    protected boolean canSilkHarvest() {
        return false;
    }

    @Override
    public boolean canSilkHarvest(World world, EntityPlayer player, int x, int y, int z, int meta) {
        return false;
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        return null;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (!world.isRemote) world.scheduleBlockUpdate(x, y, z, this, 20 + world.rand.nextInt(21));
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote || !VoidWormRegistry.loaded(world, x, y, z) || world.getBlock(x, y, z) != this) return;
        int metadata = world.getBlockMetadata(x, y, z);
        if (random.nextInt((metadata & 4) != 0 ? 15 : 5) == 0) {
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                int nx = x + dir.offsetX, ny = y + dir.offsetY, nz = z + dir.offsetZ;
                if (VoidWormRegistry.loaded(world, nx, ny, nz) && world.getBlock(nx, ny, nz) == this) {
                    age(world, nx, ny, nz, world.getBlockMetadata(nx, ny, nz));
                    if (world.getBlock(nx, ny, nz) == this)
                        world.scheduleBlockUpdate(nx, ny, nz, this, 20 + random.nextInt(21));
                }
            }
            age(world, x, y, z, metadata);
        }
        if (world.getBlock(x, y, z) == this) world.scheduleBlockUpdate(x, y, z, this, 20 + random.nextInt(21));
    }

    private void age(World world, int x, int y, int z, int metadata) {
        if (!VoidWormRegistry.permit(Kind.DECAY_RESIDUE, world, null, null, x, y, z, null)
            || !VoidWormRegistry.loaded(world, x, y, z)
            || world.getBlock(x, y, z) != this
            || world.getBlockMetadata(x, y, z) != metadata) return;
        if ((metadata & 3) == 3) world.setBlockToAir(x, y, z);
        else world.setBlockMetadataWithNotify(x, y, z, (metadata & 4) | ((metadata & 3) + 1), 2);
    }
}

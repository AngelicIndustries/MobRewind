/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.leafcutter.LeafcutterRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityLeafcutterAnt;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class BlockLeafcutterAntChamber extends Block {

    private IIcon fungal;

    public BlockLeafcutterAntChamber() {
        super(Material.ground);
        setBlockName("leafcutter_ant_chamber");
        setHardness(1.3F);
        setStepSound(soundTypeGravel);
        setTickRandomly(true);
        setCreativeTab(CreativeTabs.tabDecorations);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        blockIcon = r.registerIcon("mobrewind:leafcutter_ant_chamber");
        fungal = r.registerIcon("mobrewind:leafcutter_ant_chamber_fungus");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return meta == 5 ? fungal : blockIcon;
    }

    public static double pupaChance(int fortune) {
        return fortune <= 0 ? .1 : fortune == 1 ? 1D / 7 : fortune == 2 ? .25 : 1;
    }

    @Override
    public Item getItemDropped(int meta, Random r, int fortune) {
        return r.nextDouble() < pupaChance(fortune) ? ModItems.LEAFCUTTER_ANT_PUPA : Item.getItemFromBlock(this);
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public void harvestBlock(World w, EntityPlayer p, int x, int y, int z, int meta) {
        super.harvestBlock(w, p, x, y, z, meta);
        if (!w.isRemote) angerNearby(w, p, x, y, z);
    }

    public static void angerNearby(World w, EntityPlayer p, int x, int y, int z) {
        if (w.isRemote || p == null) return;
        for (Object o : w.getEntitiesWithinAABB(
            EntityLeafcutterAnt.class,
            AxisAlignedBB.getBoundingBox(x - 20, y - 6, z - 20, x + 21, y + 7, z + 21)))
            ((EntityLeafcutterAnt) o).angerAt(p);
        for (TileEntityLeafcutterAnthill h : TileEntityLeafcutterAnthill.nearby(w, x, y, z, 50)) h.angerAnts(p, false);
    }

    public static boolean calmed(World w, int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++)
            for (int dz = -1; dz <= 1; dz++) if (LeafcutterRegistry.shroomlight(w, x + dx, y + dy, z + dz)) return true;
        return false;
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (w.getBlockMetadata(x, y, z) != 5) return false;
        if (w.isRemote) return true;
        LeafcutterWorldData data = LeafcutterWorldData.get(w);
        if (!data.lock(x, y, z)) return false;
        try {
            if (!LeafcutterRegistry.permit(Kind.HARVEST_FUNGUS, w, p, null, x, y, z, p.getHeldItem())
                || !p.isEntityAlive()
                || p.worldObj != w
                || w.getBlock(x, y, z) != this
                || w.getBlockMetadata(x, y, z) != 5) return false;
            if (!w.setBlockMetadataWithNotify(x, y, z, 0, 3)) return false;
            if (w.getGameRules()
                .getGameRuleBooleanValue("doTileDrops"))
                LeafcutterWorldData.queueItem(w, x + .5, y + .5, z + .5, new ItemStack(ModItems.GONGYLIDIA));
            if (!calmed(w, x, y, z)) angerNearby(w, p, x, y, z);
            if (w.getBlock(x, y, z) == this && w.rand.nextBoolean()) {
                ForgeDirection d = w.getBlock(x, y + 1, z) == ModBlocks.LEAFCUTTER_ANTHILL ? ForgeDirection.DOWN
                    : ForgeDirection.getOrientation(w.rand.nextInt(6));
                int a = x + d.offsetX, b = y + d.offsetY, c = z + d.offsetZ;
                if (b > 0 && LeafcutterRegistry.soil(w, a, b, c)
                    && !w.canBlockSeeTheSky(a, b, c)
                    && w.getTileEntity(a, b, c) == null) {
                    Block old = w.getBlock(a, b, c);
                    int meta = w.getBlockMetadata(a, b, c);
                    if (LeafcutterRegistry.permit(Kind.SPREAD, w, p, null, a, b, c, null) && w.getBlock(x, y, z) == this
                        && w.getBlock(a, b, c) == old
                        && w.getBlockMetadata(a, b, c) == meta
                        && w.getTileEntity(a, b, c) == null) w.setBlock(a, b, c, this, 0, 3);
                }
            }
            return true;
        } finally {
            data.unlock(x, y, z);
        }
    }

    @Override
    public void updateTick(World w, int x, int y, int z, Random r) {
        if (w.isRemote || !w.checkChunksExist(x - 3, y, z - 3, x + 3, y + 1, z + 3)
            || w.getBlock(x, y, z) != this
            || !w.canBlockSeeTheSky(x, y + 1, z)) return;
        int meta = w.getBlockMetadata(x, y, z);
        if (LeafcutterRegistry.permit(Kind.SPREAD, w, null, null, x, y, z, null) && w.getBlock(x, y, z) == this
            && w.getBlockMetadata(x, y, z) == meta
            && w.canBlockSeeTheSky(x, y + 1, z)) w.setBlock(x, y, z, Blocks.dirt, 0, 3);
    }
}

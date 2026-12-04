/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import java.util.List;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.common.MobRewindGuiHandler;

/**
 * Alex's Mobs' transmutation table: a farseer's arms holding a nether star over obsidian. It turns a stack of one thing
 * into another for a little experience. Its metadata is the way its placer faced: 0 south, 1 west, 2 north, 3 east.
 */
public final class BlockTransmutationTable extends BlockContainer {

    public BlockTransmutationTable() {
        super(Material.rock);
        setBlockName("transmutation_table");
        setHardness(1);
        setResistance(1);
        setStepSound(soundTypeStone);
        setLightLevel(2 / 15F);
        setHarvestLevel("pickaxe", 0);
        setCreativeTab(CreativeTabs.tabDecorations);
        setBlockBounds(1 / 16F, 0, 1 / 16F, 15 / 16F, 1, 15 / 16F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        blockIcon = register.registerIcon("obsidian");
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityTransmutationTable();
    }

    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        world.setBlockMetadataWithNotify(x, y, z, MathHelper.floor_double(placer.rotationYaw * 4 / 360 + .5) & 3, 2);
    }

    /** Its base, and its arms across the way its placer faced. */
    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB mask, List list,
        Entity entity) {
        add(
            mask,
            list,
            AxisAlignedBB.getBoundingBox(x + 1 / 16D, y, z + 1 / 16D, x + 15 / 16D, y + 5 / 16D, z + 15 / 16D));
        if ((world.getBlockMetadata(x, y, z) & 1) == 0) add(
            mask,
            list,
            AxisAlignedBB.getBoundingBox(x + 1 / 16D, y + 5 / 16D, z + 5.5 / 16D, x + 15 / 16D, y + 1, z + 10.5 / 16D));
        else add(
            mask,
            list,
            AxisAlignedBB.getBoundingBox(x + 5.5 / 16D, y + 5 / 16D, z + 1 / 16D, x + 10.5 / 16D, y + 1, z + 15 / 16D));
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static void add(AxisAlignedBB mask, List list, AxisAlignedBB box) {
        if (mask.intersectsWith(box)) list.add(box);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        setBlockBounds(1 / 16F, 0, 1 / 16F, 15 / 16F, 1, 15 / 16F);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        if (world.isRemote) return true;
        player.openGui(MobRewind.instance, MobRewindGuiHandler.TRANSMUTATION_TABLE, world, x, y, z);
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityTransmutationTable && player instanceof EntityPlayerMP)
            ((TileEntityTransmutationTable) tile).sendPossibilitiesTo((EntityPlayerMP) player);
        return true;
    }
}

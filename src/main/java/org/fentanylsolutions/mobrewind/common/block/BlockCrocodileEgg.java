/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.block;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.BiomeDictionary;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.crocodile.CrocodileHabitatRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class BlockCrocodileEgg extends Block {

    private IIcon normalIcon;
    private IIcon slightlyCrackedIcon;
    private IIcon veryCrackedIcon;
    private int renderType;

    public BlockCrocodileEgg() {
        super(Material.sand);
        setBlockName("crocodile_egg");
        setHardness(0.5F);
        setStepSound(soundTypeMetal);
        setTickRandomly(true);
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabDecorations);
        setBlockBounds(3 / 16F, 0, 3 / 16F, 12 / 16F, 7 / 16F, 12 / 16F);
    }

    public void setEggRenderType(int value) {
        renderType = value;
    }

    @Override
    public int getRenderType() {
        return renderType;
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
    public int getRenderBlockPass() {
        return 0;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        int eggs = getEggCount(world.getBlockMetadata(x, y, z));
        if (eggs == 1) setBlockBounds(3 / 16F, 0, 3 / 16F, 12 / 16F, 7 / 16F, 12 / 16F);
        else setBlockBounds(1 / 16F, 0, 1 / 16F, 15 / 16F, 7 / 16F, 15 / 16F);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getSelectedBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        normalIcon = register.registerIcon(MobRewind.MODID + ":crocodile_egg");
        slightlyCrackedIcon = register.registerIcon(MobRewind.MODID + ":crocodile_egg_slightly_cracked");
        veryCrackedIcon = register.registerIcon(MobRewind.MODID + ":crocodile_egg_very_cracked");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        switch (getHatch(metadata)) {
            case 1:
                return slightlyCrackedIcon;
            case 2:
                return veryCrackedIcon;
            default:
                return normalIcon;
        }
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (world.isRemote || !isProperHabitat(world, x, y - 1, z) || !canGrow(world, random)) return;
        int metadata = world.getBlockMetadata(x, y, z);
        int hatch = getHatch(metadata);
        int eggs = getEggCount(metadata);
        if (hatch < 2) {
            world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "dig.stone", 0.7F, 0.9F + random.nextFloat() * 0.2F);
            world.setBlockMetadataWithNotify(x, y, z, metadata(hatch + 1, eggs), 3);
            return;
        }
        world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "random.glass", 0.7F, 0.9F + random.nextFloat() * 0.2F);
        world.setBlockToAir(x, y, z);
        EntityPlayer closest = world.getClosestPlayer(x + 0.5D, y + 0.5D, z + 0.5D, 20);
        boolean desert = BiomeDictionary.isBiomeOfType(world.getBiomeGenForCoords(x, z), BiomeDictionary.Type.SANDY);
        for (int i = 0; i < eggs; ++i) {
            EntityCrocodile baby = new EntityCrocodile(world);
            baby.setGrowingAge(-24000);
            baby.setDesert(desert);
            baby.setHomeArea(x, y, z, 20);
            baby.setLocationAndAngles(x + 0.3D + i * 0.2D, y, z + 0.3D, 0, 0);
            if (closest != null) {
                baby.setTamed(true);
                baby.func_152115_b(
                    closest.getUniqueID()
                        .toString());
                baby.setSitting(true);
            }
            world.spawnEntityInWorld(baby);
        }
    }

    private static boolean canGrow(World world, Random random) {
        float angle = world.getCelestialAngle(1);
        return angle > 0.65F && angle < 0.8F || random.nextInt(15) == 0;
    }

    @Override
    public void onEntityWalking(World world, int x, int y, int z, Entity entity) {
        tryTrample(world, x, y, z, entity, 100);
        super.onEntityWalking(world, x, y, z, entity);
    }

    @Override
    public void onFallenUpon(World world, int x, int y, int z, Entity entity, float distance) {
        if (!(entity instanceof EntityZombie)) tryTrample(world, x, y, z, entity, 3);
        super.onFallenUpon(world, x, y, z, entity, distance);
    }

    private void tryTrample(World world, int x, int y, int z, Entity trampler, int chance) {
        if (world.isRemote || !canTrample(world, trampler) || world.rand.nextInt(chance) != 0) return;
        if (trampler instanceof EntityLivingBase) alertParents(world, x, y, z, (EntityLivingBase) trampler);
        removeOneEgg(world, x, y, z);
    }

    private static boolean canTrample(World world, Entity trampler) {
        if (trampler instanceof EntityCrocodile
            || trampler instanceof org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus
            || trampler instanceof EntityBat
            || !(trampler instanceof EntityLivingBase)) {
            return false;
        }
        return trampler instanceof EntityPlayer || world.getGameRules()
            .getGameRuleBooleanValue("mobGriefing");
    }

    private static void alertParents(World world, int x, int y, int z, EntityLivingBase trampler) {
        AxisAlignedBB range = AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1)
            .expand(25, 25, 25);
        @SuppressWarnings("unchecked")
        List<EntityCrocodile> crocodiles = world.getEntitiesWithinAABB(EntityCrocodile.class, range);
        for (EntityCrocodile crocodile : crocodiles) {
            if (!crocodile.isEntityAlive()) continue;
            if (crocodile.isTamed() && crocodile.func_152114_e(trampler)) continue;
            crocodile.setAttackTarget(trampler);
        }
    }

    private static void removeOneEgg(World world, int x, int y, int z) {
        int metadata = world.getBlockMetadata(x, y, z);
        int eggs = getEggCount(metadata);
        world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "random.glass", 0.7F, 0.9F + world.rand.nextFloat() * 0.2F);
        if (eggs <= 1) world.setBlockToAir(x, y, z);
        else world.setBlockMetadataWithNotify(x, y, z, metadata(getHatch(metadata), eggs - 1), 3);
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        int oldMetadata = world.getBlockMetadata(x, y, z);
        int eggs = getEggCount(oldMetadata);
        if (player.capabilities.isCreativeMode || eggs <= 1) return world.setBlockToAir(x, y, z);
        return world.setBlockMetadataWithNotify(x, y, z, metadata(getHatch(oldMetadata), eggs - 1), 3);
    }

    @Override
    public int quantityDropped(int metadata, int fortune, Random random) {
        return 0;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @Override
    public Item getItemDropped(int metadata, Random random, int fortune) {
        return Item.getItemFromBlock(this);
    }

    @Override
    public int damageDropped(int metadata) {
        return 0;
    }

    public static boolean isProperHabitat(World world, int x, int y, int z) {
        return world.blockExists(x, y, z) && CrocodileHabitatRegistry.isHabitat(world, x, y, z);
    }

    public static int metadata(int hatch, int eggs) {
        return Math.max(0, Math.min(2, hatch)) * 4 + Math.max(0, Math.min(3, eggs - 1));
    }

    public static int getHatch(int metadata) {
        return Math.max(0, Math.min(2, metadata / 4));
    }

    public static int getEggCount(int metadata) {
        return Math.max(1, Math.min(4, metadata % 4 + 1));
    }
}

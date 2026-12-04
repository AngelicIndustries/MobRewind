/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.common.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.crocodile.CrocodileHabitatRegistry;

/**
 * Alex's Mobs' reptile eggs: a clutch of up to four that cracks in two steps, mostly around dawn, on fitting ground,
 * and hatches babies, tamed to a player nearby if they can be. Trampling them sets tameable parents on the trampler.
 */
public class BlockReptileEgg extends Block {

    /** Makes one baby to hatch from an egg at x, y, z. */
    public interface Hatchling {

        EntityAgeable hatch(World world, int x, int y, int z);
    }

    private final String name;
    private final Class<? extends EntityLiving> parent;
    private final Hatchling hatchling;
    private IIcon normalIcon;
    private IIcon slightlyCrackedIcon;
    private IIcon veryCrackedIcon;
    private int renderType;

    public BlockReptileEgg(String name, Class<? extends EntityLiving> parent, Hatchling hatchling) {
        super(Material.sand);
        this.name = name;
        this.parent = parent;
        this.hatchling = hatchling;
        setBlockName(name);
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
        normalIcon = register.registerIcon(MobRewind.MODID + ":" + name);
        slightlyCrackedIcon = register.registerIcon(MobRewind.MODID + ":" + name + "_slightly_cracked");
        veryCrackedIcon = register.registerIcon(MobRewind.MODID + ":" + name + "_very_cracked");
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
        // The babies hatch while the block, and any tile entity with what they inherit, is still there.
        EntityAgeable[] babies = new EntityAgeable[eggs];
        for (int i = 0; i < eggs; ++i) babies[i] = hatchling.hatch(world, x, y, z);
        world.setBlockToAir(x, y, z);
        EntityPlayer closest = world.getClosestPlayer(x + 0.5D, y + 0.5D, z + 0.5D, 20);
        for (int i = 0; i < eggs; ++i) {
            EntityAgeable baby = babies[i];
            baby.setGrowingAge(-24000);
            baby.setHomeArea(x, y, z, 20);
            baby.setLocationAndAngles(x + 0.3D + i * 0.2D, y, z + 0.3D, 0, 0);
            if (closest != null && baby instanceof EntityTameable) {
                EntityTameable tame = (EntityTameable) baby;
                tame.setTamed(true);
                tame.func_152115_b(
                    closest.getUniqueID()
                        .toString());
                tame.setSitting(true);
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

    private boolean canTrample(World world, Entity trampler) {
        if (parent.isInstance(trampler) || trampler instanceof industries.angelic.mobrewind.common.entity.EntityPlatypus
            || trampler instanceof EntityBat
            || !(trampler instanceof EntityLivingBase)) {
            return false;
        }
        return trampler instanceof EntityPlayer || world.getGameRules()
            .getGameRuleBooleanValue("mobGriefing");
    }

    private void alertParents(World world, int x, int y, int z, EntityLivingBase trampler) {
        AxisAlignedBB range = AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1)
            .expand(25, 25, 25);
        for (Object o : world.getEntitiesWithinAABB(parent, range)) {
            if (!(o instanceof EntityTameable)) continue;
            EntityTameable reptile = (EntityTameable) o;
            if (!reptile.isEntityAlive()) continue;
            if (reptile.isTamed() && reptile.func_152114_e(trampler)) continue;
            reptile.setAttackTarget(trampler);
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

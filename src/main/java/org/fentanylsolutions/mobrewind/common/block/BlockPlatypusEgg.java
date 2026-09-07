/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.block;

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
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

import org.fentanylsolutions.mobrewind.api.platypus.PlatypusActionEvent;
import org.fentanylsolutions.mobrewind.api.platypus.PlatypusActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.platypus.PlatypusRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;
import org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Each successful hatch commits one egg, retaining the rest across protection or spawn vetoes. */
public final class BlockPlatypusEgg extends Block {

    private static final ThreadLocal<Boolean> CHANGING = new ThreadLocal<>();
    private IIcon[] icons;
    private int renderType;

    public BlockPlatypusEgg() {
        super(Material.sand);
        setBlockName("platypus_egg");
        setHardness(.5F);
        setStepSound(soundTypeMetal);
        setTickRandomly(true);
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabDecorations);
        setBlockBounds(3 / 16F, 0, 3 / 16F, 12 / 16F, 7 / 16F, 12 / 16F);
    }

    public void setEggRenderType(int type) {
        renderType = type;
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
    public void setBlockBoundsBasedOnState(IBlockAccess w, int x, int y, int z) {
        if (eggs(w.getBlockMetadata(x, y, z)) == 1) setBlockBounds(3 / 16F, 0, 3 / 16F, 12 / 16F, 7 / 16F, 12 / 16F);
        else setBlockBounds(1 / 16F, 0, 1 / 16F, 15 / 16F, 7 / 16F, 15 / 16F);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) {
        setBlockBoundsBasedOnState(w, x, y, z);
        return super.getCollisionBoundingBoxFromPool(w, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World w, int x, int y, int z) {
        setBlockBoundsBasedOnState(w, x, y, z);
        return super.getSelectedBoundingBoxFromPool(w, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        icons = new IIcon[] { r.registerIcon("mobrewind:platypus_eggs"),
            r.registerIcon("mobrewind:platypus_eggs_slightly_cracked"),
            r.registerIcon("mobrewind:platypus_eggs_very_cracked") };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[hatch(meta)];
    }

    public static int metadata(int hatch, int eggs) {
        return Math.max(0, Math.min(2, hatch)) * 4 + Math.max(1, Math.min(4, eggs)) - 1;
    }

    public static int eggs(int meta) {
        return (meta & 3) + 1;
    }

    public static int hatch(int meta) {
        return Math.min(2, (meta & 15) / 4);
    }

    public static boolean growNow(World w, Random r) {
        float angle = w.getCelestialAngle(1);
        return angle > .65 && angle < .8 || r.nextInt(15) == 0;
    }

    @Override
    public void updateTick(World w, int x, int y, int z, Random r) {
        if (w.isRemote || Boolean.TRUE.equals(CHANGING.get())
            || w.getBlock(x, y, z) != this
            || !PlatypusRegistry.isEggHabitat(w, x, y - 1, z)
            || !growNow(w, r)) return;
        CHANGING.set(true);
        try {
            int meta = w.getBlockMetadata(x, y, z), stage = hatch(meta), count = eggs(meta);
            if (stage < 2) {
                if (!MinecraftForge.EVENT_BUS.post(new PlatypusActionEvent(Kind.HATCH, w, null, null, x, y, z, null))
                    && w.getBlock(x, y, z) == this
                    && w.getBlockMetadata(x, y, z) == meta) {
                    w.setBlockMetadataWithNotify(x, y, z, metadata(stage + 1, count), 3);
                    sound(w, x, y, z, "dig.stone");
                }
                return;
            }
            for (int i = 0; i < count; i++) {
                if (w.getBlock(x, y, z) != this) break;
                int current = w.getBlockMetadata(x, y, z);
                EntityPlatypus baby = new EntityPlatypus(w);
                baby.setGrowingAge(-24000);
                baby.setHomeArea(x, y, z, 20);
                baby.setLocationAndAngles(x + .3 + i * .2, y + .45, z + .3, 0, 0);
                if (!w.checkChunksExist(x - 1, y, z - 1, x + 2, y + 2, z + 2)
                    || !w.getCollidingBoundingBoxes(baby, baby.boundingBox)
                        .isEmpty()
                    || MinecraftForge.EVENT_BUS.post(new PlatypusActionEvent(Kind.HATCH, w, null, baby, x, y, z, null))
                    || w.getBlock(x, y, z) != this
                    || w.getBlockMetadata(x, y, z) != current) break;
                if (!w.spawnEntityInWorld(baby) || baby.isDead
                    || baby.worldObj != w
                    || baby.getDistanceSq(x + .3 + i * .2, y + .45, z + .3) > .01
                    || w.getBlock(x, y, z) != this
                    || w.getBlockMetadata(x, y, z) != current) {
                    baby.setDead();
                    break;
                }
                boolean committed = eggs(current) == 1 ? w.setBlockToAir(x, y, z)
                    : w.setBlockMetadataWithNotify(x, y, z, metadata(2, eggs(current) - 1), 3);
                if (!committed) {
                    baby.setDead();
                    break;
                }
                sound(w, x, y, z, "random.glass");
            }
        } finally {
            CHANGING.remove();
        }
    }

    public static boolean lay(EntityPlatypus p, int x, int y, int z, int count) {
        World w = p.worldObj;
        if (w.isRemote || Boolean.TRUE.equals(CHANGING.get())
            || !p.hasEgg()
            || !p.isEntityAlive()
            || !w.blockExists(x, y, z)
            || !w.isAirBlock(x, y, z)
            || !PlatypusRegistry.isEggHabitat(w, x, y - 1, z)) return false;
        CHANGING.set(true);
        try {
            if (!p.allowed(Kind.LAY, null, x, y, z, null) || !p.isEntityAlive()
                || !p.hasEgg()
                || !w.isAirBlock(x, y, z)) return false;
            BlockSnapshot snapshot = BlockSnapshot.getBlockSnapshot(w, x, y, z);
            int meta = metadata(0, count);
            if (!w.setBlock(x, y, z, ModBlocks.PLATYPUS_EGG, meta, 2)) return false;
            EntityPlayer player = FakePlayerFactory.getMinecraft((WorldServer) w);
            boolean canceled = ForgeEventFactory.onPlayerBlockPlace(player, snapshot, ForgeDirection.UP)
                .isCanceled();
            if (canceled || !p.isEntityAlive()
                || !p.hasEgg()
                || w.getBlock(x, y, z) != ModBlocks.PLATYPUS_EGG
                || w.getBlockMetadata(x, y, z) != meta) {
                if (w.getBlock(x, y, z) == ModBlocks.PLATYPUS_EGG && w.getBlockMetadata(x, y, z) == meta)
                    snapshot.restore(true, false);
                return false;
            }
            w.notifyBlockChange(x, y, z, ModBlocks.PLATYPUS_EGG);
            sound(w, x, y, z, "dig.stone");
            return true;
        } finally {
            CHANGING.remove();
        }
    }

    public boolean stackEgg(World w, EntityPlayer player, ItemStack stack, int x, int y, int z, int side) {
        if (w.isRemote) return true;
        if (Boolean.TRUE.equals(CHANGING.get()) || stack == null
            || stack.stackSize < 1
            || w.getBlock(x, y, z) != this
            || !w.canMineBlock(player, x, y, z)
            || !player.canPlayerEdit(x, y, z, side, stack)) return false;
        int meta = w.getBlockMetadata(x, y, z);
        if (eggs(meta) >= 4) return false;
        ItemStack before = stack.copy();
        CHANGING.set(true);
        try {
            if (MinecraftForge.EVENT_BUS.post(new PlatypusActionEvent(Kind.LAY, w, player, null, x, y, z, stack))
                || player.getHeldItem() != stack
                || !ItemStack.areItemStacksEqual(before, stack)
                || w.getBlock(x, y, z) != this
                || w.getBlockMetadata(x, y, z) != meta) return false;
            BlockSnapshot snapshot = BlockSnapshot.getBlockSnapshot(w, x, y, z);
            int next = metadata(hatch(meta), eggs(meta) + 1);
            if (!w.setBlockMetadataWithNotify(x, y, z, next, 2)) return false;
            if (ForgeEventFactory.onPlayerBlockPlace(player, snapshot, ForgeDirection.getOrientation(side))
                .isCanceled() || player.getHeldItem() != stack
                || !ItemStack.areItemStacksEqual(before, stack)
                || w.getBlock(x, y, z) != this
                || w.getBlockMetadata(x, y, z) != next) {
                if (w.getBlock(x, y, z) == this && w.getBlockMetadata(x, y, z) == next) snapshot.restore(true, false);
                return false;
            }
            if (!player.capabilities.isCreativeMode) --stack.stackSize;
            w.markBlockForUpdate(x, y, z);
            sound(w, x, y, z, "dig.stone");
            return true;
        } finally {
            CHANGING.remove();
        }
    }

    @Override
    public void onEntityWalking(World w, int x, int y, int z, Entity e) {
        trample(w, x, y, z, e, 100);
        super.onEntityWalking(w, x, y, z, e);
    }

    @Override
    public void onFallenUpon(World w, int x, int y, int z, Entity e, float distance) {
        if (!(e instanceof EntityZombie)) trample(w, x, y, z, e, 3);
        super.onFallenUpon(w, x, y, z, e, distance);
    }

    public static boolean canTrample(World w, Entity e) {
        return e instanceof EntityLivingBase && !(e instanceof EntityPlatypus)
            && !(e instanceof EntityCrocodile)
            && !(e instanceof EntityBat)
            && (e instanceof EntityPlayer || w.getGameRules()
                .getGameRuleBooleanValue("mobGriefing"));
    }

    public boolean trample(World w, int x, int y, int z, Entity e, int chance) {
        if (w.isRemote || Boolean.TRUE.equals(CHANGING.get())
            || w.getBlock(x, y, z) != this
            || !canTrample(w, e)
            || w.rand.nextInt(Math.max(1, chance)) != 0) return false;
        CHANGING.set(true);
        try {
            int meta = w.getBlockMetadata(x, y, z);
            if (MinecraftForge.EVENT_BUS.post(new PlatypusActionEvent(Kind.TRAMPLE, w, e, null, x, y, z, null))
                || w.getBlock(x, y, z) != this
                || w.getBlockMetadata(x, y, z) != meta) return false;
            boolean changed = eggs(meta) == 1 ? w.setBlockToAir(x, y, z)
                : w.setBlockMetadataWithNotify(x, y, z, metadata(hatch(meta), eggs(meta) - 1), 3);
            if (!changed) return false;
            for (Object o : w.getEntitiesWithinAABB(
                EntityPlatypus.class,
                AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1)
                    .expand(25, 25, 25))) {
                EntityPlatypus p = (EntityPlatypus) o;
                if (p.isEntityAlive() && !p.isNoAI()) p.setAttackTarget((EntityLivingBase) e);
            }
            sound(w, x, y, z, "random.glass");
            return true;
        } finally {
            CHANGING.remove();
        }
    }

    @Override
    public boolean removedByPlayer(World w, EntityPlayer p, int x, int y, int z, boolean harvest) {
        int meta = w.getBlockMetadata(x, y, z);
        return p.capabilities.isCreativeMode || eggs(meta) == 1 ? w.setBlockToAir(x, y, z)
            : w.setBlockMetadataWithNotify(x, y, z, metadata(hatch(meta), eggs(meta) - 1), 3);
    }

    @Override
    public int quantityDropped(int meta, int fortune, Random random) {
        return 0;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return Item.getItemFromBlock(this);
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    private static void sound(World w, int x, int y, int z, String sound) {
        w.playSoundEffect(x + .5, y + .5, z + .5, sound, .7F, .9F + w.rand.nextFloat() * .2F);
    }
}

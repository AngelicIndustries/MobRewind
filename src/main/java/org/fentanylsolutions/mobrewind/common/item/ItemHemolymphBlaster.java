/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityHemolymph;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Continuous hemolymph weapon; shares the proven input lifecycle, not the Blood Sac ammo pool. */
public final class ItemHemolymphBlaster extends Item {

    private static final ThreadLocal<java.util.Set<EntityPlayer>> FIRING = ThreadLocal
        .withInitial(() -> java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<EntityPlayer, Boolean>()));

    public static final int SHOT_INTERVAL = 2;
    public static final int DURABILITY = 150;
    public static final int RELOAD_TICKS = 20;
    private static final String RELOAD_UNTIL = "MobRewindHemolymphReloadUntil";

    @SideOnly(Side.CLIENT)
    private IIcon emptyIcon;

    public ItemHemolymphBlaster() {
        setUnlocalizedName("hemolymph_blaster");
        setTextureName(MobRewind.MODID + ":hemolymph_blaster");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabCombat);
        setMaxStackSize(1);
        setMaxDamage(DURABILITY);
    }

    public static boolean isUsable(ItemStack stack) {
        return stack != null && stack.getItemDamage() < stack.getMaxDamage() - 1;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        // Check ammo in onUsingTick, not in the legacy stack-lifecycle contract. Creative's
        // ItemInWorldManager restores pre-use damage; zero duration for that briefly empty stack
        // makes NetHandlerPlayServer clone it and silently lose the active-use reference.
        return 72000;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.bow;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        prepareCreativeUse(stack, player);
        if (isReloading(player)) return stack;
        // Predict reload on the client too: otherwise an empty client can miss the release packet
        // while the server has already reloaded and started firing.
        if (!isUsable(stack)) reload(stack, player);
        player.setItemInUse(stack, 72000);
        trace(player, "START", stack, 72000);
        return stack;
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityPlayer player, int count) {
        if (player.getHeldItem() != stack || !FIRING.get()
            .add(player)) return;
        try {
            useTick(stack, player, count);
        } finally {
            FIRING.get()
                .remove(player);
            if (FIRING.get()
                .isEmpty()) FIRING.remove();
        }
    }

    private void useTick(ItemStack stack, EntityPlayer player, int count) {
        prepareCreativeUse(stack, player);
        if (!isUsable(stack)) {
            if (reload(stack, player)) player.getEntityData()
                .setLong(RELOAD_UNTIL, player.worldObj.getTotalWorldTime() + RELOAD_TICKS);
            trace(player, "EXHAUSTED", stack, count);
            if (player.worldObj.isRemote) stopClientUse(player);
            else player.clearItemInUse();
            return;
        }
        if (count % SHOT_INTERVAL != 0) return;
        World world = player.worldObj;
        if (!world.isRemote) {
            EntityHemolymph spit = new EntityHemolymph(world, player, true);
            Vec3 look = player.getLookVec();
            spit.shoot(look.xCoord, look.yCoord, look.zCoord, 1, 3);
            int damage = stack.getItemDamage();
            if (!world.spawnEntityInWorld(spit)) return;
            if (player.worldObj != world || !player.isEntityAlive()
                || player.getHeldItem() != stack
                || stack.getItemDamage() != damage
                || stack.stackSize != 1) {
                spit.setDead();
                return;
            }
            world.playSoundAtEntity(
                player,
                "liquid.lavapop",
                1,
                0.5F + (world.rand.nextFloat() - world.rand.nextFloat()) * 0.2F);
        }
        // Match modern prediction. Server inventory corrections remain authoritative.
        if (!player.capabilities.isCreativeMode) stack.damageItem(1, player);
        if (count % 20 == 0 || count >= 71996) trace(player, "SHOT", stack, count);
    }

    public static boolean isReloading(EntityPlayer player) {
        if (player.capabilities.isCreativeMode) return false;
        long remaining = player.getEntityData()
            .getLong(RELOAD_UNTIL) - player.worldObj.getTotalWorldTime();
        return remaining > 0 && remaining <= RELOAD_TICKS;
    }

    private static void prepareCreativeUse(ItemStack stack, EntityPlayer player) {
        if (!player.capabilities.isCreativeMode) return;
        player.getEntityData()
            .removeTag(RELOAD_UNTIL);
        if (!isUsable(stack)) stack.setItemDamage(0);
    }

    @SideOnly(Side.CLIENT)
    private static void stopClientUse(EntityPlayer player) {
        net.minecraft.client.Minecraft.getMinecraft().playerController.onStoppedUsingItem(player);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int count) {
        // A predicted exhaustion release can arrive just before the server's empty-use tick.
        // Finish that reload here too, so it cannot bypass the source cooldown.
        if (!world.isRemote && !isUsable(stack) && reload(stack, player)) player.getEntityData()
            .setLong(RELOAD_UNTIL, world.getTotalWorldTime() + RELOAD_TICKS);
        trace(player, "RELEASE", stack, count);
    }

    private static void trace(EntityPlayer player, String event, ItemStack stack, int count) {
        if (MobRewind.isDebugMode()) MobRewind.LOG.info(
            "[HEMOLYMPHTRACE17] {} side={} player={} tick={} damage={} count={} using={} creative={} hasAmmo={}",
            event,
            player.worldObj.isRemote ? "client" : "server",
            player.getCommandSenderName(),
            player.ticksExisted,
            stack.getItemDamage(),
            count,
            player.isUsingItem(),
            player.capabilities.isCreativeMode,
            player.inventory.hasItem(ModItems.HEMOLYMPH_SAC));
    }

    private static boolean reload(ItemStack sprayer, EntityPlayer player) {
        if (player.capabilities.isCreativeMode) {
            sprayer.setItemDamage(0);
            return true;
        }
        if (!player.inventory.consumeInventoryItem(ModItems.HEMOLYMPH_SAC)) return false;
        sprayer.setItemDamage(0);
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister icons) {
        itemIcon = icons.registerIcon(MobRewind.MODID + ":hemolymph_blaster");
        emptyIcon = icons.registerIcon(MobRewind.MODID + ":hemolymph_blaster_empty");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconIndex(ItemStack stack) {
        return isUsable(stack) ? itemIcon : emptyIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return getIconIndex(stack);
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return super.showDurabilityBar(stack) && isUsable(stack);
    }
}

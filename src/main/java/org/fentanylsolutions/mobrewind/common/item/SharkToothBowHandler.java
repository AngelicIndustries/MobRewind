package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.BehaviorProjectileDispense;
import net.minecraft.dispenser.IPosition;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.ArrowNockEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntitySharkToothArrow;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Scoped vanilla-bow adapter for modern ArrowItem selection; ordinary arrows/modded bows are untouched. */
public final class SharkToothBowHandler {

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new SharkToothBowHandler());
        BlockDispenser.dispenseBehaviorRegistry.putObject(ModItems.SHARK_TOOTH_ARROW, new BehaviorProjectileDispense() {

            @Override
            protected IProjectile getProjectileEntity(World world, IPosition pos) {
                EntitySharkToothArrow arrow = new EntitySharkToothArrow(world);
                arrow.setPosition(pos.getX(), pos.getY(), pos.getZ());
                arrow.canBePickedUp = 1;
                return arrow;
            }
        });
    }

    public static int findAmmo(EntityPlayer player) {
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            ItemStack s = player.inventory.mainInventory[i];
            if (s != null && s.stackSize > 0) {
                if (s.getItem() == ModItems.SHARK_TOOTH_ARROW) return i;
                if (s.getItem() == Items.arrow) return -1;
            }
        }
        return -1;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void nock(ArrowNockEvent event) {
        if (event.result.getItem() == Items.bow && findAmmo(event.entityPlayer) >= 0) {
            event.entityPlayer.setItemInUse(event.result, 72000);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void loose(ArrowLooseEvent event) {
        if (event.bow.getItem() != Items.bow) return;
        EntityPlayer player = event.entityPlayer;
        int slot = findAmmo(player);
        if (slot < 0) return;
        event.setCanceled(true);
        World world = player.worldObj;
        if (world.isRemote) return;
        float charge = event.charge / 20F;
        charge = (charge * charge + 2 * charge) / 3;
        if (charge < .1) return;
        charge = Math.min(1, charge);
        EntitySharkToothArrow arrow = new EntitySharkToothArrow(world, player, charge * 2);
        arrow.setIsCritical(charge == 1);
        int power = EnchantmentHelper.getEnchantmentLevel(Enchantment.power.effectId, event.bow);
        if (power > 0) arrow.setDamage(arrow.getDamage() + power * .5 + .5);
        arrow.setKnockbackStrength(EnchantmentHelper.getEnchantmentLevel(Enchantment.punch.effectId, event.bow));
        if (EnchantmentHelper.getEnchantmentLevel(Enchantment.flame.effectId, event.bow) > 0) arrow.setFire(100);
        boolean creative = player.capabilities.isCreativeMode;
        arrow.canBePickedUp = creative ? 2 : 1;
        if (!world.spawnEntityInWorld(arrow)) return;
        if (!creative) {
            ItemStack ammo = player.inventory.mainInventory[slot];
            if (--ammo.stackSize == 0) player.inventory.mainInventory[slot] = null;
        }
        // Forge modern ArrowItem only makes ordinary arrows infinite. Tooth ammunition is still consumed.
        event.bow.damageItem(1, player);
        world.playSoundAtEntity(player, "random.bow", 1, 1 / (world.rand.nextFloat() * .4F + 1.2F) + charge * .5F);
    }
}

package org.fentanylsolutions.mobrewind.common.event;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;

import org.fentanylsolutions.mobrewind.api.endergrade.EndergradeRegistry;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry;
import org.fentanylsolutions.mobrewind.common.block.EnderiophageWorldData;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.entity.EntityEndergrade;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class EnderFluEvents {

    private static final Set<EntityLivingBase> ACTING = Collections
        .newSetFromMap(new WeakHashMap<EntityLivingBase, Boolean>());

    @SubscribeEvent
    public void interact(EntityInteractEvent e) {
        if (e.target instanceof EntityLivingBase && !(e.target instanceof EntityPlayer)
            && !(e.target instanceof EntityEndergrade)
            && feed(e.entityPlayer, (EntityLivingBase) e.target, false)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void eaten(PlayerUseItemEvent.Finish e) {
        if (e.entityPlayer.worldObj.isRemote || e.item == null
            || e.item.getItem() != EndergradeRegistry.chorusFruit()
            || ModEffects.ENDER_FLU == null
            || !e.entityPlayer.isPotionActive(ModEffects.ENDER_FLU)) return;
        if (e.entityPlayer.getRNG()
            .nextInt(3) == 0
            && EnderiophageRegistry.permit(
                Kind.CURE,
                e.entityPlayer.worldObj,
                e.entityPlayer,
                e.entityPlayer,
                MathHelper.floor_double(e.entityPlayer.posX),
                MathHelper.floor_double(e.entityPlayer.posY),
                MathHelper.floor_double(e.entityPlayer.posZ),
                e.item))
            e.entityPlayer.removePotionEffect(ModEffects.ENDER_FLU.id);
    }

    public static boolean feed(EntityPlayer p, EntityLivingBase v, boolean endergrade) {
        ItemStack held = p.getHeldItem();
        if (ModEffects.ENDER_FLU == null || !v.isPotionActive(ModEffects.ENDER_FLU)
            || held == null
            || held.stackSize <= 0
            || !(endergrade ? EndergradeRegistry.isBreedingFood(held)
                : held.getItem() == EndergradeRegistry.chorusFruit()))
            return false;
        if (v.worldObj.isRemote) return true;
        if (!ACTING.add(v)) return false;
        try {
            ItemStack before = held.copy();
            int slot = p.inventory.currentItem;
            boolean creative = p.capabilities.isCreativeMode;
            PotionEffect effect = v.getActivePotionEffect(ModEffects.ENDER_FLU);
            if (!EnderiophageRegistry.permit(
                Kind.CURE,
                v.worldObj,
                p,
                v,
                MathHelper.floor_double(v.posX),
                MathHelper.floor_double(v.posY),
                MathHelper.floor_double(v.posZ),
                held) || !p.isEntityAlive()
                || !v.isEntityAlive()
                || p.worldObj != v.worldObj
                || p.inventory.currentItem != slot
                || p.getHeldItem() != held
                || !ItemStack.areItemStacksEqual(before, held)
                || creative != p.capabilities.isCreativeMode
                || v.getActivePotionEffect(ModEffects.ENDER_FLU) != effect) return false;
            if (!creative) {
                held.stackSize--;
                if (held.stackSize == 0) p.inventory.setInventorySlotContents(slot, null);
                p.inventory.markDirty();
            }
            v.playSound(
                "random.eat",
                1,
                .5F + p.getRNG()
                    .nextFloat());
            if (endergrade || p.getRNG()
                .nextFloat() < .4F) {
                v.removePotionEffect(ModEffects.ENDER_FLU.id);
                if (endergrade) v.heal(8);
                else chorusTeleport(v);
            }
            return true;
        } finally {
            ACTING.remove(v);
        }
    }

    private static void chorusTeleport(EntityLivingBase v) {
        // Modern chorus samples sixteen destinations inside an eight-block box. Never load chunks or bypass teleport
        // events.
        double oldX = v.posX, oldY = v.posY, oldZ = v.posZ;
        for (int attempt = 0; attempt < 16; attempt++) {
            double x = oldX + (v.getRNG()
                .nextDouble() - .5) * 16, z = oldZ
                    + (v.getRNG()
                        .nextDouble() - .5) * 16;
            int y = MathHelper.clamp_int(
                MathHelper.floor_double(oldY) + v.getRNG()
                    .nextInt(16) - 8,
                1,
                v.worldObj.getActualHeight() - 1);
            EnderTeleportEvent event = new EnderTeleportEvent(v, x, y, z, 0);
            if (MinecraftForge.EVENT_BUS.post(event)) continue;
            x = event.targetX;
            z = event.targetZ;
            y = MathHelper.floor_double(event.targetY);
            if (!Double.isFinite(x + event.targetY + z) || y < 1
                || y >= v.worldObj.getActualHeight()
                || !v.worldObj.blockExists(MathHelper.floor_double(x), y, MathHelper.floor_double(z))) continue;
            while (y > 0 && !v.worldObj.getBlock(MathHelper.floor_double(x), y - 1, MathHelper.floor_double(z))
                .getMaterial()
                .blocksMovement()) y--;
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
                x - v.width * .5,
                y,
                z - v.width * .5,
                x + v.width * .5,
                y + v.height,
                z + v.width * .5);
            if (y <= 0 || !EnderiophageWorldData.clear(v.worldObj, box)
                || !v.isEntityAlive()
                || v.posX != oldX
                || v.posY != oldY
                || v.posZ != oldZ) continue;
            v.setPositionAndUpdate(x, y, z);
            v.fallDistance = 0;
            v.playSound("mob.endermen.portal", 1, 1);
            return;
        }
    }
}

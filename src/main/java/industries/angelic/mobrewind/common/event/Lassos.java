/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.event;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.mobrewind.common.entity.Entities;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.common.network.MobRewindNetwork;

/**
 * Alex's Mobs' vine lasso hold: a lassoed creature heads for whoever lassoed it when more than three blocks off and is
 * dragged after them past six, as a modern leash drags; Alex's Mobs drags only past ten, as it paths the rest of the
 * way, which Mob Rewind's own creatures leave to the drag. A player who isn't sneaking unties it by hand, and it comes
 * loose with a vine lasso when the creature dies. Kept in the creature's own data, and sent to those who see it.
 */
public final class Lassos {

    private static final String OWNER_MOST = "LassoOwnerMostAlexsMobs", OWNER_LEAST = "LassoOwnerLeastAlexsMobs",
        OWNER_ID = "LassoOwnerIDAlexsMobs";

    private Lassos() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new Lassos());
    }

    /** Lassoes a creature to someone, or frees it when {@code lassoer} is null. */
    public static void lasso(EntityLivingBase lassoer, EntityLivingBase lassoed) {
        NBTTagCompound data = lassoed.getEntityData();
        if (lassoer == null) {
            data.removeTag(OWNER_MOST);
            data.removeTag(OWNER_LEAST);
            data.removeTag(OWNER_ID);
        } else {
            data.setLong(
                OWNER_MOST,
                lassoer.getUniqueID()
                    .getMostSignificantBits());
            data.setLong(
                OWNER_LEAST,
                lassoer.getUniqueID()
                    .getLeastSignificantBits());
            data.setInteger(OWNER_ID, lassoer.getEntityId());
        }
        if (!lassoed.worldObj.isRemote)
            MobRewindNetwork.sendLasso(lassoed, lassoer == null ? -1 : lassoer.getEntityId());
    }

    /** Whom it is lassoed to, on either side, if they are about. */
    public static Entity lassoedTo(EntityLivingBase lassoed) {
        NBTTagCompound data = lassoed.getEntityData();
        if (!data.hasKey(OWNER_ID)) return null;
        Entity owner = lassoed.worldObj.getEntityByID(data.getInteger(OWNER_ID));
        if (lassoed.worldObj.isRemote || !data.hasKey(OWNER_MOST)) return owner;
        UUID uuid = new UUID(data.getLong(OWNER_MOST), data.getLong(OWNER_LEAST));
        // After a restart the id may be another entity's.
        if (owner != null && uuid.equals(owner.getUniqueID())) return owner;
        owner = lassoed.worldObj.func_152378_a(uuid);
        if (owner != null) data.setInteger(OWNER_ID, owner.getEntityId());
        return owner;
    }

    public static boolean isLassoed(EntityLivingBase entity) {
        NBTTagCompound data = Entities.existingData(entity);
        return data != null && data.hasKey(OWNER_ID);
    }

    /** What the client hears: whose lasso holds an entity it sees. */
    public static void applyOnClient(Entity entity, int ownerId) {
        if (ownerId == -1) entity.getEntityData()
            .removeTag(OWNER_ID);
        else entity.getEntityData()
            .setInteger(OWNER_ID, ownerId);
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingUpdateEvent event) {
        EntityLivingBase lassoed = event.entityLiving;
        if (lassoed.worldObj.isRemote || !isLassoed(lassoed)) return;
        Entity owner = lassoedTo(lassoed);
        if (owner == null || owner.worldObj != lassoed.worldObj) return;
        double distance = lassoed.getDistanceToEntity(owner);
        if (lassoed instanceof EntityLiving) {
            if (distance > 3) ((EntityLiving) lassoed).getNavigator()
                .tryMoveToEntityLiving(owner, 1);
            else((EntityLiving) lassoed).getNavigator()
                .clearPathEntity();
        }
        if (distance > 6) {
            double dx = (owner.posX - lassoed.posX) / distance, dy = (owner.posY - lassoed.posY) / distance,
                dz = (owner.posZ - lassoed.posZ) / distance;
            lassoed.motionX += Math.copySign(dx * dx * .4, dx);
            lassoed.motionY += lassoed instanceof EntityPlayer ? 0 : Math.copySign(dy * dy * .4, dy);
            lassoed.motionZ += Math.copySign(dz * dz * .4, dz);
            lassoed.velocityChanged = true;
        }
    }

    /** A player not sneaking unties it, and gets the vine lasso back. */
    @SubscribeEvent
    public void onInteract(EntityInteractEvent event) {
        if (event.entityPlayer.isSneaking() || !(event.target instanceof EntityLivingBase)
            || !isLassoed((EntityLivingBase) event.target)) return;
        if (!event.target.worldObj.isRemote) {
            event.target.entityDropItem(new ItemStack(ModItems.VINE_LASSO), 0);
            lasso(null, (EntityLivingBase) event.target);
        }
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onDrops(LivingDropsEvent event) {
        if (!isLassoed(event.entityLiving)) return;
        lasso(null, event.entityLiving);
        event.drops.add(
            new EntityItem(
                event.entityLiving.worldObj,
                event.entityLiving.posX,
                event.entityLiving.posY,
                event.entityLiving.posZ,
                new ItemStack(ModItems.VINE_LASSO)));
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.target instanceof EntityLivingBase) || !(event.entityPlayer instanceof EntityPlayerMP)) return;
        Entity owner = lassoedTo((EntityLivingBase) event.target);
        if (owner != null)
            MobRewindNetwork.sendLassoTo(event.target, owner.getEntityId(), (EntityPlayerMP) event.entityPlayer);
    }
}

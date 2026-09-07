package org.fentanylsolutions.mobrewind.common.event;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;

import org.fentanylsolutions.mobrewind.api.tiger.TigerActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.tiger.TigerRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityTiger;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class TigerEvents {

    /** EFR's generic growth hook otherwise pays before our permission/container transaction can run. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void interact(EntityInteractEvent e) {
        if (e.isCanceled() || !(e.target instanceof EntityTiger)) return;
        EntityTiger tiger = (EntityTiger) e.target;
        if (tiger.isChild() && tiger.isBreedingItem(e.entityPlayer.getHeldItem())) {
            e.setCanceled(true);
            tiger.interact(e.entityPlayer);
        }
    }

    @SubscribeEvent
    public void toss(ItemTossEvent e) {
        if (!e.entityItem.worldObj.isRemote && TigerRegistry.meat(e.entityItem.getEntityItem()))
            e.entityItem.getEntityData()
                .setString(
                    "MobRewindThrowerUUID",
                    e.player.getUniqueID()
                        .toString());
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (!e.world.isRemote && e.entity instanceof EntityCreeper) {
            EntityCreeper c = (EntityCreeper) e.entity;
            c.tasks.addTask(3, new EntityAIAvoidEntity(c, EntityTiger.class, 6, 1, 1.2));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void attack(AttackEntityEvent e) {
        EntityPlayer p = e.entityPlayer;
        if (p.worldObj.isRemote || e.isCanceled()
            || !EntityTiger.blessed(p)
            || !(e.target instanceof EntityLivingBase)
            || e.target instanceof EntityTiger) return;
        EntityLivingBase v = (EntityLivingBase) e.target;
        if (p.isOnSameTeam(v) || !v.isEntityAlive()) return;
        // Source upper X accidentally used Z. The intended32block cube is centered on all three player coordinates.
        for (Object o : p.worldObj.getEntitiesWithinAABB(EntityTiger.class, p.boundingBox.expand(32, 32, 32))) {
            EntityTiger a = (EntityTiger) o;
            if (a.isEntityAlive() && !a.isNoAI()
                && !a.isChild()
                && a.validVictim(v)
                && TigerRegistry.permit(Kind.ASSIST, a, v, null)
                && !e.isCanceled()
                && p.isEntityAlive()
                && EntityTiger.blessed(p)
                && p.worldObj == a.worldObj
                && !p.isOnSameTeam(v)
                && a.isEntityAlive()
                && !a.isNoAI()
                && !a.isChild()
                && a.validVictim(v)) a.setAttackTarget(v);
        }
    }
}

package org.fentanylsolutions.mobrewind.common.event;

import net.minecraftforge.event.entity.player.EntityInteractEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntityTarantulaHawk;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class TarantulaHawkEvents {

    /** Keep EFR's generic baby-food payment behind this mob's permission and container transaction. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void interact(EntityInteractEvent e) {
        if (e.isCanceled() || !(e.target instanceof EntityTarantulaHawk)) return;
        EntityTarantulaHawk a = (EntityTarantulaHawk) e.target;
        if (a.isChild() && a.isBreedingItem(e.entityPlayer.getHeldItem())) {
            e.setCanceled(true);
            a.interact(e.entityPlayer);
        }
    }
}

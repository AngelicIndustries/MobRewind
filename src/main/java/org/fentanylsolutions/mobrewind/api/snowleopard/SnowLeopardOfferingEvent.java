package org.fentanylsolutions.mobrewind.api.snowleopard;

import net.minecraft.entity.item.EntityItem;

import org.fentanylsolutions.mobrewind.common.entity.EntitySnowLeopard;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Cancellable before a dropped meat transaction consumes, heals or returns a container. */
@Cancelable
public final class SnowLeopardOfferingEvent extends Event {

    public final EntitySnowLeopard leopard;
    public final EntityItem item;

    public SnowLeopardOfferingEvent(EntitySnowLeopard leopard, EntityItem item) {
        this.leopard = leopard;
        this.item = item;
    }
}

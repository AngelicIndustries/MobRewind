package org.fentanylsolutions.mobrewind.api.cockroach;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.common.entity.EntityCockroach;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Server pickup veto before food, health, calm state or container items change. */
@Cancelable
public final class CockroachOfferingEvent extends Event {

    public final EntityCockroach cockroach;
    public final EntityItem item;
    public final ItemStack offered;

    public CockroachOfferingEvent(EntityCockroach cockroach, EntityItem item) {
        this.cockroach = cockroach;
        this.item = item;
        offered = item.getEntityItem()
            .copy();
        offered.stackSize = 1;
    }
}

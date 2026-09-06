package org.fentanylsolutions.mobrewind.api.seal;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntitySeal;

import cpw.mods.fml.common.eventhandler.Cancelable;

/** Server-only veto before a single dropped offering is consumed. Snapshot item, not mutable inventory. */
@Cancelable
public final class SealOfferingEvent extends LivingEvent {

    public final EntityItem dropped;
    public final ItemStack item;

    public SealOfferingEvent(EntitySeal seal, EntityItem dropped) {
        super(seal);
        this.dropped = dropped;
        this.item = dropped.getEntityItem()
            .copy();
    }
}

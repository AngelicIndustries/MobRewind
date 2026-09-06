package org.fentanylsolutions.mobrewind.api.shoebill;

import net.minecraft.entity.item.EntityItem;

import org.fentanylsolutions.mobrewind.common.entity.EntityShoebill;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

@Cancelable
public final class ShoebillOfferingEvent extends Event {

    public final EntityShoebill bird;
    public final EntityItem offering;

    public ShoebillOfferingEvent(EntityShoebill bird, EntityItem offering) {
        this.bird = bird;
        this.offering = offering;
    }
}

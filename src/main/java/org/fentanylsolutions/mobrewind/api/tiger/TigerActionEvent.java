package org.fentanylsolutions.mobrewind.api.tiger;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.common.entity.EntityTiger;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Fresh state must be checked again after protection subscribers return. */
@Cancelable
public final class TigerActionEvent extends Event {

    public enum Kind {
        FEED,
        BREED,
        ATTACK,
        GRAPPLE,
        FEAR,
        BLESS,
        ASSIST
    }

    public final Kind kind;
    public final EntityTiger tiger;
    public final Entity subject;
    public final ItemStack offering;

    public TigerActionEvent(Kind kind, EntityTiger tiger, Entity subject, ItemStack offering) {
        this.kind = kind;
        this.tiger = tiger;
        this.subject = subject;
        this.offering = offering == null ? null : offering.copy();
    }
}

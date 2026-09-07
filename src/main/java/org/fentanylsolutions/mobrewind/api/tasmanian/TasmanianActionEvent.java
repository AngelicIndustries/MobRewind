package org.fentanylsolutions.mobrewind.api.tasmanian;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Server-side permission hook before food payment, breeding, damage or changing another mob's AI. */
@Cancelable
public final class TasmanianActionEvent extends Event {

    public enum Kind {
        FEED,
        HOWL,
        BONE_MEAL,
        BREED,
        HIT,
        FEAR
    }

    public final Kind kind;
    public final Entity actor, subject;
    public final ItemStack offering;

    public TasmanianActionEvent(Kind kind, Entity actor, Entity subject, ItemStack offering) {
        this.kind = kind;
        this.actor = actor;
        this.subject = subject;
        this.offering = offering == null ? null : offering.copy();
    }
}

package org.fentanylsolutions.mobrewind.api.tarantulahawk;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.common.entity.EntityTarantulaHawk;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Server-side permission boundary before a consequential action. Offered stack is a detached snapshot. */
@Cancelable
public final class TarantulaHawkActionEvent extends Event {

    public enum Kind {
        FEED,
        TAME,
        COMMAND,
        TRANSFER,
        BREED,
        STING,
        CAPTURE,
        BURY,
        HATCH,
        DEFEND,
        TELEPORT
    }

    public final Kind kind;
    /** May be null for an independently expiring brood whose parent is unloaded/dead. */
    public final EntityTarantulaHawk hawk;
    public final Entity subject;
    public final ItemStack offered;

    public TarantulaHawkActionEvent(Kind kind, EntityTarantulaHawk hawk, Entity subject, ItemStack offered) {
        this.kind = kind;
        this.hawk = hawk;
        this.subject = subject;
        this.offered = offered == null ? null : offered.copy();
    }
}

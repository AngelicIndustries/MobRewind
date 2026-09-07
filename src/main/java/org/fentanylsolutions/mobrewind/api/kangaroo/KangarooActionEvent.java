package org.fentanylsolutions.mobrewind.api.kangaroo;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Permission before paid/hostile/world-changing actions; offering is an isolated view. */
@Cancelable
public final class KangarooActionEvent extends Event {

    public enum Kind {
        TAME,
        FEED,
        BREED,
        GRAZE,
        HIT,
        DROWN,
        COMMAND,
        OPEN_POUCH,
        MOUNT,
        DROP,
        TELEPORT
    }

    public final Kind kind;
    public final Entity actor, subject;
    public final ItemStack offering;
    public final int x, y, z;

    public KangarooActionEvent(Kind kind, Entity actor, Entity subject, ItemStack offering) {
        this(kind, actor, subject, offering, 0, 0, 0);
    }

    public KangarooActionEvent(Kind kind, Entity actor, Entity subject, ItemStack offering, int x, int y, int z) {
        this.kind = kind;
        this.actor = actor;
        this.subject = subject;
        this.offering = offering == null ? null : offering.copy();
        this.x = x;
        this.y = y;
        this.z = z;
    }
}

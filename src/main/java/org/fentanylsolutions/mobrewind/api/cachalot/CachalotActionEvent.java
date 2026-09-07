package org.fentanylsolutions.mobrewind.api.cachalot;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Server permission boundary; mutable entities/offerings are revalidated after listeners return. */
@Cancelable
public final class CachalotActionEvent extends Event {

    public enum Kind {
        FEED,
        BREED,
        HIT,
        GRAB,
        MOVE_CAPTURED,
        LAUNCH,
        REWARD,
        BREAK_BLOCK,
        BREAK_BOAT,
        ECHO,
        LOCATE,
        BEACH_SPAWN
    }

    public final Kind kind;
    public final Entity actor, subject;
    public final ItemStack offering;
    public final int x, y, z;

    public CachalotActionEvent(Kind kind, Entity actor, Entity subject, ItemStack offering) {
        this(kind, actor, subject, offering, 0, 0, 0);
    }

    public CachalotActionEvent(Kind kind, Entity actor, Entity subject, ItemStack offering, int x, int y, int z) {
        this.kind = kind;
        this.actor = actor;
        this.subject = subject;
        this.offering = offering == null ? null : offering.copy();
        this.x = x;
        this.y = y;
        this.z = z;
    }
}

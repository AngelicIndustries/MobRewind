package org.fentanylsolutions.mobrewind.api.platypus;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Server-only pre-commit protection gate. Canceling must not spend food, eggs, loot or inventory contents. */
@Cancelable
public final class PlatypusActionEvent extends Event {

    public enum Kind {
        FEED,
        EQUIP,
        POISON,
        REWARD,
        MATE,
        LAY,
        HATCH,
        TRAMPLE,
        CAPTURE,
        RELEASE
    }

    public final Kind kind;
    public final World world;
    public final Entity actor, subject;
    public final int x, y, z;
    /** Defensive copy, for inspection only. */
    public final ItemStack stack;

    public PlatypusActionEvent(Kind kind, World world, Entity actor, Entity subject, int x, int y, int z,
        ItemStack stack) {
        this.kind = kind;
        this.world = world;
        this.actor = actor;
        this.subject = subject;
        this.x = x;
        this.y = y;
        this.z = z;
        this.stack = stack == null ? null : stack.copy();
    }
}

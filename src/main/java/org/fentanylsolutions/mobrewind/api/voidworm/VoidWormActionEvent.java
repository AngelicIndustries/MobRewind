package org.fentanylsolutions.mobrewind.api.voidworm;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Server-side veto boundary. Reentrant listeners may invalidate actors; callers must recheck before committing. */
@Cancelable
public final class VoidWormActionEvent extends Event {

    public enum Kind {
        SUMMON,
        TARGET,
        BITE,
        SHOT,
        SPLIT,
        PORTAL,
        TELEPORT,
        BREAK_BLOCK,
        PLACE_RESIDUE,
        DECAY_RESIDUE,
        BEAK,
        CARVE
    }

    public final Kind kind;
    public final World world;
    /** Head, player, projectile or offered dropped item; null for independent block operations. */
    public final Entity actor;
    public final Entity subject;
    public final int x, y, z;
    public final ItemStack offered;

    public VoidWormActionEvent(Kind kind, World world, Entity actor, Entity subject, int x, int y, int z,
        ItemStack offered) {
        this.kind = kind;
        this.world = world;
        this.actor = actor;
        this.subject = subject;
        this.x = x;
        this.y = y;
        this.z = z;
        this.offered = offered == null ? null : offered.copy();
    }
}

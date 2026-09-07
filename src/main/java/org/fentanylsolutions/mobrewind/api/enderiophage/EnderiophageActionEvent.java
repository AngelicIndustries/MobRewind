package org.fentanylsolutions.mobrewind.api.enderiophage;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Species action boundary; claim integrations explicitly subscribe rather than being assumed compatible. */
@Cancelable
public final class EnderiophageActionEvent extends Event {

    public enum Kind {
        ATTACH,
        INFECT,
        STEAL_EYE,
        CURE,
        FLU_HATCH,
        CAPSID_INSERT,
        CAPSID_EXTRACT,
        CAPSID_TRANSFER,
        CAPSID_CONVERT,
        RECIPE,
        ROCKET
    }

    public final Kind kind;
    public final World world;
    public final Entity actor, subject;
    public final int x, y, z;
    public final ItemStack offering;

    public EnderiophageActionEvent(Kind kind, World world, Entity actor, Entity subject, int x, int y, int z,
        ItemStack offering) {
        this.kind = kind;
        this.world = world;
        this.actor = actor;
        this.subject = subject;
        this.x = x;
        this.y = y;
        this.z = z;
        this.offering = offering == null ? null : offering.copy();
    }
}

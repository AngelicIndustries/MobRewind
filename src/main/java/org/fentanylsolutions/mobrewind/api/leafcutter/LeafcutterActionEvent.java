package org.fentanylsolutions.mobrewind.api.leafcutter;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Server-side integration boundary; callers revalidate offerings, actors and exact block/colony state. */
@Cancelable
public final class LeafcutterActionEvent extends Event {

    public enum Kind {
        FEED,
        BIRTH,
        BITE,
        HARVEST_LEAF,
        BREAK_LEAF,
        ENTER_HIVE,
        RELEASE,
        GROW_FUNGUS,
        SHRINK_FUNGUS,
        HARVEST_FUNGUS,
        SPREAD,
        NEST_PLACE,
        ANGER,
        TAKE_NEST,
        GENERATE
    }

    public final Kind kind;
    public final World world;
    public final Entity actor, subject;
    public final int x, y, z;
    public final ItemStack offering;

    public LeafcutterActionEvent(Kind kind, World world, Entity actor, Entity subject, int x, int y, int z,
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

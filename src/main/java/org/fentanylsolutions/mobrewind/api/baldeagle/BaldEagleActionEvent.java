package org.fentanylsolutions.mobrewind.api.baldeagle;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Explicit protection boundary; callers revalidate live state after subscribers return. */
@Cancelable
public final class BaldEagleActionEvent extends Event {

    public enum Kind {
        FEED,
        TAME,
        BREED,
        HOOD,
        SHEAR,
        COMMAND,
        PERCH,
        LAUNCH,
        CONTROL,
        CAPTURE,
        ATTACK,
        TELEPORT
    }

    public final Kind kind;
    public final EntityBaldEagle eagle;
    public final Entity subject;
    public final ItemStack offering;

    public BaldEagleActionEvent(Kind k, EntityBaldEagle a, Entity subject, ItemStack s) {
        kind = k;
        eagle = a;
        this.subject = subject;
        offering = s == null ? null : s.copy();
    }
}

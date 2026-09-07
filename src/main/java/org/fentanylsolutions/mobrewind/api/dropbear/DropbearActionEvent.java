package org.fentanylsolutions.mobrewind.api.dropbear;

import net.minecraft.entity.Entity;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Server-side hooks before consequential ambush damage or claw delivery. */
@Cancelable
public final class DropbearActionEvent extends Event {

    public enum Kind {
        HIT,
        SLAM,
        LOOT
    }

    public final Kind kind;
    public final Entity actor, subject;

    public DropbearActionEvent(Kind kind, Entity actor, Entity subject) {
        this.kind = kind;
        this.actor = actor;
        this.subject = subject;
    }
}

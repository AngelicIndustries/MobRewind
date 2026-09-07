package org.fentanylsolutions.mobrewind.api.emu;

import net.minecraft.entity.Entity;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Server-only protection hook before an egg payout, hatch or physical dodge. */
@Cancelable
public final class EmuActionEvent extends Event {

    public enum Kind {
        LAY,
        HATCH,
        DODGE,
        THROW
    }

    public final Kind kind;
    public final Entity actor, subject;

    public EmuActionEvent(Kind kind, Entity actor, Entity subject) {
        this.kind = kind;
        this.actor = actor;
        this.subject = subject;
    }
}

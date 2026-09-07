package org.fentanylsolutions.mobrewind.api.straddler;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Server-side transaction gate, before consumption or irreversible entity changes. */
@Cancelable
public final class StraddlerEvent extends Event {

    public enum Kind {
        LAUNCH,
        GROW,
        CAPTURE,
        RELEASE,
        BOARD_PLACE,
        BOARD_MOUNT,
        BOARD_BREAK
    }

    public final Kind kind;
    public final Entity entity;
    public final EntityPlayer player;

    public StraddlerEvent(Kind kind, Entity entity, EntityPlayer player) {
        this.kind = kind;
        this.entity = entity;
        this.player = player;
    }
}

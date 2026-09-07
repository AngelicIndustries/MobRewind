package org.fentanylsolutions.mobrewind.api.warpedmosco;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.mobrewind.common.entity.EntityWarpedMosco;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Server-side claims/interaction veto before a Mosco changes a block or captures a victim. */
@Cancelable
public final class WarpedMoscoEvent extends Event {

    public enum Kind {
        BREAK,
        GRAB,
        CONVERT
    }

    public final Kind kind;
    public final EntityWarpedMosco mosco;
    public final EntityLivingBase target;
    public final int x, y, z;

    public WarpedMoscoEvent(Kind kind, EntityWarpedMosco mosco, EntityLivingBase target, int x, int y, int z) {
        this.kind = kind;
        this.mosco = mosco;
        this.target = target;
        this.x = x;
        this.y = y;
        this.z = z;
    }
}

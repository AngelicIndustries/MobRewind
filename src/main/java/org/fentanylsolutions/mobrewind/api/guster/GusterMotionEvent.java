package org.fentanylsolutions.mobrewind.api.guster;

import net.minecraft.entity.Entity;

import cpw.mods.fml.common.eventhandler.Cancelable;
import cpw.mods.fml.common.eventhandler.Event;

/** Fired server-side before a tornado or Gustmaker changes another entity's motion. */
@Cancelable
public final class GusterMotionEvent extends Event {

    public final Entity source, target;
    public final double motionX, motionY, motionZ;

    public GusterMotionEvent(Entity source, Entity target, double x, double y, double z) {
        this.source = source;
        this.target = target;
        motionX = x;
        motionY = y;
        motionZ = z;
    }
}

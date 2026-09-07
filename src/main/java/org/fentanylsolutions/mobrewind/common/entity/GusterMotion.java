package org.fentanylsolutions.mobrewind.common.entity;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.api.guster.GusterMotionEvent;

/** Bounded, cancelable, reentrancy-safe server motion. Entity.moveEntity handles solid collisions. */
public final class GusterMotion {

    private static final Set<Entity> ACTIVE = Collections.newSetFromMap(new IdentityHashMap<Entity, Boolean>());

    public static boolean eligible(Entity source, Entity target) {
        return target != null && source != target
            && !source.isDead
            && !target.isDead
            && (!(target instanceof EntityLivingBase) || ((EntityLivingBase) target).isEntityAlive())
            && source.worldObj == target.worldObj
            && !source.worldObj.isRemote
            && target.ridingEntity == null
            && !(target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.disableDamage);
    }

    public static boolean apply(Entity source, Entity target, double x, double y, double z, double range,
        boolean resetFall) {
        if (!eligible(source, target) || source.getDistanceSqToEntity(target) > range * range
            || !Double.isFinite(x)
            || !Double.isFinite(y)
            || !Double.isFinite(z)
            || !ACTIVE.add(target)) return false;
        try {
            double length = Math.sqrt(x * x + y * y + z * z);
            if (length > 1.5) {
                x *= 1.5 / length;
                y *= 1.5 / length;
                z *= 1.5 / length;
            }
            if (MinecraftForge.EVENT_BUS.post(new GusterMotionEvent(source, target, x, y, z))
                || !eligible(source, target)
                || source.getDistanceSqToEntity(target) > range * range) return false;
            target.motionX = x;
            target.motionY = y;
            target.motionZ = z;
            target.velocityChanged = true;
            target.isAirBorne = true;
            if (resetFall) target.fallDistance = 0;
            return true;
        } finally {
            ACTIVE.remove(target);
        }
    }

    private GusterMotion() {}
}

package industries.angelic.mobrewind.common.entity;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.MinecraftForge;

import industries.angelic.mobrewind.api.guster.GusterMotionEvent;

/** Bounded wind impulses with server-side vetoes. Entity.moveEntity handles solid collisions. */
public final class GusterMotion {

    private static final Set<Entity> ACTIVE = Collections.newSetFromMap(new IdentityHashMap<Entity, Boolean>());

    public static boolean eligible(Entity source, Entity target) {
        return !source.worldObj.isRemote && validTarget(source, target);
    }

    private static boolean validTarget(Entity source, Entity target) {
        return target != null && source != target
            && !source.isDead
            && !target.isDead
            && (!(target instanceof EntityLivingBase) || ((EntityLivingBase) target).isEntityAlive())
            && source.worldObj == target.worldObj
            && target.ridingEntity == null
            && !(target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.disableDamage);
    }

    static boolean orbit(EntityGuster source, Entity target, int tick) {
        double resistance = target instanceof EntityLivingBase ? MathHelper.clamp_double(
            1 - ((EntityLivingBase) target).getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                .getAttributeValue(),
            0,
            1) : 1;
        float radius = target instanceof EntityItem ? .2F + tick * .025F : 1F + tick * .05F;
        float angle = -.25F * tick;
        double x = (source.posX + radius * MathHelper.sin((float) Math.PI + angle) - target.posX) * resistance;
        double z = (source.posZ + radius * MathHelper.cos(angle) - target.posZ) * resistance;
        return apply(source, target, x, .1 * resistance, z, 8, false, target instanceof EntityPlayer);
    }

    public static boolean apply(Entity source, Entity target, double x, double y, double z, double range,
        boolean resetFall) {
        return apply(source, target, x, y, z, range, resetFall, false);
    }

    private static boolean apply(Entity source, Entity target, double x, double y, double z, double range,
        boolean resetFall, boolean playerOrbit) {
        boolean client = source.worldObj.isRemote;
        if ((client && !playerOrbit) || !validTarget(source, target)
            || source.getDistanceSqToEntity(target) > range * range
            || !Double.isFinite(x)
            || !Double.isFinite(y)
            || !Double.isFinite(z)
            || (!client && !ACTIVE.add(target))) return false;
        try {
            double length = Math.sqrt(x * x + y * y + z * z);
            if (length > 1.5) {
                x *= 1.5 / length;
                y *= 1.5 / length;
                z *= 1.5 / length;
            }
            if (!client && (MinecraftForge.EVENT_BUS.post(new GusterMotionEvent(source, target, x, y, z))
                || !eligible(source, target)
                || source.getDistanceSqToEntity(target) > range * range)) return false;
            target.motionX = x;
            target.motionY = y;
            target.motionZ = z;
            // S12 would overwrite the local orbit with a correction based on an older player position.
            if (!playerOrbit) target.velocityChanged = true;
            target.isAirBorne = true;
            if (resetFall) target.fallDistance = 0;
            return true;
        } finally {
            if (!client) ACTIVE.remove(target);
        }
    }

    private GusterMotion() {}
}

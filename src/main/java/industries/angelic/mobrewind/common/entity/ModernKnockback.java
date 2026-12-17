package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MathHelper;

/** Modern resistance scales every impulse, rather than randomly cancelling legacy knockback. */
public final class ModernKnockback {

    public static void apply(EntityLivingBase mob, double awayX, double awayZ, double strength) {
        double multiplier = 1 - MathHelper.clamp_double(
            mob.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                .getAttributeValue(),
            0,
            1);
        double length = Math.hypot(awayX, awayZ);
        strength *= multiplier;
        if (strength <= 0 || length < 1E-5) return;
        mob.isAirBorne = true;
        mob.velocityChanged = true;
        mob.motionX = mob.motionX * .5 + awayX / length * strength;
        mob.motionZ = mob.motionZ * .5 + awayZ / length * strength;
        if (mob.onGround) mob.motionY = Math.min(.4, mob.motionY * .5 + strength);
    }

    /** These strikes pull inward first. The damage hit then halves that motion and pushes outward. */
    static void pullBeforeHit(EntityLivingBase source, EntityLivingBase target, double strength) {
        apply(target, source.posX - target.posX, source.posZ - target.posZ, strength);
    }

    public static void bonus(EntityLivingBase mob, double x, double z) {
        apply(mob, x, z, Math.hypot(x, z));
    }

    /** Horns and bucks carry the thrower's momentum. Consecutive attack frames must not stack throws. */
    static void toss(EntityLivingBase source, EntityLivingBase target, float angle, double strength, double lift) {
        double yaw = Math.toRadians(source.rotationYaw + angle);
        target.motionX = source.motionX - Math.sin(yaw) * strength;
        target.motionY = lift;
        target.motionZ = source.motionZ + Math.cos(yaw) * strength;
        target.isAirBorne = true;
        if (target instanceof EntityPlayerMP) target.velocityChanged = true;
    }

    private ModernKnockback() {}
}

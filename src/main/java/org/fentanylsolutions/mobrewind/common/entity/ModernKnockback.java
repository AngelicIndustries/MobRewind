package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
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

    public static void bonus(EntityLivingBase mob, double x, double z) {
        apply(mob, x, z, Math.hypot(x, z));
    }

    private ModernKnockback() {}
}

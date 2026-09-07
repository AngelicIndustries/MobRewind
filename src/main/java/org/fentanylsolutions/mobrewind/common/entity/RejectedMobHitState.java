package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorLivingDamageState;

/**
 * Native LivingHurt veto still changes damage bookkeeping and knockback in attackEntityFrom.
 * For an ordinary non-tamed mob attack only; never roll back health, inventory, position or claim-hook changes.
 */
final class RejectedMobHitState {

    private final EntityLivingBase victim, revenge;
    private final double x, y, z;
    private final float last, yaw, previousHealth, limb;
    private final int immune, hurt, maxHurt, revengeTimer;
    private final boolean changed, airborne;

    RejectedMobHitState(EntityLivingBase v) {
        victim = v;
        revenge = v.getAITarget();
        revengeTimer = v.func_142015_aE();
        x = v.motionX;
        y = v.motionY;
        z = v.motionZ;
        last = ((AccessorLivingDamageState) v).mobrewind$getLastDamage();
        yaw = v.attackedAtYaw;
        previousHealth = v.prevHealth;
        limb = v.limbSwingAmount;
        immune = v.hurtResistantTime;
        hurt = v.hurtTime;
        maxHurt = v.maxHurtTime;
        changed = v.velocityChanged;
        airborne = v.isAirBorne;
    }

    void restore() {
        victim.motionX = x;
        victim.motionY = y;
        victim.motionZ = z;
        victim.attackedAtYaw = yaw;
        victim.prevHealth = previousHealth;
        victim.limbSwingAmount = limb;
        victim.hurtResistantTime = immune;
        victim.hurtTime = hurt;
        victim.maxHurtTime = maxHurt;
        victim.velocityChanged = changed;
        victim.isAirBorne = airborne;
        AccessorLivingDamageState access = (AccessorLivingDamageState) victim;
        access.mobrewind$setLastDamage(last);
        access.mobrewind$setRevengeTargetDirect(revenge);
        access.mobrewind$setRevengeTimer(revengeTimer);
    }
}

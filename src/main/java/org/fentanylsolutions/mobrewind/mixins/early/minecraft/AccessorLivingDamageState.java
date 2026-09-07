package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.EntityLivingBase;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Passive access only: scoped callers may roll back a rejected mob hit, without reposting target events. */
@Mixin(EntityLivingBase.class)
public interface AccessorLivingDamageState {

    @Accessor("lastDamage")
    float mobrewind$getLastDamage();

    @Accessor("lastDamage")
    void mobrewind$setLastDamage(float amount);

    @Accessor("entityLivingToAttack")
    void mobrewind$setRevengeTargetDirect(EntityLivingBase target);

    @Accessor("revengeTimer")
    void mobrewind$setRevengeTimer(int timer);
}

package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAITarget;

import org.fentanylsolutions.mobrewind.common.entity.EntityTiger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Modern visibilityPercent affects target acquisition, not arbitrary rendering or existing hostility. */
@Mixin(EntityAITarget.class)
public abstract class MixinTigerVisibility {

    @Shadow
    protected EntityCreature taskOwner;

    @Shadow
    protected abstract double getTargetDistance();

    @Inject(method = "isSuitableTarget", at = @At("RETURN"), cancellable = true, require = 1)
    private void mobrewind$tigerVisibility(EntityLivingBase candidate, boolean includeInvulnerable,
        CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && candidate instanceof EntityTiger
            && ((EntityTiger) candidate).isStealth()
            && taskOwner.getAttackTarget() != candidate
            && taskOwner.getAITarget() != candidate) {
            double range = Math.max(2, getTargetDistance() * .2);
            if (taskOwner.getDistanceSqToEntity(candidate) > range * range) cir.setReturnValue(false);
        }
    }
}

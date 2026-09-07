package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.mobrewind.common.effect.HawkStingLifecycle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Old spider AI bypasses movement attributes. Bridge voluntary speed/jump; retain ordinary knockback/gravity. */
@Mixin(EntityLivingBase.class)
public abstract class MixinHawkStingMotion {

    @Inject(method = "getAIMoveSpeed", at = @At("HEAD"), cancellable = true)
    private void mobrewind$stingSpeed(CallbackInfoReturnable<Float> c) {
        if (HawkStingLifecycle.stung((EntityLivingBase) (Object) this)) c.setReturnValue(0F);
    }

    @Inject(method = "jump", at = @At("HEAD"), cancellable = true)
    private void mobrewind$stingJump(CallbackInfo c) {
        if (HawkStingLifecycle.stung((EntityLivingBase) (Object) this)) c.cancel();
    }

    @Inject(method = "moveEntityWithHeading", at = @At("HEAD"), cancellable = true)
    private void mobrewind$buriedMotion(float side, float forward, CallbackInfo c) {
        EntityLivingBase e = (EntityLivingBase) (Object) this;
        if (HawkStingLifecycle.buried(e)) {
            e.motionX = e.motionY = e.motionZ = 0;
            e.fallDistance = 0;
            c.cancel();
        }
    }
}

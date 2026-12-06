package industries.angelic.mobrewind.mixins.early.minecraft.client;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.mobrewind.common.entity.HeadLerp;

/** The head yaw {@link MixinHeadLookLerp} eases to, as Salamander's head for resource-pack models does. */
@Mixin(EntityLivingBase.class)
public abstract class MixinLivingHeadEase implements HeadLerp {

    @Shadow
    public float rotationYawHead;

    @Unique
    private float mobrewind$headTarget;
    @Unique
    private int mobrewind$headSteps;

    @Override
    public void mobrewind$lerpHeadTo(float yaw) {
        mobrewind$headTarget = yaw;
        mobrewind$headSteps = 3;
    }

    // After vanilla saves last tick's head yaw, so the renderer still interpolates from it.
    @Inject(method = "onEntityUpdate", at = @At("RETURN"), require = 1)
    private void mobrewind$easeHead(CallbackInfo callback) {
        if (mobrewind$headSteps > 0)
            rotationYawHead += MathHelper.wrapAngleTo180_float(mobrewind$headTarget - rotationYawHead)
                / mobrewind$headSteps--;
    }

    /** A head set outright stays where it was set. */
    @Inject(method = "setRotationYawHead", at = @At("HEAD"), require = 1)
    private void mobrewind$headSetOutright(float yaw, CallbackInfo callback) {
        mobrewind$headSteps = 0;
    }
}

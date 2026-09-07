package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Local model-space illness shiver. No entity yaw writes, gameplay RNG consumption or unmatched event matrix pushes.
 */
@Mixin(RendererLivingEntity.class)
public abstract class MixinEnderFluRender {

    @Inject(method = "renderLivingAt", at = @At("RETURN"), require = 1)
    private void mobrewind$fluShiver(EntityLivingBase e, double x, double y, double z, CallbackInfo ci) {
        if (ModEffects.ENDER_FLU == null || !e.isPotionActive(ModEffects.ENDER_FLU)) return;
        double t = e.ticksExisted;
        GL11.glRotatef((float) (Math.cos(t * 7) * Math.PI * 1.2), 0, 1, 0);
        GL11.glTranslated(Math.sin(t * 2.17) * .025, Math.sin(t * 2.83) * .025, Math.sin(t * 3.41) * .025);
    }
}

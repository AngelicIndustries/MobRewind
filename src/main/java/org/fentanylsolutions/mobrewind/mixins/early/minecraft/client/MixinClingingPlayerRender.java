package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.mobrewind.common.effect.PotionClinging;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

/** Source player inversion with exception-safe yaw restoration; never rotate world coordinates or shader programs. */
@Mixin(RendererLivingEntity.class)
public abstract class MixinClingingPlayerRender {

    @WrapMethod(method = "doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V")
    private void mobrewind$clingingPose(EntityLivingBase e, double x, double y, double z, float yaw, float partial,
        Operation<Void> original) {
        if (!PotionClinging.playerAttached(e)) {
            original.call(e, x, y, z, yaw, partial);
            return;
        }
        float body = e.renderYawOffset, prevBody = e.prevRenderYawOffset, head = e.rotationYawHead,
            prevHead = e.prevRotationYawHead;
        try {
            e.renderYawOffset = -body;
            e.prevRenderYawOffset = -prevBody;
            e.rotationYawHead = -head;
            e.prevRotationYawHead = -prevHead;
            original.call(e, x, y, z, yaw, partial);
        } finally {
            e.renderYawOffset = body;
            e.prevRenderYawOffset = prevBody;
            e.rotationYawHead = head;
            e.prevRotationYawHead = prevHead;
            org.fentanylsolutions.mobrewind.client.ClingingClientQa.recordPose(
                e.renderYawOffset == body && e.prevRenderYawOffset == prevBody
                    && e.rotationYawHead == head
                    && e.prevRotationYawHead == prevHead);
        }
    }

    @Inject(method = "renderLivingAt", at = @At("RETURN"), require = 1)
    private void mobrewind$clingingLocalTransform(EntityLivingBase e, double x, double y, double z, CallbackInfo ci) {
        if (PotionClinging.playerAttached(e)) {
            GL11.glTranslatef(0, e.height + .1F, 0);
            GL11.glRotatef(180, 0, 0, 1);
        }
    }
}

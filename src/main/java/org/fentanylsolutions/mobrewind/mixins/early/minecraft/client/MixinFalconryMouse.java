package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.EntityRenderer;

import org.fentanylsolutions.mobrewind.client.FalconryClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityRenderer.class)
public abstract class MixinFalconryMouse {

    @Redirect(
        method = "updateCameraAndRender",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityClientPlayerMP;setAngles(FF)V"),
        require = 2)
    private void mobrewind$falconryMouse(EntityClientPlayerMP p, float dx, float dy) {
        if (!FalconryClient.mouse(dx, dy)) p.setAngles(dx, dy);
    }
}

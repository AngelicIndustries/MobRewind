package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.entity.EntityClientPlayerMP;
import net.minecraft.client.renderer.EntityRenderer;

import org.fentanylsolutions.mobrewind.client.FalconryClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(EntityRenderer.class)
public abstract class MixinFalconryMouse {

    @WrapOperation(
        method = "updateCameraAndRender",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityClientPlayerMP;setAngles(FF)V"),
        require = 2)
    private void mobrewind$falconryMouse(EntityClientPlayerMP p, float dx, float dy, Operation<Void> original) {
        if (!FalconryClient.mouse(dx, dy)) original.call(p, dx, dy);
    }
}

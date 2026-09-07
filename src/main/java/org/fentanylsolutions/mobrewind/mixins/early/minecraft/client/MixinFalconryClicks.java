package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.Minecraft;

import org.fentanylsolutions.mobrewind.client.FalconryClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The owner's ordinary attack/use packets must not use the remote camera ray. */
@Mixin(Minecraft.class)
public abstract class MixinFalconryClicks {

    @Inject(method = { "func_147116_af", "func_147121_ag" }, at = @At("HEAD"), cancellable = true, require = 2)
    private void mobrewind$cameraClicks(CallbackInfo ci) {
        if (FalconryClient.active()) ci.cancel();
    }

    @Inject(method = "func_147115_a", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$cameraMining(boolean held, CallbackInfo ci) {
        if (FalconryClient.active()) ci.cancel();
    }
}

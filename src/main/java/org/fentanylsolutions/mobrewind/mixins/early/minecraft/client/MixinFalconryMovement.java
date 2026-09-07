package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MovementInput;

import org.fentanylsolutions.mobrewind.client.FalconryClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityPlayerSP.class)
public abstract class MixinFalconryMovement {

    @Shadow
    public MovementInput movementInput;

    @Inject(
        method = "onLivingUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/MovementInput;updatePlayerMoveState()V",
            shift = At.Shift.AFTER),
        require = 1)
    private void mobrewind$stationaryOwner(CallbackInfo ci) {
        if (FalconryClient.active()) {
            movementInput.moveForward = movementInput.moveStrafe = 0;
            movementInput.jump = false;
        }
    }
}

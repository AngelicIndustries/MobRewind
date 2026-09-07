package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.entity.EntityClientPlayerMP;

import org.fentanylsolutions.mobrewind.common.entity.EntityStraddleboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Forge 1.7 isRiding() is a sitting-pose test. Packet routing must still recognize our standing mount. */
@Mixin(EntityClientPlayerMP.class)
public abstract class MixinStandingMountInput {

    @Redirect(
        method = "onUpdate",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityClientPlayerMP;isRiding()Z"),
        require = 1)
    private boolean mobrewind$standingMountInput(EntityClientPlayerMP player) {
        return player.ridingEntity instanceof EntityStraddleboard || player.isRiding();
    }
}

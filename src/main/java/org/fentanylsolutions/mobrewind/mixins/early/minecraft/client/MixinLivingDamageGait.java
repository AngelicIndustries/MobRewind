package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.mobrewind.common.entity.MobLocomotion;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** handleHealthUpdate is stripped on dedicated servers, so this hook must be registered on the client only. */
@Mixin(EntityLivingBase.class)
public abstract class MixinLivingDamageGait {

    @WrapOperation(
        method = "handleHealthUpdate",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/EntityLivingBase;limbSwingAmount:F",
            opcode = Opcodes.PUTFIELD),
        require = 1)
    private void mobrewind$damageStatusDoesNotDriveGait(EntityLivingBase entity, float amount,
        Operation<Void> original) {
        // Preserve the locomotion state, not a stale per-entity snapshot of the entire hurt handler. Every
        // other vanilla operation (red flash, hurt sound, timers and the zero-damage callback) still runs.
        original.call(entity, MobLocomotion.damageLimbAmount(entity.getClass(), entity.limbSwingAmount, amount));
    }
}

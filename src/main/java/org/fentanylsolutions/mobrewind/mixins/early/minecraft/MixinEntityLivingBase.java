package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBase {

    @Inject(method = "knockBack", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$useBoneSerpentAttackKnockback(Entity attacker, float damage, double deltaX, double deltaZ,
        CallbackInfo callback) {
        if (!(attacker instanceof EntityBoneSerpent)) return;
        ((EntityBoneSerpent) attacker).mobrewind$applyAttackKnockback((EntityLivingBase) (Object) this, deltaX, deltaZ);
        callback.cancel();
    }
}

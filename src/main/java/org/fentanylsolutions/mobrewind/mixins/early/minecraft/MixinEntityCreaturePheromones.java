package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;

import org.fentanylsolutions.mobrewind.common.effect.PotionBugPheromones;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Old Spider/Silverfish AI writes a separate target and bypasses EntityLiving.setAttackTarget. */
@Mixin(EntityCreature.class)
public abstract class MixinEntityCreaturePheromones {

    @Shadow
    protected abstract Entity findPlayerToAttack();

    @Redirect(
        method = "updateEntityActionState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/EntityCreature;findPlayerToAttack()Lnet/minecraft/entity/Entity;"),
        require = 1)
    private Entity mobrewind$legacyPheromones(EntityCreature self) {
        Entity target = findPlayerToAttack();
        return PotionBugPheromones.rejects(self, target) ? null : target;
    }

    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$legacySetTarget(Entity target, CallbackInfo ci) {
        if (PotionBugPheromones.rejects((EntityCreature) (Object) this, target)) ci.cancel();
    }
}

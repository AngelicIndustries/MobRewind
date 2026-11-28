package industries.angelic.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.mobrewind.common.effect.PotionBugPheromones;

@Mixin(EntityLiving.class)
public abstract class MixinEntityLivingPheromones {

    @Inject(method = "setAttackTarget", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$pheromoneTarget(EntityLivingBase target, CallbackInfo ci) {
        if (PotionBugPheromones.rejects((EntityLivingBase) (Object) this, target)) ci.cancel();
    }
}

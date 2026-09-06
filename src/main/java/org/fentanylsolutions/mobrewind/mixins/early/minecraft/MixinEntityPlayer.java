package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;
import org.fentanylsolutions.mobrewind.common.entity.IModernKnockbackEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityPlayer.class)
public abstract class MixinEntityPlayer {

    @Redirect(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"),
        require = 1)
    private boolean mobrewind$mooseHeadgearAcceptedHit(Entity target, net.minecraft.util.DamageSource source,
        float amount) {
        return org.fentanylsolutions.mobrewind.common.event.MooseHeadgearHandler
            .attack((EntityPlayer) (Object) this, target, source, amount);
    }

    @Redirect(
        method = "updateRidden",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;isSneaking()Z"),
        require = 1)
    private boolean mobrewind$preventSneakEscapeFromBoneSerpent(EntityPlayer player) {
        Entity riding = player.ridingEntity;
        return !(riding instanceof EntityBoneSerpent && ((EntityBoneSerpent) riding).isDragging(player))
            && player.isSneaking();
    }

    @Redirect(
        method = "attackTargetEntityWithCurrentItem",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;addVelocity(DDD)V"),
        require = 1)
    private void mobrewind$applyModernBonusKnockback(Entity target, double x, double y, double z) {
        if (target instanceof IModernKnockbackEntity) {
            ((IModernKnockbackEntity) target).mobrewind$applyBonusKnockback(x, z);
        } else {
            target.addVelocity(x, y, z);
        }
    }
}

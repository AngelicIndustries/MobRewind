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
        method = "damageEntity",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;setHealth(F)V"),
        require = 1)
    private void mobrewind$soulstealAcceptedPlayerDamage(EntityPlayer victim, float health,
        net.minecraft.util.DamageSource source, float amount) {
        float before = victim.getHealth();
        victim.setHealth(health);
        org.fentanylsolutions.mobrewind.common.effect.PotionSoulsteal
            .afterDamage(victim, source, before - victim.getHealth());
    }

    @org.spongepowered.asm.mixin.injection.Inject(
        method = "updateItemUse",
        at = @At("HEAD"),
        cancellable = true,
        require = 1)
    private void mobrewind$fishOilDrinkSound(net.minecraft.item.ItemStack stack, int particles,
        org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (stack.getItem() instanceof org.fentanylsolutions.mobrewind.common.item.ItemFishOil) {
            String sound = org.fentanylsolutions.mobrewind.api.blobfish.BlobfishRegistry
                .sound(org.fentanylsolutions.mobrewind.api.blobfish.BlobfishRegistry.Sound.DRINK);
            EntityPlayer player = (EntityPlayer) (Object) this;
            if (sound != null) player.playSound(sound, .5F, player.worldObj.rand.nextFloat() * .1F + .9F);
            ci.cancel();
        }
    }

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

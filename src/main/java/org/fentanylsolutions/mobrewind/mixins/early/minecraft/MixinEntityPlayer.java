package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;
import org.fentanylsolutions.mobrewind.common.entity.IModernKnockbackEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(EntityPlayer.class)
public abstract class MixinEntityPlayer {

    @org.spongepowered.asm.mixin.injection.Inject(
        method = "getEyeHeight",
        at = @At("RETURN"),
        cancellable = true,
        require = 1)
    private void mobrewind$clingingEye(
        org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(
            org.fentanylsolutions.mobrewind.common.effect.PotionClinging
                .playerEye((EntityPlayer) (Object) this, cir.getReturnValue()));
    }

    // The setter argument is already evaluated: absorption is consumed, then final health damage becomes zero.
    // Do not cancel damageEntity: every RETURN must still close the existing turtle damage frame.
    @org.spongepowered.asm.mixin.injection.ModifyVariable(
        method = "damageEntity",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/player/EntityPlayer;setAbsorptionAmount(F)V",
            ordinal = 0),
        argsOnly = true,
        ordinal = 0,
        require = 1)
    private float mobrewind$emuFinalDamage(float damage, net.minecraft.util.DamageSource source, float original) {
        return org.fentanylsolutions.mobrewind.common.event.EmuDefense
            .finalDamage((EntityPlayer) (Object) this, source, damage);
    }

    @org.spongepowered.asm.mixin.Unique
    private final java.util.ArrayDeque<org.fentanylsolutions.mobrewind.common.event.SpikedTurtleShellHandler.DamageFrame> mobrewind$turtleDamageFrames = new java.util.ArrayDeque<>();

    @org.spongepowered.asm.mixin.injection.Inject(method = "damageEntity", at = @At("HEAD"), require = 1)
    private void mobrewind$turtleBeforeDamage(net.minecraft.util.DamageSource source, float amount,
        org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        mobrewind$turtleDamageFrames.push(
            new org.fentanylsolutions.mobrewind.common.event.SpikedTurtleShellHandler.DamageFrame(
                (EntityPlayer) (Object) this));
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "damageEntity", at = @At("RETURN"), require = 1)
    private void mobrewind$turtleAfterDamage(net.minecraft.util.DamageSource source, float amount,
        org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        mobrewind$turtleDamageFrames.pop()
            .finish((EntityPlayer) (Object) this, source);
    }

    // ArmorCalcRewrite redirects this same invocation; wrapping preserves its continuation.
    @WrapOperation(
        method = "damageEntity",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraftforge/common/ISpecialArmor$ArmorProperties;ApplyArmor(Lnet/minecraft/entity/EntityLivingBase;[Lnet/minecraft/item/ItemStack;Lnet/minecraft/util/DamageSource;D)F",
            remap = false),
        require = 1)
    private float mobrewind$turtleArmor(net.minecraft.entity.EntityLivingBase e, net.minecraft.item.ItemStack[] armor,
        net.minecraft.util.DamageSource source, double damage, Operation<Float> original) {
        return org.fentanylsolutions.mobrewind.common.event.SpikedTurtleShellHandler
            .applyArmor(e, armor, source, damage, original);
    }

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
        } else if (target instanceof net.minecraft.entity.EntityLivingBase
            && org.fentanylsolutions.mobrewind.common.event.SpikedTurtleShellHandler
                .bonusKnockback((net.minecraft.entity.EntityLivingBase) target, x, z)) {
                    // Scoped modern resistance already applied.
                } else {
                    target.addVelocity(x, y, z);
                }
    }
}

package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.mobrewind.common.entity.EntitySharkToothArrow;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityArrow.class)
public abstract class MixinEntityArrow {

    @org.spongepowered.asm.mixin.injection.ModifyVariable(
        method = "onUpdate",
        at = @At("STORE"),
        ordinal = 0,
        require = 1)
    private net.minecraft.util.MovingObjectPosition mobrewind$emuDodge(net.minecraft.util.MovingObjectPosition hit) {
        return org.fentanylsolutions.mobrewind.common.event.EmuDefense.impact((Entity) (Object) this, hit);
    }

    @Redirect(
        method = "onUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/Entity;attackEntityFrom(Lnet/minecraft/util/DamageSource;F)Z"),
        require = 1)
    private boolean mobrewind$toothHit(Entity target, DamageSource source, float damage) {
        Object self = this;
        return self instanceof EntitySharkToothArrow ? ((EntitySharkToothArrow) self).hit(target, source, damage)
            : target.attackEntityFrom(source, damage);
    }

    @ModifyArg(
        method = "onCollideWithPlayer",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/player/InventoryPlayer;addItemStackToInventory(Lnet/minecraft/item/ItemStack;)Z"),
        index = 0,
        require = 1)
    private ItemStack mobrewind$toothPickup(ItemStack original) {
        return (Object) this instanceof EntitySharkToothArrow ? new ItemStack(ModItems.SHARK_TOOTH_ARROW) : original;
    }
}

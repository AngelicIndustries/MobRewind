package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.common.item.ItemBloodSprayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Mixin(ItemRenderer.class)
public abstract class MixinItemRendererSprayer {

    @Shadow
    private ItemStack itemToRender;

    /** Keep the third-person aiming pose, but never stretch/pull/shake this gun like a charging bow. */
    @ModifyExpressionValue(
        method = "renderItemInFirstPerson",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;getItemUseAction()Lnet/minecraft/item/EnumAction;"),
        require = 2)
    private EnumAction mobrewind$skipSprayerBowCharge(EnumAction action) {
        return itemToRender != null && (itemToRender.getItem() instanceof ItemBloodSprayer
            || itemToRender.getItem() instanceof org.fentanylsolutions.mobrewind.common.item.ItemHemolymphBlaster)
                ? EnumAction.none
                : action;
    }
}

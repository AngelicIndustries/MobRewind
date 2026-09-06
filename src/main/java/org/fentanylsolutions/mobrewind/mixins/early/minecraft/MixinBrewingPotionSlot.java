package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.inventory.ContainerBrewingStand$Potion")
public abstract class MixinBrewingPotionSlot {

    @Inject(method = "canHoldPotion", at = @At("HEAD"), cancellable = true, require = 1)
    private static void mobrewind$acceptEssence(ItemStack stack, CallbackInfoReturnable<Boolean> callback) {
        if (org.fentanylsolutions.mobrewind.common.item.CentipedeBrewing.isBase(stack)) callback.setReturnValue(true);
    }
}

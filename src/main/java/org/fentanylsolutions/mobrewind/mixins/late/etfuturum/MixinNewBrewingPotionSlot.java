package org.fentanylsolutions.mobrewind.mixins.late.etfuturum;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "ganymedes01.etfuturum.inventory.ContainerNewBrewingStand$PotionSlot", remap = false)
public abstract class MixinNewBrewingPotionSlot {

    @Inject(method = "canHoldPotion", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private static void mobrewind$acceptEssence(ItemStack stack, CallbackInfoReturnable<Boolean> callback) {
        if (org.fentanylsolutions.mobrewind.common.item.CentipedeBrewing.isBase(stack)) callback.setReturnValue(true);
    }
}

package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityBrewingStand;

import org.fentanylsolutions.mobrewind.common.item.GazelleHornBrewing;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TileEntityBrewingStand.class)
public abstract class MixinTileEntityBrewingStand {

    @Shadow
    private ItemStack[] brewingItemStacks;

    @Inject(method = "canBrew", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$checkGazelleHornRecipe(CallbackInfoReturnable<Boolean> callback) {
        if (mobrewind$hasGazelleHorn()) {
            callback.setReturnValue(GazelleHornBrewing.canBrew(brewingItemStacks));
        } else if (GazelleHornBrewing.shouldProtectSpeedIII(brewingItemStacks)) {
            callback.setReturnValue(GazelleHornBrewing.canBrewVanillaIgnoringSpeedIII(brewingItemStacks));
        }
    }

    @Inject(method = "brewPotions", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$brewGazelleHornRecipe(CallbackInfo callback) {
        if (mobrewind$hasGazelleHorn()) {
            GazelleHornBrewing.brew(brewingItemStacks);
            callback.cancel();
        } else if (GazelleHornBrewing.shouldProtectSpeedIII(brewingItemStacks)) {
            GazelleHornBrewing.brewVanillaIgnoringSpeedIII(brewingItemStacks);
            callback.cancel();
        }
    }

    private boolean mobrewind$hasGazelleHorn() {
        return brewingItemStacks.length > 3 && brewingItemStacks[3] != null
            && brewingItemStacks[3].getItem() == ModItems.GAZELLE_HORN;
    }
}

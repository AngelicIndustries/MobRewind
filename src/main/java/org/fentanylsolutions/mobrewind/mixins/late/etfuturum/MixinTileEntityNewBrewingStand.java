package org.fentanylsolutions.mobrewind.mixins.late.etfuturum;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.common.item.GazelleHornBrewing;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand;

/** Makes the Gazelle Horn recipe work with Et Futurum's fuelled replacement brewing stand. */
@Mixin(value = TileEntityNewBrewingStand.class, remap = false)
public abstract class MixinTileEntityNewBrewingStand {

    @Shadow(remap = false)
    private ItemStack[] inventory;

    @Shadow(remap = false)
    private int fuel;

    @Inject(method = "canBrew", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private void mobrewind$checkGazelleHornRecipe(CallbackInfoReturnable<Boolean> callback) {
        ItemStack[] brewingStacks = mobrewind$getBrewingStacks();
        if (mobrewind$hasGazelleHorn()) {
            callback.setReturnValue(fuel > 0 && GazelleHornBrewing.canBrew(brewingStacks));
        } else if (GazelleHornBrewing.shouldProtectSpeedIII(brewingStacks)) {
            callback.setReturnValue(fuel > 0 && GazelleHornBrewing.canBrewVanillaIgnoringSpeedIII(brewingStacks));
        }
    }

    @Inject(method = "brewPotions", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private void mobrewind$brewGazelleHornRecipe(CallbackInfo callback) {
        ItemStack[] brewingStacks = mobrewind$getBrewingStacks();
        boolean handled = false;
        boolean completed = false;
        if (mobrewind$hasGazelleHorn()) {
            handled = true;
            completed = GazelleHornBrewing.brew(brewingStacks);
        } else if (GazelleHornBrewing.shouldProtectSpeedIII(brewingStacks)) {
            handled = true;
            completed = GazelleHornBrewing.brewVanillaIgnoringSpeedIII(brewingStacks);
        }
        if (!handled) return;

        System.arraycopy(brewingStacks, 0, inventory, 0, brewingStacks.length);
        if (completed && fuel > 0) --fuel;
        callback.cancel();
    }

    private ItemStack[] mobrewind$getBrewingStacks() {
        return new ItemStack[] { inventory[0], inventory[1], inventory[2], inventory[3] };
    }

    private boolean mobrewind$hasGazelleHorn() {
        return inventory.length > 3 && inventory[3] != null && inventory[3].getItem() == ModItems.GAZELLE_HORN;
    }
}

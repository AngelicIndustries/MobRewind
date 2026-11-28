package industries.angelic.mobrewind.mixins.early.minecraft;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityBrewingStand;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import industries.angelic.mobrewind.common.item.GazelleHornBrewing;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.common.item.RattlesnakeBrewing;

@Mixin(TileEntityBrewingStand.class)
public abstract class MixinTileEntityBrewingStand {

    @Shadow
    private ItemStack[] brewingItemStacks;

    @Inject(method = "canBrew", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$checkGazelleHornRecipe(CallbackInfoReturnable<Boolean> callback) {
        if (industries.angelic.mobrewind.common.item.ClingingBrewing.handles(brewingItemStacks)) {
            callback
                .setReturnValue(industries.angelic.mobrewind.common.item.ClingingBrewing.canBrew(brewingItemStacks));
        } else if (industries.angelic.mobrewind.common.item.SoulstealBrewing.handles(brewingItemStacks)) {
            callback
                .setReturnValue(industries.angelic.mobrewind.common.item.SoulstealBrewing.canBrew(brewingItemStacks));
        } else if (industries.angelic.mobrewind.common.item.CockroachBrewing.handles(brewingItemStacks)) {
            callback
                .setReturnValue(industries.angelic.mobrewind.common.item.CockroachBrewing.canBrew(brewingItemStacks));
        } else if (industries.angelic.mobrewind.common.item.CentipedeBrewing.handles(brewingItemStacks)) {
            callback
                .setReturnValue(industries.angelic.mobrewind.common.item.CentipedeBrewing.canBrew(brewingItemStacks));
        } else if (RattlesnakeBrewing.hasRattle(brewingItemStacks)) {
            callback.setReturnValue(RattlesnakeBrewing.canBrew(brewingItemStacks));
        } else if (mobrewind$hasGazelleHorn()) {
            callback.setReturnValue(GazelleHornBrewing.canBrew(brewingItemStacks));
        } else if (GazelleHornBrewing.shouldProtectSpeedIII(brewingItemStacks)) {
            callback.setReturnValue(GazelleHornBrewing.canBrewVanillaIgnoringSpeedIII(brewingItemStacks));
        }
    }

    @Inject(method = "brewPotions", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$brewGazelleHornRecipe(CallbackInfo callback) {
        if (industries.angelic.mobrewind.common.item.ClingingBrewing.handles(brewingItemStacks)) {
            industries.angelic.mobrewind.common.item.ClingingBrewing.brew(brewingItemStacks);
            callback.cancel();
        } else if (industries.angelic.mobrewind.common.item.SoulstealBrewing.handles(brewingItemStacks)) {
            industries.angelic.mobrewind.common.item.SoulstealBrewing.brew(brewingItemStacks);
            callback.cancel();
        } else if (industries.angelic.mobrewind.common.item.CockroachBrewing.handles(brewingItemStacks)) {
            industries.angelic.mobrewind.common.item.CockroachBrewing.brew(brewingItemStacks);
            callback.cancel();
        } else if (industries.angelic.mobrewind.common.item.CentipedeBrewing.handles(brewingItemStacks)) {
            industries.angelic.mobrewind.common.item.CentipedeBrewing.brew(brewingItemStacks);
            callback.cancel();
        } else if (RattlesnakeBrewing.hasRattle(brewingItemStacks)) {
            RattlesnakeBrewing.brew(brewingItemStacks);
            callback.cancel();
        } else if (mobrewind$hasGazelleHorn()) {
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

    @Inject(method = "isItemValidForSlot", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$acceptBottledIngredients(int slot, ItemStack stack,
        CallbackInfoReturnable<Boolean> callback) {
        if (slot >= 0 && slot < 3 && industries.angelic.mobrewind.common.item.CentipedeBrewing.isBase(stack))
            callback.setReturnValue(true);
    }
}

package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.SlotCrafting;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.common.item.MimicreamRecipe;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SlotCrafting.class)
public abstract class MixinSlotCraftingMimicream {

    @Shadow
    @Final
    private IInventory craftMatrix;
    @Unique
    private int mobrewind$retainedSlot = -1;

    @Inject(method = "onPickupFromSlot", at = @At("HEAD"), require = 1)
    private void mobrewind$selectRemainder(EntityPlayer player, ItemStack output, CallbackInfo ci) {
        int slot = MimicreamRecipe.originalSlot(craftMatrix);
        mobrewind$retainedSlot = slot >= 0
            && ItemStack.areItemStacksEqual(output, MimicreamRecipe.copyTool(craftMatrix.getStackInSlot(slot))) ? slot
                : -1;
    }

    @Redirect(
        method = "onPickupFromSlot",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/inventory/IInventory;getStackInSlot(I)Lnet/minecraft/item/ItemStack;"),
        require = 1)
    private ItemStack mobrewind$retainOriginal(IInventory inventory, int slot) {
        // Returning null skips both consumption and unrelated container-item behavior for this one slot.
        return inventory == craftMatrix && slot == mobrewind$retainedSlot ? null : inventory.getStackInSlot(slot);
    }

    @Inject(method = "onPickupFromSlot", at = @At("RETURN"), require = 1)
    private void mobrewind$clearRemainder(EntityPlayer player, ItemStack output, CallbackInfo ci) {
        mobrewind$retainedSlot = -1;
    }
}

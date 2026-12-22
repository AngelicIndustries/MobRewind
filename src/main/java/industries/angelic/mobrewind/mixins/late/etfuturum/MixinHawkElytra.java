package industries.angelic.mobrewind.mixins.late.etfuturum;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import ganymedes01.etfuturum.items.equipment.ItemArmorElytra;
import industries.angelic.mobrewind.common.item.ItemTarantulaHawkElytra;

@Mixin(value = ItemArmorElytra.class, remap = false)
public abstract class MixinHawkElytra {

    @Inject(method = "getElytra", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private static void mobrewind$hawkChest(EntityLivingBase e, CallbackInfoReturnable<ItemStack> ci) {
        ItemStack s = e.getEquipmentInSlot(3);
        if (ItemTarantulaHawkElytra.isHawk(s)) ci.setReturnValue(s);
    }

    @Inject(method = "isBroken", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private static void mobrewind$hawkBroken(ItemStack s, CallbackInfoReturnable<Boolean> ci) {
        if (ItemTarantulaHawkElytra.isHawk(s)) ci.setReturnValue(!ItemTarantulaHawkElytra.usable(s));
    }
}

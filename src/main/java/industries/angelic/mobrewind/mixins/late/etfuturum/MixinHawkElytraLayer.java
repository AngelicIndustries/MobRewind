package industries.angelic.mobrewind.mixins.late.etfuturum;

import net.minecraft.entity.EntityLivingBase;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ganymedes01.etfuturum.client.renderer.entity.elytra.LayerBetterElytra;
import industries.angelic.mobrewind.common.item.ItemTarantulaHawkElytra;

@Mixin(value = LayerBetterElytra.class, remap = false)
public abstract class MixinHawkElytraLayer {

    /** Native armor pass already draws our source mesh, texture and enchantment glint. */
    @Inject(method = "doRenderLayer", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private static void mobrewind$oneWingLayer(EntityLivingBase e, float a, float b, float c, float d, float scale,
        CallbackInfo ci) {
        if (ItemTarantulaHawkElytra.isHawk(e.getEquipmentInSlot(3))) ci.cancel();
    }
}

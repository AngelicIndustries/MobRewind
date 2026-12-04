package industries.angelic.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerControllerMP;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import industries.angelic.mobrewind.common.event.AlexsArmorHandler;

/** Alex's Mobs' unsettling kimono reaches two blocks further, here for what the player aims at. */
@Mixin(PlayerControllerMP.class)
public abstract class MixinPlayerControllerKimonoReach {

    @Inject(method = "getBlockReachDistance", at = @At("RETURN"), cancellable = true, require = 1)
    private void mobrewind$kimonoReach(CallbackInfoReturnable<Float> cir) {
        if (AlexsArmorHandler.isWearingKimono(Minecraft.getMinecraft().thePlayer))
            cir.setReturnValue(cir.getReturnValue() + AlexsArmorHandler.KIMONO_REACH);
    }
}

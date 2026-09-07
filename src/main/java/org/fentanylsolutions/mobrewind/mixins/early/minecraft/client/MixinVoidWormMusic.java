package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MusicTicker;

import org.fentanylsolutions.mobrewind.client.VoidWormMusic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only vanilla background music is suppressed while the original boss's record-category stream is active. */
@Mixin(MusicTicker.class)
public abstract class MixinVoidWormMusic {

    @Shadow
    private ISound field_147678_c;
    @Shadow
    private int field_147676_d;

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void mobrewind$bossTrack(CallbackInfo ci) {
        if (!VoidWormMusic.active()) return;
        if (field_147678_c != null) {
            Minecraft.getMinecraft()
                .getSoundHandler()
                .stopSound(field_147678_c);
            field_147678_c = null;
        }
        field_147676_d = 200;
        ci.cancel();
    }
}

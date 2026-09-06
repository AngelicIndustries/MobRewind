package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import java.util.Map;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.util.ChunkCoordinates;

import org.fentanylsolutions.mobrewind.client.CockroachMusic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderGlobal.class)
public abstract class MixinRenderGlobalCockroach {

    @Shadow
    private Map mapSoundPositions;

    @Inject(method = "playRecord", at = @At("TAIL"), require = 1)
    private void mobrewind$recordDance(String name, int x, int y, int z, CallbackInfo ci) {
        CockroachMusic
            .record(x, y, z, name == null ? null : (ISound) mapSoundPositions.get(new ChunkCoordinates(x, y, z)));
    }
}

package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import java.util.Arrays;

import net.minecraft.potion.Potion;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Preserve all existing entries and larger ID extensions; vanilla NBT/packets support unsigned byte IDs. */
@Mixin(Potion.class)
public abstract class MixinPotionCapacity {

    @Shadow
    @Final
    @Mutable
    public static Potion[] potionTypes;

    @Inject(method = "<clinit>", at = @At("TAIL"), require = 1)
    private static void mobrewind$roomForEffects(CallbackInfo ci) {
        if (potionTypes.length < 256) potionTypes = Arrays.copyOf(potionTypes, 256);
    }
}

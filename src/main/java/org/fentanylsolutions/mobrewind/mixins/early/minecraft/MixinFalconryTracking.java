package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityTrackerEntry;
import net.minecraft.entity.player.EntityPlayerMP;

import org.fentanylsolutions.mobrewind.common.entity.FalconryTracking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EntityTrackerEntry.class)
public abstract class MixinFalconryTracking {

    @Shadow
    public Entity myEntity;

    @ModifyVariable(method = "tryStartWachingThis", at = @At("STORE"), ordinal = 0, require = 1)
    private double mobrewind$cameraX(double value, EntityPlayerMP p) {
        return FalconryTracking.offset(myEntity, p, value, true);
    }

    @ModifyVariable(method = "tryStartWachingThis", at = @At("STORE"), ordinal = 1, require = 1)
    private double mobrewind$cameraZ(double value, EntityPlayerMP p) {
        return FalconryTracking.offset(myEntity, p, value, false);
    }
}

package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityMoveHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;
import org.fentanylsolutions.mobrewind.common.entity.EntityRoadrunner;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernFastMobSteering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityMoveHelper.class)
public abstract class MixinEntityMoveHelper {

    @Shadow
    private EntityLiving entity;

    @Shadow
    private double posX;

    @Shadow
    private double posY;

    @Shadow
    private double posZ;

    @Shadow
    private double speed;

    @Shadow
    private boolean update;

    @Inject(method = "onUpdateMoveHelper", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$useBoneSerpentLiquidMovement(CallbackInfo callback) {
        if (!(entity instanceof EntityBoneSerpent)) return;
        EntityBoneSerpent serpent = (EntityBoneSerpent) entity;
        if (!serpent.isInLiquid()) return;
        serpent.mobrewind$updateLiquidMoveHelper(posX, posY, posZ, speed, update);
        update = false;
        callback.cancel();
    }

    @Inject(
        method = "onUpdateMoveHelper",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/ai/EntityMoveHelper;limitAngle(FFF)F",
            shift = At.Shift.BEFORE),
        require = 1)
    private void mobrewind$brakeMeepForHardTurn(CallbackInfo callback) {
        if (!mobrewind$isMeepRoadrunner()) return;
        double deltaX = posX - entity.posX;
        double deltaZ = posZ - entity.posZ;
        float targetYaw = (float) (Math.atan2(deltaZ, deltaX) * 180 / Math.PI) - 90;
        double retention = ModernFastMobSteering.turnDifference(entity.rotationYaw, targetYaw);
        retention = ModernFastMobSteering.momentumRetention((float) retention);
        entity.motionX *= retention;
        entity.motionZ *= retention;
    }

    @ModifyArg(
        method = "onUpdateMoveHelper",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/ai/EntityMoveHelper;limitAngle(FFF)F"),
        index = 2,
        require = 1)
    private float mobrewind$useModernMeepTurnLimit(float legacyTurnLimit) {
        return mobrewind$isMeepRoadrunner() ? ModernFastMobSteering.MODERN_TURN_LIMIT : legacyTurnLimit;
    }

    private boolean mobrewind$isMeepRoadrunner() {
        return entity instanceof EntityRoadrunner && ((EntityRoadrunner) entity).isMeep();
    }
}

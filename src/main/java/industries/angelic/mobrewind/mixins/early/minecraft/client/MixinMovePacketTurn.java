package industries.angelic.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.network.play.server.S14PacketEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import industries.angelic.mobrewind.mixins.early.minecraft.AccessorLivingTurn;

/**
 * A move packet without a rotation hands a mob its current yaw as the yaw to turn to, cutting short the turn the last
 * rotation packet started. Tracked every tick, as many of Alex's Mobs' mobs are, each turn stops a third of the way and
 * the body lags its path, walking crabwise. Modern versions keep the turn going, and so does this.
 */
@Mixin(NetHandlerPlayClient.class)
public abstract class MixinMovePacketTurn {

    @WrapOperation(
        method = "handleEntityMovement",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setPositionAndRotation2(DDDFFI)V"))
    private void mobrewind$keepTurning(Entity entity, double x, double y, double z, float yaw, float pitch, int steps,
        Operation<Void> original, @Local(argsOnly = true) S14PacketEntity packet) {
        if (!packet.func_149060_h() && entity instanceof EntityLivingBase
            && ((AccessorLivingTurn) entity).mobrewind$turnSteps() > 0) {
            yaw = (float) ((AccessorLivingTurn) entity).mobrewind$turnYaw();
            pitch = (float) ((AccessorLivingTurn) entity).mobrewind$turnPitch();
        }
        original.call(entity, x, y, z, yaw, pitch, steps);
    }
}

package industries.angelic.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import industries.angelic.mobrewind.common.entity.HeadLerp;
import industries.angelic.mobrewind.common.entity.MobLocomotion;

/**
 * 1.7.10 snaps a mob's head to each yaw the server sends; a long neck then jerks round in steps. Our mobs ease it over
 * three ticks instead, as modern versions do.
 */
@Mixin(NetHandlerPlayClient.class)
public abstract class MixinHeadLookLerp {

    @WrapOperation(
        method = "handleEntityHeadLook",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;setRotationYawHead(F)V"))
    private void mobrewind$easeHead(Entity entity, float yaw, Operation<Void> original) {
        if (entity instanceof HeadLerp && MobLocomotion.owns(entity.getClass()))
            ((HeadLerp) entity).mobrewind$lerpHeadTo(yaw);
        else original.call(entity, yaw);
    }
}

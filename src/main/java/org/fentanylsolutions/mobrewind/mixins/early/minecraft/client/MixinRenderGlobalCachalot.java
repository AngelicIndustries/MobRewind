package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;

import org.fentanylsolutions.mobrewind.common.entity.EntityCachalotPart;
import org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

/** Match modern any-part frustum visibility without making every tracked whale unconditionally render. */
@Mixin(RenderGlobal.class)
public abstract class MixinRenderGlobalCachalot {

    @WrapOperation(
        method = "renderEntities",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/culling/ICamera;isBoundingBoxInFrustum(Lnet/minecraft/util/AxisAlignedBB;)Z",
            ordinal = 0),
        require = 1)
    private boolean mobrewind$whaleFrustum(ICamera camera, AxisAlignedBB box, Operation<Boolean> original,
        @Local Entity entity) {
        if (original.call(camera, box)) return true;
        if (entity instanceof EntityCachalotWhale)
            for (EntityCachalotPart p : ((EntityCachalotWhale) entity).whaleParts)
                if (camera.isBoundingBoxInFrustum(p.boundingBox)) return true;
        return false;
    }
}

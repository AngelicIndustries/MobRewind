package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.mobrewind.common.entity.EntityRoadrunner;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernPathNodeHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PathNavigate.class)
public abstract class MixinPathNavigate {

    @Shadow
    private EntityLiving theEntity;

    @Shadow
    private PathEntity currentPath;

    @Inject(method = "pathFollow", at = @At("HEAD"))
    private void mobrewind$advanceCrossedMeepNodes(CallbackInfo callback) {
        if (!(theEntity instanceof EntityRoadrunner) || !((EntityRoadrunner) theEntity).isMeep()) return;
        while (!currentPath.isFinished()) {
            Vec3 node = currentPath.getPosition(theEntity);
            boolean finalNode = currentPath.getCurrentPathIndex() == currentPath.getCurrentPathLength() - 1;
            boolean reached = finalNode
                ? ModernPathNodeHelper.hasReachedFastFinalNode(
                    theEntity.width,
                    theEntity.prevPosX,
                    theEntity.prevPosZ,
                    theEntity.posX,
                    theEntity.posY,
                    theEntity.posZ,
                    node.xCoord,
                    node.yCoord,
                    node.zCoord)
                : ModernPathNodeHelper.hasReachedNode(
                    theEntity.width,
                    theEntity.prevPosX,
                    theEntity.prevPosZ,
                    theEntity.posX,
                    theEntity.posY,
                    theEntity.posZ,
                    node.xCoord,
                    node.yCoord,
                    node.zCoord);
            if (!reached) return;
            currentPath.incrementPathIndex();
        }
    }
}

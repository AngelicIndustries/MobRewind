package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import java.util.List;

import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.EntityCaveCentipede;
import org.fentanylsolutions.mobrewind.common.entity.EntityCaveCentipedePart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Vanilla only queries multipart children when the head intersects the ray. Include nearby rear hitboxes. */
@Mixin(World.class)
public abstract class MixinWorldMultipartProjectiles {

    @Inject(
        method = "getEntitiesWithinAABBExcludingEntity(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/AxisAlignedBB;Lnet/minecraft/command/IEntitySelector;)Ljava/util/List;",
        at = @At("RETURN"),
        require = 1)
    private void mobrewind$centipedeProjectileParts(Entity excluded, AxisAlignedBB bounds, IEntitySelector filter,
        CallbackInfoReturnable<List<Entity>> callback) {
        // No extra scans for ordinary AI or collision queries. Projectile queries remain spatially bounded.
        if (!(excluded instanceof IProjectile) && !(excluded instanceof EntityFireball)) return;
        World world = (World) (Object) this;
        List<Entity> result = callback.getReturnValue();
        for (Object o : world.getEntitiesWithinAABB(
            org.fentanylsolutions.mobrewind.common.entity.EntityColossoteus.class,
            bounds.expand(
                org.fentanylsolutions.mobrewind.common.entity.ColossoteusRig.MAX_REACH,
                org.fentanylsolutions.mobrewind.common.entity.ColossoteusRig.MAX_REACH,
                org.fentanylsolutions.mobrewind.common.entity.ColossoteusRig.MAX_REACH))) {
            for (org.fentanylsolutions.mobrewind.common.entity.EntityColossoteusPart part : ((org.fentanylsolutions.mobrewind.common.entity.EntityColossoteus) o)
                .getBodyParts())
                if (part.canBeCollidedWith() && part.boundingBox.intersectsWith(bounds)
                    && (filter == null || filter.isEntityApplicable(part))
                    && !result.contains(part)) result.add(part);
        }
        for (Object o : world.getEntitiesWithinAABB(
            org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale.class,
            bounds.expand(16, 16, 16))) {
            org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale whale = (org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale) o;
            if (!whale.isEntityAlive()) continue;
            for (org.fentanylsolutions.mobrewind.common.entity.EntityCachalotPart part : whale.whaleParts)
                if (part.boundingBox.intersectsWith(bounds) && (filter == null || filter.isEntityApplicable(part))
                    && !result.contains(part)) result.add(part);
        }
        for (Object o : world.getEntitiesWithinAABB(EntityCaveCentipede.class, bounds.expand(9, 9, 9))) {
            EntityCaveCentipede head = (EntityCaveCentipede) o;
            if (!head.isEntityAlive()) continue;
            for (EntityCaveCentipedePart part : head.getSegments())
                if (part.isActive() && part.boundingBox.intersectsWith(bounds)
                    && (filter == null || filter.isEntityApplicable(part))
                    && !result.contains(part)) result.add(part);
        }
    }
}

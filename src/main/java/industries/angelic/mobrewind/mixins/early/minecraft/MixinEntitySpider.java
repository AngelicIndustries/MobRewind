package industries.angelic.mobrewind.mixins.early.minecraft;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntitySpider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import industries.angelic.mobrewind.common.entity.EntityFly;
import industries.angelic.mobrewind.config.MobConfig;

/** Adds the source's default-on reciprocal Spider predation for Flies to the legacy Spider AI. */
@Mixin(EntitySpider.class)
public abstract class MixinEntitySpider {

    @Inject(method = "findPlayerToAttack", at = @At("RETURN"), cancellable = true)
    private void mobrewind$findFlyTarget(CallbackInfoReturnable<Entity> callback) {
        if (!MobConfig.spidersAttackFlies || callback.getReturnValue() != null) return;
        EntitySpider spider = (EntitySpider) (Object) this;
        // It asks every tick while it has no target.
        if (spider.getRNG()
            .nextInt(10) != 0) return;
        @SuppressWarnings("unchecked")
        List<EntityFly> flies = spider.worldObj
            .getEntitiesWithinAABB(EntityFly.class, spider.boundingBox.expand(16, 16, 16));
        EntityFly nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (EntityFly fly : flies) {
            double distance = spider.getDistanceSqToEntity(fly);
            if (fly.isEntityAlive() && distance < nearestDistance && spider.canEntityBeSeen(fly)) {
                nearest = fly;
                nearestDistance = distance;
            }
        }
        if (nearest != null) callback.setReturnValue(nearest);
    }
}

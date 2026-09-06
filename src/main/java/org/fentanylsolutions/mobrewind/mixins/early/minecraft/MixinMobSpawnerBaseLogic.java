package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.EntityLiving;
import net.minecraft.tileentity.MobSpawnerBaseLogic;

import org.fentanylsolutions.mobrewind.common.entity.EntityFly;
import org.fentanylsolutions.mobrewind.common.entity.EntityHummingbird;
import org.fentanylsolutions.mobrewind.common.entity.EntityOrca;
import org.fentanylsolutions.mobrewind.common.entity.EntitySunbird;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Preserves the source Fly's explicit bypass of natural placement checks when created by a mob spawner. */
@Mixin(MobSpawnerBaseLogic.class)
public abstract class MixinMobSpawnerBaseLogic {

    @Redirect(
        method = "updateSpawner",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLiving;getCanSpawnHere()Z"),
        require = 1)
    private boolean mobrewind$allowSpawnerFly(EntityLiving entity) {
        return entity instanceof EntityFly || entity instanceof EntityHummingbird
            || entity instanceof EntityOrca
            || entity instanceof EntitySunbird
            || entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityBlobfish
            || entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntitySeal
            || entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCockroach
            || entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntityShoebill
            || entity.getCanSpawnHere();
    }
}

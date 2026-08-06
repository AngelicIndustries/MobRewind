package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.Entity;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Makes the legacy chunk-generation spawning path honor the Crocodile's modern substrate and height predicate. */
@Mixin(SpawnerAnimals.class)
public abstract class MixinSpawnerAnimals {

    @Redirect(
        method = "performWorldGenSpawning",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/World;spawnEntityInWorld(Lnet/minecraft/entity/Entity;)Z"),
        require = 1)
    private static boolean mobrewind$validateWorldgenCrocodileSpawn(World world, Entity entity) {
        if (entity instanceof EntityCrocodile && !((EntityCrocodile) entity).getCanSpawnHere()) return false;
        return world.spawnEntityInWorld(entity);
    }
}

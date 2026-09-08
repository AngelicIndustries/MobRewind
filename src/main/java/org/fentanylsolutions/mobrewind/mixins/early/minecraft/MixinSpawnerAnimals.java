package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.Entity;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;
import org.fentanylsolutions.mobrewind.common.entity.EntitySunbird;
import org.fentanylsolutions.mobrewind.common.event.SpawnChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** Makes legacy chunk-generation spawning honor source predicates omitted by vanilla 1.7's worldgen path. */
@Mixin(SpawnerAnimals.class)
public abstract class MixinSpawnerAnimals {

    @org.spongepowered.asm.mixin.Shadow
    private java.util.HashMap<net.minecraft.world.ChunkCoordIntPair, Boolean> eligibleChunksForSpawning;

    @org.spongepowered.asm.mixin.injection.Inject(
        method = "findChunksForSpawning",
        at = @At("RETURN"),
        cancellable = true,
        require = 1)
    private void mobrewind$shallowLavaSpawns(net.minecraft.world.WorldServer world, boolean hostile, boolean peaceful,
        boolean animals, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Integer> callback) {
        if (!peaceful) return;
        callback.setReturnValue(
            callback.getReturnValue() + org.fentanylsolutions.mobrewind.common.event.StradpoleSpawnHandler
                .spawn(world, peaceful, SpawnChunkAccess.eligible(this, eligibleChunksForSpawning)));
    }

    // Compose with ArchaicFix's collision redirect instead of competing for this invocation.
    @WrapOperation(
        method = "performWorldGenSpawning",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/World;spawnEntityInWorld(Lnet/minecraft/entity/Entity;)Z"),
        require = 1)
    private static boolean mobrewind$validateWorldgenCrocodileSpawn(World world, Entity entity,
        Operation<Boolean> original) {
        if (entity instanceof EntityCrocodile && !((EntityCrocodile) entity).getCanSpawnHere()) return false;
        if (entity instanceof EntitySunbird && !((EntitySunbird) entity).getCanSpawnHere()) return false;
        if (entity instanceof org.fentanylsolutions.mobrewind.common.entity.EntitySeal
            && !((org.fentanylsolutions.mobrewind.common.entity.EntitySeal) entity).getCanSpawnHere()) return false;
        return original.call(world, entity);
    }
}

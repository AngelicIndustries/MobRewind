package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import java.util.List;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.event.ForgeEventFactory;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Copy scoped spawn lists before Forge events; never mutate a shared biome list for a structure. */
@Mixin(WorldServer.class)
public abstract class MixinWorldServer {

    @Redirect(
        method = "spawnRandomCreature",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraftforge/event/ForgeEventFactory;getPotentialSpawns(Lnet/minecraft/world/WorldServer;Lnet/minecraft/entity/EnumCreatureType;IIILjava/util/List;)Ljava/util/List;",
            remap = false),
        require = 1)
    private List<BiomeGenBase.SpawnListEntry> mobrewind$scopedSoulVulture(WorldServer world, EnumCreatureType type,
        int x, int y, int z, List<BiomeGenBase.SpawnListEntry> original) {
        return ForgeEventFactory.getPotentialSpawns(
            world,
            type,
            x,
            y,
            z,
            org.fentanylsolutions.mobrewind.common.event.SoulVultureSpawnHandler
                .augment(world, type, x, y, z, original));
    }
}

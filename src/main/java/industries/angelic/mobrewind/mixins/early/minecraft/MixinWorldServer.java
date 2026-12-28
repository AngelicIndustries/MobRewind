package industries.angelic.mobrewind.mixins.early.minecraft;

import java.util.List;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import industries.angelic.mobrewind.common.event.SoulVultureSpawnHandler;

/** Augment the provider's list before Forge. Leave the Forge call and weighted draw available to other spawners. */
@Mixin(WorldServer.class)
public abstract class MixinWorldServer {

    @ModifyExpressionValue(
        method = "spawnRandomCreature",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/chunk/IChunkProvider;getPossibleCreatures(Lnet/minecraft/entity/EnumCreatureType;III)Ljava/util/List;"),
        require = 1)
    private List<BiomeGenBase.SpawnListEntry> mobrewind$scopedSoulVulture(List<BiomeGenBase.SpawnListEntry> original,
        EnumCreatureType type, int x, int y, int z) {
        return SoulVultureSpawnHandler.augment((WorldServer) (Object) this, type, x, y, z, original);
    }
}

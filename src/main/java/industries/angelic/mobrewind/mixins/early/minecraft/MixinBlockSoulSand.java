package industries.angelic.mobrewind.mixins.early.minecraft;

import net.minecraft.block.BlockSoulSand;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.mobrewind.common.event.RoadrunnerBootsHandler;

@Mixin(BlockSoulSand.class)
public abstract class MixinBlockSoulSand {

    @Inject(method = "onEntityCollidedWithBlock", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$letRoadrunnerBootsRunNormally(World world, int x, int y, int z, Entity entity,
        CallbackInfo callback) {
        if (RoadrunnerBootsHandler.ignoresSoulSandSlowdown(entity)) callback.cancel();
    }
}

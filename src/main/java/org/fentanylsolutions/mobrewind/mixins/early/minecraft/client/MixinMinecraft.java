package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourcePack;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Mixin(Minecraft.class)
public abstract class MixinMinecraft {

    @Shadow
    private java.util.List<IResourcePack> defaultResourcePacks;

    @Inject(method = "refreshResources", at = @At("HEAD"), require = 1)
    private void mobrewind$refreshImportedAssets(CallbackInfo ci) {
        org.fentanylsolutions.mobrewind.client.ThirdPartyAssetPacks
            .refresh(defaultResourcePacks, ((Minecraft) (Object) this).mcDataDir);
    }

    /**
     * Vanilla permanently switches to first person when the player's eyes enter an opaque block. A dragged player can
     * brush a platform edge for a frame while held in the serpent's mouth; keep their chosen perspective in that one
     * controlled case. The normal F5 perspective control remains untouched.
     */
    @ModifyExpressionValue(
        method = "runGameLoop",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/entity/EntityClientPlayerMP;isEntityInsideOpaqueBlock()Z"),
        require = 1)
    private boolean mobrewind$preservePerspectiveWhileBoneSerpentDragged(boolean insideOpaqueBlock) {
        Minecraft minecraft = (Minecraft) (Object) this;
        return insideOpaqueBlock
            && (minecraft.thePlayer == null || !(minecraft.thePlayer.ridingEntity instanceof EntityBoneSerpent));
    }
}

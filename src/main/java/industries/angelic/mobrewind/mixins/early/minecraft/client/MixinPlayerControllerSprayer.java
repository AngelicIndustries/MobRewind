package industries.angelic.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.multiplayer.PlayerControllerMP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import industries.angelic.mobrewind.common.item.ItemBloodSprayer;

@Mixin(PlayerControllerMP.class)
public abstract class MixinPlayerControllerSprayer {

    /** Modern cooldowns gate use BEFORE its packet. Gating only Item.onItemRightClick is too late. */
    @Inject(method = "sendUseItem", at = @At("HEAD"), cancellable = true, require = 1)
    private void mobrewind$gateSprayerUsePacket(EntityPlayer player, World world, ItemStack stack,
        CallbackInfoReturnable<Boolean> cir) {
        if (stack != null && stack.getItem() instanceof ItemBloodSprayer && ItemBloodSprayer.isReloading(player))
            cir.setReturnValue(false);
        if (stack != null && stack.getItem() instanceof industries.angelic.mobrewind.common.item.ItemHemolymphBlaster
            && industries.angelic.mobrewind.common.item.ItemHemolymphBlaster.isReloading(player))
            cir.setReturnValue(false);
    }
}

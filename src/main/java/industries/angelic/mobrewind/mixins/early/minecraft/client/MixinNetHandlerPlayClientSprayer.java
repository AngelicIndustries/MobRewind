package industries.angelic.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import industries.angelic.mobrewind.client.BloodSprayerStackSync;

@Mixin(NetHandlerPlayClient.class)
public abstract class MixinNetHandlerPlayClientSprayer {

    @Redirect(
        method = "handleSetSlot",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/inventory/Container;putStackInSlot(ILnet/minecraft/item/ItemStack;)V"),
        require = 2)
    private void mobrewind$keepSprayerUseAcrossDurabilitySync(Container container, int slot, ItemStack incoming) {
        container.putStackInSlot(
            slot,
            BloodSprayerStackSync.reconcile(
                container.getSlot(slot)
                    .getStack(),
                incoming));
    }
}

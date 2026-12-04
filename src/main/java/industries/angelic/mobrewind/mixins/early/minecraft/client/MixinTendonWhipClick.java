package industries.angelic.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.MovingObjectPosition;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.mobrewind.common.item.ItemTendonWhip;
import industries.angelic.mobrewind.common.network.MobRewindNetwork;

/** A left click at nothing with a tendon whip lashes it, which 1.7.10 never tells the server about. */
@Mixin(Minecraft.class)
public abstract class MixinTendonWhipClick {

    @Inject(method = "func_147116_af", at = @At("HEAD"), require = 1)
    private void mobrewind$whipAtNothing(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.thePlayer == null || mc.thePlayer.getHeldItem() == null
            || !(mc.thePlayer.getHeldItem()
                .getItem() instanceof ItemTendonWhip))
            return;
        if (mc.objectMouseOver == null || mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.MISS)
            MobRewindNetwork.requestTendonWhip();
    }
}

package industries.angelic.mobrewind.mixins.late.etfuturum;

import net.minecraft.entity.player.EntityPlayerMP;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import ganymedes01.etfuturum.elytra.IElytraPlayer;
import ganymedes01.etfuturum.network.StartElytraFlyingHandler;
import ganymedes01.etfuturum.network.StartElytraFlyingMessage;
import industries.angelic.mobrewind.common.item.ItemTarantulaHawkElytra;
import industries.angelic.mobrewind.common.network.MobRewindNetwork;

/** EFR has a second concrete-item guard in its takeoff handler, in addition to getElytra. */
@Mixin(value = StartElytraFlyingHandler.class, remap = false)
public abstract class MixinHawkTakeoff {

    @Inject(
        method = "onMessage(Lganymedes01/etfuturum/network/StartElytraFlyingMessage;Lcpw/mods/fml/common/network/simpleimpl/MessageContext;)Lcpw/mods/fml/common/network/simpleimpl/IMessage;",
        at = @At("HEAD"),
        cancellable = true,
        require = 1,
        remap = false)
    private void mobrewind$hawkTakeoff(StartElytraFlyingMessage message, MessageContext context,
        CallbackInfoReturnable<IMessage> ci) {
        EntityPlayerMP p = context.getServerHandler().playerEntity;
        if (!ItemTarantulaHawkElytra.isHawk(p.getEquipmentInSlot(3))) return;
        ci.setReturnValue(null);
        MobRewindNetwork.enqueueServerTask(() -> {
            if (!(p instanceof IElytraPlayer) || !p.isEntityAlive()
                || !p.playerNetServerHandler.netManager.isChannelOpen()
                || p.onGround
                || p.isInWater()
                || p.isRiding()
                || p.capabilities.isFlying
                || !ItemTarantulaHawkElytra.usable(p.getEquipmentInSlot(3))
                || !ganymedes01.etfuturum.configuration.configs.ConfigMixins.enableNewElytraTakeoffLogic
                    && p.motionY >= 0)
                return;
            IElytraPlayer glider = (IElytraPlayer) p;
            if (!glider.etfu$isElytraFlying()) glider.etfu$setElytraFlying(true);
        });
    }
}

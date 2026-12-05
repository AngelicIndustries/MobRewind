package industries.angelic.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityTrackerEntry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import industries.angelic.mobrewind.common.entity.MobLocomotion;

/**
 * The tracker sends a move only once a mob has gone an eighth of a block. A slow mob, tracked every tick as most of
 * ours are, reaches the client in bursts: it stops for a tick every few ticks and its legs hitch with it. Modern
 * versions send any move, and for our mobs so does this, at 1.7.10's thirty-second of a block.
 */
@Mixin(EntityTrackerEntry.class)
public abstract class MixinTrackerSmallMoves {

    @ModifyConstant(
        method = "sendLocationToAllClients",
        constant = { @Constant(intValue = 4, ordinal = 0), @Constant(intValue = 4, ordinal = 1),
            @Constant(intValue = 4, ordinal = 2) },
        require = 3)
    private int mobrewind$anyMove(int threshold) {
        Entity entity = ((EntityTrackerEntry) (Object) this).myEntity;
        return entity instanceof EntityLivingBase && MobLocomotion.owns(entity.getClass()) ? 1 : threshold;
    }
}

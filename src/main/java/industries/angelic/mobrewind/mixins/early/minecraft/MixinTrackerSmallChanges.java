package industries.angelic.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EntityTrackerEntry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import industries.angelic.mobrewind.common.entity.MobLocomotion;

/**
 * The tracker sends a move only once a mob has gone an eighth of a block, and a turn of body or head only past 5.6
 * degrees. A slow mob, tracked every tick as most of ours are, reaches the client in bursts: it stops for a tick every
 * few ticks and its legs hitch with it, and a long neck jerks round in steps. Modern versions send any move and any
 * turn of 1.4 degrees, and for our mobs so does this, at 1.7.10's thirty-second of a block.
 */
@Mixin(EntityTrackerEntry.class)
public abstract class MixinTrackerSmallChanges {

    // In order: the move's three axes, then yaw and pitch, the same for a rider, and the head's yaw.
    @ModifyConstant(
        method = "sendLocationToAllClients",
        constant = { @Constant(intValue = 4, ordinal = 0), @Constant(intValue = 4, ordinal = 1),
            @Constant(intValue = 4, ordinal = 2), @Constant(intValue = 4, ordinal = 3),
            @Constant(intValue = 4, ordinal = 4), @Constant(intValue = 4, ordinal = 5),
            @Constant(intValue = 4, ordinal = 6), @Constant(intValue = 4, ordinal = 7) },
        require = 8)
    private int mobrewind$anyChange(int threshold) {
        Entity entity = ((EntityTrackerEntry) (Object) this).myEntity;
        return entity instanceof EntityLivingBase && MobLocomotion.owns(entity.getClass()) ? 1 : threshold;
    }
}

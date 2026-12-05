package industries.angelic.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.EntityLivingBase;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The turn a client-side mob is easing into from its tracker's packets. */
@Mixin(EntityLivingBase.class)
public interface AccessorLivingTurn {

    @Accessor("newPosRotationIncrements")
    int mobrewind$turnSteps();

    @Accessor("newRotationYaw")
    double mobrewind$turnYaw();

    @Accessor("newRotationPitch")
    double mobrewind$turnPitch();
}

package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.mobrewind.common.event.EmuDefense;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Cancel the selected collision, preserving flight instead of bouncing on damage=false. */
@Mixin({ EntityThrowable.class, EntityFireball.class })
public abstract class MixinEmuProjectileCollisions {

    @ModifyVariable(method = "onUpdate", at = @At("STORE"), ordinal = 0, require = 1)
    private MovingObjectPosition mobrewind$emuDodge(MovingObjectPosition hit) {
        // Its OG manually traces an Entity and never posts ProjectileImpactEvent. Our Throwable base is an adapter.
        if ((Object) this instanceof org.fentanylsolutions.mobrewind.common.entity.EntityMosquitoSpit) return hit;
        return EmuDefense.impact((Entity) (Object) this, hit);
    }
}

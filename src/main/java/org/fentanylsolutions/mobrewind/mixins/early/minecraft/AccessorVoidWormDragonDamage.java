package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.util.DamageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exact legacy equivalent of modern EnderDragon.reallyHurt; does not change general dragon damage rules. */
@Mixin(EntityDragon.class)
public interface AccessorVoidWormDragonDamage {

    @Invoker("func_82195_e")
    boolean mobrewind$wormDamage(DamageSource source, float amount);
}

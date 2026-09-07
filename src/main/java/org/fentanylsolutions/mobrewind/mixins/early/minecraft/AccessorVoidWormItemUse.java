package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Native's public getter is client-only; the held-use authority itself exists on both sides. */
@Mixin(EntityPlayer.class)
public interface AccessorVoidWormItemUse {

    @Accessor("itemInUse")
    ItemStack mobrewind$carverUseStack();
}

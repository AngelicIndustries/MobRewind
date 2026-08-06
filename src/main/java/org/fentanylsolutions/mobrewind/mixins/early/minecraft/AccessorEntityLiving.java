package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityMoveHelper;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EntityLiving.class)
public interface AccessorEntityLiving {

    @Accessor("moveHelper")
    void mobrewind$setMoveHelper(EntityMoveHelper moveHelper);
}

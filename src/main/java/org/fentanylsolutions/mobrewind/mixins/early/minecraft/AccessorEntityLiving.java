package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityLookHelper;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.pathfinding.PathNavigate;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EntityLiving.class)
public interface AccessorEntityLiving {

    @Accessor("navigator")
    void mobrewind$setNavigator(PathNavigate navigator);

    @Accessor("moveHelper")
    void mobrewind$setMoveHelper(EntityMoveHelper moveHelper);

    @Accessor("lookHelper")
    void mobrewind$setLookHelper(EntityLookHelper lookHelper);
}

package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.passive.EntityAnimal;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Passive rollback access for rejected offspring spawns and canceled damage. */
@Mixin(EntityAnimal.class)
public interface AccessorAnimalLove {

    @Accessor("inLove")
    int mobrewind$getLoveTime();

    @Accessor("inLove")
    void mobrewind$setLoveTime(int ticks);
}

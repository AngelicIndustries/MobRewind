package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.EntityTiger;
import org.fentanylsolutions.mobrewind.common.entity.TigerFoliage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Source custom collision: only the tiger passes leaves/bamboo; all other blocks/entities stay native. */
@Mixin(World.class)
public abstract class MixinTigerFoliage {

    @Redirect(
        method = "getCollidingBoundingBoxes",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/block/Block;addCollisionBoxesToList(Lnet/minecraft/world/World;IIILnet/minecraft/util/AxisAlignedBB;Ljava/util/List;Lnet/minecraft/entity/Entity;)V"),
        require = 1)
    private void mobrewind$tigerFoliage(Block b, World w, int x, int y, int z, AxisAlignedBB box,
        List<AxisAlignedBB> out, Entity e) {
        if (!(e instanceof EntityTiger) || !TigerFoliage.passes(b, w, x, y, z))
            b.addCollisionBoxesToList(w, x, y, z, box, out, e);
    }
}

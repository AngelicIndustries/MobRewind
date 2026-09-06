package org.fentanylsolutions.mobrewind.common.event;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Called at the source LivingUpdate point on both sides, including mobs wearing the leggings. */
public final class CentipedeEquipmentHandler {

    public static void tick(EntityLivingBase entity) {
        ItemStack legs = entity.getEquipmentInSlot(2);
        if (legs != null && legs.getItem() == ModItems.CENTIPEDE_LEGGINGS
            && entity.isCollidedHorizontally
            && !entity.isInWater()) {
            entity.fallDistance = 0;
            entity.motionX = MathHelper.clamp_double(entity.motionX, -.15, .15);
            entity.motionZ = MathHelper.clamp_double(entity.motionZ, -.15, .15);
            entity.motionY = entity.isSneaking() ? 0 : .1;
        }
    }

    private CentipedeEquipmentHandler() {}
}

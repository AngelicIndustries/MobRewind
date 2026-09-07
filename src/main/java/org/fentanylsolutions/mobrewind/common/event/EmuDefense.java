package org.fentanylsolutions.mobrewind.common.event;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.mobrewind.common.entity.EntityEmu;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

/** Exact optional projectile-provider hook and post-armor/absorption leggings mitigation. */
public final class EmuDefense {

    public static MovingObjectPosition impact(Entity projectile, MovingObjectPosition hit) {
        return hit != null && hit.entityHit instanceof EntityEmu
            && ((EntityEmu) hit.entityHit).dodgeProjectile(projectile) ? null : hit;
    }

    public static boolean wearing(EntityLivingBase e) {
        ItemStack s = e.getEquipmentInSlot(2);
        return s != null && s.getItem() == ModItems.EMU_LEGGINGS;
    }

    public static float finalDamage(EntityLivingBase e, DamageSource source, float damage) {
        return !e.worldObj.isRemote && damage > 0
            && source.isProjectile()
            && wearing(e)
            && e.getRNG()
                .nextFloat() < MobConfig.emuPantsDodgeChance ? 0 : damage;
    }

    private EmuDefense() {}
}

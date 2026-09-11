package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.api.boat.BoatRegistry;

/** Boat combat uses the provider's damage/drop handling, including EFR seats and chest cargo. */
public final class ColossoteusBoatCombat {

    private ColossoteusBoatCombat() {}

    public static boolean floating(Entity boat) {
        return BoatRegistry.isBoat(boat)
            && boat.worldObj.isMaterialInBB(boat.boundingBox.addCoord(0, -.5, 0), Material.water);
    }

    public static Entity boat(EntityLivingBase target) {
        Entity boat = BoatRegistry.getPassengerBoat(target);
        return floating(boat) ? boat : null;
    }

    public static boolean aquatic(EntityLivingBase target) {
        return target != null && (target.isInWater() || boat(target) != null);
    }

    /** Aim at the wet hull, not the dry rider's eyes. The pulse still expires outside water. */
    public static double aimY(EntityLivingBase target) {
        Entity boat = boat(target);
        return boat == null ? target.posY + target.getEyeHeight() : boat.boundingBox.minY - .25;
    }

    public static double mouthDistanceSq(EntityColossoteus mob, Entity boat) {
        AxisAlignedBB box = boat.boundingBox;
        double dx = mob.mouthX() - MathHelper.clamp_double(mob.mouthX(), box.minX, box.maxX);
        double dy = mob.mouthY() - MathHelper.clamp_double(mob.mouthY(), box.minY, box.maxY);
        double dz = mob.mouthZ() - MathHelper.clamp_double(mob.mouthZ(), box.minZ, box.maxZ);
        return dx * dx + dy * dy + dz * dz;
    }

    public static boolean breakHull(EntityColossoteus mob, Entity boat, DamageSource source) {
        if (mob == null || mob.worldObj.isRemote
            || boat == null
            || boat.worldObj != mob.worldObj
            || !floating(boat)
            || !mob.worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing"))
            return false;
        boolean accepted = boat.attackEntityFrom(source, 10);
        mob.traceCombat(
            "BOAT_HIT",
            "boat=" + boat.getEntityId()
                + " source="
                + source.damageType
                + " accepted="
                + accepted
                + " destroyed="
                + boat.isDead);
        return accepted;
    }

    public static boolean bite(EntityColossoteus mob, Entity boat) {
        List<EntityPlayer> passengers = BoatRegistry.getPlayerPassengers(boat);
        DamageSource source = DamageSource.causeMobDamage(mob);
        boolean accepted = breakHull(mob, boat, source);
        float damage = (float) mob.getEntityAttribute(SharedMonsterAttributes.attackDamage)
            .getAttributeValue() * .5F;
        for (EntityPlayer player : passengers) if (player.isEntityAlive() && !player.capabilities.isCreativeMode)
            accepted |= player.attackEntityFrom(source, damage);
        return accepted;
    }
}

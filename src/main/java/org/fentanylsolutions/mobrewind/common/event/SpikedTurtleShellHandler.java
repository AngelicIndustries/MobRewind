/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.event;

import java.util.UUID;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.ISpecialArmor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;

import org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Scoped modern helmet effects. Foreign special-armor providers retain ownership of their damage rules. */
public final class SpikedTurtleShellHandler {

    public static final UUID RESIST_ID = UUID.fromString("7b59b402-0985-4de7-9d46-68616aee235d");
    private static final AttributeModifier RESIST = new AttributeModifier(
        RESIST_ID,
        "Mob Rewind Spiked Turtle Shell",
        .2,
        0).setSaved(false);
    private static final ThreadLocal<Boolean> RETALIATING = ThreadLocal.withInitial(() -> false);

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new SpikedTurtleShellHandler());
    }

    public static boolean wearing(EntityLivingBase e) {
        ItemStack s = e.getEquipmentInSlot(4);
        return s != null && s.getItem() == ModItems.SPIKED_TURTLE_SHELL;
    }

    @SubscribeEvent
    public void living(LivingUpdateEvent event) {
        if (!event.entityLiving.worldObj.isRemote) update(event.entityLiving);
    }

    public static void update(EntityLivingBase e) {
        IAttributeInstance attribute = e.getEntityAttribute(SharedMonsterAttributes.knockbackResistance);
        boolean active = wearing(e);
        if (attribute != null) {
            if (active && attribute.getModifier(RESIST_ID) == null) attribute.applyModifier(RESIST);
            else if (!active && attribute.getModifier(RESIST_ID) != null) attribute.removeModifier(RESIST);
        }
        if (active && e instanceof EntityPlayer && !e.isInsideOfMaterial(Material.water))
            e.addPotionEffect(new PotionEffect(Potion.waterBreathing.id, 310, 0));
    }

    public static boolean hasModernArmor(EntityLivingBase e) {
        return wearing(e) || EmuDefense.wearing(e) || modernHat(e);
    }

    /** An installed armor overhaul owns its formula and durability, including its VANILLA configuration. */
    public static boolean usesModernArmor(EntityLivingBase e) {
        return !Loader.isModLoaded("armorcalcmixin") && hasModernArmor(e);
    }

    private static boolean modernHat(EntityLivingBase e) {
        ItemStack hat = e.getEquipmentInSlot(4);
        return hat != null && (hat.getItem() instanceof org.fentanylsolutions.mobrewind.common.item.ItemFedora
            || hat.getItem() instanceof org.fentanylsolutions.mobrewind.common.item.ItemSombrero);
    }

    private static float ownToughness(EntityLivingBase e) {
        return (wearing(e) ? 1 : 0) + (EmuDefense.wearing(e) ? .5F : 0) + (modernHat(e) ? .5F : 0);
    }

    public static float applyArmor(EntityLivingBase e, ItemStack[] armor, DamageSource source, double damage,
        Operation<Float> original) {
        if (!usesModernArmor(e) || source.isUnblockable()) return original.call(e, armor, source, damage);
        float points = 0, toughness = ownToughness(e);
        for (ItemStack s : armor) if (s != null) {
            if (s.getItem() instanceof ISpecialArmor) return original.call(e, armor, source, damage);
            if (s.getItem() instanceof ItemArmor) {
                ItemArmor item = (ItemArmor) s.getItem();
                points += item.damageReduceAmount;
                if (item.getArmorMaterial() == ItemArmor.ArmorMaterial.DIAMOND) toughness += 2;
            }
        }
        // Modern ordinary armor wears by incoming damage/4, not each legacy piece's absorbed fraction.
        int wear = Math.max(1, (int) (damage / 4));
        if (damage > 0) for (int slot = 0; slot < armor.length; slot++) {
            ItemStack s = armor[slot];
            if (s == null || !(s.getItem() instanceof ItemArmor)) continue;
            s.damageItem(wear, e);
            if (s.stackSize <= 0 && armor[slot] == s) armor[slot] = null;
        }
        return EntityAlligatorSnappingTurtle.armoredDamage((float) damage, points, toughness);
    }

    public static final class DamageFrame {

        private final float before;
        private final boolean helmet;

        public DamageFrame(EntityPlayer p) {
            before = p.getHealth() + p.getAbsorptionAmount();
            helmet = wearing(p);
        }

        public void finish(EntityPlayer p, DamageSource source) {
            if (!helmet || p.worldObj.isRemote
                || p.getHealth() + p.getAbsorptionAmount() >= before
                || RETALIATING.get()
                || "thorns".equals(source.damageType)
                || !(source.getEntity() instanceof EntityLivingBase)) return;
            EntityLivingBase attacker = (EntityLivingBase) source.getEntity();
            if (attacker == p || !attacker.isEntityAlive()
                || attacker.getDistanceToEntity(p) >= attacker.width + p.width + .5) return;
            if (attacker instanceof EntityPlayer && !p.canAttackPlayer((EntityPlayer) attacker)) return;
            float old = attacker.getHealth() + attacker.getAbsorptionAmount();
            double x = attacker.motionX, y = attacker.motionY, z = attacker.motionZ;
            RETALIATING.set(true);
            try {
                attacker.attackEntityFrom(DamageSource.causeThornsDamage(p), 1);
                if (attacker.getHealth() + attacker.getAbsorptionAmount() < old) {
                    double resistance = MathHelper.clamp_double(
                        attacker.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                            .getAttributeValue(),
                        0,
                        1);
                    double strength = .5 * (1 - resistance), angle = Math.toRadians(attacker.rotationYaw + 180);
                    attacker.motionX = x * .5 - Math.sin(angle) * strength;
                    attacker.motionZ = z * .5 + Math.cos(angle) * strength;
                    attacker.motionY = attacker.onGround ? Math.min(.4, y * .5 + strength) : y;
                    attacker.isAirBorne = true;
                    attacker.velocityChanged = true;
                } else {
                    attacker.motionX = x;
                    attacker.motionY = y;
                    attacker.motionZ = z;
                }
            } finally {
                RETALIATING.set(false);
            }
        }
    }

    public static float mobArmor(EntityLivingBase e, float damage) {
        float toughness = ownToughness(e);
        for (int slot = 1; slot <= 4; slot++) {
            ItemStack s = e.getEquipmentInSlot(slot);
            if (s != null && s.getItem() instanceof ItemArmor
                && ((ItemArmor) s.getItem()).getArmorMaterial() == ItemArmor.ArmorMaterial.DIAMOND) toughness += 2;
        }
        return EntityAlligatorSnappingTurtle.armoredDamage(damage, e.getTotalArmorValue(), toughness);
    }

    public static boolean bonusKnockback(EntityLivingBase e, double x, double z) {
        if (!wearing(e)) return false;
        update(e);
        double retain = 1 - MathHelper.clamp_double(
            e.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                .getAttributeValue(),
            0,
            1);
        e.motionX = e.motionX * .5 + x * retain;
        e.motionZ = e.motionZ * .5 + z * retain;
        return true;
    }

    /** Modern resistance is deterministic, not the legacy random all-or-nothing roll. */
    public static boolean knockback(EntityLivingBase e, double dx, double dz) {
        if (!wearing(e)) return false;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1E-8) return true;
        update(e);
        double strength = .4 * (1 - MathHelper.clamp_double(
            e.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                .getAttributeValue(),
            0,
            1));
        e.motionX = e.motionX * .5 - dx / length * strength;
        e.motionZ = e.motionZ * .5 - dz / length * strength;
        if (e.onGround) e.motionY = Math.min(.4, e.motionY * .5 + strength);
        e.isAirBorne = true;
        return true;
    }

    private SpikedTurtleShellHandler() {}
}

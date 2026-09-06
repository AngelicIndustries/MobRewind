/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class PotionSoulsteal extends Potion {

    PotionSoulsteal(int id) {
        super(id, false, 0x93FDFF);
        setPotionName("potion.soulsteal");
    }

    public static float chance(int amplifier) {
        return Math.min(1, .5F + Math.max(0, amplifier) * .25F);
    }

    public static float healing(float damage, int amplifier) {
        float level = Math.max(0, amplifier) + 1F;
        return Math.min(Math.max(0, damage) * .5F * level, 2 + 2 * level);
    }

    public static void afterDamage(EntityLivingBase victim, DamageSource source, float damage) {
        if (victim.worldObj.isRemote || damage <= 0
            || ModEffects.SOULSTEAL == null
            || !(source.getEntity() instanceof EntityLivingBase)) return;
        EntityLivingBase attacker = (EntityLivingBase) source.getEntity();
        PotionEffect effect = attacker.getActivePotionEffect(ModEffects.SOULSTEAL);
        if (attacker == victim || !attacker.isEntityAlive()
            || attacker.worldObj != victim.worldObj
            || effect == null
            || attacker.getHealth() >= attacker.getMaxHealth()) return;
        if (attacker.getRNG()
            .nextFloat() < chance(effect.getAmplifier())) attacker.heal(healing(damage, effect.getAmplifier()));
    }

    @Override
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        mc.getTextureManager()
            .bindTexture(new ResourceLocation("mobrewind:textures/mob_effect/soulsteal.png"));
        GL11.glColor4f(1, 1, 1, 1);
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }
}

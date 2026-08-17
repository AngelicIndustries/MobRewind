/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Sunbird's Blessing and Curse share one source implementation with opposite vertical effects. */
final class PotionSunbird extends Potion {

    private static final ResourceLocation BLESSING_ICON = icon("sunbird_blessing.png");
    private static final ResourceLocation CURSE_ICON = icon("sunbird_curse.png");
    private final boolean curse;

    PotionSunbird(int id, boolean curse) {
        super(id, curse, 0xFFEAB9);
        this.curse = curse;
        setPotionName(curse ? "potion.sunbird_curse" : "potion.sunbird_blessing");
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (curse) {
            boolean forceFall = !(entity instanceof EntityPlayer);
            if (entity instanceof EntityPlayer) {
                EntityPlayer player = (EntityPlayer) entity;
                forceFall = !player.capabilities.isCreativeMode || !player.capabilities.isFlying;
            }
            if (forceFall && !entity.onGround) entity.motionY = cursedMotion(entity.motionY);
            return;
        }

        entity.fallDistance = 0;
        if (!entity.onGround && !entity.isSneaking() && entity.motionY < 0)
            entity.motionY = blessedMotion(entity.motionY);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration > 0;
    }

    @Override
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft minecraft) {
        minecraft.getTextureManager()
            .bindTexture(curse ? CURSE_ICON : BLESSING_ICON);
        GL11.glColor4f(1, 1, 1, 1);
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }

    static double blessedMotion(double motionY) {
        return motionY * 0.6D;
    }

    static double cursedMotion(double motionY) {
        return motionY - 0.2D;
    }

    private static ResourceLocation icon(String name) {
        return new ResourceLocation(MobRewind.MODID, "textures/mob_effect/" + name);
    }
}

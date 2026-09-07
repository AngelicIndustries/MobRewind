/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Source blessing is a marker; fear removes base walk speed and upward motion outside water. */
final class PotionTiger extends Potion {

    private final boolean fear;

    PotionTiger(int id, boolean fear) {
        super(id, fear, fear ? 0x7474F7 : 0xFFD75E);
        this.fear = fear;
        setPotionName(fear ? "potion.fear" : "potion.tigers_blessing");
        if (fear) func_111184_a(SharedMonsterAttributes.movementSpeed, "7107DE5E-7CE8-4030-940E-514C1F160890", -1, 1);
    }

    public boolean isReady(int duration, int amplifier) {
        return fear && duration > 0;
    }

    public void performEffect(EntityLivingBase e, int amplifier) {
        if (fear && e.motionY > 0 && !e.isInWater()) e.motionY = 0;
    }

    public boolean hasStatusIcon() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        mc.getTextureManager()
            .bindTexture(
                new ResourceLocation("mobrewind:textures/mob_effect/" + (fear ? "fear" : "tigers_blessing") + ".png"));
        GL11.glColor4f(1, 1, 1, 1);
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }
}

/* Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

final class PotionPoisonResistance extends Potion {

    PotionPoisonResistance(int id) {
        super(id, false, 0x51FFAF);
        setPotionName("potion.poison_resistance");
    }

    /** Invoke before vanilla's potion-map iterator, not from performEffect while it is being iterated. */
    public static void removePoison(EntityLivingBase entity) {
        if (!entity.worldObj.isRemote && ModEffects.POISON_RESISTANCE != null
            && entity.isPotionActive(ModEffects.POISON_RESISTANCE)
            && entity.isPotionActive(Potion.poison)) entity.removePotionEffect(Potion.poison.id);
    }

    @Override
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        mc.getTextureManager()
            .bindTexture(new ResourceLocation("mobrewind:textures/mob_effect/poison_resistance.png"));
        GL11.glColor4f(1, 1, 1, 1);
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }
}

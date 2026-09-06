/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class PotionBugPheromones extends Potion {

    PotionBugPheromones(int id) {
        super(id, false, 0x78464B);
        setPotionName("potion.bug_pheromones");
    }

    public static boolean rejects(EntityLivingBase mob, Entity candidate) {
        return candidate instanceof EntityLivingBase && ModEffects.BUG_PHEROMONES != null
            && mob.getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD
            && mob.getAITarget() != candidate
            && ((EntityLivingBase) candidate).isPotionActive(ModEffects.BUG_PHEROMONES);
    }

    @Override
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        mc.getTextureManager()
            .bindTexture(new ResourceLocation("mobrewind:textures/mob_effect/bug_pheromones.png"));
        GL11.glColor4f(1, 1, 1, 1);
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }
}

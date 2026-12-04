/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Alex's Mobs' Exsanguination, from a frilled shark's bite: its holder bleeds once a second, a point more per level,
 * though never more than the seconds left.
 */
public final class PotionExsanguination extends Potion {

    PotionExsanguination(int id) {
        super(id, true, 0xED5151);
        setPotionName("potion.exsanguination");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration > 0 && duration % 20 == 0;
    }

    @Override
    public void performEffect(EntityLivingBase e, int amplifier) {
        PotionEffect effect = e.getActivePotionEffect(this);
        int seconds = effect == null ? 1 : Math.round(effect.getDuration() / 20F);
        if (!e.worldObj.isRemote) e.attackEntityFrom(DamageSource.generic, Math.min(amplifier + 1, seconds));
        else for (int i = 0; i < 3; i++) e.worldObj.spawnParticle(
            "reddust",
            e.posX + (e.getRNG()
                .nextDouble() - .5) * e.width,
            e.posY + e.getRNG()
                .nextDouble() * e.height,
            e.posZ + (e.getRNG()
                .nextDouble() - .5) * e.width,
            0,
            0,
            0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        mc.getTextureManager()
            .bindTexture(new ResourceLocation("mobrewind:textures/mob_effect/exsanguination.png"));
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }
}

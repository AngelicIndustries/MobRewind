/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Alex's Mobs' Mosquito Repellent, from its stew: crimson mosquitoes keep away from its holder. */
public final class PotionMosquitoRepellent extends Potion {

    PotionMosquitoRepellent(int id) {
        super(id, false, 0xCC7E70);
        setPotionName("potion.mosquito_repellent");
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
            .bindTexture(new ResourceLocation("mobrewind:textures/mob_effect/mosquito_repellent.png"));
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }
}

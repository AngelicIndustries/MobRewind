/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.effect;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry;
import org.fentanylsolutions.mobrewind.common.block.EnderiophageWorldData;
import org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class PotionEnderFlu extends Potion {

    private final Map<EntityLivingBase, PotionEffect> expired = new WeakHashMap<>();

    PotionEnderFlu(int id) {
        super(id, true, 0x6836AA);
        setPotionName("potion.ender_flu");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration == 1;
    }

    @Override
    public void performEffect(EntityLivingBase e, int amplifier) {
        if (e.worldObj.isRemote || !e.isEntityAlive()) return;
        PotionEffect effect = e.getActivePotionEffect(this);
        if (effect == null || effect.getDuration() != 1 || expired.get(e) == effect) return;
        expired.put(e, effect);
        int count = 1 + MathHelper.clamp_int(amplifier, 0, 4);
        if (!EnderiophageRegistry.permit(
            Kind.FLU_HATCH,
            e.worldObj,
            e,
            null,
            MathHelper.floor_double(e.posX),
            MathHelper.floor_double(e.posY),
            MathHelper.floor_double(e.posZ),
            null) || !e.isEntityAlive() || e.getActivePotionEffect(this) != effect || effect.getDuration() != 1) return;
        double x = e.posX, y = e.posY, z = e.posZ;
        net.minecraft.world.World w = e.worldObj;
        e.attackEntityFrom(DamageSource.magic, count * 10);
        // Source hatching is independent of damage acceptance. Its own permission gate controls the births.
        for (int i = 0; i < count; i++) {
            EntityEnderiophage p = new EntityEnderiophage(w);
            p.setPosition(x, y, z);
            p.onSpawnFromEffect();
            p.setSkinForDimension();
            p.setStandardFleeTime();
            EnderiophageWorldData.queuePhage(p, Kind.FLU_HATCH);
        }
        EnderiophageWorldData.get(w)
            .deliver(w);
    }

    @Override
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        mc.getTextureManager()
            .bindTexture(new ResourceLocation("mobrewind:textures/mob_effect/ender_flu.png"));
        GL11.glColor4f(1, 1, 1, 1);
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }
}

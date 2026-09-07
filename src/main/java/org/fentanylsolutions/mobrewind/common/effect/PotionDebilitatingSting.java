/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.effect;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.api.tarantulahawk.TarantulaHawkActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.tarantulahawk.TarantulaHawkRegistry;
import org.fentanylsolutions.mobrewind.common.entity.TarantulaHawkWorldData;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class PotionDebilitatingSting extends Potion {

    private final Map<EntityLivingBase, PotionEffect> expired = new WeakHashMap<>();

    PotionDebilitatingSting(int id) {
        super(id, true, 0xFFF385);
        setPotionName("potion.debilitating_sting");
        // Source reused Fear's UUID. Distinct identity keeps removing one effect from clearing the other.
        func_111184_a(SharedMonsterAttributes.movementSpeed, "7107DE5E-7CE8-4030-940E-514C1F160891", -1, 1);
    }

    public void applyAttributesModifiersToEntity(EntityLivingBase e, BaseAttributeMap map, int amplifier) {
        if (e.getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD)
            super.applyAttributesModifiersToEntity(e, map, amplifier);
    }

    public boolean isReady(int duration, int amplifier) {
        return duration > 0;
    }

    public void performEffect(EntityLivingBase e, int amplifier) {
        if (e.worldObj.isRemote || !e.isEntityAlive()) return;
        PotionEffect effect = e.getActivePotionEffect(this);
        if (effect == null) return;
        if (effect.getDuration() != 1) expired.remove(e);
        if (e.getCreatureAttribute() != EnumCreatureAttribute.ARTHROPOD) {
            if (e.getHealth() > e.getMaxHealth() * .5F) e.attackEntityFrom(DamageSource.magic, 1);
            return;
        }
        e.setJumping(false);
        if (effect.getDuration() != 1 || expired.get(e) == effect) return;
        expired.put(e, effect);
        boolean hatch = amplifier > 0 && TarantulaHawkRegistry.permit(Kind.HATCH, null, e, null);
        if (!e.isEntityAlive() || e.getActivePotionEffect(this) != effect || effect.getDuration() != 1) {
            HawkStingLifecycle.releaseBurial(e);
            return;
        }
        double x = e.posX, y = e.posY, z = e.posZ;
        e.attackEntityFrom(DamageSource.magic, (Math.min(8, Math.max(0, amplifier)) + 1) * 30);
        // Source hatch is independent of damage acceptance; its separate permission is above.
        if (hatch) TarantulaHawkWorldData.queueGrub(e.worldObj, x, y, z);
        HawkStingLifecycle.releaseBurial(e);
    }

    public boolean hasStatusIcon() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        mc.getTextureManager()
            .bindTexture(new ResourceLocation("mobrewind:textures/mob_effect/debilitating_sting.png"));
        GL11.glColor4f(1, 1, 1, 1);
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }
}

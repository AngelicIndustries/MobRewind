/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.effect;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Alex's Mobs' Fleet Footed, from a jerboa given seeds: sprint-jumping, its holder moves 0.2 faster, and keeps the
 * boost for a quarter second after landing.
 */
public final class PotionFleetFooted extends Potion {

    private static final AttributeModifier BONUS = new AttributeModifier(
        UUID.fromString("7E0292F2-9434-48D5-A29F-9583AF7DF29A"),
        "fleetfooted speed bonus",
        .2,
        0).setSaved(false);
    /** Ticks each holder keeps the boost after its last sprint-jump. Alex's Mobs keeps one count for everyone. */
    private final Map<EntityLivingBase, Integer> lingering = new WeakHashMap<>();

    PotionFleetFooted(int id) {
        super(id, false, 0x685541);
        setPotionName("potion.fleet_footed");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration > 0;
    }

    @Override
    public void performEffect(EntityLivingBase e, int amplifier) {
        IAttributeInstance speed = e.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        if (speed == null) return;
        PotionEffect effect = e.getActivePotionEffect(this);
        boolean ending = effect == null || effect.getDuration() < 2;
        if (!ending && e.isSprinting() && !e.onGround) {
            if (speed.getModifier(BONUS.getID()) == null) speed.applyModifier(BONUS);
            lingering.put(e, 5);
            return;
        }
        Integer left = lingering.get(e);
        if (left != null && left > 1 && !ending) lingering.put(e, left - 1);
        else {
            lingering.remove(e);
            speed.removeModifier(BONUS);
        }
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase e, BaseAttributeMap map, int amplifier) {
        super.removeAttributesModifiersFromEntity(e, map, amplifier);
        IAttributeInstance speed = e.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        if (speed != null) speed.removeModifier(BONUS);
        lingering.remove(e);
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
            .bindTexture(new ResourceLocation("mobrewind:textures/mob_effect/fleet_footed.png"));
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }
}

/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.model.ModelGorilla;
import org.fentanylsolutions.mobrewind.common.entity.EntityGorilla;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderGorilla extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("gorilla.png");
    private static final ResourceLocation SILVERBACK_TEXTURE = texture("gorilla_silverback.png");
    private static final ResourceLocation DK_TEXTURE = texture("gorilla_dk.png");
    private static final ResourceLocation FUNKY_TEXTURE = texture("gorilla_funky.png");

    private final ModelGorilla model;

    public RenderGorilla() {
        this(new ModelGorilla());
    }

    private RenderGorilla(ModelGorilla model) {
        super(model, 0.7F);
        this.model = model;
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partialTicks);
        } finally {
            state.restore();
        }
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTick) {
        float scale = ((EntityGorilla) entity).getGorillaScale();
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        EntityGorilla gorilla = (EntityGorilla) entity;
        if (gorilla.isFunkyKong()) return FUNKY_TEXTURE;
        if (gorilla.isDonkeyKong()) return DK_TEXTURE;
        return gorilla.isSilverback() ? SILVERBACK_TEXTURE : TEXTURE;
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partialTicks) {
        EntityGorilla gorilla = (EntityGorilla) entity;
        if (gorilla.isHarambe()) renderHalo(gorilla, partialTicks);

        ItemStack held = gorilla.getHeldItem();
        if (held == null) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            if (gorilla.isChild()) {
                GL11.glScalef(0.35F, 0.35F, 0.35F);
                GL11.glTranslatef(-0.1F, 2, -1.15F);
                model.leftArm.parentedPostRender(1 / 16F);
                GL11.glTranslatef(-0.4F, 0.75F, 0);
                GL11.glScalef(2.8F, 2.8F, 2.8F);
            } else {
                model.leftArm.parentedPostRender(1 / 16F);
                GL11.glTranslatef(-0.4F, 0.75F, 0);
            }
            GL11.glRotatef(-2.5F, 0, 1, 0);
            GL11.glRotatef(-90, 1, 0, 0);
            GL11.glScalef(0.5F, 0.5F, 0.5F);
            if (held.getItem() instanceof ItemBlock) GL11.glScalef(2, 2, 2);
            renderManager.itemRenderer.renderItem(gorilla, held, 0);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    private void renderHalo(EntityGorilla gorilla, float partialTicks) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            model.head.parentedPostRender(1 / 16F);
            float bob = 0.1F * MathHelper.sin((gorilla.ticksExisted + partialTicks) * 0.1F)
                + (gorilla.isChild() ? 0.2F : 0);
            GL11.glTranslatef(0, -0.7F - bob, -0.2F);
            GL11.glRotatef(90, 1, 0, 0);
            GL11.glScalef(0.65F, 0.65F, 0.65F);
            // item/generated's modern GROUND transform translates 2/16 before its 0.5 scale. Since that scale is
            // already folded into 0.65 above, 0.25 here reproduces the missing 0.1625 world-space offset.
            GL11.glTranslatef(0, 0.25F, 0);
            renderFlatHalo(gorilla);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    /**
     * Renders the halo without {@link ItemRenderer legacy equipped-item transforms}.
     * The normal 1.7.10 item path adds rotations around both Y and Z, unlike the modern GROUND transform used by the
     * source layer, and consequently tips the halo diagonally.
     */
    private static void renderFlatHalo(EntityGorilla gorilla) {
        ItemStack halo = new ItemStack(ModItems.HALO);
        IIcon icon = gorilla.getItemIcon(halo, 0);
        if (icon == null) return;

        float thickness = 1 / 16F;
        GL11.glTranslatef(-0.5F, -0.5F, thickness * 0.5F);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        Minecraft minecraft = Minecraft.getMinecraft();
        minecraft.getTextureManager()
            .bindTexture(
                minecraft.getTextureManager()
                    .getResourceLocation(halo.getItemSpriteNumber()));
        ItemRenderer.renderItemIn2D(
            Tessellator.instance,
            icon.getMaxU(),
            icon.getMinV(),
            icon.getMinU(),
            icon.getMaxV(),
            icon.getIconWidth(),
            icon.getIconHeight(),
            thickness);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(MobRewind.MODID, "textures/entity/" + name);
    }

}

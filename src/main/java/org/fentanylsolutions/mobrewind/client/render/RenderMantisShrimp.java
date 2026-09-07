/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;

import org.fentanylsolutions.mobrewind.client.model.ModelMantisShrimp;
import org.fentanylsolutions.mobrewind.common.entity.EntityMantisShrimp;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

public final class RenderMantisShrimp extends RenderLiving {

    private static final ResourceLocation[] TEXTURES = {
        new ResourceLocation("mobrewind:textures/entity/mantis_shrimp_0.png"),
        new ResourceLocation("mobrewind:textures/entity/mantis_shrimp_1.png"),
        new ResourceLocation("mobrewind:textures/entity/mantis_shrimp_2.png"),
        new ResourceLocation("mobrewind:textures/entity/mantis_shrimp_3.png") };

    public RenderMantisShrimp() {
        super(new ModelMantisShrimp(), .6F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURES[((EntityMantisShrimp) e).getVariant()];
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partial) {
        GL11.glScalef(.8F, .8F, .8F);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partial) {
        EntityMantisShrimp shrimp = (EntityMantisShrimp) entity;
        ItemStack s = shrimp.getHeldItem();
        if (s == null || shrimp.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            boolean left = shrimp.isLeftHanded();
            if (shrimp.isChild()) {
                GL11.glScalef(.5F, .5F, .5F);
                GL11.glTranslatef(0, 1.5F, 0);
            }
            ModelMantisShrimp model = (ModelMantisShrimp) mainModel;
            model.root.postRender(1 / 16F);
            model.body.postRender(1 / 16F);
            model.head.postRender(1 / 16F);
            (left ? model.arm_left : model.arm_right).postRender(1 / 16F);
            (left ? model.fist_left : model.fist_right).postRender(1 / 16F);
            boolean custom = MinecraftForgeClient.getItemRenderer(s, IItemRenderer.ItemRenderType.EQUIPPED) != null;
            boolean block = s.getItem() instanceof ItemBlock && RenderBlocks.renderItemIn3d(
                Block.getBlockFromItem(s.getItem())
                    .getRenderType());
            GL11.glTranslatef(left ? .075F : -.075F, .45F, -.125F);
            if (!block && !custom) {
                GL11.glTranslatef(0, 0, .05F);
                GL11.glRotatef(left ? -40 : 40, 0, 0, 1);
            }
            GL11.glRotatef(-2.5F, 0, 1, 0);
            GL11.glRotatef(-180, 1, 0, 0);
            GL11.glRotatef(180, 0, 1, 0);
            GL11.glScalef(1.2F, 1.2F, 1.2F);
            // Modern GROUND item transform, then undo only the legacy flat icon's EQUIPPED transform.
            GL11.glTranslatef(0, .125F, 0);
            GL11.glScalef(.5F, .5F, .5F);
            if (!custom && !block) {
                GL11.glTranslatef(.4375F, -.4375F, .03125F);
                GL11.glRotatef(25, 0, 0, 1);
                GL11.glRotatef(-50, 0, 1, 0);
                GL11.glScalef(2 / 3F, 2 / 3F, 2 / 3F);
                GL11.glTranslatef(0, .3F, 0);
            } else if (block && !custom) GL11.glScalef(.5F, .5F, .5F);
            int passes = s.getItem()
                .requiresMultipleRenderPasses()
                    ? s.getItem()
                        .getRenderPasses(s.getItemDamage())
                    : 1;
            for (int pass = 0; pass < passes; pass++) {
                int color = s.getItem()
                    .getColorFromItemStack(s, pass);
                GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
                renderManager.itemRenderer.renderItem(shrimp, s, pass);
            }
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}

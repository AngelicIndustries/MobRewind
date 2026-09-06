/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelSeal;
import org.fentanylsolutions.mobrewind.common.entity.EntitySeal;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderSeal extends RenderLiving {

    private static final ResourceLocation[] BROWN = { texture("seal_brown_0"), texture("seal_brown_1") },
        ARCTIC = { texture("seal_arctic_0"), texture("seal_arctic_1") };
    private static final ResourceLocation BABY = texture("seal_arctic_baby"), TEARS = texture("seal_crying");
    private final ModelSeal model;

    public RenderSeal() {
        super(new ModelSeal(), .45F);
        model = (ModelSeal) mainModel;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/" + name + ".png");
    }

    @Override
    protected void func_96449_a(EntityLivingBase entity, double x, double y, double z, String name, float scale,
        double distance) {
        if (!((EntitySeal) entity).isTearsEasterEgg()) {
            super.func_96449_a(entity, x, y, z, name, scale, distance);
            return;
        }
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : name.substring(0, Math.min(512, name.length()))
            .split(" ")) {
            line.append(word)
                .append(' ');
            if (line.length() > 15) {
                lines.add(line.toString());
                line.setLength(0);
            }
        }
        if (line.length() > 0) lines.add(line.toString());
        for (int i = 0; i < lines.size(); i++)
            func_147906_a(entity, lines.get(i), x, y + (lines.size() - 1 - i) * .25, z, 64);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        EntitySeal seal = (EntitySeal) entity;
        return seal.isArctic() ? (seal.isChild() ? BABY : ARCTIC[seal.getVariant()]) : BROWN[seal.getVariant()];
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partial) {
        EntitySeal seal = (EntitySeal) entity;
        if (seal.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            if (seal.isTearsEasterEgg()) {
                bindTexture(TEARS);
                GL11.glDisable(GL11.GL_CULL_FACE);
                GL11.glColor4f(1, 1, 1, 1);
                model.renderPose(seal, 1 / 16F);
                state.restore();
            }
            ItemStack item = seal.getHeldItem();
            if (item == null) return;
            GL11.glPushMatrix();
            try {
                if (seal.isChild()) {
                    GL11.glScalef(.5F, .5F, .5F);
                    GL11.glTranslatef(0, 1.5F, 0);
                }
                model.head.parentedPostRender(1 / 16F);
                if (seal.isChild()) GL11.glTranslatef(0, .1F, -.6F);
                GL11.glTranslatef(-.1F, .15F, -.6F);
                GL11.glRotatef(-45, 0, 1, 0);
                GL11.glRotatef(-90, 1, 0, 0);
                groundItem(seal, item);
            } finally {
                GL11.glPopMatrix();
            }
        } finally {
            state.restore();
        }
    }

    private void groundItem(EntitySeal entity, ItemStack stack) {
        GL11.glTranslatef(0, .125F, 0);
        GL11.glScalef(.5F, .5F, .5F);
        boolean custom = net.minecraftforge.client.MinecraftForgeClient
            .getItemRenderer(stack, net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED) != null;
        boolean block = stack.getItem() instanceof net.minecraft.item.ItemBlock
            && net.minecraft.client.renderer.RenderBlocks.renderItemIn3d(
                net.minecraft.block.Block.getBlockFromItem(stack.getItem())
                    .getRenderType());
        if (!custom && !block) {
            // Cancel only the ordinary legacy icon path's fixed equipped transform. Keep its tint/glint handling.
            GL11.glTranslatef(.4375F, -.4375F, .03125F);
            GL11.glRotatef(25, 0, 0, 1);
            GL11.glRotatef(-50, 0, 1, 0);
            GL11.glScalef(2 / 3F, 2 / 3F, 2 / 3F);
            GL11.glTranslatef(0, .3F, 0);
        } else if (block && !custom) GL11.glScalef(.5F, .5F, .5F);
        for (int pass = 0; pass < stack.getItem()
            .getRenderPasses(stack.getItemDamage()); pass++) {
            int color = stack.getItem()
                .getColorFromItemStack(stack, pass);
            GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
            renderManager.itemRenderer.renderItem(entity, stack, pass);
        }
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }
}

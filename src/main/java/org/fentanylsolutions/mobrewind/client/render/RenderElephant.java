/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelElephant;
import org.fentanylsolutions.mobrewind.common.entity.EntityElephant;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderElephant extends RenderLiving {

    private static final ResourceLocation NORMAL = texture("elephant"), TUSKED = texture("elephant_tusks"),
        CHEST = texture("elephant_chest"), TRADER = texture("decor/trader");
    private static final String[] COLORS = { "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
        "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black" };
    private static final ResourceLocation[] DECOR = new ResourceLocation[16];
    static {
        for (int i = 0; i < 16; i++) DECOR[i] = texture("decor/" + COLORS[i]);
    }
    private final ModelElephant model, decor = new ModelElephant(.5F);

    public RenderElephant() {
        super(new ModelElephant(0), 1.4F);
        model = (ModelElephant) mainModel;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/elephant/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        EntityElephant e = (EntityElephant) entity;
        return e.isTusked() && !e.isChild() ? TUSKED : NORMAL;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partial) {
        if (((EntityElephant) entity).isTusked()) GL11.glScalef(1.1F, 1.1F, 1.1F);
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float partial) {
        EntityElephant e = (EntityElephant) entity;
        if (e.isInvisible()) return -1;
        if (pass == 0 && e.isChested()) {
            bindTexture(CHEST);
            setRenderPassModel(model);
            return 1;
        }
        if (pass == 1 && (e.isTrader() || e.getCarpetColor() >= 0)) {
            bindTexture(e.isTrader() ? TRADER : DECOR[e.getCarpetColor()]);
            setRenderPassModel(decor);
            return 1;
        }
        return -1;
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partial) {
        EntityElephant e = (EntityElephant) entity;
        ItemStack stack = e.getHeldItem();
        if (stack == null || e.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        float headY = model.head.rotationPointY;
        GL11.glPushMatrix();
        try {
            model.prepareAge(e.isChild());
            if (e.isChild()) {
                GL11.glScalef(.35F, .35F, .35F);
                GL11.glTranslatef(0, 2.8F, 0);
            }
            model.trunk2.parentedPostRender(1 / 16F);
            if (e.isChild()) GL11.glTranslatef(0, .2F, -.22F);
            GL11.glTranslatef(0, 1, .15F);
            GL11.glRotatef(180, 1, 0, 0);
            GL11.glScalef(1.3F, 1.3F, 1.3F);
            boolean block = stack.getItem() instanceof ItemBlock && RenderBlocks.renderItemIn3d(
                net.minecraft.block.Block.getBlockFromItem(stack.getItem())
                    .getRenderType());
            if (block) {
                GL11.glTranslatef(-.05F, -.1F, -.15F);
                GL11.glScalef(2, 2, 2);
            }
            groundItem(e, stack, block);
        } finally {
            model.restoreAge();
            model.head.rotationPointY = headY;
            GL11.glPopMatrix();
            state.restore();
        }
    }

    private void groundItem(EntityElephant entity, ItemStack stack, boolean block) {
        GL11.glTranslatef(0, .125F, 0);
        GL11.glScalef(.5F, .5F, .5F);
        boolean custom = net.minecraftforge.client.MinecraftForgeClient
            .getItemRenderer(stack, net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED) != null;
        if (!custom && !block) {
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
            GL11.glDisable(GL11.GL_CULL_FACE);
            super.doRender(entity, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }
}

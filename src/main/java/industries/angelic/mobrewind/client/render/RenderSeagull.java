/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import industries.angelic.mobrewind.client.model.ModelSeagull;
import industries.angelic.mobrewind.common.entity.EntitySeagull;

/** Alex's Mobs' seagull renderer: the food it holds in its beak, and the Wingull skin for one named so. */
public final class RenderSeagull extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/seagull.png"),
        WINGULL = new ResourceLocation("mobrewind:textures/entity/seagull_wingull.png");

    public RenderSeagull() {
        super(new ModelSeagull(), .2F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntitySeagull) e).isWingull() ? WINGULL : TEXTURE;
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
        EntitySeagull bird = (EntitySeagull) entity;
        ItemStack stack = bird.getHeldItem();
        if (stack == null || bird.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            if (bird.isChild()) {
                GL11.glScalef(.5F, .5F, .5F);
                GL11.glTranslatef(0, 1.5F, 0);
            }
            ModelSeagull model = (ModelSeagull) mainModel;
            model.root.postRender(1 / 16F);
            model.body.postRender(1 / 16F);
            model.head.postRender(1 / 16F);
            GL11.glTranslatef(0, -.24F, -.25F);
            GL11.glRotatef(-2.5F, 0, 1, 0);
            GL11.glRotatef(-90, 1, 0, 0);
            GL11.glScalef(.5F, .5F, .5F);
            boolean custom = net.minecraftforge.client.MinecraftForgeClient
                .getItemRenderer(stack, net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED) != null;
            boolean block = stack.getItem() instanceof net.minecraft.item.ItemBlock
                && net.minecraft.client.renderer.RenderBlocks.renderItemIn3d(
                    net.minecraft.block.Block.getBlockFromItem(stack.getItem())
                        .getRenderType());
            if (!custom && !block) {
                // Same verified GROUND bridge as Raccoon: undo only the legacy icon's equipped transform.
                GL11.glTranslatef(.4375F, -.4375F, .03125F);
                GL11.glRotatef(25, 0, 0, 1);
                GL11.glRotatef(-50, 0, 1, 0);
                GL11.glScalef(2 / 3F, 2 / 3F, 2 / 3F);
                GL11.glTranslatef(0, .3F, 0);
            } else if (block && !custom) GL11.glScalef(.5F, .5F, .5F);
            int passes = stack.getItem()
                .requiresMultipleRenderPasses()
                    ? stack.getItem()
                        .getRenderPasses(stack.getItemDamage())
                    : 1;
            for (int pass = 0; pass < passes; pass++) {
                int color = stack.getItem()
                    .getColorFromItemStack(stack, pass);
                GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
                renderManager.itemRenderer.renderItem(bird, stack, pass);
            }
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}

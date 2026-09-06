/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelAncientDart;
import org.fentanylsolutions.mobrewind.common.entity.EntityTossedItem;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderTossedItem extends Render {

    private static final ResourceLocation DART = new ResourceLocation("mobrewind:textures/entity/ancient_dart.png");
    private final ModelAncientDart dart = new ModelAncientDart();
    private final RenderBlocks blocks = new RenderBlocks();

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityTossedItem) e).isDart() ? DART : TextureMap.locationBlocksTexture;
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        EntityTossedItem item = (EntityTossedItem) e;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            bindEntityTexture(e);
            float ry = e.prevRotationYaw + MathHelper.wrapAngleTo180_float(e.rotationYaw - e.prevRotationYaw) * partial,
                rp = e.prevRotationPitch + (e.rotationPitch - e.prevRotationPitch) * partial;
            if (item.isDart()) {
                GL11.glTranslatef(0, -.15F, 0);
                GL11.glRotatef(ry - 180, 0, 1, 0);
                GL11.glRotatef(rp, 1, 0, 0);
                GL11.glTranslatef(0, .5F, 0);
                dart.render(item, 0, 0, 0, 0, 0, 1 / 16F);
            } else {
                GL11.glRotatef(ry - 90, 0, 1, 0);
                GL11.glRotatef(rp, 0, 0, 1);
                GL11.glTranslatef(0, .5F, 0);
                GL11.glRotatef(-(e.ticksExisted + partial) * 30, 0, 0, 1);
                GL11.glTranslatef(0, -.15F, 0);
                GL11.glScalef(.25F, .25F, .25F);
                blocks.renderBlockAsItem(Blocks.cobblestone, 0, 1);
            }
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}

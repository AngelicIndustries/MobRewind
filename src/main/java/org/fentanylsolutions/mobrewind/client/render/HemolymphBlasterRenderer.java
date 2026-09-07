/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.IItemRenderer;

import org.fentanylsolutions.mobrewind.client.model.HemolymphBlasterGeometry;
import org.fentanylsolutions.mobrewind.common.item.ItemHemolymphBlaster;
import org.lwjgl.opengl.GL11;

/** Exact full/empty cuboids and face UVs in GUI, hand, dropped-item and item-frame contexts. */
public final class HemolymphBlasterRenderer implements IItemRenderer {

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return type != ItemRenderType.FIRST_PERSON_MAP;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return helper == ItemRendererHelper.ENTITY_ROTATION || helper == ItemRendererHelper.ENTITY_BOBBING
            || helper == ItemRendererHelper.EQUIPPED_BLOCK;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        IIcon icon = item.getIconIndex();
        if (icon == null) return;
        if (type == ItemRenderType.EQUIPPED_FIRST_PERSON)
            org.fentanylsolutions.mobrewind.client.HemolymphClientQa.captureFirstPersonPose();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glColor4f(1, 1, 1, 1);
            if (type == ItemRenderType.INVENTORY) {
                // Pixel-space GUI: modern center/translation, then its exact display rotations.
                GL11.glTranslatef(8.5F, 4.5F, 0);
                GL11.glScalef(16, -16, 16);
                GL11.glRotatef(19, 1, 0, 0);
                GL11.glRotatef(139, 0, 1, 0);
                GL11.glRotatef(17.5F, 0, 0, 1);
            } else if (type == ItemRenderType.ENTITY) {
                GL11.glTranslatef(0, 7.25F / 16, 0);
            } else {
                GL11.glTranslatef(
                    .5F,
                    .5F + (type == ItemRenderType.EQUIPPED_FIRST_PERSON ? 7.75F : 7.5F) / 16,
                    .5F + (type == ItemRenderType.EQUIPPED_FIRST_PERSON ? .75F : -5F) / 16);
                // Undo the legacy held-item base yaw; source barrel points north (-Z).
                GL11.glRotatef(-45, 0, 1, 0);
            }
            GL11.glTranslatef(-.5F, -.5F, -.5F);
            HemolymphBlasterGeometry model = ItemHemolymphBlaster.isUsable(item) ? HemolymphBlasterGeometry.FULL
                : HemolymphBlasterGeometry.EMPTY;
            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            for (HemolymphBlasterGeometry.Face face : model.faces) {
                tessellator.setNormal(face.normal[0], face.normal[1], face.normal[2]);
                float shade = type == ItemRenderType.INVENTORY
                    ? (face.normal[1] < 0 ? .5F : face.normal[0] != 0 ? .8F : 1)
                    : 1;
                tessellator.setColorOpaque_F(shade, shade, shade);
                for (int i = 0; i < 4; i++) {
                    float u = face.uv[i < 2 ? 0 : 2];
                    float v = face.uv[i == 0 || i == 3 ? 1 : 3];
                    tessellator.addVertexWithUV(
                        face.positions[i * 3] / 16,
                        face.positions[i * 3 + 1] / 16,
                        face.positions[i * 3 + 2] / 16,
                        icon.getInterpolatedU(u),
                        icon.getInterpolatedV(v));
                }
            }
            tessellator.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}

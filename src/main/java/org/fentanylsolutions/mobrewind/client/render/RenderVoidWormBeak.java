/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelVoidWormBeak;
import org.fentanylsolutions.mobrewind.common.block.BlockVoidWormBeak;
import org.fentanylsolutions.mobrewind.common.block.TileEntityVoidWormBeak;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

public final class RenderVoidWormBeak extends TileEntitySpecialRenderer {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "mobrewind:textures/entity/void_worm/void_worm_beak.png");
    private final ModelVoidWormBeak model = new ModelVoidWormBeak();

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partial) {
        if (!(tile instanceof TileEntityVoidWormBeak)) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            int face = BlockVoidWormBeak.facing(tile.getBlockMetadata());
            double tx = .5, ty = .5, tz = .5;
            if (face == 0) ty = -.5;
            else if (face == 1) ty = 1.5;
            else if (face == 2) tz = -.5;
            else if (face == 3) tz = 1.5;
            else if (face == 4) tx = -.5;
            else tx = 1.5;
            GL11.glTranslated(x + tx, y + ty, z + tz);
            orient(face);
            GL11.glTranslatef(0, -.01F, 0);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glColor4f(1, 1, 1, 1);
            bindTexture(TEXTURE);
            model.renderBeak((TileEntityVoidWormBeak) tile, partial);
            for (com.github.alexthe666.citadel.client.model.basic.BasicModelPart root : model.parts())
                root.render(.0625F);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    /** Modern Direction.opposite.rotation(), with model positive-Y down and all six attachment normals. */
    public static void orient(int attachedFace) {
        if (attachedFace == 1) GL11.glRotatef(180, 1, 0, 0);
        else if (attachedFace >= 2) {
            GL11.glRotatef(90, 1, 0, 0);
            if (attachedFace == 3) GL11.glRotatef(180, 0, 0, 1);
            else if (attachedFace == 4) GL11.glRotatef(-90, 0, 0, 1);
            else if (attachedFace == 5) GL11.glRotatef(90, 0, 0, 1);
        }
    }
}

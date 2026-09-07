/*
 * Derived from Alex's Mobs block model. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier:
 * LGPL-3.0-only
 */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import org.fentanylsolutions.mobrewind.common.block.BlockGustmaker;
import org.fentanylsolutions.mobrewind.common.block.BlockVoidWormEffigy;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;

/** Source JSON cuboids/UVs, baked into native chunk meshes: no ticking tile or per-frame world renderer. */
public final class VoidWormEffigyRenderer implements ISimpleBlockRenderingHandler {

    private final int id = RenderingRegistry.getNextAvailableRenderId();
    private static final double[][] BOUNDS = { { 4.5, 4, 0, 11.5, 12, 9 }, { 0, 0, 9, 16, 16, 16 } };
    // Source face order: north, east, south, west, up, down. Coordinates are in the JSON's 0..16 UV units.
    private static final double[][][] UV = {
        { { 2.25, 8.25, 4, 10.25 }, { 0, 8.25, 2.25, 10.25 }, { 6.25, 8.25, 8, 10.25 }, { 4, 8.25, 6.25, 10.25 },
            { 4, 8.25, 2.25, 6 }, { 5.75, 6, 4, 8.25 } },
        { { 1.75, 1.75, 5.75, 5.75 }, { 0, 1.75, 1.75, 5.75 }, { 7.5, 1.75, 11.5, 5.75 }, { 5.75, 1.75, 7.5, 5.75 },
            { 5.75, 1.75, 1.75, 0 }, { 9.75, 0, 5.75, 1.75 } } };
    private static final int[][] VERTICES = { { 5, 1, 0, 4 }, { 7, 3, 1, 5 }, { 6, 2, 3, 7 }, { 4, 0, 2, 6 },
        { 4, 6, 7, 5 }, { 2, 0, 1, 3 } };
    private static final int[][] NORMALS = { { 0, 0, -1 }, { 1, 0, 0 }, { 0, 0, 1 }, { -1, 0, 0 }, { 0, 1, 0 },
        { 0, -1, 0 } };

    @Override
    public int getRenderId() {
        return id;
    }

    @Override
    public boolean shouldRender3DInInventory(int id) {
        return true;
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int id, RenderBlocks renderer) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(-.5F, -.5F, -.5F);
            GL11.glColor4f(1, 1, 1, 1);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setBrightness(15728880);
            mesh(t, block.getIcon(0, 0), 0, 0, 0, 2);
            t.draw();
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess w, int x, int y, int z, Block b, int id, RenderBlocks r) {
        Tessellator t = Tessellator.instance;
        t.setBrightness(b.getMixedBrightnessForBlock(w, x, y, z));
        mesh(t, b.getIcon(0, 0), x, y, z, BlockGustmaker.facing(w.getBlockMetadata(x, y, z)));
        return true;
    }

    private static void mesh(Tessellator t, IIcon icon, int x, int y, int z, int facing) {
        if (icon == null) return;
        for (int box = 0; box < 2; box++) {
            double[][] vertices = new double[8][];
            for (int v = 0; v < 8; v++) vertices[v] = BlockVoidWormEffigy.rotate(
                BOUNDS[box][(v & 1) == 0 ? 0 : 3] / 16,
                BOUNDS[box][(v & 4) == 0 ? 1 : 4] / 16,
                BOUNDS[box][(v & 2) == 0 ? 2 : 5] / 16,
                facing);
            for (int face = 0; face < 6; face++) {
                double[] center = BlockVoidWormEffigy.rotate(.5, .5, .5, facing);
                double[] normal = BlockVoidWormEffigy
                    .rotate(.5 + NORMALS[face][0], .5 + NORMALS[face][1], .5 + NORMALS[face][2], facing);
                t.setNormal(
                    (float) (normal[0] - center[0]),
                    (float) (normal[1] - center[1]),
                    (float) (normal[2] - center[2]));
                t.setColorOpaque_F(1, 1, 1);
                for (int i = 0; i < 4; i++) {
                    double[] v = vertices[VERTICES[face][i]], uv = UV[box][face];
                    // Source faces walk top-left, bottom-left, bottom-right, top-right as seen from outside.
                    t.addVertexWithUV(
                        x + v[0],
                        y + v[1],
                        z + v[2],
                        icon.getInterpolatedU(i < 2 ? uv[0] : uv[2]),
                        icon.getInterpolatedV(i == 0 || i == 3 ? uv[1] : uv[3]));
                }
            }
        }
    }
}

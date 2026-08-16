/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.ForgeHooksClient;

import org.fentanylsolutions.mobrewind.common.block.BlockHummingbirdFeeder;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Translation of the source Hummingbird Feeder's Blockbench geometry. */
@SideOnly(Side.CLIENT)
public final class HummingbirdFeederRenderer implements ISimpleBlockRenderingHandler {

    private static final boolean ANGELICA_LOADED = Loader.isModLoaded("angelica");
    private static final Box BASE = new Box(
        5,
        0,
        5,
        11,
        2,
        11,
        uv(3, 3, 6, 4),
        uv(0, 3, 3, 4),
        uv(9, 3, 12, 4),
        uv(6, 3, 9, 4),
        uv(6, 3, 3, 0),
        uv(9, 0, 6, 3));
    private static final Box RESERVOIR = new Box(
        6,
        1.9F,
        6,
        10,
        9.9F,
        10,
        uv(2, 6.5F, 4, 10.5F),
        uv(0, 6.5F, 2, 10.5F),
        uv(6, 6.5F, 8, 10.5F),
        uv(4, 6.5F, 6, 10.5F),
        uv(4, 6.5F, 2, 4.5F),
        uv(6, 4.5F, 4, 6.5F));
    private static final Box INVERTED_RESERVOIR = new Box(
        10,
        9.9F,
        10,
        6,
        1.9F,
        6,
        uv(6, 10.5F, 8, 6.5F),
        uv(4, 10.5F, 6, 6.5F),
        uv(2, 10.5F, 4, 6.5F),
        uv(0, 10.5F, 2, 6.5F),
        uv(4, 4.5F, 6, 6.5F),
        uv(2, 6.5F, 4, 4.5F));
    private static final Box LIQUID_RESERVOIR = new Box(
        6.05F,
        1.25F,
        6.05F,
        9.95F,
        9.05F,
        9.95F,
        uv(0, 0, 16, 16),
        uv(0, 0, 16, 16),
        uv(0, 0, 16, 16),
        uv(0, 0, 16, 16),
        uv(0, 0, 16, 16),
        uv(0, 0, 16, 16));
    private final int renderId = RenderingRegistry.getNextAvailableRenderId();

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        IIcon icon = block.getIcon(0, 0);
        if (icon == null) return;
        GL11.glPushAttrib(GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(15 << 20 | 15 << 4);
        renderGeometry(tessellator, icon, 0, 0, 0, false, true);
        tessellator.draw();
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        int metadata = world.getBlockMetadata(x, y, z);
        IIcon icon = block.getIcon(0, metadata);
        if (icon == null) return false;
        Tessellator tessellator = Tessellator.instance;
        tessellator.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z));
        if (ForgeHooksClient.getWorldRenderPass() == 1) {
            if (!BlockHummingbirdFeeder.hasLiquid(metadata)) return false;
            renderLiquidReservoir(tessellator, x, y, z, BlockHummingbirdFeeder.hasNectar(metadata));
        } else {
            IIcon reservoirIcon = BlockHummingbirdFeeder.hasLiquid(metadata)
                ? block.getIcon(0, BlockHummingbirdFeeder.metadata(0, BlockHummingbirdFeeder.isHanging(metadata)))
                : icon;
            renderSolidGeometry(
                tessellator,
                icon,
                reservoirIcon,
                x,
                y,
                z,
                BlockHummingbirdFeeder.isHanging(metadata),
                false);
        }
        tessellator.setColorOpaque_F(1, 1, 1);
        return true;
    }

    private static void renderGeometry(Tessellator tessellator, IIcon icon, int x, int y, int z, boolean hanging,
        boolean inventory) {
        renderSolidGeometry(tessellator, icon, icon, x, y, z, hanging, inventory);
    }

    private static void renderSolidGeometry(Tessellator tessellator, IIcon icon, IIcon reservoirIcon, int x, int y,
        int z, boolean hanging, boolean inventory) {
        BASE.render(tessellator, icon, x, y, z, inventory);
        RESERVOIR.render(tessellator, reservoirIcon, x, y, z, inventory);
        INVERTED_RESERVOIR.render(tessellator, reservoirIcon, x, y, z, inventory);
        plane(
            tessellator,
            icon,
            x,
            y,
            z,
            vertices(6.5F, 9.9F, 8, 9.5F, 11.9F, 8, Axis.Y, -45, 8, 12, 8),
            uv(6.5F, 4.5F, 8, 5.5F),
            inventory);
        plane(
            tessellator,
            icon,
            x,
            y,
            z,
            vertices(8, 9.9F, 6.5F, 8, 11.9F, 9.5F, Axis.Y, -45, 8, 12, 8),
            uv(8.5F, 6, 10, 7),
            inventory);
        plane(
            tessellator,
            icon,
            x,
            y,
            z,
            vertices(5, 0.5F, 6.5F, 5, 3.5F, 9.5F, Axis.Z, -22.5F, 5, 2, 8),
            uv(0, 0, 1.5F, 1.5F),
            inventory);
        plane(
            tessellator,
            icon,
            x,
            y,
            z,
            vertices(6.5F, 0.5F, 5, 9.5F, 3.5F, 5, Axis.X, 22.5F, 8, 2, 5),
            uv(0, 0, 1.5F, 1.5F),
            inventory);
        plane(
            tessellator,
            icon,
            x,
            y,
            z,
            vertices(6.5F, 0.5F, 11, 9.5F, 3.5F, 11, Axis.X, -22.5F, 8, 2, 11),
            uv(1.5F, 0, 0, 1.5F),
            inventory);
        plane(
            tessellator,
            icon,
            x,
            y,
            z,
            vertices(11, 0.5F, 6.5F, 11, 3.5F, 9.5F, Axis.Z, 22.5F, 11, 2, 8),
            uv(1.5F, 0, 0, 1.5F),
            inventory);
        if (hanging) {
            plane(
                tessellator,
                icon,
                x,
                y,
                z,
                vertices(6.5F, 10, 8, 9.5F, 16, 8, Axis.Y, -45, 8, 12, 8),
                uv(11.5F, 11, 13, 14),
                inventory);
            plane(
                tessellator,
                icon,
                x,
                y,
                z,
                vertices(8, 11, 6.5F, 8, 15, 9.5F, Axis.Y, -22.5F, 8, 12, 8),
                uv(2, 11.5F, 3.5F, 13.5F),
                inventory);
        }
    }

    private static void renderLiquidReservoir(Tessellator tessellator, int x, int y, int z, boolean nectar) {
        IIcon waterIcon = Blocks.water.getIcon(1, 0);
        if (waterIcon == null) return;
        if (ANGELICA_LOADED) AngelicaShaderCompat.beginWaterMaterial();
        try {
            if (nectar) LIQUID_RESERVOIR.renderTinted(tessellator, waterIcon, x, y, z, 0.56F, 0.62F, 0.92F);
            else LIQUID_RESERVOIR.renderTinted(tessellator, waterIcon, x, y, z, 0.29F, 0.47F, 0.77F);
        } finally {
            if (ANGELICA_LOADED) AngelicaShaderCompat.endMaterialOverride();
        }
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return renderId;
    }

    private static float[][] vertices(float minX, float minY, float minZ, float maxX, float maxY, float maxZ, Axis axis,
        float angle, float originX, float originY, float originZ) {
        float[][] points;
        if (minX == maxX) points = new float[][] { { minX, minY, minZ }, { minX, maxY, minZ }, { minX, maxY, maxZ },
            { minX, minY, maxZ } };
        else if (minY == maxY) points = new float[][] { { minX, minY, minZ }, { minX, minY, maxZ },
            { maxX, minY, maxZ }, { maxX, minY, minZ } };
        else points = new float[][] { { minX, minY, minZ }, { minX, maxY, minZ }, { maxX, maxY, maxZ },
            { maxX, minY, maxZ } };
        double radians = Math.toRadians(angle);
        for (float[] point : points) rotate(point, axis, radians, originX, originY, originZ);
        return points;
    }

    private static void rotate(float[] point, Axis axis, double angle, float originX, float originY, float originZ) {
        double x = point[0] - originX;
        double y = point[1] - originY;
        double z = point[2] - originZ;
        double cosine = Math.cos(angle);
        double sine = Math.sin(angle);
        if (axis == Axis.X) {
            point[1] = (float) (originY + y * cosine - z * sine);
            point[2] = (float) (originZ + y * sine + z * cosine);
        } else if (axis == Axis.Y) {
            point[0] = (float) (originX + x * cosine + z * sine);
            point[2] = (float) (originZ - x * sine + z * cosine);
        } else {
            point[0] = (float) (originX + x * cosine - y * sine);
            point[1] = (float) (originY + x * sine + y * cosine);
        }
    }

    private static void plane(Tessellator tessellator, IIcon icon, int x, int y, int z, float[][] points, Uv uv,
        boolean inventory) {
        float[] normal = normal(points);
        shade(tessellator, inventory ? 1 : 0.9F, normal[0], normal[1], normal[2]);
        vertex(tessellator, icon, x, y, z, points[0], uv.u0, uv.v1);
        vertex(tessellator, icon, x, y, z, points[1], uv.u0, uv.v0);
        vertex(tessellator, icon, x, y, z, points[2], uv.u1, uv.v0);
        vertex(tessellator, icon, x, y, z, points[3], uv.u1, uv.v1);
        tessellator.setNormal(-normal[0], -normal[1], -normal[2]);
        vertex(tessellator, icon, x, y, z, points[3], uv.u1, uv.v1);
        vertex(tessellator, icon, x, y, z, points[2], uv.u1, uv.v0);
        vertex(tessellator, icon, x, y, z, points[1], uv.u0, uv.v0);
        vertex(tessellator, icon, x, y, z, points[0], uv.u0, uv.v1);
    }

    private static float[] normal(float[][] points) {
        float firstX = points[1][0] - points[0][0];
        float firstY = points[1][1] - points[0][1];
        float firstZ = points[1][2] - points[0][2];
        float secondX = points[2][0] - points[0][0];
        float secondY = points[2][1] - points[0][1];
        float secondZ = points[2][2] - points[0][2];
        float normalX = firstY * secondZ - firstZ * secondY;
        float normalY = firstZ * secondX - firstX * secondZ;
        float normalZ = firstX * secondY - firstY * secondX;
        float length = (float) Math.sqrt(normalX * normalX + normalY * normalY + normalZ * normalZ);
        return length == 0 ? new float[] { 0, 1, 0 }
            : new float[] { normalX / length, normalY / length, normalZ / length };
    }

    private static void vertex(Tessellator tessellator, IIcon icon, int x, int y, int z, float[] point, float u,
        float v) {
        tessellator.addVertexWithUV(
            x + point[0] / 16,
            y + point[1] / 16,
            z + point[2] / 16,
            textureU(icon, u),
            textureV(icon, v));
    }

    private static double textureU(IIcon icon, float pixel) {
        return icon.getInterpolatedU(pixel);
    }

    private static double textureV(IIcon icon, float pixel) {
        return icon.getInterpolatedV(pixel);
    }

    private static Uv uv(float u0, float v0, float u1, float v1) {
        return new Uv(u0, v0, u1, v1);
    }

    private static void shade(Tessellator tessellator, float value, float normalX, float normalY, float normalZ) {
        tessellator.setColorOpaque_F(value, value, value);
        tessellator.setNormal(normalX, normalY, normalZ);
    }

    private static void shade(Tessellator tessellator, float red, float green, float blue, float value, float normalX,
        float normalY, float normalZ) {
        tessellator.setColorOpaque_F(red * value, green * value, blue * value);
        tessellator.setNormal(normalX, normalY, normalZ);
    }

    private enum Axis {
        X,
        Y,
        Z
    }

    private static final class Box {

        private final float fromX;
        private final float fromY;
        private final float fromZ;
        private final float toX;
        private final float toY;
        private final float toZ;
        private final Uv north;
        private final Uv east;
        private final Uv south;
        private final Uv west;
        private final Uv up;
        private final Uv down;

        private Box(float fromX, float fromY, float fromZ, float toX, float toY, float toZ, Uv north, Uv east, Uv south,
            Uv west, Uv up, Uv down) {
            this.fromX = fromX / 16;
            this.fromY = fromY / 16;
            this.fromZ = fromZ / 16;
            this.toX = toX / 16;
            this.toY = toY / 16;
            this.toZ = toZ / 16;
            this.north = north;
            this.east = east;
            this.south = south;
            this.west = west;
            this.up = up;
            this.down = down;
        }

        private void render(Tessellator tessellator, IIcon icon, int x, int y, int z, boolean inventory) {
            renderSides(tessellator, icon, x, y, z, inventory);
            renderCaps(tessellator, icon, x, y, z, inventory);
        }

        private void renderTinted(Tessellator tessellator, IIcon icon, int x, int y, int z, float red, float green,
            float blue) {
            renderSides(tessellator, icon, x, y, z, false, red, green, blue);
            renderCaps(tessellator, icon, x, y, z, false, red, green, blue);
        }

        private void renderSides(Tessellator tessellator, IIcon icon, int x, int y, int z, boolean inventory) {
            renderSides(tessellator, icon, x, y, z, inventory, 1, 1, 1);
        }

        private void renderSides(Tessellator tessellator, IIcon icon, int x, int y, int z, boolean inventory, float red,
            float green, float blue) {
            shade(tessellator, red, green, blue, inventory ? 1 : 0.8F, 0, 0, -1);
            quad(
                tessellator,
                icon,
                x,
                y,
                z,
                toX,
                toY,
                fromZ,
                toX,
                fromY,
                fromZ,
                fromX,
                fromY,
                fromZ,
                fromX,
                toY,
                fromZ,
                north);
            shade(tessellator, red, green, blue, inventory ? 1 : 0.6F, 1, 0, 0);
            quad(tessellator, icon, x, y, z, toX, toY, toZ, toX, fromY, toZ, toX, fromY, fromZ, toX, toY, fromZ, east);
            shade(tessellator, red, green, blue, inventory ? 1 : 0.8F, 0, 0, 1);
            quad(tessellator, icon, x, y, z, fromX, toY, toZ, fromX, fromY, toZ, toX, fromY, toZ, toX, toY, toZ, south);
            shade(tessellator, red, green, blue, inventory ? 1 : 0.6F, -1, 0, 0);
            quad(
                tessellator,
                icon,
                x,
                y,
                z,
                fromX,
                toY,
                fromZ,
                fromX,
                fromY,
                fromZ,
                fromX,
                fromY,
                toZ,
                fromX,
                toY,
                toZ,
                west);
        }

        private void renderCaps(Tessellator tessellator, IIcon icon, int x, int y, int z, boolean inventory) {
            renderCaps(tessellator, icon, x, y, z, inventory, 1, 1, 1);
        }

        private void renderCaps(Tessellator tessellator, IIcon icon, int x, int y, int z, boolean inventory, float red,
            float green, float blue) {
            shade(tessellator, red, green, blue, 1, 0, 1, 0);
            quad(tessellator, icon, x, y, z, fromX, toY, fromZ, fromX, toY, toZ, toX, toY, toZ, toX, toY, fromZ, up);
            shade(tessellator, red, green, blue, inventory ? 1 : 0.5F, 0, -1, 0);
            quad(
                tessellator,
                icon,
                x,
                y,
                z,
                fromX,
                fromY,
                toZ,
                fromX,
                fromY,
                fromZ,
                toX,
                fromY,
                fromZ,
                toX,
                fromY,
                toZ,
                down);
        }

        private static void quad(Tessellator tessellator, IIcon icon, int x, int y, int z, float x0, float y0, float z0,
            float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, Uv uv) {
            tessellator.addVertexWithUV(x + x0, y + y0, z + z0, textureU(icon, uv.u0), textureV(icon, uv.v0));
            tessellator.addVertexWithUV(x + x1, y + y1, z + z1, textureU(icon, uv.u0), textureV(icon, uv.v1));
            tessellator.addVertexWithUV(x + x2, y + y2, z + z2, textureU(icon, uv.u1), textureV(icon, uv.v1));
            tessellator.addVertexWithUV(x + x3, y + y3, z + z3, textureU(icon, uv.u1), textureV(icon, uv.v0));
        }
    }

    private static final class Uv {

        private final float u0;
        private final float v0;
        private final float u1;
        private final float v1;

        private Uv(float u0, float v0, float u1, float v1) {
            this.u0 = u0;
            this.v0 = v0;
            this.u1 = u1;
            this.v1 = v1;
        }
    }
}

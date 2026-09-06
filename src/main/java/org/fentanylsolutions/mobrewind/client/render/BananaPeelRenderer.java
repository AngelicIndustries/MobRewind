/*
 * Derived from Alex's Mobs geometry. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only
 */
package org.fentanylsolutions.mobrewind.client.render;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Precomputed exact upstream quads/UVs; no TESR and no per-frame geometry allocations. */
@SideOnly(Side.CLIENT)
public final class BananaPeelRenderer implements ISimpleBlockRenderingHandler {

    private final int id = RenderingRegistry.getNextAvailableRenderId();
    private final List<Face> faces = new ArrayList<>();

    public BananaPeelRenderer() {
        try (
            InputStream in = BananaPeelRenderer.class
                .getResourceAsStream("/assets/mobrewind/models/block/banana_peel.json");
            InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            JsonObject model = new JsonParser().parse(reader)
                .getAsJsonObject();
            for (JsonElement raw : model.getAsJsonArray("elements")) {
                JsonObject e = raw.getAsJsonObject();
                double[] from = values(e.getAsJsonArray("from")), to = values(e.getAsJsonArray("to"));
                for (java.util.Map.Entry<String, JsonElement> entry : e.getAsJsonObject("faces")
                    .entrySet()) {
                    JsonObject data = entry.getValue()
                        .getAsJsonObject();
                    double[][] p = vertices(entry.getKey(), from, to);
                    if (e.has("rotation")) {
                        JsonObject r = e.getAsJsonObject("rotation");
                        double angle = Math.toRadians(
                            r.get("angle")
                                .getAsDouble());
                        if (angle != 0) {
                            double[] origin = values(r.getAsJsonArray("origin"));
                            for (double[] v : p) {
                                double dx = v[0] - origin[0], dz = v[2] - origin[2];
                                v[0] = origin[0] + dx * Math.cos(angle) + dz * Math.sin(angle);
                                v[2] = origin[2] + dz * Math.cos(angle) - dx * Math.sin(angle);
                            }
                        }
                    }
                    double ax = p[1][0] - p[0][0], ay = p[1][1] - p[0][1], az = p[1][2] - p[0][2],
                        bx = p[2][0] - p[0][0], by = p[2][1] - p[0][1], bz = p[2][2] - p[0][2];
                    double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx,
                        len = Math.sqrt(nx * nx + ny * ny + nz * nz);
                    if (len < 1E-8) continue;
                    String texture = data.get("texture")
                        .getAsString();
                    faces.add(
                        new Face(
                            p,
                            values(data.getAsJsonArray("uv")),
                            texture.equals("#1") ? 0 : texture.equals("#2") ? 1 : 2,
                            (float) (nx / len),
                            (float) (ny / len),
                            (float) (nz / len)));
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Cannot load pinned banana peel geometry", e);
        }
    }

    public int getRenderId() {
        return id;
    }

    public boolean shouldRender3DInInventory(int model) {
        return false;
    }

    public void renderInventoryBlock(Block block, int meta, int model, RenderBlocks renderer) {}

    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int model,
        RenderBlocks renderer) {
        long seed = (long) (x * 3129871) ^ (long) z * 116129781L;
        seed = seed * seed * 42317861L + seed * 11L;
        double ox = x + (((seed >> 16) & 15) / 15D - .5) * .5, oz = z + (((seed >> 24) & 15) / 15D - .5) * .5;
        Tessellator tess = Tessellator.instance;
        tess.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z));
        for (Face f : faces) {
            IIcon icon = block.getIcon(f.texture, 0);
            float shade = f.ny > 0 ? 1 : f.ny < 0 ? .5F : .6F + Math.abs(f.nz) * .2F;
            tess.setColorOpaque_F(shade, shade, shade);
            tess.setNormal(f.nx, f.ny, f.nz);
            for (int i = 0; i < 4; i++) tess.addVertexWithUV(
                ox + f.points[i][0] / 16,
                y + f.points[i][1] / 16,
                oz + f.points[i][2] / 16,
                icon.getInterpolatedU(f.uv[i < 2 ? 0 : 2]),
                icon.getInterpolatedV(f.uv[i == 0 || i == 3 ? 1 : 3]));
        }
        tess.setColorOpaque_F(1, 1, 1);
        return true;
    }

    public int getFaceCount() {
        return faces.size();
    }

    private static double[] values(JsonArray a) {
        double[] out = new double[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i)
            .getAsDouble();
        return out;
    }

    private static double[][] vertices(String face, double[] a, double[] b) {
        double x = a[0], y = a[1], z = a[2], X = b[0], Y = b[1], Z = b[2];
        switch (face) {
            case "north":
                return new double[][] { { X, Y, z }, { X, y, z }, { x, y, z }, { x, Y, z } };
            case "east":
                return new double[][] { { X, Y, Z }, { X, y, Z }, { X, y, z }, { X, Y, z } };
            case "south":
                return new double[][] { { x, Y, Z }, { x, y, Z }, { X, y, Z }, { X, Y, Z } };
            case "west":
                return new double[][] { { x, Y, z }, { x, y, z }, { x, y, Z }, { x, Y, Z } };
            case "up":
                return new double[][] { { x, Y, z }, { x, Y, Z }, { X, Y, Z }, { X, Y, z } };
            case "down":
                return new double[][] { { x, y, Z }, { x, y, z }, { X, y, z }, { X, y, Z } };
            default:
                throw new IllegalArgumentException(face);
        }
    }

    private static final class Face {

        final double[][] points;
        final double[] uv;
        final int texture;
        final float nx, ny, nz;

        Face(double[][] p, double[] uv, int texture, float nx, float ny, float nz) {
            points = p;
            this.uv = uv;
            this.texture = texture;
            this.nx = nx;
            this.ny = ny;
            this.nz = nz;
        }
    }
}

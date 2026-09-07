/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import org.fentanylsolutions.mobrewind.common.block.BlockPlatypusEgg;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Exact translation of the Platypus Egg Blockbench geometry, including each source face UV. */
@SideOnly(Side.CLIENT)
public final class PlatypusEggRenderer implements ISimpleBlockRenderingHandler {

    private static final EggBox MAIN_EGG = new EggBox(
        6,
        0,
        5,
        10,
        5,
        9,
        uv(2F, 2F, 4F, 4.5F),
        uv(0F, 2F, 2F, 4.5F),
        uv(6F, 2F, 8F, 4.5F),
        uv(4F, 2F, 6F, 4.5F),
        uv(4F, 2F, 2F, 0F),
        uv(6F, 0F, 4F, 2F));
    private static final EggBox SECOND_EGG = new EggBox(
        4,
        0,
        7,
        8,
        4,
        11,
        uv(2F, 7F, 4F, 9F),
        uv(0F, 7F, 2F, 9F),
        uv(6F, 7F, 8F, 9F),
        uv(4F, 7F, 6F, 9F),
        uv(4F, 7F, 2F, 5F),
        uv(6F, 5F, 4F, 7F));
    private static final EggBox THIRD_EGG = new EggBox(
        9,
        0,
        9,
        12,
        4,
        12,
        uv(8.5F, 9.5F, 10F, 11.5F),
        uv(7F, 9.5F, 8.5F, 11.5F),
        uv(11.5F, 9.5F, 13F, 11.5F),
        uv(10F, 9.5F, 11.5F, 11.5F),
        uv(10F, 9.5F, 8.5F, 8F),
        uv(11.5F, 8F, 10F, 9.5F));
    private static final EggBox FOURTH_EGG = new EggBox(
        8,
        0,
        2,
        12,
        3,
        5,
        uv(8.5F, 5F, 10.5F, 6.5F),
        uv(7F, 5F, 8.5F, 6.5F),
        uv(12F, 5F, 14F, 6.5F),
        uv(10.5F, 5F, 12F, 6.5F),
        uv(10.5F, 5F, 8.5F, 3.5F),
        uv(12.5F, 3.5F, 10.5F, 5F));

    private final int renderId = RenderingRegistry.getNextAvailableRenderId();

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        // The ItemBlock supplies the separate upstream 16x16 generated-item icon.
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        int metadata = world.getBlockMetadata(x, y, z);
        IIcon icon = block.getIcon(0, metadata);
        if (icon == null) return false;

        Tessellator tessellator = Tessellator.instance;
        tessellator.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z));
        int turns = coordinateRotation(x, y, z);
        int eggs = BlockPlatypusEgg.eggs(metadata);
        if (eggs >= 2) SECOND_EGG.render(tessellator, icon, x, y, z, turns);
        MAIN_EGG.render(tessellator, icon, x, y, z, turns);
        if (eggs >= 4) FOURTH_EGG.render(tessellator, icon, x, y, z, turns);
        if (eggs >= 3) THIRD_EGG.render(tessellator, icon, x, y, z, turns);
        tessellator.setColorOpaque_F(1, 1, 1);
        return true;
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return false;
    }

    @Override
    public int getRenderId() {
        return renderId;
    }

    private static int coordinateRotation(int x, int y, int z) {
        long seed = (long) (x * 3129871) ^ (long) z * 116129781L ^ y;
        seed = seed * seed * 42317861L + seed * 11L;
        return (int) (seed >> 16 & 3);
    }

    private static Uv uv(float u0, float v0, float u1, float v1) {
        return new Uv(u0, v0, u1, v1);
    }

    private static final class EggBox {

        private final float minX;
        private final float minY;
        private final float minZ;
        private final float maxX;
        private final float maxY;
        private final float maxZ;
        private final Uv north;
        private final Uv east;
        private final Uv south;
        private final Uv west;
        private final Uv up;
        private final Uv down;

        private EggBox(float minX, float minY, float minZ, float maxX, float maxY, float maxZ, Uv north, Uv east,
            Uv south, Uv west, Uv up, Uv down) {
            this.minX = minX / 16;
            this.minY = minY / 16;
            this.minZ = minZ / 16;
            this.maxX = maxX / 16;
            this.maxY = maxY / 16;
            this.maxZ = maxZ / 16;
            this.north = north;
            this.east = east;
            this.south = south;
            this.west = west;
            this.up = up;
            this.down = down;
        }

        private void render(Tessellator tessellator, IIcon icon, int x, int y, int z, int turns) {
            shade(tessellator, 0, 0, -1, turns);
            vertex(tessellator, icon, x, y, z, minX, maxY, minZ, north.u1, north.v0, turns);
            vertex(tessellator, icon, x, y, z, maxX, maxY, minZ, north.u0, north.v0, turns);
            vertex(tessellator, icon, x, y, z, maxX, minY, minZ, north.u0, north.v1, turns);
            vertex(tessellator, icon, x, y, z, minX, minY, minZ, north.u1, north.v1, turns);

            shade(tessellator, 1, 0, 0, turns);
            vertex(tessellator, icon, x, y, z, maxX, minY, maxZ, east.u0, east.v1, turns);
            vertex(tessellator, icon, x, y, z, maxX, minY, minZ, east.u1, east.v1, turns);
            vertex(tessellator, icon, x, y, z, maxX, maxY, minZ, east.u1, east.v0, turns);
            vertex(tessellator, icon, x, y, z, maxX, maxY, maxZ, east.u0, east.v0, turns);

            shade(tessellator, 0, 0, 1, turns);
            vertex(tessellator, icon, x, y, z, minX, maxY, maxZ, south.u0, south.v0, turns);
            vertex(tessellator, icon, x, y, z, minX, minY, maxZ, south.u0, south.v1, turns);
            vertex(tessellator, icon, x, y, z, maxX, minY, maxZ, south.u1, south.v1, turns);
            vertex(tessellator, icon, x, y, z, maxX, maxY, maxZ, south.u1, south.v0, turns);

            shade(tessellator, -1, 0, 0, turns);
            vertex(tessellator, icon, x, y, z, minX, maxY, maxZ, west.u1, west.v0, turns);
            vertex(tessellator, icon, x, y, z, minX, maxY, minZ, west.u0, west.v0, turns);
            vertex(tessellator, icon, x, y, z, minX, minY, minZ, west.u0, west.v1, turns);
            vertex(tessellator, icon, x, y, z, minX, minY, maxZ, west.u1, west.v1, turns);

            shade(tessellator, 0, 1, 0, turns);
            vertex(tessellator, icon, x, y, z, maxX, maxY, maxZ, up.u1, up.v1, turns);
            vertex(tessellator, icon, x, y, z, maxX, maxY, minZ, up.u1, up.v0, turns);
            vertex(tessellator, icon, x, y, z, minX, maxY, minZ, up.u0, up.v0, turns);
            vertex(tessellator, icon, x, y, z, minX, maxY, maxZ, up.u0, up.v1, turns);

            shade(tessellator, 0, -1, 0, turns);
            vertex(tessellator, icon, x, y, z, minX, minY, maxZ, down.u0, down.v1, turns);
            vertex(tessellator, icon, x, y, z, minX, minY, minZ, down.u0, down.v0, turns);
            vertex(tessellator, icon, x, y, z, maxX, minY, minZ, down.u1, down.v0, turns);
            vertex(tessellator, icon, x, y, z, maxX, minY, maxZ, down.u1, down.v1, turns);
        }
    }

    private static void shade(Tessellator tessellator, int normalX, int normalY, int normalZ, int turns) {
        int rotatedX;
        int rotatedZ;
        switch (turns) {
            case 1:
                rotatedX = -normalZ;
                rotatedZ = normalX;
                break;
            case 2:
                rotatedX = -normalX;
                rotatedZ = -normalZ;
                break;
            case 3:
                rotatedX = normalZ;
                rotatedZ = -normalX;
                break;
            default:
                rotatedX = normalX;
                rotatedZ = normalZ;
                break;
        }
        float shade = normalY < 0 ? 0.5F : normalY > 0 ? 1 : rotatedZ != 0 ? 0.8F : 0.6F;
        tessellator.setColorOpaque_F(shade, shade, shade);
        tessellator.setNormal(rotatedX, normalY, rotatedZ);
    }

    private static void vertex(Tessellator tessellator, IIcon icon, int blockX, int blockY, int blockZ, float x,
        float y, float z, float u, float v, int turns) {
        float rotatedX;
        float rotatedZ;
        switch (turns) {
            case 1:
                rotatedX = 1 - z;
                rotatedZ = x;
                break;
            case 2:
                rotatedX = 1 - x;
                rotatedZ = 1 - z;
                break;
            case 3:
                rotatedX = z;
                rotatedZ = 1 - x;
                break;
            default:
                rotatedX = x;
                rotatedZ = z;
                break;
        }
        tessellator.addVertexWithUV(
            blockX + rotatedX,
            blockY + y,
            blockZ + rotatedZ,
            icon.getInterpolatedU(u),
            icon.getInterpolatedV(v));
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

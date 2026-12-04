/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.common.block.BlockReptileEgg;
import industries.angelic.mobrewind.common.block.ModBlocks;

/** Exact translation of the Crocodile Egg Blockbench geometry credited upstream to Carro1001. */
@SideOnly(Side.CLIENT)
public final class ReptileEggRenderer implements ISimpleBlockRenderingHandler {

    private static final EggBox CROCODILE_MAIN = new EggBox(
        5,
        0,
        8,
        9,
        6,
        12,
        uv(2, 2, 4, 5),
        uv(0, 2, 2, 5),
        uv(6, 2, 8, 5),
        uv(4, 2, 6, 5),
        uv(4, 2, 2, 0),
        uv(6, 0, 4, 2));
    private static final EggBox CROCODILE_SECOND = new EggBox(
        9,
        0,
        7,
        12,
        5,
        10,
        uv(1.5F, 7, 3, 9.5F),
        uv(0, 7, 1.5F, 9.5F),
        uv(4.5F, 7, 6, 9.5F),
        uv(3, 7, 4.5F, 9.5F),
        uv(3, 7, 1.5F, 5.5F),
        uv(4.5F, 5.5F, 3, 7));
    private static final EggBox CROCODILE_THIRD = new EggBox(
        3,
        0,
        5,
        6,
        3,
        8,
        uv(8, 7, 9.5F, 8.5F),
        uv(6.5F, 7, 8, 8.5F),
        uv(11, 7, 12.5F, 8.5F),
        uv(9.5F, 7, 11, 8.5F),
        uv(9.5F, 7, 8, 5.5F),
        uv(11, 5.5F, 9.5F, 7));
    private static final EggBox CROCODILE_FOURTH = new EggBox(
        8,
        0,
        4,
        10,
        3,
        6,
        uv(9.5F, 1, 10.5F, 2.5F),
        uv(8.5F, 1, 9.5F, 2.5F),
        uv(11.5F, 1, 12.5F, 2.5F),
        uv(10.5F, 1, 11.5F, 2.5F),
        uv(10.5F, 1, 9.5F, 0),
        uv(11.5F, 0, 10.5F, 1));

    /** Alex's Mobs' caiman egg templates: the eggs in the order a clutch fills up. */
    private static final EggBox[] CAIMAN = {
        new EggBox(
            8,
            0,
            7,
            12,
            6,
            11,
            uv(2, 2, 4, 5),
            uv(0, 2, 2, 5),
            uv(6, 2, 8, 5),
            uv(4, 2, 6, 5),
            uv(4, 2, 2, 0),
            uv(6, 0, 4, 2)),
        new EggBox(
            5,
            0,
            9,
            8,
            4,
            12,
            uv(10, 1.5F, 11.5F, 3.5F),
            uv(8.5F, 1.5F, 10, 3.5F),
            uv(13, 1.5F, 14.5F, 3.5F),
            uv(11.5F, 1.5F, 13, 3.5F),
            uv(11.5F, 1.5F, 10, 0),
            uv(13, 0, 11.5F, 1.5F)),
        new EggBox(
            6,
            0,
            4,
            9,
            5,
            7,
            uv(8.5F, 9, 10, 11.5F),
            uv(7, 9, 8.5F, 11.5F),
            uv(11.5F, 9, 13, 11.5F),
            uv(10, 9, 11.5F, 11.5F),
            uv(10, 9, 8.5F, 7.5F),
            uv(11.5F, 7.5F, 10, 9)),
        new EggBox(
            3,
            0,
            6,
            8,
            3,
            9,
            uv(1.5F, 7, 4, 8.5F),
            uv(0, 7, 1.5F, 8.5F),
            uv(5.5F, 7, 8, 8.5F),
            uv(4, 7, 5.5F, 8.5F),
            uv(4, 7, 1.5F, 5.5F),
            uv(6.5F, 5.5F, 4, 7)) };
    private static final EggBox[] CROCODILE = { CROCODILE_MAIN, CROCODILE_SECOND, CROCODILE_THIRD, CROCODILE_FOURTH };

    /** Alex's Mobs' terrapin egg templates: the eggs in the order a clutch fills up. */
    private static final EggBox[] TERRAPIN = {
        new EggBox(
            7,
            0,
            8,
            10,
            4,
            11,
            uv(1.5F, 1.5F, 3, 3.5F),
            uv(0, 1.5F, 1.5F, 3.5F),
            uv(4.5F, 1.5F, 6, 3.5F),
            uv(3, 1.5F, 4.5F, 3.5F),
            uv(3, 1.5F, 1.5F, 0),
            uv(4.5F, 0, 3, 1.5F)),
        new EggBox(
            9,
            0,
            6,
            11,
            3,
            8,
            uv(6.5F, 4, 7.5F, 5.5F),
            uv(5.5F, 4, 6.5F, 5.5F),
            uv(8.5F, 4, 9.5F, 5.5F),
            uv(7.5F, 4, 8.5F, 5.5F),
            uv(7.5F, 4, 6.5F, 3),
            uv(8.5F, 3, 7.5F, 4)),
        new EggBox(
            5,
            0,
            7,
            7,
            3,
            9,
            uv(5.5F, 7, 6.5F, 8.5F),
            uv(4.5F, 7, 5.5F, 8.5F),
            uv(7.5F, 7, 8.5F, 8.5F),
            uv(6.5F, 7, 7.5F, 8.5F),
            uv(6.5F, 7, 5.5F, 6),
            uv(7.5F, 6, 6.5F, 7)),
        new EggBox(
            7,
            0,
            4,
            10,
            2,
            6,
            uv(1, 5, 2.5F, 6),
            uv(0, 5, 1, 6),
            uv(3.5F, 5, 5, 6),
            uv(2.5F, 5, 3.5F, 6),
            uv(2.5F, 5, 1, 4),
            uv(4, 4, 2.5F, 5)) };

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
        int eggs = BlockReptileEgg.getEggCount(metadata);
        EggBox[] layout = block == ModBlocks.CAIMAN_EGG ? CAIMAN
            : block == ModBlocks.TERRAPIN_EGG ? TERRAPIN : CROCODILE;
        for (int i = 0; i < eggs && i < layout.length; i++) layout[i].render(tessellator, icon, x, y, z, turns);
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

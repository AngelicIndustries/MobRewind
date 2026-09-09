package org.fentanylsolutions.mobrewind.client.render;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityLeafcutterAnt;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Like OG's OctopusColorRegistry, precolored leaves use their texture when there is no block tint. */
@SideOnly(Side.CLIENT)
public final class LeafcutterLeafColors {

    private static final Map<IIcon, Integer> TEXTURE_COLORS = new IdentityHashMap<>();
    private static final Set<Block> WARNED = Collections.newSetFromMap(new IdentityHashMap<>());

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new LeafcutterLeafColors());
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Post event) {
        if (event.map.getTextureType() == 0) {
            TEXTURE_COLORS.clear();
            WARNED.clear();
        }
    }

    public static int color(EntityLeafcutterAnt ant) {
        return color(ant.getHarvestedBlock(), ant.getHarvestedMeta(), ant.worldObj, ant.getHarvestedPos());
    }

    public static int color(Block block, int meta, World world, ChunkCoordinates pos) {
        int fallback = Blocks.leaves.getRenderColor(3);
        if (block == null || block == Blocks.air || pos == null) return fallback;
        int tint = -1;
        try {
            // Harvest can remove the source. Never let its replacement's metadata recolor the carried leaf.
            tint = world != null && world.blockExists(pos.posX, pos.posY, pos.posZ)
                ? block.colorMultiplier(new HarvestedView(world, pos, block, meta), pos.posX, pos.posY, pos.posZ)
                : block.getRenderColor(meta);
        } catch (RuntimeException ex) {
            warn(block, ex);
        }
        if ((tint & 0xFFFFFF) != 0xFFFFFF) return tint & 0xFFFFFF;
        try {
            IIcon icon = block.getIcon(1, meta);
            if (icon == null || "missingno".equals(icon.getIconName())) return fallback;
            Integer cached = TEXTURE_COLORS.get(icon);
            if (cached == null) {
                // Also cache failed/custom resources; do not retry disk I/O on every render pass.
                TEXTURE_COLORS.put(icon, -1);
                TextureAtlasSprite sprite = icon instanceof TextureAtlasSprite ? (TextureAtlasSprite) icon
                    : Minecraft.getMinecraft()
                        .getTextureMapBlocks()
                        .getTextureExtry(icon.getIconName());
                cached = -1;
                if (sprite != null) for (int i = 0; i < sprite.getFrameCount(); i++) {
                    int[][] frame = sprite.getFrameTextureData(i);
                    if (frame != null && frame.length > 0) {
                        cached = averageColor(frame[0]);
                        if (cached != -1) break;
                    }
                }
                // Angelica/Hodgepodge can discard CPU-side atlas pixels after upload.
                // Read the active resource pack's first frame once, never the GPU or every draw.
                if (cached == -1) cached = resourceColor(icon);
                TEXTURE_COLORS.put(icon, cached);
            }
            return cached == -1 ? fallback : cached;
        } catch (IOException | RuntimeException ex) {
            warn(block, ex);
            return fallback;
        }
    }

    private static int resourceColor(IIcon icon) throws IOException {
        ResourceLocation name = new ResourceLocation(icon.getIconName());
        ResourceLocation png = new ResourceLocation(
            name.getResourceDomain(),
            "textures/blocks/" + name.getResourcePath() + ".png");
        try (InputStream input = Minecraft.getMinecraft()
            .getResourceManager()
            .getResource(png)
            .getInputStream()) {
            BufferedImage image = ImageIO.read(input);
            if (image == null) return -1;
            int width = Math.min(image.getWidth(), icon.getIconWidth()),
                height = Math.min(image.getHeight(), icon.getIconHeight());
            return width <= 0 || height <= 0 ? -1 : averageColor(image.getRGB(0, 0, width, height, null, 0, width));
        }
    }

    private static void warn(Block block, Exception ex) {
        if (WARNED.add(block)) MobRewind.LOG
            .warn("Cannot read carried-leaf color for {}", Block.blockRegistry.getNameForObject(block), ex);
    }

    /** Atlas pixels are ARGB in 1.7.10, not the RGBA integers used by the modern implementation. */
    public static int averageColor(int[] pixels) {
        if (pixels == null) return -1;
        long r = 0, g = 0, b = 0, count = 0;
        for (int pixel : pixels) {
            if ((pixel >>> 24) == 0) continue;
            r += pixel >> 16 & 255;
            g += pixel >> 8 & 255;
            b += pixel & 255;
            count++;
        }
        return count == 0 ? -1 : (int) ((r / count << 16) | (g / count << 8) | b / count);
    }

    /** Read-only snapshot of the harvested state; biome/neighbor queries still see the client's world. */
    private static final class HarvestedView implements IBlockAccess {

        private final IBlockAccess world;
        private final ChunkCoordinates pos;
        private final Block block;
        private final int meta;

        HarvestedView(IBlockAccess world, ChunkCoordinates pos, Block block, int meta) {
            this.world = world;
            this.pos = pos;
            this.block = block;
            this.meta = meta;
        }

        private boolean source(int x, int y, int z) {
            return x == pos.posX && y == pos.posY && z == pos.posZ;
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            return source(x, y, z) ? block : world.getBlock(x, y, z);
        }

        @Override
        public int getBlockMetadata(int x, int y, int z) {
            return source(x, y, z) ? meta : world.getBlockMetadata(x, y, z);
        }

        @Override
        public TileEntity getTileEntity(int x, int y, int z) {
            return source(x, y, z) ? null : world.getTileEntity(x, y, z);
        }

        @Override
        public int getLightBrightnessForSkyBlocks(int x, int y, int z, int light) {
            return world.getLightBrightnessForSkyBlocks(x, y, z, light);
        }

        @Override
        public int isBlockProvidingPowerTo(int x, int y, int z, int side) {
            return world.isBlockProvidingPowerTo(x, y, z, side);
        }

        @Override
        public boolean isAirBlock(int x, int y, int z) {
            return getBlock(x, y, z).isAir(this, x, y, z);
        }

        @Override
        public BiomeGenBase getBiomeGenForCoords(int x, int z) {
            return world.getBiomeGenForCoords(x, z);
        }

        @Override
        public int getHeight() {
            return world.getHeight();
        }

        @Override
        public boolean extendedLevelsInChunkCache() {
            return world.extendedLevelsInChunkCache();
        }

        @Override
        public boolean isSideSolid(int x, int y, int z, ForgeDirection side, boolean fallback) {
            return source(x, y, z) ? block.isSideSolid(this, x, y, z, side)
                : world.isSideSolid(x, y, z, side, fallback);
        }
    }
}

package org.fentanylsolutions.mobrewind.client.particle;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Batch exact provider-owned modern sprites into the item atlas; never ship vanilla image files. */
public final class SoulVultureParticles {

    private static final Sprite[] SOUL = new Sprite[11];
    private static Sprite flame;
    private static int draws, spawned;

    public static int debugSprites() {
        int n = flame != null && flame.available ? 1 : 0;
        for (Sprite s : SOUL) if (s != null && s.available) n++;
        return n;
    }

    public static int debugDraws() {
        return draws;
    }

    public static int debugSpawned() {
        return spawned;
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new SoulVultureParticles());
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre e) {
        if (e.map.getTextureType() != 1) return;
        for (int i = 0; i < SOUL.length; i++) {
            SOUL[i] = new Sprite("soul_" + i);
            e.map.setTextureEntry(SOUL[i].getIconName(), SOUL[i]);
        }
        flame = new Sprite("soul_fire_flame");
        e.map.setTextureEntry(flame.getIconName(), flame);
    }

    public static void spawn(boolean fire, double x, double y, double z, double mx, double my, double mz) {
        if (flame == null || !(fire ? flame : SOUL[0]).available) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld != null) {
            mc.effectRenderer.addEffect(new SoulFx(mc.theWorld, fire, x, y, z, mx, my, mz));
            if (MobRewind.isDebugMode()) spawned++;
        }
    }

    private static final class Sprite extends TextureAtlasSprite {

        private final ResourceLocation source;
        private boolean available;

        Sprite(String name) {
            super("mobrewind:soul_particle_" + name);
            source = new ResourceLocation("minecraft:textures/particle/" + name + ".png");
        }

        @Override
        public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
            return true;
        }

        @Override
        public boolean load(IResourceManager manager, ResourceLocation location) {
            available = false;
            try (InputStream stream = manager.getResource(source)
                .getInputStream()) {
                BufferedImage image = ImageIO.read(stream);
                if (image == null) return true;
                loadSprite(new BufferedImage[] { image }, null, false);
                available = true;
                return false;
            } catch (java.io.IOException unavailable) {
                if (source.getResourcePath()
                    .endsWith("soul_fire_flame.png"))
                    MobRewind.LOG.info(
                        "Soul Vulture modern particle textures need an exact resource provider (EFR supplies these).");
                return true;
            }
        }
    }

    private static final class SoulFx extends EntityFX {

        private final boolean fire;
        private final float initialScale;

        SoulFx(World w, boolean fire, double x, double y, double z, double mx, double my, double mz) {
            super(w, x, y, z, mx, my, mz);
            this.fire = fire;
            motionX = motionX * .01 + mx;
            motionY = motionY * .01 + my;
            motionZ = motionZ * .01 + mz;
            posX += (rand.nextFloat() - rand.nextFloat()) * .05;
            posY += (rand.nextFloat() - rand.nextFloat()) * .05;
            posZ += (rand.nextFloat() - rand.nextFloat()) * .05;
            prevPosX = posX;
            prevPosY = posY;
            prevPosZ = posZ;
            particleMaxAge = (int) (8 / (rand.nextDouble() * .8 + .2)) + 4;
            particleScale *= fire ? 1 : 1.5;
            initialScale = particleScale;
            noClip = fire;
            setParticleIcon(fire ? flame : SOUL[0]);
        }

        @Override
        public int getFXLayer() {
            return 2;
        }

        @Override
        public int getBrightnessForRender(float partial) {
            return fire ? 0xF000F0 : super.getBrightnessForRender(partial);
        }

        @Override
        public void onUpdate() {
            prevPosX = posX;
            prevPosY = posY;
            prevPosZ = posZ;
            if (particleAge++ >= particleMaxAge) {
                setDead();
                return;
            }
            moveEntity(motionX, motionY, motionZ);
            motionX *= .96;
            motionY *= .96;
            motionZ *= .96;
            if (!fire) setParticleIcon(SOUL[Math.min(10, particleAge * 11 / particleMaxAge)]);
        }

        @Override
        public void renderParticle(Tessellator t, float p, float rx, float uy, float rz, float ux, float uz) {
            IIcon icon = particleIcon;
            if (MobRewind.isDebugMode()) draws++;
            if (icon == null) return;
            float age = (particleAge + p) / particleMaxAge,
                size = .1F * initialScale * (fire ? 1 - age * age * .5F : 1),
                x = (float) (prevPosX + (posX - prevPosX) * p - interpPosX),
                y = (float) (prevPosY + (posY - prevPosY) * p - interpPosY),
                z = (float) (prevPosZ + (posZ - prevPosZ) * p - interpPosZ);
            t.setColorRGBA_F(1, 1, 1, particleAlpha);
            t.addVertexWithUV(
                x - rx * size - ux * size,
                y - uy * size,
                z - rz * size - uz * size,
                icon.getMaxU(),
                icon.getMaxV());
            t.addVertexWithUV(
                x - rx * size + ux * size,
                y + uy * size,
                z - rz * size + uz * size,
                icon.getMaxU(),
                icon.getMinV());
            t.addVertexWithUV(
                x + rx * size + ux * size,
                y + uy * size,
                z + rz * size + uz * size,
                icon.getMinU(),
                icon.getMinV());
            t.addVertexWithUV(
                x + rx * size - ux * size,
                y - uy * size,
                z + rz * size - uz * size,
                icon.getMinU(),
                icon.getMaxV());
        }
    }

    private SoulVultureParticles() {}
}

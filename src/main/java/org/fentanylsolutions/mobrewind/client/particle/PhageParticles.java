/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.particle;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Source DNA sprites are stitched once into the item atlas, so live particles remain batched. */
public final class PhageParticles {

    private static final Sprite[] SPRITES = new Sprite[5];
    private static int draws, spawned;

    public static int debugDraws() {
        return draws;
    }

    public static int debugSpawned() {
        return spawned;
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new PhageParticles());
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre e) {
        if (e.map.getTextureType() == 1) for (int i = 0; i < 5; i++) {
            SPRITES[i] = new Sprite(i);
            e.map.setTextureEntry(SPRITES[i].getIconName(), SPRITES[i]);
        }
    }

    private static final class Sprite extends TextureAtlasSprite {

        private final ResourceLocation source;

        Sprite(int i) {
            super("mobrewind:dna_" + i);
            source = new ResourceLocation("mobrewind:textures/particle/dna_" + i + ".png");
        }

        @Override
        public boolean hasCustomLoader(IResourceManager m, ResourceLocation l) {
            return true;
        }

        @Override
        public boolean load(IResourceManager m, ResourceLocation l) {
            try (InputStream s = m.getResource(source)
                .getInputStream()) {
                BufferedImage image = ImageIO.read(s);
                loadSprite(new BufferedImage[] { image }, null, false);
                return false;
            } catch (java.io.IOException e) {
                throw new IllegalStateException("Missing pinned DNA sprite", e);
            }
        }
    }

    public static void spawn(Entity e, boolean burst) {
        if (!e.worldObj.isRemote || SPRITES[0] == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (e instanceof EntityEnderiophage) {
            EntityEnderiophage p = (EntityEnderiophage) e;
            double dx = e.posX - e.prevPosX, dz = e.posZ - e.prevPosZ;
            if (!p.isFlying() || p.isAttached() || dx * dx + dz * dz < .02) return;
            double angle = Math.toRadians(p.rotationYaw), x = -p.width * .2 * Math.sin(angle),
                z = p.width * .2 * Math.cos(angle);
            mc.effectRenderer.addEffect(new Dna(e.worldObj, e.posX + x, e.posY + .2, e.posZ + z, x * 8, -.1, z));
            spawned++;
            return;
        }
        if (burst) {
            e.worldObj.spawnParticle("largeexplode", e.posX, e.posY, e.posZ, 0, 0, 0);
            for (int i = 0; i < 30 + e.worldObj.rand.nextInt(15); i++) {
                mc.effectRenderer.addEffect(
                    new Dna(
                        e.worldObj,
                        e.posX,
                        e.posY,
                        e.posZ,
                        e.worldObj.rand.nextGaussian() * .25,
                        e.worldObj.rand.nextGaussian() * .25,
                        e.worldObj.rand.nextGaussian() * .25));
                spawned++;
            }
            for (int i = 0; i < 15 + e.worldObj.rand.nextInt(15); i++) MobRewind.proxy.spawnEndergradeParticle(
                e.posX,
                e.posY,
                e.posZ,
                e.worldObj.rand.nextGaussian() * .15,
                e.worldObj.rand.nextGaussian() * .15,
                e.worldObj.rand.nextGaussian() * .15);
            boolean far = mc.renderViewEntity != null && mc.renderViewEntity.getDistanceSqToEntity(e) > 256;
            e.worldObj.playSound(
                e.posX,
                e.posY,
                e.posZ,
                far ? "fireworks.farBlast" : "fireworks.blast",
                20,
                .95F + e.worldObj.rand.nextFloat() * .1F,
                true);
        } else MobRewind.proxy.spawnEndergradeParticle(
            e.posX,
            e.posY - .3,
            e.posZ,
            e.worldObj.rand.nextGaussian() * .05,
            -e.motionY * .5,
            e.worldObj.rand.nextGaussian() * .05);
    }

    public static final class Dna extends EntityFX {

        private float roll, prevRoll;

        public Dna(World w, double x, double y, double z, double mx, double my, double mz) {
            super(w, x, y, z);
            motionX = (float) mx;
            motionY = (float) my;
            motionZ = (float) mz;
            particleScale *= 1.5F + rand.nextFloat() * .6F;
            particleMaxAge = 15 + rand.nextInt(15);
            particleGravity = .1F;
            int color = 15916745;
            particleRed = (color >> 16 & 255) / 255F;
            particleGreen = (color >> 8 & 255) / 255F;
            particleBlue = (color & 255) / 255F;
            particleAlpha = 0;
            roll = (float) Math.PI * .5F * rand.nextFloat();
            prevRoll = roll;
            setParticleIcon(SPRITES[0]);
        }

        @Override
        public int getFXLayer() {
            return 2;
        }

        @Override
        public int getBrightnessForRender(float partial) {
            return super.getBrightnessForRender(partial) & 0xFF0000 | 240;
        }

        @Override
        public void onUpdate() {
            prevPosX = posX;
            prevPosY = posY;
            prevPosZ = posZ;
            prevRoll = roll;
            if (particleAge++ >= particleMaxAge) {
                setDead();
                return;
            }
            motionY -= .004;
            moveEntity(motionX, motionY, motionZ);
            motionX *= .91;
            motionY *= .91;
            motionZ *= .91;
            motionX += (rand.nextFloat() - rand.nextFloat()) * .05;
            motionY += (rand.nextFloat() - rand.nextFloat()) * .05;
            motionZ += (rand.nextFloat() - rand.nextFloat()) * .05;
            particleAlpha = particleAge > 5 ? 1 - (particleAge - 5F) / (particleMaxAge - 5) : 1;
            roll += rand.nextFloat() * (float) Math.PI * .3F * particleAlpha;
            setParticleIcon(SPRITES[Math.min(4, particleAge * 5 / particleMaxAge)]);
        }

        @Override
        public void renderParticle(Tessellator t, float partial, float rx, float uy, float rz, float ux, float uz) {
            if (particleIcon == null) return;
            draws++;
            float size = .1F * particleScale, x = (float) (prevPosX + (posX - prevPosX) * partial - interpPosX),
                y = (float) (prevPosY + (posY - prevPosY) * partial - interpPosY),
                z = (float) (prevPosZ + (posZ - prevPosZ) * partial - interpPosZ);
            double angle = prevRoll + (roll - prevRoll) * partial, c = Math.cos(angle), s = Math.sin(angle);
            t.setColorRGBA_F(particleRed, particleGreen, particleBlue, particleAlpha);
            corner(t, x, y, z, -1, -1, size, c, s, rx, uy, rz, ux, uz, particleIcon.getMaxU(), particleIcon.getMaxV());
            corner(t, x, y, z, -1, 1, size, c, s, rx, uy, rz, ux, uz, particleIcon.getMaxU(), particleIcon.getMinV());
            corner(t, x, y, z, 1, 1, size, c, s, rx, uy, rz, ux, uz, particleIcon.getMinU(), particleIcon.getMinV());
            corner(t, x, y, z, 1, -1, size, c, s, rx, uy, rz, ux, uz, particleIcon.getMinU(), particleIcon.getMaxV());
        }

        private static void corner(Tessellator t, float x, float y, float z, int a, int b, float size, double c,
            double s, float rx, float uy, float rz, float ux, float uz, float u, float v) {
            double right = (a * c - b * s) * size, up = (a * s + b * c) * size;
            t.addVertexWithUV(x + rx * right + ux * up, y + uy * up, z + rz * right + uz * up, u, v);
        }
    }
}

/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.particle;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Three exact source sprites batched in the native item atlas, not one texture bind per particle. */
public final class PlatypusParticles {

    private static final Sprite[] SPRITES = new Sprite[3];
    private static int draws, spawned;

    public static int debugDraws() {
        return draws;
    }

    public static int debugSpawned() {
        return spawned;
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new PlatypusParticles());
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre e) {
        if (e.map.getTextureType() == 1) for (int i = 0; i < 3; i++) {
            SPRITES[i] = new Sprite(i);
            e.map.setTextureEntry(SPRITES[i].getIconName(), SPRITES[i]);
        }
    }

    private static final class Sprite extends TextureAtlasSprite {

        private final ResourceLocation source;

        Sprite(int i) {
            super("mobrewind:platypus_sense_" + i);
            source = new ResourceLocation("mobrewind:textures/particle/platypus_sense_" + i + ".png");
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
            } catch (java.io.IOException ex) {
                throw new IllegalStateException("Missing pinned Platypus particle", ex);
            }
        }
    }

    public static void spawn(EntityPlatypus p) {
        if (!p.worldObj.isRemote || SPRITES[0] == null) return;
        float angle = (float) Math.toRadians(p.renderYawOffset), radius = p.width * .65F;
        if (p.isSensing() || p.isSensingVisual()) for (int i = 0; i < 2; i++) {
            double ex = radius * (1.5 + p.getRNG()
                .nextFloat() * .3) * Math.sin(Math.PI + angle) + (p.getRNG()
                    .nextFloat() - .5)
                + p.motionX * 2,
                ez = radius * (1.5 + p.getRNG()
                    .nextFloat() * .3) * Math.cos(angle) + (p.getRNG()
                        .nextFloat() - .5)
                    + p.motionZ * 2;
            double ax = radius * Math.sin(Math.PI + angle), az = radius * Math.cos(angle);
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new Sense(
                    p.worldObj,
                    p.posX + ex,
                    p.posY + p.height * .3,
                    p.posZ + ez,
                    (ax - ex) * .1,
                    (az - ez) * .1));
            spawned++;
        }
        if (p.onGround && p.isDigging()) {
            int x = MathHelper.floor_double(p.posX), y = MathHelper.floor_double(p.boundingBox.minY - .2),
                z = MathHelper.floor_double(p.posZ);
            Block b = p.worldObj.getBlock(x, y, z);
            if (b.getMaterial()
                .isSolid())
                for (int i = 0; i < 3; i++) p.worldObj.spawnParticle(
                    "blockcrack_" + Block.getIdFromBlock(b) + "_" + p.worldObj.getBlockMetadata(x, y, z),
                    p.posX + .3 * Math.sin(Math.PI + angle + i),
                    y + .8,
                    p.posZ + .3 * Math.cos(angle + i),
                    p.getRNG()
                        .nextGaussian() * .07,
                    p.getRNG()
                        .nextGaussian() * .07,
                    p.getRNG()
                        .nextGaussian() * .07);
        }
    }

    public static final class Sense extends EntityFX {

        private float roll;

        public Sense(World w, double x, double y, double z, double mx, double mz) {
            super(w, x, y, z, mx, 0, mz);
            motionX = (float) mx;
            motionY = 0;
            motionZ = (float) mz;
            particleScale *= .2F + rand.nextFloat() * .6F;
            particleMaxAge = 3 + rand.nextInt(2);
            particleGravity = 0;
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
            if (particleAge++ >= particleMaxAge) {
                setDead();
                return;
            }
            moveEntity(motionX, motionY, motionZ);
            motionX *= .91 * .8;
            motionY *= .91 * .8;
            motionZ *= .91 * .8;
            if (onGround) {
                motionX *= .7;
                motionZ *= .7;
            }
            if (particleAge > particleMaxAge / 2)
                particleAlpha = 1 - (particleAge - particleMaxAge / 2) / (float) particleMaxAge;
            roll = (float) (Math.atan2(posZ - prevPosZ, posX - prevPosX) - Math.PI);
            setParticleIcon(SPRITES[Math.min(2, particleAge * 2 / particleMaxAge)]);
        }

        @Override
        public void renderParticle(Tessellator t, float partial, float rx, float uy, float rz, float ux, float uz) {
            IIcon icon = particleIcon;
            if (icon == null) return;
            draws++;
            float size = .1F * particleScale, x = (float) (prevPosX + (posX - prevPosX) * partial - interpPosX),
                y = (float) (prevPosY + (posY - prevPosY) * partial - interpPosY),
                z = (float) (prevPosZ + (posZ - prevPosZ) * partial - interpPosZ);
            double c = Math.cos(roll), s = Math.sin(roll);
            t.setColorRGBA_F(1, 1, 1, particleAlpha);
            corner(t, icon, x, y, z, -1, -1, size, c, s, rx, uy, rz, ux, uz, icon.getMaxU(), icon.getMaxV());
            corner(t, icon, x, y, z, -1, 1, size, c, s, rx, uy, rz, ux, uz, icon.getMaxU(), icon.getMinV());
            corner(t, icon, x, y, z, 1, 1, size, c, s, rx, uy, rz, ux, uz, icon.getMinU(), icon.getMinV());
            corner(t, icon, x, y, z, 1, -1, size, c, s, rx, uy, rz, ux, uz, icon.getMinU(), icon.getMaxV());
        }

        private static void corner(Tessellator t, IIcon icon, float x, float y, float z, int a, int b, float size,
            double c, double s, float rx, float uy, float rz, float ux, float uz, float u, float v) {
            double right = (a * c - b * s) * size, up = (a * s + b * c) * size;
            t.addVertexWithUV(x + rx * right + ux * up, y + uy * up, z + rz * right + uz * up, u, v);
        }
    }
}

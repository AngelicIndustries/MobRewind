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
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.common.entity.EntityVoidPortal;
import org.fentanylsolutions.mobrewind.common.item.ItemDimensionalCarver;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Original sprites in the shared item atlas: no per-particle texture bind or immediate-mode draw. */
public final class VoidWormParticles {

    private static final Sprite[] SPRITES = new Sprite[11];
    private static int draws, spawned;

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new VoidWormParticles());
    }

    public static int debugDraws() {
        return draws;
    }

    public static int debugSpawned() {
        return spawned;
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 1) return;
        for (int i = 0; i < SPRITES.length; i++) {
            SPRITES[i] = new Sprite(i == 0 ? "worm_portal" : "invert_dig_" + (i - 1));
            event.map.setTextureEntry(SPRITES[i].getIconName(), SPRITES[i]);
        }
    }

    private static final class Sprite extends TextureAtlasSprite {

        private final ResourceLocation source;

        Sprite(String name) {
            super("mobrewind:" + name);
            source = new ResourceLocation("mobrewind:textures/particle/" + name + ".png");
        }

        @Override
        public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
            return true;
        }

        @Override
        public boolean load(IResourceManager manager, ResourceLocation location) {
            try (InputStream stream = manager.getResource(source)
                .getInputStream()) {
                loadSprite(new BufferedImage[] { ImageIO.read(stream) }, null, false);
                return false;
            } catch (java.io.IOException error) {
                throw new IllegalStateException("Missing pinned Void Worm particle " + source, error);
            }
        }
    }

    private static void add(Portal effect) {
        Minecraft.getMinecraft().effectRenderer.addEffect(effect);
        spawned++;
    }

    public static void portal(Entity e, boolean burst) {
        if (!e.worldObj.isRemote || SPRITES[0] == null) return;
        if (!burst) {
            if (!(e instanceof EntityVoidPortal)) return;
            EntityVoidPortal p = (EntityVoidPortal) e;
            if (Math.min(p.getPortalAge(), p.getLifespan()) < 20 || e.worldObj.rand.nextFloat() >= .5F) return;
        }
        for (int i = 0; i < (burst ? 30 : 1); i++) {
            double speed = burst ? .02 : .1;
            add(
                new Portal(
                    e.worldObj,
                    e.boundingBox.minX + e.worldObj.rand.nextDouble() * (e.boundingBox.maxX - e.boundingBox.minX),
                    e.boundingBox.minY + e.worldObj.rand.nextDouble() * (e.boundingBox.maxY - e.boundingBox.minY),
                    e.boundingBox.minZ + e.worldObj.rand.nextDouble() * (e.boundingBox.maxZ - e.boundingBox.minZ),
                    e.worldObj.rand.nextGaussian() * speed,
                    e.worldObj.rand.nextGaussian() * speed,
                    e.worldObj.rand.nextGaussian() * speed));
        }
    }

    public static void carve(EntityPlayer player, Vec3 anchor, boolean start) {
        if (!player.worldObj.isRemote || SPRITES[0] == null) return;
        if (start) add(new Dig(player, anchor));
        else if (player.worldObj.rand.nextFloat() < .2F) add(
            new Portal(
                player.worldObj,
                anchor.xCoord + player.worldObj.rand.nextGaussian() * .1,
                anchor.yCoord + player.worldObj.rand.nextGaussian() * .1,
                anchor.zCoord + player.worldObj.rand.nextGaussian() * .1,
                player.worldObj.rand.nextGaussian() * .1,
                -.1,
                player.worldObj.rand.nextGaussian() * .1));
    }

    private static class Portal extends EntityFX {

        protected float size = .35F, roll, previousRoll;

        Portal(World world, double x, double y, double z, double mx, double my, double mz) {
            super(world, x, y, z);
            motionX = mx;
            motionY = my;
            motionZ = mz;
            particleMaxAge = 10 + rand.nextInt(12);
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
            previousRoll = roll;
            if (particleAge++ >= particleMaxAge) {
                setDead();
                return;
            }
            moveEntity(motionX, motionY, motionZ);
            motionX *= .91 * .8;
            motionY *= .91 * .8;
            motionZ *= .91 * .8;
            roll += .25F;
            particleAlpha = Math.max(0, 1 - particleAge / (float) particleMaxAge);
            size = .35F * particleAlpha;
        }

        @Override
        public void renderParticle(Tessellator t, float partial, float rx, float uy, float rz, float ux, float uz) {
            if (particleIcon == null) return;
            draws++;
            float x = (float) (prevPosX + (posX - prevPosX) * partial - interpPosX),
                y = (float) (prevPosY + (posY - prevPosY) * partial - interpPosY),
                z = (float) (prevPosZ + (posZ - prevPosZ) * partial - interpPosZ);
            double angle = previousRoll + (roll - previousRoll) * partial, c = Math.cos(angle), s = Math.sin(angle);
            t.setColorRGBA_F(1, 1, 1, particleAlpha);
            for (int i = 0; i < 4; i++) {
                int a = i < 2 ? -1 : 1, b = i == 0 || i == 3 ? -1 : 1;
                double right = (a * c - b * s) * size, up = (a * s + b * c) * size;
                t.addVertexWithUV(
                    x + rx * right + ux * up,
                    y + uy * up,
                    z + rz * right + uz * up,
                    a < 0 ? particleIcon.getMaxU() : particleIcon.getMinU(),
                    b < 0 ? particleIcon.getMaxV() : particleIcon.getMinV());
            }
        }
    }

    private static final class Dig extends Portal {

        private final EntityPlayer creator;

        Dig(EntityPlayer player, Vec3 anchor) {
            super(player.worldObj, anchor.xCoord, anchor.yCoord, anchor.zCoord, 0, 0, 0);
            creator = player;
            particleMaxAge = 200;
            size = .1F;
            setParticleIcon(SPRITES[1]);
        }

        @Override
        public int getBrightnessForRender(float partial) {
            return 240;
        }

        @Override
        public void onUpdate() {
            if (creator.isDead || creator.worldObj != worldObj
                || !creator.isUsingItem()
                || !(creator.getItemInUse()
                    .getItem() instanceof ItemDimensionalCarver)) {
                setDead();
                return;
            }
            size = .1F + Math.min(particleAge / 200F, .5F) * .5F;
            particleAge = Math.max(0, Math.min(200, 200 - creator.getItemInUseCount()));
            if (particleAge >= 200) {
                setDead();
                return;
            }
            setParticleIcon(SPRITES[1 + Math.min(9, particleAge * 10 / 200)]);
        }
    }
}

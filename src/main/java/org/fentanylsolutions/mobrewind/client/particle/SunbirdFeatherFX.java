/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Full-bright falling feather, batched through the item texture atlas instead of issuing one draw call per particle.
 */
@SideOnly(Side.CLIENT)
public final class SunbirdFeatherFX extends EntityFX {

    private static final IIcon[] ICONS = new IIcon[2];
    private final float quadSize;
    private float roll = (float) Math.toRadians(270);
    private float prevRoll = roll;

    public static void registerTextureHandler() {
        MinecraftForge.EVENT_BUS.register(new TextureHandler());
    }

    public SunbirdFeatherFX(World world, double x, double y, double z, double motionX, double motionY, double motionZ) {
        super(world, x, y, z, motionX, motionY, motionZ);
        this.motionX = motionX;
        this.motionY = motionY;
        this.motionZ = motionZ;
        quadSize = 0.15F + rand.nextFloat() * 0.2F;
        particleMaxAge = 20 + rand.nextInt(20);
        setSize(0.01F, 0.01F);
        IIcon icon = ICONS[rand.nextInt(ICONS.length)];
        if (icon != null) setParticleIcon(icon);
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        motionX *= 0.8D;
        motionY *= 0.8D;
        motionZ *= 0.8D;
        if (particleAge++ >= particleMaxAge) {
            setDead();
            return;
        }
        prevRoll = roll;
        if (!onGround) roll += Math.sin(particleAge * 0.3F) * 0.5F * (particleAge / (float) particleMaxAge);
        moveEntity(motionX, motionY, motionZ);
        motionY -= 0.02D;
    }

    @Override
    public void renderParticle(net.minecraft.client.renderer.Tessellator tessellator, float partialTick, float rightX,
        float upY, float rightZ, float upX, float upZ) {
        if (particleIcon == null) return;
        float angle = prevRoll + (roll - prevRoll) * partialTick;
        float cosine = (float) Math.cos(angle);
        float sine = (float) Math.sin(angle);
        float rotatedRightX = rightX * cosine - upX * sine;
        float rotatedRightY = -upY * sine;
        float rotatedRightZ = rightZ * cosine - upZ * sine;
        float rotatedUpX = rightX * sine + upX * cosine;
        float rotatedUpY = upY * cosine;
        float rotatedUpZ = rightZ * sine + upZ * cosine;
        float x = (float) (prevPosX + (posX - prevPosX) * partialTick - interpPosX);
        float y = (float) (prevPosY + (posY - prevPosY) * partialTick - interpPosY);
        float z = (float) (prevPosZ + (posZ - prevPosZ) * partialTick - interpPosZ);
        float minU = particleIcon.getMinU();
        float maxU = particleIcon.getMaxU();
        float minV = particleIcon.getMinV();
        float maxV = particleIcon.getMaxV();
        tessellator.setColorRGBA_F(1, 1, 1, particleAlpha);
        vertex(
            tessellator,
            x - rotatedRightX * quadSize - rotatedUpX * quadSize,
            y - rotatedRightY * quadSize - rotatedUpY * quadSize,
            z - rotatedRightZ * quadSize - rotatedUpZ * quadSize,
            maxU,
            maxV);
        vertex(
            tessellator,
            x - rotatedRightX * quadSize + rotatedUpX * quadSize,
            y - rotatedRightY * quadSize + rotatedUpY * quadSize,
            z - rotatedRightZ * quadSize + rotatedUpZ * quadSize,
            maxU,
            minV);
        vertex(
            tessellator,
            x + rotatedRightX * quadSize + rotatedUpX * quadSize,
            y + rotatedRightY * quadSize + rotatedUpY * quadSize,
            z + rotatedRightZ * quadSize + rotatedUpZ * quadSize,
            minU,
            minV);
        vertex(
            tessellator,
            x + rotatedRightX * quadSize - rotatedUpX * quadSize,
            y + rotatedRightY * quadSize - rotatedUpY * quadSize,
            z + rotatedRightZ * quadSize - rotatedUpZ * quadSize,
            minU,
            maxV);
    }

    @Override
    public int getBrightnessForRender(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public int getFXLayer() {
        return 2;
    }

    private static void vertex(net.minecraft.client.renderer.Tessellator tessellator, float x, float y, float z,
        float u, float v) {
        tessellator.addVertexWithUV(x, y, z, u, v);
    }

    /** Public because Forge's generated event invoker is loaded by a separate classloader. */
    public static final class TextureHandler {

        @SubscribeEvent
        public void stitch(TextureStitchEvent.Pre event) {
            if (event.map.getTextureType() != 1) return;
            IIconRegister register = event.map;
            ICONS[0] = register.registerIcon(MobRewind.MODID + ":sunbird_feather_0");
            ICONS[1] = register.registerIcon(MobRewind.MODID + ":sunbird_feather_1");
        }
    }
}

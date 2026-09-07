/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.TextureStitchEvent;

import org.fentanylsolutions.mobrewind.common.effect.ModEffects;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Source shocked heart-style sprite, batched into the item atlas. */
public final class TigerParticles {

    private static IIcon icon;
    private static int qaLastShockEntity = -1;

    public static int getQaLastShockEntity() {
        return qaLastShockEntity;
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre e) {
        if (e.map.getTextureType() == 1) icon = e.map.registerIcon("mobrewind:tiger_shocked");
    }

    @SubscribeEvent
    public void fov(FOVUpdateEvent e) {
        if (e.entity.isPotionActive(ModEffects.FEAR)) e.newfov = 1;
    }

    public static void spawn(Entity e) {
        if (icon != null && e.worldObj.isRemote) {
            Minecraft.getMinecraft().effectRenderer.addEffect(new Shock(e));
            if (org.fentanylsolutions.mobrewind.MobRewind.isDebugMode()) {
                qaLastShockEntity = e.getEntityId();
                org.fentanylsolutions.mobrewind.MobRewind.LOG
                    .info("[TigerParticleQA] shocked entity={}", qaLastShockEntity);
            }
        }
    }

    private static final class Shock extends EntityFX {

        private final float size;

        Shock(Entity e) {
            super(
                e.worldObj,
                e.posX,
                e.posY + (e instanceof EntityLivingBase ? ((EntityLivingBase) e).getEyeHeight() : e.height)
                    + e.height * (.15 + e.worldObj.rand.nextFloat() * .15),
                e.posZ);
            motionX *= .01;
            motionY = motionY * .01 + .1;
            motionZ *= .01;
            particleScale *= 2;
            size = particleScale;
            particleMaxAge = 32;
            noClip = true;
            setParticleIcon(icon);
        }

        public int getFXLayer() {
            return 2;
        }

        public void onUpdate() {
            prevPosX = posX;
            prevPosY = posY;
            prevPosZ = posZ;
            if (particleAge++ >= particleMaxAge) {
                setDead();
                return;
            }
            moveEntity(motionX, motionY, motionZ);
            if (posY == prevPosY) {
                motionX *= 1.1;
                motionZ *= 1.1;
            }
            motionX *= .86;
            motionY *= .86;
            motionZ *= .86;
            if (onGround) {
                motionX *= .7;
                motionZ *= .7;
            }
        }

        public void renderParticle(Tessellator t, float partial, float x, float y, float z, float xx, float zz) {
            particleScale = size * MathHelper.clamp_float((particleAge + partial) / particleMaxAge * 16, 0, 1);
            super.renderParticle(t, partial, x, y, z, xx, zz);
        }
    }
}

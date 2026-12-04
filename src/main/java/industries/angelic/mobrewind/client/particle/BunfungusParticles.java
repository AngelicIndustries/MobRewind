/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.particle;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.common.entity.EntityBunfungus;

/**
 * Alex's Mobs' bunfungus particles: the puffs of a rabbit turning into one, on vanilla's generic sprites, and the
 * fungus bubbles it blows asleep, which rise and pop, batched into the item atlas.
 */
@SideOnly(Side.CLIENT)
public final class BunfungusParticles {

    private static final IIcon[] BUBBLE = new IIcon[6];

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre e) {
        if (e.map.getTextureType() != 1) return;
        BUBBLE[0] = e.map.registerIcon("mobrewind:fungus_bubble");
        for (int i = 1; i < BUBBLE.length; i++)
            BUBBLE[i] = e.map.registerIcon("mobrewind:fungus_bubble_pop_" + (i - 1));
    }

    /** A turning bunfungus puffs three times a tick; a sleeping one now and then blows a bubble or a puff. */
    public static void spawn(EntityBunfungus b) {
        if (!b.worldObj.isRemote) return;
        Random r = b.worldObj.rand;
        if (b.isRabbitForm()) {
            float scale = (EntityBunfungus.MAX_TRANSFORM_TIME - b.transformsIn())
                / (float) EntityBunfungus.MAX_TRANSFORM_TIME
                * .5F + .15F;
            for (int i = 0; i < 3; i++) add(
                new Transformation(
                    b.worldObj,
                    b.posX + b.width * (2 * r.nextDouble() - 1) * scale,
                    b.posY + b.height * r.nextDouble() * scale,
                    b.posZ + b.width * (2 * r.nextDouble() - 1) * scale,
                    r.nextGaussian() * .02,
                    r.nextGaussian() * .02,
                    r.nextGaussian() * .02));
        }
        if (b.isSleeping() && r.nextFloat() < .3F) {
            float radius = b.width * (.7F + r.nextFloat() * .1F), angle = (float) Math.toRadians(b.renderYawOffset);
            double x = b.posX + radius * MathHelper.sin((float) Math.PI + angle) + r.nextFloat() * .5F - .25F,
                y = b.posY + r.nextFloat() * .1F,
                z = b.posZ + radius * MathHelper.cos(angle) + r.nextFloat() * .5F - .25F, my = r.nextGaussian() * .02;
            if (r.nextFloat() < .3F) add(new Transformation(b.worldObj, x, y, z, 0, my, 0));
            else if (BUBBLE[0] != null) add(new Bubble(b.worldObj, x, y, z, my));
        }
    }

    private static void add(EntityFX fx) {
        Minecraft.getMinecraft().effectRenderer.addEffect(fx);
    }

    /** Alex's Mobs' {@code ParticleBunfungusTransformation}: a puff that drifts, grows in fast and shrinks away. */
    private static final class Transformation extends EntityFX {

        private final float size;

        Transformation(World world, double x, double y, double z, double mx, double my, double mz) {
            super(world, x, y, z, 0, 0, 0);
            motionX = motionX * .1 + mx;
            motionY = motionY * .1 + my;
            motionZ = motionZ * .1 + mz;
            particleMaxAge = (int) Math.max(8 / (Math.random() * .8 + .3) * 2.5, 1);
            noClip = true;
            float shade = (float) (Math.random() * .3 + .7);
            particleRed = particleGreen = particleBlue = shade;
            size = particleScale;
            setParticleTextureIndex(7);
        }

        @Override
        public void renderParticle(Tessellator t, float partial, float x, float y, float z, float xx, float zz) {
            particleScale = size * MathHelper.clamp_float((particleAge + partial) / particleMaxAge * 32, 0, 1);
            super.renderParticle(t, partial, x, y, z, xx, zz);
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
            setParticleTextureIndex(7 - particleAge * 8 / particleMaxAge);
            moveEntity(motionX, motionY, motionZ);
            motionX *= .96;
            motionY *= .96;
            motionZ *= .96;
        }
    }

    /** Alex's Mobs' {@code ParticleFungusBubble}: rises for half its life, then pops. */
    private static final class Bubble extends EntityFX {

        Bubble(World world, double x, double y, double z, double my) {
            super(world, x, y, z);
            motionX = 0;
            motionY = my + .04;
            motionZ = 0;
            particleScale *= .5F + rand.nextFloat() * .5F;
            particleMaxAge = 15 + rand.nextInt(20);
            particleGravity = -.1F;
            setParticleIcon(BUBBLE[0]);
        }

        @Override
        public int getFXLayer() {
            return 2;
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
            int half = particleMaxAge / 2, step = Math.max(1, half / 6);
            int frame = particleAge < half ? 0 : Math.min(BUBBLE.length - 1, 1 + (particleAge - half) / step);
            setParticleIcon(BUBBLE[frame]);
            if (frame > 0) motionY = 0;
            else motionY -= .04 * particleGravity;
            moveEntity(motionX, motionY, motionZ);
            motionX *= .91;
            motionY *= .91;
            motionZ *= .91;
        }
    }
}

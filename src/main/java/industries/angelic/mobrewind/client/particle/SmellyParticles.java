/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Alex's Mobs' green stench puffs off a maned wolf or skunk spray, its eight frames batched into the item atlas. */
@SideOnly(Side.CLIENT)
public final class SmellyParticles {

    private static final IIcon[] FRAMES = new IIcon[8];

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre e) {
        if (e.map.getTextureType() == 1)
            for (int i = 0; i < FRAMES.length; i++) FRAMES[i] = e.map.registerIcon("mobrewind:smelly_" + i);
    }

    /** One puff about the entity's middle, drifting up. */
    public static void spawn(Entity e) {
        if (FRAMES[0] == null || !e.worldObj.isRemote) return;
        java.util.Random r = e.worldObj.rand;
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new Smelly(
                e.worldObj,
                e.posX + e.width * (2 * r.nextDouble() - 1) * .7,
                e.boundingBox.minY + e.height * .6,
                e.posZ + e.width * (2 * r.nextDouble() - 1) * .7,
                r.nextGaussian() * .02,
                .05 + r.nextGaussian() * .02,
                r.nextGaussian() * .02));
    }

    /** One puff at a point, moving off with the given motion. */
    public static void spawnAt(World world, double x, double y, double z, double motionX, double motionY,
        double motionZ) {
        if (FRAMES[0] == null || !world.isRemote) return;
        Minecraft.getMinecraft().effectRenderer.addEffect(new Smelly(world, x, y, z, motionX, motionY, motionZ));
    }

    private static final class Smelly extends EntityFX {

        Smelly(World world, double x, double y, double z, double mx, double my, double mz) {
            super(world, x, y, z);
            motionX = mx;
            motionY = my;
            motionZ = mz;
            particleScale *= .7F + rand.nextFloat() * .6F;
            particleMaxAge = 15 + rand.nextInt(15);
            particleGravity = -.1F;
            setParticleIcon(FRAMES[0]);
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
            setParticleIcon(FRAMES[Math.min(FRAMES.length - 1, particleAge * FRAMES.length / particleMaxAge)]);
            if (particleAge > particleMaxAge / 2)
                particleAlpha = 1 - (particleAge - particleMaxAge / 2) / (float) particleMaxAge;
            motionY -= .04 * particleGravity;
            moveEntity(motionX, motionY, motionZ);
            motionX = motionX * .91 + (rand.nextFloat() - rand.nextFloat()) * .05;
            motionY = motionY * .91 + (rand.nextFloat() - rand.nextFloat()) * .05;
            motionZ = motionZ * .91 + (rand.nextFloat() - rand.nextFloat()) * .05;
            if (onGround) {
                motionX *= .7;
                motionZ *= .7;
            }
        }
    }
}

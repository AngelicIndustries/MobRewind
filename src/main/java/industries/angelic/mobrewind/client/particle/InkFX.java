/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.world.World;

/** A puff of squid ink: modern's {@code SQUID_INK}, which 1.7.10 lacks, on the vanilla smoke sprites. */
public final class InkFX extends EntityFX {

    public InkFX(World world, double x, double y, double z, double mx, double my, double mz) {
        super(world, x, y, z);
        float shade = rand.nextFloat() * .06F;
        particleRed = shade;
        particleGreen = shade;
        particleBlue = shade + .02F;
        motionX = mx;
        motionY = my;
        motionZ = mz;
        particleScale = 2 + rand.nextFloat() * 2;
        particleMaxAge = 30 + rand.nextInt(20);
        noClip = false;
        setParticleTextureIndex(7);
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
        motionX *= .9;
        motionY *= .9;
        motionZ *= .9;
    }
}

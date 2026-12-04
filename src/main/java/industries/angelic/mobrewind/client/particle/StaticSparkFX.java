/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.world.World;

/**
 * Alex's Mobs' static spark: a fullbright speck of static that shrinks through the generic sprites as it drifts and
 * slows. Without modern's static shader it flickers grey to white instead.
 */
public final class StaticSparkFX extends EntityFX {

    private int textureIndex;
    private final int decrement;

    public StaticSparkFX(World world, double x, double y, double z, double mx, double my, double mz) {
        super(world, x, y, z);
        motionX = mx;
        motionY = my;
        motionZ = mz;
        particleGravity = 0;
        particleMaxAge = 10 + rand.nextInt(15);
        textureIndex = rand.nextInt(8);
        decrement = textureIndex > 0 ? particleMaxAge / textureIndex : particleMaxAge;
        particleScale = (rand.nextFloat() * .2F + .2F) * 10;
        noClip = true;
        flicker();
        setParticleTextureIndex(textureIndex);
    }

    private void flicker() {
        float shade = .5F + rand.nextFloat() * .5F;
        particleRed = particleGreen = particleBlue = shade;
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
        motionX *= .97;
        motionY *= .97;
        motionZ *= .97;
        if (textureIndex > 0 && decrement > 0 && particleAge % decrement == 0) textureIndex--;
        setParticleTextureIndex(textureIndex);
        if (particleScale > 2) particleScale -= .15F;
        flicker();
    }

    @Override
    public int getBrightnessForRender(float partial) {
        return 0xF000F0;
    }

    @Override
    public float getBrightness(float partial) {
        return 1;
    }
}

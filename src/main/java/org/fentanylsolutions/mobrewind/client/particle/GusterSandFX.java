/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Batched native particle sheet; double-precision orbit center avoids distant-world jitter. */
public final class GusterSandFX extends EntityFX {

    private static final int[][] COLORS = { { 0xF3C389, 0xEFB578, 0xF8D49A, 0xFFE6AD },
        { 0xD57136, 0xC66127, 0xBC5A21, 0xB2541B }, { 0x534238, 0x4E3D33, 0x3D2E25, 0x49372C } };
    private final boolean spin;
    private final double targetX, targetY, targetZ;

    public GusterSandFX(World world, boolean spin, int variant, double x, double y, double z, double mx, double my,
        double mz) {
        super(world, x, y, z);
        this.spin = spin;
        targetX = mx;
        targetY = my;
        targetZ = mz;
        int color = COLORS[MathHelper.clamp_int(variant, 0, 2)][rand.nextInt(4)];
        particleRed = (color >> 16 & 255) / 255F;
        particleGreen = (color >> 8 & 255) / 255F;
        particleBlue = (color & 255) / 255F;
        motionX = spin ? 0 : (float) mx;
        motionY = spin ? 0 : (float) my;
        motionZ = spin ? 0 : (float) mz;
        // Modern quadSize is .1 * (random * .5 + .5); legacy scale is measured in .1 units.
        particleScale = (rand.nextFloat() * .5F + .5F) * ((spin ? .4F : .6F) + rand.nextFloat() * 1.4F);
        particleMaxAge = (spin ? 15 : 10) + rand.nextInt(15);
        setParticleTextureIndex(rand.nextInt(8));
        setSize(.2F, .2F);
        noClip = spin;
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
        if (!spin) motionY -= .02;
        moveEntity(motionX, motionY, motionZ);
        motionX *= .98F;
        motionY *= .98F;
        motionZ *= .98F;
        if (onGround) {
            motionX *= .7F;
            motionZ *= .7F;
        }
        if (spin) {
            float angle = particleAge * 2;
            motionX += (targetX + 2 * MathHelper.sin((float) Math.PI + angle) - posX) * .02F;
            motionY += (targetY - posY) * .02F;
            motionZ += (targetZ + 2 * MathHelper.cos(angle) - posZ) * .02F;
        } else motionY -= .024;
    }
}

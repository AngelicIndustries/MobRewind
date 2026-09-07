/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.world.World;

/** Native batched particle sheet; source palette and lifetime without a per-particle texture bind. */
public final class HemolymphFX extends EntityFX {

    public HemolymphFX(World world, double x, double y, double z, double mx, double my, double mz) {
        super(world, x, y, z);
        int color = rand.nextBoolean() ? 0x70FFF8 : 0x3BFFD0; // Upstream nextInt(length-1) excludes the third color.
        particleRed = (color >> 16 & 255) / 255F;
        particleGreen = (color >> 8 & 255) / 255F;
        particleBlue = (color & 255) / 255F;
        motionX = (float) mx;
        motionY = (float) my;
        motionZ = (float) mz;
        particleScale = (rand.nextFloat() * .5F + .5F) * (.6F + rand.nextFloat() * 1.4F);
        particleMaxAge = 10 + rand.nextInt(15);
        particleGravity = .5F;
        setParticleTextureIndex(rand.nextInt(8));
        setSize(.2F, .2F);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        motionY -= .024;
    }
}

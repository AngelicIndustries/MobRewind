/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Small golden falling drop used while a Hummingbird drinks from a feeder. */
@SideOnly(Side.CLIENT)
public final class HummingbirdNectarFX extends EntityFX {

    public HummingbirdNectarFX(World world, double x, double y, double z, double motionX, double motionY,
        double motionZ) {
        super(world, x, y, z, motionX, motionY, motionZ);
        this.motionX = motionX;
        this.motionY = motionY;
        this.motionZ = motionZ;
        particleRed = 1;
        particleGreen = 0.78F;
        particleBlue = 0.12F;
        particleScale *= 0.55F;
        particleGravity = 0.04F;
        particleMaxAge = 18 + rand.nextInt(12);
        noClip = true;
        setParticleTextureIndex(113);
        setSize(0.01F, 0.01F);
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
        motionY -= particleGravity;
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.98D;
        motionY *= 0.98D;
        motionZ *= 0.98D;
    }
}

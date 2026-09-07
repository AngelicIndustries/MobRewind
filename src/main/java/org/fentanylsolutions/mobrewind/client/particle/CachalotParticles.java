/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityRainFX;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale;

/** Native rain sprite batch with the original whale splash velocity, gravity, lifetime and spread. */
public final class CachalotParticles {

    public static void spout(EntityCachalotWhale whale) {
        if (!whale.worldObj.isRemote || !whale.isEntityAlive()) return;
        for (int i = 0; i < 5 + whale.getRNG()
            .nextInt(4); i++)
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new Splash(
                    whale.worldObj,
                    whale.headPart.posX + (whale.getRNG()
                        .nextDouble() - .5) * 1.5,
                    whale.headPart.posY + whale.headPart.height,
                    whale.headPart.posZ + (whale.getRNG()
                        .nextDouble() - .5) * 1.5));
    }

    private static final class Splash extends EntityRainFX {

        Splash(World w, double x, double y, double z) {
            super(w, x, y, z);
            particleGravity = .04F;
            motionY = 1;
            particleMaxAge = (int) (16 / (rand.nextDouble() * .4 + .1));
            particleScale = .4F * (rand.nextFloat() * .5F + .5F);
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            if (motionY < 0) {
                if (Math.abs(motionX) < .23) motionX *= 1.2;
                if (Math.abs(motionZ) < .23) motionZ *= 1.2;
            }
        }
    }

    private CachalotParticles() {}
}

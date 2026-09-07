/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.Item;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.api.emu.EmuActionEvent;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class EntityEmuEgg extends EntityThrowable {

    private boolean impacting;

    public EntityEmuEgg(World w) {
        super(w);
        setSize(.5F, .5F);
        isImmuneToFire = true;
    }

    public EntityEmuEgg(World w, EntityLivingBase owner) {
        super(w, owner);
        setSize(.5F, .5F);
        isImmuneToFire = true;
        setPosition(owner.posX, owner.posY + owner.getEyeHeight() - .1, owner.posZ);
        double yaw = Math.toRadians(owner.rotationYaw), pitch = Math.toRadians(owner.rotationPitch);
        setThrowableHeading(
            -Math.sin(yaw) * Math.cos(pitch),
            -Math.sin(pitch),
            Math.cos(yaw) * Math.cos(pitch),
            1.5F,
            1);
        motionX += owner.motionX;
        motionZ += owner.motionZ;
        if (!owner.onGround) motionY += owner.motionY;
    }

    @Override
    public void setThrowableHeading(double x, double y, double z, float speed, float spread) {
        double length = Math.sqrt(x * x + y * y + z * z);
        if (length < 1E-8) return;
        motionX = (x / length + (rand.nextDouble() - rand.nextDouble()) * .0172275 * spread) * speed;
        motionY = (y / length + (rand.nextDouble() - rand.nextDouble()) * .0172275 * spread) * speed;
        motionZ = (z / length + (rand.nextDouble() - rand.nextDouble()) * .0172275 * spread) * speed;
        rotationYaw = prevRotationYaw = (float) Math.toDegrees(Math.atan2(motionX, motionZ));
        rotationPitch = prevRotationPitch = (float) Math
            .toDegrees(Math.atan2(motionY, Math.sqrt(motionX * motionX + motionZ * motionZ)));
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote || isDead || impacting) return;
        impacting = true;
        try {
            int count = rand.nextInt(8) == 0 ? (rand.nextInt(32) == 0 ? 4 : 1) : 0;
            for (int i = 0; i < count; i++) {
                EntityEmu baby = new EntityEmu(worldObj);
                baby.setVariant(rand.nextInt(50) == 0 ? 2 : rand.nextInt(3) == 0 ? 1 : 0);
                baby.setGrowingAge(-24000);
                baby.setLocationAndAngles(posX, posY, posZ, rotationYaw, 0);
                // Try the impact point then a small upward correction, never clip births into a wall/ceiling.
                boolean clear = false;
                for (int up = 0; up < 3; up++) {
                    baby.setPosition(posX, posY + up * .5, posZ);
                    if (EntityEmu.loaded(worldObj, baby.boundingBox)
                        && worldObj.getCollidingBoundingBoxes(baby, baby.boundingBox)
                            .isEmpty()) {
                        clear = true;
                        break;
                    }
                }
                if (clear && !MinecraftForge.EVENT_BUS.post(new EmuActionEvent(EmuActionEvent.Kind.HATCH, this, baby))
                    && !isDead
                    && !baby.isDead
                    && EntityEmu.loaded(worldObj, baby.boundingBox)
                    && worldObj.getCollidingBoundingBoxes(baby, baby.boundingBox)
                        .isEmpty())
                    worldObj.spawnEntityInWorld(baby);
            }
            worldObj.setEntityState(this, (byte) 3);
            setDead();
        } finally {
            impacting = false;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte status) {
        if (status == 3) for (int i = 0; i < 8; i++) worldObj.spawnParticle(
            "iconcrack_" + Item.getIdFromItem(ModItems.EMU_EGG),
            posX,
            posY,
            posZ,
            (rand.nextFloat() - .5) * .08,
            (rand.nextFloat() - .5) * .08,
            (rand.nextFloat() - .5) * .08);
        else super.handleHealthUpdate(status);
    }
}

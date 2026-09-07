/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale;

/** No look-controller, recoil, head-packet or displacement-derived competing body rotation. */
public final class CachalotMoveHelper extends EntityMoveHelper {

    private final EntityCachalotWhale whale;
    private double x, y, z, speed;
    private boolean moving, facing;

    public CachalotMoveHelper(EntityCachalotWhale whale) {
        super(whale);
        this.whale = whale;
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || !Double.isFinite(speed)) {
            stop();
            return;
        }
        this.x = x;
        this.y = y;
        this.z = z;
        this.speed = speed;
        moving = speed > 0;
        facing = moving;
    }

    public void face(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
        speed = 0;
        moving = false;
        facing = true;
    }

    public void stop() {
        moving = facing = false;
        speed = 0;
        whale.setMoveForward(0);
        whale.setAIMoveSpeed(0);
    }

    @Override
    public boolean isUpdating() {
        return moving;
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    public String debugState() {
        return "moving=" + moving + " facing=" + facing + " target=" + x + "," + y + "," + z + " speed=" + speed;
    }

    @Override
    public void onUpdateMoveHelper() {
        whale.setAIMoveSpeed(0);
        whale.setMoveForward(0);
        if (whale.isNoAI() || whale.isBeached()
            || whale.isSleeping()
            || whale.getSpoutTimer() > 0
            || !whale.isInWater()) {
            stop();
            return;
        }
        if (!facing) {
            whale.rotationPitch = turn(whale.rotationPitch, 0, 3);
            return;
        }
        double dx = x - whale.posX, dy = y - whale.posY, dz = z - whale.posZ,
            length = Math.sqrt(dx * dx + dy * dy + dz * dz), horizontal = Math.sqrt(dx * dx + dz * dz);
        if (length < .35) {
            stop();
            return;
        }
        float wantedYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        if (horizontal > .15) whale.rotationYaw = turn(whale.rotationYaw, wantedYaw, whale.isCharging() ? 2 : 6);
        float wantedPitch = MathHelper.clamp_float((float) -Math.toDegrees(Math.atan2(dy, horizontal)), -45, 45);
        whale.rotationPitch = turn(
            whale.rotationPitch,
            whale.isGrabbing() ? 0 : wantedPitch,
            whale.isCharging() ? 2 : 5);
        whale.rotationYawHead = whale.renderYawOffset = whale.rotationYaw;
        if (!moving) return;
        double alignment = Math.cos(Math.toRadians(MathHelper.wrapAngleTo180_float(wantedYaw - whale.rotationYaw)));
        if (horizontal > .2 && alignment < .5) return;
        float movement = (float) (speed * 3
            * whale.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getAttributeValue());
        float pitch = (float) Math.toRadians(whale.rotationPitch);
        whale.setAIMoveSpeed(movement * .02F);
        whale.setMoveForward(MathHelper.cos(pitch));
        if (whale.isCharging()) {
            whale.motionX = dx / length * .5 + whale.motionX * .8;
            whale.motionY = dy / length * .5 + whale.motionY * .8;
            whale.motionZ = dz / length * .5 + whale.motionZ * .8;
            double magnitude = Math
                .sqrt(whale.motionX * whale.motionX + whale.motionY * whale.motionY + whale.motionZ * whale.motionZ);
            if (magnitude > 1.8) {
                whale.motionX *= 1.8 / magnitude;
                whale.motionY *= 1.8 / magnitude;
                whale.motionZ *= 1.8 / magnitude;
            }
        } else whale.motionY = MathHelper.clamp_double(whale.motionY + dy / length * movement * .02, -.35, .35);
    }

    private static float turn(float current, float target, float step) {
        return current + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(target - current), -step, step);
    }
}

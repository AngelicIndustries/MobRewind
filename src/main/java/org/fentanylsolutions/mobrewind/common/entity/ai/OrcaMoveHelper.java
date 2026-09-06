/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityOrca;

/** Direct three-dimensional swim controller corresponding to the source Orca move controller. */
public final class OrcaMoveHelper extends EntityMoveHelper {

    private final EntityOrca orca;
    private double targetX;
    private double targetY;
    private double targetZ;
    private double speed;
    private boolean updating;
    private String intentSource = "none";

    public OrcaMoveHelper(EntityOrca orca) {
        super(orca);
        this.orca = orca;
    }

    @Override
    public boolean isUpdating() {
        return updating;
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        setMoveTo(x, y, z, speed, "external");
    }

    public void setMoveTo(double x, double y, double z, double speed, String source) {
        targetX = x;
        targetY = y;
        targetZ = z;
        this.speed = speed;
        updating = true;
        intentSource = source;
    }

    public void stop() {
        updating = false;
        orca.setAIMoveSpeed(0);
        orca.setMoveForward(0);
    }

    public double getTargetX() {
        return targetX;
    }

    public double getTargetY() {
        return targetY;
    }

    public double getTargetZ() {
        return targetZ;
    }

    public String getIntentSource() {
        return intentSource;
    }

    @Override
    public void onUpdateMoveHelper() {
        orca.setMoveForward(0);
        if (!orca.isInWater() || orca.isShoreReturnActive()) {
            if (updating && orca.isTraceOrca() && orca.ticksExisted <= 1200) orca.trace(
                "DRY_MOVE_TARGET_CANCELLED",
                "target=(" + targetX
                    + ","
                    + targetY
                    + ","
                    + targetZ
                    + ") yaw="
                    + orca.rotationYaw
                    + " inWater="
                    + orca.isInWater()
                    + " shoreReturn="
                    + orca.isShoreReturnActive());
            // Swim, combat, and boat goals can remain active for a selector tick after the Orca leaves water, and
            // some of them refresh their move target continuously. Letting that target steer on land makes it turn
            // toward the old swim destination every airborne tick while the shore controller turns toward water on
            // each landing. That creates real server-side yaw reversals independently of the client-only head-packet
            // interpolation bug documented in EntityOrca. Dry travel yaw belongs exclusively to the shore controller.
            stop();
            return;
        }
        orca.motionY += 0.005D;
        if (!updating) {
            orca.setAIMoveSpeed(0);
            return;
        }
        double dx = targetX - orca.posX;
        double dy = targetY - orca.posY;
        double dz = targetZ - orca.posZ;
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        if (distanceSquared < 2.5000003E-7D) {
            updating = false;
            orca.setAIMoveSpeed(0);
            return;
        }

        float targetYaw = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90;
        orca.rotationYaw = limitAngle(orca.rotationYaw, targetYaw, 10);
        orca.renderYawOffset = orca.rotationYaw;
        orca.rotationYawHead = orca.rotationYaw;
        float movement = (float) (speed * orca.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue());
        float targetPitch = (float) -(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180 / Math.PI);
        targetPitch = MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(targetPitch), -85, 85);
        orca.rotationPitch = limitAngle(orca.rotationPitch, targetPitch, 5);
        float pitchRadians = orca.rotationPitch * (float) Math.PI / 180;
        orca.setAIMoveSpeed(movement * 0.02F);
        orca.setMoveForward(MathHelper.cos(pitchRadians));
        orca.motionY += -MathHelper.sin(pitchRadians) * movement * 0.02F;
    }

    static float limitAngle(float current, float target, float maximum) {
        float difference = MathHelper.wrapAngleTo180_float(target - current);
        if (difference > maximum) difference = maximum;
        if (difference < -maximum) difference = -maximum;
        return current + difference;
    }
}

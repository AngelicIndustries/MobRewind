/*
 * Derived from Minecraft, Copyright (c) Mojang AB.
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityLookHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityOrca;

/** Legacy equivalent of the modern smooth-swimming look controller used by Orcas. */
public final class OrcaLookHelper extends EntityLookHelper {

    private final EntityOrca orca;
    private final OrcaMoveHelper moveHelper;
    private double wantedX;
    private double wantedY;
    private double wantedZ;
    private float yawSpeed;
    private float pitchSpeed;
    private int lookAtCooldown;

    public OrcaLookHelper(EntityOrca orca, OrcaMoveHelper moveHelper) {
        super(orca);
        this.orca = orca;
        this.moveHelper = moveHelper;
    }

    @Override
    public void setLookPositionWithEntity(Entity target, float deltaYaw, float deltaPitch) {
        wantedX = target.posX;
        wantedY = target instanceof EntityLivingBase ? target.posY + target.getEyeHeight()
            : (target.boundingBox.minY + target.boundingBox.maxY) * 0.5D;
        wantedZ = target.posZ;
        yawSpeed = deltaYaw;
        pitchSpeed = deltaPitch;
        lookAtCooldown = 2;
    }

    @Override
    public void setLookPosition(double x, double y, double z, float deltaYaw, float deltaPitch) {
        wantedX = x;
        wantedY = y;
        wantedZ = z;
        yawSpeed = deltaYaw;
        pitchSpeed = deltaPitch;
        lookAtCooldown = 2;
    }

    @Override
    public void onUpdateLook() {
        if (lookAtCooldown > 0) {
            --lookAtCooldown;
            double dx = wantedX - orca.posX;
            double dy = wantedY - (orca.posY + orca.getEyeHeight());
            double dz = wantedZ - orca.posZ;
            double horizontal = MathHelper.sqrt_double(dx * dx + dz * dz);
            float wantedYaw = (float) (Math.atan2(dz, dx) * 180D / Math.PI) - 90;
            float wantedPitch = (float) -(Math.atan2(dy, horizontal) * 180D / Math.PI) + 10;
            orca.rotationYawHead = OrcaMoveHelper.limitAngle(orca.rotationYawHead, wantedYaw, yawSpeed);
            orca.rotationPitch = OrcaMoveHelper.limitAngle(orca.rotationPitch, wantedPitch, pitchSpeed);
        } else {
            if (!moveHelper.isUpdating()) orca.rotationPitch = OrcaMoveHelper.limitAngle(orca.rotationPitch, 0, 5);
            orca.rotationYawHead = OrcaMoveHelper.limitAngle(orca.rotationYawHead, orca.renderYawOffset, 10);
        }

        float headBodyDifference = MathHelper.wrapAngleTo180_float(orca.rotationYawHead - orca.renderYawOffset);
        if (headBodyDifference < -10) orca.renderYawOffset -= 4;
        else if (headBodyDifference > 10) orca.renderYawOffset += 4;
    }
}

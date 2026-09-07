package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage;

/** One intent-based yaw owner for walking and pulsed flight, including collision/knockback recovery. */
public final class EnderiophageMoveHelper extends EntityMoveHelper {

    private final EntityEnderiophage phage;
    private double x, y, z, speed;
    private boolean moving;

    public EnderiophageMoveHelper(EntityEnderiophage p) {
        super(p);
        phage = p;
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        if (!Double.isFinite(x + y + z + speed)) {
            stop();
            return;
        }
        this.x = x;
        this.y = y;
        this.z = z;
        this.speed = speed;
        moving = speed > 0;
    }

    @Override
    public boolean isUpdating() {
        return moving;
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    public void stop() {
        moving = false;
        phage.setMoveForward(0);
        phage.setAIMoveSpeed(0);
    }

    @Override
    public void onUpdateMoveHelper() {
        phage.setMoveForward(0);
        phage.moveStrafing = 0;
        phage.setAIMoveSpeed(0);
        if (!moving || phage.isNoAI() || phage.isAttached()) {
            stop();
            return;
        }
        double dx = x - phage.posX, dy = y - phage.posY, dz = z - phage.posZ, h = dx * dx + dz * dz, d = h + dy * dy;
        if (phage.isFlying() ? d < .16 : h < .04 && Math.abs(dy) < .6) {
            stop();
            phage.motionX *= .5;
            phage.motionZ *= .5;
            if (phage.isFlying()) phage.motionY *= .5;
            return;
        }
        float delta = 0;
        if (h > .01) {
            float wanted = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            delta = MathHelper.wrapAngleTo180_float(wanted - phage.rotationYaw);
            phage.rotationYaw += MathHelper.clamp_float(delta, -15, 15);
        }
        phage.rotationYawHead = phage.renderYawOffset = phage.rotationYaw;
        if (phage.isFlying()) {
            double acceleration = .05 * speed, length = Math.sqrt(d);
            // Turning first prevents short backward lunges when an impact points velocity away from the target.
            if (Math.abs(delta) > 75) {
                phage.motionX *= .7;
                phage.motionZ *= .7;
            } else {
                phage.motionX += dx / length * acceleration;
                phage.motionZ += dz / length * acceleration;
            }
            phage.motionY += dy / length * acceleration;
        } else {
            if (Math.abs(delta) > 75) {
                phage.motionX *= .7;
                phage.motionZ *= .7;
                return;
            }
            phage.setAIMoveSpeed(
                (float) (speed * phage.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue() * Math.min(1, Math.sqrt(h) * 2)));
            if (dy > phage.stepHeight && h < Math.max(1, phage.width)) phage.getJumpHelper()
                .setJumping();
        }
    }
}

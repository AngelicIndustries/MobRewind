package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle;

/** One intent-based yaw owner for walking and flight, including collision/knockback recovery. */
public final class BaldEagleMoveHelper extends EntityMoveHelper {

    private final EntityBaldEagle eagle;
    private double x, y, z, speed;
    private boolean moving;

    public BaldEagleMoveHelper(EntityBaldEagle p) {
        super(p);
        eagle = p;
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
        eagle.setMoveForward(0);
        eagle.setAIMoveSpeed(0);
    }

    @Override
    public void onUpdateMoveHelper() {
        eagle.setMoveForward(0);
        eagle.moveStrafing = 0;
        eagle.setAIMoveSpeed(0);
        if (!moving || !eagle.mayMove()) {
            stop();
            return;
        }
        double dx = x - eagle.posX, dy = y - eagle.posY, dz = z - eagle.posZ, h = dx * dx + dz * dz, d = h + dy * dy;
        if (eagle.isFlying() ? d < .16 : h < .04 && Math.abs(dy) < .6) {
            stop();
            eagle.motionX *= .5;
            eagle.motionZ *= .5;
            if (eagle.isFlying()) eagle.motionY *= .5;
            return;
        }
        float delta = 0;
        if (h > .01) {
            float wanted = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            delta = MathHelper.wrapAngleTo180_float(wanted - eagle.rotationYaw);
            eagle.rotationYaw += MathHelper.clamp_float(delta, -15, 15);
        }
        eagle.rotationYawHead = eagle.renderYawOffset = eagle.rotationYaw;
        if (eagle.isFlying()) {
            double acceleration = .05 * speed, length = Math.sqrt(d);
            // Turning first prevents short backward lunges when an impact points velocity away from the target.
            if (Math.abs(delta) > 75) {
                eagle.motionX *= .7;
                eagle.motionZ *= .7;
            } else {
                eagle.motionX += dx / length * acceleration;
                eagle.motionZ += dz / length * acceleration;
            }
            eagle.motionY += dy / length * acceleration;
        } else {
            if (Math.abs(delta) > 75) {
                eagle.motionX *= .7;
                eagle.motionZ *= .7;
                return;
            }
            eagle.setAIMoveSpeed(
                (float) (speed * eagle.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue() * Math.min(1, Math.sqrt(h) * 2)));
            if (dy > eagle.stepHeight && h < Math.max(1, eagle.width)) eagle.getJumpHelper()
                .setJumping();
        }
    }
}

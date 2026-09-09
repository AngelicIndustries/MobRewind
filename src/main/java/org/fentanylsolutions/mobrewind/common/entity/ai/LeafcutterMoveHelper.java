package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityLeafcutterAnt;

/** Intent owns yaw; wall travel reads the same target and never steers from knockback or packet velocity. */
public final class LeafcutterMoveHelper extends EntityMoveHelper {

    private final EntityLeafcutterAnt ant;
    private double x, y, z, speed;
    private boolean moving, facing;
    private double vertical;

    public LeafcutterMoveHelper(EntityLeafcutterAnt ant) {
        super(ant);
        this.ant = ant;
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
        moving = false;
        facing = true;
        vertical = 0;
        speed = 0;
    }

    public void stop() {
        moving = facing = false;
        vertical = 0;
        ant.setMoveForward(0);
        ant.setAIMoveSpeed(0);
    }

    @Override
    public boolean isUpdating() {
        return moving;
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    public double verticalIntent() {
        return vertical;
    }

    /** Finish at the target feet height, including the last fraction of a block at a wall's lip. */
    public static double climbingStep(double remaining) {
        return Double.isFinite(remaining) ? Math.max(-.14, Math.min(.14, remaining)) : 0;
    }

    public double climbingMotion() {
        return moving ? climbingStep(y - ant.posY) : 0;
    }

    public boolean awayFrom(net.minecraftforge.common.util.ForgeDirection face) {
        if (!moving || face == net.minecraftforge.common.util.ForgeDirection.DOWN) return false;
        return (x - ant.posX) * face.offsetX + (y - ant.posY) * face.offsetY + (z - ant.posZ) * face.offsetZ < -.3;
    }

    @Override
    public void onUpdateMoveHelper() {
        ant.setMoveForward(0);
        ant.moveStrafing = 0;
        ant.setAIMoveSpeed(0);
        vertical = 0;
        if (!facing || ant.isNoAI()) {
            stop();
            return;
        }
        double dx = x - ant.posX, dy = y - ant.posY, dz = z - ant.posZ, horizontal = dx * dx + dz * dz;
        vertical = moving ? Math.signum(climbingStep(dy)) : 0;
        if (horizontal < .04 && Math.abs(dy) < (ant.isQueen() ? .35 : 1.0E-7)) {
            stop();
            ant.motionX *= .5;
            ant.motionZ *= .5;
            return;
        }
        float delta = 0;
        if (horizontal > .01) {
            float desired = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            delta = MathHelper.wrapAngleTo180_float(desired - ant.rotationYaw);
            ant.rotationYaw += MathHelper.clamp_float(delta, -15, 15);
        }
        ant.rotationYawHead = ant.renderYawOffset = ant.rotationYaw;
        if (!moving) return;
        if (Math.abs(delta) > 75) {
            ant.motionX *= .7;
            ant.motionZ *= .7;
            return;
        }
        float amount = (float) (speed * ant.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue());
        ant.setAIMoveSpeed(amount * (float) Math.min(1, Math.sqrt(horizontal) * 2));
        if (ant.isQueen() && dy > ant.stepHeight && horizontal < Math.max(1, ant.width)) ant.getJumpHelper()
            .setJumping();
    }
}

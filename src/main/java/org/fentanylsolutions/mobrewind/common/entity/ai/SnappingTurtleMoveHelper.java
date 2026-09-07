package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle;

/** Ground-style input also underwater; one destination-yaw writer and a cached helper. */
public final class SnappingTurtleMoveHelper extends EntityMoveHelper {

    private final EntityAlligatorSnappingTurtle turtle;
    private final ModernGroundMoveHelper ground;

    public SnappingTurtleMoveHelper(EntityAlligatorSnappingTurtle turtle) {
        super(turtle);
        this.turtle = turtle;
        ground = new ModernGroundMoveHelper(turtle);
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        ground.setMoveTo(x, y, z, speed);
    }

    @Override
    public boolean isUpdating() {
        return ground.isUpdating();
    }

    @Override
    public double getSpeed() {
        return ground.getSpeed();
    }

    public void stop() {
        ground.stop();
    }

    @Override
    public void onUpdateMoveHelper() {
        if (turtle.isWaiting()) {
            stop();
            return;
        }
        float old = turtle.rotationYaw;
        ground.onUpdateMoveHelper();
        turtle.rotationYaw = old
            + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(turtle.rotationYaw - old), -10, 10);
        turtle.renderYawOffset = turtle.rotationYaw;
    }
}

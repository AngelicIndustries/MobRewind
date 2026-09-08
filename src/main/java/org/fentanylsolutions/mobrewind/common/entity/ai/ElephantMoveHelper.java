package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityElephant;

/** One cached intent writer; heavy bodies never turn toward recoil. */
public final class ElephantMoveHelper extends EntityMoveHelper {

    private final EntityElephant mob;
    private double x, y, z, speed;
    private boolean moving;

    public ElephantMoveHelper(EntityElephant mob) {
        super(mob);
        this.mob = mob;
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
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
        mob.setMoveForward(0);
        mob.moveStrafing = 0;
    }

    public static float intentYaw(float old, double dx, double dz) {
        if (dx * dx + dz * dz < 1E-6) return old;
        float delta = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(dz, dx)) - 90 - old);
        return old + MathHelper.clamp_float(delta, -12, 12);
    }

    @Override
    public void onUpdateMoveHelper() {
        mob.setMoveForward(0);
        mob.moveStrafing = 0;
        if (!moving || mob.isSitting() || mob.riddenByEntity instanceof net.minecraft.entity.player.EntityPlayer) {
            moving = false;
            return;
        }
        moving = false;
        double dx = x - mob.posX, dz = z - mob.posZ;
        if (dx * dx + dz * dz < .0025) return;
        mob.rotationYaw = intentYaw(mob.rotationYaw, dx, dz);
        mob.rotationYawHead = mob.renderYawOffset = mob.rotationYaw;
        if (mob.getAnimation() == EntityElephant.ANIMATION_CHARGE_PREPARE) return;
        double desired = Math.toDegrees(Math.atan2(dz, dx)) - 90;
        double align = Math
            .max(0, Math.cos(Math.toRadians(MathHelper.wrapAngleTo180_float((float) desired - mob.rotationYaw))));
        mob.setAIMoveSpeed(
            (float) (speed * align
                * mob.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue()));
        boolean swimming = mob.isInWater();
        double reach = mob.width + 1;
        if (y - mob.posY > (swimming ? .1 : mob.stepHeight)
            && dx * dx + dz * dz < (swimming ? reach * reach : Math.max(1, mob.width))) {
            int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y) - 1, bz = MathHelper.floor_double(z);
            // Water-surface path nodes are not steps. Only boost toward a supported bank while swimming.
            if (!swimming || mob.worldObj.blockExists(bx, by, bz) && mob.worldObj.getBlock(bx, by, bz)
                .getMaterial()
                .blocksMovement()) mob.getJumpHelper()
                    .setJumping();
        }
    }
}

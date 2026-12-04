/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLiving;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/**
 * Where Alex's Mobs' birds fly to: a clear spot to land on below them, a random spot ahead and in view to fly to, a
 * spot away from a threat, or a way to a target over what blocks the straight line.
 */
public final class BirdFlight {

    /** Whether the bird sees the point from its eyes, nothing solid between, and isn't in a block itself. */
    public static boolean clearLine(EntityLiving b, double x, double y, double z) {
        double eye = b.posY + b.getEyeHeight();
        return b.worldObj
            .func_147461_a(
                AxisAlignedBB
                    .getBoundingBox(b.posX - .001, eye - .001, b.posZ - .001, b.posX + .001, eye + .001, b.posZ + .001))
            .isEmpty()
            && b.worldObj.func_147447_a(
                Vec3.createVectorHelper(b.posX, eye, b.posZ),
                Vec3.createVectorHelper(x, y, z),
                false,
                true,
                false) == null;
    }

    public static boolean clearPosition(EntityLiving b, double x, double y, double z) {
        if (y < 1 || y > 254
            || !b.worldObj
                .blockExists(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z)))
            return false;
        AxisAlignedBB box = b.boundingBox.copy()
            .offset(x - b.posX, y - b.posY, z - b.posZ);
        return !b.worldObj.isAnyLiquid(box) && b.worldObj.getCollidingBoundingBoxes(b, box)
            .isEmpty();
    }

    public static Vec3 grounding(EntityLiving b, double x, double z) {
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
        for (int y = MathHelper.clamp_int(MathHelper.floor_double(b.posY), 1, 253); y > 0; y--) {
            if (!b.worldObj.blockExists(bx, y, bz)) return null;
            AxisAlignedBB block = b.worldObj.getBlock(bx, y, bz)
                .getCollisionBoundingBoxFromPool(b.worldObj, bx, y, bz);
            if (block != null && block.maxY <= b.posY + .1 && clearPosition(b, bx + .5, block.maxY + .05, bz + .5))
                return Vec3.createVectorHelper(bx + .5, block.maxY + .05, bz + .5);
            if (b.worldObj.getBlock(bx, y, bz)
                .getMaterial()
                .isLiquid()) return null;
        }
        return null;
    }

    /**
     * Whether something solid is right under its feet. With no gravity a flyer can skim the ground at a target at its
     * own height without ever moving down into it, so onGround, which only a fall sets, never comes true.
     */
    public static boolean touchingGround(EntityLiving b) {
        return !b.worldObj.getCollidingBoundingBoxes(
            b,
            b.boundingBox.copy()
                .offset(0, -.05, 0))
            .isEmpty();
    }

    public static Vec3 randomFlight(EntityLiving b) {
        for (int i = 0; i < 12; i++) {
            double radius = 9.45 + b.getRNG()
                .nextInt(24), a = Math.toRadians(b.renderYawOffset)
                    + b.getRNG()
                        .nextFloat() * 2
                    - 1;
            double x = b.posX - radius * Math.sin(a), z = b.posZ + radius * Math.cos(a);
            Vec3 ground = grounding(b, x, z);
            double y = ground == null ? b.posY + 1
                + b.getRNG()
                    .nextInt(4)
                : ground.yCoord + (b.posY - ground.yCoord > 8 ? 4 + b.getRNG()
                    .nextInt(10)
                    : 1 + b.getRNG()
                        .nextInt(6));
            if (clearPosition(b, x, y, z) && clearLine(b, x, y + b.getEyeHeight(), z))
                return Vec3.createVectorHelper(x, y, z);
        }
        return null;
    }

    public static Vec3 escape(EntityLiving b, double threatX, double threatZ, double radius) {
        double a = Math.atan2(b.posZ - threatZ, b.posX - threatX);
        for (int i = 0; i < 12; i++) {
            double turn = a + (b.getRNG()
                .nextDouble() - .5) * 1.5, x = b.posX + Math.cos(turn) * radius, z = b.posZ + Math.sin(turn) * radius,
                y = b.posY + 2
                    + b.getRNG()
                        .nextInt(5);
            if (clearPosition(b, x, y, z) && clearLine(b, x, y + b.getEyeHeight(), z))
                return Vec3.createVectorHelper(x, y, z);
        }
        return null;
    }

    public static Vec3 approach(EntityLiving b, Vec3 target) {
        if (clearLine(b, target.xCoord, target.yCoord + b.getEyeHeight(), target.zCoord)) return target;
        // A bounded detour above the target; never continually increment the mob's current altitude.
        for (int up = 1; up <= 4; up++) {
            Vec3 p = Vec3.createVectorHelper(target.xCoord, target.yCoord + up, target.zCoord);
            if (clearPosition(b, p.xCoord, p.yCoord, p.zCoord)
                && clearLine(b, p.xCoord, p.yCoord + b.getEyeHeight(), p.zCoord)) return p;
        }
        return null;
    }

    private BirdFlight() {}
}

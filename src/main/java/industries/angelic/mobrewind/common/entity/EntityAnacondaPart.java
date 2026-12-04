/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.mobrewind.common.item.ModItems;

/**
 * One of an anaconda's seven body segments: a hitbox that passes hits to the head, never saved on its own. The head
 * places it each tick, each segment hanging off the back of the one before.
 */
public final class EntityAnacondaPart extends EntityDragonPart {

    /** Alex's Mobs' {@code AnacondaPartIndex}: the segment shapes and how far back each one's tail end sits. */
    public enum Type {

        HEAD(0),
        NECK(.5F),
        BODY(.5F),
        TAIL(.4F);

        final float backOffset;

        Type(float backOffset) {
            this.backOffset = backOffset;
        }

        /** The shape of the segment {@code index} places behind the head: necks either end of the body. */
        static Type at(int index) {
            switch (index) {
                case 0:
                    return HEAD;
                case 1:
                case 5:
                case 6:
                    return NECK;
                case 7:
                    return TAIL;
                default:
                    return BODY;
            }
        }
    }

    private final EntityAnaconda head;
    private final int index;
    private final Type type;
    private double prevHeight;
    public float swell, prevSwell;

    EntityAnacondaPart(EntityAnaconda head, int index) {
        super(head, "anaconda_" + index, .8F, .8F);
        this.head = head;
        this.index = index;
        this.type = Type.at(index + 1);
    }

    public EntityAnaconda getParent() {
        return head;
    }

    public int getBodyIndex() {
        return index;
    }

    public Type getPartType() {
        return type;
    }

    @Override
    public boolean canBeCollidedWith() {
        return head.isEntityAlive();
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return source != DamageSource.inWall && super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        return head.interactFirst(player);
    }

    @Override
    public boolean isEntityEqual(Entity other) {
        return other == head || other == this
            || other instanceof EntityAnacondaPart && ((EntityAnacondaPart) other).head == head;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(ModItems.ANACONDA_SPAWN_EGG);
    }

    /**
     * Alex's Mobs' {@code tickMultipartPosition}: hangs this segment off the back of the one before it, its yaw
     * {@code ourYaw}, rising or dipping with the ground under it by at most 0.6 blocks, and turning its pitch toward
     * that 10 degrees a tick. Returns where it went.
     */
    double[] place(Type parentType, double[] parent, float parentPitch, float parentYaw, float ourYaw,
        boolean doHeight) {
        float scale = head.scale();
        double[] parentButt = offset(parent, -parentType.backOffset * scale, parentPitch, parentYaw);
        double[] ourButt = offset(parentButt, (-type.backOffset - .5F * width) * scale, rotationPitch, ourYaw);
        double x = (parentButt[0] + ourButt[0]) / 2, y = (parentButt[1] + ourButt[1]) / 2,
            z = (parentButt[2] + ourButt[2]) / 2;
        double dx = parentButt[0] - ourButt[0], dz = parentButt[2] - ourButt[2],
            horizontal = Math.sqrt(dx * dx + dz * dz);
        double height = doHeight
            ? lowHeight(parentButt[0], parentButt[1], parentButt[2]) + highHeight(ourButt[0], ourButt[1], ourButt[2])
            : 0;
        if (Math.abs(height - prevHeight) > .2) prevHeight = height;
        double rise = MathHelper.clamp_double(scale * prevHeight, -.6, .6);
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90,
            pitch = MathHelper.wrapAngleTo180_float((float) -Math.toDegrees(Math.atan2(rise, horizontal)));
        rotationPitch += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(pitch - rotationPitch), -10, 10);
        rotationYaw = yaw;
        setPosition(x, y, z);
        return new double[] { x, y, z };
    }

    /** {@code calcOffsetVec}: {@code distance} along the facing given by pitch and yaw. */
    private static double[] offset(double[] from, double distance, float pitch, float yaw) {
        double p = Math.toRadians(pitch), w = Math.toRadians(yaw);
        double forward = distance * Math.cos(p);
        return new double[] { from[0] - Math.sin(w) * forward, from[1] + distance * Math.sin(p),
            from[2] + Math.cos(w) * forward };
    }

    /** How far down the ground is, to three blocks; none in water. */
    private double lowHeight(double x, double y, double z) {
        if (liquidAt(x, y, z)) return 0;
        double at = 0;
        while (at > -3 && !solidAt(x, y + at, z)) at -= .2;
        return at;
    }

    /** How far up out of the ground it has to rise, to three blocks; none in water. */
    private double highHeight(double x, double y, double z) {
        if (liquidAt(x, y, z)) return 0;
        double at = 0;
        while (at <= 3 && solidAt(x, y + at, z)) at += .2;
        return at;
    }

    private boolean liquidAt(double x, double y, double z) {
        return worldObj.getBlock(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z))
            .getMaterial()
            .isLiquid();
    }

    private boolean solidAt(double x, double y, double z) {
        return !worldObj.func_147461_a(AxisAlignedBB.getBoundingBox(x - .5, y, z - .5, x + .5, y + 1E-6, z + .5))
            .isEmpty();
    }
}

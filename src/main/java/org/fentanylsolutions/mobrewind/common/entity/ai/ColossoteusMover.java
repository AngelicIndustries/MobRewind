package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityColossoteus;
import org.fentanylsolutions.mobrewind.common.entity.EntityColossoteusPart;

/**
 * The one thing that writes the Colossoteus' orientation and swim intent. Deliberately simple: turn toward a
 * heading at a fixed rate, thrust forward along the body axis, and hold a depth that keeps the whole animal
 * submerged unless the brain has explicitly asked it to surface for a bite or breach for a shore lunge.
 */
public final class ColossoteusMover extends EntityMoveHelper {

    /** How deep the root sits below the surface in each mode. DEEP keeps the entire body hidden. */
    public enum Depth {
        DEEP,
        ENGAGE,
        BREACH
    }

    private final EntityColossoteus mob;
    private double x, y, z, speed;
    private float faceYaw, facePitch;
    private boolean moving, facing;
    private Depth depth = Depth.DEEP;
    private float vertical, thrust;
    /** When set, replaces the travel pitch so the nose can aim (e.g. a sonar charge) while still swimming. */
    private Float aimPitch;
    private int stuckTicks;
    private double lastX, lastY, lastZ;
    private double waterCeiling = Double.POSITIVE_INFINITY, waterFloor = Double.NEGATIVE_INFINITY;

    public ColossoteusMover(EntityColossoteus mob) {
        super(mob);
        this.mob = mob;
    }

    // ---- brain-facing API -------------------------------------------------

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.speed = speed;
        moving = speed > 0;
        facing = false;
    }

    /** Turn in place toward a heading without translating (aiming a sonar, lining up a bite). */
    public void face(float yaw, float pitch) {
        faceYaw = yaw;
        // Allow a steep rear-up (a fish poised nose-out of the water), not just a gentle ±25 tilt.
        facePitch = Math.max(-70, Math.min(25, pitch));
        facing = true;
        moving = false;
    }

    public void depth(Depth mode) {
        depth = mode;
    }

    public void stop() {
        moving = facing = false;
        stuckTicks = 0;
        aimPitch = null;
        vertical = thrust = 0;
        mob.setMoveForward(0);
        mob.setAIMoveSpeed(0);
        mob.moveStrafing = 0;
    }

    /** Aim the nose at this pitch while travelling; pass null to return to the normal travel pitch. */
    public void aim(Float pitch) {
        aimPitch = pitch;
    }

    @Override
    public boolean isUpdating() {
        return moving;
    }

    public boolean breaching() {
        return depth == Depth.BREACH;
    }

    public float verticalInput() {
        return vertical;
    }

    public float thrustScale() {
        return thrust;
    }

    public double waterCeiling() {
        return waterCeiling;
    }

    public double waterFloor() {
        return waterFloor;
    }

    // ---- per-tick orientation / intent -----------------------------------

    @Override
    public void onUpdateMoveHelper() {
        vertical = thrust = 0;
        mob.setMoveForward(0);
        mob.setAIMoveSpeed(0);
        mob.moveStrafing = 0;
        if (mob.isNoAI()) return;

        double surface = surface(mob.posX, mob.posZ);
        waterCeiling = ceiling(surface);
        waterFloor = floor();
        double moved = Math.abs(mob.posX - lastX) + Math.abs(mob.posY - lastY) + Math.abs(mob.posZ - lastZ);
        lastX = mob.posX;
        lastY = mob.posY;
        lastZ = mob.posZ;

        if (!moving && !facing) {
            mob.rotationPitch = approachAngle(mob.rotationPitch, 0, 2);
            stuckTicks = 0;
            level();
            return;
        }

        float base = (float) mob.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue();

        double dx = x - mob.posX, dz = z - mob.posZ;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double targetY = Math.max(waterFloor, Math.min(y, waterCeiling));
        double dy = targetY - mob.posY;

        if (moving && horizontal < .6 && Math.abs(dy) < .6) {
            stop();
            level();
            return;
        }

        float desiredYaw = facing ? faceYaw
            : horizontal < 1E-4 ? mob.rotationYaw : (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        mob.rotationYaw = approachAngle(mob.rotationYaw, desiredYaw, ColossoteusCombatRules.YAW_SPEED);
        mob.renderYawOffset = mob.rotationYawHead = mob.rotationYaw;

        float yawError = MathHelper.wrapAngleTo180_float(desiredYaw - mob.rotationYaw);
        float alignment = turnThrust(yawError);

        if (facing) {
            stuckTicks = 0;
            mob.rotationPitch = approachAngle(mob.rotationPitch, submergedPitch(facePitch, surface - mob.posY), 2);
            level();
            return;
        }

        float arrival = arrivalThrust(horizontal, dy);
        // A breach erupts at full power regardless of heading (the vertical launch must not be gated by the
        // turn-before-charge alignment, or the leap never leaves the water); normal travel eases in as usual.
        thrust = depth == Depth.BREACH ? 1 : arrival * alignment;
        // A slow turn deliberately commands zero thrust. It is not a terrain stall. Require physical
        // collision and meaningful travel intent, and keep updating yaw even during genuine recovery.
        stuckTicks = depth == Depth.BREACH ? 0
            : nextStuckTicks(stuckTicks, mob.isCollidedHorizontally || mob.isCollidedVertically, thrust, moved);
        if (stuckTicks > 20) {
            if (Double.isFinite(surface)) waterCeiling = Math.max(waterCeiling, surface - mob.height - .5);
            else waterCeiling = mob.posY + 8;
            mob.rotationPitch = approachAngle(mob.rotationPitch, -20, 3);
            thrust = 1;
            mob.setAIMoveSpeed(base);
            mob.setMoveForward(base * .3F);
            vertical = base;
            return;
        }

        // Resolve travel in 3D. An overhead/underfoot node still needs thrust, but must not inject forward
        // motion in an arbitrary direction when there is no horizontal distance left to cover.
        if (depth == Depth.BREACH) {
            // Rear up steeply out of the water for the lunge; ramp fast so it reaches the angle mid-leap.
            mob.rotationPitch = approachAngle(mob.rotationPitch, -55, 6);
        } else {
            float pitch = aimPitch != null ? aimPitch : ColossoteusCombatRules.bodyPitch(dy, horizontal, false);
            mob.rotationPitch = approachAngle(mob.rotationPitch, submergedPitch(pitch, surface - mob.posY), 2);
        }
        double length = Math.max(1, Math.sqrt(horizontal * horizontal + dy * dy));
        mob.setAIMoveSpeed(base);
        mob.setMoveForward((float) (Math.cos(Math.toRadians(mob.rotationPitch)) * speed * base * horizontal / length));
        vertical = (float) (speed * base * dy / length);
        submerge();
    }

    /** Stationary depth-keeping: sink gently back to the mode ceiling, no forward drive. */
    private void level() {
        submerge();
    }

    private void submerge() {
        double excess = mob.posY - waterCeiling;
        if (excess <= 0) return;
        vertical = Math.min(vertical, (float) -Math.min(7, excess * 3.5));
        thrust = Math.max(thrust, (float) Math.min(.6, excess / 2));
    }

    // ---- water geometry ---------------------------------------------------

    /** Keep the whole visible body under water, coming up only to engage or breach. */
    private double ceiling(double surface) {
        if (!Double.isFinite(surface)) return Double.POSITIVE_INFINITY;
        if (depth == Depth.BREACH) return surface - ColossoteusCombatRules.BREACH_DEPTH;
        if (depth == Depth.ENGAGE) return surface - 8;
        double top = 0;
        for (EntityColossoteusPart part : mob.getBodyParts())
            if (part.canBeCollidedWith()) top = Math.max(top, part.boundingBox.maxY - mob.posY);
        return surface - Math.max(11.5, top + ColossoteusCombatRules.SUBMERGE_MARGIN);
    }

    /** Do not command the collider into the seabed; hard block collision still owns the real stop. */
    private double floor() {
        int x = MathHelper.floor_double(mob.posX), z = MathHelper.floor_double(mob.posZ);
        int top = MathHelper.floor_double(mob.posY);
        if (!mob.worldObj.blockExists(x, top, z)) return Double.NEGATIVE_INFINITY;
        for (int yy = top; yy >= Math.max(1, top - 16); yy--) if (mob.worldObj.getBlock(x, yy, z)
            .getMaterial()
            .blocksMovement()) return yy + 1 + .1;
        return Double.NEGATIVE_INFINITY;
    }

    /** Water surface Y directly above the root, or +inf when the root is not under an open water column. */
    public double surface() {
        return surface(mob.posX, mob.posZ);
    }

    /** Water surface Y above an arbitrary column (used to score deep-water standoffs), or +inf if none. */
    public double surfaceAt(double x, double z) {
        return surface(x, z);
    }

    /** Depth the navigator should aim a path node at: keep the whole collider under the surface. */
    public double preferredDepth(double x, double y, double z) {
        double sea = surface(x, z);
        return Double.isFinite(sea) ? Math.min(y, sea - mob.height - .5) : y;
    }

    private double surface(double px, double pz) {
        int bx = MathHelper.floor_double(px), bz = MathHelper.floor_double(pz), y = MathHelper.floor_double(mob.posY);
        if (!mob.worldObj.blockExists(bx, y, bz)) return Double.POSITIVE_INFINITY;
        int floor = Math.max(1, y - 16);
        while (y > floor && mob.worldObj.getBlock(bx, y, bz)
            .getMaterial() == Material.air) y--;
        if (mob.worldObj.getBlock(bx, y, bz)
            .getMaterial() != Material.water) return Double.POSITIVE_INFINITY;
        int limit = Math.min(254, y + 32);
        while (y < limit && mob.worldObj.getBlock(bx, y, bz)
            .getMaterial() == Material.water) y++;
        return y < limit ? y : Double.POSITIVE_INFINITY;
    }

    public String diagnosticState() {
        return "moving=" + moving
            + " facing="
            + facing
            + " depth="
            + depth
            + " waypoint="
            + org.fentanylsolutions.mobrewind.common.entity.ColossoteusTrace.point(x, y, z)
            + " speed="
            + speed
            + " forward="
            + mob.moveForward
            + " vertical="
            + vertical
            + " thrust="
            + thrust
            + " ceiling="
            + waterCeiling
            + " floor="
            + waterFloor;
    }

    // ---- pure helpers (unit tested) --------------------------------------

    public static float approachAngle(float current, float target, float limit) {
        float delta = (target - current) % 360;
        if (delta >= 180) delta -= 360;
        if (delta < -180) delta += 360;
        return current + Math.max(-limit, Math.min(limit, delta));
    }

    /** Forward power falls off with heading error, so the animal turns onto course before charging. */
    public static float turnThrust(float yawError) {
        return Math.max(0, 1 - Math.abs(yawError) / 30);
    }

    public static float arrivalThrust(double horizontal, double vertical) {
        return (float) Math.min(1, Math.sqrt(horizontal * horizontal + vertical * vertical) / 4);
    }

    public static int nextStuckTicks(int previous, boolean colliding, float commandedThrust, double moved) {
        return colliding && commandedThrust > .05F && moved < .02 ? previous + 1 : 0;
    }

    /** Nose-down rotation lifts the trailing tail; only allow it once the body is deep enough. */
    public static float submergedPitch(float requested, double depth) {
        return Math.min(requested, (float) MathHelper.clamp_double((depth - 12) * 2, 0, 25));
    }
}

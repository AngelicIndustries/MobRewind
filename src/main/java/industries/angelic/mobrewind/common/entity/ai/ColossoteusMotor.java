package industries.angelic.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.util.MathHelper;

import industries.angelic.behavioral.core.motion.Move;
import industries.angelic.behavioral.entity.Motor;
import industries.angelic.mobrewind.common.entity.EntityColossoteus;
import industries.angelic.mobrewind.common.entity.EntityColossoteusPart;

/**
 * The Colossoteus' motor, the one writer of its orientation and swim intent: it turns toward where it goes at a fixed
 * slow rate, thrusts along its body axis once on course, and holds a depth that keeps the whole animal under water
 * unless its goals ask it up to bite ({@link Depth#ENGAGE}) or to breach ({@link Depth#BREACH}). The body's travel
 * turns its thrust into motion.
 */
public final class ColossoteusMotor implements Motor {

    /** How deep the root sits below the surface in each mode. DEEP keeps the entire body hidden. */
    public enum Depth {
        DEEP,
        ENGAGE,
        BREACH
    }

    /** Its head and jaw, one bit each, as {@link EntityColossoteus#partsInBlocks}. */
    private static final int FRONT = 1 | 1 << 1;

    private final EntityColossoteus mob;
    private int stuckTicks;
    /** Turning the long way round, -1 or 1, as the short way swings its tail into something; 0 the short way. */
    private int longWay;
    /** Ticks it goes on backing up to make room, boxed in where it can turn neither way onto its course. */
    private int asternTicks;
    private double lastX, lastY, lastZ;

    public ColossoteusMotor(EntityColossoteus mob) {
        this.mob = mob;
    }

    @Override
    public void commit(Move move) {
        rest();
        if (mob.isNoAI()) return;
        double surface = surface(mob, mob.posX, mob.posZ);
        mob.waterCeiling = ceiling(surface);
        mob.waterFloor = floor();
        double moved = Math.abs(mob.posX - lastX) + Math.abs(mob.posY - lastY) + Math.abs(mob.posZ - lastZ);
        lastX = mob.posX;
        lastY = mob.posY;
        lastZ = mob.posZ;

        if (move != null && move.isLaunch()) {
            mob.motionX = move.launchX();
            mob.motionY = move.launchY();
            mob.motionZ = move.launchZ();
            return;
        }
        float base = (float) mob.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue();
        // Its head in blocks, as after a breach at a bank or its jaws opening by a wall: it backs off half a second,
        // whatever its goals want, as nothing it does turns its head out, and far enough that its jaws' swing stays
        // clear. Boxed in where it can turn neither way onto its course, it backs off a second to make room. Its tail
        // swaying into a wall is left be: that is its swim, not where it goes.
        if (mob.swimDepth() != Depth.BREACH) {
            if ((mob.partsInBlocks(mob.rotationYaw) & FRONT) != 0) asternTicks = Math.max(asternTicks, 10);
            if (asternTicks > 0) {
                asternTicks--;
                if (!mob.wayBlocked(-1)) {
                    stuckTicks = 0;
                    astern(base);
                    return;
                }
                asternTicks = 0;
            }
        } else asternTicks = 0;
        boolean moving = move != null && move.isTowardPoint() && move.speed() > 0f && !move.isArriving();
        boolean facing = move != null && !move.isTowardPoint();
        if (!moving && !facing) {
            pitch(0, 2);
            stuckTicks = 0;
            submerge();
            return;
        }

        if (facing) {
            stuckTicks = 0;
            turn(move.yawFrom(mob.posX, mob.posZ));
            // It may rear up steeply, a fish poised nose-out of the water, but only once deep enough.
            float pitch = Math.max(-70, Math.min(25, move.pitchFrom(mob.posX, mob.posY, mob.posZ)));
            pitch(submergedPitch(pitch, surface - mob.posY), 2);
            submerge();
            return;
        }

        double dx = move.x() - mob.posX, dz = move.z() - mob.posZ;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double dy = Math.max(mob.waterFloor, Math.min(move.y(), mob.waterCeiling)) - mob.posY;
        if (horizontal < .6 && Math.abs(dy) < .6) {
            submerge();
            return;
        }

        float desiredYaw = horizontal < 1E-4 ? mob.rotationYaw : (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        boolean breach = mob.swimDepth() == Depth.BREACH;
        boolean turned = turn(desiredYaw);
        // Boxed in so it can turn neither way onto its course: it backs off, as above, then tries again; where it can't
        // back up, it swims on ahead.
        if (!turned && !breach && !mob.wayBlocked(-1)) {
            stuckTicks = 0;
            asternTicks = 20;
            astern(base);
            return;
        }
        float alignment = turnThrust(MathHelper.wrapAngleTo180_float(desiredYaw - mob.rotationYaw));
        // A breach erupts at full power whatever its heading: the leap must not wait to be on course.
        mob.swimThrust = breach ? 1 : turned ? arrivalThrust(horizontal, dy) * alignment : .35F;
        // A slow turn commands no thrust on purpose; only a collision while trying to move is a stall.
        stuckTicks = breach ? 0
            : nextStuckTicks(stuckTicks, mob.isCollidedHorizontally || mob.isCollidedVertically, mob.swimThrust, moved);
        if (stuckTicks > 20) {
            mob.waterCeiling = Double.isFinite(surface) ? Math.max(mob.waterCeiling, surface - mob.height - .5)
                : mob.posY + 8;
            pitch(-20, 3);
            mob.swimThrust = 1;
            mob.setAIMoveSpeed(base);
            mob.setMoveForward(base * .3F);
            mob.swimVertical = base;
            return;
        }

        if (breach) {
            // Rears up steeply out of the water for the lunge, fast enough to reach the angle mid-leap.
            mob.rotationPitch = approachAngle(mob.rotationPitch, -55, 6);
        } else {
            Float aim = mob.aimPitch();
            float pitch = aim != null ? aim : ColossoteusCombatRules.bodyPitch(dy, horizontal, false);
            pitch(submergedPitch(pitch, surface - mob.posY), 2);
        }
        // An overhead or underfoot point still needs thrust, but no forward drive once there is no way left across.
        double length = Math.max(1, Math.sqrt(horizontal * horizontal + dy * dy));
        double speed = move.speed();
        mob.setAIMoveSpeed(base);
        mob.setMoveForward((float) (Math.cos(Math.toRadians(mob.rotationPitch)) * speed * base * horizontal / length));
        mob.swimVertical = (float) (speed * base * dy / length);
        submerge();
    }

    /** Tilts toward a pitch, unless the step swings a part of it into blocks that isn't already. */
    private void pitch(float target, float step) {
        float next = approachAngle(mob.rotationPitch, target, step);
        if (next == mob.rotationPitch) return;
        int now = mob.partsInBlocks(mob.rotationYaw, mob.rotationPitch);
        if ((mob.partsInBlocks(mob.rotationYaw, next) & ~now) == 0) mob.rotationPitch = next;
    }

    /**
     * Turns toward a heading, as far as its tail stays out of blocks: no step that puts a part in blocks that isn't
     * already, a half step if the whole one does, the long way round if neither does. Returns false when it can't
     * turn at all.
     */
    private boolean turn(float yaw) {
        float speed = ColossoteusCombatRules.YAW_SPEED, delta = MathHelper.wrapAngleTo180_float(yaw - mob.rotationYaw);
        if (Math.abs(delta) <= speed) longWay = 0;
        float next = longWay != 0 ? mob.rotationYaw + longWay * speed : approachAngle(mob.rotationYaw, yaw, speed);
        if (next != mob.rotationYaw) {
            int now = mob.partsInBlocks(mob.rotationYaw);
            if ((mob.partsInBlocks(next) & ~now) != 0) {
                float half = longWay != 0 ? mob.rotationYaw + longWay * speed / 2
                    : approachAngle(mob.rotationYaw, yaw, speed / 2);
                if ((mob.partsInBlocks(half) & ~now) == 0) next = half;
                else {
                    // The short way swings its tail into a wall: it goes round the other way, and keeps to it until
                    // on course, as its tail swinging clear would otherwise send it back the short way.
                    float other = mob.rotationYaw - Math.signum(delta) * speed;
                    if (longWay != 0 || delta == 0 || (mob.partsInBlocks(other) & ~now) != 0) {
                        longWay = 0;
                        return false;
                    }
                    longWay = delta > 0 ? -1 : 1;
                    next = other;
                }
            }
        }
        mob.rotationYaw = next;
        mob.renderYawOffset = mob.rotationYawHead = mob.rotationYaw;
        return true;
    }

    /** Backs straight up its own wake, level and slowly. */
    private void astern(float base) {
        pitch(0, 2);
        mob.swimThrust = ColossoteusCombatRules.REVERSE_THRUST;
        mob.setAIMoveSpeed(base);
        mob.setMoveForward(-base);
        submerge();
    }

    @Override
    public void rest() {
        mob.swimVertical = mob.swimThrust = 0;
        mob.setMoveForward(0);
        mob.setAIMoveSpeed(0);
        mob.moveStrafing = 0;
    }

    /** Sinks gently back under its ceiling. */
    private void submerge() {
        double excess = mob.posY - mob.waterCeiling;
        if (excess <= 0) return;
        mob.swimVertical = Math.min(mob.swimVertical, (float) -Math.min(7, excess * 3.5));
        mob.swimThrust = Math.max(mob.swimThrust, (float) Math.min(.6, excess / 2));
    }

    /** Keeps the whole visible body under water, coming up only to engage or breach. */
    private double ceiling(double surface) {
        if (!Double.isFinite(surface)) return Double.POSITIVE_INFINITY;
        if (mob.swimDepth() == Depth.BREACH) return surface - ColossoteusCombatRules.BREACH_DEPTH;
        if (mob.swimDepth() == Depth.ENGAGE) return surface - 8;
        double top = 0;
        for (EntityColossoteusPart part : mob.getBodyParts())
            if (part.canBeCollidedWith()) top = Math.max(top, part.boundingBox.maxY - mob.posY);
        return surface - Math.max(11.5, top + ColossoteusCombatRules.SUBMERGE_MARGIN);
    }

    /** It is never sent into the seabed; collisions still stop it there. */
    private double floor() {
        int x = MathHelper.floor_double(mob.posX), z = MathHelper.floor_double(mob.posZ);
        int top = MathHelper.floor_double(mob.posY);
        if (!mob.worldObj.blockExists(x, top, z)) return Double.NEGATIVE_INFINITY;
        for (int y = top; y >= Math.max(1, top - 16); y--) if (mob.worldObj.getBlock(x, y, z)
            .getMaterial()
            .blocksMovement()) return y + 1 + .1;
        return Double.NEGATIVE_INFINITY;
    }

    /** The water surface over a column near the mob's height, or +infinity when it isn't under open water. */
    public static double surface(EntityColossoteus mob, double px, double pz) {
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

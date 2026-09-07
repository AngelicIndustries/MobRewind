package org.fentanylsolutions.mobrewind.common.entity.ai;

import java.util.Collections;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;
import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpentPart;
import org.fentanylsolutions.mobrewind.common.entity.EntityStraddleboard;

/** Server-authoritative locomotion and encounter state for the Bone Serpent. */
public final class BoneSerpentLocomotion {

    private static final double IDLE_SPEED = 0.2D;
    private static final double STALK_SPEED = 0.31D;
    private static final double DIVE_SPEED = 0.46D;
    private static final double RELOCATE_SPEED = 0.38D;
    private static final double RETURN_SPEED = 0.42D;
    private static final double SWIM_ACCELERATION = 0.075D;
    private static final double DIVE_ACCELERATION = 0.11D;
    private static final double WAYPOINT_REACHED_DISTANCE_SQUARED = 1.5D * 1.5D;
    private static final double BREACH_MINIMUM_DISTANCE_SQUARED = 3D * 3D;
    private static final double BREACH_MAXIMUM_DISTANCE_SQUARED = 11.5D * 11.5D;
    private static final double BODY_SUBMERGENCE_CLEARANCE = 0.35D;
    private static final int STALL_SAMPLE_INTERVAL = 10;
    private static final int BREACH_TIMEOUT = 70;
    private static final int MAXIMUM_BREACH_ASCENT_TICKS = 32;
    private static final int[] GOAL_RADII = { 4, 6, 8, 10 };
    private static final int[] SHALLOW_RECOVERY_RADII = { 4, 6, 8, 10, 12, 14, 16 };
    private static final int GOAL_DIRECTIONS = 16;

    private final EntityBoneSerpent serpent;
    private final double[] steeringResult = new double[3];

    private State state = State.IDLE;
    private List<BoneSerpentLiquidPathfinder.Waypoint> path = Collections.emptyList();
    private int waypointIndex;
    private int stateTicks;
    private int pathAge;
    private int attackCooldown;
    private int submergedTicks;
    private int stallTicks;
    private int idleBreachCooldown;
    private double goalX;
    private double goalY;
    private double goalZ;
    private double stallSampleX = Double.NaN;
    private double stallSampleY;
    private double stallSampleZ;
    private boolean breachLeftLiquid;
    private boolean hasReturnGoal;
    private boolean lastReturnGoalSearchFailed;
    private boolean shallowRecoveryGoalIsDeep;

    public BoneSerpentLocomotion(EntityBoneSerpent serpent) {
        this.serpent = serpent;
        idleBreachCooldown = nextIdleBreachCooldown();
    }

    public void tick() {
        ++stateTicks;
        ++pathAge;
        if (attackCooldown > 0) --attackCooldown;
        if (idleBreachCooldown > 0) --idleBreachCooldown;

        EntityLivingBase target = serpent.getAttackTarget();
        boolean inLiquid = serpent.isCenteredInLiquid();
        if (state == State.BREACH) {
            tickBreach(target, inLiquid);
            recordState();
            return;
        }
        if (state == State.RETURN_TO_LIQUID) {
            if (inLiquid) {
                changeState(State.DIVE);
                tickDive(target);
            } else {
                tickReturnToLiquid();
            }
            recordState();
            return;
        }
        if (!inLiquid) {
            changeState(State.RETURN_TO_LIQUID);
            tickReturnToLiquid();
            recordState();
            return;
        }

        boolean recoveringAcrossShallowLiquid = state == State.RELOCATE && !isBodySubmerged();
        if (serpent.isCollidedHorizontally || (serpent.isCollidedVertically && !recoveringAcrossShallowLiquid)) {
            clearPath();
        }

        serpent.getNavigator()
            .clearPathEntity();
        if (state == State.DIVE) {
            tickDive(target);
        } else if (state == State.RELOCATE) {
            tickRelocate(target);
        } else if (target == null) {
            if (state != State.IDLE) changeState(State.IDLE);
            tickIdle();
        } else {
            if (state != State.STALK) changeState(State.STALK);
            tickStalk(target);
        }
        recordState();
    }

    private void tickIdle() {
        // A load/reconnect intentionally discards transient locomotion state. Do not let the resulting IDLE state
        // legitimize a serpent whose head or trail is still at the surface: disappear first, then resume wandering.
        if (!isBodySubmerged()) {
            changeState(State.DIVE);
            tickDive(null);
            return;
        }
        EntityStraddleboard board = serpent.getFriendlyBoard();
        double centerX = serpent.posX, centerZ = serpent.posZ;
        if (board != null) {
            double dx = board.posX - centerX, dz = board.posZ - centerZ;
            double distance = Math.sqrt(dx * dx + dz * dz);
            double scale = distance > 12 ? 12 / distance : 1;
            centerX += dx * scale;
            centerZ += dz * scale;
        }
        if (pathNeedsReplacement()
            && !chooseGoalAround(centerX, centerZ, board == null ? 4 : 1, board == null ? 10 : 4, false)) {
            dampHorizontalMotion();
            return;
        }
        if (board != null && serpent.getDistanceSqToEntity(board) < 25) dampHorizontalMotion();
        else followPath(board == null ? IDLE_SPEED : STALK_SPEED, SWIM_ACCELERATION);
        if (idleBreachCooldown <= 0 && isBodySubmerged() && launchCosmeticBreach()) {
            idleBreachCooldown = board == null ? nextIdleBreachCooldown()
                : 100 + serpent.getRNG()
                    .nextInt(300);
        }
    }

    private void tickStalk(EntityLivingBase target) {
        if (!isBodySubmerged()) {
            changeState(State.DIVE);
            tickDive(target);
            return;
        }

        double deltaX = target.posX - serpent.posX;
        double deltaZ = target.posZ - serpent.posZ;
        double horizontalDistanceSquared = deltaX * deltaX + deltaZ * deltaZ;
        if (stateTicks >= 16 && horizontalDistanceSquared >= BREACH_MINIMUM_DISTANCE_SQUARED
            && horizontalDistanceSquared <= BREACH_MAXIMUM_DISTANCE_SQUARED
            && launchAttackBreach(target, deltaX, deltaZ)) {
            return;
        }

        if (pathNeedsReplacement() && !chooseGoalAround(target.posX, target.posZ, 4, 8, false)) {
            changeState(State.RELOCATE);
            tickRelocate(target);
            return;
        }
        followPath(STALK_SPEED, SWIM_ACCELERATION);
    }

    private void tickBreach(EntityLivingBase target, boolean inLiquid) {
        serpent.setAttackLunging(true);
        if (!inLiquid) breachLeftLiquid = true;
        if (target != null && !serpent.isDragging(target)
            && attackCooldown <= 0
            && serpent.getDistanceToEntity(target) < 3
            && serpent.getEntitySenses()
                .canSee(target)) {
            serpent.attackEntityAsMob(target);
            attackCooldown = 20;
        }
        updateRotationFromVelocity();

        if (breachLeftLiquid && inLiquid) {
            changeState(State.DIVE);
            return;
        }
        if ((serpent.onGround || serpent.isCollidedHorizontally) && !inLiquid) {
            changeState(State.RETURN_TO_LIQUID);
            return;
        }
        if (stateTicks >= BREACH_TIMEOUT) changeState(inLiquid ? State.DIVE : State.RETURN_TO_LIQUID);
    }

    private void tickDive(EntityLivingBase target) {
        if (pathNeedsReplacement() && !chooseDiveGoal(target)) {
            // Once the head reaches a shallow floor, lateral travel is what pulls the exposed trail underwater.
            // Continuing to request downward motion leaves the head pinned forever and the body hanging in the air.
            if (serpent.onGround || serpent.isCollidedVertically) {
                changeState(State.RELOCATE);
                tickRelocate(target);
                return;
            }
            steerVerticallyDown();
        } else {
            followPath(DIVE_SPEED, DIVE_ACCELERATION);
        }

        if (isBodySubmerged()) {
            ++submergedTicks;
        } else {
            submergedTicks = 0;
        }
        if (submergedTicks >= 5 && stateTicks >= 10) changeState(State.RELOCATE);
    }

    private void tickRelocate(EntityLivingBase target) {
        // Relocation is also the shallow-liquid recovery: horizontal head travel draws a vertical trail below the
        // surface when there is not enough depth to submerge the whole serpent by diving straight down.
        if (!isBodySubmerged()) {
            tickShallowRecovery(target);
            return;
        }
        if (pathNeedsReplacement() && !chooseRelocationGoal(target)) {
            changeState(target == null ? State.IDLE : State.STALK);
            return;
        }
        boolean moving = followPath(RELOCATE_SPEED, SWIM_ACCELERATION);
        if ((!moving || stateTicks >= 60) && !isDraggingTarget(target)) {
            changeState(target == null ? State.IDLE : State.STALK);
        }
    }

    private void tickShallowRecovery(EntityLivingBase target) {
        // Do not keep steering down into the floor. Preserve one horizontal goal until it is reached instead of
        // rerolling all 16 directions every tick, which visibly shakes and reverses the head.
        if (serpent.motionY < 0) serpent.motionY = 0;
        if (pathNeedsReplacement()) {
            if (shallowRecoveryGoalIsDeep) {
                changeState(State.DIVE);
                tickDive(target);
                return;
            }
            if (!chooseShallowRecoveryGoal()) {
                dampHorizontalMotion();
                return;
            }
        }

        boolean moving = followPath(RELOCATE_SPEED, SWIM_ACCELERATION);
        if (!moving && shallowRecoveryGoalIsDeep) {
            changeState(State.DIVE);
            tickDive(target);
        }
    }

    private void tickReturnToLiquid() {
        serpent.setAttackLunging(false);
        if (serpent.isCenteredInLiquid()) {
            changeState(State.DIVE);
            return;
        }
        serpent.getNavigator()
            .clearPathEntity();
        serpent.setMoveForward(0);
        serpent.setAIMoveSpeed(0);

        boolean searchedForGoal = !hasReturnGoal || serpent.isCollidedHorizontally;
        if (searchedForGoal) {
            double[] liquid = findNearestLiquid();
            if (liquid == null) {
                hasReturnGoal = false;
                lastReturnGoalSearchFailed = true;
                dampHorizontalMotion();
                steeringResult[0] = serpent.motionX;
                steeringResult[1] = serpent.motionY;
                steeringResult[2] = serpent.motionZ;
                return;
            }
            goalX = liquid[0];
            goalY = liquid[1];
            goalZ = liquid[2];
            hasReturnGoal = true;
            lastReturnGoalSearchFailed = false;
        }
        if (!hasReturnGoal) {
            dampHorizontalMotion();
            steeringResult[0] = serpent.motionX;
            steeringResult[1] = serpent.motionY;
            steeringResult[2] = serpent.motionZ;
            return;
        }

        double offsetY = serpent.onGround ? 0 : goalY - serpent.posY;
        BoneSerpentSteering.seek(
            serpent.motionX,
            serpent.motionY,
            serpent.motionZ,
            goalX - serpent.posX,
            offsetY,
            goalZ - serpent.posZ,
            RETURN_SPEED,
            DIVE_ACCELERATION,
            steeringResult);
        serpent.motionX = steeringResult[0];
        serpent.motionY = steeringResult[1];
        serpent.motionZ = steeringResult[2];
        updateRotationFromVelocity();
    }

    /**
     * Vanilla ground travel is driven by {@code moveForward}; RETURN_TO_LIQUID instead owns an explicit world-space
     * velocity. The entity uses this to select its collision-aware direct travel branch.
     */
    public boolean usesDirectLandMovement() {
        return state == State.RETURN_TO_LIQUID;
    }

    public void copyDirectLandVelocity(double[] result) {
        result[0] = steeringResult[0];
        result[1] = steeringResult[1];
        result[2] = steeringResult[2];
    }

    private boolean chooseDiveGoal(EntityLivingBase target) {
        double referenceX = serpent.posX;
        double referenceZ = serpent.posZ;
        if (target != null) {
            double awayX = serpent.posX - target.posX;
            double awayZ = serpent.posZ - target.posZ;
            double length = Math.sqrt(awayX * awayX + awayZ * awayZ);
            if (length > 1.0E-5D) {
                referenceX += awayX / length * 4;
                referenceZ += awayZ / length * 4;
            }
        }
        return chooseGoalAround(referenceX, referenceZ, 2, 8, true);
    }

    private boolean chooseRelocationGoal(EntityLivingBase target) {
        if (target != null && chooseGoalAround(target.posX, target.posZ, 6, 10, true)) return true;
        return chooseGoalAround(serpent.posX, serpent.posZ, 6, 10, true);
    }

    private boolean chooseShallowRecoveryGoal() {
        int firstDirection = serpent.getRNG()
            .nextInt(GOAL_DIRECTIONS);

        // Prefer a column deep enough for normal submerged pathing.
        for (int radius : SHALLOW_RECOVERY_RADII) {
            for (int attempt = 0; attempt < GOAL_DIRECTIONS; ++attempt) {
                double angle = (firstDirection + attempt) * Math.PI * 2 / GOAL_DIRECTIONS;
                double candidateX = Math.floor(serpent.posX + Math.cos(angle) * radius) + 0.5D;
                double candidateZ = Math.floor(serpent.posZ + Math.sin(angle) * radius) + 0.5D;
                double cruiseY = BoneSerpentSwimPathing.findSubmergedCruiseY(serpent, candidateX, candidateZ);
                if (Double.isNaN(cruiseY)
                    || !BoneSerpentSwimPathing.canOccupyLiquidAt(serpent, candidateX, cruiseY, candidateZ)
                    || !BoneSerpentSwimPathing.canRecoverAcrossShallowLiquid(serpent, candidateX, candidateZ)) {
                    continue;
                }
                planShallowRecovery(candidateX, candidateZ, true);
                return true;
            }
        }

        // An entirely shallow lake has no fully submerged destination. Wander smoothly along one valid route and
        // search again at its end instead of thrashing in place.
        for (int radius : SHALLOW_RECOVERY_RADII) {
            for (int attempt = 0; attempt < GOAL_DIRECTIONS; ++attempt) {
                double angle = (firstDirection + attempt) * Math.PI * 2 / GOAL_DIRECTIONS;
                double candidateX = Math.floor(serpent.posX + Math.cos(angle) * radius) + 0.5D;
                double candidateZ = Math.floor(serpent.posZ + Math.sin(angle) * radius) + 0.5D;
                if (!BoneSerpentSwimPathing.canRecoverAcrossShallowLiquid(serpent, candidateX, candidateZ)) continue;
                planShallowRecovery(candidateX, candidateZ, false);
                return true;
            }
        }
        return false;
    }

    private void planShallowRecovery(double x, double z, boolean deepDestination) {
        path = Collections.singletonList(new BoneSerpentLiquidPathfinder.Waypoint(x, serpent.posY, z));
        waypointIndex = 0;
        pathAge = 0;
        goalX = x;
        goalY = serpent.posY;
        goalZ = z;
        stallTicks = 0;
        stallSampleX = serpent.posX;
        stallSampleY = serpent.posY;
        stallSampleZ = serpent.posZ;
        shallowRecoveryGoalIsDeep = deepDestination;
    }

    private boolean chooseGoalAround(double centerX, double centerZ, int minimumRadius, int maximumRadius,
        boolean deep) {
        int firstDirection = serpent.getRNG()
            .nextInt(GOAL_DIRECTIONS);
        for (int radius : GOAL_RADII) {
            if (radius < minimumRadius || radius > maximumRadius) continue;
            for (int attempt = 0; attempt < GOAL_DIRECTIONS; ++attempt) {
                double angle = (firstDirection + attempt) * Math.PI * 2 / GOAL_DIRECTIONS;
                double candidateX = Math.floor(centerX + Math.cos(angle) * radius) + 0.5D;
                double candidateZ = Math.floor(centerZ + Math.sin(angle) * radius) + 0.5D;
                double cruiseY = BoneSerpentSwimPathing.findSubmergedCruiseY(serpent, candidateX, candidateZ);
                if (Double.isNaN(cruiseY)) continue;
                double candidateY = deep
                    ? BoneSerpentSwimPathing.findDeepestSubmergedY(serpent, candidateX, cruiseY, candidateZ, 3)
                    : cruiseY;
                if (planPath(candidateX, candidateY, candidateZ)) return true;
            }
        }
        return false;
    }

    private boolean planPath(double x, double y, double z) {
        List<BoneSerpentLiquidPathfinder.Waypoint> candidate = BoneSerpentSwimPathing
            .canSwimDirectlyTo(serpent, x, y, z)
                ? Collections.singletonList(new BoneSerpentLiquidPathfinder.Waypoint(x, y, z))
                : BoneSerpentLiquidPathfinder.findPath(serpent, x, y, z);
        if (candidate.isEmpty()) return false;
        path = candidate;
        waypointIndex = 0;
        pathAge = 0;
        goalX = x;
        goalY = y;
        goalZ = z;
        stallTicks = 0;
        stallSampleX = serpent.posX;
        stallSampleY = serpent.posY;
        stallSampleZ = serpent.posZ;
        return true;
    }

    private boolean followPath(double maximumSpeed, double maximumAcceleration) {
        if (path.isEmpty() || waypointIndex >= path.size()) return false;
        shortcutPath();
        BoneSerpentLiquidPathfinder.Waypoint waypoint = path.get(waypointIndex);
        double offsetX = waypoint.x - serpent.posX;
        double offsetY = waypoint.y - serpent.posY;
        double offsetZ = waypoint.z - serpent.posZ;
        double distanceSquared = offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ;
        if (distanceSquared <= WAYPOINT_REACHED_DISTANCE_SQUARED) {
            if (++waypointIndex >= path.size()) return false;
            waypoint = path.get(waypointIndex);
            offsetX = waypoint.x - serpent.posX;
            offsetY = waypoint.y - serpent.posY;
            offsetZ = waypoint.z - serpent.posZ;
        }

        BoneSerpentSteering.seek(
            serpent.motionX,
            serpent.motionY,
            serpent.motionZ,
            offsetX,
            offsetY,
            offsetZ,
            maximumSpeed,
            maximumAcceleration,
            steeringResult);
        serpent.motionX = steeringResult[0];
        serpent.motionY = steeringResult[1];
        serpent.motionZ = steeringResult[2];
        updateRotationFromVelocity();
        sampleStall();
        return true;
    }

    private void shortcutPath() {
        for (int candidate = path.size() - 1; candidate > waypointIndex; --candidate) {
            BoneSerpentLiquidPathfinder.Waypoint waypoint = path.get(candidate);
            if (BoneSerpentSwimPathing.canSwimDirectlyTo(serpent, waypoint.x, waypoint.y, waypoint.z)) {
                waypointIndex = candidate;
                return;
            }
        }
    }

    private void sampleStall() {
        if (stateTicks % STALL_SAMPLE_INTERVAL != 0) return;
        double movedSquared = serpent.getDistanceSq(stallSampleX, stallSampleY, stallSampleZ);
        stallSampleX = serpent.posX;
        stallSampleY = serpent.posY;
        stallSampleZ = serpent.posZ;
        stallTicks = movedSquared < 0.2D * 0.2D || serpent.isCollidedHorizontally ? stallTicks + 1 : 0;
        if (stallTicks >= 2) clearPath();
    }

    private boolean pathNeedsReplacement() {
        if (path.isEmpty() || waypointIndex >= path.size()) return true;
        double deltaX = goalX - serpent.posX;
        double deltaY = goalY - serpent.posY;
        double deltaZ = goalZ - serpent.posZ;
        return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ <= WAYPOINT_REACHED_DISTANCE_SQUARED;
    }

    private boolean launchAttackBreach(EntityLivingBase target, double deltaX, double deltaZ) {
        double distance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
        if (distance <= 1.0E-5D) return false;
        double horizontalSpeed = Math.min(0.72D, 0.36D + distance * 0.03D);
        double launchX = deltaX / distance * horizontalSpeed + serpent.motionX * 0.25D;
        double launchY = 1.05D + serpent.getRNG()
            .nextDouble() * 0.45D;
        double launchZ = deltaZ / distance * horizontalSpeed + serpent.motionZ * 0.25D;
        if (!isBreachAscentClear(launchX, launchY, launchZ)) return false;
        launchBreach(launchX, launchY, launchZ);
        return true;
    }

    private boolean launchCosmeticBreach() {
        double horizontal = Math.sqrt(serpent.motionX * serpent.motionX + serpent.motionZ * serpent.motionZ);
        double directionX;
        double directionZ;
        if (horizontal > 1.0E-5D) {
            directionX = serpent.motionX / horizontal;
            directionZ = serpent.motionZ / horizontal;
        } else {
            double yaw = serpent.rotationYaw * Math.PI / 180;
            directionX = -Math.sin(yaw);
            directionZ = Math.cos(yaw);
        }
        double launchX = directionX * 0.55D;
        double launchY = 0.8D + serpent.getRNG()
            .nextDouble() * 0.35D;
        double launchZ = directionZ * 0.55D;
        if (!isBreachAscentClear(launchX, launchY, launchZ)) return false;
        launchBreach(launchX, launchY, launchZ);
        return true;
    }

    private void launchBreach(double launchX, double launchY, double launchZ) {
        changeState(State.BREACH);
        breachLeftLiquid = false;
        serpent.motionX = launchX;
        serpent.motionY = launchY;
        serpent.motionZ = launchZ;
        serpent.isAirBorne = true;
        serpent.jumpCooldown = 80;
        serpent.setAttackLunging(true);
        updateRotationFromVelocity();
    }

    @SuppressWarnings("unchecked")
    private boolean isBreachAscentClear(double motionX, double motionY, double motionZ) {
        AxisAlignedBB bounds = serpent.boundingBox.getOffsetBoundingBox(0, 0, 0);
        for (int tick = 0; tick < MAXIMUM_BREACH_ASCENT_TICKS && motionY > 0; ++tick) {
            double allowedX = motionX;
            double allowedY = motionY;
            double allowedZ = motionZ;
            List<AxisAlignedBB> collisions = serpent.worldObj.func_147461_a(bounds.addCoord(motionX, motionY, motionZ));
            for (AxisAlignedBB collision : collisions) allowedY = collision.calculateYOffset(bounds, allowedY);
            bounds.offset(0, allowedY, 0);
            for (AxisAlignedBB collision : collisions) allowedX = collision.calculateXOffset(bounds, allowedX);
            bounds.offset(allowedX, 0, 0);
            for (AxisAlignedBB collision : collisions) allowedZ = collision.calculateZOffset(bounds, allowedZ);
            bounds.offset(0, 0, allowedZ);
            if (allowedX != motionX || allowedY != motionY || allowedZ != motionZ) return false;
            motionX *= 0.91D;
            motionY = (motionY - 0.08D) * 0.98D;
            motionZ *= 0.91D;
        }
        return true;
    }

    private boolean isBodySubmerged() {
        double cruiseY = BoneSerpentSwimPathing.findSubmergedCruiseY(serpent);
        if (Double.isNaN(cruiseY)) return false;
        double maximumY = cruiseY + BoneSerpentSwimPathing.SUBMERGED_CRUISE_DEPTH - BODY_SUBMERGENCE_CLEARANCE;
        if (serpent.boundingBox.maxY > maximumY) return false;
        for (EntityBoneSerpentPart part : serpent.getSegments()) {
            if (part.isActive() && part.boundingBox.maxY > maximumY) return false;
        }
        return true;
    }

    private boolean isDraggingTarget(EntityLivingBase target) {
        return target != null && serpent.isDragging(target);
    }

    private void steerVerticallyDown() {
        BoneSerpentSteering.seek(
            serpent.motionX,
            serpent.motionY,
            serpent.motionZ,
            0,
            -3,
            0,
            DIVE_SPEED,
            DIVE_ACCELERATION,
            steeringResult);
        serpent.motionX = steeringResult[0];
        serpent.motionY = steeringResult[1];
        serpent.motionZ = steeringResult[2];
        updateRotationFromVelocity();
    }

    private void updateRotationFromVelocity() {
        double horizontal = Math.sqrt(serpent.motionX * serpent.motionX + serpent.motionZ * serpent.motionZ);
        double length = Math.sqrt(horizontal * horizontal + serpent.motionY * serpent.motionY);
        if (horizontal > 1.0E-5D) {
            serpent.rotationYaw = (float) (Math.atan2(serpent.motionZ, serpent.motionX) * 180 / Math.PI) - 90;
            serpent.renderYawOffset = serpent.rotationYaw;
            serpent.rotationYawHead = serpent.rotationYaw;
        }
        if (length > 1.0E-5D) {
            serpent.rotationPitch = (float) (-Math.atan2(serpent.motionY, horizontal) * 180 / Math.PI);
        }
    }

    private void dampHorizontalMotion() {
        serpent.motionX *= 0.9D;
        serpent.motionZ *= 0.9D;
    }

    private double[] findNearestLiquid() {
        int originX = MathHelper.floor_double(serpent.posX);
        int originY = MathHelper.floor_double(serpent.posY);
        int originZ = MathHelper.floor_double(serpent.posZ);
        for (int radius = 1; radius <= 12; ++radius) {
            for (int xOffset = -radius; xOffset <= radius; ++xOffset) {
                for (int zOffset = -radius; zOffset <= radius; ++zOffset) {
                    if (Math.abs(xOffset) != radius && Math.abs(zOffset) != radius) continue;
                    int x = originX + xOffset;
                    int z = originZ + zOffset;
                    double cruiseY = findOpenLiquidCruiseY(x, z, originY);
                    if (!Double.isNaN(cruiseY) && hasClearDescentTo(x + 0.5D, cruiseY, z + 0.5D)
                        && BoneSerpentSwimPathing.canOccupyLiquidAt(serpent, x + 0.5D, cruiseY, z + 0.5D)) {
                        return new double[] { x + 0.5D, cruiseY, z + 0.5D };
                    }
                }
            }
        }
        return null;
    }

    private double findOpenLiquidCruiseY(int x, int z, int originY) {
        for (int y = originY + 1; y >= originY - 8; --y) {
            if (!serpent.worldObj.getBlock(x, y, z)
                .getMaterial()
                .isLiquid()) continue;
            if (serpent.worldObj.getBlock(x, y + 1, z)
                .getMaterial()
                .isLiquid()) continue;
            if (serpent.worldObj.getBlock(x, y + 1, z)
                .getCollisionBoundingBoxFromPool(serpent.worldObj, x, y + 1, z) != null) return Double.NaN;
            return y + 1 - BoneSerpentSwimPathing.SUBMERGED_CRUISE_DEPTH;
        }
        return Double.NaN;
    }

    private boolean hasClearDescentTo(double x, double cruiseY, double z) {
        AxisAlignedBB entryBounds = serpent.boundingBox.getOffsetBoundingBox(x - serpent.posX, 0, z - serpent.posZ);
        return serpent.worldObj.func_147461_a(entryBounds.addCoord(0, cruiseY - serpent.posY, 0))
            .isEmpty();
    }

    private void changeState(State next) {
        if (state == next) return;
        state = next;
        stateTicks = 0;
        pathAge = 0;
        submergedTicks = 0;
        stallTicks = 0;
        hasReturnGoal = false;
        lastReturnGoalSearchFailed = false;
        clearPath();
        if (next == State.RETURN_TO_LIQUID) serpent.mobrewind$beginTailRecoveryTrace();
        if (next != State.BREACH) serpent.setAttackLunging(false);
    }

    private void clearPath() {
        path = Collections.emptyList();
        waypointIndex = 0;
        shallowRecoveryGoalIsDeep = false;
    }

    private int nextIdleBreachCooldown() {
        return 160 + serpent.getRNG()
            .nextInt(240);
    }

    private void recordState() {
        serpent.mobrewind$recordPursuitDebugState(
            state.name()
                .toLowerCase());
    }

    public String mobrewind$getDebugState() {
        return "state=" + state.name()
            .toLowerCase()
            + ",stateTicks="
            + stateTicks
            + ",path="
            + waypointIndex
            + '/'
            + path.size()
            + ",pathAge="
            + pathAge
            + ",stall="
            + stallTicks
            + ",returnGoal="
            + hasReturnGoal
            + ",returnSearchFailed="
            + lastReturnGoalSearchFailed
            + ",goal=("
            + rounded(goalX)
            + ','
            + rounded(goalY)
            + ','
            + rounded(goalZ)
            + "),control=("
            + rounded(steeringResult[0])
            + ','
            + rounded(steeringResult[1])
            + ','
            + rounded(steeringResult[2])
            + ')';
    }

    private static double rounded(double value) {
        return Math.round(value * 100) / 100D;
    }

    private enum State {
        IDLE,
        STALK,
        BREACH,
        DIVE,
        RELOCATE,
        RETURN_TO_LIQUID
    }
}

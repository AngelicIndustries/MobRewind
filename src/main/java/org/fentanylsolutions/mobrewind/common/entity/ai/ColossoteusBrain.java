package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.mobrewind.common.entity.ColossoteusBoatCombat;
import org.fentanylsolutions.mobrewind.common.entity.EntityColossoteus;
import org.fentanylsolutions.mobrewind.common.entity.EntityColossoteusSonar;

/**
 * The whole Colossoteus behaviour as one flat state machine. Each tick it validates its target, then runs
 * exactly one phase. Nothing here persists to the save: on reload the mob starts in WANDER and re-decides.
 */
public final class ColossoteusBrain extends EntityAIBase {

    public enum Phase {
        WANDER,
        PURSUE,
        SONAR,
        LUNGE,
        RETREAT
    }

    private final EntityColossoteus mob;
    private final ColossoteusCombatRules.RangedPressure pressure = new ColossoteusCombatRules.RangedPressure();

    private Phase phase = Phase.WANDER;
    private int phaseTicks;
    private int sonarCooldown, sonarWindup, sonarAim, biteCooldown;
    private int wanderTicks, pathTicks, pathFails;

    private EntityLivingBase shooter;
    private Vec3 threat;
    private double retreatRange;
    private int retreatTicks, reengageTicks, quietTicks;

    private Vec3 lungeStrike, lungeAnchor;
    private boolean lungeBit, lungeWithdraw;

    public ColossoteusBrain(EntityColossoteus mob) {
        this.mob = mob;
        setMutexBits(7);
    }

    public Phase phase() {
        return phase;
    }

    public boolean lunging() {
        return phase == Phase.LUNGE;
    }

    public int sonarCooldown() {
        return sonarCooldown;
    }

    public void setSonarCooldown(int cooldown) {
        sonarCooldown = MathHelper.clamp_int(cooldown, 0, ColossoteusCombatRules.SONAR_COOLDOWN);
    }

    @Override
    public boolean shouldExecute() {
        return !mob.isNoAI() && mob.isEntityAlive();
    }

    @Override
    public boolean continueExecuting() {
        return shouldExecute();
    }

    @Override
    public void resetTask() {
        hold();
        phase = Phase.WANDER;
    }

    // ---- main loop --------------------------------------------------------

    @Override
    public void updateTask() {
        phaseTicks++;
        if (sonarCooldown > 0) sonarCooldown--;
        if (biteCooldown > 0) biteCooldown--;
        if (reengageTicks > 0) reengageTicks--;
        if (quietTicks < ColossoteusCombatRules.RETREAT_TIME) quietTicks++;

        EntityLivingBase target = resolveTarget();

        // Highest priority (except mid-leap): if the body is in water too shallow to submerge — e.g. beached
        // on a shelf after a lunge — abandon everything and swim to the nearest deep water. This unbeaches it
        // and keeps the trunk out of the shallows where it would otherwise sit on the surface.
        if (phase != Phase.LUNGE && beachedShallow()) {
            mob.mover()
                .depth(ColossoteusMover.Depth.DEEP);
            if (mob.getNavigator()
                .noPath() || --pathTicks <= 0) {
                pathTicks = 10;
                if (!escapeShallows()) mob.traceCombat("ESCAPE_SHALLOWS", "no water column within 28 blocks");
            }
            return;
        }

        if (phase == Phase.RETREAT) {
            retreat();
            return;
        }
        if (phase == Phase.LUNGE) {
            lunge(target);
            return;
        }
        if (phase == Phase.SONAR) {
            sonar(target);
            return;
        }
        if (target == null) {
            wander();
            return;
        }
        pursue(target);
    }

    /** Keep, refresh, or drop the attack target; fold the returning shooter back in after a retreat. */
    private EntityLivingBase resolveTarget() {
        if (reengageTicks > 0 && eligible(shooter) && mob.getDistanceSqToEntity(shooter) <= 256 * 256)
            mob.setAttackTarget(shooter);
        EntityLivingBase target = mob.getAttackTarget();
        if (target == null) return null;
        double drop = reengageTicks > 0 && target == shooter ? 256 * 256 : 64 * 64;
        if (!eligible(target) || target == mob || mob.getDistanceSqToEntity(target) > drop) {
            mob.setAttackTarget(null);
            return null;
        }
        return target;
    }

    // ---- WANDER -----------------------------------------------------------

    private void wander() {
        setPhase(Phase.WANDER);
        mob.mover()
            .depth(ColossoteusMover.Depth.DEEP);
        if (mob.getActionAnimation() == 0 && mob.getRNG()
            .nextFloat() < .001F) mob.roar(
                mob.getRNG()
                    .nextBoolean());
        if (--wanderTicks > 0) return;
        wanderTicks = 40;
        WaterPathNavigator nav = (WaterPathNavigator) mob.getNavigator();
        for (int attempt = 0; attempt < 10; attempt++) {
            double x = mob.posX + mob.getRNG()
                .nextInt(49) - 24, z = mob.posZ
                    + mob.getRNG()
                        .nextInt(49)
                    - 24;
            double y = mob.posY + mob.getRNG()
                .nextInt(13) - 6;
            if (nav.clearWater(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z))
                && nav.tryMoveToXYZ(x, y, z, 1)) break;
        }
    }

    // ---- PURSUE / dispatch ------------------------------------------------

    private void pursue(EntityLivingBase target) {
        setPhase(Phase.PURSUE);
        if (mob.ticksExisted % 20 == 0 && mob.getRNG()
            .nextFloat() < .05F) mob.breakFragileBlocks();
        double horizontal = horizontalTo(target);

        if (ColossoteusBoatCombat.aquatic(target)) {
            boolean close = horizontal < 12;
            mob.mover()
                .depth(close ? ColossoteusMover.Depth.ENGAGE : ColossoteusMover.Depth.DEEP);
            if (mob.mouthDistanceSq(target) <= 25 && mob.canEntityBeSeen(target)) {
                hold();
                faceTarget(target);
                if (biteCooldown == 0 && mob.bite(target, 25)) biteCooldown = 20;
                return;
            }
            if (canSonar(target)) {
                enterSonar();
                return;
            }
            swimTo(target);
            return;
        }

        // Dry shore target: close in through deep water, rising toward the surface as it nears, then breach
        // head-first at a steep angle. It stays as deep as the water allows on the way in.
        // Ambush: hold fully submerged (DEEP) while waiting. Never rise toward the surface for a dry player —
        // the only time it comes up is the lunge, triggered once they're within range or step into the water.
        mob.mover()
            .depth(ColossoteusMover.Depth.DEEP);
        if (lungeReady(target)) {
            enterLunge(target);
            return;
        }
        approachStandoff(target);
    }

    /**
     * Move to the deepest reachable water column within lunge range of a shore target, from which the head
     * can breach. Recomputed at most every {@code pathTicks}. If none exists (player too far inland from any
     * water the body fits in), hold position in deep water facing them rather than beaching the trunk.
     */
    private void approachStandoff(EntityLivingBase target) {
        if (!mob.getNavigator()
            .noPath() && --pathTicks > 0) return;
        pathTicks = 10;
        Vec3 standoff = deepStandoff(target);
        if (standoff != null && mob.getNavigator()
            .tryMoveToXYZ(standoff.xCoord, standoff.yCoord, standoff.zCoord, 1)) {
            pathFails = 0;
            return;
        }
        // No deep standoff in lunge range: keep closing toward the shore player (nearest water it fits in)
        // rather than holding out at range. Only give up if genuinely unreachable for a while.
        if (mob.getNavigator()
            .tryMoveToEntityLiving(target, 1) || mob.approachWater(target.posX, target.posY, target.posZ)) {
            pathFails = 0;
            return;
        }
        // Can't get any closer this tick: sit steady facing them (aimed for a lunge), give up only if it
        // stays unreachable for a while.
        hold();
        faceTarget(target);
        if (++pathFails >= 6) {
            pathFails = 0;
            mob.setAttackTarget(null);
            setPhase(Phase.WANDER);
        }
    }

    /** True when the root sits too near the surface to submerge the body (shallow water or beached). */
    private boolean beachedShallow() {
        double surface = mob.mover()
            .surfaceAt(mob.posX, mob.posZ);
        if (Double.isFinite(surface) && mob.posY > surface - 5) return true;
        // Also: resting on terrain well ABOVE the depth it wants (e.g. parked on a shelf at surface-6 after a
        // lunge). It can't sink through rock, so it would otherwise lie there flat with its head exposed.
        return mob.isCollidedVertically && mob.posY > mob.mover()
            .waterCeiling() + 2;
    }

    /** Path to the nearest column deep enough to submerge the body. Returns false if none is in range. */
    private boolean escapeShallows() {
        WaterPathNavigator nav = (WaterPathNavigator) mob.getNavigator();
        int span = MathHelper.ceiling_float_int(mob.height);
        Vec3 best = null;
        double bestDist = Double.MAX_VALUE;
        for (int r = 4; r <= 28; r += 4) for (int a = 0; a < 12; a++) {
            double ang = a * Math.PI / 6;
            int bx = MathHelper.floor_double(mob.posX + Math.cos(ang) * r);
            int bz = MathHelper.floor_double(mob.posZ + Math.sin(ang) * r);
            double surf = mob.mover()
                .surfaceAt(bx + .5, bz + .5);
            if (!Double.isFinite(surf)) continue;
            int y = MathHelper.floor_double(surf) - span - 4; // a genuinely submerged root
            // Only require the column itself to be water here: a beached mob's own spot is never a valid
            // path node, so demanding a routable endpoint would leave it with nowhere to aim.
            if (y < 2 || !mob.worldObj.blockExists(bx, y, bz)
                || mob.worldObj.getBlock(bx, y, bz)
                    .getMaterial() != net.minecraft.block.material.Material.water)
                continue;
            double d = mob.getDistanceSq(bx + .5, y, bz + .5);
            if (d < bestDist) {
                bestDist = d;
                best = Vec3.createVectorHelper(bx + .5, y, bz + .5);
            }
        }
        if (best == null) return false;
        // Prefer a real route. When the navigator can't leave a shelf (its start node is invalid there),
        // drive the mover straight at the deep water instead: the collider slides off the ledge and sinks.
        if (nav.tryMoveToXYZ(best.xCoord, best.yCoord, best.zCoord, 1)) return true;
        mob.mover()
            .setMoveTo(best.xCoord, best.yCoord, best.zCoord, 1);
        return true;
    }

    private Vec3 deepStandoff(EntityLivingBase target) {
        WaterPathNavigator nav = (WaterPathNavigator) mob.getNavigator();
        Vec3 best = null;
        double bestScore = -Double.MAX_VALUE;
        int span = MathHelper.ceiling_float_int(mob.height);
        for (int r = 5; r <= (int) ColossoteusCombatRules.LUNGE_STANDOFF; r++) for (int a = 0; a < 12; a++) {
            double ang = a * Math.PI / 6;
            int bx = MathHelper.floor_double(target.posX + Math.cos(ang) * r);
            int bz = MathHelper.floor_double(target.posZ + Math.sin(ang) * r);
            double surface = mob.mover()
                .surfaceAt(bx + .5, bz + .5);
            if (!Double.isFinite(surface)) continue;
            int y = Integer.MIN_VALUE;
            for (int off : new int[] { 2, 3, 4, 1, 0 }) { // prefer a submerged standoff, fall back to shallower
                int cy = MathHelper.floor_double(surface) - span - off;
                if (cy >= 2 && nav.clearWater(bx, cy, bz)) {
                    y = cy;
                    break;
                }
            }
            if (y == Integer.MIN_VALUE) continue;
            if (mob.worldObj.rayTraceBlocks(
                Vec3.createVectorHelper(bx + .5, y + mob.getEyeHeight(), bz + .5),
                Vec3.createVectorHelper(target.posX, target.posY + target.getEyeHeight(), target.posZ),
                false) != null) continue; // no line of sight to the shore target
            // Prefer the most submerged column (tail stays hidden), then the closest to the mob.
            double score = (surface - (y + mob.height)) * 4 - Math.sqrt(mob.getDistanceSq(bx + .5, y, bz + .5));
            if (score > bestScore) {
                bestScore = score;
                best = Vec3.createVectorHelper(bx + .5, y, bz + .5);
            }
        }
        return best;
    }

    private void swimTo(EntityLivingBase target) {
        if (!mob.getNavigator()
            .noPath() && pathTicks-- > 0) return;
        pathTicks = 10;
        if (mob.getNavigator()
            .tryMoveToEntityLiving(target, 1) || mob.approachWater(target.posX, target.posY, target.posZ)) {
            pathFails = 0;
            return;
        }
        // Unreachable target (e.g. a squid wedged in a seabed pocket the giant can't enter). Don't freeze
        // in place forever; drop it after a couple of seconds so WANDER moves us and we re-acquire.
        if (++pathFails >= 4) {
            pathFails = 0;
            mob.setAttackTarget(null);
            setPhase(Phase.WANDER);
        }
    }

    // ---- SONAR ------------------------------------------------------------

    private boolean canSonar(EntityLivingBase target) {
        if (sonarCooldown > 0 || !mob.isInWater() || !ColossoteusBoatCombat.aquatic(target)) return false;
        double distSq = mob.getDistanceSqToEntity(target);
        if (distSq <= ColossoteusCombatRules.SONAR_MIN * ColossoteusCombatRules.SONAR_MIN
            || distSq >= ColossoteusCombatRules.SONAR_RANGE * ColossoteusCombatRules.SONAR_RANGE) return false;
        double dy = ColossoteusBoatCombat.aimY(target) - mob.posY - 2.5;
        return ColossoteusCombatRules.sonarPitchReachable(dy, horizontalTo(target)) && mob.canEntityBeSeen(target);
    }

    private void enterSonar() {
        setPhase(Phase.SONAR);
        sonarWindup = ColossoteusCombatRules.SONAR_CHARGE;
        sonarAim = 0;
        // Drop the A* path: during the charge we steer straight at the target ourselves each tick, and a
        // live path would keep overriding that heading with its own waypoint.
        mob.getNavigator()
            .clearPathEntity();
        mob.mover()
            .depth(ColossoteusMover.Depth.ENGAGE);
    }

    private void sonar(EntityLivingBase target) {
        mob.mover()
            .depth(ColossoteusMover.Depth.ENGAGE);
        if (target == null || !canSonar(target) || ++sonarAim > ColossoteusCombatRules.SONAR_AIM_TIMEOUT) {
            sonarWindup = sonarAim = 0;
            mob.mover()
                .aim(null);
            setPhase(Phase.PURSUE);
            return;
        }
        // Keep chasing while charging. A stationary windup let a .4 b/t boat pull away from a faster hunter
        // every few seconds. Swim straight at the target (so heading == aim) and raise the nose to the firing
        // pitch; the pulse still leaves along the facing, so it only fires once the cone is satisfied.
        double dx = target.posX - mob.posX, dz = target.posZ - mob.posZ;
        mob.mover()
            .setMoveTo(target.posX, mob.posY, target.posZ, 1);
        mob.mover()
            .aim(
                ColossoteusCombatRules.bodyPitch(
                    ColossoteusBoatCombat.aimY(target) - mob.posY - 2.5,
                    Math.sqrt(dx * dx + dz * dz),
                    false));
        if (!aimedAt(target)) {
            sonarWindup = ColossoteusCombatRules.SONAR_CHARGE;
            return;
        }
        if (--sonarWindup > 0) return;
        fireSonar();
        sonarCooldown = ColossoteusCombatRules.SONAR_COOLDOWN;
        mob.mover()
            .aim(null);
        setPhase(Phase.PURSUE);
    }

    private void fireSonar() {
        EntityColossoteusSonar beam = new EntityColossoteusSonar(mob.worldObj, mob);
        if (mob.worldObj.spawnEntityInWorld(beam)) {
            mob.playSound("thalassophobia:entity.colossoteus.shoot", 3, 1);
            mob.playAction(EntityColossoteus.SONAR, 16);
            mob.traceCombat("SONAR_FIRE", "yaw=" + mob.rotationYaw + " pitch=" + mob.rotationPitch);
        }
    }

    private boolean aimedAt(EntityLivingBase target) {
        return target != null && ColossoteusCombatRules.sonarAligned(
            target.posX - mob.posX,
            ColossoteusBoatCombat.aimY(target) - mob.posY - 2.5,
            target.posZ - mob.posZ,
            mob.rotationYaw,
            mob.rotationPitch);
    }

    // ---- LUNGE (shore bite) ----------------------------------------------

    private boolean lungeReady(EntityLivingBase target) {
        if (!mob.isInWater() || biteCooldown > 0 || horizontalTo(target) > ColossoteusCombatRules.LUNGE_STANDOFF)
            return false;
        double surface = mob.mover()
            .surface();
        if (!Double.isFinite(surface) || surface - mob.posY > 14) return false; // striking from the deep cruise depth
        // Only leap when already roughly facing them, so the breach drives up-and-at the player instead of
        // wasting the launch turning; it lines up first while holding/approaching.
        double dx = target.posX - mob.posX, dz = target.posZ - mob.posZ;
        float want = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        if (Math.abs(MathHelper.wrapAngleTo180_float(want - mob.rotationYaw)) > 40) return false;
        // A steep breach lifts the jaws to roughly surface + SHORE_REACH, so it can hit a sea-level shore
        // player even from well below. Only commit to targets that breach can actually reach.
        return target.posY >= surface - 4 && target.posY <= surface + ColossoteusCombatRules.SHORE_REACH
            && mob.canEntityBeSeen(target);
    }

    private void enterLunge(EntityLivingBase target) {
        // Navigation runs after the brain and would overwrite the strike/withdrawal destinations with
        // the previous pursuit waypoint. The lunge owns steering until it returns to its anchor.
        hold();
        setPhase(Phase.LUNGE);
        lungeBit = lungeWithdraw = false;
        // Switch to the breach ceiling FIRST so the upward launch below isn't clamped to the deeper
        // cruise/engage ceiling (which zeroed it and killed every leap).
        mob.mover()
            .depth(ColossoteusMover.Depth.BREACH);
        // Remember the deep-water spot we launch from, so we can dive back to it after the leap.
        lungeAnchor = Vec3.createVectorHelper(mob.posX, mob.posY, mob.posZ);
        double surface = mob.mover()
            .surface();
        double dx = target.posX - mob.posX, dz = target.posZ - mob.posZ;
        double length = Math.max(.001, Math.sqrt(dx * dx + dz * dz));
        double reach = Math.min(ColossoteusCombatRules.MAX_SURGE, Math.max(.5, length - 1));
        // Aim the root just under the surface (the mover clamps it there); the steep rig lifts the head out.
        double top = Double.isFinite(surface) ? surface - ColossoteusCombatRules.BREACH_DEPTH : mob.posY + 4;
        lungeStrike = Vec3.createVectorHelper(mob.posX + dx / length * reach, top, mob.posZ + dz / length * reach);
        mob.mover()
            .setMoveTo(lungeStrike.xCoord, lungeStrike.yCoord, lungeStrike.zCoord, 1);
        mob.playAction(EntityColossoteus.BITE, ColossoteusCombatRules.LUNGE);
        mob.rotationPitch = -50; // rear up hard from the very first tick so the breach is steep, never flat
        mob.motionY = Math.max(mob.motionY, .5); // a gentle pop; the root only rises to just under the surface
        mob.motionX += dx / length * .2; // small forward nudge, kept minimal so the leap stays steep
        mob.motionZ += dz / length * .2;
        mob.traceCombat("LUNGE_START", "surface=" + surface + " strike=" + lungeStrike);
    }

    private void lunge(EntityLivingBase target) {
        if (!lungeWithdraw) {
            mob.mover()
                .depth(ColossoteusMover.Depth.BREACH);
            if (lungeStrike != null) mob.mover()
                .setMoveTo(lungeStrike.xCoord, lungeStrike.yCoord, lungeStrike.zCoord, 1);
            if (!lungeBit && target != null
                && phaseTicks >= 5
                && ColossoteusCombatRules.inBiteArc(
                    target.posX - mob.mouthX(),
                    target.posY - mob.mouthY(),
                    target.posZ - mob.mouthZ(),
                    mob.rotationYaw)) {
                lungeBit = true;
                mob.bite(target, ColossoteusCombatRules.SHORE_REACH * ColossoteusCombatRules.SHORE_REACH);
            }
            boolean apex = lungeStrike != null && mob.posY >= lungeStrike.yCoord - .5;
            if (lungeBit || apex || phaseTicks >= ColossoteusCombatRules.LUNGE) {
                lungeWithdraw = true;
                phaseTicks = 0;
                mob.traceCombat("LUNGE_WITHDRAW", "bit=" + lungeBit);
            }
            return;
        }
        // Withdraw: dive back to the deep-water launch spot, then resume the hunt.
        mob.mover()
            .depth(ColossoteusMover.Depth.DEEP);
        if (lungeAnchor != null) mob.mover()
            .setMoveTo(lungeAnchor.xCoord, lungeAnchor.yCoord, lungeAnchor.zCoord, 1);
        if (phaseTicks >= 25 || lungeAnchor != null
            && mob.getDistanceSq(lungeAnchor.xCoord, lungeAnchor.yCoord, lungeAnchor.zCoord) < 4) {
            biteCooldown = 40;
            hold();
            mob.mover()
                .depth(ColossoteusMover.Depth.DEEP);
            setPhase(Phase.PURSUE);
        }
    }

    // ---- RETREAT (ranged-pressure flee) ----------------------------------

    /** Called from the entity's damage path for every accepted, damaging projectile hit. */
    public void rangedHit(EntityLivingBase attacker) {
        if (mob.isNoAI() || attacker == mob || !eligible(attacker)) return;
        shooter = attacker;
        threat = Vec3.createVectorHelper(attacker.posX, attacker.posY, attacker.posZ);
        quietTicks = 0;
        // A foe that closes into the water gets a fight, not another flee. This is the "enters water" return.
        if (ColossoteusCombatRules
            .swimmerEndsRetreat(true, ColossoteusBoatCombat.aquatic(attacker), mob.getDistanceSqToEntity(attacker))) {
            pressure.reset();
            if (phase == Phase.RETREAT) finishRetreat();
            else {
                reengageTicks = ColossoteusCombatRules.REENGAGE_TIME;
                mob.setAttackTarget(attacker);
            }
            return;
        }
        if (phase == Phase.RETREAT) {
            retreatRange = Math.min(128, Math.max(retreatRange + 16, distanceTo(threat) + 24));
            retreatTicks = ColossoteusCombatRules.RETREAT_TIME;
            return;
        }
        if (pressure.record(mob.worldObj.getTotalWorldTime())) enterRetreat();
    }

    private void enterRetreat() {
        setPhase(Phase.RETREAT);
        reengageTicks = 0;
        cancelSonar();
        hold();
        mob.mover()
            .depth(ColossoteusMover.Depth.DEEP);
        retreatTicks = ColossoteusCombatRules.RETREAT_TIME;
        retreatRange = threat == null ? ColossoteusCombatRules.SAFE_RANGE
            : Math.max(ColossoteusCombatRules.SAFE_RANGE, distanceTo(threat) + 24);
        mob.traceCombat("RETREAT_START", "range=" + retreatRange);
    }

    private void retreat() {
        mob.mover()
            .depth(ColossoteusMover.Depth.DEEP);
        if (eligible(shooter)) {
            threat = Vec3.createVectorHelper(shooter.posX, shooter.posY, shooter.posZ);
            if (ColossoteusBoatCombat.aquatic(shooter) && mob.getDistanceSqToEntity(shooter)
                <= ColossoteusCombatRules.REENGAGE_REACH * ColossoteusCombatRules.REENGAGE_REACH) {
                finishRetreat();
                return;
            }
        }
        if (--retreatTicks <= 0 || threat == null) {
            finishRetreat();
            return;
        }
        double distSq = mob.getDistanceSq(threat.xCoord, threat.yCoord, threat.zCoord);
        if (distSq >= retreatRange * retreatRange && quietTicks >= 40) {
            hold();
            return;
        }
        if (!mob.getNavigator()
            .noPath()) {
            pathTicks = 0;
            return;
        }
        if (--pathTicks > 0) return;
        pathTicks = 20;
        double away = Math.atan2(mob.posZ - threat.zCoord, mob.posX - threat.xCoord);
        WaterPathNavigator nav = (WaterPathNavigator) mob.getNavigator();
        for (int radius : new int[] { 28, 20, 12 }) for (int offset : new int[] { 0, -2, 2, -4, 4 }) {
            double angle = away + offset * Math.PI / 8;
            double x = mob.posX + Math.cos(angle) * radius, z = mob.posZ + Math.sin(angle) * radius;
            for (int down : new int[] { 4, 0, 8 }) {
                double y = mob.posY - down;
                if (nav.clearWater(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z))
                    && nav.tryMoveToXYZ(x, y, z, 1)) return;
            }
        }
    }

    private void finishRetreat() {
        pressure.reset();
        retreatTicks = 0;
        reengageTicks = ColossoteusCombatRules.REENGAGE_TIME;
        if (eligible(shooter)) mob.setAttackTarget(shooter);
        hold();
        setPhase(Phase.PURSUE);
        mob.traceCombat("RETREAT_END", "shooter=" + (shooter == null ? -1 : shooter.getEntityId()));
    }

    public void cancelSonar() {
        if (sonarWindup > 0) sonarCooldown = Math.max(40, sonarCooldown);
        sonarWindup = sonarAim = 0;
    }

    // ---- shared helpers ---------------------------------------------------

    private void setPhase(Phase next) {
        if (phase == next) return;
        phase = next;
        phaseTicks = 0;
        pathTicks = 0;
        mob.traceCombat("PHASE", next.toString());
    }

    private void faceTarget(EntityLivingBase target) {
        double dx = target.posX - mob.posX, dz = target.posZ - mob.posZ;
        if (dx * dx + dz * dz < .001) return;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        float pitch;
        if (ColossoteusBoatCombat.aquatic(target)) {
            pitch = ColossoteusCombatRules
                .bodyPitch(ColossoteusBoatCombat.aimY(target) - mob.posY - 2.5, horizontal, false);
        } else {
            // Shore target: ambush. Stay level and fully hidden while it waits; the steep rear-up happens only
            // inside the lunge itself, so nothing breaks the surface until it strikes.
            pitch = 0;
        }
        mob.mover()
            .face(yaw, pitch);
    }

    private void hold() {
        mob.getNavigator()
            .clearPathEntity();
        mob.mover()
            .stop();
    }

    private double horizontalTo(Entity target) {
        double dx = target.posX - mob.posX, dz = target.posZ - mob.posZ;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private double distanceTo(Vec3 point) {
        return Math.sqrt(mob.getDistanceSq(point.xCoord, point.yCoord, point.zCoord));
    }

    private boolean eligible(EntityLivingBase target) {
        return target != null && target.worldObj == mob.worldObj
            && target.isEntityAlive()
            && (!(target instanceof EntityPlayer) || !((EntityPlayer) target).capabilities.isCreativeMode);
    }

    public String diagnosticState() {
        return "phase=" + phase
            + " phaseTicks="
            + phaseTicks
            + " sonarWindup="
            + sonarWindup
            + " sonarCooldown="
            + sonarCooldown
            + " biteCooldown="
            + biteCooldown
            + " retreatTicks="
            + retreatTicks
            + " reengage="
            + reengageTicks
            + " retreatRange="
            + retreatRange
            + " shooter="
            + mob.diagnostics.subject(shooter);
    }
}

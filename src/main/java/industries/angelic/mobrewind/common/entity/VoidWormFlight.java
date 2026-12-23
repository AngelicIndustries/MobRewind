/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.mobrewind.api.voidworm.VoidWormActionEvent.Kind;
import industries.angelic.mobrewind.api.voidworm.VoidWormRegistry;
import industries.angelic.mobrewind.config.MobConfig;
import industries.angelic.mobrewind.mixins.early.minecraft.AccessorVoidWormDragonDamage;

/**
 * The void worm's flight, for its brain: half-rate original attack decisions and full-rate single-owner flight
 * steering. All queries are loaded-only.
 */
final class VoidWormFlight {

    enum Mode {
        CIRCLE,
        SLAM_RISE,
        SLAM_FALL
    }

    private final EntityVoidWorm head;
    double vx, vy, vz;

    void beginStep() {
        vx = head.motionX;
        vy = head.motionY;
        vz = head.motionZ;
    }

    private Mode mode = Mode.CIRCLE;
    private int modeTicks, maxCircleTime, acquireTime, wanderTime, breakTime;
    private EntityLivingBase previousTarget;
    private Vec3 destination;
    private boolean acting;
    private EntityVoidPortal portalTarget;
    private java.util.UUID portalId;
    private int portalCooldown, idlePortalTime, stillTicks;
    private double sampledX, sampledY, sampledZ;
    private boolean sampledPosition;

    VoidWormFlight(EntityVoidWorm head) {
        this.head = head;
        maxCircleTime = 60 + head.getRNG()
            .nextInt(200);
        idlePortalTime = 200 + head.getRNG()
            .nextInt(800);
    }

    String mode() {
        return mode.name();
    }

    void stop() {
        destination = null;
        previousTarget = null;
        resetPortal();
    }

    void resetPortal() {
        portalTarget = null;
        portalId = null;
        stillTicks = 0;
        sampledPosition = false;
        head.noClip = false;
        destination = null;
    }

    /** Whether its brain may act this tick: alive, its AI on, and not passing through a portal. */
    boolean mayAct() {
        return head.isEntityAlive() && !head.isNoAI() && head.getPortalTicks() <= 0;
    }

    /**
     * Its upkeep each tick, before its goals: it drops a target that is gone, looks for one every second, starts its
     * attack over when its target changes, opens portals, and out of a portal rises a little and breaks foliage.
     */
    void upkeep() {
        if (acting || !mayAct()) return;
        acting = true;
        try {
            if (breakTime > 0) breakTime--;
            EntityLivingBase target = head.getAttackTarget();
            if (!validTarget(target)) head.setAttackTarget(target = null);
            if (--acquireTime <= 0) {
                acquireTime = 20;
                if (target == null) acquire();
                target = head.getAttackTarget();
            }
            if (target != previousTarget) {
                mode = Mode.CIRCLE;
                modeTicks = 0;
                maxCircleTime = 60 + head.getRNG()
                    .nextInt(200);
                destination = null;
                previousTarget = target;
            }
            tickPortals(target);
            if (portalTarget == null) {
                head.noClip = false;
                head.motionY += .01;
                breakFoliage();
            }
        } finally {
            acting = false;
        }
    }

    boolean inPortal() {
        return portalTarget != null;
    }

    boolean hasTarget() {
        return validTarget(head.getAttackTarget());
    }

    /** Alex's Mobs' {@code AIEnterPortal}: it flies straight into the portal it opened, through blocks. */
    void enterPortal() {
        if (portalTarget == null) return;
        head.noClip = true;
        double dx = portalTarget.posX - head.posX, dy = portalTarget.posY - (head.posY + head.height * .5),
            dz = portalTarget.posZ - head.posZ;
        double length = Math.max(1, Math.sqrt(dx * dx + dy * dy + dz * dz));
        vx += dx / length * .4;
        vy += dy / length * .4;
        vz += dz / length * .4;
    }

    /** Alex's Mobs' {@code AIAttack}: its circling, spitting and slams, decided every other tick, and its drive. */
    void attack() {
        EntityLivingBase target = head.getAttackTarget();
        if (acting || !validTarget(target)) return;
        acting = true;
        try {
            if (head.ticksExisted % 2 == 0) attack(target);
            if (destination != null) drive(destination, mode == Mode.SLAM_FALL ? 2 : 1);
        } finally {
            acting = false;
        }
    }

    /** Alex's Mobs' {@code AIFlyIdle}: it flies to spots around it, the next every second or within 20 blocks. */
    void idle() {
        if (acting) return;
        acting = true;
        try {
            if (--wanderTime <= 0 || destination != null && distance(destination) < 20) {
                wanderTime = 20;
                destination = pointAround(head, 1);
            }
            if (destination != null) drive(destination, 1);
        } finally {
            acting = false;
        }
    }

    private void tickPortals(EntityLivingBase target) {
        if (portalCooldown > 0) portalCooldown--;
        if (idlePortalTime > 0) idlePortalTime--;
        if (portalTarget == null && portalId != null) {
            for (Object o : head.worldObj.loadedEntityList)
                if (o instanceof EntityVoidPortal && portalId.equals(((Entity) o).getUniqueID())) {
                    portalTarget = (EntityVoidPortal) o;
                    break;
                }
            if (portalTarget == null) portalId = null;
        }
        if (portalTarget != null && (portalTarget.isDead || !portalTarget.isPublished()
            || portalTarget.getLifespan() < 5
            || head.worldObj.getEntityByID(portalTarget.getEntityId()) != portalTarget)) resetPortal();
        if (portalTarget != null) return;
        double dx = head.posX - sampledX, dy = head.posY - sampledY, dz = head.posZ - sampledZ;
        stillTicks = sampledPosition && Math.abs(dx) < .01 && Math.abs(dy) < .01 && Math.abs(dz) < .01
            ? Math.min(100, stillTicks + 1)
            : 0;
        sampledX = head.posX;
        sampledY = head.posY;
        sampledZ = head.posZ;
        sampledPosition = true;
        if (stillTicks > 40 && portalCooldown == 0) {
            Vec3 to = target != null ? Vec3.createVectorHelper(
                target.posX + head.getRNG()
                    .nextInt(8) - 4,
                target.posY + 2
                    + head.getRNG()
                        .nextInt(3),
                target.posZ + head.getRNG()
                    .nextInt(8) - 4)
                : randomPortalPoint();
            if (to != null) createPortal(to, -1, 300);
        }
        if (portalTarget == null && portalCooldown == 0
            && target != null
            && head.ticksExisted % 2 == 0
            && head.getRNG()
                .nextInt(100) == 0
            && !clearLine(target.posX, target.posY + target.getEyeHeight(), target.posZ)) {
            if (createPortal(Vec3.createVectorHelper(target.posX, target.boundingBox.maxY + .1, target.posZ), 1, 50))
                mode = Mode.SLAM_FALL;
        }
        if (portalTarget == null && idlePortalTime <= 0
            && head.getRNG()
                .nextInt(100) == 0) {
            Vec3 to = randomPortalPoint();
            if (to != null) createPortal(to, -1, 300);
            idlePortalTime = 200 + head.getRNG()
                .nextInt(1000);
        }
    }

    private Vec3 randomPortalPoint() {
        Vec3 result = null;
        for (int tries = 0; tries < 15; tries++) {
            int x = MathHelper.floor_double(head.posX) + head.getRNG()
                .nextInt(60) - 30;
            int z = MathHelper.floor_double(head.posZ) + head.getRNG()
                .nextInt(60) - 30;
            if (!VoidWormRegistry.loaded(head.worldObj, x, 1, z)) continue;
            int y = head.worldObj.getHeightValue(x, z);
            y += y < 10 ? 50 + head.getRNG()
                .nextInt(50)
                : head.getRNG()
                    .nextInt(30);
            if (VoidWormRegistry.loaded(head.worldObj, x, y, z) && head.worldObj.isAirBlock(x, y, z))
                result = Vec3.createVectorHelper(x + .5, y, z + .5);
        }
        return result;
    }

    private boolean createPortal(Vec3 to, int outFace, int cooldown) {
        Vec3 look = head.getLookVec();
        Vec3 from = Vec3.createVectorHelper(
            head.posX + look.xCoord * 20,
            head.posY + look.yCoord * 20,
            head.posZ + look.zCoord * 20);
        if (!VoidWormRegistry.loadedBounds(
            head.worldObj,
            AxisAlignedBB.getBoundingBox(
                Math.min(head.posX, from.xCoord),
                Math.min(head.posY, from.yCoord),
                Math.min(head.posZ, from.zCoord),
                Math.max(head.posX, from.xCoord),
                Math.max(head.posY, from.yCoord) + head.height,
                Math.max(head.posZ, from.zCoord))))
            return false;
        MovingObjectPosition hit = head.worldObj
            .rayTraceBlocks(Vec3.createVectorHelper(head.posX, head.posY + head.getEyeHeight(), head.posZ), from);
        if (hit != null && hit.hitVec != null) {
            ForgeDirection normal = ForgeDirection.getOrientation(hit.sideHit);
            from = hit.hitVec.addVector(normal.offsetX, normal.offsetY, normal.offsetZ);
        }
        double dx = from.xCoord - head.posX, dy = from.yCoord - head.posY, dz = from.zCoord - head.posZ;
        int face = Math.abs(dy) > Math.max(Math.abs(dx), Math.abs(dz)) ? (dy > 0 ? 1 : 0)
            : Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? 5 : 4) : dz > 0 ? 3 : 2;
        EntityLivingBase target = head.getAttackTarget();
        EntityVoidPortal created = EntityVoidPortal.createPair(
            head,
            (WorldServer) head.worldObj,
            from,
            face,
            (WorldServer) head.worldObj,
            to,
            outFace < 0 ? ForgeDirection.getOrientation(face)
                .getOpposite()
                .ordinal() : outFace,
            300,
            false,
            () -> head.isEntityAlive() && !head.isNoAI()
                && portalTarget == null
                && head.getPortalTicks() == 0
                && head.getAttackTarget() == target);
        if (created == null) return false;
        portalTarget = created;
        portalId = created.getUniqueID();
        portalCooldown = cooldown;
        head.trace("PORTAL", "entry=" + created.getEntityId() + " exit=" + to);
        return true;
    }

    private boolean validTarget(EntityLivingBase e) {
        return e != null && e.isEntityAlive()
            && e.worldObj == head.worldObj
            && e != head
            && !(e instanceof EntityVoidWormPart)
            && (!(e instanceof EntityVoidWorm) || !head.isRelated((EntityVoidWorm) e))
            && (!(e instanceof EntityPlayer) || !((EntityPlayer) e).capabilities.disableDamage);
    }

    private void acquire() {
        double radius = Math.min(
            256,
            head.getEntityAttribute(SharedMonsterAttributes.followRange)
                .getAttributeValue());
        double best = radius * radius;
        EntityLivingBase found = null;
        for (Object o : head.worldObj.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            double d = head.getDistanceSqToEntity(p);
            if (validTarget(p) && d < best) {
                best = d;
                found = p;
            }
        }
        if (found == null) for (Object o : head.worldObj.loadedEntityList) {
            if (!(o instanceof EntityDragon)) continue;
            EntityDragon dragon = (EntityDragon) o;
            double d = head.getDistanceSqToEntity(dragon);
            if (validTarget(dragon) && d < best) {
                best = d;
                found = dragon;
            }
        }
        if (found != null && VoidWormRegistry.permit(Kind.TARGET, head, found)
            && validTarget(found)
            && head.isEntityAlive()
            && !head.isNoAI()) head.setAttackTarget(found);
    }

    private void attack(EntityLivingBase target) {
        boolean contact = biteNearby();
        if (!head.isEntityAlive() || head.isNoAI() || head.getAttackTarget() != target || !validTarget(target)) return;
        if (mode == Mode.CIRCLE) {
            if (destination == null || distance(destination) < 16 || head.isCollidedHorizontally)
                destination = pointAround(
                    target,
                    .4F + head.getRNG()
                        .nextFloat() * .2F);
            int interval = head.getHealth() < head.getMaxHealth() && !head.isSplitter() ? 15 : 40;
            if (modeTicks % interval == 0) {
                spit(3, 3);
                spit(-3, 3);
                spit(3, -3);
                spit(-3, -3);
            }
            if (++modeTicks > maxCircleTime) {
                mode = Mode.SLAM_RISE;
                modeTicks = 0;
                destination = null;
                maxCircleTime = 60 + head.getRNG()
                    .nextInt(200);
            }
        } else if (mode == Mode.SLAM_RISE) {
            if (destination == null) {
                double radius = 3 + head.getRNG()
                    .nextInt(3);
                double angle = Math.toRadians(head.rotationYaw) + 3.15
                    + head.getRNG()
                        .nextDouble();
                double x = target.posX + Math.sin(Math.PI + angle) * radius,
                    z = target.posZ + Math.cos(Math.PI + angle) * radius;
                double y = Math.min(
                    head.worldObj.getHeight() - 4,
                    head.posY + 20
                        + head.getRNG()
                            .nextInt(20));
                if (loaded(x, y, z)) destination = Vec3.createVectorHelper(x, y, z);
            }
            if (destination != null && head.posY > target.posY + 15) {
                mode = Mode.SLAM_FALL;
                modeTicks = 0;
                destination = null;
            }
        } else {
            head.openMouth(20);
            destination = Vec3.createVectorHelper(
                target.posX,
                head.isCollidedHorizontally ? head.posY + 3 : target.posY,
                target.posZ);
            if (distance(destination) < 4 || contact) {
                mode = Mode.CIRCLE;
                modeTicks = 0;
                destination = null;
            }
        }
    }

    private boolean biteNearby() {
        boolean contact = false;
        int budget = 64;
        for (Object o : head.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, head.boundingBox.expand(2, 2, 2))) {
            if (--budget < 0 || !head.isEntityAlive() || head.isNoAI()) break;
            EntityLivingBase e = (EntityLivingBase) o;
            if (!validTarget(e) || e instanceof IVoidWormEntity) continue;
            if (!head.isMouthOpen()) {
                head.openMouth(15);
                continue;
            }
            contact = true;
            double x = e.posX, y = e.posY, z = e.posZ;
            if (!VoidWormRegistry.permit(Kind.BITE, head, e) || !validTarget(e)
                || !head.isEntityAlive()
                || head.isNoAI()
                || e.posX != x
                || e.posY != y
                || e.posZ != z
                || !head.boundingBox.expand(2, 2, 2)
                    .intersectsWith(e.boundingBox))
                continue;
            float damage = (8 + head.getRNG()
                .nextFloat() * 8) * (float) MobConfig.voidWormDamageModifier;
            float health = e.getHealth() + e.getAbsorptionAmount();
            DamageSource source = DamageSource.causeMobDamage(head);
            boolean accepted = e instanceof EntityDragon
                ? ((AccessorVoidWormDragonDamage) e).mobrewind$wormDamage(source, damage * .5F)
                : e.attackEntityFrom(source, damage);
            if (accepted && e.getHealth() + e.getAbsorptionAmount() < health
                && e.worldObj == head.worldObj
                && e.posX == x
                && e.posY == y
                && e.posZ == z
                && e.onGround) {
                double dx = x - head.posX, dz = z - head.posZ, length = Math.hypot(dx, dz);
                if (length < .001) {
                    dx = -Math.sin(Math.toRadians(head.rotationYaw));
                    dz = Math.cos(Math.toRadians(head.rotationYaw));
                    length = 1;
                }
                e.motionX += dx / length * 2;
                e.motionZ += dz / length * 2;
                e.motionY += .5;
                e.velocityChanged = true;
            }
        }
        return contact;
    }

    private void spit(double side, double vertical) {
        EntityLivingBase target = head.getAttackTarget();
        if (!validTarget(target) || !head.isEntityAlive()
            || head.isNoAI()
            || !VoidWormRegistry.permit(Kind.SHOT, head, target)
            || head.getAttackTarget() != target
            || !validTarget(target)
            || !head.isEntityAlive()
            || head.isNoAI()) return;
        double yaw = -Math.toRadians(head.rotationYaw), x = side * Math.cos(yaw), z = -side * Math.sin(yaw);
        EntityVoidWormShot shot = new EntityVoidWormShot(head.worldObj, head);
        shot.shoot(x, vertical + Math.sqrt(x * x + z * z) * .35, z, .5F, 3);
        if (head.worldObj.spawnEntityInWorld(shot) && !shot.isDead
            && head.isEntityAlive()
            && !head.isNoAI()
            && head.getAttackTarget() == target
            && validTarget(target)) head.openMouth(5);
        else shot.setDead();
    }

    private Vec3 pointAround(Entity reference, double multiplier) {
        for (int tries = 0; tries < 3; tries++) {
            double radius = (-9.45 - head.getRNG()
                .nextInt(24)) * multiplier;
            double angle = Math.toRadians(head.renderYawOffset) + 3.15
                + head.getRNG()
                    .nextFloat()
                    * (head.getRNG()
                        .nextBoolean() ? 1 : -1);
            double x = reference.posX + radius * Math.sin(Math.PI + angle),
                z = reference.posZ + radius * Math.cos(Math.PI + angle);
            int ground = ground(x, z);
            if (ground < 0) continue;
            double y = Math.min(
                head.worldObj.getHeight() - 4,
                ground + (head.posY - ground > 8 ? 10 + head.getRNG()
                    .nextInt(20)
                    : 15 + head.getRNG()
                        .nextInt(10)));
            if (loaded(x, y, z) && clearLine(x, y, z)) return Vec3.createVectorHelper(x, y, z);
        }
        return null;
    }

    private int ground(double x, double z) {
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
        int top = Math.max(1, Math.min(head.worldObj.getHeight() - 1, MathHelper.floor_double(head.posY)));
        if (!VoidWormRegistry.loaded(head.worldObj, bx, top, bz)) return -1;
        for (int y = top; y >= 0; y--) if (head.worldObj.getBlock(bx, y, bz)
            .getMaterial()
            .blocksMovement()) return y;
        return 57; // Original -63 minimum plus120: its End-void flight surface, independent of legacy build height.
    }

    private boolean loaded(double x, double y, double z) {
        return Double.isFinite(x + y + z) && VoidWormRegistry
            .loaded(head.worldObj, MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
    }

    private boolean clearLine(double x, double y, double z) {
        if (!head.worldObj.checkChunksExist(
            MathHelper.floor_double(Math.min(head.posX, x)),
            0,
            MathHelper.floor_double(Math.min(head.posZ, z)),
            MathHelper.floor_double(Math.max(head.posX, x)),
            255,
            MathHelper.floor_double(Math.max(head.posZ, z)))) return false;
        return head.worldObj.rayTraceBlocks(
            Vec3.createVectorHelper(head.posX, head.posY + head.getEyeHeight(), head.posZ),
            Vec3.createVectorHelper(x, y, z)) == null;
    }

    private double distance(Vec3 v) {
        return head.getDistanceSq(v.xCoord, v.yCoord, v.zCoord);
    }

    private void drive(Vec3 v, double speed) {
        if (!loaded(v.xCoord, v.yCoord, v.zCoord)) {
            destination = null;
            return;
        }
        double x = v.xCoord - head.posX, y = v.yCoord - head.posY, z = v.zCoord - head.posZ,
            length = Math.sqrt(x * x + y * y + z * z);
        if (length < (head.width * 2 + head.height) / 3) {
            vx *= .5;
            vy *= .5;
            vz *= .5;
            destination = null;
            return;
        }
        double acceleration = speed * head.getWormSpeed() * .05 / length;
        vx += x * acceleration;
        vy += y * acceleration;
        vz += z * acceleration;
        vy += head.getAIMoveSpeed() * head.getWormSpeed() * Math.max(-1, Math.min(1, y)) * .6;
    }

    private void breakFoliage() {
        if (breakTime > 0 || !head.worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing")) return;
        int budget = 256;
        for (int x = (int) Math.round(head.boundingBox.minX); x <= (int) Math.round(head.boundingBox.maxX); x++)
            for (int y = Math.max(0, (int) Math.round(head.boundingBox.minY) - 1); y
                <= Math.min(head.worldObj.getHeight() - 1, (int) Math.round(head.boundingBox.maxY) + 1); y++)
                for (int z = (int) Math.round(head.boundingBox.minZ); z
                    <= (int) Math.round(head.boundingBox.maxZ); z++) {
                        if (--budget < 0 || !head.isEntityAlive() || head.isNoAI()) return;
                        if (!VoidWormRegistry.breakable(head.worldObj, x, y, z)) continue;
                        Block block = head.worldObj.getBlock(x, y, z);
                        int meta = head.worldObj.getBlockMetadata(x, y, z);
                        if (block.getMaterial()
                            .isLiquid()
                            || !VoidWormRegistry.permit(Kind.BREAK_BLOCK, head.worldObj, head, null, x, y, z, null)
                            || !head.isEntityAlive()
                            || head.isNoAI()
                            || !head.worldObj.getGameRules()
                                .getGameRuleBooleanValue("mobGriefing")
                            || !VoidWormRegistry.loaded(head.worldObj, x, y, z)
                            || head.worldObj.getBlock(x, y, z) != block
                            || head.worldObj.getBlockMetadata(x, y, z) != meta) continue;
                        if (head.worldObj.func_147480_a(x, y, z, true)) {
                            breakTime = 10;
                            head.motionX *= .6;
                            head.motionZ *= .6;
                        }
                    }
    }

    NBTTagCompound write() {
        NBTTagCompound n = new NBTTagCompound();
        n.setString("Mode", mode.name());
        n.setInteger("PortalCooldown", portalCooldown);
        n.setInteger("StillTicks", stillTicks);
        n.setInteger("IdlePortalTime", idlePortalTime);
        if (portalId != null) n.setString("PortalTarget", portalId.toString());
        n.setInteger("ModeTicks", modeTicks);
        n.setInteger("CircleTime", maxCircleTime);
        n.setInteger("BreakTime", breakTime);
        return n;
    }

    void read(NBTTagCompound n) {
        try {
            mode = Mode.valueOf(n.getString("Mode"));
        } catch (IllegalArgumentException ignored) {
            mode = Mode.CIRCLE;
        }
        modeTicks = Math.max(0, Math.min(1000, n.getInteger("ModeTicks")));
        maxCircleTime = Math.max(60, Math.min(259, n.getInteger("CircleTime")));
        breakTime = Math.max(0, Math.min(10, n.getInteger("BreakTime")));
        portalCooldown = Math.max(0, Math.min(10000, n.getInteger("PortalCooldown")));
        idlePortalTime = n.hasKey("IdlePortalTime", 99) ? Math.max(0, Math.min(1200, n.getInteger("IdlePortalTime")))
            : 200;
        portalId = EntityVoidWorm.uuid(n.getString("PortalTarget"));
        portalTarget = null;
        head.noClip = false;
        destination = null;
        previousTarget = null;
    }
}

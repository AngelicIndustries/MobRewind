/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.tarantulahawk.TarantulaHawkActionEvent.Kind;
import industries.angelic.mobrewind.api.tarantulahawk.TarantulaHawkRegistry;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.config.MobConfig;
import industries.angelic.mobrewind.mixins.early.minecraft.AccessorAnimalLove;

/** Server-owned wasp state machine; paid brood survives interrupted pursuit, unlike the source reset bug. */
public final class EntityTarantulaHawk extends EntityTameable implements IModernKnockbackEntity {

    /** Its ground navigation on foot; flying, its brain flies it straight at its spots. */
    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /**
     * Mob Rewind's tarantula hawk brain, in the order it had: a catch to bury, sitting, fleeing roadrunners, breeding,
     * hunting, following its owner, a tempting player, wandering. Alex's Mobs' AIBury, AIFleeRoadrunners, AIMelee and
     * AIWalkIdle in all but name.
     */
    public static final Behavior<EntityTarantulaHawk> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityTarantulaHawk>targetSelector()
                    .add(1, "ownerHurtBy", p -> new TargetGoals.OwnerHurtBy<>(p, NAV))
                    .add(2, "ownerHurt", p -> new TargetGoals.OwnerHurt<>(p, NAV))
                    .add(4, "prey", PreyTarget::new)
                    .build(),
                ModernGoals.<EntityTarantulaHawk>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "bury", Bury::new)
                    .add(2, "sit", Sit::new)
                    .add(3, "fleeRoadrunners", FleeRoadrunners::new)
                    .add(4, "breed", Breed::new)
                    .add(5, "hunt", Hunt::new)
                    .add(6, "followOwner", FollowOwner::new)
                    .add(7, "tempt", Tempt::new)
                    .add(8, "walkIdle", WalkIdle::new)
                    .add(
                        9,
                        "lookAtPlayer",
                        p -> new LookGoals.LookAtPlayer<EntityTarantulaHawk>(p, NAV, EntityPlayer.class, 6.0F)
                            .onlyWhile(EntityTarantulaHawk::hasAI))
                    .add(
                        10,
                        "lookAround",
                        p -> new LookGoals.RandomLookAround<EntityTarantulaHawk>(p, NAV)
                            .onlyWhile(EntityTarantulaHawk::hasAI))
                    .build(),
                // Its flight controller arrives within 0.6 blocks, as Mob Rewind's did.
                ModernGoals.controls(mob -> mob.noAI || mob.ridingEntity != null, 0.6D)))
        // Alex's Mobs' own flight controller is a FlightMoveController with a wobble; it turns 15 degrees a tick.
        .motor(
            SwitchMotor.flying(
                EntityTarantulaHawk::isFlying,
                FlightMotor.Profile.thrust(1.0F)
                    .withTurnRate(15F)))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final int STING_DURATION = 2400;
    /** How its brain moves it: the controls of the goal running it this tick, or nothing outside a goal. */
    private Steer steer = Steer.NONE;
    private boolean noAI, acting, breedingCommit, brood, attackUsed, destination, landing;
    private int feedings, timeFlying, attackTimer, orbitCooldown, digTime, dragTime, idleTime, searchTime, repathTime,
        mateTime, forcedAge, growthParticles, flightStuck, followTeleportTime;
    private double destX, destY, destZ, stageX, stageY, stageZ;
    private int sandX, sandY = -1, sandZ;
    private EntityLivingBase attackVictim, captured, fear;
    private EntityTarantulaHawk mate;
    private UUID capturedUUID, broodHost;
    private int captureResolve;
    public float prevFlyAngle, prevFlyProgress, flyProgress, prevSitProgress, sitProgress, prevDragProgress,
        dragProgress, prevDigProgress, digProgress, prevAttackProgress, attackProgress;

    public EntityTarantulaHawk(World w) {
        super(w);
        setSize(1.2F, .9F);
        setScaleForAge(false);
        stepHeight = .6F;
        experienceValue = 5;
    }

    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, 0);
        dataWatcher.addObject(22, 0);
        dataWatcher.addObject(23, 0F);
        dataWatcher.addObject(24, -1);
    }

    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(18);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(5);
    }

    public int getTotalArmorValue() {
        return super.getTotalArmorValue() + 4;
    }

    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    public boolean isAIEnabled() {
        return true;
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(20) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        int f = dataWatcher.getWatchableObjectByte(20);
        dataWatcher.updateObject(20, (byte) (value ? f | bit : f & ~bit));
    }

    public boolean isFlying() {
        return flag(1);
    }

    public void setFlying(boolean b) {
        if (b && !AirTravel.canFly(this)) b = false;
        b = b && !isChild() && !isSitting() && !isDragging() && !isDigging() && ridingEntity == null;
        if (isFlying() != b) {
            flag(1, b);
            stopMoving();
            resize();
        }
        fallDistance = 0;
    }

    public boolean isNether() {
        return flag(2);
    }

    public void setNether(boolean b) {
        flag(2, b);
        isImmuneToFire = b || MobConfig.fireproofTarantulaHawk;
    }

    public boolean isDragging() {
        return flag(4);
    }

    public boolean isDigging() {
        return flag(8);
    }

    public boolean isScared() {
        return flag(16);
    }

    public boolean isAngry() {
        return flag(32);
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(21);
    }

    public void setCommand(int c) {
        dataWatcher.updateObject(21, MathHelper.clamp_int(c, 0, 2));
        setSitting(getCommand() == 2);
        if (isSitting()) {
            releaseCapture(true);
            setFlying(false);
            stopMoving();
        }
    }

    public float getFlyAngle() {
        return dataWatcher.getWatchableObjectFloat(23);
    }

    public void setFlyAngle(float f) {
        dataWatcher.updateObject(23, MathHelper.clamp_float(f, -30, 30));
    }

    public boolean hasBrood() {
        return brood;
    }

    public boolean isNoAI() {
        return noAI;
    }

    private boolean hasAI() {
        return !noAI;
    }

    public void setNoAI(boolean b) {
        noAI = b;
        if (b) {
            getJumpHelper().doJump();
            setJumping(false);
            setAttackTarget(null);
            attackVictim = null;
            attackUsed = true;
            releaseCapture(true);
            stopMoving();
        }
    }

    public boolean mayMove() {
        return !noAI && !isSitting() && isEntityAlive() && ridingEntity == null;
    }

    public boolean isLanding() {
        return landing;
    }

    public boolean isOwner(EntityPlayer p) {
        return p != null && p.getUniqueID()
            .toString()
            .equals(func_152113_b());
    }

    public boolean isOnSameTeam(EntityLivingBase e) {
        if (e == this) return true;
        EntityLivingBase owner = getOwner();
        return isTamed() && (e == owner
            || e instanceof EntityTameable && func_152113_b() != null
                && func_152113_b().equals(((EntityTameable) e).func_152113_b())
            || owner != null && owner.isOnSameTeam(e)) || super.isOnSameTeam(e);
    }

    public boolean validVictim(EntityLivingBase v) {
        return v != null && v != this
            && v.isEntityAlive()
            && v.worldObj == worldObj
            && !isOnSameTeam(v)
            && !(v instanceof EntityPlayer && ((EntityPlayer) v).capabilities.disableDamage);
    }

    public void setAttackTarget(EntityLivingBase v) {
        if (noAI || isChild() || isSitting() || !validVictim(v)) v = null;
        if (v != getAttackTarget()) {
            attackVictim = null;
            attackUsed = true;
            orbitCooldown = 0;
        }
        super.setAttackTarget(v);
    }

    private void resize() {
        boolean fly = isFlying() && !isChild();
        float w = fly ? .9F : 1.2F, h = fly ? 1.5F : .9F;
        double x = posX, y = posY, z = posZ;
        setSize(w, h);
        setScaleForAge(isChild());
        setPosition(x, y, z);
    }

    public void setGrowingAge(int age) {
        super.setGrowingAge(age);
        if (age < 0 && isFlying()) flag(1, false);
        resize();
    }

    public EntityAgeable createChild(EntityAgeable parent) {
        return new EntityTarantulaHawk(worldObj);
    }

    public boolean isBreedingItem(ItemStack s) {
        return isTamed() && TarantulaHawkRegistry.breed(s);
    }

    protected boolean canDespawn() {
        return !isTamed() && !brood && !isDragging() && !isDigging() && super.canDespawn();
    }

    private boolean permit(Kind k, Entity e, ItemStack s) {
        return TarantulaHawkRegistry.permit(k, this, e, s);
    }

    private int loveTime() {
        return ((AccessorAnimalLove) (Object) this).mobrewind$getLoveTime();
    }

    public void stopMoving() {
        destination = false;
        steer.halt();
    }

    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    protected void fall(float distance) {}

    protected void updateFallState(double y, boolean ground) {
        fallDistance = 0;
    }

    public void knockBack(Entity e, float amount, double x, double z) {
        ModernKnockback.apply(this, -x, -z, .4);
    }

    public void mobrewind$applyBonusKnockback(double x, double z) {
        ModernKnockback.bonus(this, x, z);
    }

    protected void setBeenAttacked() {
        velocityChanged = true;
    }

    protected String getHurtSound() {
        return "mobrewind:entity.tarantula_hawk.hurt";
    }

    protected String getDeathSound() {
        return getHurtSound();
    }

    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block b) {}

    public boolean attackEntityFrom(DamageSource d, float amount) {
        Entity e = d.getEntity();
        if (d == DamageSource.cactus || e instanceof EntityLivingBase
            && ((EntityLivingBase) e).getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD
            && ModEffects.DEBILITATING_STING != null
            && ((EntityLivingBase) e).isPotionActive(ModEffects.DEBILITATING_STING)) return false;
        boolean hit = super.attackEntityFrom(d, amount);
        if (hit && e instanceof EntityLivingBase && !noAI && !isChild() && validVictim((EntityLivingBase) e)) {
            setSitting(false);
            setAttackTarget((EntityLivingBase) e);
        }
        if (hit && e instanceof EntityLivingBase && !noAI && isChild() && !worldObj.isRemote) {
            EntityLivingBase attacker = (EntityLivingBase) e;
            // The source's baby hurt goal alerts adults, but the grub never fights itself.
            for (Object o : worldObj.getEntitiesWithinAABB(EntityTarantulaHawk.class, boundingBox.expand(32, 10, 32))) {
                EntityTarantulaHawk adult = (EntityTarantulaHawk) o;
                if (adult != this && !adult.isChild()
                    && !adult.noAI
                    && !adult.isSitting()
                    && adult.getAttackTarget() == null
                    && adult.validVictim(attacker)
                    && adult.permit(Kind.DEFEND, attacker, null)
                    && adult.isEntityAlive()
                    && !adult.noAI
                    && !adult.isChild()
                    && !adult.isSitting()
                    && adult.getAttackTarget() == null
                    && adult.validVictim(attacker)) adult.setAttackTarget(attacker);
            }
        }
        return hit;
    }

    /** A catch to drag off and bury, or one saved with it that it must find again first. */
    private boolean hasCatch() {
        return !noAI && (captured != null || capturedUUID != null);
    }

    private void buryTick() {
        if (capturedUUID != null && captured == null) {
            resolveCapture();
            if (capturedUUID != null && captured == null) return;
        }
        if (captured != null) buryBrain();
    }

    /** A roadrunner within 15 blocks, looked for every 200 to 400 ticks, kept while it is within 32. */
    private boolean fleeing() {
        if (fear != null
            && (!fear.isEntityAlive() || fear.worldObj != worldObj || getDistanceSqToEntity(fear) >= 32 * 32))
            fear = null;
        if (ticksExisted >= searchTime) {
            searchTime = ticksExisted + 200 + rand.nextInt(200);
            double nearest = Double.MAX_VALUE;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityRoadrunner.class, boundingBox.expand(15, 32, 15))) {
                EntityRoadrunner r = (EntityRoadrunner) o;
                double d = getDistanceSqToEntity(r);
                if (r.isEntityAlive() && d < nearest) {
                    fear = r;
                    nearest = d;
                }
            }
        }
        flag(16, fear != null);
        return fear != null;
    }

    private void fleeTick() {
        setAttackTarget(null);
        if (!destination || distanceToDestination() < 4) {
            double dx = posX - fear.posX, dz = posZ - fear.posZ, len = Math.max(1, Math.sqrt(dx * dx + dz * dz));
            airDestination(posX + dx / len * 20, Math.min(250, posY + 4), posZ + dz / len * 20, 1.1);
        }
        drive(1.1);
    }

    /** Prey of the tarantula hawk registry within 32 blocks in sight, for an adult with none. */
    private EntityLivingBase findPrey() {
        EntityLivingBase target = null;
        double best = 32 * 32;
        for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(32, 32, 32))) {
            EntityLivingBase v = (EntityLivingBase) o;
            double d = getDistanceSqToEntity(v);
            if (d < best && TarantulaHawkRegistry.prey(v)
                && validVictim(v)
                && !v.noClip
                && v.ridingEntity == null
                && canEntityBeSeen(v)) {
                best = d;
                target = v;
            }
        }
        return target;
    }

    /** A player within 10 blocks holding something that tempts it. */
    private EntityPlayer tempter() {
        EntityPlayer tempting = null;
        double best = 100;
        for (Object o : worldObj.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            ItemStack s = p.getHeldItem();
            double d = getDistanceSqToEntity(p);
            if (p.isEntityAlive() && d < best
                && (TarantulaHawkRegistry.tame(s) || TarantulaHawkRegistry.breed(s)
                    || TarantulaHawkRegistry.flower(s))) {
                best = d;
                tempting = p;
            }
        }
        return tempting;
    }

    private void temptTick(EntityPlayer tempting) {
        steer.look(tempting);
        if (getDistanceSqToEntity(tempting) < 6.25) {
            stopMoving();
            if (onGround || hasFloor(.15)) setFlying(false);
        } else if (isFlying()) airDestination(tempting.posX, tempting.posY + 1, tempting.posZ, 1.1);
        else walkTo(tempting.posX, tempting.posY, tempting.posZ, 1.1);
    }

    private double distanceToDestination() {
        double x = destX - posX, y = destY - posY, z = destZ - posZ;
        return x * x + y * y + z * z;
    }

    private boolean clearPoint(double x, double y, double z) {
        if (!Double.isFinite(x + y + z) || y < 1
            || y + height >= worldObj.getActualHeight()
            || !worldObj.checkChunksExist(
                MathHelper.floor_double(x - width),
                MathHelper.floor_double(y),
                MathHelper.floor_double(z - width),
                MathHelper.floor_double(x + width),
                MathHelper.floor_double(y + height),
                MathHelper.floor_double(z + width)))
            return false;
        return worldObj.func_147461_a(boundingBox.getOffsetBoundingBox(x - posX, y - posY, z - posZ))
            .isEmpty();
    }

    private boolean lineClear(double x, double y, double z) {
        return worldObj.rayTraceBlocks(
            Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ),
            Vec3.createVectorHelper(x, y, z)) == null;
    }

    private boolean hasFloor(double depth) {
        return !worldObj
            .func_147461_a(
                AxisAlignedBB.getBoundingBox(
                    boundingBox.minX,
                    boundingBox.minY - depth,
                    boundingBox.minZ,
                    boundingBox.maxX,
                    boundingBox.minY + .001,
                    boundingBox.maxZ))
            .isEmpty();
    }

    private int ground(double x, double y, double z) {
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z),
            top = MathHelper.clamp_int(MathHelper.floor_double(y), 1, 254);
        for (int by = top; by >= Math.max(1, top - 32); by--) {
            if (!worldObj.blockExists(bx, by, bz)) return -1;
            net.minecraft.block.Block b = worldObj.getBlock(bx, by, bz);
            if (b.getMaterial()
                .isLiquid()) return -1;
            if (!worldObj.func_147461_a(AxisAlignedBB.getBoundingBox(bx + .1, by, bz + .1, bx + .9, by + 1, bz + .9))
                .isEmpty()) return by + 1;
        }
        return -1;
    }

    private void airDestination(double x, double y, double z, double speed) {
        if (isChild()) {
            walkTo(x, y, z, speed);
            return;
        }
        if (!clearPoint(x, y, z)) return;
        setFlying(true);
        landing = false;
        destination = true;
        destX = x;
        destY = y;
        destZ = z;
        steer.fly(x, y, z, speed);
    }

    private void drive(double speed) {
        if (destination && isFlying()) steer.fly(destX, destY, destZ, speed);
    }

    private void walkTo(double x, double y, double z, double speed) {
        if (--repathTime <= 0 || steer.pathDone()) {
            steer.walk(x, y, z, speed);
            repathTime = 10;
        }
    }

    private boolean ownerHere() {
        EntityLivingBase p = getOwner();
        return p != null && p.isEntityAlive() && p.worldObj == worldObj;
    }

    private boolean followOwner() {
        if (!ownerHere()) return false;
        EntityLivingBase p = getOwner();
        double d = getDistanceSqToEntity(p);
        if (d > 144 && --followTeleportTime <= 0) {
            followTeleportTime = 20;
            if (tryOwnerTeleport(p)) return true;
        }
        if (d > 25) {
            airDestination(p.posX, p.posY + p.height, p.posZ, 1);
            landing = false;
        } else if (isFlying()) land();
        else if (d > 4) walkTo(p.posX, p.posY, p.posZ, 1);
        else stopMoving();
        return true;
    }

    private void land() {
        landing = true;
        // Within a block of the ground it stops flying and drops the rest: its controls count a spot within 0.6
        // blocks as reached, and a flier with nothing to fly to hovers.
        int below = ground(posX, posY, posZ);
        if (onGround || hasFloor(.15) && motionY <= .05 || below >= 0 && posY - below < 1) {
            setFlying(false);
            landing = false;
            stopMoving();
            return;
        }
        int y = ground(posX, posY, posZ);
        double top = y;
        for (Object o : worldObj.func_147461_a(
            AxisAlignedBB.getBoundingBox(
                boundingBox.minX,
                posY - .8,
                boundingBox.minZ,
                boundingBox.maxX,
                posY + .001,
                boundingBox.maxZ))) {
            AxisAlignedBB b = (AxisAlignedBB) o;
            if (b.maxY <= posY + .001) top = Math.max(top, b.maxY);
        }
        if (top >= 0) {
            airDestination(posX, top + .02, posZ, 1);
            landing = true;
        }
    }

    private void wander() {
        if (destination && isFlying()) {
            if (landing) {
                land();
                return;
            }
            if (distanceToDestination() < 2 || timeFlying > 200) {
                land();
                return;
            }
            drive(1);
            return;
        }
        if (!steer.pathDone()) return;
        if (--idleTime > 0 && !isFlying()) return;
        idleTime = 20 + rand.nextInt(40);
        if (!isChild() && (isFlying() || rand.nextBoolean())) {
            if (isFlying() && timeFlying >= 50) {
                land();
                return;
            }
            for (int attempt = 0; attempt < 12; attempt++) {
                double x = posX + rand.nextInt(33) - 16, z = posZ + rand.nextInt(33) - 16;
                int y = ground(x, posY + 6, z);
                double height = y < 0 ? posY + 2 : y + 1 + rand.nextInt(6);
                if (clearPoint(x, height, z) && lineClear(x, height, z)) {
                    landing = false;
                    airDestination(x, height, z, 1);
                    return;
                }
            }
        } else {
            double x = posX + rand.nextInt(21) - 10, z = posZ + rand.nextInt(21) - 10;
            int y = ground(x, posY + 4, z);
            if (y >= 0) walkTo(x, y, z, 1);
        }
    }

    private boolean paralyzed(EntityLivingBase v) {
        return v != null && v.getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD
            && v.isPotionActive(ModEffects.DEBILITATING_STING);
    }

    private void hunt(EntityLivingBase v) {
        if (!validVictim(v) || v.ridingEntity != null || v.noClip) {
            setAttackTarget(null);
            stopMoving();
            return;
        }
        if ((ticksExisted & 1) == 0 && attackProgress >= 5 && !attackUsed) {
            strike();
            if (orbitCooldown > 0) return;
        }
        if (orbitCooldown > 0) {
            if ((ticksExisted & 1) == 0) orbitCooldown--;
            if (!destination || distanceToDestination() < 4 || !steer.flying()) {
                double angle = Math.toRadians(ticksExisted * 2), radius = 10 + rand.nextInt(2);
                airDestination(
                    v.posX + radius * Math.sin(angle),
                    v.posY + v.height + 4 + rand.nextInt(2),
                    v.posZ + radius * Math.cos(angle),
                    1);
            }
            drive(1);
            return;
        }
        boolean offspring = paralyzed(v) && v.getActivePotionEffect(ModEffects.DEBILITATING_STING)
            .getAmplifier() > 0;
        boolean recoverBrood = offspring && v.getUniqueID()
            .equals(broodHost);
        if (paralyzed(v) && (!isTamed() || recoverBrood) && findSand(v)) {
            if (isFlying()) {
                land();
                if (isFlying()) return;
            }
            walkTo(v.posX, v.posY, v.posZ, 1);
            if (getDistanceSqToEntity(v) < (v.width + 1.5) * (v.width + 1.5)) capture(v);
            return;
        }
        if (offspring) {
            setAttackTarget(null);
            stopMoving();
            return;
        }
        double distance = getDistanceToEntity(v);
        if (distance < 10 && !isFlying()) walkTo(v.posX, v.posY, v.posZ, 1);
        else airDestination(v.posX, v.posY + v.getEyeHeight(), v.posZ, 1);
        if ((ticksExisted & 1) == 0 && distance < v.width + 2.5 && attackTimer == 0 && attackProgress == 0)
            beginSting(v);
    }

    public void beginSting(EntityLivingBase v) {
        if (noAI || isChild() || !validVictim(v) || attackTimer > 0 || attackProgress > 0) return;
        attackVictim = v;
        attackUsed = false;
        attackTimer = 7;
        dataWatcher.updateObject(22, 7);
        trace("STING_WINDUP");
    }

    public boolean strike() {
        EntityLivingBase v = attackVictim;
        if (acting || attackUsed || attackProgress < 5) return false;
        attackUsed = true;
        if (noAI || isChild()
            || !validVictim(v)
            || v != getAttackTarget()
            || v.ridingEntity != null
            || v.noClip
            || getDistanceSqToEntity(v) > Math.pow(v.width + 2.5, 2)
            || !canEntityBeSeen(v)) return false;
        acting = true;
        try {
            if (!permit(Kind.STING, v, null) || noAI
                || !isEntityAlive()
                || !validVictim(v)
                || v != getAttackTarget()
                || v.ridingEntity != null
                || v.noClip
                || getDistanceSqToEntity(v) > Math.pow(v.width + 2.5, 2)
                || !canEntityBeSeen(v)) return false;
            float health = v.getHealth() + v.getAbsorptionAmount();
            boolean accepted = v.attackEntityFrom(DamageSource.causeMobDamage(this), 5);
            if (!accepted || v.getHealth() + v.getAbsorptionAmount() >= health
                || !validVictim(v)
                || v != getAttackTarget()
                || noAI) return false;
            boolean arthropod = v.getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD;
            int amplifier = brood && arthropod ? 1 : 0;
            if (amplifier > 0 && v.getHealth() <= 1) v.heal(5);
            net.minecraft.potion.PotionEffect effect = new net.minecraft.potion.PotionEffect(
                ModEffects.DEBILITATING_STING.id,
                arthropod ? STING_DURATION : 600,
                amplifier);
            v.addPotionEffect(effect);
            net.minecraft.potion.PotionEffect actual = v.getActivePotionEffect(ModEffects.DEBILITATING_STING);
            if (actual != null && actual.getAmplifier() >= amplifier) {
                if (amplifier > 0) {
                    brood = false;
                    broodHost = v.getUniqueID();
                }
                industries.angelic.mobrewind.common.effect.HawkStingLifecycle.sync(v, actual);
            }
            orbitCooldown = arthropod ? 200 + rand.nextInt(200) : 10 + rand.nextInt(20);
            destination = false;
            trace("STING_HIT");
            return true;
        } finally {
            acting = false;
        }
    }

    private boolean findSand(EntityLivingBase v) {
        if (sandY >= 0 && worldObj.blockExists(sandX, sandY, sandZ)
            && TarantulaHawkRegistry.sand(worldObj.getBlock(sandX, sandY, sandZ))) return true;
        sandY = -1;
        for (int attempt = 0; attempt < 15; attempt++) {
            int x = MathHelper.floor_double(v.posX) + rand.nextInt(24) - 12,
                z = MathHelper.floor_double(v.posZ) + rand.nextInt(24) - 12;
            int y = ground(x + .5, v.posY + 4, z + .5) - 1;
            if (y >= 1 && worldObj.blockExists(x, y, z)
                && TarantulaHawkRegistry.sand(worldObj.getBlock(x, y, z))
                && clearPoint(x + .5, y + 1, z + .5)) {
                sandX = x;
                sandY = y;
                sandZ = z;
                return true;
            }
        }
        return false;
    }

    private boolean canCapture(EntityLivingBase v) {
        return !noAI && !isChild()
            && !isSitting()
            && isEntityAlive()
            && validVictim(v)
            && paralyzed(v)
            && !v.noClip
            && v.ridingEntity == null
            && v.riddenByEntity == null
            && ridingEntity == null
            && riddenByEntity == null
            && getDistanceSqToEntity(v) < Math.pow(v.width + 1.5, 2)
            && canEntityBeSeen(v);
    }

    public boolean capture(EntityLivingBase v) {
        if (acting || !canCapture(v) || !findSand(v)) return false;
        acting = true;
        try {
            if (!permit(Kind.CAPTURE, v, null) || !canCapture(v) || v != getAttackTarget() || !findSand(v))
                return false;
            v.mountEntity(this);
            if (v.ridingEntity != this || riddenByEntity != v) return false;
            captured = v;
            capturedUUID = v.getUniqueID();
            captureResolve = 0;
            dragTime = digTime = 0;
            flag(4, true);
            setFlying(false);
            dataWatcher.updateObject(24, v.getEntityId());
            stopMoving();
            trace("CAPTURE");
            return true;
        } finally {
            acting = false;
        }
    }

    private boolean captureValid() {
        return !noAI && !isSitting()
            && isEntityAlive()
            && validVictim(captured)
            && paralyzed(captured)
            && captured.worldObj == worldObj
            && getDistanceSqToEntity(captured) < 100
            && (isDigging() || captured.ridingEntity == this && riddenByEntity == captured);
    }

    private void buryBrain() {
        if (!captureValid()) {
            releaseCapture(true);
            return;
        }
        EntityLivingBase v = captured;
        if (!permit(isDigging() ? Kind.BURY : Kind.CAPTURE, v, null) || captured != v || !captureValid()) {
            releaseCapture(true);
            return;
        }
        if (++dragTime > 5000) {
            releaseCapture(true);
            return;
        }
        if (!findSand(v)) {
            releaseCapture(true);
            return;
        }
        setFlying(false);
        if (!isDigging()) {
            double dx = posX - (sandX + .5), dy = posY - (sandY + .5), dz = posZ - (sandZ + .5);
            if (dx * dx + dy * dy + dz * dz < 9) {
                if (!permit(Kind.BURY, v, null) || captured != v || !captureValid()) return;
                stageX = v.posX;
                stageY = v.posY;
                stageZ = v.posZ;
                industries.angelic.mobrewind.common.effect.HawkStingLifecycle.beginBurial(v, this);
                v.mountEntity(null);
                flag(8, true);
                stopMoving();
                trace("DIG_BEGIN");
            } else {
                walkTo(sandX + .5, sandY + 1, sandZ + .5, .5);
                return;
            }
        }
        if ((ticksExisted & 1) == 0) {
            digTime++;
            v.setPosition(stageX, stageY - Math.min(3, digTime * .05), stageZ);
            v.motionX = v.motionY = v.motionZ = 0;
            v.velocityChanged = true;
            if (digTime >= 200) {
                trace("DIG_COMPLETE");
                releaseCapture(false);
                setAttackTarget(null);
                setRevengeTarget(null);
            }
        }
        if (isDigging()) {
            double dx = stageX - posX, dz = stageZ - posZ;
            if (dx * dx + dz * dz > .16) walkTo(stageX, stageY, stageZ, .85);
            else stopMoving();
        }
    }

    public void releaseCapture(boolean restore) {
        EntityLivingBase v = captured;
        captured = null;
        capturedUUID = null;
        captureResolve = 0;
        if (v != null) {
            if (v.ridingEntity == this) v.mountEntity(null);
            if (restore) industries.angelic.mobrewind.common.effect.HawkStingLifecycle.releaseBurial(v);
        }
        flag(4, false);
        flag(8, false);
        dataWatcher.updateObject(24, -1);
        digTime = dragTime = 0;
        sandY = -1;
    }

    private void resolveCapture() {
        if (capturedUUID == null) return;
        for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(10, 10, 10))) {
            EntityLivingBase v = (EntityLivingBase) o;
            if (!capturedUUID.equals(v.getUniqueID())) continue;
            captured = v;
            if (!permit(isDigging() ? Kind.BURY : Kind.CAPTURE, v, null) || noAI
                || isSitting()
                || !validVictim(v)
                || !paralyzed(v)
                || v.ridingEntity != null && v.ridingEntity != this) {
                releaseCapture(true);
                return;
            }
            if (!isDigging() && v.ridingEntity == null && riddenByEntity == null) v.mountEntity(this);
            if (isDigging()) industries.angelic.mobrewind.common.effect.HawkStingLifecycle.beginBurial(v, this);
            dataWatcher.updateObject(24, v.getEntityId());
            return;
        }
        if (++captureResolve > 100) releaseCapture(true);
    }

    public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        if (riddenByEntity != captured && dataWatcher.getWatchableObjectInt(24) != riddenByEntity.getEntityId()) {
            super.updateRiderPosition();
            return;
        }
        double radius = 1 + riddenByEntity.width * .5, angle = Math.toRadians(renderYawOffset);
        riddenByEntity.setPosition(posX + radius * Math.sin(angle), posY, posZ - radius * Math.cos(angle));
    }

    public void applyEntityCollision(Entity e) {
        if (e != captured && e != riddenByEntity) super.applyEntityCollision(e);
    }

    protected void collideWithEntity(Entity e) {
        if (e != captured && e != riddenByEntity) super.collideWithEntity(e);
    }

    private boolean readyToBreed() {
        return !noAI && isEntityAlive()
            && isTamed()
            && !brood
            && getGrowingAge() == 0
            && isInLove()
            && !isSitting()
            && !isDragging()
            && !isDigging()
            && ridingEntity == null
            && riddenByEntity == null;
    }

    private void breedBrain() {
        setFlying(false);
        if (!readyToBreed()) {
            stopMoving();
            return;
        }
        if (mate == null || !mate.readyToBreed() || getDistanceSqToEntity(mate) > 64) {
            mate = null;
            mateTime = 0;
            double nearest = 64;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityTarantulaHawk.class, boundingBox.expand(8, 4, 8))) {
                EntityTarantulaHawk a = (EntityTarantulaHawk) o;
                double d = getDistanceSqToEntity(a);
                if (a != this && a.readyToBreed() && d < nearest) {
                    mate = a;
                    nearest = d;
                }
            }
        }
        if (mate == null) return;
        if (getDistanceSqToEntity(mate) > 4) walkTo(mate.posX, mate.posY, mate.posZ, 1);
        else stopMoving();
        if (++mateTime >= 60 && getDistanceSqToEntity(mate) < 9) {
            breedWith(mate);
            mateTime = 0;
        }
    }

    public boolean breedWith(EntityTarantulaHawk other) {
        if (worldObj.isRemote || other == null
            || other == this
            || acting
            || other.acting
            || breedingCommit
            || other.breedingCommit
            || other.worldObj != worldObj
            || !readyToBreed()
            || !other.readyToBreed()
            || getDistanceSqToEntity(other) >= 9
            || !canEntityBeSeen(other)) return false;
        breedingCommit = other.breedingCommit = true;
        try {
            if (!permit(Kind.BREED, other, null) || !readyToBreed()
                || !other.readyToBreed()
                || other.worldObj != worldObj
                || getDistanceSqToEntity(other) >= 9
                || !canEntityBeSeen(other)) return false;
            EntityPlayer p = func_146083_cb();
            if (p == null) p = other.func_146083_cb();
            // The persistent brood flag itself is the result, not an immediate entity birth.
            brood = true;
            setGrowingAge(6000);
            other.setGrowingAge(6000);
            resetInLove();
            other.resetInLove();
            worldObj.setEntityState(this, (byte) 7);
            worldObj.setEntityState(this, (byte) 18);
            if (p != null) p.triggerAchievement(net.minecraft.stats.StatList.field_151186_x);
            if (worldObj.getGameRules()
                .getGameRuleBooleanValue("doMobLoot"))
                worldObj.spawnEntityInWorld(
                    new net.minecraft.entity.item.EntityXPOrb(worldObj, posX, posY, posZ, 1 + rand.nextInt(7)));
            trace("BREED_RESERVED");
            return true;
        } finally {
            breedingCommit = other.breedingCommit = false;
        }
    }

    private int interactionMode(EntityPlayer p, ItemStack s) {
        if (!isTamed() && TarantulaHawkRegistry.tame(s)) return 1;
        if (isBreedingItem(s)) return isChild() || getGrowingAge() == 0 && !isInLove() && !brood ? 2 : 0;
        if (isTamed() && TarantulaHawkRegistry.flower(s)) return getHealth() < getMaxHealth() ? 3 : 0;
        if (isTamed() && isOwner(p)) return p.isSneaking() ? 4 : 5;
        return 0;
    }

    private boolean freshHand(EntityPlayer p, int slot, ItemStack hand, ItemStack snap, boolean creative,
        String owner) {
        return isEntityAlive() && p.isEntityAlive()
            && p.worldObj == worldObj
            && getDistanceSqToEntity(p) < 64
            && p.inventory.currentItem == slot
            && p.getHeldItem() == hand
            && ItemStack.areItemStacksEqual(hand, snap)
            && p.capabilities.isCreativeMode == creative
            && java.util.Objects.equals(owner, func_152113_b());
    }

    public boolean interact(EntityPlayer p) {
        ItemStack hand = p.getHeldItem();
        if (hand != null && hand.getItem() == Items.name_tag && hand.hasDisplayName()) return false;
        int mode = interactionMode(p, hand);
        if (mode == 0)
            return isBreedingItem(hand) || isTamed() && TarantulaHawkRegistry.flower(hand) ? false : super.interact(p);
        if (worldObj.isRemote) return true;
        if (acting || breedingCommit) return false;
        int slot = p.inventory.currentItem, age = getGrowingAge(), love = loveTime(), oldFeedings = feedings,
            command = getCommand();
        ItemStack snap = hand == null ? null : hand.copy(), carried = getHeldItem(),
            carrySnap = carried == null ? null : carried.copy();
        boolean creative = p.capabilities.isCreativeMode;
        String owner = func_152113_b();
        float health = getHealth();
        acting = true;
        try {
            Kind kind = mode == 1 ? Kind.TAME : mode == 4 ? Kind.TRANSFER : mode == 5 ? Kind.COMMAND : Kind.FEED;
            if (!permit(kind, p, snap) || !freshHand(p, slot, hand, snap, creative, owner)
                || interactionMode(p, hand) != mode
                || getGrowingAge() != age
                || loveTime() != love
                || feedings != oldFeedings
                || getCommand() != command
                || getHealth() != health
                || getHeldItem() != carried
                || !ItemStack.areItemStacksEqual(carried, carrySnap)) return false;
            ItemStack container = null;
            boolean paying = mode <= 3 || mode == 4 && carried == null && hand != null;
            if (paying && hand == null) return false;
            if (paying && !creative && mode <= 3) {
                ItemStack one = snap.copy();
                one.stackSize = 1;
                if (one.getItem()
                    .hasContainerItem(one))
                    container = one.getItem()
                        .getContainerItem(one);
            }
            if (!freshHand(p, slot, hand, snap, creative, owner) || interactionMode(p, hand) != mode
                || getGrowingAge() != age
                || loveTime() != love
                || feedings != oldFeedings
                || getCommand() != command
                || getHealth() != health
                || getHeldItem() != carried
                || !ItemStack.areItemStacksEqual(carried, carrySnap)) return false;
            if (paying && !creative) {
                ItemStack left = hand.copy();
                left.stackSize--;
                p.inventory.setInventorySlotContents(slot, left.stackSize > 0 ? left : null);
                p.inventory.markDirty();
            }
            if (container != null) TarantulaHawkWorldData.queueItem(this, container);
            if (mode == 1) {
                feedings++;
                boolean success = feedings > 25 || feedings >= 15 && rand.nextInt(6) == 0;
                if (success) {
                    setTamed(true);
                    func_152115_b(
                        p.getUniqueID()
                            .toString());
                    setAttackTarget(null);
                    setRevengeTarget(null);
                }
                worldObj.setEntityState(this, (byte) (success ? 7 : 6));
            } else if (mode == 2) {
                if (age < 0) {
                    int gain = (int) ((-age / 20) * .1F) * 20, next = Math.min(0, age + gain);
                    forcedAge += next - age;
                    setGrowingAge(next == 0 ? forcedAge : next);
                    if (next == 0) forcedAge = 0;
                    worldObj.setEntityState(this, (byte) 70);
                } else {
                    setCommand(0);
                    setFlying(false);
                    func_146082_f(p);
                }
            } else if (mode == 3) heal(5);
            else if (mode == 4) {
                if (carried != null) {
                    setCurrentItemOrArmor(0, null);
                    TarantulaHawkWorldData.queueItem(this, carrySnap);
                } else if (snap != null) {
                    ItemStack one = snap.copy();
                    one.stackSize = 1;
                    setCurrentItemOrArmor(0, one);
                } else return false;
            } else {
                setCommand((getCommand() + 1) % 3);
                p.addChatMessage(
                    new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
            }
            if (mode <= 3) playSound("random.eat", 1, getSoundPitch());
            return true;
        } finally {
            acting = false;
        }
    }

    private boolean tryOwnerTeleport(EntityLivingBase p) {
        if (acting || noAI
            || !isTamed()
            || p != getOwner()
            || p.worldObj != worldObj
            || isSitting()
            || getLeashed()
            || ridingEntity != null
            || riddenByEntity != null
            || isDragging()
            || isDigging()) return false;
        acting = true;
        try {
            for (int i = 0; i < 10; i++) {
                int dx = rand.nextInt(7) - 3, dz = rand.nextInt(7) - 3;
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                double x = MathHelper.floor_double(p.posX) + dx + .5, z = MathHelper.floor_double(p.posZ) + dz + .5;
                int y = ground(x, p.posY + 2, z);
                if (y < 1 || !clearPoint(x, y, z)) continue;
                net.minecraftforge.event.entity.living.EnderTeleportEvent event = new net.minecraftforge.event.entity.living.EnderTeleportEvent(
                    this,
                    x,
                    y,
                    z,
                    0);
                if (!permit(Kind.TELEPORT, p, null) || net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event)
                    || !isEntityAlive()
                    || noAI
                    || p != getOwner()
                    || p.worldObj != worldObj
                    || isSitting()
                    || getCommand() != 1
                    || getLeashed()
                    || ridingEntity != null
                    || riddenByEntity != null
                    || !clearPoint(event.targetX, event.targetY, event.targetZ)) continue;
                setFlying(false);
                setPositionAndUpdate(event.targetX, event.targetY, event.targetZ);
                motionX = motionY = motionZ = 0;
                stopMoving();
                return true;
            }
            return false;
        } finally {
            acting = false;
        }
    }

    public void onLivingUpdate() {
        if (!worldObj.isRemote && capturedUUID != null && captured == null && (noAI || isSitting())) resolveCapture();
        prevFlyAngle = getFlyAngle();
        prevFlyProgress = flyProgress;
        prevSitProgress = sitProgress;
        prevDragProgress = dragProgress;
        prevDigProgress = digProgress;
        prevAttackProgress = attackProgress;
        float yaw = rotationYaw;
        super.onLivingUpdate();
        resize();
        if (!worldObj.isRemote) {
            isImmuneToFire = isNether() || MobConfig.fireproofTarantulaHawk;
            if (isFlying() && (isSitting() || isInLove() || ridingEntity != null || isChild())) setFlying(false);
            if (isFlying()) {
                if (timeFlying++ % 25 == 0)
                    playSound("mobrewind:entity.tarantula_hawk.wing", getSoundVolume(), getSoundPitch());
            } else timeFlying = 0;
            float delta = MathHelper.wrapAngleTo180_float(yaw - rotationYaw), bank = getFlyAngle();
            if (isFlying() && Math.abs(delta) > .015) bank += delta > 0 ? 5 : -5;
            else bank += bank > 0 ? -Math.min(4, bank) : Math.min(4, -bank);
            setFlyAngle(bank);
            flag(32, !isTamed() && getAttackTarget() instanceof EntityPlayer);
            if (attackTimer > 0) {
                attackTimer--;
                attackProgress = Math.min(5, attackProgress + 1);
            } else attackProgress = Math.max(0, attackProgress - 1);
            dataWatcher.updateObject(22, attackTimer);
            if (ticksExisted > 0 && ticksExisted % 300 == 0 && getHealth() < getMaxHealth()) heal(1);
            if (getGrowingAge() == 0 && forcedAge > 0) {
                setGrowingAge(forcedAge);
                forcedAge = 0;
            }
            if (!noAI && isInWater() && !isDragging() && !isDigging()) {
                if (!isChild() && !isSitting() && !isInLove()) setFlying(true);
                motionY += .04;
            }
            if (ticksExisted % 20 == 0) trace("TICK");
        } else {
            attackProgress = MathHelper
                .clamp_float(attackProgress + (dataWatcher.getWatchableObjectInt(22) > 0 ? 1 : -1), 0, 5);
            if (isDigging()) {
                int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY - .2),
                    z = MathHelper.floor_double(posZ);
                net.minecraft.block.Block block = worldObj.getBlock(x, y, z);
                if (block.getMaterial()
                    .blocksMovement())
                    for (int i = 0, count = 4 + rand.nextInt(2); i < count; i++) worldObj.spawnParticle(
                        "blockcrack_" + net.minecraft.block.Block.getIdFromBlock(block)
                            + "_"
                            + worldObj.getBlockMetadata(x, y, z),
                        x + rand.nextFloat(),
                        y + 1,
                        z + rand.nextFloat(),
                        rand.nextGaussian() * .02,
                        .1 + rand.nextFloat() * .2,
                        rand.nextGaussian() * .02);
            }
            if (growthParticles > 0 && growthParticles-- % 4 == 0) worldObj.spawnParticle(
                "happyVillager",
                posX + (rand.nextFloat() - .5) * width,
                posY + rand.nextFloat() * height,
                posZ + (rand.nextFloat() - .5) * width,
                0,
                0,
                0);
        }
        flyProgress = progress(flyProgress, isFlying());
        sitProgress = progress(sitProgress, isSitting());
        dragProgress = progress(dragProgress, isDragging());
        digProgress = progress(digProgress, isDigging());
    }

    private static float progress(float f, boolean b) {
        return MathHelper.clamp_float(f + (b ? 1 : -1), 0, 5);
    }

    public void moveEntityWithHeading(float side, float forward) {
        if (!worldObj.isRemote && isFlying() && !AirTravel.canFly(this)) {
            setFlying(false);
            motionY = Math.min(0, motionY);
        }
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            fallDistance = 0;
            double dx = posX - prevPosX, dz = posZ - prevPosZ;
            prevLimbSwingAmount = limbSwingAmount;
            limbSwingAmount += ((float) Math.min(1, Math.sqrt(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
            limbSwing += limbSwingAmount;
            return;
        }
        if (isFlying()) {
            if (mayMove() && isCollidedHorizontally && destination) motionY = Math.min(.3, motionY + .1);
            double speed = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
            if (speed > .9) {
                motionX *= .9 / speed;
                motionY *= .9 / speed;
                motionZ *= .9 / speed;
            }
            AirTravel.travel(this, .91, .91);
            fallDistance = 0;
        } else super.moveEntityWithHeading(mayMove() ? side : 0, mayMove() ? forward : 0);
    }

    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public void handleHealthUpdate(byte b) {
        if (b == 70) growthParticles = 40;
        else super.handleHealthUpdate(b);
    }

    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setNether(
            TarantulaHawkRegistry
                .nether(worldObj.getBiomeGenForCoords(MathHelper.floor_double(posX), MathHelper.floor_double(posZ))));
        return super.onSpawnWithEgg(data);
    }

    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        boolean base = TarantulaHawkRegistry.sand(worldObj.getBlock(x, y - 1, z))
            && worldObj.getBlockLightValue(x, y, z) > 8;
        return (base || TarantulaHawkRegistry.nether(worldObj.getBiomeGenForCoords(x, z))
            || MobConfig.fireproofTarantulaHawk)
            && (MobConfig.tarantulaHawkSpawnRolls <= 1 || rand.nextInt(MobConfig.tarantulaHawkSpawnRolls) == 0)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.func_147461_a(boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    protected void dropFewItems(boolean player, int looting) {
        if (isChild()) return;
        int count = rand.nextInt(2) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
        if (count > 0) dropItem(industries.angelic.mobrewind.common.item.ModItems.TARANTULA_HAWK_WING_FRAGMENT, count);
    }

    protected void dropEquipment(boolean player, int looting) {
        ItemStack s = getHeldItem();
        if (s != null) {
            setCurrentItemOrArmor(0, null);
            TarantulaHawkWorldData.queueItem(this, s);
        }
        super.dropEquipment(player, looting);
    }

    public void setDead() {
        if (!worldObj.isRemote) releaseCapture(true);
        super.setDead();
    }

    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("NoAI", noAI);
        n.setBoolean("Nether", isNether());
        n.setBoolean("HawkSitting", isSitting());
        n.setBoolean("Flying", isFlying());
        n.setInteger("Command", getCommand());
        n.setInteger("SpiderFeedings", feedings);
        n.setBoolean("BreedFlag", brood);
        n.setBoolean("Dragging", isDragging());
        n.setBoolean("Digging", isDigging());
        n.setInteger("DigTime", digTime);
        n.setInteger("DragTime", dragTime);
        n.setInteger("TimeFlying", timeFlying);
        n.setInteger("OrbitCooldown", orbitCooldown);
        n.setInteger("ForcedAge", forcedAge);
        n.setInteger("AttackTime", attackTimer);
        n.setInteger("SandX", sandX);
        n.setInteger("SandY", sandY);
        n.setInteger("SandZ", sandZ);
        n.setDouble("StageX", stageX);
        n.setDouble("StageY", stageY);
        n.setDouble("StageZ", stageZ);
        if (capturedUUID != null) n.setString("CapturedUUID", capturedUUID.toString());
        if (broodHost != null) n.setString("BroodHost", broodHost.toString());
    }

    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setNether(n.getBoolean("Nether"));
        setCommand(n.getInteger("Command"));
        setSitting(n.getBoolean("HawkSitting"));
        brood = n.getBoolean("BreedFlag");
        feedings = MathHelper.clamp_int(n.getInteger("SpiderFeedings"), 0, 26);
        noAI = n.getBoolean("NoAI");
        flag(4, n.getBoolean("Dragging"));
        flag(8, n.getBoolean("Digging"));
        setFlying(n.getBoolean("Flying"));
        timeFlying = MathHelper.clamp_int(n.getInteger("TimeFlying"), 0, 12000);
        digTime = MathHelper.clamp_int(n.getInteger("DigTime"), 0, 200);
        dragTime = MathHelper.clamp_int(n.getInteger("DragTime"), 0, 5000);
        orbitCooldown = MathHelper.clamp_int(n.getInteger("OrbitCooldown"), 0, 400);
        forcedAge = MathHelper.clamp_int(n.getInteger("ForcedAge"), 0, 24000);
        attackTimer = MathHelper.clamp_int(n.getInteger("AttackTime"), 0, 7);
        attackUsed = true;
        attackVictim = null;
        dataWatcher.updateObject(22, attackTimer);
        sandX = n.getInteger("SandX");
        sandY = n.hasKey("SandY") ? n.getInteger("SandY") : -1;
        sandZ = n.getInteger("SandZ");
        stageX = n.getDouble("StageX");
        stageY = n.getDouble("StageY");
        stageZ = n.getDouble("StageZ");
        capturedUUID = uuid(n.getString("CapturedUUID"));
        broodHost = uuid(n.getString("BroodHost"));
        captured = null;
        captureResolve = 0;
        if (capturedUUID == null || noAI || isSitting() || !Double.isFinite(stageX + stageY + stageZ)) {
            flag(4, false);
            flag(8, false);
            // Keep a saved host identity until interruption can restore its own burial marker after reload.
            if (!noAI && !isSitting()) capturedUUID = null;
        }
        stopMoving();
        resize();
    }

    private static UUID uuid(String s) {
        try {
            return UUID.fromString(s);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private void trace(String action) {
        if (MobRewind.isDebugMode() && getCustomNameTag().startsWith("Hawk")) MobRewind.LOG.info(
            "[HawkTrace] {} id={} tick={} pos={},{},{} yaw={} flying={} drag={} dig={} digTime={} attack={} orbit={} brood={} target={}",
            action,
            getEntityId(),
            ticksExisted,
            posX,
            posY,
            posZ,
            rotationYaw,
            isFlying(),
            isDragging(),
            isDigging(),
            digTime,
            attackProgress,
            orbitCooldown,
            brood,
            getAttackTarget() == null ? -1 : getAttackTarget().getEntityId());
    }

    /** How a goal moves the hawk; its brain's helpers steer through whichever goal is running them. */
    private interface Steer {

        /** Outside a goal nothing steers it. */
        Steer NONE = new Steer() {

            @Override
            public void fly(double x, double y, double z, double speed) {}

            @Override
            public void walk(double x, double y, double z, double speed) {}

            @Override
            public void halt() {}

            @Override
            public boolean pathDone() {
                return true;
            }

            @Override
            public boolean flying() {
                return false;
            }

            @Override
            public void look(Entity e) {}
        };

        void fly(double x, double y, double z, double speed);

        void walk(double x, double y, double z, double speed);

        void halt();

        boolean pathDone();

        /** Its flight controller still has a spot to fly to. */
        boolean flying();

        void look(Entity e);
    }

    /**
     * A goal running part of the hawk's brain every tick, as its brain ran, while its AI is on. Its selector checks
     * whether it may go on every other tick only, so what it acts on can be gone in between.
     */
    private abstract static class HawkGoal extends ModernGoal<EntityTarantulaHawk> implements Steer {

        HawkGoal(String path, EnumSet<Flag> flags) {
            super(path, NAV);
            setFlags(flags);
        }

        abstract boolean when();

        abstract void act();

        @Override
        public final boolean canUse() {
            return !mob.noAI && when();
        }

        @Override
        public final boolean canContinueToUse() {
            return !mob.noAI && when();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public final void tick() {
            mob.steer = this;
            try {
                act();
            } finally {
                mob.steer = Steer.NONE;
            }
        }

        @Override
        public void stop() {
            halt();
        }

        @Override
        public void fly(double x, double y, double z, double speed) {
            navigation().stop();
            moveControl().setWantedPosition(x, y, z, speed);
        }

        @Override
        public void walk(double x, double y, double z, double speed) {
            navigation().moveTo(x, y, z, speed);
        }

        @Override
        public void halt() {
            navigation().stop();
            moveControl().stop();
        }

        @Override
        public boolean pathDone() {
            return navigation().isDone();
        }

        @Override
        public boolean flying() {
            return moveControl().hasWanted();
        }

        @Override
        public void look(Entity e) {
            lookControl().setLookAt(e, 20, 30);
        }
    }

    /** Alex's Mobs' {@code AIBury}: it drags its catch to sand and buries it, or first finds a catch it saved with. */
    private static final class Bury extends HawkGoal {

        Bury(String path) {
            super(path, EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        boolean when() {
            return mob.hasCatch();
        }

        @Override
        void act() {
            mob.buryTick();
        }
    }

    /** Its own sit command, or riding something: it stays put. */
    private static final class Sit extends HawkGoal {

        Sit(String path) {
            super(path, EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        boolean when() {
            return mob.isSitting() || mob.ridingEntity != null;
        }

        @Override
        void act() {
            mob.stopMoving();
        }
    }

    /** Alex's Mobs' {@code AIFleeRoadrunners}: it flies 20 blocks away from a roadrunner, upward. */
    private static final class FleeRoadrunners extends HawkGoal {

        FleeRoadrunners(String path) {
            super(path, EnumSet.of(Flag.MOVE));
        }

        @Override
        boolean when() {
            return mob.fleeing();
        }

        @Override
        void act() {
            if (mob.fear != null) mob.fleeTick();
        }
    }

    /** Two tamed hawks in love walk to each other; the brood is the egg it lays in its next sting. */
    private static final class Breed extends HawkGoal {

        Breed(String path) {
            super(path, EnumSet.of(Flag.MOVE));
        }

        @Override
        boolean when() {
            return mob.isInLove();
        }

        @Override
        void act() {
            mob.setAttackTarget(null);
            mob.breedBrain();
        }
    }

    /**
     * Alex's Mobs' {@code AIMelee}: it flies at its prey and stings it, circles above it after a sting, and drags a
     * paralysed arthropod off to bury.
     */
    private static final class Hunt extends HawkGoal {

        Hunt(String path) {
            super(path, EnumSet.of(Flag.MOVE));
        }

        @Override
        boolean when() {
            return !mob.isChild() && mob.validVictim(mob.getAttackTarget());
        }

        @Override
        void act() {
            mob.hunt(mob.getAttackTarget());
        }
    }

    /** Its follow command: it flies to its owner from beyond 5 blocks, lands near them, and teleports from 12. */
    private static final class FollowOwner extends HawkGoal {

        FollowOwner(String path) {
            super(path, EnumSet.of(Flag.MOVE));
        }

        @Override
        boolean when() {
            return mob.getCommand() == 1 && mob.ownerHere();
        }

        @Override
        void act() {
            mob.followOwner();
        }
    }

    /** A player within 10 blocks holding its taming, breeding or healing food: it comes to them and lands. */
    private static final class Tempt extends HawkGoal {

        private EntityPlayer player;

        Tempt(String path) {
            super(path, EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        boolean when() {
            return (player = mob.tempter()) != null;
        }

        @Override
        void act() {
            if (player != null) mob.temptTick(player);
        }
    }

    /** Alex's Mobs' {@code AIWalkIdle}: it walks about, or flies to spots up to 16 blocks off and lands after. */
    private static final class WalkIdle extends HawkGoal {

        WalkIdle(String path) {
            super(path, EnumSet.of(Flag.MOVE));
        }

        @Override
        boolean when() {
            return true;
        }

        @Override
        void act() {
            mob.wander();
        }
    }

    /**
     * Look for prey in sight within 32 blocks. Like NearestAttackableTargetGoal, convert the 15-tick
     * interval to chances per selector check. Drop an invalid target before searching again.
     */
    private static final class PreyTarget extends ModernGoal<EntityTarantulaHawk> {

        private EntityLivingBase candidate;

        PreyTarget(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target != null && !mob.validVictim(target)) mob.setAttackTarget(null);
            if (mob.noAI || mob.isChild()
                || mob.isSitting()
                || mob.getAttackTarget() != null
                || random().nextInt(reducedTickDelay(15)) != 0) return false;
            candidate = mob.findPrey();
            return candidate != null;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            mob.setAttackTarget(candidate);
            candidate = null;
        }
    }
}

/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.baldeagle.BaldEagleActionEvent;
import org.fentanylsolutions.mobrewind.api.baldeagle.BaldEagleActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.baldeagle.BaldEagleRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.BaldEagleMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.SteppingGroundNavigator;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorAnimalLove;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

/** Server-owned flight, capture and falconry. Perching never overwrites a player's native vehicle passenger. */
public final class EntityBaldEagle extends EntityTameable implements IModernKnockbackEntity, IModernBabyGrowthAnimal {

    private final BaldEagleMoveHelper movement;
    private final FalconryChunkLease lease = new FalconryChunkLease();
    private boolean noAI, acting, breeding, destination, landing, dropping, perching, following;
    private int timeFlying, launchTime, controlTime, attackTimer, carryTimer, tackleCooldown, circleTime, idleTime,
        searchTime, repathTime, returnTime, boardingCooldown, mateTime, temptTime, controlStuckTime, forcedAge,
        growthParticles, idleOrbitCooldown, idleOrbitTime, idleOrbitMax;
    private long lastControlTick = Long.MIN_VALUE;
    private float controlYaw, controlPitch;
    private EntityLivingBase biteVictim;
    private EntityBaldEagle mate;
    private UUID perchUuid;
    private double destX, destY, destZ;
    private float orbitAngle;
    private Vec3 idleOrbitCenter;
    private float idleOrbitSpeed;
    private boolean idleOrbitClockwise;
    private EntityPlayer tempting;
    public float prevAttackProgress, attackProgress, prevFlyProgress, flyProgress, prevTackleProgress, tackleProgress,
        prevSwoopProgress, swoopProgress, prevFlapAmount, flapAmount, prevBirdPitch, birdPitch, prevSitProgress,
        sitProgress;

    public EntityBaldEagle(World w) {
        super(w);
        setSize(.5F, .95F);
        setScaleForAge(false);
        stepHeight = .6F;
        experienceValue = 3;
        movement = new BaldEagleMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(movement);
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(new SteppingGroundNavigator(this, w, 1));
        tasks.addTask(0, new EntityAIBase() {

            {
                setMutexBits(3);
            }

            public boolean shouldExecute() {
                return !noAI;
            }

            public void updateTask() {
                brain();
            }

            public void resetTask() {
                stopMoving();
            }
        });
        targetTasks.addTask(1, new EntityAIOwnerHurtByTarget(this));
        targetTasks.addTask(2, new EntityAIOwnerHurtTarget(this));
    }

    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, 0);
        dataWatcher.addObject(22, 0);
        dataWatcher.addObject(23, -1);
        dataWatcher.addObject(24, 0);
        dataWatcher.addObject(25, 0F);
        dataWatcher.addObject(26, -1);
    }

    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(16);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(5);
    }

    private boolean flag(int b) {
        return (dataWatcher.getWatchableObjectByte(20) & b) != 0;
    }

    private void flag(int b, boolean v) {
        int f = dataWatcher.getWatchableObjectByte(20);
        dataWatcher.updateObject(20, (byte) (v ? f | b : f & ~b));
    }

    public boolean isFlying() {
        return flag(1);
    }

    public void setFlying(boolean b) {
        b = b && !isChild() && !isPerched();
        if (isFlying() != b) {
            flag(1, b);
            stopMoving();
        }
        fallDistance = 0;
    }

    public boolean isTackling() {
        return flag(2);
    }

    public void setTackling(boolean b) {
        flag(2, b);
    }

    public boolean hasCap() {
        return flag(4);
    }

    public void setCap(boolean b) {
        flag(4, b);
        if (!b) endControl();
    }

    public boolean isLaunched() {
        return flag(8);
    }

    public void setLaunched(boolean b) {
        flag(8, b);
        if (!b) {
            launchTime = 0;
            endControl();
        }
    }

    public boolean isControlled() {
        return flag(16);
    }

    public int controlEpoch() {
        return dataWatcher.getWatchableObjectInt(24);
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(21);
    }

    public void setCommand(int c) {
        c = MathHelper.clamp_int(c, 0, 2);
        dataWatcher.updateObject(21, c);
        setSitting(c == 2);
        if (c == 2) {
            setFlying(false);
            setAttackTarget(null);
            stopMoving();
        }
    }

    public int getAttackTimer() {
        return dataWatcher.getWatchableObjectInt(22);
    }

    public boolean isPerched() {
        return dataWatcher.getWatchableObjectInt(23) >= 0;
    }

    public EntityPlayer perchOwner() {
        Entity e = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(23));
        return e instanceof EntityPlayer ? (EntityPlayer) e : null;
    }

    public EntityLivingBase owner() {
        if (worldObj.isRemote) {
            Entity e = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(26));
            if (e instanceof EntityLivingBase && isTamed()) return (EntityLivingBase) e;
        }
        return getOwner();
    }

    public boolean isOwner(Entity e) {
        return e != null && e.worldObj == worldObj
            && isTamed()
            && (worldObj.isRemote && dataWatcher.getWatchableObjectInt(26) == e.getEntityId() || e.getUniqueID()
                .toString()
                .equals(func_152113_b()));
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean b) {
        noAI = b;
        if (b) {
            stopMoving();
            setAttackTarget(null);
            endControl();
        }
    }

    public boolean isAIEnabled() {
        return true;
    }

    protected void updateAITasks() {
        if (!noAI) super.updateAITasks();
    }

    public boolean mayMove() {
        return !noAI && !isPerched() && !isSitting() && (!hasCap() || !isTamed() || isLaunched());
    }

    public boolean isOnSameTeam(EntityLivingBase e) {
        if (isOwner(e)) return true;
        if (isTamed() && e instanceof EntityTameable
            && ((EntityTameable) e).isTamed()
            && func_152113_b().equals(((EntityTameable) e).func_152113_b())) return true;
        EntityLivingBase o = owner();
        return o != null && o != this && o.isOnSameTeam(e) || super.isOnSameTeam(e);
    }

    public boolean validVictim(EntityLivingBase e) {
        return e != null && e != this
            && e.worldObj == worldObj
            && e.isEntityAlive()
            && !isOnSameTeam(e)
            && !(e instanceof EntityBaldEagle)
            && !(e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.disableDamage);
    }

    public boolean smallPrey(EntityLivingBase e) {
        return validVictim(e) && (e.height < 1 && e.width < .7F || BaldEagleRegistry.fish(e));
    }

    private boolean permit(Kind k, Entity e, ItemStack s) {
        return !MinecraftForge.EVENT_BUS.post(new BaldEagleActionEvent(k, this, e, s));
    }

    private void stopMoving() {
        destination = false;
        if (movement != null) movement.stop();
        getNavigator().clearPathEntity();
        moveForward = moveStrafing = 0;
    }

    public void setGrowingAge(int age) {
        double x = posX, y = posY, z = posZ;
        super.setGrowingAge(age);
        setPosition(x, y, z);
        if (age < 0 && dataWatcher != null) {
            setFlying(false);
        }
    }

    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    public void setRotationYawHead(float yaw) {}

    protected void fall(float amount) {}

    protected void updateFallState(double d, boolean ground) {
        fallDistance = 0;
    }

    public void knockBack(Entity e, float damage, double x, double z) {
        ModernKnockback.apply(this, -x, -z, .4);
    }

    public void mobrewind$applyBonusKnockback(double x, double z) {
        ModernKnockback.bonus(this, x, z);
    }

    protected void setBeenAttacked() {
        velocityChanged = true;
    }

    protected String getLivingSound() {
        return "mobrewind:bald_eagle_idle";
    }

    protected String getHurtSound() {
        return "mobrewind:bald_eagle_hurt";
    }

    protected String getDeathSound() {
        return getHurtSound();
    }

    protected boolean canDespawn() {
        return false;
    }

    public int getMaxSpawnedInChunk() {
        return 4;
    }

    public boolean getCanSpawnHere() {
        return BaldEagleRegistry
            .habitat(worldObj.getBiomeGenForCoords(MathHelper.floor_double(posX), MathHelper.floor_double(posZ)))
            && (MobConfig.baldEagleSpawnRolls <= 1 || rand.nextInt(MobConfig.baldEagleSpawnRolls) == 0)
            && worldObj.getBlockLightValue(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ)) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    public boolean attackEntityFrom(DamageSource s, float amount) {
        if (s == DamageSource.fall || s == DamageSource.inWall) return false;
        Entity from = s.getEntity();
        if (isTamed() && isLaunched()
            && from != null
            && !(from instanceof EntityPlayer)
            && !(from instanceof EntityArrow)
            && !(s.getSourceOfDamage() instanceof EntityArrow)) amount = (amount + 1) / 4;
        boolean hit = super.attackEntityFrom(s, amount);
        if (hit && !worldObj.isRemote
            && !noAI
            && from instanceof EntityLivingBase
            && validVictim((EntityLivingBase) from)) {
            if (!isPerched() && !isControlled()) {
                setSitting(false);
                setAttackTarget((EntityLivingBase) from);
            }
        }
        return hit;
    }

    protected void dropFewItems(boolean player, int looting) {
        if (dropping || worldObj.isRemote) return;
        dropping = true;
        if (worldObj.getGameRules()
            .getGameRuleBooleanValue("doMobLoot")) {
            int count = rand.nextInt(2) + Math.round(rand.nextFloat() * Math.max(0, looting));
            if (count > 0) BaldEagleDeliveries.queue(this, new ItemStack(Items.feather, count));
        }
        if (hasCap()) {
            flag(4, false);
            BaldEagleDeliveries.queue(this, new ItemStack(ModItems.FALCONRY_HOOD));
        }
    }

    public boolean isBreedingItem(ItemStack s) {
        return s != null && s.stackSize > 0 && s.getItem() == Items.rotten_flesh;
    }

    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityBaldEagle(worldObj);
    }

    private boolean freshHand(EntityPlayer p, ItemStack hand, ItemStack snapshot, boolean creative) {
        return isEntityAlive() && p.isEntityAlive()
            && p.worldObj == worldObj
            && getDistanceSqToEntity(p) <= 36
            && p.getHeldItem() == hand
            && ItemStack.areItemStacksEqual(hand, snapshot)
            && p.capabilities.isCreativeMode == creative;
    }

    private static void consume(EntityPlayer p, ItemStack hand) {
        if (!p.capabilities.isCreativeMode && --hand.stackSize <= 0)
            p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
    }

    @Override
    public boolean interact(EntityPlayer p) {
        if (worldObj.isRemote) return true;
        if (acting || !isEntityAlive() || p.worldObj != worldObj || getDistanceSqToEntity(p) > 36) return false;
        ItemStack hand = p.getHeldItem(), snap = hand == null ? null : hand.copy();
        boolean creative = p.capabilities.isCreativeMode;
        acting = true;
        try {
            if (isBreedingItem(hand)) {
                if (isChild()) {
                    if (!permit(Kind.FEED, p, snap) || !freshHand(p, hand, snap, creative) || !isChild()) return false;
                    int age = getGrowingAge(), gain = (int) ((-age / 20) * .1F) * 20;
                    consume(p, hand);
                    int next = Math.min(0, age + gain);
                    forcedAge += next - age;
                    setGrowingAge(next == 0 ? forcedAge : next);
                    worldObj.setEntityState(this, (byte) 70);
                    return true;
                }
                if (getGrowingAge() != 0 || isInLove()
                    || isPerched()
                    || isLaunched()
                    || !permit(Kind.FEED, p, snap)
                    || !freshHand(p, hand, snap, creative)
                    || getGrowingAge() != 0
                    || isInLove()) return false;
                consume(p, hand);
                setCommand(0);
                setFlying(false);
                func_146082_f(p);
                return true;
            }
            if (BaldEagleRegistry.food(hand) && getHealth() < getMaxHealth()) {
                if (!permit(Kind.FEED, p, snap) || !freshHand(p, hand, snap, creative) || getHealth() >= getMaxHealth())
                    return false;
                consume(p, hand);
                heal(10);
                worldObj.setEntityState(this, (byte) 7);
                return true;
            }
            if (BaldEagleRegistry.tameable(hand) && !isTamed()) {
                if (!permit(Kind.TAME, p, snap) || !freshHand(p, hand, snap, creative) || isTamed()) return false;
                boolean success = rand.nextBoolean();
                // Legacy Forge has no AnimalTameEvent; Kind.TAME above protects payment and ownership.
                if (!freshHand(p, hand, snap, creative) || isTamed()) return false;
                ItemStack one = snap.copy();
                one.stackSize = 1;
                ItemStack container = !creative && one.getItem()
                    .hasContainerItem(one) ? one.getItem()
                        .getContainerItem(one) : null;
                if (!freshHand(p, hand, snap, creative) || isTamed()) return false;
                consume(p, hand);
                if (container != null) BaldEagleDeliveries.queue(this, container);
                if (success) {
                    setTamed(true);
                    func_152115_b(
                        p.getUniqueID()
                            .toString());
                    setCommand(1);
                    setAttackTarget(null);
                }
                worldObj.setEntityState(this, (byte) (success ? 7 : 6));
                return true;
            }
            if (!isOwner(p)) return false;
            if (hand != null && hand.getItem() == ModItems.FALCONRY_HOOD && !isChild() && !hasCap()) {
                if (!permit(Kind.HOOD, p, snap) || !freshHand(p, hand, snap, creative)
                    || !isOwner(p)
                    || isChild()
                    || hasCap()) return false;
                consume(p, hand);
                setCap(true);
                return true;
            }
            if (hand != null && hand.getItem() == Items.shears && hasCap()) {
                if (!permit(Kind.SHEAR, p, snap) || !freshHand(p, hand, snap, creative) || !isOwner(p) || !hasCap())
                    return false;
                setCap(false);
                if (!creative) hand.damageItem(1, p);
                BaldEagleDeliveries.queue(this, new ItemStack(ModItems.FALCONRY_HOOD));
                playSound("mob.sheep.shear", 1, 1);
                return true;
            }
            if (hand != null && hand.getItem() == ModItems.FALCONRY_GLOVE) return perch(p);
            if (hand != null && hand.interactWithEntity(p, this)) return true;
            if (!permit(Kind.COMMAND, p, snap) || !freshHand(p, hand, snap, creative) || !isOwner(p)) return false;
            setLaunched(false);
            setCommand((getCommand() + 1) % 3);
            p.addChatMessage(
                new ChatComponentTranslation("entity.mobrewind.all.command_" + getCommand(), getCommandSenderName()));
            return true;
        } finally {
            acting = false;
        }
    }

    public static boolean glove(EntityPlayer p) {
        return p != null && p.getHeldItem() != null
            && p.getHeldItem()
                .getItem() == ModItems.FALCONRY_GLOVE;
    }

    public static EntityBaldEagle perchedOn(EntityPlayer p) {
        for (Object o : p.worldObj.loadedEntityList) if (o instanceof EntityBaldEagle) {
            EntityBaldEagle a = (EntityBaldEagle) o;
            if (a.isEntityAlive() && a.perchOwner() == p) return a;
        }
        return null;
    }

    private boolean perchValid(EntityPlayer p) {
        return isEntityAlive() && !noAI
            && !isChild()
            && isOwner(p)
            && p.isEntityAlive()
            && p.worldObj == worldObj
            && glove(p)
            && !isPerched()
            && ridingEntity == null
            && riddenByEntity == null
            && getDistanceSqToEntity(p) < 9
            && perchedOn(p) == null;
    }

    public boolean perch(EntityPlayer p) {
        if (worldObj.isRemote || perching || !perchValid(p)) return false;
        perching = true;
        try {
            if (!permit(Kind.PERCH, p, p.getHeldItem()) || !perchValid(p)) return false;
            endControl();
            setLaunched(false);
            setSitting(false);
            setFlying(false);
            setTackling(false);
            setAttackTarget(null);
            stopMoving();
            perchUuid = p.getUniqueID();
            dataWatcher.updateObject(23, p.getEntityId());
            boardingCooldown = 30;
            positionOnGlove(p);
            trace("PERCH");
            return true;
        } finally {
            perching = false;
        }
    }

    public void releasePerch() {
        perchUuid = null;
        dataWatcher.updateObject(23, -1);
        boardingCooldown = 30;
    }

    private void positionOnGlove(EntityPlayer p) {
        double angle = Math.toRadians(p.renderYawOffset - 315);
        setPosition(p.posX + .6 * Math.sin(Math.PI + angle), p.posY + p.height * .45, p.posZ + .6 * Math.cos(angle));
        rotationYaw = p.rotationYaw - 67.5F;
        prevRotationYaw = p.prevRotationYaw - 67.5F;
        motionX = motionY = motionZ = 0;
    }

    /** A release request contains no coordinates or target ID. All targeting is a current server ray. */
    public boolean launch(EntityPlayer p) {
        if (worldObj.isRemote || acting
            || noAI
            || !isEntityAlive()
            || !isOwner(p)
            || perchOwner() != p
            || !glove(p)
            || !p.isEntityAlive()) return false;
        acting = true;
        try {
            ItemStack hand = p.getHeldItem(), snap = hand.copy();
            boolean creative = p.capabilities.isCreativeMode;
            if (!permit(Kind.LAUNCH, p, snap) || !freshHand(p, hand, snap, creative)
                || noAI
                || !isOwner(p)
                || perchOwner() != p
                || !glove(p)) return false;
            if (hasCap()) for (Object o : worldObj.loadedEntityList) if (o instanceof EntityBaldEagle && o != this
                && ((EntityBaldEagle) o).isControlled()
                && ((EntityBaldEagle) o).isOwner(p)) return false;
            EntityLivingBase target = rayTarget(p, 128);
            double x = p.posX, y = p.posY + p.getEyeHeight(), z = p.posZ;
            AxisAlignedBB box = AxisAlignedBB
                .getBoundingBox(x - width * .5, y, z - width * .5, x + width * .5, y + height, z + width * .5);
            if (!clear(box, false)) return false;
            releasePerch();
            setPosition(x, y, z);
            setCommand(0);
            setLaunched(true);
            rotationYaw = p.rotationYaw;
            prevRotationYaw = rotationYaw;
            if (hasCap()) {
                setFlying(true);
                flag(16, true);
                dataWatcher.updateObject(24, rand.nextInt(Integer.MAX_VALUE - 1) + 1);
                controlTime = 10;
                controlYaw = p.rotationYaw;
                controlPitch = p.rotationPitch;
                lastControlTick = Long.MIN_VALUE;
                lease.around(this);
                trace("CONTROL_BEGIN");
            } else if (validVictim(target)) {
                setFlying(true);
                setAttackTarget(target);
            } else {
                setLaunched(false);
                setCommand(2);
            }
            trace("LAUNCH");
            return true;
        } finally {
            acting = false;
        }
    }

    private EntityLivingBase rayTarget(EntityPlayer p, double reach) {
        Vec3 start = Vec3.createVectorHelper(p.posX, p.posY + p.getEyeHeight(), p.posZ), look = p.getLook(1);
        // Ray tracing in legacy may request chunks. Stop at the first unavailable block before calling it.
        for (double d = 0; d <= reach; d += .5) {
            Vec3 point = start.addVector(look.xCoord * d, look.yCoord * d, look.zCoord * d);
            if (!worldObj.blockExists(
                MathHelper.floor_double(point.xCoord),
                MathHelper.floor_double(point.yCoord),
                MathHelper.floor_double(point.zCoord))) {
                reach = Math.max(0, d - .5);
                break;
            }
        }
        Vec3 end = start.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
        // Legacy World.rayTraceBlocks MUTATES its starting Vec3 while stepping the grid.
        net.minecraft.util.MovingObjectPosition block = worldObj.rayTraceBlocks(
            Vec3.createVectorHelper(start.xCoord, start.yCoord, start.zCoord),
            Vec3.createVectorHelper(end.xCoord, end.yCoord, end.zCoord));
        double distance = block == null ? reach : start.distanceTo(block.hitVec);
        if (MobRewind.isDebugMode() && getCustomNameTag().startsWith("EagleNetwork")) MobRewind.LOG.info(
            "[EagleRayQA] start={} end={} yaw={} pitch={} reach={} blockDistance={}",
            start,
            end,
            p.rotationYaw,
            p.rotationPitch,
            reach,
            distance);
        EntityLivingBase best = null;
        for (Object o : worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            p.boundingBox.addCoord(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach)
                .expand(1, 1, 1))) {
            EntityLivingBase e = (EntityLivingBase) o;
            if (!validVictim(e) || !e.canBeCollidedWith() || e.ridingEntity == p) continue;
            net.minecraft.util.MovingObjectPosition hit = e.boundingBox
                .expand(e.getCollisionBorderSize(), e.getCollisionBorderSize(), e.getCollisionBorderSize())
                .calculateIntercept(start, end);
            if (MobRewind.isDebugMode() && getCustomNameTag().startsWith("EagleNetwork")) MobRewind.LOG.info(
                "[EagleRayQA] candidate={} box={} intercept={}",
                e,
                e.boundingBox,
                hit == null ? null : hit.hitVec);
            if (hit != null && start.distanceTo(hit.hitVec) < distance) {
                distance = start.distanceTo(hit.hitVec);
                best = e;
            }
        }
        return best;
    }

    public boolean control(EntityPlayer p, int epoch, float yaw, float pitch, boolean release) {
        if (worldObj.isRemote || acting
            || noAI
            || !isEntityAlive()
            || !isOwner(p)
            || !p.isEntityAlive()
            || p.worldObj != worldObj
            || !isControlled()
            || !hasCap()
            || !isLaunched()
            || isPerched()
            || epoch != controlEpoch()
            || !Float.isFinite(yaw)
            || !Float.isFinite(pitch)) return false;
        if (release || p.isSneaking() || getDistanceSqToEntity(p) > 150 * 150) {
            trace("CONTROL_RELEASE input=" + release + " sneak=" + p.isSneaking());
            endControl();
            return true;
        }
        long now = worldObj.getTotalWorldTime();
        if (now == lastControlTick) return false;
        acting = true;
        try {
            if (!permit(Kind.CONTROL, p, null) || !isEntityAlive()
                || noAI
                || !isOwner(p)
                || !isControlled()
                || epoch != controlEpoch()
                || !hasCap()
                || p.worldObj != worldObj) return false;
            lastControlTick = now;
            controlYaw = MathHelper.wrapAngleTo180_float(yaw);
            controlPitch = MathHelper.clamp_float(pitch, -85, 85);
            controlTime = 10;
            return true;
        } finally {
            acting = false;
        }
    }

    public void endControl() {
        flag(16, false);
        controlTime = 0;
        if (lease != null) lease.returnFlight(this);
    }

    public int leasedChunks() {
        return lease.size();
    }

    public boolean shouldHoodedReturn() {
        EntityLivingBase p = owner();
        return !isEntityAlive() || !isLaunched()
            || !hasCap()
            || p == null
            || !p.isEntityAlive()
            || p.isSneaking()
            || launchTime > 12000
            || inPortal;
    }

    private boolean clear(AxisAlignedBB b, boolean water) {
        return b.minY >= 0 && b.maxY < worldObj.getActualHeight()
            && worldObj.checkChunksExist(
                MathHelper.floor_double(b.minX) - 1,
                MathHelper.floor_double(b.minY),
                MathHelper.floor_double(b.minZ) - 1,
                MathHelper.floor_double(b.maxX) + 1,
                MathHelper.floor_double(b.maxY),
                MathHelper.floor_double(b.maxZ) + 1)
            && worldObj.func_147461_a(b)
                .isEmpty()
            && (water || !worldObj.isAnyLiquid(b));
    }

    public boolean teleportToOwner() {
        EntityLivingBase p = owner();
        if (acting || noAI || p == null || !p.isEntityAlive() || !isEntityAlive()) return false;
        acting = true;
        try {
            double x = p.posX, y = p.posY + p.height, z = p.posZ;
            EnderTeleportEvent event = new EnderTeleportEvent(this, x, y, z, 0);
            if (!permit(Kind.TELEPORT, p, null) || MinecraftForge.EVENT_BUS.post(event)
                || !isEntityAlive()
                || noAI
                || owner() != p
                || !p.isEntityAlive()
                || p.worldObj != worldObj
                || !Double.isFinite(event.targetX + event.targetY + event.targetZ)
                || p.getDistanceSq(event.targetX, event.targetY, event.targetZ) > 16) return false;
            AxisAlignedBB b = boundingBox
                .getOffsetBoundingBox(event.targetX - posX, event.targetY - posY, event.targetZ - posZ);
            if (!clear(b, false)) return false;
            setPosition(event.targetX, event.targetY, event.targetZ);
            motionX = motionY = motionZ = 0;
            returnTime = 0;
            trace("RETURN_TELEPORT");
            return true;
        } finally {
            acting = false;
        }
    }

    public boolean capture(EntityLivingBase e) {
        if (worldObj.isRemote || acting
            || noAI
            || !smallPrey(e)
            || isPerched()
            || riddenByEntity != null
            || e.ridingEntity != null
            || e.riddenByEntity != null
            || e instanceof EntityPlayer
            || !contact(e, 2.5)) return false;
        acting = true;
        try {
            if (!permit(Kind.CAPTURE, e, null) || !isEntityAlive()
                || noAI
                || !smallPrey(e)
                || isPerched()
                || riddenByEntity != null
                || e.ridingEntity != null
                || e.riddenByEntity != null
                || !contact(e, 2.5)) return false;
            e.mountEntity(this);
            if (e.ridingEntity != this) return false;
            carryTimer = 0;
            timeFlying = 0;
            setFlying(true);
            setAttackTarget(null);
            trace("CAPTURE");
            return true;
        } finally {
            acting = false;
        }
    }

    private boolean contact(EntityLivingBase e, double extra) {
        return validVictim(e) && getDistanceToEntity(e) < e.width + extra && canEntityBeSeen(e);
    }

    public boolean attackEntityAsMob(Entity e) {
        if (worldObj.isRemote || noAI
            || acting
            || attackTimer > 0
            || attackProgress > 0
            || !(e instanceof EntityLivingBase)
            || !contact((EntityLivingBase) e, isSitting() ? 1 : 5)) return false;
        biteVictim = (EntityLivingBase) e;
        attackTimer = 5;
        dataWatcher.updateObject(22, attackTimer);
        return true;
    }

    private boolean strike(EntityLivingBase e, float amount, double reach) {
        if (acting || noAI || !isEntityAlive() || !contact(e, reach)) return false;
        acting = true;
        try {
            if (!permit(Kind.ATTACK, e, null) || noAI || !isEntityAlive() || !contact(e, reach)) return false;
            float before = e.getHealth() + e.getAbsorptionAmount();
            return e.attackEntityFrom(DamageSource.causeMobDamage(this), amount)
                && e.getHealth() + e.getAbsorptionAmount() < before;
        } finally {
            acting = false;
        }
    }

    public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        Entity p = riddenByEntity;
        double angle = Math.toRadians(renderYawOffset);
        p.setPosition(
            posX - .3 * Math.sin(angle),
            posY - .3
                + (p instanceof EntityLivingBase && BaldEagleRegistry.fish((EntityLivingBase) p) && !p.isInWater() ? .1
                    : 0)
                + p.height * .3,
            posZ + .3 * Math.cos(angle));
        p.rotationYaw = renderYawOffset + 90;
        if (p instanceof EntityLivingBase) {
            ((EntityLivingBase) p).renderYawOffset = p.rotationYaw;
            ((EntityLivingBase) p).rotationYawHead = p.rotationYaw;
        }
    }

    public boolean canBeRiddenInWater(Entity rider) {
        return true;
    }

    public void onLivingUpdate() {
        prevAttackProgress = attackProgress;
        prevFlyProgress = flyProgress;
        prevTackleProgress = tackleProgress;
        prevSitProgress = sitProgress;
        prevSwoopProgress = swoopProgress;
        prevFlapAmount = flapAmount;
        prevBirdPitch = birdPitch;
        super.onLivingUpdate();
        if (worldObj.isRemote && growthParticles > 0 && growthParticles-- % 4 == 0) worldObj.spawnParticle(
            "happyVillager",
            posX + (rand.nextDouble() - .5) * width,
            posY + .5 + rand.nextDouble() * height,
            posZ + (rand.nextDouble() - .5) * width,
            0,
            0,
            0);
        if (!worldObj.isRemote) {
            // Offline/proxied clients can have a different local profile UUID. Presentation only;
            // all server ownership and packet authorization still use the persisted UUID above.
            EntityLivingBase resolvedOwner = owner();
            dataWatcher.updateObject(26, resolvedOwner == null ? -1 : resolvedOwner.getEntityId());
            if (boardingCooldown > 0) boardingCooldown--;
            if (tackleCooldown > 0) tackleCooldown--;
            if (isFlying()) timeFlying++;
            else timeFlying = 0;
            if (isLaunched()) launchTime++;
            else launchTime = 0;
            if (isControlled() && (shouldHoodedReturn() || --controlTime <= 0)) {
                trace("CONTROL_END timer=" + controlTime + " return=" + shouldHoodedReturn());
                endControl();
            }
            if (isControlled()) {
                double moved = (posX - prevPosX) * (posX - prevPosX) + (posY - prevPosY) * (posY - prevPosY)
                    + (posZ - prevPosZ) * (posZ - prevPosZ);
                controlStuckTime = moved < .01 ? controlStuckTime + 1 : 0;
                EntityLivingBase p = owner();
                if (p != null && getDistanceSqToEntity(p) > 900
                    && controlStuckTime > (MobConfig.falconryTeleportsBack ? 200 : 6000)) {
                    endControl();
                    teleportToOwner();
                }
            } else controlStuckTime = 0;
            if (lease.size() > 0 && (ticksExisted % 10 == 0 || lease.changedChunk(this))) lease.around(this);
            if (perchUuid != null && !isPerched()) {
                EntityPlayer p = worldObj.func_152378_a(perchUuid);
                if (p != null && isOwner(p) && glove(p) && perchedOn(p) == null)
                    dataWatcher.updateObject(23, p.getEntityId());
                else if (ticksExisted > 40) perchUuid = null;
            }
            if (isPerched()) {
                EntityPlayer p = perchOwner();
                if (p == null || !p.isEntityAlive() || !glove(p) || !isOwner(p)) {
                    releasePerch();
                    setLaunched(false);
                    setCommand(2);
                }
            }
            if (!noAI && attackTimer > 0) {
                if (attackTimer == 2) strike(biteVictim, 2, 2);
                attackTimer--;
                dataWatcher.updateObject(22, attackTimer);
            }
            if (!noAI && riddenByEntity instanceof EntityLivingBase) {
                EntityLivingBase carried = (EntityLivingBase) riddenByEntity;
                carryTimer++;
                if (carryTimer % 40 == 0) strike(carried, 1, 2.5);
                if (!carried.isEntityAlive() && carried.ridingEntity == this) carried.mountEntity(null);
            }
            float pitch = isFlying() ? MathHelper.clamp_float((float) (-motionY * 180 / Math.PI), -35, 35) : 0;
            dataWatcher.updateObject(25, approach(dataWatcher.getWatchableObjectFloat(25), pitch, 6));
            if (!noAI && isFlying()
                && onGround
                && timeFlying > 30
                && !isInWater()
                && !isControlled()
                && getAttackTarget() == null
                && riddenByEntity == null) setFlying(false);
            if (ticksExisted % 20 == 0) trace("TICK");
        }
        if (isPerched()) {
            EntityPlayer p = perchOwner();
            if (p != null) positionOnGlove(p);
        }
        flyProgress = approach(flyProgress, isFlying() ? 5 : 0, 1);
        tackleProgress = approach(tackleProgress, isTackling() ? 5 : 0, 1);
        sitProgress = approach(sitProgress, isSitting() || isPerched() ? 5 : 0, 1);
        attackProgress = approach(attackProgress, getAttackTimer() > 0 ? 5 : 0, 1);
        birdPitch = dataWatcher.getWatchableObjectFloat(25);
        float yMot = birdPitch;
        if (yMot < .1F) {
            flapAmount = MathHelper.clamp_float(-yMot * .2F, 0, 1);
            swoopProgress = approach(swoopProgress, 0, 1);
        } else {
            flapAmount = approach(flapAmount, 0, .1F);
            swoopProgress = approach(swoopProgress, Math.min(5, yMot * .2F), 1);
        }
        if (isTackling()) flapAmount = Math.min(2, flapAmount + .2F);
        rotationYawHead = renderYawOffset = rotationYaw;
        prevRotationYawHead = prevRenderYawOffset = prevRotationYaw;
    }

    private static float approach(float a, float b, float step) {
        return a + MathHelper.clamp_float(b - a, -step, step);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public void handleHealthUpdate(byte state) {
        if (state == 70) growthParticles = 40;
        else super.handleHealthUpdate(state);
    }

    public void moveEntityWithHeading(float side, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            fallDistance = 0;
            double dx = posX - prevPosX, dz = posZ - prevPosZ;
            prevLimbSwingAmount = limbSwingAmount;
            limbSwingAmount += ((float) Math.min(1, Math.sqrt(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
            limbSwing += limbSwingAmount;
            return;
        }
        if (isPerched()) {
            motionX = motionY = motionZ = 0;
            return;
        }
        if (isFlying()) {
            if (!noAI && isCollidedHorizontally && movement.isUpdating()) motionY = Math.min(.3, motionY + .1);
            double speed = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
            if (speed > .75) {
                motionX *= .75 / speed;
                motionY *= .75 / speed;
                motionZ *= .75 / speed;
            }
            moveEntity(motionX, motionY, motionZ);
            motionX *= .91;
            motionY *= .91;
            motionZ *= .91;
            fallDistance = 0;
        } else {
            super.moveEntityWithHeading(mayMove() ? side : 0, mayMove() ? forward : 0);
            if (!onGround && motionY < 0) motionY *= .6;
        }
    }

    public void applyEntityCollision(Entity e) {
        if (e == perchOwner() || e == riddenByEntity) return;
        super.applyEntityCollision(e);
    }

    public void setDead() {
        endControl();
        lease.close();
        releasePerch();
        super.setDead();
    }

    private void navigate(double x, double y, double z, double speed) {
        if (isFlying()) {
            getNavigator().clearPathEntity();
            movement.setMoveTo(x, y, z, speed);
        } else if (--repathTime <= 0) {
            repathTime = 10;
            getNavigator().tryMoveToXYZ(x, y, z, speed);
        }
    }

    private void brain() {
        if (isPerched() || ridingEntity != null || isSitting()) {
            stopMoving();
            setTackling(false);
            return;
        }
        if (isControlled()) {
            setAttackTarget(null);
            setSitting(false);
            setFlying(true);
            double yaw = Math.toRadians(controlYaw + 90), pitch = Math.toRadians(controlPitch);
            navigate(posX + 4.5 * Math.cos(yaw), posY - 3 * Math.sin(pitch), posZ + 3 * Math.sin(yaw), 1.2);
            EntityLivingBase victim = null;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(3, 3, 3))) {
                EntityLivingBase e = (EntityLivingBase) o;
                if (validVictim(e) && contact(e, 4)
                    && (victim == null || getDistanceSqToEntity(e) < getDistanceSqToEntity(victim))) victim = e;
            }
            setTackling(victim != null && tackleCooldown == 0);
            if (victim != null && tackleCooldown == 0 && contact(victim, 2)) {
                float speed = (float) Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
                strike(
                    victim,
                    5 + (float) Math.ceil(MathHelper.clamp_float(speed + .2F, 0, 1.2F) * 3.333F) + rand.nextInt(2),
                    2);
                tackleCooldown = 22;
            }
            return;
        }
        if (!mayMove()) {
            stopMoving();
            setTackling(false);
            return;
        }
        EntityLivingBase target = getAttackTarget();
        if (target != null && (!validVictim(target) || getDistanceSqToEntity(target) > 64 * 64)) {
            setAttackTarget(null);
            target = null;
            circleTime = 0;
        }
        if (isInLove() && target == null && riddenByEntity == null) {
            court();
            return;
        }
        mate = null;
        mateTime = 0;
        if (riddenByEntity != null) {
            setFlying(true);
            setTackling(true);
            wander();
            return;
        }
        if (target == null && isLaunched()) {
            returnToGlove();
            return;
        }
        if (target == null && getCommand() == 1 && owner() != null && owner().isEntityAlive()) {
            EntityLivingBase p = owner();
            double d = getDistanceSqToEntity(p);
            if (d >= 625) following = true;
            if (d <= 4) following = false;
            if (following) {
                if (d >= 144 && !getLeashed() && ticksExisted % 10 == 0 && teleportToOwner()) return;
                if (d > 225) setFlying(true);
                if (isFlying() && d < 100 && !overWater()) {
                    Vec3 ground = groundAt(posX, posZ);
                    if (ground != null) navigate(ground.xCoord, ground.yCoord, ground.zCoord, 1);
                    if (onGround) setFlying(false);
                } else navigate(p.posX, p.posY + (isFlying() ? p.height : 0), p.posZ, 1);
                return;
            }
            // The original permits nearby orbiting/idle behavior until the 25-block follow threshold.
        }
        if (target == null && !isLaunched() && getCommand() == 0 && !isChild() && --searchTime <= 0) {
            searchTime = 55;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(32, 32, 32))) {
                EntityLivingBase e = (EntityLivingBase) o;
                if (BaldEagleRegistry.prey(e) && validVictim(e)
                    && canEntityBeSeen(e)
                    && (target == null || getDistanceSqToEntity(e) < getDistanceSqToEntity(target))) target = e;
            }
            if (target != null) {
                setAttackTarget(target);
                destination = false;
                circleTime = 0;
            }
        }
        if (target != null) {
            idleOrbitCenter = null;
            hunt(target);
            return;
        }
        setTackling(false);
        if (!isFlying()) {
            if (--temptTime <= 0) {
                temptTime = 15;
                tempting = worldObj.getClosestPlayerToEntity(this, 10);
            }
            EntityPlayer p = tempting;
            if (p != null && p.isEntityAlive()
                && p.worldObj == worldObj
                && getDistanceSqToEntity(p) <= 100
                && (BaldEagleRegistry.tameable(p.getHeldItem()) || BaldEagleRegistry.food(p.getHeldItem()))) {
                if (getDistanceSqToEntity(p) > 6.25) navigate(p.posX, p.posY, p.posZ, 1.1);
                else stopMoving();
                return;
            }
            tempting = null;
        }
        if (isInWater() && !isChild()) {
            setFlying(true);
            motionY += .05;
        }
        wander();
    }

    private void hunt(EntityLivingBase target) {
        if (circleTime > 0) {
            circleTime--;
            setFlying(true);
            setTackling(false);
            orbitAngle += 5;
            double a = Math.toRadians(orbitAngle);
            navigate(
                target.posX + 5 * Math.cos(a),
                Math.min(worldObj.getActualHeight() - 3, target.posY + target.height + 4),
                target.posZ + 5 * Math.sin(a),
                1.2);
            return;
        }
        if (isLaunched() || getDistanceSqToEntity(target) > 144 || target.isInWater() || isInWater()) setFlying(true);
        setTackling(isFlying() || isInWater());
        navigate(
            target.posX,
            target.posY + (isFlying() ? Math.min(target.height, 1) : 0),
            target.posZ,
            isInWater() ? 1.3 : 1);
        if (contact(target, 2.5)) {
            if (isTackling()) {
                if (smallPrey(target)) {
                    capture(target);
                } else if (tackleCooldown == 0) {
                    boolean hit = strike(target, 5, 2.5);
                    tackleCooldown = 10;
                    if (hit) {
                        circleTime = 60 + rand.nextInt(60);
                        orbitAngle = rotationYaw;
                        setTackling(false);
                        setFlying(true);
                        trace("SLASH_ORBIT");
                    }
                }
            } else attackEntityAsMob(target);
        }
    }

    private void returnToGlove() {
        EntityLivingBase p = owner();
        setTackling(false);
        if (p == null || !p.isEntityAlive()) {
            if (onGround) {
                setLaunched(false);
                setCommand(2);
            } else {
                Vec3 g = groundAt(posX, posZ);
                if (g != null) navigate(g.xCoord, g.yCoord, g.zCoord, 1);
            }
            return;
        }
        setFlying(true);
        double dx = p.posX - posX, dz = p.posZ - posZ;
        double y = p.posY + p.getEyeHeight() + (dx * dx + dz * dz > 196 ? 5 : 0);
        navigate(p.posX, y, p.posZ, 1);
        if (motionX * motionX + motionY * motionY + motionZ * motionZ < .03) returnTime++;
        else returnTime = 0;
        if (returnTime > 200 && returnTime % 40 == 1) teleportToOwner();
        if (getDistanceToEntity(p) < p.width + 1.4) {
            if (p instanceof EntityPlayer && glove((EntityPlayer) p) && perchedOn((EntityPlayer) p) == null)
                perch((EntityPlayer) p);
            else {
                setLaunched(false);
                setCommand(2);
            }
        }
    }

    private boolean overWater() {
        Vec3 ground = groundAt(posX, posZ);
        return ground == null || worldObj
            .getBlock(
                MathHelper.floor_double(ground.xCoord),
                MathHelper.floor_double(ground.yCoord - .1),
                MathHelper.floor_double(ground.zCoord))
            .getMaterial()
            .isLiquid();
    }

    private Vec3 groundAt(double x, double z) {
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z),
            y = Math.min(worldObj.getActualHeight() - 2, MathHelper.floor_double(posY));
        if (!worldObj.blockExists(bx, y, bz)) return null;
        while (y > 1 && worldObj.isAirBlock(bx, y, bz)) y--;
        if (y <= 1) return null;
        return Vec3.createVectorHelper(bx + .5, y + 1, bz + .5);
    }

    private void wander() {
        if (idleOrbitCooldown < 0) idleOrbitCooldown++;
        if (idleOrbitCenter != null && (isInWater() || onGround
            || ++idleOrbitTime >= idleOrbitMax
            || --idleOrbitCooldown <= 0
            || isCollidedHorizontally)) {
            idleOrbitCenter = null;
            idleOrbitCooldown = -400 - rand.nextInt(400);
        }
        if (destination) {
            if (--idleTime <= 0 || getDistanceSq(destX, destY, destZ) < 1 || isCollidedHorizontally) {
                stopMoving();
                return;
            }
            navigate(destX, destY, destZ, 1);
            if (landing && onGround) {
                setFlying(false);
                stopMoving();
            }
            return;
        }
        if (!isFlying() && rand.nextInt(15) != 0) return;
        if (isFlying() && !onGround && idleOrbitCooldown == 0 && rand.nextInt(6) == 0) {
            idleOrbitCenter = Vec3.createVectorHelper(Math.floor(posX), Math.floor(posY), Math.floor(posZ));
            idleOrbitCooldown = 400;
            idleOrbitTime = 0;
            idleOrbitMax = 360 + (int) (360 * rand.nextFloat());
            idleOrbitSpeed = 4 + rand.nextInt(5);
            idleOrbitClockwise = rand.nextBoolean();
        }
        if (idleOrbitCenter != null && isFlying()) {
            EntityLivingBase p = getCommand() == 1 ? owner() : null;
            double cx = p == null ? idleOrbitCenter.xCoord : Math.floor(p.posX),
                cy = p == null ? idleOrbitCenter.yCoord : Math.floor(p.posY),
                cz = p == null ? idleOrbitCenter.zCoord : Math.floor(p.posZ);
            double angle = Math.toRadians(idleOrbitSpeed * (idleOrbitClockwise ? -ticksExisted : ticksExisted)),
                radius = 4 + rand.nextInt(2), ox = cx + radius * Math.sin(angle), oy = cy + rand.nextInt(2) - 2,
                oz = cz + radius * Math.cos(angle);
            if (clear(boundingBox.getOffsetBoundingBox(ox - posX, oy - posY, oz - posZ), false)) {
                destX = ox;
                destY = oy;
                destZ = oz;
                destination = true;
                landing = false;
                idleTime = 160;
                navigate(ox, oy, oz, 1);
                return;
            }
        }
        boolean fly = !isChild() && (riddenByEntity != null || overWater()
            || isInWater()
            || !hasCap() && (onGround ? rand.nextBoolean() : rand.nextInt(7) > 0 && timeFlying < 700));
        boolean land = fly && riddenByEntity == null && timeFlying > 500 && !overWater();
        for (int i = 0; i < 8; i++) {
            double x = posX + rand.nextInt(25) - 12, z = posZ + rand.nextInt(25) - 12;
            Vec3 ground = groundAt(x, z);
            if (ground == null) continue;
            double y = land ? ground.yCoord : fly ? ground.yCoord + 4 + rand.nextInt(10) : ground.yCoord;
            if (y > worldObj.getActualHeight() - 3) continue;
            AxisAlignedBB b = boundingBox.getOffsetBoundingBox(x - posX, y - posY, z - posZ);
            if (!clear(b, false) || worldObj.rayTraceBlocks(
                Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ),
                Vec3.createVectorHelper(x, y + .1, z)) != null) continue;
            setFlying(fly);
            destX = x;
            destY = y;
            destZ = z;
            destination = true;
            landing = land;
            idleTime = 160;
            repathTime = 0;
            return;
        }
        if (isFlying() && onGround) setFlying(false);
    }

    private boolean breedingReady() {
        return isEntityAlive() && !noAI
            && !isChild()
            && getGrowingAge() == 0
            && isInLove()
            && !isPerched()
            && !isLaunched()
            && !isSitting()
            && getAttackTarget() == null;
    }

    private void court() {
        setFlying(false);
        setTackling(false);
        if (mate == null || !mate.breedingReady() || mate.worldObj != worldObj || getDistanceSqToEntity(mate) > 64) {
            mate = null;
            mateTime = 0;
            for (Object o : worldObj.getEntitiesWithinAABB(EntityBaldEagle.class, boundingBox.expand(8, 4, 8))) {
                EntityBaldEagle b = (EntityBaldEagle) o;
                if (b != this && b.breedingReady()
                    && (mate == null || getDistanceSqToEntity(b) < getDistanceSqToEntity(mate))) mate = b;
            }
        }
        if (mate == null) {
            stopMoving();
            return;
        }
        if (getDistanceSqToEntity(mate) > 4) navigate(mate.posX, mate.posY, mate.posZ, 1);
        else stopMoving();
        if (++mateTime >= 60 && getDistanceSqToEntity(mate) < 9) {
            breedWith(mate);
            mateTime = 0;
        }
    }

    public boolean breedWith(EntityBaldEagle other) {
        if (worldObj.isRemote || other == null
            || other == this
            || breeding
            || other.breeding
            || acting
            || other.acting
            || other.worldObj != worldObj
            || !breedingReady()
            || !other.breedingReady()
            || getDistanceSqToEntity(other) >= 9
            || !canEntityBeSeen(other)) return false;
        breeding = other.breeding = true;
        try {
            if (!permit(Kind.BREED, other, null) || !breedingReady()
                || !other.breedingReady()
                || other.worldObj != worldObj
                || getDistanceSqToEntity(other) >= 9
                || !canEntityBeSeen(other)) return false;
            EntityBaldEagle child = new EntityBaldEagle(worldObj);
            child.setGrowingAge(-24000);
            child.setPosition(posX, posY, posZ);
            if (!clear(child.boundingBox, false)) return false;
            int loveA = ((AccessorAnimalLove) (Object) this).mobrewind$getLoveTime(),
                loveB = ((AccessorAnimalLove) (Object) other).mobrewind$getLoveTime();
            setGrowingAge(6000);
            other.setGrowingAge(6000);
            resetInLove();
            other.resetInLove();
            if (!worldObj.spawnEntityInWorld(child)) {
                child.setDead();
                if (isEntityAlive() && getGrowingAge() == 6000 && !isInLove()) {
                    setGrowingAge(0);
                    ((AccessorAnimalLove) (Object) this).mobrewind$setLoveTime(loveA);
                }
                if (other.isEntityAlive() && other.getGrowingAge() == 6000 && !other.isInLove()) {
                    other.setGrowingAge(0);
                    ((AccessorAnimalLove) (Object) other).mobrewind$setLoveTime(loveB);
                }
                return false;
            }
            worldObj.setEntityState(this, (byte) 18);
            if (worldObj.getGameRules()
                .getGameRuleBooleanValue("doMobLoot"))
                worldObj.spawnEntityInWorld(
                    new net.minecraft.entity.item.EntityXPOrb(worldObj, posX, posY, posZ, 1 + rand.nextInt(7)));
            trace("BIRTH");
            return true;
        } finally {
            breeding = other.breeding = false;
        }
    }

    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("NoAI", noAI);
        n.setBoolean("Flying", isFlying());
        n.setBoolean("HasCap", hasCap());
        n.setBoolean("Launched", isLaunched());
        n.setInteger("EagleCommand", getCommand());
        n.setBoolean("BirdSitting", isSitting());
        n.setInteger("LaunchTime", launchTime);
        n.setInteger("AttackTime", attackTimer);
        n.setInteger("CarryTime", carryTimer);
        n.setInteger("TackleCooldown", tackleCooldown);
        n.setInteger("CircleTime", circleTime);
        n.setInteger("TimeFlying", timeFlying);
        n.setInteger("BoardingCooldown", boardingCooldown);
        n.setInteger("ForcedAge", forcedAge);
        if (perchUuid != null) n.setString("PerchOwner", perchUuid.toString());
    }

    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setCommand(n.getInteger("EagleCommand"));
        setSitting(n.getBoolean("BirdSitting"));
        setCap(n.getBoolean("HasCap"));
        setLaunched(n.getBoolean("Launched"));
        setFlying(n.getBoolean("Flying"));
        launchTime = MathHelper.clamp_int(n.getInteger("LaunchTime"), 0, 12001);
        carryTimer = Math.max(0, n.getInteger("CarryTime"));
        tackleCooldown = MathHelper.clamp_int(n.getInteger("TackleCooldown"), 0, 22);
        circleTime = MathHelper.clamp_int(n.getInteger("CircleTime"), 0, 119);
        timeFlying = Math.max(0, n.getInteger("TimeFlying"));
        boardingCooldown = MathHelper.clamp_int(n.getInteger("BoardingCooldown"), 0, 30);
        forcedAge = MathHelper.clamp_int(n.getInteger("ForcedAge"), 0, 24000);
        // A saved strike cannot reacquire a different target; retain its visual recovery, not an unbound damage intent.
        attackTimer = 0;
        attackProgress = MathHelper.clamp_int(n.getInteger("AttackTime"), 0, 5);
        try {
            perchUuid = UUID.fromString(n.getString("PerchOwner"));
        } catch (IllegalArgumentException e) {
            perchUuid = null;
        }
        endControl();
        setNoAI(n.getBoolean("NoAI"));
    }

    private void trace(String event) {
        if (MobRewind.isDebugMode()
            && (getCustomNameTag().startsWith("EagleQa") || getCustomNameTag().startsWith("EagleNetwork")
                || "1".equals(System.getenv("MOBREWIND_EAGLE_TRACE"))))
            MobRewind.LOG.info(
                "[BaldEagleTrace] {} id={} tick={} pos={},{},{} yaw={} pitch={} fly={} tackle={} command={} perch={} launched={} controlled={} target={} carrying={} circle={} attack={} cooldown={} leases={}",
                event,
                getEntityId(),
                ticksExisted,
                posX,
                posY,
                posZ,
                rotationYaw,
                birdPitch,
                isFlying(),
                isTackling(),
                getCommand(),
                isPerched(),
                isLaunched(),
                isControlled(),
                getAttackTarget() == null ? -1 : getAttackTarget().getEntityId(),
                riddenByEntity == null ? -1 : riddenByEntity.getEntityId(),
                circleTime,
                attackTimer,
                tackleCooldown,
                leasedChunks());
    }
}

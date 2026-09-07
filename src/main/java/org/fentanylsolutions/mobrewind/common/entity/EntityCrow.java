/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.crow.CrowRegistry;
import org.fentanylsolutions.mobrewind.api.crow.CrowTransferEvent;
import org.fentanylsolutions.mobrewind.common.entity.ai.CrowGoals;
import org.fentanylsolutions.mobrewind.common.entity.ai.CrowMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.DirectFlightNavigator;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

public final class EntityCrow extends EntityTameable implements IModernBabyGrowthAnimal {

    private static final int FLY = 20, PECK = 21, COMMAND = 22, SHOULDER_OWNER = 23, SHOULDER_SLOT = 24;
    private final CrowMoveHelper controller;
    private final PathNavigate groundNavigation, flightNavigation;
    private ChunkCoordinates perch;
    private UUID seedThrower;
    private int heldTicks, perchCooldown, boardingCooldown, timeFlying, intentAge;
    public int fleePumpkinFlag;
    public boolean aiItemFlag, aiItemFrameFlag;
    public float prevFlyProgress, flyProgress, prevAttackProgress, attackProgress, prevSitProgress, sitProgress;

    public EntityCrow(World world) {
        super(world);
        setSize(.45F, .45F);
        stepHeight = .6F;
        groundNavigation = getNavigator();
        groundNavigation.setAvoidsWater(true);
        flightNavigation = new DirectFlightNavigator(this, world);
        controller = new CrowMoveHelper(this);
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(controller);
        ((AccessorEntityAITasks) (Object) tasks).mobrewind$setTickRate(2);
        ((AccessorEntityAITasks) (Object) targetTasks).mobrewind$setTickRate(2);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new CrowGoals.Sit(this));
        tasks.addTask(2, new CrowGoals.Melee(this));
        // Breeding owns MOVE before following, food or gathering, including held-banana regressions.
        tasks.addTask(3, new EntityAIMate(this, 1) {

            @Override
            public boolean shouldExecute() {
                return free() && !isSitting() && super.shouldExecute();
            }

            @Override
            public void startExecuting() {
                setFlying(false);
                super.startExecuting();
            }

            @Override
            public boolean continueExecuting() {
                return free() && !isSitting() && super.continueExecuting();
            }
        });
        tasks.addTask(4, new CrowGoals.Follow(this));
        tasks.addTask(5, new CrowGoals.Deposit(this));
        tasks.addTask(5, new CrowGoals.Scatter(this));
        tasks.addTask(6, new CrowGoals.Pumpkin(this));
        tasks.addTask(7, new CrowGoals.Food(this));
        tasks.addTask(8, new CrowGoals.Crops(this));
        tasks.addTask(9, new CrowGoals.Idle(this));
        tasks.addTask(10, new EntityAIWatchClosest(this, EntityPlayer.class, 6));
        tasks.addTask(11, new EntityAILookIdle(this));
        targetTasks.addTask(2, new EntityAIOwnerHurtByTarget(this));
        targetTasks.addTask(3, new EntityAIOwnerHurtTarget(this));
        targetTasks.addTask(4, new EntityAIHurtByTarget(this, true) {

            @Override
            public boolean shouldExecute() {
                return !(getAITarget() instanceof EntityPlayer) && validVictim(getAITarget()) && super.shouldExecute();
            }
        });
        setEquipmentDropChance(0, 2);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLY, (byte) 0);
        dataWatcher.addObject(PECK, 0);
        dataWatcher.addObject(COMMAND, 0);
        dataWatcher.addObject(SHOULDER_OWNER, -1);
        dataWatcher.addObject(SHOULDER_SLOT, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(1);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public boolean isFlying() {
        return dataWatcher.getWatchableObjectByte(FLY) != 0;
    }

    public void setFlying(boolean flying) {
        flying = flying && !isChild() && !isSitting() && !isOnShoulder() && !isInLove();
        if (flying == isFlying()) return;
        if (controller != null) stopMoving();
        dataWatcher.updateObject(FLY, (byte) (flying ? 1 : 0));
        if (groundNavigation != null)
            ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(flying ? flightNavigation : groundNavigation);
        fallDistance = 0;
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(COMMAND);
    }

    public void setCommand(int command) {
        dataWatcher.updateObject(COMMAND, MathHelper.clamp_int(command, 0, 3));
        setSitting(getCommand() == 2);
        if (isSitting()) {
            setFlying(false);
            stopMoving();
        }
    }

    public boolean isOwner(EntityLivingBase e) {
        return e != null && isTamed()
            && e.getUniqueID()
                .toString()
                .equals(func_152113_b());
    }

    public boolean free() {
        return !isOnShoulder() && ridingEntity == null && riddenByEntity == null;
    }

    public boolean canSeekFood() {
        return free() && !isSitting() && !isInLove() && getHeldItem() == null && !validVictim(getAttackTarget());
    }

    public int getHeldTicks() {
        return heldTicks;
    }

    public int getTimeFlying() {
        return timeFlying;
    }

    public void stopMoving() {
        if (controller != null) controller.stop();
        getNavigator().clearPathEntity();
        setMoveForward(0);
        moveStrafing = 0;
    }

    public void moveTo(double x, double y, double z, double speed) {
        intentAge = 0;
        getNavigator().tryMoveToXYZ(x, y, z, speed);
    }

    public void peck() {
        dataWatcher.updateObject(PECK, 7);
    }

    public ChunkCoordinates getPerchPos() {
        return perch == null ? null : new ChunkCoordinates(perch);
    }

    public void setPerchPos(ChunkCoordinates p) {
        perch = p == null ? null : new ChunkCoordinates(p);
    }

    @Override
    public void setCurrentItemOrArmor(int slot, ItemStack stack) {
        if (slot == 0 && !ItemStack.areItemStacksEqual(getHeldItem(), stack)) {
            heldTicks = 0;
            seedThrower = null;
        }
        super.setCurrentItemOrArmor(slot, stack);
    }

    @Override
    public boolean handleWaterMovement() {
        inWater = worldObj.handleMaterialAcceleration(boundingBox.contract(.001, .001, .001), Material.water, this);
        if (inWater) {
            fallDistance = 0;
            extinguish();
        }
        return inWater;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevFlyProgress = flyProgress;
        prevAttackProgress = attackProgress;
        prevSitProgress = sitProgress;
        flyProgress = progress(flyProgress, isFlying());
        sitProgress = progress(sitProgress, isSitting() || isOnShoulder());
        attackProgress = progress(attackProgress, dataWatcher.getWatchableObjectInt(PECK) > 0);
        if (isOnShoulder()) updateShoulder();
        if (worldObj.isRemote) return;
        if (dataWatcher.getWatchableObjectInt(PECK) > 0)
            dataWatcher.updateObject(PECK, dataWatcher.getWatchableObjectInt(PECK) - 1);
        if (fleePumpkinFlag > 0) --fleePumpkinFlag;
        if (boardingCooldown > 0) --boardingCooldown;
        if (isFlying() && (isChild() || isInLove() || isSitting() || !free())) setFlying(false);
        timeFlying = isFlying() ? timeFlying + 1 : 0;
        if (++intentAge > 40 && isFlying()) controller.stop();
        if (getAttackTarget() != null && !validVictim(getAttackTarget())) setAttackTarget(null);
        if (getHeldItem() != null) {
            if (heldTicks < 100000) heldTicks++;
            if (heldTicks > 60 && CrowRegistry.food(getHeldItem()) && (!isTamed() || getHealth() < getMaxHealth()))
                consumeHeld();
        } else heldTicks = 0;
        if (perchCooldown > 0) --perchCooldown;
        if (isTamed() && perchCooldown == 0) {
            perchCooldown = 50;
            int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY - .2),
                z = MathHelper.floor_double(posZ);
            if (onGround && CrowRegistry.home(worldObj, x, y, z)) {
                heal(1);
                perch = new ChunkCoordinates(x, y, z);
                worldObj.setEntityState(this, (byte) 67);
            }
            if (getCommand() == 3 && perch != null
                && worldObj.blockExists(perch.posX, perch.posY, perch.posZ)
                && !CrowRegistry.home(worldObj, perch.posX, perch.posY, perch.posZ)) {
                perch = null;
                setCommand(2);
                worldObj.setEntityState(this, (byte) 68);
            }
        }
        if (MobRewind.isDebugMode() && hasCustomNameTag()
            && getCustomNameTag().startsWith("CrowTrace")
            && ticksExisted % 10 == 0
            && ticksExisted < 2400) trace("TICK");
    }

    private static float progress(float p, boolean up) {
        return MathHelper.clamp_float(p + (up ? 1 : -1), 0, 5);
    }

    public boolean takeDroppedItem(EntityItem item) {
        if (worldObj.isRemote || !canSeekFood()
            || item == null
            || item.isDead
            || item.worldObj != worldObj
            || item.age <= 40
            || item.delayBeforeCanPickup > 0
            || getDistanceSqToEntity(item) >= 1
            || !clearLine(item.posX, item.posY + .1, item.posZ)) return false;
        ItemStack original = item.getEntityItem();
        if (original == null || original.stackSize <= 0 || !isTamed() && !CrowRegistry.food(original)) return false;
        ItemStack snapshot = original.copy();
        if (MinecraftForge.EVENT_BUS
            .post(new CrowTransferEvent(this, CrowTransferEvent.Kind.PICKUP, item, null, null, snapshot))
            || !canSeekFood()
            || item.isDead
            || !ItemStack.areItemStacksEqual(item.getEntityItem(), snapshot)
            || getDistanceSqToEntity(item) >= 1
            || !clearLine(item.posX, item.posY + .1, item.posZ)) return false;
        EntityPlayer thrower = item.func_145800_j() == null ? null
            : worldObj.getPlayerEntityByName(item.func_145800_j());
        ItemStack one = snapshot.copy();
        one.stackSize = 1;
        setCurrentItemOrArmor(0, one);
        seedThrower = !isTamed() && CrowRegistry.seeds(one) && thrower != null ? thrower.getUniqueID() : null;
        if (--original.stackSize <= 0) item.setDead();
        else item.setEntityItemStack(original);
        peck();
        trace("PICKUP");
        return true;
    }

    public boolean consumeHeld() {
        ItemStack held = getHeldItem();
        if (worldObj.isRemote || !CrowRegistry.food(held) || isTamed() && getHealth() >= getMaxHealth()) return false;
        ItemStack snapshot = held.copy();
        if (MinecraftForge.EVENT_BUS
            .post(new CrowTransferEvent(this, CrowTransferEvent.Kind.EAT, null, null, null, snapshot))
            || !ItemStack.areItemStacksEqual(getHeldItem(), snapshot)) return false;
        ItemStack one = snapshot.copy();
        one.stackSize = 1;
        ItemStack container = one.getItem() instanceof net.minecraft.item.ItemSoup ? new ItemStack(Items.bowl)
            : one.getItem()
                .hasContainerItem(one)
                    ? one.getItem()
                        .getContainerItem(one)
                    : null;
        if (container != null && !spawnReturn(container, snapshot)) return false;
        UUID thrower = seedThrower;
        if (--held.stackSize <= 0) setCurrentItemOrArmor(0, null);
        heldTicks = 0;
        seedThrower = null;
        heal(4);
        playSound("random.eat", getSoundVolume(), getSoundPitch());
        if (!isTamed() && CrowRegistry.seeds(one) && thrower != null) {
            boolean tame = rand.nextFloat() < .3F;
            if (tame) {
                setTamed(true);
                func_152115_b(thrower.toString());
                setCommand(1);
            }
            worldObj.setEntityState(this, (byte) (tame ? 7 : 6));
        }
        trace("EAT");
        return true;
    }

    private boolean spawnReturn(ItemStack stack, ItemStack heldSnapshot) {
        EntityItem drop = new EntityItem(worldObj, posX, posY + .2, posZ, stack.copy());
        drop.delayBeforeCanPickup = 40;
        if (!worldObj.spawnEntityInWorld(drop)) return false;
        if (!ItemStack.areItemStacksEqual(getHeldItem(), heldSnapshot)) {
            drop.setDead();
            return false;
        }
        return true;
    }

    public boolean dropHeld() {
        if (worldObj.isRemote || getHeldItem() == null) return false;
        ItemStack snapshot = getHeldItem().copy();
        if (MinecraftForge.EVENT_BUS
            .post(new CrowTransferEvent(this, CrowTransferEvent.Kind.DROP, null, null, null, snapshot))
            || !ItemStack.areItemStacksEqual(getHeldItem(), snapshot)
            || !spawnReturn(snapshot, snapshot)) return false;
        setCurrentItemOrArmor(0, null);
        trace("DROP");
        return true;
    }

    @Override
    public boolean interact(EntityPlayer p) {
        ItemStack hand = p.getCurrentEquippedItem();
        if (isBreedingItem(hand)) return super.interact(p);
        if (getHeldItem() != null) {
            if (!worldObj.isRemote) dropHeld();
            return true;
        }
        if (hand != null && hand.interactWithEntity(p, this)) return true;
        if (isOwner(p)) {
            if (!worldObj.isRemote) {
                if (CrowRegistry.food(hand)) {
                    ItemStack one = hand.copy();
                    one.stackSize = 1;
                    setCurrentItemOrArmor(0, one);
                    if (!p.capabilities.isCreativeMode && --hand.stackSize <= 0)
                        p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
                }
                detachShoulder();
                setCommand((getCommand() + 1) % 4);
                p.addChatMessage(
                    new ChatComponentTranslation(
                        getCommand() == 3 ? "entity.mobrewind.crow.command_3"
                            : "entity.mobrewind.all.command_" + getCommand(),
                        getCommandSenderName()));
            }
            return true;
        }
        return super.interact(p);
    }

    public boolean validVictim(EntityLivingBase e) {
        if (e == null || e == this
            || !e.isEntityAlive()
            || e.worldObj != worldObj
            || isOwner(e)
            || e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.disableDamage) return false;
        if (isTamed() && e instanceof EntityTameable
            && ((EntityTameable) e).isTamed()
            && func_152113_b().equals(((EntityTameable) e).func_152113_b())) return false;
        EntityLivingBase owner = getOwner();
        return owner == null || !owner.isOnSameTeam(e);
    }

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) {
        return validVictim(target);
    }

    public boolean peckVictim(EntityLivingBase e) {
        if (worldObj.isRemote || !validVictim(e)
            || getDistanceSqToEntity(e) >= 4
            || !clearLine(e.posX, e.posY + e.getEyeHeight() * .5, e.posZ)) return false;
        peck();
        float before = e.getHealth() + e.getAbsorptionAmount();
        double mx = e.motionX, my = e.motionY, mz = e.motionZ;
        e.attackEntityFrom(
            DamageSource.causeMobDamage(this),
            e.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD ? 4 : 1);
        boolean hit = e.getHealth() + e.getAbsorptionAmount() < before;
        if (!hit) {
            e.motionX = mx;
            e.motionY = my;
            e.motionZ = mz;
        }
        return hit;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.fall || source == DamageSource.inWall || source == DamageSource.cactus) return false;
        Entity attacker = source.getEntity();
        if (isTamed() && attacker != null
            && !(attacker instanceof EntityPlayer)
            && !(source.getSourceOfDamage() instanceof EntityArrow)) amount = (amount + 1) / 4;
        float before = getHealth() + getAbsorptionAmount();
        double mx = motionX, my = motionY, mz = motionZ;
        boolean result = super.attackEntityFrom(source, amount);
        if (getHealth() + getAbsorptionAmount() < before) {
            setSitting(false);
            detachShoulder();
            dropHeld();
        } else {
            motionX = mx;
            motionY = my;
            motionZ = mz;
        }
        return result;
    }

    public boolean isOnShoulder() {
        return dataWatcher.getWatchableObjectInt(SHOULDER_OWNER) >= 0;
    }

    public int getShoulderSlot() {
        return dataWatcher.getWatchableObjectInt(SHOULDER_SLOT);
    }

    public EntityPlayer shoulderOwner() {
        Entity e = worldObj.isRemote ? worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(SHOULDER_OWNER))
            : getOwner();
        if (e == null || e.getEntityId() != dataWatcher.getWatchableObjectInt(SHOULDER_OWNER)) return null;
        return e instanceof EntityPlayer ? (EntityPlayer) e : null;
    }

    public boolean attachShoulder(EntityPlayer owner) {
        if (worldObj.isRemote || !free()
            || !isOwner(owner)
            || !owner.isEntityAlive()
            || owner.worldObj != worldObj
            || getLeashed()
            || boardingCooldown > 0
            || getDistanceSqToEntity(owner) >= 4
            || getCommand() != 1
            || isInLove()
            || isSitting()
            || isChild()) return false;
        boolean[] used = new boolean[2];
        for (Object o : worldObj.loadedEntityList) if (o instanceof EntityCrow) {
            EntityCrow c = (EntityCrow) o;
            if (!c.isDead && c.isOnShoulder() && c.shoulderOwner() == owner)
                used[MathHelper.clamp_int(c.getShoulderSlot(), 0, 1)] = true;
        }
        if (used[0] && used[1]) return false;
        stopMoving();
        setFlying(false);
        dataWatcher.updateObject(SHOULDER_SLOT, used[0] ? 1 : 0);
        dataWatcher.updateObject(SHOULDER_OWNER, owner.getEntityId());
        motionX = motionY = motionZ = 0;
        updateShoulder();
        trace("BOARD");
        return true;
    }

    public void detachShoulder() {
        if (worldObj.isRemote || !isOnShoulder()) return;
        dataWatcher.updateObject(SHOULDER_OWNER, -1);
        boardingCooldown = 60;
        motionX = motionY = motionZ = 0;
        setFlying(true);
        trace("DISMOUNT");
    }

    private void updateShoulder() {
        EntityPlayer owner = shoulderOwner();
        if (!worldObj.isRemote && (owner == null || !owner.isEntityAlive()
            || !isOwner(owner)
            || owner.isSneaking()
            || getCommand() != 1
            || validVictim(getAttackTarget())
            || CrowRegistry.dismount(owner))) {
            detachShoulder();
            return;
        }
        if (owner == null) return;
        double angle = Math.toRadians(owner.renderYawOffset + (getShoulderSlot() == 0 ? -90 : 90));
        setPosition(
            owner.posX + .43 * Math.sin(Math.PI + angle),
            owner.posY + (owner.isSneaking() ? 1.25 : 1.45),
            owner.posZ + .43 * Math.cos(angle));
        motionX = motionY = motionZ = 0;
        fallDistance = 0;
        rotationYaw = renderYawOffset = rotationYawHead = owner.rotationYawHead;
    }

    @Override
    public boolean canBePushed() {
        return !isOnShoulder() && super.canBePushed();
    }

    @Override
    public void applyEntityCollision(Entity e) {
        if (!isOnShoulder()) super.applyEntityCollision(e);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote || isOnShoulder()) {
            motionX = motionY = motionZ = 0;
            fallDistance = 0;
            return;
        }
        if (isSitting()) {
            strafe = forward = 0;
            stopMoving();
        }
        if (isInWater() && motionY > 0) motionY *= .5;
        if (!isFlying()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        moveEntity(motionX, motionY, motionZ);
        double drag = isInWater() ? .8 : handleLavaMovement() ? .5 : .91F;
        motionX *= drag;
        motionZ *= drag;
        motionY *= drag == .91F ? .98 : drag;
        fallDistance = 0;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {}

    public boolean clearLine(double x, double y, double z) {
        double eye = posY + getEyeHeight();
        return worldObj.func_147461_a(
            AxisAlignedBB.getBoundingBox(posX - .001, eye - .001, posZ - .001, posX + .001, eye + .001, posZ + .001))
            .isEmpty()
            && worldObj.func_147447_a(
                Vec3.createVectorHelper(posX, eye, posZ),
                Vec3.createVectorHelper(x, y, z),
                false,
                true,
                false) == null;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && CrowRegistry.seeds(stack);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other != this && other instanceof EntityCrow
            && isTamed()
            && ((EntityCrow) other).isTamed()
            && isInLove()
            && other.isInLove();
    }

    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return new EntityCrow(worldObj);
    }

    @Override
    public void setGrowingAge(int age) {
        double x = posX, y = posY, z = posZ;
        super.setGrowingAge(age);
        setPosition(x, y, z);
        if (age < 0) setFlying(false);
    }

    @Override
    public int getTalkInterval() {
        return 60;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:crow_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:crow_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {
        int count = rand.nextInt(2) + (looting > 0 ? Math.round(rand.nextFloat() * looting) : 0);
        if (count > 0) dropItem(Items.feather, count);
    }

    @Override
    protected void dropEquipment(boolean recentlyHit, int looting) {
        super.dropEquipment(recentlyHit, looting);
        // The lethal hit runs onDeath before attackEntityFrom returns. Do not spill this stack twice.
        setCurrentItemOrArmor(0, null);
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return worldObj.getBlockLightValue(x, y, z) > 8 && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox)
            && World.doesBlockHaveSolidTopSurface(worldObj, x, y - 1, z)
            && (MobConfig.crowSpawnRolls <= 1 || rand.nextInt(MobConfig.crowSpawnRolls) == 0);
    }

    @Override
    public void handleHealthUpdate(byte status) {
        if (status != 67 && status != 68) {
            super.handleHealthUpdate(status);
            return;
        }
        for (int i = 0; i < 7; i++) worldObj.spawnParticle(
            status == 67 ? "happyVillager" : "angryVillager",
            posX + (rand.nextFloat() - .5) * width,
            posY + .5 + rand.nextFloat() * height,
            posZ + (rand.nextFloat() - .5) * width,
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Flying", isFlying());
        n.setBoolean("MonkeySitting", isSitting());
        n.setInteger("Command", getCommand());
        if (perch != null) {
            n.setInteger("PerchX", perch.posX);
            n.setInteger("PerchY", perch.posY);
            n.setInteger("PerchZ", perch.posZ);
        }
        n.setInteger("CrowHeldTicks", heldTicks);
        if (seedThrower != null) n.setString("CrowSeedThrower", seedThrower.toString());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        dataWatcher.updateObject(SHOULDER_OWNER, -1);
        setCommand(n.getInteger("Command"));
        setSitting(n.getBoolean("MonkeySitting") || getCommand() == 2);
        setFlying(n.getBoolean("Flying"));
        perch = n.hasKey("PerchX") && n.hasKey("PerchY") && n.hasKey("PerchZ")
            ? new ChunkCoordinates(n.getInteger("PerchX"), n.getInteger("PerchY"), n.getInteger("PerchZ"))
            : null;
        if (perch != null && (perch.posY < 0 || perch.posY > 255)) perch = null;
        heldTicks = MathHelper.clamp_int(n.getInteger("CrowHeldTicks"), 0, 100000);
        seedThrower = null;
        try {
            if (n.hasKey("CrowSeedThrower")) seedThrower = UUID.fromString(n.getString("CrowSeedThrower"));
        } catch (IllegalArgumentException ignored) {}
        stopMoving();
        aiItemFlag = aiItemFrameFlag = false;
        fleePumpkinFlag = 0;
        perchCooldown = boardingCooldown = timeFlying = 0;
    }

    public void trace(String phase) {
        if (MobRewind.isDebugMode()) MobRewind.LOG.info(
            "[CrowTrace] {} id={} tick={} pos={},{},{} motion={},{},{} yaw={} flying={} command={} shoulder={} held={} heldTicks={} food={} deposit={} move={}",
            phase,
            getEntityId(),
            ticksExisted,
            posX,
            posY,
            posZ,
            motionX,
            motionY,
            motionZ,
            rotationYaw,
            isFlying(),
            getCommand(),
            isOnShoulder(),
            getHeldItem(),
            heldTicks,
            aiItemFlag,
            aiItemFrameFlag,
            controller.debugState());
    }
}

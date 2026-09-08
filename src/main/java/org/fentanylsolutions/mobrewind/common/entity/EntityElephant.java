/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowParent;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.elephant.ElephantOfferingEvent;
import org.fentanylsolutions.mobrewind.api.elephant.ElephantRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.ElephantGoals;
import org.fentanylsolutions.mobrewind.common.entity.ai.ElephantMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernRandomStrollGoal;
import org.fentanylsolutions.mobrewind.common.entity.ai.SteppingGroundNavigator;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

public class EntityElephant extends EntityTameable
    implements IAnimatedEntity, IModernBabyGrowthAnimal, IModernKnockbackEntity, IInventory {

    public static final Animation ANIMATION_TRUMPET_0 = Animation.create(20),
        ANIMATION_TRUMPET_1 = Animation.create(30), ANIMATION_CHARGE_PREPARE = Animation.create(25),
        ANIMATION_STOMP = Animation.create(20), ANIMATION_FLING = Animation.create(25),
        ANIMATION_EAT = Animation.create(30), ANIMATION_BREAKLEAVES = Animation.create(20);
    private static final Animation[] ANIMATIONS = { ANIMATION_TRUMPET_0, ANIMATION_TRUMPET_1, ANIMATION_CHARGE_PREPARE,
        ANIMATION_STOMP, ANIMATION_FLING, ANIMATION_EAT, ANIMATION_BREAKLEAVES };
    private Animation animation = NO_ANIMATION;
    private int animationTick, standingTime, chargeTicks;
    public int maxStandTime = 75, chargeCooldown, panicTicks, despawnDelay = 47999;
    public boolean forcedSit, aiItemFlag;
    public float prevSitProgress, sitProgress, prevStandProgress, standProgress;
    private UUID blossomThrower;
    private EntityLivingBase strikeTarget;
    private EntityElephant caravanHead, caravanTail;
    private final ItemStack[] inventory = new ItemStack[54];
    private final List<ItemStack> pendingReturns = new ArrayList<>();
    private final List<org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot.Selection> pendingTraderLoot = new ArrayList<>();
    private boolean traderLootInitialized;
    private final ElephantMoveHelper groundMove;
    public final ElephantGoals.Forage forageGoal;

    public EntityElephant(World world) {
        super(world);
        setSize(3.1F, 3.5F);
        setScale(isChild() ? .5F : 1);
        stepHeight = 1.1F;
        groundMove = new ElephantMoveHelper(this);
        ((AccessorEntityLiving) this).mobrewind$setMoveHelper(groundMove);
        SteppingGroundNavigator navigator = new SteppingGroundNavigator(this, world);
        navigator.setSurfaceSwimming(true);
        ((AccessorEntityLiving) this).mobrewind$setNavigator(navigator);
        tasks.addTask(0, new ElephantGoals.Swim(this));
        tasks.addTask(1, new EntityAIBase() {

            {
                setMutexBits(3);
            }

            public boolean shouldExecute() {
                return isSitting();
            }

            public void updateTask() {
                stopMoving();
            }
        });
        tasks.addTask(2, new ElephantGoals.Panic(this));
        tasks.addTask(2, new ElephantGoals.VillagerRide(this));
        tasks.addTask(2, new ElephantGoals.Melee(this));
        tasks.addTask(3, new EntityAIMate(this, 1) {

            public boolean shouldExecute() {
                return available() && super.shouldExecute();
            }

            public boolean continueExecuting() {
                return available() && super.continueExecuting();
            }
        });
        tasks.addTask(4, new ElephantGoals.Tempt(this));
        forageGoal = new ElephantGoals.Forage(this);
        tasks.addTask(5, forageGoal);
        tasks.addTask(6, new EntityAIFollowParent(this, 1) {

            public boolean shouldExecute() {
                return available() && super.shouldExecute();
            }

            public boolean continueExecuting() {
                return available() && super.continueExecuting();
            }
        });
        tasks.addTask(7, new ElephantGoals.Caravan(this));
        tasks.addTask(8, new ElephantGoals.AvoidBee(this));
        tasks.addTask(4, new ElephantGoals.Food(this));
        tasks.addTask(9, new ModernRandomStrollGoal(this, .5, 50, 25, 7) {

            public boolean shouldExecute() {
                return wantsFood() && !inCaravan() && super.shouldExecute();
            }

            public boolean continueExecuting() {
                return wantsFood() && !inCaravan() && super.continueExecuting();
            }
        });
        tasks.addTask(10, new EntityAIWatchClosest(this, EntityPlayer.class, 6));
        tasks.addTask(10, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false) {

            public boolean shouldExecute() {
                return isTusked() && !isChild() && super.shouldExecute();
            }
        });
        targetTasks.addTask(2, new EntityAIOwnerHurtByTarget(this));
        targetTasks.addTask(3, new EntityAIOwnerHurtTarget(this));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, (byte) -1);
        dataWatcher.addObject(22, 0);
        dataWatcher.addObject(23, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(85);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue((double) .35F);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue((double) .9F);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(10);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    private boolean flag(int mask) {
        return (dataWatcher.getWatchableObjectByte(20) & mask) != 0;
    }

    private void flag(int mask, boolean value) {
        int flags = dataWatcher.getWatchableObjectByte(20);
        dataWatcher.updateObject(20, (byte) (value ? flags | mask : flags & ~mask));
    }

    public boolean isTusked() {
        return flag(1);
    }

    public boolean isStanding() {
        return flag(2);
    }

    public void setStanding(boolean value) {
        flag(2, value);
        if (!value) standingTime = 0;
    }

    @Override
    public boolean isSitting() {
        return flag(4);
    }

    @Override
    public void setSitting(boolean value) {
        flag(4, value);
        if (value) setStanding(false);
    }

    public boolean isChested() {
        return flag(8);
    }

    public void setChested(boolean value) {
        if (!value && isChested() && !worldObj.isRemote && inventory != null) {
            for (int i = 0; i < inventory.length; i++) if (inventory[i] != null) {
                pendingReturns.add(inventory[i]);
                inventory[i] = null;
            }
        }
        flag(8, value);
    }

    public boolean isTrader() {
        return flag(16);
    }

    public void setTrader(boolean value) {
        flag(16, value);
    }

    public boolean isCharging() {
        return flag(32);
    }

    private void setCharging(boolean value) {
        if (isCharging() == value) return;
        flag(32, value);
        chargeTicks = 0;
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(value ? (double) .65F : (double) .35F);
        trace(value ? "CHARGE_START" : "CHARGE_STOP");
    }

    public int getCarpetColor() {
        return dataWatcher.getWatchableObjectByte(21);
    }

    public void setCarpetColor(int color) {
        dataWatcher.updateObject(21, (byte) (color >= 0 && color <= 15 ? color : -1));
    }

    public void setTusked(boolean value) {
        boolean changed = value != isTusked();
        flag(1, value);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(value ? 110 : 85);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(value ? 15 : 10);
        if (changed && value) setHealth(getMaxHealth());
        else if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
        if (changed) setScaleForAge(isChild());
    }

    @Override
    public void setScaleForAge(boolean child) {
        double x = posX, y = posY, z = posZ;
        setSize(isTusked() && !child ? 3.7F : 3.1F, isTusked() && !child ? 3.75F : 3.5F);
        super.setScaleForAge(child);
        setPosition(x, y, z);
    }

    public boolean available() {
        return isEntityAlive() && !isSitting() && riddenByEntity == null && !isCharging() && panicTicks == 0;
    }

    public boolean wantsFood() {
        return available() && getAttackTarget() == null && !isInLove() && getHeldItem() == null;
    }

    public void stopMoving() {
        getNavigator().clearPathEntity();
        if (groundMove != null) groundMove.stop();
    }

    public boolean isOwner(EntityLivingBase e) {
        return e != null && isTamed()
            && e.getUniqueID()
                .toString()
                .equals(func_152113_b());
    }

    @Override
    public boolean func_152114_e(EntityLivingBase e) {
        return isOwner(e);
    }

    @Override
    public boolean isOnSameTeam(EntityLivingBase e) {
        return isTamed() && (isOwner(e) || e instanceof EntityTameable && ((EntityTameable) e).isTamed()
            && !func_152113_b().isEmpty()
            && func_152113_b().equals(((EntityTameable) e).func_152113_b())) || super.isOnSameTeam(e);
    }

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) {
        return !isOnSameTeam(target);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || target != this && target != riddenByEntity && !isOnSameTeam(target))
            super.setAttackTarget(target);
    }

    @Override
    public boolean isBreedingItem(ItemStack s) {
        return isTamed() && ElephantRegistry.isBlossom(s);
    }

    @Override
    public EntityElephant createChild(EntityAgeable other) {
        EntityElephant child = new EntityElephant(worldObj);
        boolean tusk = false;
        for (Object o : worldObj.getEntitiesWithinAABB(EntityElephant.class, boundingBox.expand(15, 15, 15)))
            if (((EntityElephant) o).isTusked()) {
                tusk = true;
                break;
            }
        child.setTusked(!tusk || rand.nextInt(2) == 0);
        return child;
    }

    public boolean canTargetItem(ItemStack s) {
        return ElephantRegistry.isFood(s);
    }

    public double getMaxDistToItem() {
        return (width + 3D) * (width + 3D);
    }

    public boolean consumeOffering(EntityItem item) {
        if (worldObj.isRemote || item == null
            || item.isDead
            || !wantsFood()
            || getDistanceSqToEntity(item) >= getMaxDistToItem()
            || !getEntitySenses().canSee(item)
            || !canTargetItem(item.getEntityItem())) return false;
        ItemStack original = item.getEntityItem(), snapshot = original.copy();
        if (MinecraftForge.EVENT_BUS.post(new ElephantOfferingEvent(this, item))) return false;
        if (!wantsFood() || item.isDead
            || item.getEntityItem() != original
            || !ItemStack.areItemStacksEqual(original, snapshot)
            || getDistanceSqToEntity(item) >= getMaxDistToItem()
            || !getEntitySenses().canSee(item)) return false;
        EntityPlayer thrower = item.func_145800_j() == null ? null
            : worldObj.getPlayerEntityByName(item.func_145800_j());
        ItemStack meal = original.copy();
        meal.stackSize = 1;
        --original.stackSize;
        if (original.stackSize == 0) item.setDead();
        else item.setEntityItemStack(original);
        setCurrentItemOrArmor(0, meal);
        blossomThrower = ElephantRegistry.isBlossom(meal) && thrower != null ? thrower.getUniqueID() : null;
        if (ElephantRegistry.isBlossom(meal) && item.getEntityData()
            .hasKey("MobRewindThrowerUUID")) {
            try {
                blossomThrower = UUID.fromString(
                    item.getEntityData()
                        .getString("MobRewindThrowerUUID"));
            } catch (IllegalArgumentException ignored) { /* Keep the verified live thrower fallback. */ }
        }
        aiItemFlag = false;
        stopMoving();
        trace("PICKUP");
        return true;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (isChested() && player.isSneaking()) {
            if (!worldObj.isRemote && riddenByEntity == null) player.displayGUIChest(this);
            return true;
        }
        if (isBreedingItem(held) && (getGrowingAge() < 0 || getGrowingAge() == 0 && !isInLove()))
            return super.interact(player);
        if (canTargetItem(held) && getHeldItem() == null) {
            if (!worldObj.isRemote) {
                ItemStack meal = held.copy();
                meal.stackSize = 1;
                setCurrentItemOrArmor(0, meal);
                blossomThrower = ElephantRegistry.isBlossom(meal) ? player.getUniqueID() : null;
                consumePlayer(player, held);
                stopMoving();
            }
            return true;
        }
        if (isOwner(player) && held != null && held.getItem() == Item.getItemFromBlock(Blocks.carpet)) {
            int color = held.getItemDamage();
            if (color < 0 || color > 15 || color == getCarpetColor()) return false;
            if (!worldObj.isRemote) {
                returnCarpet();
                setCarpetColor(color);
                consumePlayer(player, held);
            }
            return true;
        }
        if (isOwner(player) && held != null && held.getItem() == Items.shears && getCarpetColor() >= 0) {
            if (!worldObj.isRemote) {
                returnCarpet();
                playSound("mob.sheep.shear", 1, 1);
            }
            return true;
        }
        if (isOwner(player) && held != null && held.getItem() == Item.getItemFromBlock(Blocks.chest) && !isChested()) {
            if (!worldObj.isRemote) {
                setChested(true);
                consumePlayer(player, held);
            }
            return true;
        }
        if (isOwner(player) && held != null && held.getItem() == Items.shears && isChested()) {
            if (!worldObj.isRemote) {
                pendingReturns.add(new ItemStack(Blocks.chest));
                for (int i = 0; i < 54; i++) if (inventory[i] != null) {
                    pendingReturns.add(inventory[i]);
                    inventory[i] = null;
                }
                setChested(false);
                playSound("mob.sheep.shear", 1, 1);
                deliverReturns();
            }
            return true;
        }
        if (isOwner(player) && !isChild() && riddenByEntity == null) {
            if (!worldObj.isRemote) {
                stopMoving();
                player.mountEntity(this);
            }
            return true;
        }
        return super.interact(player);
    }

    private static void consumePlayer(EntityPlayer player, ItemStack stack) {
        if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    }

    private void returnCarpet() {
        if (getCarpetColor() >= 0) pendingReturns.add(new ItemStack(Blocks.carpet, 1, getCarpetColor()));
        setCarpetColor(-1);
        deliverReturns();
    }

    public void queueReturn(ItemStack s) {
        if (!worldObj.isRemote && s != null && s.stackSize > 0) pendingReturns.add(s.copy());
    }

    private void deliverReturns() {
        for (int i = 0; i < pendingReturns.size();) {
            EntityItem drop = new EntityItem(
                worldObj,
                posX,
                posY + .5,
                posZ,
                pendingReturns.get(i)
                    .copy());
            drop.delayBeforeCanPickup = 10;
            if (worldObj.spawnEntityInWorld(drop)) pendingReturns.remove(i);
            else i++;
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevSitProgress = sitProgress;
        prevStandProgress = standProgress;
        sitProgress = MathHelper.clamp_float(sitProgress + (isSitting() ? 1 : -1), 0, 5);
        standProgress = MathHelper.clamp_float(standProgress + (isStanding() ? .5F : -.5F), 0, 5);
        if (!worldObj.isRemote) {
            if (isStanding() && ++standingTime > maxStandTime) {
                setStanding(false);
                maxStandTime = 75 + rand.nextInt(50);
            }
            if (isSitting()) setStanding(false);
            if (forcedSit && isTamed() && riddenByEntity == null) setSitting(true);
            if (chargeCooldown > 0) chargeCooldown--;
            if (panicTicks > 0) panicTicks--;
            ItemStack held = getHeldItem();
            if (canTargetItem(held)) {
                if (animation == NO_ANIMATION) setAnimation(ANIMATION_EAT);
                if (animation == ANIMATION_EAT && animationTick == 17) finishMeal(held);
            }
            tickCombat();
            if (animation == NO_ANIMATION && rand.nextInt(400) == 0)
                setAnimation(rand.nextBoolean() ? ANIMATION_TRUMPET_0 : ANIMATION_TRUMPET_1);
            if (animation == ANIMATION_TRUMPET_0 && animationTick == 8
                || animation == ANIMATION_TRUMPET_1 && animationTick == 4)
                playSound("mobrewind:elephant_trumpet", getSoundVolume(), getSoundPitch());
            if (!pendingReturns.isEmpty() && ticksExisted % 20 == 0) deliverReturns();
            if (!pendingTraderLoot.isEmpty() && ticksExisted % 20 == 0) resolveTraderLoot();
            tickTraderDespawn();
            if (caravanHead != null && (!caravanHead.isEntityAlive() || caravanHead.caravanTail != this))
                leaveCaravan();
            if (caravanTail != null && (!caravanTail.isEntityAlive() || caravanTail.caravanHead != this))
                caravanTail = null;
            if (ticksExisted % 20 == 0) trace("TICK");
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    public void addTraderLoot(java.util.Random random) {
        if (worldObj.isRemote || traderLootInitialized || !isChested()) return;
        traderLootInitialized = true;
        // Modern fill splits every count-two result in this initially empty54-slot chest (at most28 items).
        for (org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot.Selection selection : org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot
            .select(random))
            for (int count = 0; count < selection.count; count++) pendingTraderLoot
                .add(new org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot.Selection(selection.key, 1));
        resolveTraderLoot();
    }

    private void resolveTraderLoot() {
        if (!isChested() || !isEntityAlive()) return;
        for (int i = 0; i < pendingTraderLoot.size();) {
            org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot.Selection selection = pendingTraderLoot
                .get(i);
            ItemStack stack = org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot.resolve(selection);
            if (!isChested() || !isEntityAlive()) return;
            if (stack == null) {
                i++;
                continue;
            }
            List<Integer> free = new ArrayList<>();
            for (int slot = 0; slot < 54; slot++) if (inventory[slot] == null) free.add(slot);
            if (free.isEmpty()) return;
            inventory[free.get(rand.nextInt(free.size()))] = stack;
            pendingTraderLoot.remove(i);
        }
    }

    private void tickTraderDespawn() {
        if (!isTrader() || isTamed()) return;
        org.fentanylsolutions.mobrewind.api.elephant.ElephantTraderRegistry.Provider provider = org.fentanylsolutions.mobrewind.api.elephant.ElephantTraderRegistry
            .provider(riddenByEntity);
        if (provider != null) {
            int delay = provider.despawnDelay((net.minecraft.entity.EntityLiving) riddenByEntity);
            if (delay > 0) despawnDelay = delay;
        }
        if (--despawnDelay > 0) return;
        Arrays.fill(inventory, null);
        pendingTraderLoot.clear();
        pendingReturns.clear();
        setCurrentItemOrArmor(0, null);
        setChested(false);
        setCarpetColor(-1);
        clearLeashed(true, false);
        // Never delete a real player or ordinary villager because they mounted a command-spawned trader elephant.
        Entity passenger = riddenByEntity;
        if (passenger != null) {
            passenger.mountEntity(null);
            if (provider != null) passenger.setDead();
        }
        setDead();
    }

    private void finishMeal(ItemStack meal) {
        mealParticles(meal);
        boolean tame = ElephantRegistry.isBlossom(meal) && !isTamed()
            && (!isTusked() || isChild())
            && blossomThrower != null;
        UUID feeder = blossomThrower;
        setCurrentItemOrArmor(0, null);
        blossomThrower = null;
        ItemStack container = meal.getItem()
            .hasContainerItem(meal)
                ? meal.getItem()
                    .getContainerItem(meal)
                : null;
        if (container != null && container.stackSize > 0) pendingReturns.add(container.copy());
        heal(10);
        if (tame) {
            boolean accepted = rand.nextInt(3) == 0 && !MinecraftForge.EVENT_BUS
                .post(new org.fentanylsolutions.mobrewind.api.elephant.ElephantTameEvent(this, feeder));
            if (accepted && !isTamed() && isEntityAlive() && (!isTusked() || isChild())) {
                setTamed(true);
                func_152115_b(feeder.toString());
                if (riddenByEntity != null) riddenByEntity.mountEntity(null);
                worldObj.setEntityState(this, (byte) 7);
            } else worldObj.setEntityState(this, (byte) 6);
        }
        trace("EAT");
    }

    private void mealParticles(ItemStack meal) {
        dataWatcher.updateObject(22, Item.getIdFromItem(meal.getItem()));
        dataWatcher.updateObject(23, meal.getItemDamage());
        if (worldObj instanceof net.minecraft.world.WorldServer)
            ((net.minecraft.world.WorldServer) worldObj).getEntityTracker()
                .func_151247_a(
                    this,
                    new net.minecraft.network.play.server.S1CPacketEntityMetadata(getEntityId(), dataWatcher, true));
        worldObj.setEntityState(this, (byte) 92);
    }

    @Override
    public void handleHealthUpdate(byte status) {
        if (status != 92) {
            super.handleHealthUpdate(status);
            return;
        }
        int id = dataWatcher.getWatchableObjectInt(22), meta = dataWatcher.getWatchableObjectInt(23);
        Item item = Item.getItemById(id);
        net.minecraft.block.Block block = net.minecraft.block.Block.getBlockFromItem(item);
        String particle = item instanceof net.minecraft.item.ItemBlock
            ? "blockcrack_" + net.minecraft.block.Block.getIdFromBlock(block) + "_" + meta
            : "iconcrack_" + id + "_" + meta;
        double angle = Math.toRadians(renderYawOffset), radius = width * .65;
        for (int i = 0, count = 8 + rand.nextInt(3); i < count; i++) worldObj.spawnParticle(
            particle,
            posX - Math.sin(angle) * radius,
            posY + height * .6,
            posZ + Math.cos(angle) * radius,
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02);
    }

    public boolean triggerCharge(EntityPlayer rider) {
        ItemStack wheat = rider.getCurrentEquippedItem();
        if (worldObj.isRemote || rider.ridingEntity != this
            || riddenByEntity != rider
            || !rider.isEntityAlive()
            || !isEntityAlive()
            || isChild()
            || !isTusked()
            || chargeCooldown != 0
            || isCharging()
            || animation != NO_ANIMATION
            || wheat == null
            || wheat.stackSize <= 0
            || wheat.getItem() != Items.wheat) return false;
        mealParticles(wheat);
        setAnimation(ANIMATION_CHARGE_PREPARE);
        heal(2);
        consumePlayer(rider, wheat);
        rider.swingItem();
        return true;
    }

    private void tickCombat() {
        if (isCharging() && riddenByEntity instanceof EntityPlayer && ++chargeTicks > 50) {
            setCharging(false);
            chargeCooldown = 200;
        }
        EntityLivingBase target = getAttackTarget();
        if (riddenByEntity instanceof EntityPlayer) {
            // Despite its legacy name, getLastAttacker is the entity the player HIT, not their revenge target.
            target = ((EntityPlayer) riddenByEntity).getLastAttacker();
        }
        if (target != null && (!target.isEntityAlive() || isOnSameTeam(target) || target == riddenByEntity))
            target = null;
        if (target != null && riddenByEntity == null
            && isTusked()
            && !isChild()
            && !isCharging()
            && chargeCooldown == 0
            && animation == NO_ANIMATION
            && getDistanceToEntity(target) > width * .5F + .5F
            && getEntitySenses().canSee(target)) {
            strikeTarget = target;
            setAnimation(ANIMATION_CHARGE_PREPARE);
        }
        if (animation == ANIMATION_CHARGE_PREPARE && animationTick == 20
            && (target != null || riddenByEntity instanceof EntityPlayer)) setCharging(true);
        if (isCharging() && target != null && getDistanceToEntity(target) < 10 && animation != ANIMATION_FLING) {
            strikeTarget = target;
            setAnimation(ANIMATION_FLING);
        }
        if (isCharging() && target != null
            && getDistanceToEntity(target) < 2.1
            && acceptedHit(target, 2.4F * attackDamage(), 1, .7)) {
            setCharging(false);
            chargeCooldown = 400;
        }
        if (target != null && target == strikeTarget
            && getDistanceToEntity(target) < 4.5 + (riddenByEntity == null ? 0 : 4)) {
            if (animation == ANIMATION_FLING && animationTick == 15) acceptedHit(target, attackDamage(), 1, .3);
            if (animation == ANIMATION_STOMP && animationTick == 17) acceptedHit(target, attackDamage(), .3, 0);
        }
        if (target == null && riddenByEntity == null) setCharging(false);
        if (isEntityAlive() && isCharging()) {
            for (Object object : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(1, 1, 1))) {
                EntityLivingBase victim = (EntityLivingBase) object;
                if (victim != this && victim != riddenByEntity
                    && !isOnSameTeam(victim)
                    && (isTamed() || !(victim instanceof EntityElephant)))
                    acceptedHit(victim, 8 + rand.nextFloat() * 8, 1.2, .5);
            }
        }
        stepHeight = isCharging() ? 2 : 1.1F;
    }

    private float attackDamage() {
        return (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
    }

    public boolean acceptedHit(EntityLivingBase victim, float damage, double push, double up) {
        if (worldObj.isRemote || victim == null
            || !victim.isEntityAlive()
            || isOnSameTeam(victim)
            || victim == this
            || victim == riddenByEntity
            || !getEntitySenses().canSee(victim)) return false;
        float health = victim.getHealth() + victim.getAbsorptionAmount();
        double vx = victim.motionX, vy = victim.motionY, vz = victim.motionZ;
        boolean velocity = victim.velocityChanged;
        boolean hit = victim.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        if (!hit || victim.getHealth() + victim.getAbsorptionAmount() >= health) {
            victim.motionX = vx;
            victim.motionY = vy;
            victim.motionZ = vz;
            victim.velocityChanged = velocity;
            return false;
        }
        ModernKnockback.apply(victim, victim.posX - posX, victim.posZ - posZ, push);
        victim.motionY = Math.max(victim.motionY, up);
        trace("HIT");
        return true;
    }

    @Override
    public boolean attackEntityAsMob(Entity victim) {
        if (victim instanceof EntityLivingBase && animation == NO_ANIMATION && !isCharging()) {
            strikeTarget = (EntityLivingBase) victim;
            setAnimation(rand.nextBoolean() ? ANIMATION_FLING : ANIMATION_STOMP);
        }
        return true;
    }

    public void riderAttacked(EntityLivingBase victim) {
        if (riddenByEntity instanceof EntityPlayer && victim != this && !isOnSameTeam(victim)) {
            strikeTarget = victim;
            attackEntityAsMob(victim);
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        float health = getHealth() + getAbsorptionAmount();
        boolean hit = super.attackEntityFrom(source, amount);
        if (hit && !worldObj.isRemote
            && getHealth() + getAbsorptionAmount() < health
            && source.getEntity() instanceof EntityLivingBase) {
            EntityLivingBase attacker = (EntityLivingBase) source.getEntity();
            if (!isTusked() || isChild()) {
                panicTicks = 100;
                setAttackTarget(null);
            }
            if (!isOnSameTeam(attacker))
                for (Object o : worldObj.getEntitiesWithinAABB(EntityElephant.class, boundingBox.expand(32, 16, 32))) {
                    EntityElephant other = (EntityElephant) o;
                    if (other.isTusked() && !other.isChild() && other.isEntityAlive() && !other.isOnSameTeam(attacker))
                        other.setAttackTarget(attacker);
                }
        }
        return hit;
    }

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
        return effect.getPotionID() != Potion.wither.id && super.isPotionApplicable(effect);
    }

    @Override
    public void knockBack(Entity attacker, float damage, double dx, double dz) {
        ModernKnockback.apply(this, -dx, -dz, .4);
    }

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {
        ModernKnockback.bonus(this, x, z);
    }

    @Override
    protected void setBeenAttacked() {
        velocityChanged = true;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            prevLimbSwingAmount = limbSwingAmount;
            float gait = Math.min(1, (float) Math.hypot(posX - prevPosX, posZ - prevPosZ) * 4);
            limbSwingAmount += (gait - limbSwingAmount) * .4F;
            limbSwing += limbSwingAmount;
            return;
        }
        if (riddenByEntity instanceof EntityPlayer) {
            EntityPlayer rider = (EntityPlayer) riddenByEntity;
            stopMoving();
            setAttackTarget(null);
            if (rider.moveForward != 0 || rider.moveStrafing != 0) {
                rotationYaw = rider.rotationYaw;
                rotationPitch = rider.rotationPitch * .25F;
                renderYawOffset = rotationYawHead = rotationYaw;
            }
            stepHeight = isCharging() ? 2 : 1;
            strafe = rider.moveForward != 0 ? rider.moveStrafing * .25F : 0;
            forward = rider.moveForward * .5F * (rider.moveForward < 0 ? .5F : 1);
            setAIMoveSpeed((float) getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
        }
        if (isSitting() || animation == ANIMATION_CHARGE_PREPARE) {
            stopMoving();
            strafe = forward = 0;
        }
        super.moveEntityWithHeading(strafe, forward);
    }

    @Override
    protected float func_110146_f(float desired, float distance) {
        // One intent/body writer. Vanilla derives its body heading from knockback and causes yaw oscillation.
        renderYawOffset = rotationYaw;
        return distance;
    }

    @Override
    public double getMountedYOffset() {
        double scale = isChild() ? .5 : isTusked() ? 1.1 : 1;
        return height - .05 - scale * .1 * Math.cos(limbSwing * 1.4) * 1.4 * Math.min(.25, limbSwingAmount);
    }

    @Override
    public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        double scale = isChild() ? .5 : isTusked() ? 1.1 : 1;
        double radius = scale * (.5 - .3 * standProgress), y = scale * (-.156 * sitProgress + .12 * standProgress);
        if (animation == ANIMATION_CHARGE_PREPARE) radius += Math.sin(Math.PI * animationTick / 25) * .2 * scale;
        if (animation == ANIMATION_STOMP) {
            double wave = Math.sin(Math.PI * animationTick / 20);
            radius -= wave * scale;
            y += wave * .7 * scale;
        }
        double angle = Math.toRadians(renderYawOffset);
        riddenByEntity.setPosition(
            posX - Math.sin(angle) * radius,
            posY + getMountedYOffset() + y + riddenByEntity.getYOffset(),
            posZ + Math.cos(angle) * radius);
    }

    public boolean inCaravan() {
        return caravanHead != null;
    }

    public EntityElephant getCaravanHead() {
        return caravanHead;
    }

    public boolean hasCaravanTrail() {
        return caravanTail != null;
    }

    public boolean chainHasLeader() {
        EntityElephant next = this;
        for (int i = 0; i < 8 && next != null; i++, next = next.caravanHead)
            if (next.isTusked() && !next.isChild() && next.isEntityAlive()) return true;
        return false;
    }

    public boolean joinCaravan(EntityElephant head) {
        if (head == null || head == this || head.caravanTail != null || isTusked() || !head.chainHasLeader())
            return false;
        EntityElephant next = head;
        for (int i = 0; next != null; i++, next = next.caravanHead) if (next == this || i >= 7) return false;
        leaveCaravan();
        caravanHead = head;
        head.caravanTail = this;
        return true;
    }

    public void leaveCaravan() {
        if (caravanHead != null && caravanHead.caravanTail == this) caravanHead.caravanTail = null;
        caravanHead = null;
    }

    @Override
    public void setDead() {
        leaveCaravan();
        if (caravanTail != null) caravanTail.leaveCaravan();
        super.setDead();
    }

    @Override
    public int getSizeInventory() {
        return 54;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= 0 && slot < 54 ? inventory[slot] : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int count) {
        ItemStack s = getStackInSlot(slot);
        if (s == null || count <= 0) return null;
        if (count >= s.stackSize) {
            inventory[slot] = null;
            return s;
        }
        return s.splitStack(count);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        ItemStack s = getStackInSlot(slot);
        if (slot >= 0 && slot < 54) inventory[slot] = null;
        return s;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot < 0 || slot >= 54) return;
        inventory[slot] = stack;
        if (stack != null) stack.stackSize = Math.min(stack.stackSize, Math.min(64, stack.getMaxStackSize()));
    }

    @Override
    public String getInventoryName() {
        return "entity.mobrewind.elephant.chest";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public void markDirty() {}

    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        return isEntityAlive() && isChested()
            && p.worldObj == worldObj
            && p.getDistanceSqToEntity(this) <= 64
            && !inPortal;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot >= 0 && slot < 54;
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {}

    @Override
    protected void dropEquipment(boolean player, int looting) {
        super.dropEquipment(player, looting);
        if (isChested()) entityDropItem(new ItemStack(Blocks.chest), 0);
        for (int i = 0; i < 54; i++) if (inventory[i] != null) {
            entityDropItem(inventory[i], 0);
            inventory[i] = null;
        }
        setChested(false);
        if (!isTrader() && getCarpetColor() >= 0) entityDropItem(new ItemStack(Blocks.carpet, 1, getCarpetColor()), 0);
        setCarpetColor(-1);
        for (ItemStack s : pendingReturns) entityDropItem(s, 0);
        pendingReturns.clear();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Tusked", isTusked());
        n.setBoolean("ElephantSitting", isSitting());
        n.setBoolean("Standing", isStanding());
        n.setBoolean("Chested", isChested());
        n.setBoolean("Trader", isTrader());
        n.setBoolean("ForcedToSit", forcedSit);
        n.setBoolean("Tamed", isTamed());
        n.setInteger("ChargeCooldown", isCharging() ? Math.max(200, chargeCooldown) : chargeCooldown);
        n.setInteger("Carpet", getCarpetColor());
        n.setInteger("DespawnDelay", despawnDelay);
        if (blossomThrower != null) n.setString("BlossomThrower", blossomThrower.toString());
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < 54; i++) if (inventory[i] != null) {
            NBTTagCompound item = new NBTTagCompound();
            item.setByte("Slot", (byte) i);
            inventory[i].writeToNBT(item);
            items.appendTag(item);
        }
        n.setTag("Items", items);
        NBTTagList returns = new NBTTagList();
        for (ItemStack s : pendingReturns) {
            NBTTagCompound item = new NBTTagCompound();
            s.writeToNBT(item);
            returns.appendTag(item);
        }
        n.setTag("PendingReturns", returns);
        n.setBoolean("TraderLootInitialized", traderLootInitialized);
        NBTTagList pending = new NBTTagList();
        for (org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot.Selection selection : pendingTraderLoot) {
            NBTTagCompound item = new NBTTagCompound();
            item.setString("Key", selection.key);
            item.setInteger("Count", selection.count);
            pending.appendTag(item);
        }
        n.setTag("PendingTraderLoot", pending);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        float health = getHealth();
        setTusked(n.getBoolean("Tusked"));
        setHealth(Math.min(health, getMaxHealth()));
        setSitting(n.getBoolean("ElephantSitting"));
        setStanding(!isSitting() && n.getBoolean("Standing"));
        setChested(n.getBoolean("Chested"));
        setTrader(n.getBoolean("Trader"));
        forcedSit = n.getBoolean("ForcedToSit");
        if (n.hasKey("Tamed")) setTamed(n.getBoolean("Tamed"));
        chargeCooldown = MathHelper.clamp_int(n.getInteger("ChargeCooldown"), 0, 400);
        flag(32, false);
        chargeTicks = 0;
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue((double) .35F);
        setCarpetColor(n.hasKey("Carpet") ? n.getInteger("Carpet") : -1);
        if (n.hasKey("DespawnDelay")) despawnDelay = MathHelper.clamp_int(n.getInteger("DespawnDelay"), 0, 47999);
        blossomThrower = null;
        try {
            if (n.hasKey("BlossomThrower")) blossomThrower = UUID.fromString(n.getString("BlossomThrower"));
        } catch (IllegalArgumentException ignored) { /* Untrusted save provenance is never an owner. */ }
        Arrays.fill(inventory, null);
        NBTTagList items = n.getTagList("Items", 10);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound item = items.getCompoundTagAt(i);
            int slot = item.getByte("Slot") & 255;
            if (slot < 54 && inventory[slot] == null)
                setInventorySlotContents(slot, ItemStack.loadItemStackFromNBT(item));
        }
        pendingReturns.clear();
        NBTTagList returns = n.getTagList("PendingReturns", 10);
        for (int i = 0; i < Math.min(256, returns.tagCount()); i++) {
            ItemStack s = ItemStack.loadItemStackFromNBT(returns.getCompoundTagAt(i));
            if (s != null && s.stackSize > 0) pendingReturns.add(s);
        }
        traderLootInitialized = n.getBoolean("TraderLootInitialized");
        pendingTraderLoot.clear();
        NBTTagList pending = n.getTagList("PendingTraderLoot", 10);
        for (int i = 0; i < Math.min(32, pending.tagCount()); i++) {
            NBTTagCompound item = pending.getCompoundTagAt(i);
            String key = item.getString("Key");
            int count = item.getInteger("Count");
            if (key.length() <= 100 && key.contains(":") && count > 0 && count <= 64) pendingTraderLoot
                .add(new org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot.Selection(key, count));
        }
        animation = NO_ANIMATION;
        animationTick = 0;
        aiItemFlag = false;
        strikeTarget = null;
        leaveCaravan();
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        super.onSpawnWithEgg(data);
        Group group = data instanceof Group ? (Group) data : new Group();
        setTusked(group.count == 0 ? rand.nextBoolean() : false);
        if (group.count > 0 && rand.nextFloat() <= .05F) setGrowingAge(-24000);
        group.count++;
        return group;
    }

    private static final class Group implements IEntityLivingData {

        int count;
    }

    @Override
    public boolean getCanSpawnHere() {
        return super.getCanSpawnHere()
            && (MobConfig.elephantSpawnRolls <= 1 || rand.nextInt(MobConfig.elephantSpawnRolls) == 0);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:elephant_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:elephant_hurt";
    }

    @Override
    protected String getDeathSound() {
        return "mobrewind:elephant_die";
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {
        playSound("mobrewind:elephant_walk", .15F, 1);
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int tick) {
        animationTick = tick;
    }

    @Override
    public void setAnimation(Animation value) {
        if (animation != value) {
            animation = value;
            animationTick = 0;
        }
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    public void trace(String event) {
        if (getCustomNameTag().startsWith("ElephantQa") || getCustomNameTag().startsWith("ElephantTrace"))
            MobRewind.debug(
                "[ElephantTrace] " + event
                    + " id="
                    + getEntityId()
                    + " tick="
                    + ticksExisted
                    + " pos="
                    + posX
                    + ","
                    + posY
                    + ","
                    + posZ
                    + " yaw="
                    + rotationYaw
                    + " body="
                    + renderYawOffset
                    + " motion="
                    + motionX
                    + ","
                    + motionY
                    + ","
                    + motionZ
                    + " charge="
                    + isCharging()
                    + "/"
                    + chargeTicks
                    + " cooldown="
                    + chargeCooldown
                    + " anim="
                    + Arrays.asList(ANIMATIONS)
                        .indexOf(animation)
                    + "/"
                    + animationTick
                    + " hp="
                    + getHealth()
                    + " food="
                    + getHeldItem()
                    + " caravan="
                    + inCaravan());
    }
}

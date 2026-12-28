/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.Locale;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import industries.angelic.behavioral.compat.alexsmobs.EggLayer;
import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFindWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeaveWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.LayEggGoal;
import industries.angelic.behavioral.compat.alexsmobs.goal.SemiAquaticAIRandomSwimming;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreathAirGoal;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Either;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.DolphinMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.platypus.PlatypusActionEvent;
import industries.angelic.mobrewind.api.platypus.PlatypusActionEvent.Kind;
import industries.angelic.mobrewind.api.platypus.PlatypusRegistry;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.block.BlockPlatypusEgg;
import industries.angelic.mobrewind.common.entity.ai.PlatypusGoals;
import industries.angelic.mobrewind.common.item.ItemPlatypusBucket;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.common.item.PlatypusRewards;
import industries.angelic.mobrewind.config.MobConfig;

/** Amphibious animal. Watcher20 contains sensing/visual/digging/fedora/bucket/egg bits. */
public class EntityPlatypus extends EntityAnimal
    implements IModernBabyGrowthAnimal, SemiAquatic, EggLayer, TargetsDroppedItems {

    /** {@code GroundPathNavigatorWide} on land and {@code SemiAquaticPathNavigator} in water. */
    private static final NavProfile NAV = NavProfile.of(Either.of(Ground.walker(), Free.swimmer()));

    /**
     * Alex's Mobs' {@code registerGoals}, line for line on Behavioral, with its foods and charges from the registry.
     */
    public static final Behavior<EntityPlatypus> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityPlatypus>targetSelector()
                .add(
                    1,
                    "targetItems",
                    p -> ModernGoals
                        .onlyWhile(mob -> !mob.isSensing(), new CreatureAITargetItems<>(p, NAV, false, false, 40, 15)))
                .build(),
            ModernGoals.<EntityPlatypus>goalSelector()
                .add(0, "breathAir", p -> new BreathAirGoal<>(p, NAV))
                .add(1, "findWater", p -> new AnimalAIFindWater<>(p, NAV))
                .add(1, "leaveWater", p -> new AnimalAILeaveWater<>(p, NAV))
                .add(2, "mate", p -> new PlatypusGoals.Mate(p, NAV, 1.0D))
                .add(2, "layEgg", p -> new LayEggGoal<>(p, NAV, 1.0D))
                .add(2, "breed", p -> new BreedGoal<>(p, NAV, 0.8D))
                .add(3, "panic", p -> new PanicGoal<>(p, NAV, 1.1D))
                .add(
                    3,
                    "temptCharge",
                    p -> new TemptGoal<EntityPlatypus>(p, NAV, 1.0D, PlatypusRegistry::isChargeable, false) {

                        @Override
                        public boolean canUse() {
                            return super.canUse() && !mob.isSensing();
                        }

                        @Override
                        public void start() {
                            super.start();
                            mob.setSensingVisual(true);
                        }

                        @Override
                        public void stop() {
                            super.stop();
                            mob.setSensingVisual(false);
                        }
                    })
                .add(
                    5,
                    "temptFood",
                    p -> ModernGoals.onlyWhen(
                        mob -> !mob.isSensing(),
                        new TemptGoal<>(p, NAV, 1.1D, PlatypusRegistry::isFood, false)))
                .add(5, "dig", p -> new PlatypusGoals.Dig(p, NAV))
                .add(6, "swim", p -> new SemiAquaticAIRandomSwimming<>(p, NAV, 1.0D, 30))
                .add(7, "stroll", p -> new RandomStrollGoal<>(p, NAV, 1.0D, 60))
                .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .add(9, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .build(),
            // It holds still while it digs, as Alex's Mobs' swim control does.
            ModernGoals.controls(EntityPlatypus::isDigging)))
        .walk(WalkProfile.NATURAL)
        // AnimalSwimMoveControllerSink(this, 1.2F, 1.6F) in water, MoveControl on land.
        .motor(
            SwitchMotor.steering(EntityPlatypus::isInWater, DolphinMotor.of(DolphinMotor.Profile.sinking(1.2F, 1.6F))))
        .build();

    private static final java.util.regex.Pattern FORMATTING = java.util.regex.Pattern
        .compile("\u00a7[0-9A-FK-OR]", java.util.regex.Pattern.CASE_INSENSITIVE);

    public float prevInWaterProgress, inWaterProgress, prevDigProgress, digProgress;
    public boolean superCharged;
    private boolean noAI, acting;
    private int swimTimer = -1000, digTime, maximumRewards = 3, retryTicks;
    private ItemStack pendingReward;

    public EntityPlatypus(World world) {
        super(world);
        setSize(.8F, .5F);
        setScale(1);
        setAir(4800);
        stepHeight = 1;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITasks() {
        if (!noAI) super.updateAITasks();
    }

    public boolean isNoAI() {
        return noAI;
    }

    public void setNoAI(boolean value) {
        noAI = value;
        Hosts.setNoAI(this, value);
        if (value) {
            setJumping(false);
            setAttackTarget(null);
            setRevengeTarget(null);
            setDigging(false);
            setSensingVisual(false);
            setMoveForward(0);
            setAIMoveSpeed(0);
        }
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(20) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        int flags = dataWatcher.getWatchableObjectByte(20);
        dataWatcher.updateObject(20, Byte.valueOf((byte) (value ? flags | bit : flags & ~bit)));
    }

    public boolean isSensing() {
        return flag(1);
    }

    public void setSensing(boolean v) {
        flag(1, v);
    }

    public boolean isSensingVisual() {
        return flag(2);
    }

    public void setSensingVisual(boolean v) {
        flag(2, v);
    }

    public boolean isDigging() {
        return flag(4);
    }

    public void setDigging(boolean v) {
        flag(4, v);
    }

    public boolean hasFedora() {
        return flag(8);
    }

    public void setFedora(boolean v) {
        flag(8, v);
    }

    public boolean fromBucket() {
        return flag(16);
    }

    public void setFromBucket(boolean v) {
        flag(16, v);
    }

    public boolean hasEgg() {
        return flag(32);
    }

    public void setHasEgg(boolean v) {
        flag(32, v);
    }

    public int getSwimTimer() {
        return swimTimer;
    }

    public void setSwimTimer(int value) {
        swimTimer = MathHelper.clamp_int(value, -12000, 12000);
    }

    public boolean shouldEnterWater() {
        return (getAITarget() != null || swimTimer <= -1000 || isSensing()) && !hasEgg();
    }

    public boolean shouldLeaveWater() {
        return swimTimer > 600 && !isSensing() || hasEgg();
    }

    @Override
    public boolean shouldStopMoving() {
        return isDigging();
    }

    @Override
    public int getWaterSearchRange() {
        return 10;
    }

    @Override
    public boolean isEggHabitat(World world, int x, int y, int z) {
        return PlatypusRegistry.isEggHabitat(world, x, y, z);
    }

    /** One to three eggs on top of the block, unless the egg block refuses; then it cools off and is in love. */
    @Override
    public boolean layEgg(World world, int x, int y, int z) {
        if (!BlockPlatypusEgg.lay(this, x, y + 1, z, 1 + rand.nextInt(3))) return false;
        setDigging(false);
        func_146082_f(null);
        trace("LAY");
        return true;
    }

    @Override
    public boolean canTargetItem(ItemStack stack) {
        return !isSensing() && PlatypusRegistry.isFood(stack);
    }

    @Override
    public boolean mayTakeItem(EntityItem item) {
        return !acting && !isSensing()
            && allowed(
                Kind.FEED,
                item,
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ),
                item.getEntityItem());
    }

    @Override
    public void onGetItem(EntityItem item) {
        ItemStack stack = item.getEntityItem();
        if (PlatypusRegistry.isChargeable(stack)) beginSensing(PlatypusRegistry.isSuperChargeable(stack));
        playSound("mob.cat.eat", 1, getSoundPitch());
        trace("DROPPED_FOOD");
    }

    public void setMaximumRewards(int rewards) {
        maximumRewards = rewards;
    }

    /** Its dig is over or given up: it stops sensing and digging, as Alex's Mobs' does. */
    public void endDig() {
        setSensing(false);
        setDigging(false);
        digTime = 0;
    }

    public boolean isPerry() {
        return hasCustomNameTag() && FORMATTING.matcher(getCustomNameTag())
            .replaceAll("")
            .toLowerCase(Locale.ROOT)
            .contains("perry");
    }

    @Override
    public boolean isBreedingItem(ItemStack s) {
        return PlatypusRegistry.isBreedable(s);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return new EntityPlatypus(worldObj);
    }

    @Override
    protected boolean canDespawn() {
        return !fromBucket() && !hasCustomNameTag() && !isSensing() && !hasEgg();
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        return !worldObj.provider.hasNoSky && y < SpawnTerrain.seaLevel(worldObj) + 4
            && PlatypusRegistry.isSpawnBase(worldObj, x, y - 1, z)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && (MobConfig.platypusSpawnRolls <= 0 || rand.nextInt(MobConfig.platypusSpawnRolls) == 0);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setAir(4800);
        return super.onSpawnWithEgg(data);
    }

    @Override
    public boolean isPushedByWater() {
        return false;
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
    public void onEntityUpdate() {
        int air = getAir();
        setAir(300);
        super.onEntityUpdate();
        if (!worldObj.isRemote && isEntityAlive()) {
            if (isInsideOfMaterial(Material.water) && !isPotionActive(Potion.waterBreathing)) {
                setAir(decreaseAirSupply(air));
                if (getAir() <= -20) {
                    setAir(0);
                    attackEntityFrom(DamageSource.drown, 2);
                }
            } else setAir(4800);
        }
    }

    @Override
    public void setScaleForAge(boolean child) {
        double x = posX, y = posY, z = posZ;
        super.setScaleForAge(child);
        setPosition(x, y, z);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevInWaterProgress = inWaterProgress;
        prevDigProgress = digProgress;
        inWaterProgress = MathHelper.clamp_float(inWaterProgress + (isInWater() ? 1 : -1), 0, 5);
        digProgress = MathHelper.clamp_float(digProgress + (isDigging() && isInWater() ? 1 : -1), 0, 5);
        if (!worldObj.isRemote) {
            swimTimer = MathHelper.clamp_int(swimTimer + (isInWater() ? 1 : -1), -12000, 12000);
            if (retryTicks > 0) retryTicks--;
            if (ticksExisted % 20 == 0 && ticksExisted <= 3000) trace("TICK");
        } else if (isEntityAlive()) MobRewind.proxy.platypusParticles(this);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            gait();
            return;
        }
        float oldSwing = limbSwing, oldAmount = limbSwingAmount;
        if (noAI) {
            strafe = forward = 0;
            setAIMoveSpeed(0);
        }
        if (isInWater()) DolphinMotor.travel(this, false);
        else super.moveEntityWithHeading(strafe, forward);
        limbSwing = oldSwing;
        limbSwingAmount = oldAmount;
        gait();
    }

    private void gait() {
        prevLimbSwingAmount = limbSwingAmount;
        float value = Math.min(
            1,
            (float) Math.sqrt(
                (posX - prevPosX) * (posX - prevPosX) + (posY - prevPosY) * (posY - prevPosY)
                    + (posZ - prevPosZ) * (posZ - prevPosZ))
                * 4);
        limbSwingAmount += (value - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    public int getVerticalFaceSpeed() {
        return 10;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:platypus_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:platypus_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {}

    @Override
    protected void dropEquipment(boolean player, int looting) {
        super.dropEquipment(player, looting);
        if (hasFedora()) entityDropItem(new ItemStack(ModItems.FEDORA), 0);
    }

    public boolean allowed(Kind kind, Entity other, int x, int y, int z, ItemStack stack) {
        return !MinecraftForge.EVENT_BUS.post(new PlatypusActionEvent(kind, worldObj, this, other, x, y, z, stack));
    }

    private boolean heldFresh(EntityPlayer player, ItemStack s, ItemStack before) {
        return !isDead && isEntityAlive()
            && player.isEntityAlive()
            && player.worldObj == worldObj
            && player.getHeldItem() == s
            && ItemStack.areItemStacksEqual(s, before);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack s = player.getHeldItem();
        if (s == null) return super.interact(player);
        if (s.getItem() == Items.water_bucket) return ItemPlatypusBucket.capture(this, player, s);
        Kind kind = s.getItem() == ModItems.FEDORA && !hasFedora() ? Kind.EQUIP
            : PlatypusRegistry.isChargeable(s) && !isSensing() ? Kind.FEED : null;
        boolean breeding = kind == null && isBreedingItem(s)
            && (isChild() || getGrowingAge() == 0 && !isInLove() && !hasEgg());
        if (kind == null && !breeding) return isBreedingItem(s) ? false : super.interact(player);
        if (worldObj.isRemote) return true;
        if (acting) return false;
        acting = true;
        try {
            ItemStack before = s.copy();
            if (!allowed(
                kind == null ? Kind.FEED : kind,
                player,
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ),
                s) || !heldFresh(player, s, before)) return false;
            if (breeding) return super.interact(player);
            if (kind == Kind.EQUIP) {
                if (hasFedora()) return false;
                setFedora(true);
            } else {
                if (isSensing()) return false;
                beginSensing(PlatypusRegistry.isSuperChargeable(s));
            }
            if (!player.capabilities.isCreativeMode) --s.stackSize;
            trace(kind.name());
            return true;
        } finally {
            acting = false;
        }
    }

    public void beginSensing(boolean charged) {
        superCharged = charged;
        setSensing(true);
        setDigging(false);
        digTime = 0;
        maximumRewards = 2 + rand.nextInt(5);
        pendingReward = null;
        retryTicks = 0;
    }

    public boolean eatDropped(EntityItem item) {
        if (acting || worldObj.isRemote
            || isSensing()
            || isInLove()
            || item == null
            || item.isDead
            || !PlatypusRegistry.isFood(item.getEntityItem())
            || getDistanceSqToEntity(item) > 2
            || !getEntitySenses().canSee(item)) return false;
        ItemStack s = item.getEntityItem(), before = s.copy();
        acting = true;
        try {
            if (!allowed(
                Kind.FEED,
                item,
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ),
                s) || isDead || item.isDead || item.getEntityItem() != s || !ItemStack.areItemStacksEqual(s, before))
                return false;
            boolean charge = PlatypusRegistry.isChargeable(s), sup = PlatypusRegistry.isSuperChargeable(s);
            if (--s.stackSize <= 0) item.setDead();
            else item.setEntityItemStack(s);
            if (charge) beginSensing(sup);
            playSound("mob.cat.eat", 1, getSoundPitch());
            trace("DROPPED_FOOD");
            return true;
        } finally {
            acting = false;
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        float before = getHealth() + getAbsorptionAmount();
        double mx = motionX, my = motionY, mz = motionZ;
        int immunity = hurtResistantTime, hurt = hurtTime, maxHurt = maxHurtTime;
        float last = lastDamage, oldYaw = attackedAtYaw;
        EntityLivingBase revenge = getAITarget();
        boolean hit = super.attackEntityFrom(source, amount);
        boolean accepted = hit && getHealth() + getAbsorptionAmount() < before;
        if (!accepted) {
            motionX = mx;
            motionY = my;
            motionZ = mz;
            hurtResistantTime = immunity;
            hurtTime = hurt;
            maxHurtTime = maxHurt;
            lastDamage = last;
            attackedAtYaw = oldYaw;
            setRevengeTarget(revenge);
            return false;
        }
        if (!worldObj.isRemote && !acting && source.getSourceOfDamage() instanceof EntityLivingBase) {
            EntityLivingBase attacker = (EntityLivingBase) source.getSourceOfDamage();
            acting = true;
            try {
                if (attacker != this && attacker.isEntityAlive()
                    && allowed(
                        Kind.POISON,
                        attacker,
                        MathHelper.floor_double(posX),
                        MathHelper.floor_double(posY),
                        MathHelper.floor_double(posZ),
                        null))
                    attacker.addPotionEffect(new PotionEffect(Potion.poison.id, 100, 0));
            } finally {
                acting = false;
            }
        }
        trace("HURT");
        return true;
    }

    public int getDigTime() {
        return digTime;
    }

    public int getMaximumRewards() {
        return maximumRewards;
    }

    public boolean advanceDig(int x, int y, int z) {
        if (noAI || acting || worldObj.isRemote || !isSensing() || retryTicks > 0) return false;
        int next = digTime + 1;
        boolean payout = next % PlatypusRewards.divisor(maximumRewards) == 0;
        if (payout) {
            if (pendingReward == null) pendingReward = PlatypusRewards.select(rand, superCharged);
            acting = true;
            try {
                ItemStack before = pendingReward.copy();
                if (!allowed(Kind.REWARD, null, x, y, z, pendingReward) || !isEntityAlive()
                    || !isSensing()
                    || !ItemStack.areItemStacksEqual(before, pendingReward)) {
                    retryTicks = 20;
                    return false;
                }
                EntityItem drop = new EntityItem(worldObj, posX, posY, posZ, before.copy());
                drop.motionX *= .2;
                drop.motionY *= .2;
                drop.motionZ *= .2;
                if (!worldObj.spawnEntityInWorld(drop) || drop.isDead
                    || !isEntityAlive()
                    || !isSensing()
                    || !ItemStack.areItemStacksEqual(before, pendingReward)) {
                    drop.setDead();
                    retryTicks = 20;
                    return false;
                }
                pendingReward = null;
                trace("REWARD");
            } finally {
                acting = false;
            }
        }
        digTime = next;
        if (digTime % 5 == 0)
            playSound(worldObj.getBlock(x, y, z).stepSound.getStepResourcePath(), 1, .5F + rand.nextFloat() * .5F);
        if (digTime >= 100) {
            setSensing(false);
            setDigging(false);
            digTime = 0;
            trace("DIG_COMPLETE");
        } else setDigging(true);
        return true;
    }

    public ItemStack saveToBucket() {
        ItemStack stack = new ItemStack(ModItems.PLATYPUS_BUCKET);
        NBTTagCompound root = new NBTTagCompound(), data = new NBTTagCompound();
        writeEntityToNBT(data);
        root.setTag("PlatypusData", data);
        stack.setTagCompound(root);
        if (hasCustomNameTag()) stack.setStackDisplayName(getCustomNameTag());
        return stack;
    }

    public void loadFromBucket(ItemStack stack) {
        if (stack.hasTagCompound() && stack.getTagCompound()
            .hasKey("PlatypusData", 10))
            readEntityFromNBT(
                stack.getTagCompound()
                    .getCompoundTag("PlatypusData"));
        if (stack.hasDisplayName()) setCustomNameTag(stack.getDisplayName());
        setFromBucket(true);
        func_110163_bv();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Fedora", hasFedora());
        n.setBoolean("Sensing", isSensing());
        n.setBoolean("FromBucket", fromBucket());
        n.setBoolean("HasEgg", hasEgg());
        n.setBoolean("SuperCharged", superCharged);
        n.setBoolean("NoAI", noAI);
        n.setInteger("SwimTimer", swimTimer);
        n.setInteger("DigTime", digTime);
        n.setInteger("MaximumRewards", maximumRewards);
        if (pendingReward != null) n.setTag("PendingReward", pendingReward.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setFedora(n.getBoolean("Fedora"));
        setSensing(n.getBoolean("Sensing"));
        setFromBucket(n.getBoolean("FromBucket"));
        setHasEgg(n.getBoolean("HasEgg"));
        superCharged = n.getBoolean("SuperCharged");
        setSwimTimer(n.hasKey("SwimTimer") ? n.getInteger("SwimTimer") : -1000);
        digTime = MathHelper.clamp_int(n.getInteger("DigTime"), 0, 99);
        maximumRewards = MathHelper.clamp_int(n.hasKey("MaximumRewards") ? n.getInteger("MaximumRewards") : 3, 2, 6);
        pendingReward = n.hasKey("PendingReward", 10)
            ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("PendingReward"))
            : null;
        if (pendingReward != null)
            pendingReward.stackSize = MathHelper.clamp_int(pendingReward.stackSize, 1, pendingReward.getMaxStackSize());
        setDigging(false);
        setSensingVisual(false);
        setNoAI(n.getBoolean("NoAI"));
    }

    public void trace(String action) {
        if (!worldObj.isRemote && hasCustomNameTag() && getCustomNameTag().startsWith("PlatypusTrace"))
            MobRewind.LOG.info(
                "[PlatypusTrace] {} id={} tick={} pos={},{},{} motion={},{},{} yaw={} body={} hp={} baby={} sensing={} digging={} digTime={} max={} super={} egg={} swimTimer={} air={}",
                action,
                getEntityId(),
                ticksExisted,
                posX,
                posY,
                posZ,
                motionX,
                motionY,
                motionZ,
                rotationYaw,
                renderYawOffset,
                getHealth(),
                isChild(),
                isSensing(),
                isDigging(),
                digTime,
                maximumRewards,
                superCharged,
                hasEgg(),
                swimTimer,
                getAir());
    }
}

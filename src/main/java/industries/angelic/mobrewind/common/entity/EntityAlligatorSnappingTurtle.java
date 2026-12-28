/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;
import net.minecraftforge.common.MinecraftForge;

import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFindWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeaveWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.BottomFeederAIWander;
import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.snappingturtle.SnappingTurtleRegistry;
import industries.angelic.mobrewind.api.snappingturtle.SnappingTurtleShearEvent;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Bottom-walking ambush predator; damage and moss payout are server-authoritative transactions. */
public final class EntityAlligatorSnappingTurtle extends EntityAnimal
    implements IShearable, IModernBabyGrowthAnimal, IModernKnockbackEntity, SemiAquatic {

    /** It sinks and walks the bottom, on land as in water, as Alex's Mobs' semi-aquatic navigator has it. */
    private static final NavProfile NAV = NavProfile.of(
        Ground.walker()
            .sinking(true));

    /**
     * Alex's Mobs' {@code registerGoals}, line for line on Behavioral. It gives up a chase for a while once a target
     * gets away ({@code chaseTime} below 0) and leaves targets alone while in love, as before. It holds still while it
     * waits with its mouth open.
     */
    public static final Behavior<EntityAlligatorSnappingTurtle> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityAlligatorSnappingTurtle>targetSelector()
                .add(1, "hurtBy", p -> new TargetGoals.HurtBy<EntityAlligatorSnappingTurtle>(p, NAV, false) {

                    @Override
                    public boolean canContinueToUse() {
                        return mob.chaseTime >= 0 && !mob.isInLove() && super.canContinueToUse();
                    }
                }.onlyWhen(mob -> mob.chaseTime >= 0 && !mob.isInLove() && mob.validVictim(mob.getAITarget())))
                .add(
                    2,
                    "snapAtNearby",
                    p -> new EntityAINearestTarget3D<EntityAlligatorSnappingTurtle, EntityLivingBase>(
                        p,
                        NAV,
                        EntityLivingBase.class,
                        2,
                        false,
                        true,
                        target -> target instanceof EntityLivingBase && validTarget(target)) {

                        @Override
                        protected AxisAlignedBB getTargetSearchArea(double range) {
                            return mob.boundingBox.expand(0.5D, 2.0D, 0.5D);
                        }
                    }.onlyWhile(mob -> mob.chaseTime >= 0 && !mob.isInLove()))
                .build(),
            ModernGoals.<EntityAlligatorSnappingTurtle>goalSelector()
                .add(1, "melee", p -> new MeleeAttackGoal<>(p, NAV, 1.3D, false))
                .add(2, "findWater", p -> new AnimalAIFindWater<>(p, NAV))
                .add(2, "leaveWater", p -> new AnimalAILeaveWater<>(p, NAV))
                .add(3, "bottomFeederWander", p -> new BottomFeederAIWander<>(p, NAV, 1.0D, 120, 150, 10))
                .add(3, "breed", p -> new BreedGoal<EntityAlligatorSnappingTurtle>(p, NAV, 1.0D) {

                    @Override
                    public void start() {
                        super.start();
                        mob.setWaiting(false);
                        mob.setAttackTarget(null);
                    }
                })
                .add(5, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .add(6, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .build(),
            ModernGoals.controls(EntityAlligatorSnappingTurtle::isWaiting)))
        .walk(WalkProfile.NATURAL.sinking())
        .build();

    private static boolean validTarget(EntityLivingBase target) {
        return !(target instanceof EntityAlligatorSnappingTurtle) && target.isEntityAlive()
            && !(target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.disableDamage)
            && !target.getClass()
                .getName()
                .equals("ganymedes01.etfuturum.entities.EntityArmorStand");
    }

    private static final int FLAGS = 20, MOSS = 21, SCALE = 22;
    private static final int WAITING = 1, LUNGE = 2, TARGET = 4, CLIMB = 8;
    public float openMouthProgress, prevOpenMouthProgress, attackProgress, prevAttackProgress;
    public int chaseTime;
    private int biteTick, waitTime, timeUntilWait, mossTime, jumpCooldown;
    private boolean biteConsumed;
    private ItemStack pendingShear;
    private boolean shearing;

    public EntityAlligatorSnappingTurtle(World world) {
        super(world);
        setSize(1.25F, .65F);
        stepHeight = 1;
    }

    @Override
    public boolean shouldEnterWater() {
        return true;
    }

    @Override
    public boolean shouldLeaveWater() {
        return false;
    }

    @Override
    public boolean shouldStopMoving() {
        return isWaiting();
    }

    @Override
    public int getWaterSearchRange() {
        return 10;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(MOSS, 0);
        dataWatcher.addObject(SCALE, 1F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(18);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.7);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2F);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(4);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        int flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? flags | bit : flags & ~bit));
    }

    public boolean isWaiting() {
        return flag(WAITING);
    }

    public void setWaiting(boolean value) {
        flag(WAITING, value);
    }

    public boolean isLunging() {
        return flag(LUNGE);
    }

    public int getMoss() {
        return dataWatcher.getWatchableObjectInt(MOSS);
    }

    public void setMoss(int moss) {
        dataWatcher.updateObject(MOSS, MathHelper.clamp_int(moss, 0, 10));
        if (getMoss() == 0) pendingShear = null;
    }

    public float getTurtleScale() {
        return dataWatcher.getWatchableObjectFloat(SCALE);
    }

    public void setTurtleScale(float scale) {
        dataWatcher
            .updateObject(SCALE, Float.isFinite(scale) && scale >= .01 ? MathHelper.clamp_float(scale, .1F, 3F) : 1F);
    }

    public int getMossTime() {
        return mossTime;
    }

    public int getWaitTime() {
        return waitTime;
    }

    public int getTimeUntilWait() {
        return timeUntilWait;
    }

    public int getBiteTick() {
        return biteTick;
    }

    @Override
    public void setScaleForAge(boolean child) {
        setScale(child ? .3F : 1);
    }

    @Override
    public void setGrowingAge(int age) {
        double x = posX, y = posY, z = posZ;
        super.setGrowingAge(age);
        setPosition(x, y, z);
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
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public void onEntityUpdate() {
        setAir(300);
        super.onEntityUpdate();
        setAir(300);
    }

    public boolean validVictim(EntityLivingBase e) {
        return e != null && e != this
            && e.isEntityAlive()
            && e.worldObj == worldObj
            && !(e instanceof EntityAlligatorSnappingTurtle)
            && !(e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.disableDamage)
            && !e.getClass()
                .getName()
                .equals("ganymedes01.etfuturum.entities.EntityArmorStand");
    }

    @Override
    public EntityLivingBase getAttackTarget() {
        return chaseTime < 0 ? null : super.getAttackTarget();
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        super.setAttackTarget(chaseTime < 0 || isInLove() ? null : target);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevOpenMouthProgress = openMouthProgress;
        prevAttackProgress = attackProgress;
        boolean attack = flag(LUNGE), open = isWaiting() || flag(TARGET) && !attack;
        attackProgress = progress(attackProgress, attack);
        openMouthProgress = progress(openMouthProgress, open);
        if (worldObj.isRemote) return;
        if (attack && prevAttackProgress < 4 && attackProgress >= 4 && !biteConsumed) {
            biteConsumed = true;
            bite(getAttackTarget());
        }
        if (attackProgress > 4) biteTick = 5;
        if (biteTick > 0) biteTick--;
        if (chaseTime < 0) chaseTime++;
        if (jumpCooldown > 0) jumpCooldown--;
        flag(CLIMB, isCollidedHorizontally && isInWater());
        EntityLivingBase target = getAttackTarget();
        if (target != null && !validVictim(target)) {
            setAttackTarget(null);
            target = null;
        }
        if (isInLove()) {
            setWaiting(false);
            setAttackTarget(null);
            target = null;
        }
        if (isWaiting()) {
            waitTime++;
            timeUntilWait = 1500;
            if (waitTime > 1500 || target != null || !isInWater()) setWaiting(false);
        } else {
            timeUntilWait--;
            waitTime = 0;
        }
        if (target == null && timeUntilWait <= 0 && isInWater() && !isInLove()) setWaiting(true);
        if (target != null && biteTick == 0) {
            setWaiting(false);
            chaseTime++;
            flag(TARGET, true);
            getLookHelper().setLookPositionWithEntity(target, 40, 40);
            if (openMouthProgress > 4 && getDistanceToEntity(target) < 2.3 && clearBite(target)) {
                if (!flag(LUNGE)) biteConsumed = false;
                flag(LUNGE, true);
            }
            if (chaseTime > 40 && getDistanceToEntity(target) > (target instanceof EntityPlayer ? 5 : 10)) {
                chaseTime = -50;
                setAttackTarget(null);
                setRevengeTarget(null);
                setLastAttacker(null);
                flag(LUNGE, false);
                flag(TARGET, false);
            }
        } else {
            flag(TARGET, false);
            flag(LUNGE, false);
        }
        if (mossTime < Integer.MAX_VALUE) mossTime++;
        if (isInWater() && mossTime > 12000) {
            mossTime = 0;
            setMoss(getMoss() + 1);
        }
        if (MobRewind.isDebugMode() && hasCustomNameTag()
            && getCustomNameTag().startsWith("SnappingTurtleTrace")
            && ticksExisted % 10 == 0
            && ticksExisted < 2400) trace("TICK");
    }

    private static float progress(float value, boolean up) {
        return MathHelper.clamp_float(value + (up ? 1 : -1), 0, 5);
    }

    public boolean clearBite(EntityLivingBase target) {
        double eye = posY + getEyeHeight();
        return worldObj.func_147461_a(
            AxisAlignedBB.getBoundingBox(posX - .001, eye - .001, posZ - .001, posX + .001, eye + .001, posZ + .001))
            .isEmpty()
            && worldObj.func_147447_a(
                Vec3.createVectorHelper(posX, eye, posZ),
                Vec3.createVectorHelper(target.posX, target.posY + target.getEyeHeight(), target.posZ),
                false,
                true,
                false) == null;
    }

    public boolean bite(EntityLivingBase target) {
        if (worldObj.isRemote || !isEntityAlive()
            || !validVictim(target)
            || getDistanceToEntity(target) >= 2.3
            || !clearBite(target)
            || isInLove()) return false;
        float before = target.getHealth() + target.getAbsorptionAmount();
        double mx = target.motionX, my = target.motionY, mz = target.motionZ;
        target.attackEntityFrom(
            DamageSource.causeMobDamage(this),
            isChild() ? 1 : (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
        boolean accepted = target.getHealth() + target.getAbsorptionAmount() < before;
        if (!accepted) {
            target.motionX = mx;
            target.motionY = my;
            target.motionZ = mz;
        }
        trace(accepted ? "BITE" : "BITE_REJECTED");
        return accepted;
    }

    @Override
    public int getTotalArmorValue() {
        return 8;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        float before = getHealth() + getAbsorptionAmount();
        double x = motionX, y = motionY, z = motionZ;
        EntityLivingBase revenge = getAITarget(), target = getAttackTarget();
        boolean accepted = super.attackEntityFrom(source, amount);
        if (!worldObj.isRemote && getHealth() + getAbsorptionAmount() >= before) {
            motionX = x;
            motionY = y;
            motionZ = z;
            setRevengeTarget(revenge);
            setAttackTarget(target);
            return false;
        }
        return accepted;
    }

    public static float armoredDamage(float damage, float armor, float toughness) {
        return damage * (1 - MathHelper.clamp_float(armor - damage / (2 + toughness * .25F), armor * .2F, 20) / 25);
    }

    @Override
    protected float applyArmorCalculations(DamageSource source, float damage) {
        return source.isUnblockable() ? damage : armoredDamage(damage, 8, 0);
    }

    @Override
    public void knockBack(Entity source, float damage, double dx, double dz) {
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1E-8) return;
        double strength = .4 * (1 - MathHelper
            .clamp_double(getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue(), 0, 1));
        motionX = motionX * .5 - dx / length * strength;
        motionZ = motionZ * .5 - dz / length * strength;
        if (onGround) motionY = Math.min(.4, motionY * .5 + strength);
        isAirBorne = true;
    }

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {
        double retain = 1 - MathHelper
            .clamp_double(getEntityAttribute(SharedMonsterAttributes.knockbackResistance).getAttributeValue(), 0, 1);
        motionX = motionX * .5 + x * retain;
        motionZ = motionZ * .5 + z * retain;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            gait();
            return;
        }
        if (isWaiting()) strafe = forward = 0;
        if (isInWater()) {
            moveFlying(strafe, forward, getAIMoveSpeed());
            moveEntity(motionX, motionY, motionZ);
            // Once, as the lobster's: Alex's Mobs' .72 tops out a hair under a block in water's drag.
            if (isJumping && onGround && isCollidedHorizontally && jumpCooldown == 0 && !isWaiting()) {
                motionY = .8;
                jumpCooldown = 10;
            } else {
                motionX *= .4;
                motionY = motionY * .4 - .08;
                motionZ *= .4;
            }
            gait();
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private void gait() {
        double dx = posX - prevPosX, dz = posZ - prevPosZ;
        prevLimbSwingAmount = limbSwingAmount;
        limbSwingAmount += (Math.min(1, Math.sqrt(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    public boolean isOnLadder() {
        return flag(CLIMB);
    }

    @Override
    public boolean isBreedingItem(ItemStack s) {
        return SnappingTurtleRegistry.cod(s);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return new EntityAlligatorSnappingTurtle(worldObj);
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {}

    @Override
    protected String getLivingSound() {
        return "mobrewind:snapping_turtle_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:snapping_turtle_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setMoss(rand.nextInt(6));
        setTurtleScale(.8F + rand.nextFloat() * .2F);
        return super.onSpawnWithEgg(data);
    }

    /** Its walk target value: the bottom of water first, for its random walks. */
    @Override
    public float getBlockPathWeight(int x, int y, int z) {
        return !worldObj.getBlock(x, y - 1, z)
            .getMaterial()
            .isLiquid()
            && worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water ? 10.0F : super.getBlockPathWeight(x, y, z);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return y < SpawnTerrain.seaLevel(worldObj) + 4 && SnappingTurtleRegistry.spawnBase(worldObj, x, y - 1, z)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && (MobConfig.snappingTurtleSpawnRolls <= 1 || rand.nextInt(MobConfig.snappingTurtleSpawnRolls) == 0);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack tool = player.getHeldItem();
        if (tool != null && tool.getItem() instanceof net.minecraft.item.ItemShears) {
            if (!worldObj.isRemote && getMoss() > 0) {
                if (SnappingTurtleRegistry.seagrass() == null)
                    player.addChatMessage(new ChatComponentTranslation("mobrewind.snapping_turtle.missing_seagrass"));
                else shearProtected(player, tool);
            }
            return true;
        }
        return super.interact(player);
    }

    @Override
    public boolean isShearable(ItemStack tool, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return isEntityAlive() && getMoss() > 0 && SnappingTurtleRegistry.seagrass() != null;
    }

    /** Own the world payout so canceled joins cannot consume moss. Callers must not emit a second reward. */
    @Override
    public ArrayList<ItemStack> onSheared(ItemStack tool, net.minecraft.world.IBlockAccess world, int x, int y, int z,
        int fortune) {
        shearProtected(null, null);
        return new ArrayList<>();
    }

    public boolean shearProtected(EntityPlayer player, ItemStack tool) {
        if (shearing) return false;
        shearing = true;
        try {
            return shearTransaction(player, tool);
        } finally {
            shearing = false;
        }
    }

    private boolean shearTransaction(EntityPlayer player, ItemStack tool) {
        if (worldObj.isRemote || !isEntityAlive() || getMoss() <= 0 || SnappingTurtleRegistry.seagrass() == null)
            return false;
        if (player != null && (player.getHeldItem() != tool || tool == null
            || !(tool.getItem() instanceof net.minecraft.item.ItemShears))) return false;
        if (pendingShear == null)
            pendingShear = rand.nextFloat() < getMoss() * .05F ? new ItemStack(ModItems.SPIKED_SCUTE)
                : SnappingTurtleRegistry.seagrass();
        if (pendingShear == null) return false;
        int moss = getMoss();
        ItemStack chosen = pendingShear.copy();
        if (MinecraftForge.EVENT_BUS.post(new SnappingTurtleShearEvent(this, player, chosen))) return false;
        if (!isEntityAlive() || getMoss() != moss
            || pendingShear == null
            || !ItemStack.areItemStacksEqual(chosen, pendingShear)
            || player != null && player.getHeldItem() != tool) return false;
        EntityItem drop = new EntityItem(worldObj, posX, posY + height * .5, posZ, chosen);
        drop.delayBeforeCanPickup = 10;
        if (!worldObj.spawnEntityInWorld(drop)) return false;
        if (!isEntityAlive() || getMoss() != moss
            || pendingShear == null
            || !ItemStack.areItemStacksEqual(chosen, pendingShear)
            || player != null && player.getHeldItem() != tool) {
            drop.setDead();
            return false;
        }
        setMoss(0);
        if (player != null && !player.capabilities.isCreativeMode) tool.damageItem(1, player);
        playSound("mob.sheep.shear", 1, 1);
        trace("SHEAR");
        return true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Waiting", isWaiting());
        n.setInteger("MossLevel", getMoss());
        n.setFloat("TurtleScale", getTurtleScale());
        n.setInteger("MossTime", mossTime);
        n.setInteger("WaitTime", waitTime);
        n.setInteger("WaitTime2", timeUntilWait);
        if (pendingShear != null) {
            NBTTagCompound reward = new NBTTagCompound();
            pendingShear.writeToNBT(reward);
            n.setTag("PendingShear", reward);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setMoss(n.getInteger("MossLevel"));
        setTurtleScale(n.hasKey("TurtleScale") ? n.getFloat("TurtleScale") : 1);
        mossTime = MathHelper.clamp_int(n.getInteger("MossTime"), 0, 12001);
        waitTime = MathHelper.clamp_int(n.getInteger("WaitTime"), 0, 1501);
        timeUntilWait = MathHelper.clamp_int(n.getInteger("WaitTime2"), -1, 1500);
        setWaiting(n.getBoolean("Waiting"));
        pendingShear = getMoss() > 0 ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("PendingShear")) : null;
        if (pendingShear != null) pendingShear.stackSize = 1;
        biteTick = chaseTime = jumpCooldown = 0;
        attackProgress = prevAttackProgress = openMouthProgress = prevOpenMouthProgress = 0;
        biteConsumed = false;
        flag(LUNGE, false);
        flag(TARGET, false);
        flag(CLIMB, false);
    }

    private void trace(String event) {
        if (MobRewind.isDebugMode() && hasCustomNameTag() && getCustomNameTag().startsWith("SnappingTurtleTrace"))
            MobRewind.LOG.info(
                "[SnappingTurtleTrace] {} id={} age={} pos={},{},{} vel={},{},{} yaw={} water={} ground={} waiting={} mouth={} lunge={} bite={} chase={} moss={}",
                event,
                getEntityId(),
                ticksExisted,
                posX,
                posY,
                posZ,
                motionX,
                motionY,
                motionZ,
                rotationYaw,
                isInWater(),
                onGround,
                isWaiting(),
                openMouthProgress,
                attackProgress,
                biteTick,
                chaseTime,
                getMoss());
    }
}

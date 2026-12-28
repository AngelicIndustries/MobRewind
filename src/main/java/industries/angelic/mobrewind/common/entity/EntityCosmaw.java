/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.Follower;
import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.alexsmobs.goal.FlyingAIFollowOwner;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.SitWhenOrderedToGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.entity.ai.BirdFlight;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' cosmaw: a big End flyer that snaps up cosmic cod, live or thrown to it. Thrown cosmic cod tame it now
 * and then; tame, it follows, wanders or sits, and when its owner falls it swoops under them, catches them in its
 * claws and carries them back to solid ground, even from the void.
 * <p>
 * Alex's Mobs means a cosmaw carrying no one to rise out of the void but drops the push; this one rises.
 */
public final class EntityCosmaw extends EntityTameable implements Follower, TargetsDroppedItems {

    /** Alex's Mobs' {@code DirectPathNavigator}. */
    private static final NavProfile NAV = NavProfile.of(Free.flyer())
        .direct();

    /** Alex's Mobs' cosmaw goals; its item goal, a target goal there, steers among the goals here. */
    public static final Behavior<EntityCosmaw> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityCosmaw>targetSelector()
                .add(
                    2,
                    "hurtBy",
                    p -> ModernGoals.onlyWhen(
                        mob -> mob.getAITarget() == null || !mob.func_152114_e(mob.getAITarget()),
                        new TargetGoals.HurtBy<>(p, NAV, false)))
                .add(
                    3,
                    "cosmicCod",
                    p -> new EntityAINearestTarget3D<>(p, NAV, EntityCosmicCod.class, 80, true, false, e -> true))
                .build(),
            ModernGoals.<EntityCosmaw>goalSelector()
                .add(0, "float", p -> new FloatGoal<>(p, NAV))
                .add(0, "carry", CarryGoal::new)
                .add(1, "attack", AttackGoal::new)
                .add(1, "items", p -> new CreatureAITargetItems<>(p, NAV, true))
                .add(2, "sit", p -> new SitWhenOrderedToGoal<>(p, NAV))
                .add(3, "followOwner", p -> new FlyingAIFollowOwner<>(p, NAV, 1.3D, 8.0F, 4.0F, false))
                .add(4, "pickupOwner", PickupOwnerGoal::new)
                .add(5, "breed", p -> new BreedGoal<>(p, NAV, 1.2D))
                .add(6, "tempt", p -> new TemptGoal<EntityCosmaw>(p, NAV, 1.1D, EntityCosmaw::food, false) {

                    @Override
                    public boolean canUse() {
                        return super.canUse() && mob.getHeldItem() == null;
                    }

                    @Override
                    public boolean canContinueToUse() {
                        return super.canContinueToUse() && mob.getHeldItem() == null;
                    }
                })
                .add(7, "randomFly", RandomFlyGoal::new)
                .add(8, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 10.0F))
                .add(9, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls(EntityCosmaw::orderedToSit)))
        // FlightMoveController(this, 1, false, true).
        .motor(
            FlightMotor.of(
                FlightMotor.Profile.thrust(1.0F)
                    .facingTarget(false)
                    .withYSupport()))
        .build();

    private static final int COSMAW_PITCH = 20, ATTACK_TICK = 21, COMMAND = 22;

    public float clutchProgress, prevClutchProgress, openProgress, prevOpenProgress, prevCosmawPitch, biteProgress,
        prevBiteProgress;
    private UUID fishThrowerId;
    private int heldItemTime, stuckRot;
    private int[] lastSafePosition;

    public EntityCosmaw(World world) {
        super(world);
        setSize(1.95F, 1.8F);
        stuckRot = rand.nextInt(3) * 90;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(COSMAW_PITCH, 0F);
        dataWatcher.addObject(ATTACK_TICK, 0);
        dataWatcher.addObject(COMMAND, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3F);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    /** Alex's Mobs' {@code cosmaw_foodstuffs}: cosmic cod. */
    static boolean food(ItemStack stack) {
        return stack != null && stack.getItem() == ModItems.COSMIC_COD;
    }

    @Override
    public boolean canTargetItem(ItemStack stack) {
        return food(stack);
    }

    @Override
    public void onGetItem(EntityItem item) {
        ItemStack one = item.getEntityItem()
            .copy();
        one.stackSize = 1;
        if (getHeldItem() != null && !worldObj.isRemote) entityDropItem(getHeldItem(), 0);
        setCurrentItemOrArmor(0, one);
        EntityPlayer thrower = item.func_145800_j() == null ? null
            : worldObj.getPlayerEntityByName(item.func_145800_j());
        fishThrowerId = !isTamed() && thrower != null ? thrower.getUniqueID() : null;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && food(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityCosmaw(worldObj);
    }

    public float getCosmawPitch() {
        return dataWatcher.getWatchableObjectFloat(COSMAW_PITCH);
    }

    public float getClampedCosmawPitch(float partial) {
        return MathHelper.clamp_float(prevCosmawPitch + (getCosmawPitch() - prevCosmawPitch) * partial, -90, 90);
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(COMMAND);
    }

    public void setCommand(int command) {
        dataWatcher.updateObject(COMMAND, MathHelper.clamp_int(command, 0, 2));
        aiSit.setSitting(command == 2);
    }

    public boolean orderedToSit() {
        return getCommand() == 2;
    }

    @Override
    public boolean shouldFollow() {
        return getCommand() == 1 && riddenByEntity == null;
    }

    public boolean isMouthOpen() {
        return getHeldItem() != null;
    }

    private boolean shouldWander() {
        if (riddenByEntity != null) return false;
        if (!isTamed()) return true;
        int command = getCommand();
        if (command == 2) return false;
        EntityLivingBase owner = getOwner();
        return command == 0 || command == 1 && owner != null && getDistanceToEntity(owner) < 10;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (dataWatcher.getWatchableObjectInt(ATTACK_TICK) == 0 && biteProgress == 0)
            dataWatcher.updateObject(ATTACK_TICK, 5);
        return true;
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.cosmawSpawnRolls <= 1 || rand.nextInt(MobConfig.cosmawSpawnRolls) == 0)
            && !worldObj.isAirBlock(x, y - 1, z)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    @Override
    protected boolean canDespawn() {
        return !isTamed() && !hasCustomNameTag();
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.cosmaw.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.cosmaw.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.COSMAW_SPAWN_EGG);
    }

    /** A chorus fruit at most, more with looting: Et Futurum's, as 1.7.10 has none. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        int count = rand.nextInt(2) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
        Object chorus = net.minecraft.item.Item.itemRegistry.getObject("etfuturum:chorus_fruit");
        if (count > 0 && chorus instanceof net.minecraft.item.Item) dropItem((net.minecraft.item.Item) chorus, count);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() == Items.name_tag && held.hasDisplayName()) return false;
        if (food(held) && getHeldItem() == null) {
            if (!worldObj.isRemote) {
                ItemStack one = held.copy();
                one.stackSize = 1;
                if (!player.capabilities.isCreativeMode && --held.stackSize <= 0)
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                setCurrentItemOrArmor(0, one);
                fishThrowerId = player.getUniqueID();
            }
            return true;
        }
        if (super.interact(player)) return true;
        if (!isTamed() || !func_152114_e(player) || isChild()) return false;
        if (worldObj.isRemote) return true;
        setCommand((getCommand() + 1) % 3);
        player.addChatMessage(
            new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
        return true;
    }

    /** It holds its rider in its claws, hanging below it, bobbing with its swim. */
    @Override
    public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        float bob = (float) (Math.sin(limbSwing * .7F) * limbSwingAmount * .0625 * 1.6F
            - limbSwingAmount * .0625F * 1.6F);
        riddenByEntity.setPosition(posX, posY - bob + getMountedYOffset() + riddenByEntity.getYOffset(), posZ);
    }

    /** Alex's Mobs' seat, its feet 1.05 below the cosmaw's, plus vanilla's half block for a rider who stands. */
    @Override
    public double getMountedYOffset() {
        return .3 + .5 - height * .75;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public void applyEntityCollision(Entity entity) {
        if (isTamed() && entity instanceof EntityLivingBase && func_152114_e((EntityLivingBase) entity)) return;
        super.applyEntityCollision(entity);
    }

    private int[] ground(int x, int z) {
        int y = MathHelper.floor_double(posY);
        while (y < 256 && worldObj.getBlock(x, y, z)
            .getMaterial()
            .isLiquid()) y++;
        while (y > 1 && worldObj.isAirBlock(x, y, z)) y--;
        return new int[] { x, y, z };
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevOpenProgress = openProgress;
        prevClutchProgress = clutchProgress;
        prevBiteProgress = biteProgress;
        prevCosmawPitch = getCosmawPitch();
        openProgress = MathHelper.clamp_float(openProgress + (isMouthOpen() ? 1 : -1), 0, 5);
        clutchProgress = MathHelper.clamp_float(clutchProgress + (riddenByEntity != null ? 1 : -1), 0, 5);
        int attackTick = dataWatcher.getWatchableObjectInt(ATTACK_TICK);
        if (attackTick > 0) {
            if (biteProgress < 5) biteProgress = Math.min(5, biteProgress + 2);
            else if (!worldObj.isRemote) {
                EntityLivingBase target = getAttackTarget();
                if (target != null && getDistanceToEntity(target) < 3.3) {
                    // An untamed cosmaw eats the fish whole.
                    if (target instanceof EntityCosmicCod && !isTamed()) ((EntityCosmicCod) target).eaten = true;
                    target.attackEntityFrom(DamageSource.causeMobDamage(this), 1);
                }
                dataWatcher.updateObject(ATTACK_TICK, attackTick - 1);
            }
        } else if (biteProgress > 0) biteProgress--;
        if (worldObj.isRemote) return;
        // Its pitch leans with its climb and dive.
        float pitch = getCosmawPitch();
        Entities.syncAngle(this, COSMAW_PITCH, pitch + .6F * (pitch - (float) Math.toDegrees(motionY)) - pitch);
        eatHeldItem();
        carryRider();
    }

    /** What it holds it eats after a second and a half, healing; a thrower's cosmic cod may tame it. */
    private void eatHeldItem() {
        ItemStack held = getHeldItem();
        if (held == null) {
            heldItemTime = 0;
            return;
        }
        if (++heldItemTime <= 30 || !food(held)) return;
        heldItemTime = 0;
        heal(4);
        playSound("random.eat", getSoundVolume(), getSoundPitch());
        if (fishThrowerId != null && !isTamed()) {
            if (rand.nextFloat() < .3F) {
                setTamed(true);
                setCommand(1);
                func_152115_b(fishThrowerId.toString());
                worldObj.setEntityState(this, (byte) 7);
            } else worldObj.setEntityState(this, (byte) 6);
        }
        if (--held.stackSize <= 0) setCurrentItemOrArmor(0, null);
    }

    /** Carrying someone, it heads back to the last solid ground it saw and lets them down there. */
    private void carryRider() {
        if (ticksExisted % 100 == 0 || lastSafePosition == null) {
            int[] ground = ground(MathHelper.floor_double(posX), MathHelper.floor_double(posZ));
            if (ground[1] > 1) lastSafePosition = ground;
        }
        if (riddenByEntity == null) return;
        // Caught just over the ground, its rider is safe already: down they go, rather than hang below it in the
        // ground while it flies back to the last ground it noted. Alex's Mobs carries them on.
        int[] below = ground(MathHelper.floor_double(posX), MathHelper.floor_double(posZ));
        if (below[1] > 1 && riddenByEntity.boundingBox.minY - (below[1] + 1) < 1.5) {
            riddenByEntity.mountEntity(null);
            return;
        }
        if (lastSafePosition == null) {
            if (posY < 0) motionY += .75;
            else if (posY < 80) motionY += .1F;
            return;
        }
        double sx = lastSafePosition[0] + .5, sy = lastSafePosition[1] + .5, sz = lastSafePosition[2] + .5,
            distance = getDistanceSq(sx, sy, sz);
        float speed = posY < -40 ? 3 : .8F;
        if (isCollidedVertically && distance > 14) {
            if (rand.nextInt(50) == 0) stuckRot = (stuckRot + 90) % 360;
            double angle = Math.toRadians(stuckRot);
            getNavigatorWish(posX + 2 * Math.sin(angle), posY + 2, posZ - 2 * Math.cos(angle), speed);
        } else if (lastSafePosition[1] > posY + 2.3F) getNavigatorWish(posX, posY + 2, posZ, speed);
        else getNavigatorWish(lastSafePosition[0], lastSafePosition[1] + 2, lastSafePosition[2], speed);
        int[] under = ground(MathHelper.floor_double(posX), MathHelper.floor_double(posZ));
        if (distance < 7 && under[1] > 1) riddenByEntity.mountEntity(null);
    }

    private double wishX, wishY, wishZ, wishSpeed;
    private boolean wishing;

    private void getNavigatorWish(double x, double y, double z, double speed) {
        wishX = x;
        wishY = y;
        wishZ = z;
        wishSpeed = speed;
        wishing = true;
    }

    /** It flies without falling. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote) {
            double drag = isInWater() ? .8 : .91;
            AirTravel.travel(this, drag, drag);
        }
        MobLocomotion.updateHorizontalGait(this);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Command", getCommand());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setCommand(tag.getInteger("Command"));
    }

    /** Carrying its rider home: the way it worked out in its tick, flown here so the motor drives it. */
    private static final class CarryGoal extends ModernGoal<EntityCosmaw> {

        CarryGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.riddenByEntity != null && mob.wishing;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!mob.wishing) return;
            moveControl().setWantedPosition(mob.wishX, mob.wishY, mob.wishZ, mob.wishSpeed);
            mob.wishing = false;
        }
    }

    /** Alex's Mobs' cosmaw {@code AIAttack}: it flies at its target and bites within three blocks. */
    private static final class AttackGoal extends ModernGoal<EntityCosmaw> {

        AttackGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive();
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            if (mob.getDistanceToEntity(target) < 3 * (mob.isChild() ? .5 : 1)) mob.attackEntityAsMob(target);
            else navigation().moveTo(target, 1.0D);
        }
    }

    /**
     * Alex's Mobs' cosmaw {@code AIPickupOwner}: when its owner falls more than four blocks it flies under them,
     * blinking beneath them if they are far or in the void, and catches them.
     */
    private static final class PickupOwnerGoal extends ModernGoal<EntityCosmaw> {

        private EntityLivingBase owner;

        PickupOwnerGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase found = mob.getOwner();
            if (!mob.isTamed() || found == null
                || mob.orderedToSit()
                || found.ridingEntity != null
                || found.onGround
                || found.fallDistance <= 4) return false;
            owner = found;
            return true;
        }

        @Override
        public void tick() {
            if (owner == null) return;
            double distance = mob.getDistanceToEntity(owner);
            if (distance < 3 || owner.posY <= -50) {
                owner.fallDistance = 0;
                owner.mountEntity(mob);
            } else if (distance > 100 || owner.posY <= -20)
                mob.setPositionAndUpdate(owner.posX, owner.posY - 1, owner.posZ);
            else navigation().moveTo(owner, 1 + Math.min(distance * .3, 3));
        }
    }

    /** Alex's Mobs' cosmaw {@code RandomFlyGoal}: now and then it flies five to fifteen blocks off, over the ground. */
    private static final class RandomFlyGoal extends ModernGoal<EntityCosmaw> {

        private int[] target;

        RandomFlyGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!navigation().isDone() || !mob.shouldWander()
                || mob.getAttackTarget() != null
                || random().nextInt(4) != 0) return false;
            target = pick();
            return target != null;
        }

        private int[] pick() {
            float radius = 5 + random().nextInt(10), neg = random().nextBoolean() ? 1 : -1;
            float angle = (float) Math.toRadians(mob.rotationYaw) + 3.15F * random().nextFloat() * neg;
            int x = MathHelper.floor_double(mob.posX + radius * MathHelper.sin((float) Math.PI + angle)),
                z = MathHelper.floor_double(mob.posZ + radius * MathHelper.cos(angle));
            int[] ground = mob.ground(x, z);
            ground[1] += ground[1] <= 1 ? 70 + random().nextInt(4) : 2 + random().nextInt(2);
            return BirdFlight.clearLine(mob, ground[0] + .5, ground[1] + 1.5, ground[2] + .5) ? ground : null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && mob.shouldWander() && mob.getAttackTarget() == null;
        }

        @Override
        public void stop() {
            target = null;
        }

        @Override
        public void tick() {
            if (target == null) return;
            double x = target[0] + .5, y = target[1] + .5, z = target[2] + .5;
            moveControl().setWantedPosition(x, y, z, 1.0D);
            if (mob.getDistanceSq(x, y, z) < 4 || mob.isCollidedHorizontally) target = null;
        }
    }
}

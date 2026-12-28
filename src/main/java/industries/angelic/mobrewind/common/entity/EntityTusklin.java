/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIHurtByTargetNotBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIPanicBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' tusklin: a woolly tundra boar that charges players and gores and flings what it fights; brown mushrooms
 * pacify it and heal it, red ones breed it. Saddled it can be ridden, charging ahead wherever its rider looks and
 * trampling what it runs into, until it bucks them off after three seconds, or eight in pig shoes.
 */
public final class EntityTusklin extends EntityAnimal implements IAnimatedEntity, DismountPosition {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' tusklin goals. Ridden, its rider steers it. */
    public static final Behavior<EntityTusklin> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityTusklin>targetSelector()
                .add(1, "hurtBy", p -> new AnimalAIHurtByTargetNotBaby<>(p, NAV, true))
                .add(
                    2,
                    "players",
                    p -> new TargetGoals.NearestAttackable<>(
                        p,
                        NAV,
                        EntityPlayer.class,
                        100,
                        true,
                        false,
                        player -> true) {

                        @Override
                        protected boolean canAttack(EntityLivingBase target) {
                            return super.canAttack(target) && mob.angryAt(target);
                        }
                    })
                .build(),
            ModernGoals.<EntityTusklin>goalSelector()
                .add(1, "float", p -> new FloatGoal<>(p, NAV))
                .add(2, "meleeNearby", p -> new MeleeNearby(p, NAV, 15, 1.25D))
                .add(3, "ride", p -> new Ridden(p, NAV))
                .add(4, "panicBaby", p -> new AnimalAIPanicBaby<>(p, NAV, 1.25D))
                .add(5, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                .add(6, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.1D))
                .add(7, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 120, .6D, 14, 7))
                .add(8, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 15.0F))
                .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls()))
        .walk(WalkProfile.NATURAL)
        .rotationOwnedByMobWhile(EntityTusklin::playerRidden)
        .build();

    public static final Animation ANIMATION_RUT = Animation.create(26);
    public static final Animation ANIMATION_GORE_L = Animation.create(25);
    public static final Animation ANIMATION_GORE_R = Animation.create(25);
    public static final Animation ANIMATION_FLING = Animation.create(15);
    public static final Animation ANIMATION_BUCK = Animation.create(15);
    private static final Animation[] ANIMATIONS = { ANIMATION_RUT, ANIMATION_GORE_L, ANIMATION_GORE_R, ANIMATION_FLING,
        ANIMATION_BUCK };
    private static final int SADDLED = 20, PASSIVE_TICKS = 21, SHOES = 22;

    private Animation animation = NO_ANIMATION;
    private int animationTick, ridingTime;
    private Entity toLaunch;

    public EntityTusklin(World world) {
        super(world);
        setSize(2.2F, 1.9F);
        stepHeight = 1.1F;
    }

    /** What pacifies it: brown mushrooms. */
    public static boolean mushroom(ItemStack stack) {
        return stack != null && stack.getItem() == Item.getItemFromBlock(Blocks.brown_mushroom);
    }

    /** What it breeds on: red mushrooms. */
    public static boolean breedingFood(ItemStack stack) {
        return stack != null && stack.getItem() == Item.getItemFromBlock(Blocks.red_mushroom);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(SADDLED, (byte) 0);
        dataWatcher.addObject(PASSIVE_TICKS, 0);
        dataWatcher.addObjectByDataType(SHOES, 5);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(40);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.9);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(9);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public boolean isSaddled() {
        return dataWatcher.getWatchableObjectByte(SADDLED) != 0;
    }

    public void setSaddled(boolean saddled) {
        dataWatcher.updateObject(SADDLED, (byte) (saddled ? 1 : 0));
    }

    /** Alex's Mobs saves 1200 per brown mushroom without counting down. Any positive value pacifies it. */
    public int getPassiveTicks() {
        return dataWatcher.getWatchableObjectInt(PASSIVE_TICKS);
    }

    private void setPassiveTicks(int ticks) {
        dataWatcher.updateObject(PASSIVE_TICKS, ticks);
    }

    /** The pig shoes it wears, or null. */
    public ItemStack getShoes() {
        return dataWatcher.getWatchableObjectItemStack(SHOES);
    }

    public void setShoes(ItemStack shoes) {
        dataWatcher.updateObject(SHOES, shoes);
        dataWatcher.setObjectWatched(SHOES);
    }

    private boolean shod() {
        ItemStack shoes = getShoes();
        return shoes != null && shoes.getItem() == ModItems.PIGSHOES;
    }

    /** A player rides it, saddled. */
    public boolean playerRidden() {
        return isSaddled() && riddenByEntity instanceof EntityPlayer;
    }

    /**
     * Players it goes for: one that hurt it, or any while it isn't pacified and they hold no brown mushroom.
     */
    public boolean angryAt(EntityLivingBase target) {
        if (!(target instanceof EntityPlayer)) return true;
        return target == getAITarget() || getPassiveTicks() <= 0 && !mushroom(target.getHeldItem());
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return breedingFood(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityTusklin(worldObj);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack stack = player.getCurrentEquippedItem();
        if (stack != null && stack.getItem() == Items.name_tag && stack.hasDisplayName()) return false;
        Item item = stack == null ? null : stack.getItem();
        if (item == Items.saddle && !isSaddled() && !isChild()) {
            if (!worldObj.isRemote) {
                setSaddled(true);
                consume(player, stack);
            }
            return true;
        }
        if (item == ModItems.PIGSHOES && getShoes() == null && !isChild()) {
            if (!worldObj.isRemote) {
                ItemStack one = stack.copy();
                one.stackSize = 1;
                setShoes(one);
                consume(player, stack);
            }
            return true;
        }
        if (mushroom(stack) && (getPassiveTicks() <= 0 || getHealth() < getMaxHealth())) {
            if (!worldObj.isRemote) {
                heal(6);
                setPassiveTicks(getPassiveTicks() + 1200);
                consume(player, stack);
            }
            return true;
        }
        if (super.interact(player)) return true;
        if (!isBreedingItem(stack) && !player.isSneaking()
            && !isChild()
            && isSaddled()
            && animation != ANIMATION_BUCK
            && riddenByEntity == null) {
            if (!worldObj.isRemote) player.mountEntity(this);
            return true;
        }
        return false;
    }

    private static void consume(EntityPlayer player, ItemStack stack) {
        if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (animation == NO_ANIMATION) {
            int pick = rand.nextInt(3);
            startAnimation(pick == 0 ? ANIMATION_FLING : pick == 1 ? ANIMATION_GORE_L : ANIMATION_GORE_R);
        }
        return true;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote) serverTick();
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    @Override
    public Vec3 dismountPosition(EntityLivingBase rider) {
        return rider == toLaunch && isEntityAlive() ? Vec3.createVectorHelper(posX, posY + getEyeHeight() + 1, posZ)
            : null;
    }

    private void serverTick() {
        if (toLaunch != null) {
            Entity rider = toLaunch;
            if (rider == riddenByEntity && rider.ridingEntity == this && rider.isEntityAlive() && isEntityAlive()) {
                rider.mountEntity(null);
                if (rider.ridingEntity == null && rider instanceof EntityLivingBase) {
                    double strength = (shod() ? .4 : .9) * (1
                        - ((EntityLivingBase) rider).getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                            .getAttributeValue());
                    if (strength > 0) ModernKnockback.toss(this, (EntityLivingBase) rider, 0, strength, strength);
                }
            }
            toLaunch = null;
        }
        if (animation == ANIMATION_BUCK && animationTick >= 5 && playerRidden()) toLaunch = riddenByEntity;
        if (riddenByEntity != null) {
            if (++ridingTime >= (shod() ? 160 : 60) && animation != ANIMATION_BUCK) startAnimation(ANIMATION_BUCK);
        } else ridingTime = 0;
        if (ridingTime > 0 && motionX * motionX + motionZ * motionZ > .1) {
            for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(1, 1, 1))) {
                EntityLivingBase other = (EntityLivingBase) o;
                if (other == this || other instanceof EntityTusklin || other == riddenByEntity) continue;
                other.attackEntityFrom(DamageSource.causeMobDamage(this), 4 + rand.nextFloat() * 3);
                if (other.onGround) {
                    double dx = other.posX - posX, dz = other.posZ - posZ, square = Math.max(dx * dx + dz * dz, .001);
                    other.addVelocity(dx / square * .5, .5, dz / square * .5);
                }
            }
            stepHeight = 2;
        } else stepHeight = 1.1F;
        EntityLivingBase target = getAttackTarget();
        // A player can show or feed a mushroom during the windup. The last attacker is still fair game.
        if (target != null && !angryAt(target)) {
            setAttackTarget(null);
            target = null;
        }
        if (target != null && canEntityBeSeen(target)
            && getDistanceToEntity(target) < target.width + width + 1.8F
            && animationTick == 6) {
            float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
            if (animation == ANIMATION_FLING) gore(target, damage, .9F, 0);
            else if (animation == ANIMATION_GORE_L) gore(target, damage, .5F, -90);
            else if (animation == ANIMATION_GORE_R) gore(target, damage, .5F, 90);
        }
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        if (animation == ANIMATION_RUT && animationTick == 23
            && worldObj.getBlock(x, y - 1, z) == Blocks.grass
            && rand.nextInt(3) == 0) {
            boolean grief = Entities.mayGrief(this);
            if (grief && isChild()
                && worldObj.getBlock(x, y, z)
                    .isReplaceable(worldObj, x, y, z)
                && rand.nextInt(3) == 0) {
                worldObj.setBlock(x, y, z, Blocks.brown_mushroom);
                playSound("dig.grass", getSoundVolume(), getSoundPitch());
            }
            worldObj.playAuxSFX(2001, x, y - 1, z, Block.getIdFromBlock(Blocks.grass));
            if (grief) worldObj.setBlock(x, y - 1, z, Blocks.dirt, 0, 2);
            heal(5);
        }
        if (animation == NO_ANIMATION && rand.nextInt(isChild() ? 140 : 70) == 0
            && (getAITarget() == null || getDistanceToEntity(getAITarget()) > 30)
            && worldObj.getBlock(x, y - 1, z) == Blocks.grass
            && rand.nextInt(3) == 0) startAnimation(ANIMATION_RUT);
    }

    /** Hurts it and knocks it back, to the side by {@code angle} degrees. */
    private void gore(EntityLivingBase target, float damage, float strength, float angle) {
        target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        float rot = (float) Math.toRadians(rotationYaw + angle);
        ModernKnockback.apply(target, -MathHelper.sin(rot), MathHelper.cos(rot), strength);
    }

    /** Ridden by a player, it charges along their heading, a little to either side as they strafe. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote || !playerRidden()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        EntityPlayer rider = (EntityPlayer) riddenByEntity;
        rotationYaw = prevRotationYaw = rider.rotationYaw;
        rotationPitch = rider.rotationPitch * .25F;
        renderYawOffset = rotationYawHead = rotationYaw;
        setSprinting(true);
        setAIMoveSpeed((float) getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
        super.moveEntityWithHeading(rider.moveStrafing * .15F, 1);
    }

    @Override
    public double getMountedYOffset() {
        double bob = Math.abs(Math.sin(limbSwing * .7) * limbSwingAmount * .1);
        double lift = 0;
        if (animation == ANIMATION_FLING) lift = -.1 * Math.max(0, 3 - Math.abs(animationTick - 3));
        if (animation == ANIMATION_BUCK) {
            // The fourth and fifth frames share the peak before the rider is thrown.
            lift = .16 * Math.max(0, Math.min(animationTick, 9 - animationTick));
        }
        return height - .3 + bob + lift;
    }

    @Override
    public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        float radius = .4F;
        if (animation == ANIMATION_GORE_L || animation == ANIMATION_GORE_R)
            radius -= animationTick <= 4 ? animationTick * .1F : -.4F + Math.min(animationTick - 4, 4) * .1F;
        if (animation == ANIMATION_BUCK) radius -= animationTick < 5 ? animationTick * .1F
            : animationTick < 10 ? .4F - (animationTick - 5) * .1F : 0;
        float angle = (float) Math.toRadians(renderYawOffset);
        riddenByEntity.setPosition(
            posX + radius * MathHelper.sin((float) Math.PI + angle),
            posY + getMountedYOffset() + MobLocomotion.riderOffset(riddenByEntity),
            posZ + radius * MathHelper.cos(angle));
    }

    @Override
    protected void dropEquipment(boolean hitByPlayer, int looting) {
        if (isSaddled()) dropItem(Items.saddle, 1);
        if (getShoes() != null) entityDropItem(getShoes(), 0);
        setSaddled(false);
        setShoes(null);
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        int pork = 3 + rand.nextInt(4) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
        dropItem(isBurning() ? Items.cooked_porkchop : Items.porkchop, pork);
        int snow = rand.nextInt(2) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
        if (snow > 0) dropItem(Items.snowball, snow);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.tusklin.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.tusklin.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        return (MobConfig.tusklinSpawnRolls <= 1 || rand.nextInt(MobConfig.tusklinSpawnRolls) == 0)
            && super.getCanSpawnHere();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (getShoes() != null) tag.setTag("ShoeItem", getShoes().writeToNBT(new NBTTagCompound()));
        tag.setInteger("PassiveTicks", getPassiveTicks());
        tag.setBoolean("Saddle", isSaddled());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setSaddled(tag.getBoolean("Saddle"));
        setPassiveTicks(tag.getInteger("PassiveTicks"));
        if (tag.hasKey("ShoeItem")) setShoes(ItemStack.loadItemStackFromNBT(tag.getCompoundTag("ShoeItem")));
    }

    private void startAnimation(Animation next) {
        AnimationHandler.INSTANCE.sendAnimationMessage(this, next);
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation animation) {
        this.animation = animation;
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
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    /**
     * Alex's Mobs' {@code AnimalAIMeleeNearby}: gores its target once within 3 blocks plus both widths, chasing it no
     * further than 15 blocks from where the fight began and going back there after. Flags: move.
     */
    static final class MeleeNearby extends ModernGoal<EntityTusklin> {

        private final int range;
        private final double speed;
        private double startX, startY, startZ;

        MeleeNearby(String path, NavProfile nav, int range, double speed) {
            super(path, nav);
            this.range = range;
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive() && mob.riddenByEntity == null;
        }

        @Override
        public void start() {
            startX = MathHelper.floor_double(mob.posX) + .5;
            startY = MathHelper.floor_double(mob.boundingBox.minY) - .5;
            startZ = MathHelper.floor_double(mob.posZ) + .5;
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            if (mob.getDistanceToEntity(target) < 3 + mob.width + target.width) {
                mob.attackEntityAsMob(target);
                lookControl().setLookAt(target, 30, 30);
                moveControl().face(
                    (float) Math.toDegrees(Math.atan2(target.posZ - mob.posZ, target.posX - mob.posX)) - 90,
                    mob.rotationPitch);
            } else if (mob.getDistanceSq(startX, startY, startZ) < range * range) navigation().moveTo(target, speed);
            else navigation().moveTo(startX, startY + 1, startZ, .4 + speed);
        }

        @Override
        public void stop() {
            navigation().stop();
        }
    }

    /**
     * Alex's Mobs' {@code TameableAIRide}: under a player it stops pathing and forgets its target, holding its
     * movement and gaze for its rider. Flags: move, look.
     */
    static final class Ridden extends ModernGoal<EntityTusklin> {

        Ridden(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.playerRidden()) return true;
            mob.setSprinting(false);
            return false;
        }

        @Override
        public void tick() {
            navigation().stop();
            mob.setAttackTarget(null);
        }

        @Override
        public void stop() {
            mob.setSprinting(false);
        }
    }
}

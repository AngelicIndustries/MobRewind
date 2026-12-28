/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDeadBush;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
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
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.HerdPanic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIHerdPanic;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' gelada monkey: a highland grazer in troops of a dozen. Monkeys groom each other; leaders, bigger and
 * maned, square off, beating their chests, until one gives up. Hit, a monkey and its troop fight back. Fed wheat, it
 * and a few others clear the grass and ferns about them. It breeds on dead bushes.
 */
public final class EntityGeladaMonkey extends EntityAnimal implements IAnimatedEntity, HerdPanic {

    /** It keeps out of water, as Alex's Mobs' gelada does with a water path malus. */
    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' gelada monkey goals. */
    public static final Behavior<EntityGeladaMonkey> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityGeladaMonkey>targetSelector()
                .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, true, EntityGeladaMonkey.class))
                .add(
                    2,
                    "leaderFight",
                    p -> new TargetGoals.NearestAttackable<>(
                        p,
                        NAV,
                        EntityGeladaMonkey.class,
                        70,
                        false,
                        false,
                        (EntityGeladaMonkey other) -> other.isLeader() && other.leaderFightTime == 0) {

                        @Override
                        public boolean canUse() {
                            return mob.isLeader() && mob.leaderFightTime == 0 && super.canUse();
                        }
                    })
                .build(),
            ModernGoals.<EntityGeladaMonkey>goalSelector()
                .add(0, "float", p -> new FloatGoal<>(p, NAV))
                .add(1, "melee", p -> new Melee(p, NAV))
                .add(2, "clearGrass", p -> new ClearGrass(p, NAV))
                .add(3, "herdPanic", p -> new AnimalAIHerdPanic<>(p, NAV, 1.5D))
                .add(4, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.1D))
                .add(5, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                .add(6, "tempt", p -> new TemptGoal<>(p, NAV, 1.0D, EntityGeladaMonkey::tempting, false))
                .add(7, "groom", p -> new Groom(p, NAV))
                .add(8, "stroll", p -> new RandomStrollGoal<>(p, NAV, 1.0D, 120))
                .add(9, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .add(10, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls(EntityGeladaMonkey::isStill)))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final Animation ANIMATION_SWIPE_R = Animation.create(13);
    public static final Animation ANIMATION_SWIPE_L = Animation.create(13);
    public static final Animation ANIMATION_GROOM = Animation.create(35);
    public static final Animation ANIMATION_CHEST = Animation.create(35);
    private static final Animation[] ANIMATIONS = { ANIMATION_SWIPE_R, ANIMATION_SWIPE_L, ANIMATION_GROOM,
        ANIMATION_CHEST };
    private static final int FLAGS = 20, GRASS_TIME = 21;
    private static final int LEADER = 1, SITTING = 2, AGGRO = 4;

    public float prevSitProgress, sitProgress;
    public int groomerId = -1;
    private int sittingTime, maxSitTime, leaderFightTime, revengeCooldown;
    private boolean spedUp;
    private Animation animation = NO_ANIMATION;
    private int animationTick;

    public EntityGeladaMonkey(World world) {
        super(world);
        setSize(1.2F, 1.2F);
    }

    /** What it breeds on: dead bushes. */
    public static boolean breedingFood(ItemStack stack) {
        return stack != null && stack.getItem() == Item.getItemFromBlock(Blocks.deadbush);
    }

    /** What sets it and its troop clearing grass: wheat. */
    public static boolean clearingFood(ItemStack stack) {
        return stack != null && stack.getItem() == Items.wheat;
    }

    public static boolean tempting(ItemStack stack) {
        return breedingFood(stack) || clearingFood(stack);
    }

    /** Grass, ferns and dead bushes, which it clears. */
    public static boolean grass(Block block) {
        return block instanceof BlockTallGrass || block instanceof BlockDeadBush || block == Blocks.double_plant;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(GRASS_TIME, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(18);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(4);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 10;
    }

    private boolean flag(int mask) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & mask) != 0;
    }

    private void flag(int mask, boolean value) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? flags | mask : flags & ~mask));
    }

    public boolean isLeader() {
        return flag(LEADER) && !isChild();
    }

    public void setLeader(boolean leader) {
        flag(LEADER, leader);
    }

    public boolean isSitting() {
        return flag(SITTING);
    }

    public void setSitting(boolean sitting) {
        flag(SITTING, sitting);
    }

    /** Sitting or beating its chest it stays put, as Alex's Mobs' {@code travel} holds it. */
    public boolean isStill() {
        return isSitting() || animation == ANIMATION_CHEST;
    }

    public boolean isAggro() {
        return flag(AGGRO);
    }

    public int getClearGrassTime() {
        return dataWatcher.getWatchableObjectInt(GRASS_TIME);
    }

    public void setClearGrassTime(int ticks) {
        dataWatcher.updateObject(GRASS_TIME, ticks);
    }

    /** Calves are half size and leaders a little bigger. */
    public float getGeladaScale() {
        return isChild() ? .5F : isLeader() ? 1.15F : 1;
    }

    public boolean canBeGroomed() {
        return groomerId == -1;
    }

    public boolean shouldStopBeingGroomed() {
        EntityLivingBase target = getAttackTarget();
        return target != null && target.isEntityAlive() || isInLove() || revengeCooldown > 0;
    }

    @Override
    public boolean canPanic() {
        return getAITarget() instanceof EntityGeladaMonkey && rand.nextInt(3) == 0;
    }

    @Override
    public void onPanic() {}

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return breedingFood(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityGeladaMonkey baby = new EntityGeladaMonkey(worldObj);
        baby.setLeader(rand.nextBoolean());
        return baby;
    }

    /** Alex's Mobs' troop: the first of a group leads, and so does each one in two after the fourth. */
    private static final class Troop implements IEntityLivingData {

        int size;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        if (data instanceof Troop) {
            Troop troop = (Troop) data;
            setLeader(troop.size == 0 || troop.size > 4 && rand.nextBoolean());
            troop.size++;
        } else setLeader(rand.nextInt(4) == 0);
        IEntityLivingData result = super.onSpawnWithEgg(data);
        if (data == null) {
            Troop troop = new Troop();
            troop.size = 1;
            return troop;
        }
        return result;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (super.interact(player)) return true;
        ItemStack stack = player.getCurrentEquippedItem();
        if (!clearingFood(stack) || getClearGrassTime() != 0) return false;
        if (!worldObj.isRemote) {
            if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            eatGrassWithBuddies(3 + rand.nextInt(2));
        }
        return true;
    }

    /** It and up to {@code others} monkeys within 15 blocks clear grass for 15 to 30 seconds. */
    public void eatGrassWithBuddies(int others) {
        int ticks = 300 + rand.nextInt(300);
        setClearGrassTime(ticks);
        int count = 0;
        for (Object o : worldObj.getEntitiesWithinAABB(EntityGeladaMonkey.class, boundingBox.expand(15, 15, 15))) {
            EntityGeladaMonkey other = (EntityGeladaMonkey) o;
            if (count < others && other != this && !other.shouldStopBeingGroomed()) {
                count++;
                other.setClearGrassTime(ticks);
            }
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && source.getEntity() instanceof EntityGeladaMonkey) revengeCooldown = 10 + rand.nextInt(30);
        return hurt;
    }

    @Override
    public boolean attackEntityAsMob(net.minecraft.entity.Entity target) {
        if (animation == NO_ANIMATION) swipe();
        return true;
    }

    private void swipe() {
        startAnimation(rand.nextBoolean() ? ANIMATION_SWIPE_L : ANIMATION_SWIPE_R);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        prevSitProgress = sitProgress;
        sitProgress = MathHelper.clamp_float(sitProgress + (isSitting() ? 1 : -1), 0, 5);
        if (!worldObj.isRemote) serverTick();
        if (isAggro() != spedUp) {
            spedUp = isAggro();
            setSprinting(spedUp);
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(spedUp ? .31 : .25);
        }
        if (getClearGrassTime() != 0 && !worldObj.isRemote)
            setClearGrassTime(getClearGrassTime() - Integer.signum(getClearGrassTime()));
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    private void serverTick() {
        if (revengeCooldown > 0) revengeCooldown--;
        if (isSitting() && ++sittingTime > maxSitTime) {
            setSitting(false);
            sittingTime = 0;
            maxSitTime = 75 + rand.nextInt(50);
        }
        if (motionX * motionX + motionY * motionY + motionZ * motionZ < .03 && animation == NO_ANIMATION
            && !isSitting()
            && rand.nextInt(500) == 0) {
            sittingTime = 0;
            maxSitTime = 200 + rand.nextInt(550);
            setSitting(true);
        }
        EntityLivingBase target = getAttackTarget();
        if (isSitting() && (target != null || isInLove())) setSitting(false);
        if (target != null && (animation == ANIMATION_SWIPE_L || animation == ANIMATION_SWIPE_R)
            && animationTick == 7
            && canEntityBeSeen(target)
            && getDistanceToEntity(target) < height + target.height + 1) {
            ModernKnockback.pullBeforeHit(this, target, .4);
            float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue();
            if (isLeader() && target instanceof EntityGeladaMonkey && ((EntityGeladaMonkey) target).isLeader()) {
                EntityGeladaMonkey rival = (EntityGeladaMonkey) target;
                rival.setAttackTarget(this);
                rival.leaderFightTime = leaderFightTime;
                damage = 0;
            }
            target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
        }
        flag(AGGRO, target != null && target.isEntityAlive());
        if (isAggro() && isLeader() && target instanceof EntityGeladaMonkey) {
            EntityGeladaMonkey rival = (EntityGeladaMonkey) target;
            if (rival.isLeader()) leaderFightTime++;
            if (leaderFightTime < 10 && rand.nextInt(5) == 0 && animation == NO_ANIMATION)
                startAnimation(ANIMATION_CHEST);
            if (Math.max(leaderFightTime, rival.leaderFightTime) >= 250) {
                endFight();
                rival.endFight();
            }
        }
        if (leaderFightTime < 0) leaderFightTime++;
    }

    /** Gives up the fight, and won't start another for 25 to 125 seconds. */
    private void endFight() {
        leaderFightTime = -500 - rand.nextInt(2000);
        setAttackTarget(null);
        setRevengeTarget(null);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.gelada_monkey.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.gelada_monkey.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        return (MobConfig.geladaMonkeySpawnRolls <= 1 || rand.nextInt(MobConfig.geladaMonkeySpawnRolls) == 0)
            && super.getCanSpawnHere();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Leader", flag(LEADER));
        tag.setInteger("GrassTime", getClearGrassTime());
        tag.setInteger("FightTime", leaderFightTime);
        tag.setBoolean("MonkeySitting", isSitting());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setLeader(tag.getBoolean("Leader"));
        setClearGrassTime(tag.getInteger("GrassTime"));
        leaderFightTime = tag.getInteger("FightTime");
        setSitting(tag.getBoolean("MonkeySitting"));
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

    /** Alex's Mobs' {@code MeleeAttackGoal(1.5, true)}, reaching 1.5 further, held off after another monkey hit it. */
    static final class Melee extends MeleeAttackGoal<EntityGeladaMonkey> {

        Melee(String path, NavProfile nav) {
            super(path, nav, 1.5D, true);
        }

        @Override
        public boolean canUse() {
            return mob.revengeCooldown <= 0 && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return mob.revengeCooldown <= 0 && super.canContinueToUse();
        }

        @Override
        protected double getAttackReachSqr(EntityLivingBase target) {
            return super.getAttackReachSqr(target) + 1.5D;
        }
    }

    /**
     * Alex's Mobs' {@code AIClearGrass}: while set to clear grass it picks a tuft within 3 blocks of it and swipes it
     * away, dropping what it drops. Flags: move, look.
     */
    static final class ClearGrass extends ModernGoal<EntityGeladaMonkey> {

        private int x, y = -1, z;

        ClearGrass(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mob.getClearGrassTime() > 0 && pick();
        }

        @Override
        public boolean canContinueToUse() {
            return y >= 0 && mob.getClearGrassTime() > 0 && grass(mob.worldObj.getBlock(x, y, z));
        }

        /** The last of 15 tries at a column within 3 blocks, dropped down from 3 above to the first block. */
        private boolean pick() {
            y = -1;
            int cx = MathHelper.floor_double(mob.posX), cy = MathHelper.floor_double(mob.posY),
                cz = MathHelper.floor_double(mob.posZ);
            for (int i = 0; i < 15; i++) {
                int px = cx + random().nextInt(7) - 3, pz = cz + random().nextInt(7) - 3, py = cy + 3;
                while (py > 0 && mob.worldObj.isAirBlock(px, py, pz)) py--;
                if (grass(mob.worldObj.getBlock(px, py, pz))) {
                    x = px;
                    y = py;
                    z = pz;
                }
            }
            return y >= 0;
        }

        @Override
        public void tick() {
            if (y < 0) return;
            mob.setSitting(false);
            navigation().moveTo(x + .5, y + .5, z + .5, 1.4D);
            if (mob.getDistanceSq(x + .5, y + .5, z + .5) >= 3.4) return;
            if (mob.animation == NO_ANIMATION) mob.swipe();
            else if (mob.animationTick > 7 && mob.worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing")) mob.worldObj.func_147480_a(x, y, z, true);
        }

        @Override
        public void stop() {
            y = -1;
            navigation().stop();
        }
    }

    /**
     * Alex's Mobs' {@code GeladaAIGroom}: now and then it goes to the nearest monkey within 15 blocks no one else is
     * grooming, sits by it and grooms it for up to 10 seconds, healing half a heart every 2.5 seconds. Flags: move,
     * look.
     */
    static final class Groom extends ModernGoal<EntityGeladaMonkey> {

        private int groomTime, cooldown = 220;
        private EntityGeladaMonkey groomed;

        Groom(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 200 + random().nextInt(1000);
            groomed = null;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityGeladaMonkey.class, mob.boundingBox.expand(15, 15, 15))) {
                EntityGeladaMonkey other = (EntityGeladaMonkey) o;
                // Alex's Mobs asks whether the groomer itself can be groomed; the one it picks is what matters.
                if (other != mob && other.canBeGroomed()
                    && !other.shouldStopBeingGroomed()
                    && (groomed == null || mob.getDistanceToEntity(groomed) > mob.getDistanceToEntity(other)))
                    groomed = other;
            }
            return groomed != null;
        }

        @Override
        public boolean canContinueToUse() {
            return groomed != null && groomed.isEntityAlive()
                && !groomed.shouldStopBeingGroomed()
                && groomTime < 200
                && (groomed.groomerId == -1 || groomed.groomerId == mob.getEntityId());
        }

        @Override
        public void tick() {
            if (groomed == null) return;
            if (mob.getDistanceToEntity(groomed) < mob.width + .5F) {
                groomed.groomerId = mob.getEntityId();
                mob.setSitting(true);
                if (++groomTime % 50 == 0) mob.heal(1);
                if (mob.animation == NO_ANIMATION) mob.startAnimation(ANIMATION_GROOM);
                navigation().stop();
                lookControl().setLookAt(groomed, 30, 30);
                moveControl().face(
                    (float) Math.toDegrees(Math.atan2(groomed.posZ - mob.posZ, groomed.posX - mob.posX)) - 90,
                    mob.rotationPitch);
            } else {
                groomed.groomerId = -1;
                mob.setSitting(false);
                navigation().moveTo(groomed, 1.0D);
            }
        }

        @Override
        public void stop() {
            groomTime = 0;
            if (groomed != null && groomed.groomerId == mob.getEntityId()) groomed.groomerId = -1;
            groomed = null;
        }
    }
}

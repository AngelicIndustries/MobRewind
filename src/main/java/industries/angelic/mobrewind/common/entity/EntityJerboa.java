/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.AvoidEntityGoal;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.HopMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' jerboa: a long-eared desert hopper that comes out at night and naps by day. It shies from players
 * until befriended with an insect, and from cats and rattlesnakes always; it begs at a player holding seeds, and fed
 * them now and then gives that player Fleet Footed.
 */
public final class EntityJerboa extends EntityAnimal {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' jerboa goals. */
    public static final Behavior<EntityJerboa> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityJerboa>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "beg", p -> new Beg(p, NAV, 1.0D))
                    .add(2, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(
                        3,
                        "avoidPlayer",
                        p -> ModernGoals.onlyWhen(
                            mob -> !mob.isBefriended(),
                            new AvoidEntityGoal<>(p, NAV, EntityPlayer.class, 5.0F, 1.3D, 1.0D)))
                    .add(4, "avoidCat", p -> new AvoidEntityGoal<>(p, NAV, EntityOcelot.class, 9.0F, 1.3D, 1.0D))
                    .add(
                        6,
                        "avoidRattlesnake",
                        p -> new AvoidEntityGoal<>(p, NAV, EntityRattlesnake.class, 9.0F, 1.3D, 1.0D))
                    .add(7, "panic", p -> new PanicGoal<>(p, NAV, 1.1D))
                    .add(8, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 20, 1.0D, 10, 7))
                    .add(9, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 10.0F))
                    .add(10, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(EntityJerboa::isSleeping)))
        .walk(WalkProfile.NATURAL)
        .motor(HopMotor.bounding(EntityJerboa::mayHop, 15.0F, mob -> {}))
        .build();

    private static final int FLAGS = 20;
    private static final int JUMPING = 1, BEGGING = 2, SLEEPING = 4, BEFRIENDED = 8;

    public float prevJumpProgress, jumpProgress, prevReboundProgress, reboundProgress, prevBegProgress, begProgress,
        prevSleepProgress, sleepProgress;
    private int jumpTicks, jumpDuration, landingDelay;
    private boolean wasOnGround;

    public EntityJerboa(World world) {
        super(world);
        setSize(.5F, .5F);
    }

    /** What it breeds on and is befriended with: maggots, mosquito larvae and leafcutter ant pupae. */
    public static boolean insect(ItemStack stack) {
        if (stack == null) return false;
        Item item = stack.getItem();
        return item == ModItems.MAGGOT || item == ModItems.MOSQUITO_LARVA || item == ModItems.LEAFCUTTER_ANT_PUPA;
    }

    /** What it begs for: seeds. */
    public static boolean seeds(ItemStack stack) {
        if (stack == null) return false;
        Item item = stack.getItem();
        return item == Items.wheat_seeds || item == Items.pumpkin_seeds || item == Items.melon_seeds;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(4);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.45);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    private boolean flag(int mask) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & mask) != 0;
    }

    private void flag(int mask, boolean value) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? flags | mask : flags & ~mask));
    }

    public boolean isBegging() {
        return flag(BEGGING);
    }

    public void setBegging(boolean begging) {
        flag(BEGGING, begging);
    }

    public boolean isSleeping() {
        return flag(SLEEPING);
    }

    public void setSleeping(boolean sleeping) {
        flag(SLEEPING, sleeping);
    }

    /** Fed an insect by a player, or born in captivity: it no longer shies from players or despawns. */
    public boolean isBefriended() {
        return flag(BEFRIENDED);
    }

    public void setBefriended(boolean befriended) {
        flag(BEFRIENDED, befriended);
    }

    /** It takes off when on the ground, awake and two ticks after landing. */
    public boolean mayHop() {
        return onGround && !isSleeping() && landingDelay == 0;
    }

    public float getJumpCompletion(float partial) {
        return jumpDuration == 0 ? 0 : (jumpTicks + partial) / jumpDuration;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return insect(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityJerboa baby = new EntityJerboa(worldObj);
        baby.setBefriended(true);
        return baby;
    }

    @Override
    protected boolean canDespawn() {
        return !isBefriended();
    }

    /**
     * An insect befriends and heals it while it isn't befriended or is hurt; otherwise seeds, which it isn't bred on,
     * wake it and set it eating, and three times in ten give the player Fleet Footed for ten minutes.
     */
    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack stack = player.getCurrentEquippedItem();
        boolean food = insect(stack), begged = seeds(stack);
        if ((food || begged) && (getHealth() < getMaxHealth() || !isBefriended())) {
            if (!worldObj.isRemote) {
                if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                setBefriended(true);
                heal(4);
            }
            return true;
        }
        if (super.interact(player)) return true;
        if (food || !begged) return false;
        if (!worldObj.isRemote) {
            setSleeping(false);
            playSound("random.eat", getSoundVolume(), getSoundPitch());
            if (rand.nextFloat() <= .3F && ModEffects.FLEET_FOOTED != null)
                player.addPotionEffect(new PotionEffect(ModEffects.FLEET_FOOTED.id, 12000));
        } else for (int i = 0; i < 6 + rand.nextInt(3); i++) worldObj.spawnParticle(
            "iconcrack_" + Item.getIdFromItem(stack.getItem()),
            posX + rand.nextFloat() * width - width * .5,
            posY + height * .5 + rand.nextFloat() * height * .5,
            posZ + rand.nextFloat() * width - width * .5,
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02);
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt) {
            setSleeping(false);
            if (source.getEntity() instanceof EntityLivingBase && ModEffects.FLEET_FOOTED != null)
                ((EntityLivingBase) source.getEntity()).removePotionEffect(ModEffects.FLEET_FOOTED.id);
        }
        return hurt;
    }

    @Override
    protected void fall(float distance) {}

    /** A short bound, or a full jump at a wall. */
    @Override
    protected void jump() {
        motionY = isCollidedHorizontally ? .62 : .25 + rand.nextFloat() * .15;
        if (isPotionActive(Potion.jump)) motionY += (getActivePotionEffect(Potion.jump).getAmplifier() + 1) * .1;
        isAirBorne = true;
        jumpDuration = 10;
        jumpTicks = 0;
        ForgeHooks.onLivingJump(this);
        if (!worldObj.isRemote) worldObj.setEntityState(this, (byte) 1);
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state != 1) {
            super.handleHealthUpdate(state);
            return;
        }
        jumpDuration = 10;
        jumpTicks = 0;
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY - .2),
            z = MathHelper.floor_double(posZ);
        Block block = worldObj.getBlock(x, y, z);
        if (block.getMaterial()
            .isSolid())
            worldObj.spawnParticle(
                "blockcrack_" + Block.getIdFromBlock(block) + "_" + worldObj.getBlockMetadata(x, y, z),
                posX + (rand.nextFloat() - .5) * width,
                boundingBox.minY + .1,
                posZ + (rand.nextFloat() - .5) * width,
                -motionX * 4,
                1.5,
                -motionZ * 4);
    }

    @Override
    public void onLivingUpdate() {
        if (!worldObj.isRemote) {
            if (landingDelay > 0) landingDelay--;
            if (onGround && !wasOnGround) {
                landingDelay = 2;
                setJumping(false);
            }
            wasOnGround = onGround;
        }
        super.onLivingUpdate();
        if (jumpDuration > 0 && ++jumpTicks >= jumpDuration) {
            jumpDuration = jumpTicks = 0;
            setJumping(false);
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        prevJumpProgress = jumpProgress;
        prevReboundProgress = reboundProgress;
        prevSleepProgress = sleepProgress;
        prevBegProgress = begProgress;
        if (!worldObj.isRemote) flag(JUMPING, !onGround);
        if (flag(JUMPING)) {
            if (jumpProgress < 5) {
                jumpProgress++;
                if (reboundProgress > 0) reboundProgress--;
            }
            if (jumpProgress >= 5 && reboundProgress < 5) reboundProgress++;
        } else {
            reboundProgress = Math.max(reboundProgress - 1, 0);
            jumpProgress = Math.max(jumpProgress - 1, 0);
        }
        begProgress = MathHelper.clamp_float(begProgress + (isBegging() ? 1 : -1), 0, 5);
        sleepProgress = MathHelper.clamp_float(sleepProgress + (isSleeping() ? 1 : -1), 0, 5);
        if (worldObj.isRemote) return;
        if (worldObj.isDaytime() && getAITarget() == null && !isBegging()) {
            if (ticksExisted % 10 == 0 && rand.nextInt(750) == 0) setSleeping(true);
        } else if (isSleeping()) setSleeping(false);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.jerboa.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.jerboa.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    /** Out at night under open sky: in light 4 or less where it can see the sky. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.jerboaSpawnRolls <= 1 || rand.nextInt(MobConfig.jerboaSpawnRolls) == 0)
            && worldObj.canBlockSeeTheSky(x, y + 1, z)
            && worldObj.getBlockLightValue(x, y, z) <= 4
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Befriended", isBefriended());
        tag.setBoolean("Sleeping", isSleeping());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setBefriended(tag.getBoolean("Befriended"));
        setSleeping(tag.getBoolean("Sleeping"));
    }

    /**
     * Alex's Mobs' {@code JerboaAIBeg}: while the nearest player within 32 blocks holds seeds or an insect, and it
     * isn't in love, it hops up, looks at them and begs within 3.5 blocks; afterwards it waits 5 seconds. Flags:
     * move, look.
     */
    static final class Beg extends ModernGoal<EntityJerboa> {

        private final double speed;
        private EntityPlayer player;
        private int delay;

        Beg(String path, NavProfile nav, double speed) {
            super(path, nav);
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (delay > 0) {
                delay--;
                return false;
            }
            if (mob.isInLove()) return false;
            player = mob.worldObj.getClosestPlayerToEntity(mob, 32);
            if (player == null) return false;
            ItemStack held = player.getHeldItem();
            return seeds(held) || insect(held);
        }

        @Override
        public boolean canContinueToUse() {
            return mob.getHeldItem() == null && canUse();
        }

        @Override
        public void tick() {
            if (player == null) return;
            lookControl().setLookAt(player, 30, 40);
            if (mob.getDistanceSqToEntity(player) < 12) {
                navigation().stop();
                mob.setBegging(true);
            } else navigation().moveTo(player, speed);
        }

        @Override
        public void stop() {
            player = null;
            navigation().stop();
            delay = 100;
            mob.setBegging(false);
        }
    }
}

/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIHurtByTargetNotBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIRideParent;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.NeutralMob;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MoveToBlockGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.block.TileEntityLeafcutterAnthill;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' anteater: a jungle forager that licks up leafcutter ants, insects off the ground and the fungus out of
 * anthills, which it raids when its appetite comes back. Hurt, it rears up and slashes with its claws; its calves ride
 * on its back. It breeds on leafcutter ant pupae; named Peter, Petr or Zot it has a lighter coat.
 */
public final class EntityAnteater extends EntityAnimal implements NeutralMob, IAnimatedEntity, TargetsDroppedItems {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' anteater goals. */
    public static final Behavior<EntityAnteater> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityAnteater>targetSelector()
                    .add(1, "targetItems", p -> new CreatureAITargetItems<>(p, NAV, false, false, 25, 16))
                    .add(2, "hurtBy", p -> new AnimalAIHurtByTargetNotBaby<>(p, NAV, false))
                    .add(
                        3,
                        "ants",
                        p -> ModernGoals.onlyWhile(
                            EntityAnteater::huntsAnts,
                            new TargetGoals.NearestAttackable<>(
                                p,
                                NAV,
                                EntityLeafcutterAnt.class,
                                30,
                                true,
                                false,
                                ant -> !ant.isQueen())))
                    .build(),
                ModernGoals.<EntityAnteater>goalSelector()
                    .add(1, "float", p -> new FloatGoal<>(p, NAV))
                    .add(2, "melee", p -> new Melee(p, NAV))
                    .add(3, "raidNest", p -> new RaidNest(p, NAV))
                    .add(4, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(5, "rideParent", p -> new AnimalAIRideParent<>(p, NAV, 1.25D))
                    .add(6, "tempt", p -> new TemptGoal<>(p, NAV, 1.2D, EntityAnteater::insect, false))
                    .add(7, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 110, 1.0D, 10, 7))
                    .add(8, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 10.0F))
                    .add(9, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls()))
        .walk(WalkProfile.NATURAL)
        .rotationOwnedByMobWhile(mob -> mob.ridingEntity instanceof EntityAnteater)
        .build();

    public static final Animation ANIMATION_SLASH_R = Animation.create(20);
    public static final Animation ANIMATION_TONGUE_IDLE = Animation.create(10);
    public static final Animation ANIMATION_SLASH_L = Animation.create(20);
    private static final Animation[] ANIMATIONS = { ANIMATION_SLASH_L, ANIMATION_SLASH_R, ANIMATION_TONGUE_IDLE };
    private static final int FLAGS = 20;
    private static final int STANDING = 1, LEANING = 2, ANT_ON_TONGUE = 4;

    public float prevStandProgress, standProgress, prevTongueProgress, tongueProgress, prevLeaningProgress,
        leaningProgress;
    public int eatAntCooldown;
    private int ticksAntOnTongue, maxStandTime = 75, standingTime, antsEatenRecently, heldItemTime, angerTime;
    private UUID angryAt;
    private Animation animation = NO_ANIMATION;
    private int animationTick;

    public EntityAnteater(World world) {
        super(world);
        setSize(1.3F, 1.1F);
        stepHeight = 1;
    }

    /** What it eats off the ground and is tempted by: maggots, mosquito larvae and leafcutter ant pupae. */
    public static boolean insect(ItemStack stack) {
        if (stack == null) return false;
        Item item = stack.getItem();
        return item == ModItems.MAGGOT || item == ModItems.MOSQUITO_LARVA || item == ModItems.LEAFCUTTER_ANT_PUPA;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(6);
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

    public boolean isStanding() {
        return flag(STANDING);
    }

    public void setStanding(boolean standing) {
        flag(STANDING, standing);
    }

    public boolean isLeaning() {
        return flag(LEANING);
    }

    public void setLeaning(boolean leaning) {
        flag(LEANING, leaning);
    }

    public boolean hasAntOnTongue() {
        return flag(ANT_ON_TONGUE);
    }

    public void setAntOnTongue(boolean ant) {
        flag(ANT_ON_TONGUE, ant);
    }

    public boolean isAngry() {
        return angerTime > 0;
    }

    /** It hunts ants when it isn't angry, a calf, busy with an ant or reared up. */
    public boolean huntsAnts() {
        return !isAngry() && !isChild() && !hasAntOnTongue() && !isStanding();
    }

    /** Named Peter, Petr or Zot, it wears the lighter coat. */
    public boolean isPeter() {
        if (!hasCustomNameTag()) return false;
        String name = EnumChatFormatting.getTextWithoutFormattingCodes(getCustomNameTag());
        if (name == null) return false;
        name = name.toLowerCase(Locale.ROOT);
        return name.contains("peter") || name.contains("petr") || name.contains("zot");
    }

    @Override
    public int getRemainingPersistentAngerTime() {
        return angerTime;
    }

    @Override
    public void setRemainingPersistentAngerTime(int ticks) {
        angerTime = ticks;
    }

    @Override
    public UUID getPersistentAngerTarget() {
        return angryAt;
    }

    @Override
    public void setPersistentAngerTarget(UUID target) {
        angryAt = target;
    }

    /** 30 to 60 seconds. */
    @Override
    public void startPersistentAngerTimer() {
        angerTime = 600 + rand.nextInt(601);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack != null && stack.getItem() == ModItems.LEAFCUTTER_ANT_PUPA;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityAnteater(worldObj);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.getSourceOfDamage() instanceof EntityLeafcutterAnt) return false;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void applyEntityCollision(Entity other) {
        if (!(other instanceof EntityLeafcutterAnt)) super.applyEntityCollision(other);
    }

    /** Given an insect it calms down, heals and takes it in its mouth, keeping it unless it is a pupa it breeds on. */
    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack stack = player.getCurrentEquippedItem();
        boolean food = insect(stack);
        boolean bred = super.interact(player);
        if (!food) return bred;
        if (!worldObj.isRemote) {
            ItemStack one = stack.copy();
            one.stackSize = 1;
            NeutralMob.stopBeingAngry(this);
            heal(4);
            setCurrentItemOrArmor(0, one);
            if (!isBreedingItem(stack) && !player.capabilities.isCreativeMode && --stack.stackSize <= 0)
                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        }
        return true;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        prevStandProgress = standProgress;
        prevTongueProgress = tongueProgress;
        prevLeaningProgress = leaningProgress;
        standProgress = MathHelper.clamp_float(standProgress + (isStanding() ? 1 : -1), 0, 5);
        tongueProgress = MathHelper.clamp_float(tongueProgress + (animation == ANIMATION_TONGUE_IDLE ? 1 : -1), 0, 5);
        leaningProgress = MathHelper.clamp_float(leaningProgress + (isLeaning() ? 1 : -1), 0, 5);
        if (worldObj.isRemote) {
            AnimationHandler.INSTANCE.updateAnimations(this);
            return;
        }
        // Alex's Mobs' anger takes up any target, ants too, and an angry anteater stops hunting ants, so it would
        // drop an ant a tick after choosing it; ants don't anger it here.
        if (!(getAttackTarget() instanceof EntityLeafcutterAnt)) NeutralMob.updatePersistentAnger(this, false);
        if (isStanding() && ++standingTime > maxStandTime) {
            setStanding(false);
            standingTime = 0;
            maxStandTime = 75 + rand.nextInt(50);
        }
        if (ridingEntity instanceof EntityAnteater && !isChild()) mountEntity(null);
        if (eatAntCooldown > 0) eatAntCooldown--;
        if (antsEatenRecently >= 3 && eatAntCooldown <= 0) resetAntCooldown();
        if (ticksAntOnTongue > 10 && hasAntOnTongue()) {
            heal(6);
            playSound("random.eat", getSoundVolume(), getSoundPitch());
            setAntOnTongue(false);
        }
        ticksAntOnTongue = hasAntOnTongue() ? ticksAntOnTongue + 1 : 0;
        if (getTongueStickOut() > .6F && !hasAntOnTongue() && antsEatenRecently < 3) {
            EntityLeafcutterAnt closest = null;
            for (Object o : worldObj
                .getEntitiesWithinAABB(EntityLeafcutterAnt.class, boundingBox.expand(2.6, 2.6, 2.6))) {
                EntityLeafcutterAnt ant = (EntityLeafcutterAnt) o;
                if (closest == null
                    || ant.getDistanceToEntity(this) < closest.getDistanceToEntity(this) && canEntityBeSeen(ant))
                    closest = ant;
            }
            if (closest != null) {
                closest.setDead();
                ticksAntOnTongue = 0;
                setAntOnTongue(true);
                antsEatenRecently++;
            }
        }
        ItemStack held = getHeldItem();
        if (held != null) {
            if (++heldItemTime > 10 && getTongueStickOut() < .3F && canTargetItem(held)) {
                heldItemTime = 0;
                heal(4);
                playSound("random.eat", getSoundVolume(), getSoundPitch());
                if (held.getItem()
                    .hasContainerItem(held))
                    entityDropItem(
                        held.getItem()
                            .getContainerItem(held),
                        0);
                NeutralMob.stopBeingAngry(this);
                if (--held.stackSize <= 0) setCurrentItemOrArmor(0, null);
            }
        } else heldItemTime = 0;
        if (rand.nextInt(300) == 0 && animation == NO_ANIMATION) startAnimation(ANIMATION_TONGUE_IDLE);
        EntityLivingBase target = getAttackTarget();
        if (target != null && getDistanceToEntity(target) < target.width + width + 2
            && animationTick == 7
            && (animation == ANIMATION_SLASH_L || animation == ANIMATION_SLASH_R)) {
            target.attackEntityFrom(
                DamageSource.causeMobDamage(this),
                (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
            float rot = (float) Math.toRadians(rotationYaw + (animation == ANIMATION_SLASH_L ? 90 : -90));
            ModernKnockback.apply(target, -MathHelper.sin(rot), MathHelper.cos(rot), .5);
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    public void resetAntCooldown() {
        eatAntCooldown = 600 + rand.nextInt(1000);
        antsEatenRecently = 0;
    }

    public void standFor(int ticks) {
        setStanding(true);
        maxStandTime = ticks;
    }

    /** How far its tongue is out, from 0 to 1, as it flicks it in and out. */
    public float getTongueStickOut() {
        if (tongueProgress <= 0) return 0;
        return (float) -Math.min(Math.sin(ticksExisted * .15F), 0) * tongueProgress * .2F;
    }

    @Override
    public boolean canTargetItem(ItemStack stack) {
        return !hasAntOnTongue() && insect(stack);
    }

    @Override
    public void onGetItem(EntityItem item) {
        ItemStack one = item.getEntityItem()
            .copy();
        one.stackSize = 1;
        if (getHeldItem() != null) entityDropItem(getHeldItem(), 0);
        startAnimation(ANIMATION_TONGUE_IDLE);
        setCurrentItemOrArmor(0, one);
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.anteater.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropEquipment(boolean hitByPlayer, int looting) {
        ItemStack held = getHeldItem();
        if (held != null) entityDropItem(held, 0);
        setCurrentItemOrArmor(0, null);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        return (MobConfig.anteaterSpawnRolls <= 1 || rand.nextInt(MobConfig.anteaterSpawnRolls) == 0)
            && super.getCanSpawnHere();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Standing", isStanding());
        tag.setInteger("AntCooldown", eatAntCooldown);
        NeutralMob.write(this, tag);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setStanding(tag.getBoolean("Standing"));
        eatAntCooldown = tag.getInteger("AntCooldown");
        NeutralMob.read(this, tag);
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

    private static float yawTo(Entity from, double x, double z) {
        return (float) Math.toDegrees(Math.atan2(z - from.posZ, x - from.posX)) - 90;
    }

    /**
     * Alex's Mobs' {@code AIMelee}: at an ant it flicks its tongue once close; at anything else it rears up, turns to
     * it and slashes with either claw once within 2 blocks plus the other's width. Flags: move, look.
     *
     * <p>
     * Better than the original: it walks up to what it fights, where Alex's Mobs' anteater only moves once it is
     * already within reach, and it turns at its own rate rather than snapping round.
     */
    static final class Melee extends ModernGoal<EntityAnteater> {

        Melee(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive() && !mob.isChild();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            EntityLivingBase enemy = mob.getAttackTarget();
            if (enemy == null) return;
            double reach = 2 + enemy.width, distance = mob.getDistanceToEntity(enemy);
            lookControl().setLookAt(enemy, 100, 5);
            if (enemy instanceof EntityLeafcutterAnt) {
                if (distance <= reach + 1.5 && mob.animation == NO_ANIMATION) mob.startAnimation(ANIMATION_TONGUE_IDLE);
                navigation().moveTo(enemy, 1.0D);
                return;
            }
            mob.setStanding(true);
            if (distance > reach) {
                navigation().moveTo(enemy, 1.0D);
                return;
            }
            if (mob.animation == NO_ANIMATION)
                mob.startAnimation(mob.rand.nextBoolean() ? ANIMATION_SLASH_L : ANIMATION_SLASH_R);
            moveControl().face(yawTo(mob, enemy.posX, enemy.posZ), mob.rotationPitch);
        }

        @Override
        public void stop() {
            mob.setStanding(false);
            navigation().stop();
        }
    }

    /**
     * Alex's Mobs' {@code AnteaterAIRaidNest}: when its appetite is back it walks to an ant chamber, or an anthill
     * holding 2 ants or more, within 32 blocks, and there every second either licks into it, angering the ants within
     * 15 blocks, eating fungus and dropping gongylidia from a full chamber, or claws at it and digs up earth and the
     * odd pupa or maggot. After 8 to 17 seconds it has had its fill. A chamber it licks into is used up. It only digs
     * where mobs may grief.
     */
    static final class RaidNest extends MoveToBlockGoal<EntityAnteater> {

        private int idleTime, maxEatingTime;
        private boolean above, tongue;

        RaidNest(String path, NavProfile nav) {
            super(path, nav, 1.0D, 32, 8);
        }

        @Override
        public boolean canUse() {
            return !mob.isChild() && mob.eatAntCooldown <= 0 && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return mob.eatAntCooldown <= 0 && super.canContinueToUse();
        }

        @Override
        public void start() {
            super.start();
            idleTime = 0;
            maxEatingTime = 150 + random().nextInt(200);
        }

        @Override
        public void stop() {
            idleTime = 0;
            mob.setLeaning(false);
            mob.resetAntCooldown();
            navigation().stop();
        }

        @Override
        public double acceptedDistance() {
            return 1.2D;
        }

        @Override
        protected boolean isValidTarget(World world, int x, int y, int z) {
            Block block = world.getBlock(x, y, z);
            if (block == ModBlocks.LEAFCUTTER_ANT_CHAMBER) return true;
            if (block != ModBlocks.LEAFCUTTER_ANTHILL) return false;
            TileEntity tile = world.getTileEntity(x, y, z);
            return tile instanceof TileEntityLeafcutterAnthill
                && ((TileEntityLeafcutterAnthill) tile).getAntCount() >= 2;
        }

        @Override
        protected boolean isReachedTarget() {
            return above;
        }

        @Override
        public void tick() {
            super.tick();
            // Over the block or next to it, as Alex's Mobs measures it in whole blocks.
            int dx = MathHelper.floor_double(mob.posX) - blockX, dz = MathHelper.floor_double(mob.posZ) - blockZ;
            above = dx * dx + dz * dz < 1.44;
            if (!above) {
                tryTicks++;
                if (tryTicks % 40 == 0) navigation().moveTo(blockX + .5, blockY + 1, blockZ + .5, speedModifier);
                return;
            }
            tryTicks--;
            navigation().stop();
            lookControl().setLookAt(blockX + .5, blockY - 1, blockZ + .5);
            moveControl().face(yawTo(mob, blockX + .5, blockZ + .5), mob.rotationPitch);
            if (idleTime >= 20 && idleTime % 20 == 0) {
                tongue = random().nextBoolean();
                if (tongue) eat();
                else claw();
            }
            idleTime++;
            if (mob.animation == NO_ANIMATION) {
                mob.setLeaning(!tongue);
                mob.startAnimation(
                    tongue ? ANIMATION_TONGUE_IDLE : random().nextBoolean() ? ANIMATION_SLASH_L : ANIMATION_SLASH_R);
            }
            if (idleTime > maxEatingTime) mob.resetAntCooldown();
        }

        private boolean griefing() {
            return mob.worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing");
        }

        private void eat() {
            if (!griefing()) return;
            World world = mob.worldObj;
            Block block = world.getBlock(blockX, blockY, blockZ);
            int meta = world.getBlockMetadata(blockX, blockY, blockZ);
            TileEntity tile = world.getTileEntity(blockX, blockY, blockZ);
            if (block == ModBlocks.LEAFCUTTER_ANTHILL && tile instanceof TileEntityLeafcutterAnthill) {
                TileEntityLeafcutterAnthill hill = (TileEntityLeafcutterAnthill) tile;
                boolean ants = hill.getAntCount() > 0;
                hill.angerAnts(mob, false);
                if (ants) {
                    if (hill.shrinkFungusLevel() >= 5) dropGongylidia();
                    mob.setAntOnTongue(true);
                }
            } else if (block == ModBlocks.LEAFCUTTER_ANT_CHAMBER) {
                world.playAuxSFX(2001, blockX, blockY, blockZ, Block.getIdFromBlock(block) + (meta << 12));
                if (meta >= 5) dropGongylidia();
                world.setBlock(blockX, blockY, blockZ, Blocks.dirt, 1, 3);
                mob.setAntOnTongue(true);
            } else return;
            for (Object o : world.getEntitiesWithinAABB(
                EntityLeafcutterAnt.class,
                AxisAlignedBB
                    .getBoundingBox(blockX - 15, blockY - 15, blockZ - 15, blockX + 15, blockY + 15, blockZ + 15))) {
                EntityLeafcutterAnt ant = (EntityLeafcutterAnt) o;
                ant.angerAt(mob);
                ant.setStayOutOfHiveCountdown(400);
            }
        }

        /** Claws at it: the ants come out, and it digs up earth and the odd pupa, maggot or potato. */
        private void claw() {
            if (!griefing()) return;
            World world = mob.worldObj;
            Block block = world.getBlock(blockX, blockY, blockZ);
            int meta = world.getBlockMetadata(blockX, blockY, blockZ);
            TileEntity tile = world.getTileEntity(blockX, blockY, blockZ);
            if (block == ModBlocks.LEAFCUTTER_ANTHILL && tile instanceof TileEntityLeafcutterAnthill) {
                ((TileEntityLeafcutterAnthill) tile).angerAnts(mob, false);
                world.playAuxSFX(2001, blockX, blockY, blockZ, Block.getIdFromBlock(block) + (meta << 12));
                dig();
            } else if (block == ModBlocks.LEAFCUTTER_ANT_CHAMBER)
                world.playAuxSFX(2001, blockX, blockY, blockZ, Block.getIdFromBlock(block) + (meta << 12));
        }

        /** Alex's Mobs' {@code anteater_reward}: from -4 to 1 rolls, weighted, without the blocks 1.7.10 lacks. */
        private void dig() {
            for (int rolls = random().nextInt(6) - 4; rolls > 0; rolls--) {
                int pick = random().nextInt(39);
                ItemStack stack = pick < 20 ? new ItemStack(Blocks.dirt)
                    : pick < 30 ? new ItemStack(Blocks.dirt, 1, 1)
                        : pick < 35 ? new ItemStack(ModItems.LEAFCUTTER_ANT_PUPA)
                            : pick < 37 ? new ItemStack(ModItems.MAGGOT) : new ItemStack(Items.potato);
                EntityItem item = mob.entityDropItem(stack, 0);
                if (item != null) {
                    item.motionX *= .2;
                    item.motionY *= .2;
                    item.motionZ *= .2;
                }
            }
        }

        private void dropGongylidia() {
            EntityItem item = new EntityItem(
                mob.worldObj,
                blockX + random().nextFloat(),
                blockY + random().nextFloat(),
                blockZ + random().nextFloat(),
                new ItemStack(ModItems.GONGYLIDIA));
            item.delayBeforeCanPickup = 10;
            mob.worldObj.spawnEntityInWorld(item);
        }
    }
}

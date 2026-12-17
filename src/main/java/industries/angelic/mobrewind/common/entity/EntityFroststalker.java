/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFindWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeaveWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.RandomPos;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' froststalker: a spiked reptile of the ice that hunts in packs, circling its prey and leaping onto it.
 * Hurt, it shakes ice shards off its spikes; it keeps them only where it is cold and wet, and wearing a froststalker
 * helmet makes a player its pack's leader.
 */
public final class EntityFroststalker extends EntityAnimal implements IAnimatedEntity, SemiAquatic {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' froststalker goals. */
    public static final Behavior<EntityFroststalker> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityFroststalker>targetSelector()
                .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, true, EntityFroststalker.class))
                .add(
                    2,
                    "prey",
                    p -> new TargetGoals.NearestAttackable<>(
                        p,
                        NAV,
                        EntityLivingBase.class,
                        40,
                        false,
                        true,
                        EntityFroststalker::prey))
                .add(
                    3,
                    "players",
                    p -> new TargetGoals.NearestAttackable<>(
                        p,
                        NAV,
                        EntityPlayer.class,
                        80,
                        false,
                        true,
                        player -> !wearsHelmet(player)))
                .build(),
            ModernGoals.<EntityFroststalker>goalSelector()
                .add(0, "float", p -> new FloatGoal<EntityFroststalker>(p, NAV) {

                    @Override
                    public void tick() {
                        if (mob.getRNG()
                            .nextFloat() >= .8F) return;
                        if (mob.hasSpikes()) mob.jumpUnderwater();
                        else jumpControl().jump();
                    }
                })
                .add(1, "avoidFire", AvoidFireGoal::new)
                .add(2, "melee", MeleeGoal::new)
                .add(3, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                .add(4, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.1D))
                .add(5, "followLeader", FollowLeaderGoal::new)
                .add(6, "findWater", p -> new AnimalAIFindWater<>(p, NAV))
                .add(7, "leaveWater", p -> new AnimalAILeaveWater<>(p, NAV))
                .add(8, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 90, 1.0D, 7, 7))
                .add(9, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityLivingBase.class, 15.0F))
                .add(9, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls()))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final Animation ANIMATION_BITE = Animation.create(13), ANIMATION_SPEAK = Animation.create(11),
        ANIMATION_SLASH_L = Animation.create(12), ANIMATION_SLASH_R = Animation.create(12),
        ANIMATION_SHOVE = Animation.create(12);
    private static final Animation[] ANIMATIONS = { ANIMATION_BITE, ANIMATION_SPEAK, ANIMATION_SLASH_L,
        ANIMATION_SLASH_R, ANIMATION_SHOVE };
    private static final int MAX_PACK = 6;

    private static final List<Predicate<EntityLivingBase>> PREY = new ArrayList<>();
    private static Block frostedIce;
    static {
        // Alex's Mobs' villagers and passive land animals that 1.7.10 or Mob Rewind has, and the tusklin.
        registerPrey(
            e -> e instanceof EntityVillager || e instanceof EntityChicken
                || e instanceof EntityCow
                || e instanceof EntityHorse
                || e instanceof EntityOcelot
                || e instanceof EntityPig
                || e instanceof EntitySheep
                || e instanceof EntityWolf
                || e instanceof EntityCapuchinMonkey
                || e instanceof EntityCrow
                || e instanceof EntityEmu
                || e instanceof EntityGazelle
                || e instanceof EntityMungus
                || e instanceof EntityPlatypus
                || e instanceof EntityRoadrunner
                || e instanceof EntitySeal
                || e instanceof EntityShoebill
                || e instanceof EntityTasmanianDevil
                || e instanceof EntityManedWolf
                || e instanceof EntityJerboa
                || e instanceof EntityTusklin);
    }

    private static final int TURN_ANGLE = 20, FLAGS = 21;
    private static final int FLAG_SPIKES = 1, FLAG_TACKLING = 2, FLAG_SPIKE_SHAKING = 4, FLAG_BIPEDAL = 8;

    public float bipedProgress, prevBipedProgress, tackleProgress, prevTackleProgress, spikeShakeProgress,
        prevSpikeShakeProgress, prevTurnAngle;
    private int animationTick;
    private Animation animation = NO_ANIMATION;
    private int standingTime = 400 - rand.nextInt(700);
    private int currentSpeedMode = -1;
    private EntityLivingBase leader;
    private int packSize = 1;
    private int shakeTime;
    private int fleeFireFlag;
    private int resetLeaderCooldown = 100;

    public EntityFroststalker(World world) {
        super(world);
        setSize(.95F, 1.15F);
    }

    /** Lets it hunt something besides Alex's Mobs' froststalker prey. */
    public static void registerPrey(Predicate<EntityLivingBase> prey) {
        PREY.add(prey);
    }

    /** The self-melting ice it freezes water into under its spikes; none without Et Futurum's frosted ice. */
    public static void registerFrostedIce(Block block) {
        frostedIce = block;
    }

    private static boolean prey(EntityLivingBase e) {
        if (e instanceof EntityFroststalker) return false;
        for (Predicate<EntityLivingBase> p : PREY) if (p.test(e)) return true;
        return false;
    }

    public static boolean wearsHelmet(EntityLivingBase e) {
        ItemStack head = e.getEquipmentInSlot(4);
        return head != null && head.getItem() == ModItems.FROSTSTALKER_HELMET;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(TURN_ANGLE, 0F);
        dataWatcher.addObject(FLAGS, (byte) FLAG_SPIKES);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(24);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(4.5);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    /** Alex's Mobs gives it 12 armor with its spikes and none without. */
    @Override
    public int getTotalArmorValue() {
        return super.getTotalArmorValue() + (hasSpikes() ? 12 : 0);
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        byte b = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? b | bit : b & ~bit));
    }

    public boolean hasSpikes() {
        return flag(FLAG_SPIKES);
    }

    public void setSpiked(boolean spiked) {
        flag(FLAG_SPIKES, spiked);
    }

    public boolean isTackling() {
        return flag(FLAG_TACKLING);
    }

    void setTackling(boolean tackling) {
        flag(FLAG_TACKLING, tackling);
    }

    public boolean isSpikeShaking() {
        return flag(FLAG_SPIKE_SHAKING);
    }

    void setSpikeShaking(boolean shaking) {
        flag(FLAG_SPIKE_SHAKING, shaking);
    }

    public boolean isBipedal() {
        return flag(FLAG_BIPEDAL);
    }

    void setBipedal(boolean bipedal) {
        flag(FLAG_BIPEDAL, bipedal);
    }

    public float getTurnAngle() {
        return dataWatcher.getWatchableObjectFloat(TURN_ANGLE);
    }

    private void setTurnAngle(float angle) {
        dataWatcher.updateObject(TURN_ANGLE, angle);
    }

    @Override
    public Animation getAnimation() {
        return animation == null ? NO_ANIMATION : animation;
    }

    @Override
    public void setAnimation(Animation value) {
        if (value != getAnimation()) animationTick = 0;
        animation = value;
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

    private void startAnimation(Animation next) {
        AnimationHandler.INSTANCE.sendAnimationMessage(this, next);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack != null && (stack.getItem() == Items.porkchop || stack.getItem() == Items.cooked_porkchop);
    }

    /** It breeds only for a player its pack follows, one in a froststalker helmet. */
    @Override
    public boolean interact(EntityPlayer player) {
        if (isBreedingItem(player.getHeldItem()) && !isValidLeader(player)) return false;
        return super.interact(player);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityFroststalker(worldObj);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source.isFireDamage()) amount *= 2;
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && hasSpikes()
            && !isSpikeShaking()
            && source.getEntity() != null
            && source.getEntity()
                .getDistanceToEntity(this) < 10) {
            setSpikeShaking(true);
            shakeTime = 20 + rand.nextInt(60);
            standFor(shakeTime + 10);
        }
        return hurt;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.froststalker.idle";
    }

    /** It opens its jaws as it calls, the speaking pose Alex's Mobs models but never plays. */
    @Override
    public void playLivingSound() {
        super.playLivingSound();
        if (!worldObj.isRemote && getAnimation() == NO_ANIMATION) startAnimation(ANIMATION_SPEAK);
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.froststalker.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        if (hasSpikes()) {
            if (rand.nextFloat() < .33F + looting * .1F) dropItem(ModItems.FROSTSTALKER_HORN, 1);
            int ice = rand.nextInt(4) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
            if (ice > 0) entityDropItem(new ItemStack(Blocks.packed_ice, ice), 0);
        } else if (hitByPlayer && rand.nextFloat() < .23F + looting * .1F) dropItem(ModItems.FROSTSTALKER_HORN, 1);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.FROSTSTALKER_SPAWN_EGG);
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        Block below = worldObj.getBlock(x, y - 1, z);
        return (MobConfig.froststalkerSpawnRolls <= 1 || rand.nextInt(MobConfig.froststalkerSpawnRolls) == 0)
            && worldObj.getBlockLightValue(x, y, z) > 8
            && (below == Blocks.ice || below == Blocks.snow
                || below.isSideSolid(worldObj, x, y - 1, z, net.minecraftforge.common.util.ForgeDirection.UP))
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    /** Alex's Mobs' packs: the first of a spawned group leads, the rest follow it. */
    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        data = super.onSpawnWithEgg(data);
        if (data instanceof Pack) startFollowing(((Pack) data).leader);
        else data = new Pack(this);
        return data;
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return MAX_PACK;
    }

    private boolean wet() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        return isInWater() || worldObj.canLightningStrikeAt(x, y, z) || worldObj.canLightningStrikeAt(x, y + 1, z);
    }

    /** Alex's Mobs' hot biomes, those that melt snow golems, and the Nether. */
    private boolean hotBiome() {
        if (worldObj.provider.isHellWorld) return true;
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ);
        return worldObj.getBiomeGenForCoords(x, z)
            .getFloatTemperature(x, MathHelper.floor_double(posY), z) > 1.0F;
    }

    void standFor(int time) {
        setBipedal(true);
        standingTime = time;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevBipedProgress = bipedProgress;
        prevTackleProgress = tackleProgress;
        prevSpikeShakeProgress = spikeShakeProgress;
        prevTurnAngle = getTurnAngle();
        bipedProgress = MathHelper.clamp_float(bipedProgress + (isBipedal() ? 1 : -1), 0, 5);
        tackleProgress = MathHelper.clamp_float(tackleProgress + (isTackling() ? 1 : -1), 0, 5);
        spikeShakeProgress = MathHelper.clamp_float(spikeShakeProgress + (isSpikeShaking() ? 1 : -1), 0, 5);
        int speedMode = isSpikeShaking() ? 2 : isBipedal() ? 0 : 1;
        if (speedMode != currentSpeedMode) {
            currentSpeedMode = speedMode;
            getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .setBaseValue(speedMode == 2 ? .1 : speedMode == 0 ? .35 : .25);
        }
        if (!worldObj.isRemote) serverTick();
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    private void serverTick() {
        if (ticksExisted % 200 == 0) {
            if (wet() && !hasSpikes()) setSpiked(true);
            if (hotBiome() && !wet()) {
                addPotionEffect(new PotionEffect(Potion.weakness.id, 400));
                if (rand.nextInt(2) == 0) setSpiked(false);
            }
        }
        float turn = MathHelper.wrapAngleTo180_float(prevRotationYaw - rotationYaw), angle = getTurnAngle();
        if (isBipedal() && Math.abs(turn) > 1) angle += turn > 0 ? 5 : -5;
        else angle = angle > 0 ? Math.max(angle - 10, 0) : Math.min(angle + 10, 0);
        setTurnAngle(MathHelper.clamp_float(angle, -60, 60));
        if (standingTime > 0) standingTime--;
        if (standingTime < 0) standingTime++;
        if (standingTime <= 0 && isBipedal()) {
            standingTime = -200 - rand.nextInt(400);
            setBipedal(false);
        }
        if (standingTime == 0 && !isBipedal() && motionX * motionX + motionY * motionY + motionZ * motionZ >= .03) {
            standingTime = 200 + rand.nextInt(600);
            setBipedal(true);
        }
        if (shakeTime > 0) {
            if (shakeTime % 5 == 0) shakeShards();
            shakeTime--;
        }
        if (shakeTime == 0 && isSpikeShaking()) {
            setSpikeShaking(false);
            if (rand.nextInt(2) == 0) setSpiked(false);
        }
        EntityLivingBase target = getAttackTarget();
        if (target != null && isValidLeader(target)) setAttackTarget(target = null);
        if (target != null && target.isEntityAlive() && (getAITarget() == null || !getAITarget().isEntityAlive()))
            setRevengeTarget(target);
        if (leader instanceof EntityPlayer) {
            EntityLivingBase leaderTarget = leader.getLastAttacker();
            if (leaderTarget == null || !leaderTarget.isEntityAlive() || leaderTarget instanceof EntityFroststalker)
                leaderTarget = leader.getAITarget();
            if (leaderTarget != null && leaderTarget.isEntityAlive() && !(leaderTarget instanceof EntityFroststalker))
                setAttackTarget(leaderTarget);
        }
        Animation current = getAnimation();
        boolean strike = current == ANIMATION_BITE && animationTick == 5
            || current == ANIMATION_SHOVE && animationTick == 8
            || (current == ANIMATION_SLASH_L || current == ANIMATION_SLASH_R) && animationTick == 7;
        target = getAttackTarget();
        if (target != null && strike) {
            ModernKnockback.pullBeforeHit(this, target, .2);
            target.attackEntityFrom(
                DamageSource.causeMobDamage(this),
                (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
        }
        if (fleeFireFlag > 0) fleeFireFlag--;
        if (resetLeaderCooldown > 0) resetLeaderCooldown--;
        else {
            resetLeaderCooldown = 200 + rand.nextInt(200);
            lookForPlayerLeader();
        }
        if (hasSpikes()) frostWalk();
    }

    /** Two to five shards flung all round off its spikes. */
    private void shakeShards() {
        int count = 2 + rand.nextInt(4);
        for (int i = 0; i < count; i++) {
            EntityIceShard shard = new EntityIceShard(worldObj, this);
            float yaw = (float) (i + 1) / count * 360, pitch = rotationPitch - rand.nextInt(40);
            double yr = Math.toRadians(yaw), pr = Math.toRadians(pitch);
            shard.setThrowableHeading(
                -Math.sin(yr) * Math.cos(pr),
                -Math.sin(pr),
                Math.cos(yr) * Math.cos(pr),
                .15F + rand.nextFloat() * .2F,
                1);
            worldObj.spawnEntityInWorld(shard);
        }
    }

    /** Alex's Mobs' spiked froststalker walks on water as with Frost Walker of level zero: one block round. */
    private void frostWalk() {
        if (frostedIce == null || !onGround) return;
        int bx = MathHelper.floor_double(posX), by = MathHelper.floor_double(boundingBox.minY) - 1,
            bz = MathHelper.floor_double(posZ);
        for (int x = bx - 1; x <= bx + 1; x++) for (int z = bz - 1; z <= bz + 1; z++) freeze(x, by, z);
    }

    private void freeze(int x, int y, int z) {
        if (worldObj.getBlock(x, y, z)
            .getMaterial() != Material.water || worldObj.getBlockMetadata(x, y, z) != 0
            || !worldObj.isAirBlock(x, y + 1, z)) return;
        worldObj.setBlock(x, y, z, frostedIce);
        worldObj.scheduleBlockUpdate(x, y, z, frostedIce, MathHelper.getRandomIntegerInRange(rand, 60, 120));
    }

    /** Swimming with spikes it hops up onto the ice it freezes under itself. */
    void jumpUnderwater() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY - .2),
            z = MathHelper.floor_double(posZ);
        if (frostedIce != null && worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water
            && worldObj.getBlock(x, y + 1, z)
                .getMaterial() != Material.water) {
            setPosition(posX, posY + 1, posZ);
            freeze(x, y, z);
        }
        motionY = .2;
    }

    private void lookForPlayerLeader() {
        if (leader instanceof EntityPlayer) return;
        EntityPlayer closest = null;
        for (Object o : worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(10, 10, 10))) {
            EntityPlayer player = (EntityPlayer) o;
            if (wearsHelmet(player)
                && (closest == null || player.getDistanceToEntity(this) < closest.getDistanceToEntity(this)))
                closest = player;
        }
        if (closest != null) {
            stopFollowing();
            startFollowing(closest);
        }
    }

    boolean isFleeingFire() {
        return fleeFireFlag > 0;
    }

    boolean isFollower() {
        return leader != null && isValidLeader(leader);
    }

    /** A player in a froststalker helmet who hasn't hurt it, or a living froststalker. */
    boolean isValidLeader(EntityLivingBase candidate) {
        if (candidate instanceof EntityPlayer) return getAITarget() != candidate && wearsHelmet(candidate);
        return candidate.isEntityAlive() && candidate instanceof EntityFroststalker;
    }

    @Override
    public boolean attackEntityAsMob(net.minecraft.entity.Entity entity) {
        if (getAnimation() == NO_ANIMATION) {
            Animation[] attacks = { ANIMATION_SHOVE, ANIMATION_BITE, ANIMATION_SLASH_L, ANIMATION_SLASH_R };
            startAnimation(attacks[rand.nextInt(attacks.length)]);
        }
        return true;
    }

    void startFollowing(EntityLivingBase next) {
        leader = next;
        if (next instanceof EntityFroststalker) ((EntityFroststalker) next).packSize++;
    }

    void stopFollowing() {
        if (leader instanceof EntityFroststalker) ((EntityFroststalker) leader).packSize--;
        leader = null;
    }

    private boolean canBeFollowed() {
        return hasFollowers() && packSize < MAX_PACK && isValidLeader(this);
    }

    private boolean hasFollowers() {
        return packSize > 1;
    }

    private boolean inRangeOfLeader() {
        return getDistanceToEntity(leader) <= 60;
    }

    @Override
    public boolean shouldEnterWater() {
        return !hasSpikes() && (getAttackTarget() == null || !getAttackTarget().isEntityAlive());
    }

    @Override
    public boolean shouldLeaveWater() {
        return hasSpikes() || getAttackTarget() != null && getAttackTarget().isEntityAlive();
    }

    @Override
    public boolean shouldStopMoving() {
        return false;
    }

    @Override
    public int getWaterSearchRange() {
        return 10;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Spiked", hasSpikes());
        tag.setBoolean("Bipedal", isBipedal());
        tag.setBoolean("SpikeShaking", isSpikeShaking());
        tag.setInteger("StandingTime", standingTime);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setSpiked(tag.getBoolean("Spiked"));
        setBipedal(tag.getBoolean("Bipedal"));
        setSpikeShaking(tag.getBoolean("SpikeShaking"));
        standingTime = tag.getInteger("StandingTime");
    }

    private static final class Pack implements IEntityLivingData {

        final EntityFroststalker leader;

        Pack(EntityFroststalker leader) {
            this.leader = leader;
        }
    }

    /**
     * Alex's Mobs' {@code FroststalkerAIMelee}: it circles its target for two to four seconds, then half the time
     * leaps at it from up to ten blocks, else closes in to bite, slash or shove; each blow starts it circling again.
     */
    private static final class MeleeGoal extends ModernGoal<EntityFroststalker> {

        private boolean willJump, hasJumped, clockwise;
        private int pursuitTime, maxPursuitTime, startingOrbit;

        MeleeGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null || !target.isEntityAlive()) return false;
            return mob.isValidLeader(target) ? mob.getAITarget() == target : !mob.isFleeingFire();
        }

        @Override
        public boolean canContinueToUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && !mob.isValidLeader(target);
        }

        @Override
        public void start() {
            willJump = mob.getRNG()
                .nextInt(2) == 0;
            hasJumped = false;
            clockwise = mob.getRNG()
                .nextBoolean();
            pursuitTime = 0;
            maxPursuitTime = 40 + mob.getRNG()
                .nextInt(40);
            startingOrbit = mob.getRNG()
                .nextInt(360);
            // Alex's Mobs' jumpFromGround with a forward push: the leap it starts each round with.
            double yaw = Math.toRadians(mob.rotationYaw);
            moveControl().launch(mob.motionX - Math.sin(yaw) * .2, .52, mob.motionZ + Math.cos(yaw) * .2);
        }

        @Override
        public void stop() {
            mob.setTackling(false);
        }

        @Override
        public void tick() {
            mob.setBipedal(true);
            mob.standFor(20);
            EntityLivingBase target = mob.getAttackTarget();
            boolean blocked = false;
            if ((hasJumped || mob.isTackling()) && mob.onGround) {
                hasJumped = willJump = false;
                mob.setTackling(false);
            }
            if (target == null || !target.isEntityAlive()) return;
            double reach = mob.width + target.width + 1.1, distance = mob.getDistanceToEntity(target);
            if (pursuitTime < maxPursuitTime) {
                pursuitTime++;
                double[] circle = blockNearTarget(target);
                double extraSpeed = .2 * Math.max(5 - distance, 0);
                if (circle != null) navigation().moveTo(circle[0], circle[1], circle[2], 1 + extraSpeed);
                else navigation().moveTo(target, 1);
            } else if (willJump && pursuitTime == maxPursuitTime) {
                lookControl().setLookAt(target, 180, 10);
                if (distance > 10) navigation().moveTo(target, 1);
                else if (mob.onGround && mob.canEntityBeSeen(target)) {
                    mob.setTackling(true);
                    hasJumped = true;
                    double dx = target.posX - mob.posX, dz = target.posZ - mob.posZ,
                        length = Math.sqrt(dx * dx + dz * dz), lx = mob.motionX, lz = mob.motionZ;
                    if (length > 1E-4) {
                        lx = dx / length * .9 + mob.motionX * .8;
                        lz = dz / length * .9 + mob.motionZ * .8;
                    }
                    moveControl().launch(lx, .6, lz, (float) Math.toDegrees(Math.atan2(dz, dx)) - 90);
                } else blocked = true;
            } else if (!mob.isTackling()) navigation().moveTo(target, 1);
            if (mob.isTackling() && distance <= reach && mob.canEntityBeSeen(target)) {
                target.attackEntityFrom(
                    DamageSource.causeMobDamage(mob),
                    (float) mob.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                        .getAttributeValue());
                start();
            }
            if (!blocked && distance <= reach && mob.canEntityBeSeen(target) && pursuitTime == maxPursuitTime) {
                if (!mob.isTackling()) mob.attackEntityAsMob(target);
                start();
            }
            if (!mob.onGround) {
                lookControl().setLookAt(target, 180, 10);
                moveControl()
                    .face((float) Math.toDegrees(Math.atan2(target.posZ - mob.posZ, target.posX - mob.posX)) - 90, 0);
            }
        }

        /** A standable spot on its orbit round the target, three to eight blocks out. */
        private double[] blockNearTarget(EntityLivingBase target) {
            float radius = mob.getRNG()
                .nextInt(5) + 3
                + target.width;
            int orbit = (int) (startingOrbit + (float) pursuitTime / maxPursuitTime * 360);
            double angle = Math.toRadians(clockwise ? -orbit : orbit);
            int x = MathHelper.floor_double(target.posX + radius * Math.sin(Math.PI + angle)),
                y = MathHelper.floor_double(target.posY + target.getEyeHeight()),
                z = MathHelper.floor_double(target.posZ + radius * Math.cos(angle));
            while (!mob.worldObj.isAirBlock(x, y, z) && y < mob.worldObj.getHeight()) y++;
            while (y > 1 && !mob.worldObj.getBlock(x, y - 1, z)
                .isSideSolid(mob.worldObj, x, y - 1, z, net.minecraftforge.common.util.ForgeDirection.UP)) y--;
            return mob.worldObj.getBlock(x, y - 1, z)
                .getMaterial()
                .isLiquid() ? null : new double[] { x + .5, y, z + .5 };
        }
    }

    /**
     * Alex's Mobs' {@code FroststalkerAIFollowLeader}: now and then a loner joins the nearest pack with room, or
     * leads one; a player in a froststalker helmet within 60 blocks leads it instead.
     */
    private static final class FollowLeaderGoal extends ModernGoal<EntityFroststalker> {

        private int timeToRecalcPath, nextStartTick;

        FollowLeaderGoal(String path) {
            super(path, NAV);
        }

        private int nextStartTick() {
            return 100 + mob.getRNG()
                .nextInt(200) % 40;
        }

        @Override
        public boolean canUse() {
            if (mob.hasFollowers()) return false;
            if (mob.isFollower()) return true;
            if (nextStartTick == 0) nextStartTick = nextStartTick();
            if (--nextStartTick > 0) return false;
            nextStartTick = nextStartTick();
            AxisAlignedBB range = mob.boundingBox.expand(60, 60, 60);
            EntityPlayer closest = null;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityPlayer.class, range)) {
                EntityPlayer player = (EntityPlayer) o;
                if (wearsHelmet(player)
                    && (closest == null || player.getDistanceToEntity(mob) < closest.getDistanceToEntity(mob)))
                    closest = player;
            }
            if (closest != null) mob.startFollowing(closest);
            else {
                List<EntityFroststalker> nearby = new ArrayList<>();
                EntityFroststalker packLeader = mob;
                for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityFroststalker.class, range)) {
                    EntityFroststalker other = (EntityFroststalker) o;
                    if (!other.canBeFollowed() && other.isFollower()) continue;
                    nearby.add(other);
                    if (packLeader == mob && other.canBeFollowed()) packLeader = other;
                }
                for (EntityFroststalker other : nearby) {
                    if (other == packLeader || other.isFollower() || packLeader.packSize >= MAX_PACK) continue;
                    other.startFollowing(packLeader);
                }
            }
            return mob.isFollower();
        }

        @Override
        public boolean canContinueToUse() {
            return mob.isFollower() && mob.inRangeOfLeader();
        }

        @Override
        public void start() {
            timeToRecalcPath = 0;
        }

        @Override
        public void stop() {
            mob.stopFollowing();
        }

        @Override
        public void tick() {
            if (--timeToRecalcPath > 0 || !mob.isFollower()) return;
            timeToRecalcPath = 10;
            double speed = 1, distance = mob.getDistanceToEntity(mob.leader);
            if (mob.leader instanceof EntityPlayer) {
                speed = 1.3;
                if (distance > 24) {
                    speed = 1.4;
                    mob.standFor(20);
                }
            }
            if (distance > 6 && navigation().isDone()) navigation().moveTo(mob.leader, speed);
        }
    }

    /** Alex's Mobs' fire avoidance: within 20 blocks of fire or lava it stands up and runs from it. */
    private static final class AvoidFireGoal extends ModernGoal<EntityFroststalker> {

        private int runDelay = 20;
        private int[] fire;
        private Vec3 fleeTarget;

        AvoidFireGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private static boolean isFire(World world, int x, int y, int z) {
            Block block = world.getBlock(x, y, z);
            return block == Blocks.fire || block.getMaterial() == Material.lava;
        }

        private boolean closeToFire(double distance) {
            return fire == null || mob.getDistanceSq(fire[0] + .5, fire[1] + .5, fire[2] + .5) < distance * distance;
        }

        @Override
        public boolean canUse() {
            if (runDelay > 0) {
                runDelay--;
                return false;
            }
            runDelay = 30 + mob.getRNG()
                .nextInt(100);
            return search();
        }

        @Override
        public boolean canContinueToUse() {
            return fire != null && isFire(mob.worldObj, fire[0], fire[1], fire[2]) && closeToFire(16);
        }

        @Override
        public void start() {
            mob.fleeFireFlag = 200;
            Vec3 away = RandomPos.away(mob, NAV, 15, 5, RandomPos.Where.LAND, fire[0] + .5, fire[2] + .5);
            if (away == null) return;
            mob.standFor(
                100 + mob.getRNG()
                    .nextInt(100));
            fleeTarget = away;
            navigation().moveTo(away.xCoord, away.yCoord, away.zCoord, 1.2);
        }

        @Override
        public void tick() {
            if (!closeToFire(16)) return;
            mob.fleeFireFlag = 200;
            if (fleeTarget == null || mob.getDistanceSq(fleeTarget.xCoord, fleeTarget.yCoord, fleeTarget.zCoord) < 2) {
                Vec3 away = RandomPos.away(mob, NAV, 15, 5, RandomPos.Where.LAND, fire[0] + .5, fire[2] + .5);
                if (away != null) fleeTarget = away;
            }
            if (fleeTarget != null) navigation().moveTo(fleeTarget.xCoord, fleeTarget.yCoord, fleeTarget.zCoord, 1);
        }

        @Override
        public void stop() {
            fleeTarget = null;
        }

        /** The nearest fire in rings out to 20 blocks, from eight below its feet to two above. */
        private boolean search() {
            int x = MathHelper.floor_double(mob.posX), y = MathHelper.floor_double(mob.posY),
                z = MathHelper.floor_double(mob.posZ);
            for (int dy = -8; dy <= 2; dy++)
                for (int r = 0; r < 20; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                    if (isFire(mob.worldObj, x + dx, y + dy - 1, z + dz)) {
                        fire = new int[] { x + dx, y + dy - 1, z + dz };
                        return true;
                    }
                }
            return false;
        }
    }
}

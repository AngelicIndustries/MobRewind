/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.EntityDragonPart;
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
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFindWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeaveWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIPanicBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.alexsmobs.goal.SemiAquaticAIRandomSwimming;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Either;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.act.Fling;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;
import io.netty.buffer.ByteBuf;

/**
 * Alex's Mobs' anaconda: a long swamp snake of seven segments that bites its prey, coils round it and squeezes it
 * to death, a bulge then working down its body. Every third meal or so it sheds its skin. Raw or cooked chicken
 * calms it for a few minutes and breeds it.
 */
public final class EntityAnaconda extends EntityAnimal
    implements SemiAquatic, IEntityMultiPart, IEntityAdditionalSpawnData {

    /** Alex's Mobs' wide ground navigator on land, its {@code SemiAquaticPathNavigator} in water. */
    private static final NavProfile NAV = NavProfile.of(Either.of(Ground.walker(), Free.swimmer()));

    /** Alex's Mobs' anaconda goals. */
    public static final Behavior<EntityAnaconda> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityAnaconda>targetSelector()
                    .add(
                        1,
                        "prey",
                        p -> new TargetGoals.NearestAttackable<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            200,
                            false,
                            false,
                            EntityAnaconda::prey))
                    .add(
                        2,
                        "players",
                        p -> ModernGoals.onlyWhen(
                            mob -> !mob.isChild() && mob.passiveFor == 0
                                && mob.worldObj.difficultySetting != EnumDifficulty.PEACEFUL
                                && !mob.isInLove(),
                            new EntityAINearestTarget3D<>(p, NAV, EntityPlayer.class, 110, false, true, e -> true)))
                    .add(3, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    .build(),
                ModernGoals.<EntityAnaconda>goalSelector()
                    .add(1, "panicBaby", p -> new AnimalAIPanicBaby<>(p, NAV, 1.25D))
                    .add(2, "melee", MeleeGoal::new)
                    .add(3, "findWater", p -> new AnimalAIFindWater<>(p, NAV))
                    .add(3, "leaveWater", p -> new AnimalAILeaveWater<>(p, NAV))
                    .add(4, "tempt", p -> new TemptGoal<>(p, NAV, 1.25D, EntityAnaconda::food, false))
                    .add(5, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(6, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.1D))
                    .add(7, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 60, 1.0D, 14, 7))
                    .add(8, "swim", p -> new SemiAquaticAIRandomSwimming<>(p, NAV, 1.5D, 7))
                    .add(9, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 25.0F))
                    .add(9, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(EntityAnaconda::isStrangling)))
        // Alex's Mobs' sinking swim controller in water, its ground move control on land.
        .motor(SwitchMotor.steering(mob -> mob.isInWater() && !mob.onGround, AquaticMotor.of(1.3F)))
        .walk(WalkProfile.NATURAL)
        // Alex's Mobs lets its head turn 3 degrees off its body and pitch 1.
        .headAlongBody()
        .fullDetail()
        .build();

    public static final int SEGMENTS = 7;
    /** Ticks a swallowed meal's bulge stays in each segment as it works down to the tail. */
    private static final int SWALLOW_PER_SEGMENT = 20;
    private static final List<Predicate<EntityLivingBase>> PREY = new ArrayList<>();
    static {
        // Alex's Mobs' villagers, passive land animals and the larger animals it hunts, that 1.7.10 or Mob Rewind has.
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
                || e instanceof EntityKangaroo
                || e instanceof EntityCrocodile
                || e instanceof EntitySnowLeopard
                || e instanceof EntityMoose
                || e instanceof EntityGeladaMonkey
                || e instanceof EntityCaiman);
    }

    private static final int FLAGS = 20, SHED_TIME = 21, SWALLOW = 22;
    private static final int FLAG_STRANGLING = 1, FLAG_YELLOW = 2;

    private final EntityAnacondaPart[] parts = new EntityAnacondaPart[SEGMENTS];
    private final float[] ringBuffer = new float[64];
    private int ringBufferIndex = -1;
    public float strangleProgress, prevStrangleProgress;
    private float walked;
    private int strangleTimer, shedCooldown, feedings, swimTimer = -1000, passiveFor;
    private boolean partsPlaced;

    public EntityAnaconda(World world) {
        super(world);
        setSize(.8F, .8F);
        ignoreFrustumCheck = true;
        for (int i = 0; i < SEGMENTS; i++) parts[i] = new EntityAnacondaPart(this, i);
    }

    /** Lets it hunt something besides Alex's Mobs' anaconda prey. */
    public static void registerPrey(Predicate<EntityLivingBase> prey) {
        PREY.add(prey);
    }

    private static boolean prey(EntityLivingBase e) {
        if (e instanceof EntityAnaconda) return false;
        for (Predicate<EntityLivingBase> p : PREY) if (p.test(e)) return true;
        return false;
    }

    public static boolean food(ItemStack stack) {
        return stack != null && (stack.getItem() == Items.chicken || stack.getItem() == Items.cooked_chicken);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(SHED_TIME, 0);
        dataWatcher.addObject(SWALLOW, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(40);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.15);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        byte b = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? b | bit : b & ~bit));
    }

    public boolean isStrangling() {
        return flag(FLAG_STRANGLING);
    }

    void setStrangling(boolean strangling) {
        flag(FLAG_STRANGLING, strangling);
    }

    public boolean isYellow() {
        return flag(FLAG_YELLOW);
    }

    public void setYellow(boolean yellow) {
        flag(FLAG_YELLOW, yellow);
    }

    public int getSheddingTime() {
        return dataWatcher.getWatchableObjectInt(SHED_TIME);
    }

    private void setSheddingTime(int time) {
        dataWatcher.updateObject(SHED_TIME, time);
    }

    public boolean isShedding() {
        return getSheddingTime() > 0;
    }

    /** Alex's Mobs scales a baby to three quarters. */
    public float scale() {
        return isChild() ? .75F : 1;
    }

    @Override
    public float getEyeHeight() {
        return isChild() ? .15F : .3F;
    }

    public EntityAnacondaPart[] getSegments() {
        return parts;
    }

    @Override
    public Entity[] getParts() {
        return parts;
    }

    @Override
    public World func_82194_d() {
        return worldObj;
    }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float amount) {
        return part instanceof EntityAnacondaPart && ((EntityAnacondaPart) part).getParent() == this
            && attackEntityFrom(source, amount);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return source != DamageSource.inWall && super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    public boolean canBePushed() {
        return !isStrangling();
    }

    @Override
    public void applyEntityCollision(Entity other) {
        if (!(other instanceof EntityAnacondaPart)) super.applyEntityCollision(other);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return food(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityAnaconda baby = new EntityAnaconda(worldObj);
        baby.setYellow(isYellow());
        return baby;
    }

    /** Food calms it for three to six minutes, unless it is a player who hurt it. */
    @Override
    public boolean interact(EntityPlayer player) {
        if (food(player.getHeldItem())) {
            setAttackTarget(null);
            passiveFor = 3600 + rand.nextInt(3600);
        }
        return super.interact(player);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setYellow(rand.nextBoolean());
        return super.onSpawnWithEgg(data);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        Material ground = worldObj.getBlock(x, y - 1, z)
            .getMaterial();
        return (MobConfig.anacondaSpawnRolls <= 1 || rand.nextInt(MobConfig.anacondaSpawnRolls) == 0)
            && (ground == Material.ground || ground == Material.grass
                || ground == Material.sand
                || ground == Material.clay
                || ground == Material.rock)
            && y < SpawnTerrain.seaLevel(worldObj) + 4
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.anaconda.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {
        if (isChild()) super.func_145780_a(x, y, z, block);
        else playSound("mobrewind:entity.anaconda.slither", 1, 1);
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.ANACONDA_SPAWN_EGG);
    }

    /** Its kill swells it, the bulge working down its body. */
    @Override
    public void onKillEntity(EntityLivingBase killed) {
        super.onKillEntity(killed);
        if (!worldObj.isRemote) dataWatcher.updateObject(SWALLOW, 0);
    }

    /** How swollen segment {@code index} is, nought to one, as a swallowed meal works down to the tail. */
    public float swell(int index, float partial) {
        int swallow = dataWatcher.getWatchableObjectInt(SWALLOW);
        if (swallow < 0) return 0;
        float along = (swallow + partial) / SWALLOW_PER_SEGMENT - index;
        return along < 0 || along > 1 ? 0 : MathHelper.sin((float) (along * Math.PI));
    }

    /** A meal heals it; every third one, if it hasn't lately, it starts shedding its skin. */
    void feed() {
        heal(10);
        feedings++;
        if (feedings >= 3 && feedings % 3 == 0 && shedCooldown <= 0) setSheddingTime(500 + rand.nextInt(500));
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        rotationYawHead = renderYawOffset = rotationYaw;
        prevStrangleProgress = strangleProgress;
        strangleProgress = MathHelper.clamp_float(strangleProgress + (isStrangling() ? 1 : -1), 0, 5);
        double dx = posX - prevPosX, dz = posZ - prevPosZ;
        walked += Math.sqrt(dx * dx + dz * dz) * .6;
        // The bite starts at tick zero. Check for a squeeze before advancing the coil timer.
        if (!worldObj.isRemote) serverTick();
        if (isStrangling()) {
            strangleTimer++;
            fallDistance = 0;
        } else strangleTimer = 0;
        updateSegments();
    }

    private void serverTick() {
        if (passiveFor > 0) passiveFor--;
        if (isStrangling()) strangle();
        swimTimer = isInWater() ? Math.max(swimTimer + 1, 0) : Math.min(swimTimer - 1, 0);
        if (shedCooldown > 0) shedCooldown--;
        if (getSheddingTime() > 0) {
            setSheddingTime(getSheddingTime() - 1);
            if (getSheddingTime() == 0) {
                double yaw = Math.toRadians(rotationYaw), back = 1 + rand.nextFloat();
                worldObj.spawnEntityInWorld(
                    new net.minecraft.entity.item.EntityItem(
                        worldObj,
                        posX + Math.sin(yaw) * back,
                        posY + .2,
                        posZ - Math.cos(yaw) * back,
                        new ItemStack(ModItems.SHED_SNAKE_SKIN)));
                shedCooldown = 1000 + rand.nextInt(2000);
            }
        }
        int swallow = dataWatcher.getWatchableObjectInt(SWALLOW);
        if (swallow >= 0) {
            if (++swallow >= SEGMENTS * SWALLOW_PER_SEGMENT) {
                swallow = -1;
                feed();
            }
            dataWatcher.updateObject(SWALLOW, swallow);
        }
    }

    /**
     * Alex's Mobs' coil: the head rides on its target's back and holds it still, squeezing it every second after two,
     * for a quarter of its health and at least 4.
     */
    private void strangle() {
        EntityLivingBase target = getAttackTarget();
        if (target == null || !target.isEntityAlive()) {
            setStrangling(false);
            return;
        }
        double radius = target.width * -.5, angle = Math.toRadians(target.renderYawOffset - 45);
        motionX = target.posX + radius * Math.sin(Math.PI + angle) - posX;
        motionY = target.posY + target.height - posY;
        motionZ = target.posZ + radius * Math.cos(angle) - posZ;
        Fling.launch(target, 0, target.onGround ? 0 : -.08, 0);
        if (strangleTimer >= 40 && strangleTimer % 20 == 0) target.attackEntityFrom(
            DamageSource.causeMobDamage(this),
            (float) Math.max(4, .25 * MathHelper.clamp_float(target.getMaxHealth(), 4, 50)));
        if (!target.isEntityAlive()) setStrangling(false);
    }

    @Override
    protected float func_110146_f(float yaw, float distance) {
        // Its body keeps its heading; the segments behind it do the turning.
        renderYawOffset = rotationYaw;
        return distance;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (MobLocomotion.trackSwimming(this)) return;
        if (isStrangling()) {
            // It holds on to its prey with no gravity, as Alex's Mobs' sets none.
            moveEntity(motionX, motionY, motionZ);
            motionX = motionY = motionZ = 0;
            return;
        }
        super.moveEntityWithHeading(strafe, forward);
        // Alex's Mobs' travel in water: 0.9 drag instead of vanilla's 0.8, no buoyancy, sinking idly.
        if (isInWater()) {
            motionX *= 1.125D;
            motionY = (motionY + .02D) * 1.125D;
            motionZ *= 1.125D;
            if (getAttackTarget() == null) motionY -= .005D;
        }
    }

    private float ringBuffer(int offset) {
        return ringBuffer[ringBufferIndex - offset & 63];
    }

    /** Alex's Mobs' {@code calcPartRotation}: the slither's sway, and the coil tightening as it squeezes. */
    private float partRotation(int i) {
        float f = 1 - strangleProgress * .2F;
        float intensity = (float) (MathHelper.clamp_float(strangleTimer * 3, 0, 100)
            * (1 + .2 * Math.sin(.15 * strangleTimer)));
        return (float) (40 * -Math.sin(walked * 3 - i)) * f + strangleProgress * .2F * i * intensity;
    }

    /** Places the seven segments behind the head, each off the one before, its yaw from the head's yaw history. */
    private void updateSegments() {
        if (ringBufferIndex < 0) {
            Arrays.fill(ringBuffer, rotationYaw);
            ringBufferIndex = 0;
        }
        ringBufferIndex = ringBufferIndex + 1 & 63;
        ringBuffer[ringBufferIndex] = rotationYaw;
        double[] prev = { posX, posY, posZ };
        EntityAnacondaPart.Type parentType = EntityAnacondaPart.Type.HEAD;
        float pitch = rotationPitch;
        for (int i = 0; i < SEGMENTS; i++) {
            EntityAnacondaPart part = parts[i];
            part.prevPosX = part.lastTickPosX = part.posX;
            part.prevPosY = part.lastTickPosY = part.posY;
            part.prevPosZ = part.lastTickPosZ = part.posZ;
            part.prevRotationYaw = part.rotationYaw;
            part.prevRotationPitch = part.rotationPitch;
            float history = ringBuffer(4 + i * 2);
            prev = part
                .place(parentType, prev, pitch, partRotation(i) + history, partRotation(i + 1) + history, partsPlaced);
            if (!partsPlaced) {
                part.prevPosX = part.lastTickPosX = part.posX;
                part.prevPosY = part.lastTickPosY = part.posY;
                part.prevPosZ = part.lastTickPosZ = part.posZ;
                part.prevRotationYaw = part.rotationYaw;
                part.prevRotationPitch = part.rotationPitch;
            }
            parentType = part.getPartType();
            pitch = part.rotationPitch;
        }
        partsPlaced = true;
    }

    @Override
    public boolean shouldEnterWater() {
        return getAttackTarget() == null && !shouldLeaveWater() && swimTimer <= -1000;
    }

    @Override
    public boolean shouldLeaveWater() {
        EntityLivingBase target = getAttackTarget();
        if (target != null && !target.isInWater()) return true;
        return swimTimer > 600 || isShedding();
    }

    @Override
    public boolean shouldStopMoving() {
        return isStrangling();
    }

    @Override
    public int getWaterSearchRange() {
        return 12;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Feedings", feedings);
        tag.setInteger("ShedTime", getSheddingTime());
        tag.setBoolean("Yellow", isYellow());
        tag.setInteger("ShedCooldown", shedCooldown);
        tag.setInteger("PassiveFor", passiveFor);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        feedings = tag.getInteger("Feedings");
        setSheddingTime(tag.getInteger("ShedTime"));
        setYellow(tag.getBoolean("Yellow"));
        shedCooldown = tag.getInteger("ShedCooldown");
        passiveFor = tag.getInteger("PassiveFor");
        ringBufferIndex = -1;
        partsPlaced = false;
    }

    @Override
    public void writeSpawnData(ByteBuf out) {
        out.writeByte(Math.max(0, ringBufferIndex));
        for (float yaw : ringBuffer) out.writeFloat(yaw);
    }

    @Override
    public void readSpawnData(ByteBuf in) {
        ringBufferIndex = in.readUnsignedByte() & 63;
        for (int i = 0; i < 64; i++) ringBuffer[i] = in.readFloat();
    }

    /**
     * Alex's Mobs' anaconda melee: within reach it bites for 4 and, if its target is no wider than two blocks, coils
     * round it; it bites again every quarter to half second until it holds on.
     */
    private static final class MeleeGoal extends ModernGoal<EntityAnaconda> {

        private int jumpAttemptCooldown;

        MeleeGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive();
        }

        @Override
        public void stop() {
            mob.setStrangling(false);
        }

        @Override
        public void tick() {
            if (jumpAttemptCooldown > 0) jumpAttemptCooldown--;
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null || !target.isEntityAlive()) return;
            if (jumpAttemptCooldown == 0 && mob.getDistanceToEntity(target) < 1 + target.width && !mob.isStrangling()) {
                target.attackEntityFrom(DamageSource.causeMobDamage(mob), 4);
                mob.setStrangling(target.width <= 2 && !(target instanceof EntityAnaconda));
                mob.playSound("mobrewind:entity.anaconda.attack", mob.getSoundVolume(), mob.getSoundPitch());
                jumpAttemptCooldown = 5 + mob.getRNG()
                    .nextInt(5);
            }
            if (mob.isStrangling()) navigation().stop();
            else navigation().moveTo(target, 1.3D);
        }
    }
}

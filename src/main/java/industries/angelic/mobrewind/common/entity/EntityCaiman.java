/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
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

import industries.angelic.behavioral.compat.alexsmobs.EggLayer;
import industries.angelic.behavioral.compat.alexsmobs.Follower;
import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFindWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIHurtByTargetNotBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeaveWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.alexsmobs.goal.LayEggGoal;
import industries.angelic.behavioral.compat.alexsmobs.goal.MateGoal;
import industries.angelic.behavioral.compat.alexsmobs.goal.SemiAquaticAIRandomSwimming;
import industries.angelic.behavioral.compat.alexsmobs.goal.TameableAIFollowOwnerWater;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreathAirGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.SitWhenOrderedToGoal;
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
import industries.angelic.mobrewind.common.block.BlockReptileEgg;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' caiman: a small swamp crocodilian that snatches small animals in its jaws and shakes them, and bellows
 * in the water, its back throwing up a ring of spray. Hatched near a player it is theirs, and it holds an owner's foe
 * in its jaws for good.
 */
public final class EntityCaiman extends EntityTameable implements SemiAquatic, EggLayer, Follower {

    /** Alex's Mobs' ground navigator on land, its {@code SemiAquaticPathNavigator} in water. */
    private static final NavProfile NAV = NavProfile.of(Either.of(Ground.walker(), Free.swimmer()));

    /** Alex's Mobs' caiman goals. */
    public static final Behavior<EntityCaiman> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityCaiman>targetSelector()
                .add(1, "hurtBy", p -> new AnimalAIHurtByTargetNotBaby<>(p, NAV, false))
                .add(2, "ownerHurtBy", p -> new TargetGoals.OwnerHurtBy<EntityCaiman>(p, NAV) {

                    @Override
                    public void start() {
                        super.start();
                        mob.tameAttackFlag = true;
                    }

                    @Override
                    public void stop() {
                        super.stop();
                        mob.tameAttackFlag = false;
                    }
                })
                .add(3, "ownerHurt", p -> new TargetGoals.OwnerHurt<EntityCaiman>(p, NAV) {

                    @Override
                    public void start() {
                        super.start();
                        mob.tameAttackFlag = true;
                    }

                    @Override
                    public void stop() {
                        super.stop();
                        mob.tameAttackFlag = false;
                    }
                })
                .add(
                    5,
                    "prey",
                    p -> ModernGoals.onlyWhen(
                        mob -> !mob.isChild() && !mob.isTamed(),
                        new EntityAINearestTarget3D<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            180,
                            false,
                            true,
                            EntityCaiman::prey)))
                .build(),
            ModernGoals.<EntityCaiman>goalSelector()
                .add(0, "sit", p -> new SitWhenOrderedToGoal<>(p, NAV))
                .add(1, "mate", p -> new MateGoal<>(p, NAV, 1.0D))
                .add(1, "layEgg", p -> new LayEggGoal<>(p, NAV, 1.0D))
                .add(2, "melee", Melee::new)
                .add(3, "breathAir", p -> new BreathAirGoal<>(p, NAV))
                .add(4, "followOwner", p -> new TameableAIFollowOwnerWater<>(p, NAV, 1.1D, 4.0F, 2.0F, false))
                .add(6, "tempt", p -> new TemptGoal<>(p, NAV, 1.1D, EntityCaiman::breedingFood, false))
                .add(7, "findWater", p -> new AnimalAIFindWater<>(p, NAV))
                .add(7, "leaveWater", p -> new AnimalAILeaveWater<>(p, NAV))
                .add(8, "bellow", Bellow::new)
                .add(9, "swim", p -> new SemiAquaticAIRandomSwimming<>(p, NAV, 1.0D, 30))
                .add(10, "stroll", p -> new RandomStrollGoal<>(p, NAV, 1.0D, 60))
                .add(11, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .add(11, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .build(),
            ModernGoals.controls(EntityCaiman::orderedToSit)))
        // Alex's Mobs' AquaticMoveController in water, its ground move control on land.
        .motor(SwitchMotor.steering(mob -> mob.isInWater() && !mob.onGround, AquaticMotor.of(1.1F)))
        .walk(WalkProfile.NATURAL)
        .build();

    private static final List<Predicate<EntityLivingBase>> PREY = new ArrayList<>();
    static {
        // Alex's Mobs' caiman targets that 1.7.10 or Mob Rewind has.
        registerPrey(
            e -> e instanceof EntityChicken || e instanceof EntityCrow
                || e instanceof EntityJerboa
                || e instanceof EntityRainFrog
                || e instanceof EntitySugarGlider
                || e instanceof EntityBananaSlug);
    }

    private static final int COMMAND = 20, FLAGS = 21, HELD_MOB = 22;
    private static final int FLAG_BELLOWING = 1, FLAG_HAS_EGG = 2;

    public float prevSitProgress, sitProgress, prevHoldProgress, holdProgress, prevSwimProgress, swimProgress,
        prevVibrateProgress, vibrateProgress;
    private int swimTimer = -1000;
    private int bellowCooldown = 100 + rand.nextInt(1000);
    private boolean tameAttackFlag;

    public EntityCaiman(World world) {
        super(world);
        setSize(1.3F, .6F);
    }

    /** Lets it hunt something besides Alex's Mobs' caiman targets. */
    public static void registerPrey(Predicate<EntityLivingBase> prey) {
        PREY.add(prey);
    }

    private static boolean prey(EntityLivingBase e) {
        if (e instanceof EntityCaiman) return false;
        for (Predicate<EntityLivingBase> p : PREY) if (p.test(e)) return true;
        return false;
    }

    /**
     * Alex's Mobs breeds it on catfish, not in Mob Rewind yet, and heals it with any fish; here raw and cooked fish do
     * both.
     */
    public static boolean breedingFood(ItemStack stack) {
        return stack != null && (stack.getItem() == Items.fish || stack.getItem() == Items.cooked_fished);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(COMMAND, 0);
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(HELD_MOB, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(3);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    /** Alex's Mobs gives it 8 armor. */
    @Override
    public int getTotalArmorValue() {
        return super.getTotalArmorValue() + 8;
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean value) {
        byte b = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? b | bit : b & ~bit));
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
        return getCommand() == 1;
    }

    public boolean isBellowing() {
        return flag(FLAG_BELLOWING);
    }

    void setBellowing(boolean bellowing) {
        flag(FLAG_BELLOWING, bellowing);
    }

    @Override
    public boolean hasEgg() {
        return flag(FLAG_HAS_EGG);
    }

    @Override
    public void setHasEgg(boolean egg) {
        flag(FLAG_HAS_EGG, egg);
    }

    @Override
    public boolean isEggHabitat(World world, int x, int y, int z) {
        return BlockReptileEgg.isProperHabitat(world, x, y, z);
    }

    /** Alex's Mobs lays three caiman eggs at once. */
    @Override
    public boolean layEgg(World world, int x, int y, int z) {
        if (!world.isAirBlock(x, y + 1, z)) return false;
        world.playSoundEffect(x + .5, y + 1, z + .5, "dig.stone", .3F, .9F + rand.nextFloat() * .2F);
        return world.setBlock(x, y + 1, z, ModBlocks.CAIMAN_EGG, BlockReptileEgg.metadata(0, 3), 3);
    }

    public int getHeldMobId() {
        return dataWatcher.getWatchableObjectInt(HELD_MOB);
    }

    void setHeldMobId(int id) {
        dataWatcher.updateObject(HELD_MOB, id);
    }

    public Entity getHeldMob() {
        int id = getHeldMobId();
        return id == -1 ? null : worldObj.getEntityByID(id);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return breedingFood(stack);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other instanceof EntityCaiman && other != this && isInLove() && other.isInLove();
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityCaiman(worldObj);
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
    public void applyEntityCollision(Entity entity) {
        if (getHeldMobId() == -1) super.applyEntityCollision(entity);
    }

    @Override
    public boolean canDespawn() {
        return !isTamed() && super.canDespawn();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 2;
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        Material ground = worldObj.getBlock(x, y - 1, z)
            .getMaterial();
        return (MobConfig.caimanSpawnRolls <= 1 || rand.nextInt(MobConfig.caimanSpawnRolls) == 0)
            && (ground == Material.ground || ground == Material.grass
                || ground == Material.sand
                || ground == Material.clay
                || ground == Material.rock)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    @Override
    protected String getLivingSound() {
        return isChild() ? "mobrewind:entity.crocodile.baby" : "mobrewind:entity.caiman.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.caiman.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.CAIMAN_SPAWN_EGG);
    }

    private static void consume(EntityPlayer p, ItemStack s) {
        if (!p.capabilities.isCreativeMode && --s.stackSize <= 0)
            p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
    }

    @Override
    public boolean interact(EntityPlayer p) {
        ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() == Items.name_tag && held.hasDisplayName()) return false;
        if (held != null && held.getItem() == ModItems.CAIMAN_SPAWN_EGG) return held.getItem()
            .itemInteractionForEntity(held, p, this);
        if (isTamed() && breedingFood(held) && getHealth() < getMaxHealth()) {
            if (!worldObj.isRemote) {
                consume(p, held);
                playSound("random.eat", getSoundVolume(), getSoundPitch());
                heal(5);
            }
            return true;
        }
        if (super.interact(p)) return true;
        if (!isTamed() || !func_152114_e(p) || isBreedingItem(held)) return false;
        if (worldObj.isRemote) return true;
        setCommand((getCommand() + 1) % 3);
        p.addChatMessage(
            new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevHoldProgress = holdProgress;
        prevSwimProgress = swimProgress;
        prevSitProgress = sitProgress;
        prevVibrateProgress = vibrateProgress;
        boolean ground = !isInWater();
        swimProgress = MathHelper.clamp_float(swimProgress + (ground ? -1 : 1), 0, 5);
        vibrateProgress = MathHelper.clamp_float(vibrateProgress + (isBellowing() ? 1 : -1), 0, 5);
        sitProgress = MathHelper.clamp_float(sitProgress + (isSitting() && ground ? 1 : -1), 0, 5);
        holdProgress = MathHelper.clamp_float(holdProgress + (getHeldMobId() != -1 ? 2.5F : -2.5F), 0, 5);
        if (worldObj.isRemote) {
            if (!ground && isBellowing()) splashRing();
        } else if (isInWater()) swimTimer++;
        else {
            if (isBellowing()) setBellowing(false);
            swimTimer--;
        }
        if (bellowCooldown > 0) bellowCooldown--;
    }

    /** Spray thrown up in a ring around its vibrating back. */
    private void splashRing() {
        int particles = 4 + rand.nextInt(3);
        double y = waterSurface();
        for (int i = 0; i <= particles; i++) {
            double angle = (double) i / particles * Math.PI * 2;
            worldObj.spawnParticle("splash", posX + Math.sin(angle), y, posZ + Math.cos(angle), 0, .3, 0);
        }
    }

    /** The height of the water surface over it, or its feet out of water. */
    double waterSurface() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ);
        int y = MathHelper.floor_double(boundingBox.minY);
        if (worldObj.getBlock(x, y, z)
            .getMaterial() != Material.water) return boundingBox.minY;
        while (worldObj.getBlock(x, y + 1, z)
            .getMaterial() == Material.water) y++;
        int meta = worldObj.getBlockMetadata(x, y, z);
        return y + 1 - (meta >= 8 ? 0 : (meta + 1) / 9F);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (MobLocomotion.trackSwimming(this)) return;
        if (orderedToSit()) {
            super.moveEntityWithHeading(0, 0);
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

    @Override
    public boolean shouldEnterWater() {
        return !shouldLeaveWater() && swimTimer <= -1000 || bellowCooldown == 0;
    }

    @Override
    public boolean shouldLeaveWater() {
        EntityLivingBase target = getAttackTarget();
        if (target != null && !target.isInWater()) return true;
        return swimTimer > 600 && !isBellowing();
    }

    @Override
    public boolean shouldStopMoving() {
        return orderedToSit();
    }

    @Override
    public int getWaterSearchRange() {
        return 12;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("HasEgg", hasEgg());
        tag.setBoolean("Bellowing", isBellowing());
        tag.setInteger("CaimanCommand", getCommand());
        tag.setInteger("BellowCooldown", bellowCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setHasEgg(tag.getBoolean("HasEgg"));
        setBellowing(tag.getBoolean("Bellowing"));
        bellowCooldown = tag.getInteger("BellowCooldown");
        setCommand(tag.getInteger("CaimanCommand"));
    }

    /**
     * Alex's Mobs' {@code CaimanAIMelee}: within two blocks of its target it grabs it, dragging it to its jaws and
     * biting it every 25 ticks it holds on. A wild caiman lets go at once and grabs again shortly; a tamed one fighting
     * for its owner holds on for 300.
     */
    private static final class Melee extends ModernGoal<EntityCaiman> {

        private int grabTime;

        Melee(String path) {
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
            mob.setHeldMobId(-1);
            grabTime = 0;
        }

        @Override
        public void tick() {
            if (grabTime < 0) grabTime++;
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            double reach = (mob.width + target.width) / 2, distance = mob.getDistanceToEntity(target);
            boolean holding = false;
            if (distance < reach + 2 && grabTime >= 0) {
                if (grabTime % 25 == 0) target.attackEntityFrom(
                    mob.isTamed() ? DamageSource.drown : DamageSource.causeMobDamage(mob),
                    (float) mob.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                        .getAttributeValue());
                grabTime++;
                double[] jaw = jaw();
                double dx = jaw[0] - target.posX, dz = jaw[2] - target.posZ, length = Math.sqrt(dx * dx + dz * dz);
                if (length > 1E-4) Fling.launch(
                    target,
                    target.motionX * .6 + dx / length * .35,
                    target.motionY * .6,
                    target.motionZ * .6 + dz / length * .35);
                holding = true;
                if (grabTime > (mob.isTamed() && mob.tameAttackFlag ? 300 : 2)) grabTime = -10;
            }
            mob.setHeldMobId(holding ? target.getEntityId() : -1);
            if (distance > reach && !holding) {
                lookControl().setLookAt(target, 30, 30);
                navigation().moveTo(target, 1.2D);
            }
        }

        /** Just ahead of its jaws, where it shakes what it holds. */
        private double[] jaw() {
            double pitch = Math.toRadians(mob.rotationPitch), yaw = Math.toRadians(mob.rotationYawHead);
            double forward = Math.cos(pitch) + .1 * Math.sin(pitch), up = -.1 * Math.cos(pitch) + Math.sin(-pitch);
            return new double[] { mob.posX - Math.sin(yaw) * forward, mob.posY + mob.getEyeHeight() + up,
                mob.posZ + Math.cos(yaw) * forward };
        }
    }

    /**
     * Alex's Mobs' {@code CaimanAIBellow}: now and then, with nothing to fight, it floats at the surface and bellows
     * for three seconds.
     */
    private static final class Bellow extends ModernGoal<EntityCaiman> {

        private int bellowTime;

        Bellow(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mob.getAttackTarget() == null && mob.bellowCooldown <= 0 && mob.isInWater() && !mob.shouldFollow();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && bellowTime < 60;
        }

        @Override
        public void stop() {
            bellowTime = 0;
            mob.bellowCooldown = 1000 + mob.getRNG()
                .nextInt(1000);
            mob.setBellowing(false);
        }

        @Override
        public void tick() {
            if (!mob.isInWater()) return;
            navigation().stop();
            double depth = mob.waterSurface() - mob.boundingBox.minY;
            double rise = depth > .3 ? Math.min((depth - .3) * (depth - .3) * .08, .04) : -.02;
            moveControl().launch(mob.motionX, rise, mob.motionZ);
            if (depth > .19 && depth < .5) {
                bellowTime++;
                mob.playSound("mobrewind:entity.caiman.splash", 1, mob.getSoundPitch());
                mob.setBellowing(true);
            }
        }
    }
}

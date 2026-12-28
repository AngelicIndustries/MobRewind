/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import industries.angelic.behavioral.compat.alexsmobs.Follower;
import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFindWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeaveWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.SemiAquaticAIRandomSwimming;
import industries.angelic.behavioral.compat.alexsmobs.goal.TameableAIFollowOwnerWater;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.SitWhenOrderedToGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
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
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' mudskipper: a walking fish of muddy swamp shores that hops between mud and water. Two of them square up
 * now and then, fins raised, circling and bumping; one that is fought spits mud. A lobster tail may tame it, and it
 * follows, wanders or sits as told. A water bucket scoops it up.
 */
public final class EntityMudskipper extends EntityTameable implements SemiAquatic, Follower, Bucketable, ModernGait {

    /** Alex's Mobs' wide ground navigator on land, its semi-aquatic one in water. */
    private static final NavProfile NAV = NavProfile.of(Either.of(Ground.walker(), Free.swimmer()));

    /** Alex's Mobs' mudskipper goals. */
    public static final Behavior<EntityMudskipper> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityMudskipper>targetSelector()
                    .add(1, "ownerHurtBy", p -> new TargetGoals.OwnerHurtBy<>(p, NAV))
                    .add(2, "ownerHurt", p -> new TargetGoals.OwnerHurt<>(p, NAV))
                    .add(
                        3,
                        "hurtBy",
                        p -> ModernGoals.onlyWhen(EntityMudskipper::isTamed, new TargetGoals.HurtBy<>(p, NAV, false)))
                    .build(),
                ModernGoals.<EntityMudskipper>goalSelector()
                    .add(0, "sit", p -> new SitWhenOrderedToGoal<>(p, NAV))
                    .add(1, "followOwner", p -> new TameableAIFollowOwnerWater<>(p, NAV, 1.3D, 4.0F, 2.0F, false))
                    .add(2, "attack", AttackGoal::new)
                    .add(3, "findWater", p -> new AnimalAIFindWater<>(p, NAV))
                    .add(3, "leaveWater", p -> new AnimalAILeaveWater<>(p, NAV))
                    .add(4, "tempt", p -> new TemptGoal<>(p, NAV, 1.1D, EntityMudskipper::tameable, false))
                    .add(5, "breed", p -> new BreedGoal<>(p, NAV, .8D))
                    .add(6, "panic", p -> new PanicGoal<>(p, NAV, 1.0D))
                    .add(7, "display", DisplayGoal::new)
                    .add(8, "swim", p -> new SemiAquaticAIRandomSwimming<>(p, NAV, 1.0D, 80))
                    .add(9, "stroll", p -> new RandomStrollGoal<>(p, NAV, 1.0D, 120))
                    .add(10, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .add(11, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                    .build(),
                ModernGoals.controls(EntityMudskipper::orderedToSit)))
        .walk(WalkProfile.NATURAL)
        // AnimalSwimMoveControllerSink(this, 1.3F, 1F) in water, MoveControl on land.
        .motor(
            SwitchMotor
                .steering(EntityMudskipper::isInWater, DolphinMotor.of(DolphinMotor.Profile.sinking(1.3F, 1.0F))))
        .build();

    private static final int FLAGS = 20, DISPLAY_ANGLE = 21, MOUTH_TICKS = 22, COMMAND = 23, PARTNER = 24;
    private static final int FLAG_DISPLAYING = 1, FLAG_FROM_BUCKET = 2;

    public float prevSitProgress, sitProgress, prevSwimProgress, swimProgress, prevDisplayProgress, displayProgress,
        prevMudProgress, mudProgress, prevDisplayAngle;
    float nextDisplayAngle;
    boolean displayDirection, instantlyTriggerDisplay;
    int displayTimer, displayCooldown;
    private int swimTimer = -1000;

    public EntityMudskipper(World world) {
        super(world);
        setSize(.7F, .44F);
        displayCooldown = 100 + rand.nextInt(100);
    }

    /** Alex's Mobs' {@code mudskipper_tameables}: lobster tails. */
    private static boolean tameable(ItemStack stack) {
        return stack != null
            && (stack.getItem() == ModItems.LOBSTER_TAIL || stack.getItem() == ModItems.COOKED_LOBSTER_TAIL);
    }

    /** Alex's Mobs' {@code insect_items}, its {@code mudskipper_foodstuffs}. */
    private static boolean insect(ItemStack stack) {
        return stack != null && (stack.getItem() == ModItems.MAGGOT || stack.getItem() == ModItems.MOSQUITO_LARVA
            || stack.getItem() == ModItems.LEAFCUTTER_ANT_PUPA);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(DISPLAY_ANGLE, 0F);
        dataWatcher.addObject(MOUTH_TICKS, 0);
        dataWatcher.addObject(COMMAND, 0);
        dataWatcher.addObject(PARTNER, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(12);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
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

    public boolean isDisplaying() {
        return flag(FLAG_DISPLAYING);
    }

    void setDisplaying(boolean displaying) {
        flag(FLAG_DISPLAYING, displaying);
    }

    public boolean isFromBucket() {
        return flag(FLAG_FROM_BUCKET);
    }

    /** How far it leans as it displays, turned a degree a tick toward where its display swings it. */
    public float getDisplayAngle() {
        return dataWatcher.getWatchableObjectFloat(DISPLAY_ANGLE);
    }

    public boolean isMouthOpen() {
        return dataWatcher.getWatchableObjectInt(MOUTH_TICKS) > 0;
    }

    void openMouth(int ticks) {
        dataWatcher.updateObject(MOUTH_TICKS, ticks);
    }

    /** The mudskipper it displays at, or null. */
    EntityMudskipper getPartner() {
        Entity e = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(PARTNER));
        return e instanceof EntityMudskipper ? (EntityMudskipper) e : null;
    }

    void setPartner(EntityMudskipper partner) {
        dataWatcher.updateObject(PARTNER, partner == null ? -1 : partner.getEntityId());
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

    /** Whether it could square up to that one: grown, free, on the ground, not displaying and rested. */
    boolean canDisplayWith(EntityMudskipper other) {
        return !other.isChild() && !other.orderedToSit()
            && !other.shouldFollow()
            && other.onGround
            && other.getPartner() == null
            && other.displayCooldown == 0;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return insect(stack) || tameable(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityMudskipper(worldObj);
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.mudskipper.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        playSound("mobrewind:entity.mudskipper.walk", 1, 1);
    }

    /** Alex's Mobs' loot: a tropical fish, here a clownfish. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        entityDropItem(new ItemStack(Items.fish, 1, 2), 0);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.MUDSKIPPER_SPAWN_EGG);
    }

    /** On mud, Et Futurum's if it is there, or on a swamp's muddy shore beside water. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        if (!(MobConfig.mudskipperSpawnRolls <= 1 || rand.nextInt(MobConfig.mudskipperSpawnRolls) == 0)
            || !worldObj.checkNoEntityCollision(boundingBox)
            || !worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty())
            return false;
        Block below = worldObj.getBlock(x, y - 1, z);
        if (mud(below)) return true;
        BiomeGenBase biome = worldObj.getBiomeGenForCoords(x, z);
        if (!BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SWAMP)
            || below != Blocks.grass && below != Blocks.dirt && below != Blocks.clay) return false;
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) if (worldObj.getBlock(x + dx, y - 1, z + dz) == Blocks.water) return true;
        return false;
    }

    private static boolean mud(Block block) {
        Object name = Block.blockRegistry.getNameForObject(block);
        return "etfuturum:mud".equals(name) || "etfuturum:mangrove_roots".equals(name)
            || "etfuturum:muddy_mangrove_roots".equals(name);
    }

    /** Standing on mud, it sinks into it a little. */
    boolean onMud() {
        return mud(
            worldObj.getBlock(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY - .5),
                MathHelper.floor_double(posZ)));
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && source.getSourceOfDamage() instanceof EntityLivingBase) openMouth(10);
        return hurt;
    }

    private static void consume(EntityPlayer p, ItemStack s) {
        if (!p.capabilities.isCreativeMode && --s.stackSize <= 0)
            p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
    }

    /**
     * A lobster tail tames it half the time; tame and hurt, an insect heals it; its owner tells it to follow, wander or
     * sit; a water bucket scoops it up.
     */
    @Override
    public boolean interact(EntityPlayer p) {
        ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() == Items.name_tag && held.hasDisplayName()) return false;
        if (!isTamed() && tameable(held)) {
            if (!worldObj.isRemote) {
                consume(p, held);
                openMouth(10);
                playSound("random.eat", getSoundVolume(), getSoundPitch());
                if (rand.nextInt(2) == 0) {
                    setTamed(true);
                    func_152115_b(
                        p.getUniqueID()
                            .toString());
                    setCommand(1);
                    worldObj.setEntityState(this, (byte) 7);
                } else worldObj.setEntityState(this, (byte) 6);
            }
            return true;
        }
        if (isTamed() && insect(held) && getHealth() < getMaxHealth()) {
            if (!worldObj.isRemote) {
                consume(p, held);
                openMouth(10);
                playSound("random.eat", getSoundVolume(), getSoundPitch());
                heal(5);
            }
            return true;
        }
        if (super.interact(p)) return true;
        if (held != null && held.getItem() == Items.water_bucket) return Bucketable.pickUp(this, p);
        if (!isTamed() || !func_152114_e(p) || isBreedingItem(held)) return false;
        if (worldObj.isRemote) return true;
        setCommand((getCommand() + 1) % 3);
        p.addChatMessage(
            new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
        return true;
    }

    @Override
    public ItemStack saveToBucket() {
        ItemStack bucket = new ItemStack(ModItems.MUDSKIPPER_BUCKET);
        NBTTagCompound data = new NBTTagCompound(), tag = new NBTTagCompound();
        writeEntityToNBT(data);
        tag.setTag("MudskipperData", data);
        bucket.setTagCompound(tag);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
        return bucket;
    }

    @Override
    public void loadFromBucket(ItemStack bucket) {
        if (bucket.hasTagCompound() && bucket.getTagCompound()
            .hasKey("MudskipperData"))
            readEntityFromNBT(
                bucket.getTagCompound()
                    .getCompoundTag("MudskipperData"));
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        flag(FLAG_FROM_BUCKET, true);
    }

    @Override
    protected boolean canDespawn() {
        return !isFromBucket() && !isTamed() && !hasCustomNameTag();
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevSwimProgress = swimProgress;
        prevSitProgress = sitProgress;
        prevDisplayProgress = displayProgress;
        prevMudProgress = mudProgress;
        prevDisplayAngle = getDisplayAngle();
        displayProgress = MathHelper.clamp_float(displayProgress + (isDisplaying() ? 1 : -1), 0, 5);
        sitProgress = MathHelper.clamp_float(sitProgress + (orderedToSit() ? 1 : -1), 0, 5);
        mudProgress = MathHelper.clamp_float(mudProgress + (onMud() ? .5F : -.5F), 0, 1);
        swimProgress = MathHelper.clamp_float(swimProgress + (!onGround && isInWater() ? 1 : -1), 0, 5);
        if (displayCooldown > 0) displayCooldown--;
        if (worldObj.isRemote) return;
        swimTimer += isInWater() ? 1 : -1;
        float angle = getDisplayAngle();
        if (angle != nextDisplayAngle)
            dataWatcher.updateObject(DISPLAY_ANGLE, angle + MathHelper.clamp_float(nextDisplayAngle - angle, -1, 1));
        int mouth = dataWatcher.getWatchableObjectInt(MOUTH_TICKS);
        if (mouth > 0) openMouth(mouth - 1);
    }

    /** Ordered to sit, it stays put; in water it swims with drag. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (MobLocomotion.trackSwimming(this)) return;
        if (orderedToSit()) {
            super.moveEntityWithHeading(0, 0);
            return;
        }
        if (!isInWater()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        moveFlying(strafe, forward, getAIMoveSpeed());
        moveEntity(motionX, motionY, motionZ);
        motionX *= .9;
        motionY *= .9;
        motionZ *= .9;
        MobLocomotion.updateSwimGait(this);
    }

    /** Its gait follows how far it went across. */
    @Override
    public float gaitTarget(double dx, double dy, double dz) {
        return (float) Math.hypot(dx, dz) * 8;
    }

    @Override
    public boolean shouldEnterWater() {
        return (getAITarget() != null || swimTimer <= -1000) && !isDisplaying();
    }

    @Override
    public boolean shouldLeaveWater() {
        return swimTimer > 200 || isDisplaying();
    }

    @Override
    public boolean shouldStopMoving() {
        return orderedToSit();
    }

    @Override
    public int getWaterSearchRange() {
        return 10;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("FromBucket", isFromBucket());
        tag.setInteger("DisplayCooldown", displayCooldown);
        tag.setInteger("MudskipperCommand", getCommand());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        flag(FLAG_FROM_BUCKET, tag.getBoolean("FromBucket"));
        displayCooldown = tag.getInteger("DisplayCooldown");
        setCommand(tag.getInteger("MudskipperCommand"));
    }

    /**
     * Alex's Mobs' {@code MudskipperAIAttack}: it follows its foe, backs off from close up, and spits mud at it from
     * eight blocks or less, every half to one second.
     */
    private static final class AttackGoal extends ModernGoal<EntityMudskipper> {

        private int shootCooldown;

        AttackGoal(String path) {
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
            shootCooldown = 0;
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            boolean keepFollowing = true;
            if (shootCooldown > 0) shootCooldown--;
            if (mob.getEntitySenses()
                .canSee(target)) {
                float distance = mob.getDistanceToEntity(target);
                if (distance < mob.width + target.width + 3) {
                    keepFollowing = false;
                    lookControl().setLookAt(target, 360, 360);
                    moveControl().strafe(-3, 0, target);
                }
                if (distance < 8 && shootCooldown == 0) {
                    EntityMudBall ball = new EntityMudBall(mob.worldObj, mob);
                    double dx = target.posX - ball.posX, dy = target.posY + target.height * .3 - ball.posY,
                        dz = target.posZ - ball.posZ;
                    float arc = MathHelper.sqrt_double(dx * dx + dz * dz) * .4F;
                    ball.setThrowableHeading(dx, dy + arc, dz, 1, 10);
                    mob.playSound(
                        "mobrewind:entity.mudskipper.spit",
                        1,
                        1 + (random().nextFloat() - random().nextFloat()) * .2F);
                    mob.worldObj.spawnEntityInWorld(ball);
                    shootCooldown = 10 + random().nextInt(10);
                    mob.openMouth(10);
                }
            }
            if (keepFollowing) navigation().moveTo(target, 1.5D);
            else navigation().stop();
        }
    }

    /**
     * Alex's Mobs' {@code MudskipperAIDisplay}: now and then two mudskippers within sixteen blocks square up, fins
     * raised, circle each other and bump, for up to twenty seconds, then rest ten to twenty. Alex's Mobs only starts
     * one
     * in the air, which hardly happens; this starts on the ground, as its partner must be.
     */
    private static final class DisplayGoal extends ModernGoal<EntityMudskipper> {

        private EntityMudskipper partner;
        private float angle;
        private double centerX, centerY, centerZ;
        private boolean centered;

        DisplayGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean free() {
            return !mob.shouldFollow() && !mob.orderedToSit()
                && !mob.isInLove()
                && mob.riddenByEntity == null
                && mob.ridingEntity == null
                && !mob.isChild()
                && mob.getAttackTarget() == null;
        }

        @Override
        public boolean canUse() {
            if (mob.isDisplaying() || !free() || !mob.onGround || mob.displayCooldown > 0) return false;
            if (!mob.instantlyTriggerDisplay && random().nextInt(30) != 0) return false;
            mob.instantlyTriggerDisplay = false;
            EntityMudskipper known = mob.getPartner();
            if (known != null) {
                partner = known;
                return partner.displayCooldown == 0;
            }
            EntityMudskipper found = null;
            double best = Double.MAX_VALUE;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityMudskipper.class, mob.boundingBox.expand(16, 16, 16))) {
                EntityMudskipper other = (EntityMudskipper) o;
                if (other != mob && mob.canDisplayWith(other) && mob.getDistanceSqToEntity(other) < best) {
                    best = mob.getDistanceSqToEntity(other);
                    found = other;
                }
            }
            if (found == null) return false;
            mob.setPartner(found);
            found.setPartner(mob);
            found.instantlyTriggerDisplay = true;
            partner = found;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return free() && partner != null
                && partner.isEntityAlive()
                && mob.displayCooldown == 0
                && partner.displayCooldown == 0;
        }

        @Override
        public void start() {
            mob.displayTimer = 0;
            angle = 0;
            centered = false;
            setDirection(random().nextBoolean());
        }

        private void setDirection(boolean direction) {
            mob.displayDirection = direction;
            partner.displayDirection = !direction;
        }

        @Override
        public void stop() {
            centered = false;
            mob.setDisplaying(false);
            mob.setPartner(null);
            mob.displayTimer = 0;
            angle = 0;
            navigation().stop();
            if (partner != null) {
                partner.setDisplaying(false);
                partner.setPartner(null);
                partner.displayTimer = 0;
                partner = null;
            }
        }

        @Override
        public void tick() {
            if (partner == null) return;
            if (!centered || random().nextInt(100) == 0) {
                centerX = (mob.posX + partner.posX) / 2;
                centerY = (mob.posY + partner.posY) / 2;
                centerZ = (mob.posZ + partner.posZ) / 2;
                centered = true;
            }
            mob.setDisplaying(true);
            double dx = mob.posX - partner.posX, dz = mob.posZ - partner.posZ, dy = Math.abs(mob.posY - partner.posY);
            double across = Math.sqrt(dx * dx + dz * dz);
            if (across > 3) {
                navigation().moveTo(partner, 1.0D);
                return;
            }
            float speed = random().nextFloat() * .5F + .8F;
            if (mob.displayDirection) {
                if (angle < 180) angle += 10;
                else mob.displayDirection = false;
            }
            if (!mob.displayDirection) {
                if (angle > -180) angle -= 10;
                else mob.displayDirection = true;
            }
            if (across < .8F && mob.onGround && partner.onGround) {
                lookControl().setLookAt(partner, 360, 360);
                setDirection(!mob.displayDirection);
                mob.openMouth(10 + random().nextInt(20));
                partner.motionX += .2F * random().nextFloat();
                partner.motionY += .35F;
                partner.motionZ += .2F * random().nextFloat();
            }
            double radius = 1.5F + random().nextFloat(), turn = Math.toRadians(angle);
            navigation().moveTo(centerX + radius * Math.sin(turn), centerY, centerZ + radius * Math.cos(turn), speed);
            mob.nextDisplayAngle = angle;
            mob.displayTimer++;
            partner.displayTimer++;
            if (mob.displayTimer > 400 || dy > 2) {
                navigation().stop();
                mob.displayTimer = 0;
                partner.displayTimer = 0;
                mob.displayCooldown = 200 + random().nextInt(200);
                partner.displayCooldown = 200 + partner.getRNG()
                    .nextInt(200);
                stop();
            }
        }
    }
}

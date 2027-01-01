/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.Follower;
import industries.angelic.behavioral.compat.alexsmobs.goal.FlyingAIFollowOwner;
import industries.angelic.behavioral.compat.alexsmobs.goal.TameableAITempt;
import industries.angelic.behavioral.compat.modern.Controls;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.RandomPos;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.entity.ai.BirdFlight;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' flutter: a small flower-headed cave flyer that bobs through the air in jellyfish pulses. Fed flowers it
 * hasn't tried it warms to its feeder and is tamed; tame, it follows, wanders or sits, spits pollen at what attacks its
 * owner, heals on flowers, breeds on bone meal and can be potted in a flower pot, toughening it, and carried off in it.
 * <p>
 * 1.7.10 has no lush caves: it spawns on moss blocks, Et Futurum's, in the dark under the surface. Each flower colour
 * counts as its own flower, as each is in modern versions; and 1.7.10's azaleas don't bloom when it breeds.
 */
public final class EntityFlutter extends EntityTameable implements Follower {

    private static final NavProfile WALK = NavProfile.MODERN_WALKER;

    /** On foot by path; in the air straight there, as Alex's Mobs' direct navigator goes. */
    private static final NavProfile NAV = WALK.whenever(
        EntityFlutter::isFlying,
        NavProfile.of(Free.flyer())
            .direct());

    /** Alex's Mobs' flutter goals. */
    public static final Behavior<EntityFlutter> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityFlutter>targetSelector()
                .add(1, "ownerHurtBy", p -> new TargetGoals.OwnerHurtBy<>(p, NAV))
                .add(2, "ownerHurt", p -> new TargetGoals.OwnerHurt<>(p, NAV))
                .build(),
            ModernGoals.<EntityFlutter>goalSelector()
                .add(0, "float", p -> new FloatGoal<>(p, NAV))
                .add(1, "flyAwayFromTarget", FlyAwayFromTargetGoal::new)
                .add(
                    2,
                    "tempt",
                    p -> new TameableAITempt<EntityFlutter>(p, NAV, 1.1D, EntityFlutter::breedable, false) {

                        @Override
                        public boolean canUse() {
                            return super.canUse() || mob.temptedByFlowers();
                        }
                    })
                .add(3, "followOwner", p -> new FlyingAIFollowOwner<>(p, NAV, 1.3D, 7.0F, 2.0F, false))
                .add(4, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                .add(5, "walkIdle", WalkIdleGoal::new)
                .add(6, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 15.0F))
                .add(7, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls(EntityFlutter::orderedToSit)))
        .walk(WalkProfile.NATURAL)
        // FlightMoveController(this, 1, false, true) in the air, MoveControl on the ground.
        .motor(
            SwitchMotor.flying(
                EntityFlutter::isFlying,
                FlightMotor.Profile.thrust(1.0F)
                    .facingTarget(false)
                    .withYSupport()))
        .headAlongBody()
        .build();

    private static final int FLUTTER_PITCH = 20, FLAGS = 21, COMMAND = 22, SHAKING_HEAD = 23;
    private static final int FLAG_FLYING = 1, FLAG_POTTED = 2, FLAG_TENTACLING = 4, FLAG_SHOOTING = 8;

    public float prevFlyProgress, flyProgress, prevShootProgress, shootProgress, prevSitProgress, sitProgress,
        prevFlutterPitch, tentacleProgress, prevTentacleProgress, flutterRotation;
    private float rotationVelocity, randomMotionSpeed;
    private int squishCooldown, timeFlying;
    private final List<String> flowersEaten = new ArrayList<>();

    public EntityFlutter(World world) {
        super(world);
        setSize(.5F, .7F);
        rotationVelocity = 1 / (rand.nextFloat() + 1) * .5F;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLUTTER_PITCH, 0F);
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(COMMAND, 0);
        dataWatcher.addObject(SHAKING_HEAD, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.21F);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean on) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (on ? flags | bit : flags & ~bit));
    }

    public boolean isFlying() {
        return flag(FLAG_FLYING);
    }

    public void setFlying(boolean flying) {
        flag(FLAG_FLYING, flying);
    }

    public boolean isPotted() {
        return flag(FLAG_POTTED);
    }

    public void setPotted(boolean potted) {
        flag(FLAG_POTTED, potted);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(potted ? .18F : .21F);
    }

    public boolean isShakingHead() {
        return dataWatcher.getWatchableObjectInt(SHAKING_HEAD) > 0;
    }

    public float getFlutterPitch() {
        return MathHelper.clamp_float(dataWatcher.getWatchableObjectFloat(FLUTTER_PITCH), -90, 90);
    }

    private void addFlutterPitch(float add) {
        dataWatcher.updateObject(FLUTTER_PITCH, getFlutterPitch() + add);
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

    /** Potted, it takes damage as if wearing armor 16, Alex's Mobs' pot armor. */
    @Override
    public int getTotalArmorValue() {
        return isPotted() ? 16 : super.getTotalArmorValue();
    }

    /** Alex's Mobs' {@code ItemTags.FLOWERS}: the small flowers, and the tall ones that flower. */
    static boolean flower(ItemStack stack) {
        if (stack == null) return false;
        Block block = Block.getBlockFromItem(stack.getItem());
        if (block instanceof BlockFlower && block != Blocks.deadbush) return true;
        int meta = stack.getItemDamage();
        return block == Blocks.double_plant && (meta == 0 || meta == 1 || meta == 4 || meta == 5);
    }

    private static String flowerKey(ItemStack stack) {
        return Item.itemRegistry.getNameForObject(stack.getItem()) + "@" + stack.getItemDamage();
    }

    public boolean hasEatenFlower(ItemStack stack) {
        return flowersEaten.contains(flowerKey(stack));
    }

    boolean canEatFlower(ItemStack stack) {
        return flower(stack) && !hasEatenFlower(stack);
    }

    /** Alex's Mobs' {@code flutter_breedables}: bone meal. */
    static boolean breedable(ItemStack stack) {
        return stack != null && stack.getItem() == Items.dye && stack.getItemDamage() == 15;
    }

    /** Alex's Mobs' tempt also follows a flower it hasn't eaten. */
    boolean temptedByFlowers() {
        EntityPlayer player = worldObj.getClosestPlayerToEntity(this, 10);
        return player != null && canEatFlower(player.getHeldItem());
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && breedable(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityFlutter baby = new EntityFlutter(worldObj);
        baby.func_110163_bv();
        return baby;
    }

    /** It takes the ambient cap, as Alex's Mobs' ambient category does. */
    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        if (forSpawnCount && isNoDespawnRequired()) return false;
        return type == EnumCreatureType.ambient;
    }

    /** In the dark under the surface, on moss blocks. */
    public static boolean spawnFloor(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return "etfuturum:moss_block".equals(Block.blockRegistry.getNameForObject(block))
            || MobConfig.flutterMossyStone && (block == Blocks.mossy_cobblestone
                || block == Blocks.stonebrick && world.getBlockMetadata(x, y, z) == 1);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.flutterSpawnRolls <= 1 || rand.nextInt(MobConfig.flutterSpawnRolls) == 0)
            && spawnFloor(worldObj, x, y - 1, z)
            && SpawnTerrain.covered(worldObj, x, y, z, 1)
            && worldObj.getBlockLightValue(x, y, z) <= rand.nextInt(8)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 4;
    }

    @Override
    protected boolean canDespawn() {
        return !isTamed() && !isPotted() && !hasCustomNameTag();
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.flutter.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.flutter.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.FLUTTER_SPAWN_EGG);
    }

    /** Alex's Mobs' spore blossom, Et Futurum's if it is there, else a pink tulip; more with looting. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        int count = rand.nextInt(2) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
        if (count == 0) return;
        Block blossom = Block.getBlockFromName("etfuturum:spore_blossom");
        entityDropItem(
            blossom != null && blossom != Blocks.air ? new ItemStack(blossom, count)
                : new ItemStack(Blocks.red_flower, count, 7),
            0);
    }

    @Override
    protected void dropEquipment(boolean byPlayer, int looting) {
        super.dropEquipment(byPlayer, looting);
        if (isPotted()) dropItem(Items.flower_pot, 1);
    }

    private static void consume(EntityPlayer player, ItemStack stack) {
        if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    }

    /**
     * A flower it hasn't tried warms it to its feeder, taming it after four to seven kinds; one it has tried it shakes
     * its head at. Tame, a flower heals it, a flower pot pots it, shears unpot it, and its owner sneaking carries it
     * off potted, or else cycles it through following, wandering and sitting.
     */
    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() == Items.name_tag && held.hasDisplayName()) return false;
        if (!isTamed() && canEatFlower(held)) {
            if (!worldObj.isRemote) {
                flowersEaten.add(flowerKey(held));
                consume(player, held);
                playSound("mobrewind:entity.flutter.yes", getSoundVolume(), getSoundPitch());
                if (flowersEaten.size() > 3 && rand.nextInt(3) == 0 || flowersEaten.size() > 6) {
                    setTamed(true);
                    func_152115_b(
                        player.getUniqueID()
                            .toString());
                    setCommand(1);
                    worldObj.setEntityState(this, (byte) 7);
                } else worldObj.setEntityState(this, (byte) 6);
            }
            return true;
        }
        if (!isTamed() && flower(held)) {
            if (!worldObj.isRemote) {
                playSound("mobrewind:entity.flutter.no", getSoundVolume(), getSoundPitch());
                dataWatcher.updateObject(SHAKING_HEAD, 20);
            }
            return true;
        }
        if (isTamed() && flower(held) && getHealth() < getMaxHealth()) {
            if (!worldObj.isRemote) {
                consume(player, held);
                playSound("random.eat", getSoundVolume(), getSoundPitch());
                heal(5);
            }
            return true;
        }
        if (super.interact(player)) return true;
        if (!isTamed() || !func_152114_e(player) || isBreedingItem(held) || flower(held)) return false;
        if (worldObj.isRemote) return true;
        if (held != null && held.getItem() == Items.flower_pot && !isPotted()) {
            setPotted(true);
            consume(player, held);
            return true;
        }
        if (held != null && held.getItem() instanceof ItemShears && isPotted()) {
            setPotted(false);
            dropItem(Items.flower_pot, 1);
            return true;
        }
        if (isPotted() && player.isSneaking()) {
            ItemStack pot = toPot();
            if (!player.inventory.addItemStackToInventory(pot)) player.entityDropItem(pot, 0);
            setDead();
            return true;
        }
        setCommand((getCommand() + 1) % 3);
        player.addChatMessage(
            new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
        return true;
    }

    /** Alex's Mobs' potted flutter item, keeping all of it. */
    public ItemStack toPot() {
        ItemStack stack = new ItemStack(ModItems.POTTED_FLUTTER);
        NBTTagCompound data = new NBTTagCompound(), tag = new NBTTagCompound();
        writeEntityToNBT(data);
        tag.setTag("FlutterData", data);
        stack.setTagCompound(tag);
        if (hasCustomNameTag()) stack.setStackDisplayName(getCustomNameTag());
        return stack;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevShootProgress = shootProgress;
        prevFlyProgress = flyProgress;
        prevFlutterPitch = getFlutterPitch();
        prevSitProgress = sitProgress;
        prevTentacleProgress = tentacleProgress;
        flyProgress = MathHelper.clamp_float(flyProgress + (isFlying() ? 1 : -1), 0, 5);
        sitProgress = MathHelper.clamp_float(sitProgress + (orderedToSit() ? 1 : -1), 0, 5);
        boolean tentacling = flag(FLAG_TENTACLING);
        if (tentacleProgress < 5 && tentacling) tentacleProgress++;
        if (tentacleProgress == 5 && !tentacling && squishCooldown == 0 && isFlying()) {
            squishCooldown = 10;
            playSound("mobrewind:entity.flutter.flap", getSoundVolume(), 1.5F * getSoundPitch());
        }
        if (tentacleProgress > 0 && !tentacling) tentacleProgress--;
        boolean shooting = flag(FLAG_SHOOTING);
        shootProgress = MathHelper.clamp_float(shootProgress + (shooting ? 1 : -1), 0, 5);
        if (squishCooldown > 0) squishCooldown--;
        if (worldObj.isRemote) return;
        pulse();
        if (isFlying()) {
            // It moves in pulses: all but the burst of each stroke its motion dies away.
            motionX *= randomMotionSpeed;
            motionY *= randomMotionSpeed;
            motionZ *= randomMotionSpeed;
            timeFlying++;
            if (onGround && timeFlying > 20 || orderedToSit()) setFlying(false);
        } else timeFlying = 0;
        if (!onGround && motionY < 0) motionY *= .8;
        float pitch = getFlutterPitch();
        if (isFlying()) {
            pitch -= (float) ((Math.abs(motionX) + Math.abs(motionZ)) * 30);
            if (isCollidedHorizontally) motionY += .2F;
        }
        pitch -= MathHelper.clamp_float(pitch, -2.5F, 2.5F);
        if (shooting) pitch -= 30;
        dataWatcher.updateObject(FLUTTER_PITCH, MathHelper.clamp_float(pitch, -90, 90));
        if (shooting && shootProgress == 5) {
            EntityLivingBase target = getAttackTarget();
            if (target != null) spit(target);
            flag(FLAG_SHOOTING, false);
        }
        int shaking = dataWatcher.getWatchableObjectInt(SHAKING_HEAD);
        if (shaking > 0) dataWatcher.updateObject(SHAKING_HEAD, shaking - 1);
    }

    /** The stroke: its tentacles squeeze near the end of each half turn, a burst with a sound. */
    private void pulse() {
        flutterRotation += rotationVelocity;
        if (flutterRotation > Math.PI * 2) {
            flutterRotation -= (float) (Math.PI * 2);
            if (rand.nextInt(10) == 0) rotationVelocity = 1 / (rand.nextFloat() + 1) * .5F;
        }
        if (flutterRotation < Math.PI) {
            boolean burst = flutterRotation / Math.PI >= .95F;
            flag(FLAG_TENTACLING, burst);
            if (burst && squishCooldown == 0 && isFlying()) {
                squishCooldown = 10;
                playSound("mobrewind:entity.flutter.flap", 3, 1.5F * getSoundPitch());
            }
            randomMotionSpeed = burst ? .8F : .01F;
        }
    }

    private void spit(EntityLivingBase target) {
        EntityPollenBall ball = new EntityPollenBall(worldObj, this);
        double dx = target.posX - posX, dy = target.posY + target.height / 3 - ball.posY, dz = target.posZ - posZ;
        float lift = MathHelper.sqrt_double(dx * dx + dz * dz) * .2F;
        ball.setThrowableHeading(dx, dy + lift, dz, .5F, 13);
        playSound("random.bow", 1, 1 + (rand.nextFloat() - rand.nextFloat()) * .2F);
        worldObj.spawnEntityInWorld(ball);
    }

    /** Flying near its owner it settles to the ground and walks over; far off it flies there. */
    @Override
    public boolean followEntity(EntityTameable self, EntityLivingBase owner, double speed, Controls controls) {
        if (getDistanceToEntity(owner) > 8) {
            setFlying(true);
            controls.navigation()
                .moveTo(owner.posX, owner.posY + owner.height, owner.posZ, speed);
            return true;
        }
        if (isFlying() && !overWaterOrVoid()) {
            int[] ground = ground(MathHelper.floor_double(posX), MathHelper.floor_double(posZ));
            controls.move()
                .setWantedPosition(ground[0], ground[1], ground[2], speed);
            if (onGround) setFlying(false);
            return true;
        }
        return false;
    }

    private boolean solid(int x, int y, int z) {
        return worldObj.getBlock(x, y, z)
            .getMaterial()
            .isSolid();
    }

    boolean overWaterOrVoid() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        while (y > 0 && !solid(x, y, z)
            && !worldObj.getBlock(x, y, z)
                .getMaterial()
                .isLiquid())
            y--;
        return y <= 0 || worldObj.getBlock(x, y, z)
            .getMaterial()
            .isLiquid();
    }

    /** The ground under that column from its height, or high over the void. */
    int[] ground(int x, int z) {
        int y = MathHelper.floor_double(posY);
        while (y > 0 && !solid(x, y, z)) y--;
        return new int[] { x, y <= 0 ? 120 + rand.nextInt(5) : y, z };
    }

    /** Alex's Mobs' {@code getBlockInViewAway}: a spot one to three blocks ahead, three or four over the ground. */
    Vec3 blockInViewAway(float radiusAdd) {
        float radius = 1 + rand.nextInt(3) + radiusAdd, neg = rand.nextBoolean() ? 1 : -1;
        float angle = (float) Math.toRadians(renderYawOffset) + rand.nextFloat() * neg * .2F;
        int x = MathHelper.floor_double(posX + radius * MathHelper.sin((float) Math.PI + angle)),
            z = MathHelper.floor_double(posZ + radius * MathHelper.cos(angle));
        int[] ground = ground(x, z);
        int fromGround = MathHelper.floor_double(posY) - ground[1];
        int y = ground[1] + (fromGround > 4 ? 3 + rand.nextInt(2) : fromGround - 2 + rand.nextInt(4));
        Vec3 spot = Vec3.createVectorHelper(x + .5, y + .5, z + .5);
        return BirdFlight.clearLine(this, spot.xCoord, spot.yCoord, spot.zCoord)
            && getDistanceSq(spot.xCoord, spot.yCoord, spot.zCoord) > 1 ? spot : null;
    }

    /** Alex's Mobs' {@code getBlockGrounding}: the ground under it, to land on. */
    Vec3 blockGrounding() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        while (y > 0 && !solid(x, y, z)) y--;
        if (y <= 0) return Vec3.createVectorHelper(x + .5, 110 + rand.nextInt(20), z + .5);
        return BirdFlight.clearLine(this, x + .5, y + 1.5, z + .5) ? Vec3.createVectorHelper(x + .5, y, z + .5) : null;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Flying", isFlying());
        tag.setBoolean("Potted", isPotted());
        tag.setInteger("FlowersEaten", flowersEaten.size());
        for (int i = 0; i < flowersEaten.size(); i++) tag.setString("FlowerEaten" + i, flowersEaten.get(i));
        tag.setInteger("FlutterCommand", getCommand());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setFlying(tag.getBoolean("Flying"));
        setPotted(tag.getBoolean("Potted"));
        flowersEaten.clear();
        for (int i = 0; i < tag.getInteger("FlowersEaten"); i++) flowersEaten.add(tag.getString("FlowerEaten" + i));
        setCommand(tag.getInteger("FlutterCommand"));
    }

    /**
     * Alex's Mobs' flutter {@code AIWalkIdle}: now and then, or always while flying, it picks somewhere to go: mostly
     * a short flight ahead, sometimes a walk; after nine seconds aloft it comes down.
     */
    private static final class WalkIdleGoal extends ModernGoal<EntityFlutter> {

        private double x, y, z;
        private boolean flightTarget;

        WalkIdleGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            if (mob.riddenByEntity != null || mob.orderedToSit()
                || mob.shouldFollow()
                || target != null && target.isEntityAlive()
                || mob.ridingEntity != null) return false;
            if (random().nextInt(30) != 0 && !mob.isFlying() && !mob.isInWater()) return false;
            if (mob.onGround && !mob.isInWater()) flightTarget = random().nextInt(4) == 0 && !mob.isChild();
            else flightTarget = random().nextInt(5) > 0 && mob.timeFlying < 100 && !mob.isChild();
            Vec3 spot = position();
            if (spot == null) return false;
            x = spot.xCoord;
            y = spot.yCoord;
            z = spot.zCoord;
            return true;
        }

        private Vec3 position() {
            if (mob.overWaterOrVoid()) flightTarget = true;
            if (flightTarget)
                return mob.timeFlying >= 180 && !mob.overWaterOrVoid() ? mob.blockGrounding() : mob.blockInViewAway(0);
            return RandomPos.find(mob, WALK, 5, 5, RandomPos.Where.LAND);
        }

        @Override
        public boolean canContinueToUse() {
            if (mob.orderedToSit()) return false;
            if (flightTarget) return mob.isFlying() && mob.getDistanceSq(x, y, z) > 2 && !mob.isChild();
            return !navigation().isDone() && mob.riddenByEntity == null;
        }

        @Override
        public void start() {
            if (flightTarget) {
                mob.setFlying(true);
                moveControl().setWantedPosition(x, y, z, 1.0D);
            } else navigation().moveTo(x, y, z, 1.0D);
        }

        @Override
        public void tick() {
            if (flightTarget) moveControl().setWantedPosition(x, y, z, 1.0D);
            else navigation().moveTo(x, y, z, 1.0D);
            if (!flightTarget && mob.isFlying() && mob.onGround) mob.setFlying(false);
            if (mob.isFlying() && mob.onGround && mob.timeFlying > 40) mob.setFlying(false);
        }

        @Override
        public void stop() {
            navigation().stop();
        }
    }

    /**
     * Alex's Mobs' flutter {@code FlyAwayFromTarget}: with a target it flies to a spot three to seven blocks off beside
     * it and, within twenty-five blocks, spits pollen at it every half second to second.
     */
    private static final class FlyAwayFromTargetGoal extends ModernGoal<EntityFlutter> {

        private int spitCooldown;
        private int[] shootPos;

        FlyAwayFromTargetGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return !mob.orderedToSit() && target != null && target.isEntityAlive() && !mob.isChild();
        }

        @Override
        public void tick() {
            if (spitCooldown > 0) spitCooldown--;
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            mob.setFlying(true);
            if (shootPos == null || mob.getDistanceToEntity(target) >= 10
                || target.getDistanceSq(shootPos[0] + .5, shootPos[1], shootPos[2] + .5) < 4)
                shootPos = shootFrom(target);
            if (shootPos != null)
                moveControl().setWantedPosition(shootPos[0] + .5, shootPos[1] + .5, shootPos[2] + .5, 1.5D);
            if (mob.getDistanceToEntity(target) < 25) {
                lookControl().setLookAt(target, 30, 30);
                if (spitCooldown == 0) {
                    mob.flag(FLAG_SHOOTING, true);
                    spitCooldown = 10 + random().nextInt(10);
                }
                shootPos = null;
            }
        }

        private int[] shootFrom(EntityLivingBase target) {
            float radius = 3 + random().nextInt(5),
                angle = (float) Math.toRadians(target.rotationYawHead + 90 + random().nextInt(180));
            int x = MathHelper.floor_double(target.posX + radius * MathHelper.sin((float) Math.PI + angle)),
                y = MathHelper.floor_double(target.posY + 2),
                z = MathHelper.floor_double(target.posZ + radius * MathHelper.cos(angle));
            if (BirdFlight.clearLine(mob, x + .5, y + .5, z + .5)) return new int[] { x, y, z };
            return new int[] { MathHelper.floor_double(mob.posX),
                MathHelper.floor_double(mob.posY) + (int) Math.ceil(target.height + 1),
                MathHelper.floor_double(mob.posZ) };
        }
    }

    /** Whether it may be released on that block. */
    static boolean canRelease(World world, int x, int y, int z) {
        return world.getBlock(x, y, z)
            .getMaterial() == Material.air || world.getBlock(x, y, z)
                .isReplaceable(world, x, y, z);
    }
}

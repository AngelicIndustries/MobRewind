/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.api.raccoon.RaccoonRegistry;
import industries.angelic.mobrewind.common.entity.ai.BirdFlight;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' blue jay: a crested forest bird that hops and flits about, scatters from players and wolves and steals
 * food off the ground. Fed seeds it sings, and monsters for 64 blocks round show blue through walls for a minute.
 * Fed a teaming food it follows its feeder; feed a raccoon the same and the jays that follow you join it, riding on
 * its back and fighting what it fights.
 */
public final class EntityBlueJay extends EntityAnimal implements TargetsDroppedItems, IModernBabyGrowthAnimal {

    /** On foot by path, out of water; in the air straight there, as its navigators go. */
    private static final NavProfile NAV = NavProfile.MODERN_WALKER.avoidingWater(true)
        .whenever(
            EntityBlueJay::isFlying,
            NavProfile.of(Free.flyer())
                .direct());

    /** Alex's Mobs' blue jay goals. */
    public static final Behavior<EntityBlueJay> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityBlueJay>targetSelector()
                // Players it never fights back; jays nearby join in against the rest.
                .add(4, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, true, EntityPlayer.class))
                .build(),
            ModernGoals.<EntityBlueJay>goalSelector()
                .add(0, "float", p -> new FloatGoal<>(p, NAV))
                .add(1, "breed", p -> new BreedGoal<EntityBlueJay>(p, NAV, 1.0D) {

                    @Override
                    public void start() {
                        mob.setFlying(false);
                        super.start();
                    }
                })
                .add(2, "melee", MeleeGoal::new)
                .add(3, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.0D))
                // Alex's Mobs' item target goal, among the goals here so it doesn't steer beside them.
                .add(4, "items", ItemGoal::new)
                .add(4, "tempt", TemptGoal::new)
                .add(5, "follow", FollowGoal::new)
                .add(6, "idle", IdleGoal::new)
                .add(7, "scatter", ScatterGoal::new)
                .add(8, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .add(9, "lookAtCreature", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityCreature.class, 6.0F))
                .add(10, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls(mob -> mob.ridingEntity != null)))
        .walk(WalkProfile.NATURAL)
        // FlightMoveController(this, 1.0F) in the air, facing where it goes; walking on foot.
        .motor(
            SwitchMotor.flying(
                EntityBlueJay::isFlying,
                FlightMotor.Profile.thrust(1.0F)
                    .facingCourse()))
        // Riding a raccoon it faces the raccoon's way.
        .rotationOwnedByMobWhile(mob -> mob.ridingEntity instanceof EntityRaccoon)
        .build();

    private static final List<Predicate<ItemStack>> TEAMING_FOODS = new ArrayList<>();

    private static final int FLAGS = 20, ATTACK_TICK = 21, CREST_TARGET = 22, FEED_TIME = 23, SING_TIME = 24,
        FEEDER = 25, RACCOON = 26;
    private static final int FLAG_FLYING = 1, FLAG_BLUE = 2;
    /** How long monsters show blue after it sings. */
    private static final int BLUE_TIME = 1200;

    public float flyProgress, prevFlyProgress, flapAmount, prevFlapAmount, attackProgress, prevAttackProgress,
        crestAmount, prevCrestAmount, birdPitch, prevBirdPitch;
    boolean aiItemFlag;
    private int timeFlying, prevSingTime, blueTime, raiseCrestTicks;

    public EntityBlueJay(World world) {
        super(world);
        setSize(.5F, .6F);
    }

    /** Lets an item team it up with its feeder and a raccoon, besides melon. */
    public static void registerTeamingFood(Predicate<ItemStack> food) {
        TEAMING_FOODS.add(food);
        RaccoonRegistry.registerTeamingFood(food);
    }

    /**
     * Its teaming foods, melon and Et Futurum's sweet berries for Alex's Mobs' glow berries, which 1.7.10 lacks, and
     * raccoons fed one taking on the jays that follow the one who fed them.
     */
    public static void registerRaccoonTeaming() {
        registerTeamingFood(s -> s.getItem() == Items.melon);
        registerTeamingFood(s -> "etfuturum:sweet_berries".equals(Item.itemRegistry.getNameForObject(s.getItem())));
        RaccoonRegistry.registerBirdPartner(new RaccoonRegistry.BirdPartner() {

            @Override
            public boolean isBonded(Entity bird, EntityRaccoon raccoon) {
                return bird instanceof EntityBlueJay && raccoon.getUniqueID()
                    .toString()
                    .equals(((EntityBlueJay) bird).getRaccoonId());
            }

            @Override
            public boolean bondNearby(EntityRaccoon raccoon, UUID feeder) {
                boolean any = false;
                for (Object o : raccoon.worldObj
                    .getEntitiesWithinAABB(EntityBlueJay.class, raccoon.boundingBox.expand(48, 48, 48))) {
                    EntityBlueJay jay = (EntityBlueJay) o;
                    if (jay.getFeedTime() > 0 && feeder.toString()
                        .equals(jay.getFeederId())) {
                        jay.setRaccoonId(
                            raccoon.getUniqueID()
                                .toString());
                        jay.setFeedTime(0);
                        any = true;
                    }
                }
                return any;
            }
        });
    }

    public static boolean teamingFood(ItemStack stack) {
        if (stack == null) return false;
        for (Predicate<ItemStack> food : TEAMING_FOODS) if (food.test(stack)) return true;
        return false;
    }

    /** Alex's Mobs' {@code forge:seeds}, which make it sing. */
    public static boolean alertFood(ItemStack stack) {
        return stack != null && (stack.getItem() == Items.wheat_seeds || stack.getItem() == Items.pumpkin_seeds
            || stack.getItem() == Items.melon_seeds
            || ore(stack, "seed")
            || ore(stack, "listAllseed"));
    }

    private static boolean ore(ItemStack stack, String name) {
        for (int id : OreDictionary.getOreIDs(stack)) if (name.equals(OreDictionary.getOreName(id))) return true;
        return false;
    }

    /** Alex's Mobs' insect items, which breed it. */
    public static boolean insect(ItemStack stack) {
        return stack != null && (stack.getItem() == ModItems.MAGGOT || stack.getItem() == ModItems.MOSQUITO_LARVA
            || stack.getItem() == ModItems.LEAFCUTTER_ANT_PUPA);
    }

    private static boolean tempting(ItemStack stack) {
        return insect(stack) || teamingFood(stack) || alertFood(stack);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(ATTACK_TICK, 0);
        dataWatcher.addObject(CREST_TARGET, 0F);
        dataWatcher.addObject(FEED_TIME, 0);
        dataWatcher.addObject(SING_TIME, 0);
        dataWatcher.addObject(FEEDER, "");
        dataWatcher.addObject(RACCOON, "");
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(1);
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

    public boolean isFlying() {
        return flag(FLAG_FLYING);
    }

    public void setFlying(boolean flying) {
        flag(FLAG_FLYING, flying && !isChild());
    }

    /** Whether its song is making monsters show blue. */
    public boolean isMakingMonstersBlue() {
        return flag(FLAG_BLUE);
    }

    public int getFeedTime() {
        return dataWatcher.getWatchableObjectInt(FEED_TIME);
    }

    void setFeedTime(int time) {
        dataWatcher.updateObject(FEED_TIME, time);
    }

    public int getSingTime() {
        return dataWatcher.getWatchableObjectInt(SING_TIME);
    }

    void setSingTime(int time) {
        dataWatcher.updateObject(SING_TIME, time);
    }

    String getFeederId() {
        return dataWatcher.getWatchableObjectString(FEEDER);
    }

    private void setFeederId(String id) {
        dataWatcher.updateObject(FEEDER, id == null ? "" : id);
    }

    String getRaccoonId() {
        return dataWatcher.getWatchableObjectString(RACCOON);
    }

    void setRaccoonId(String id) {
        dataWatcher.updateObject(RACCOON, id == null ? "" : id);
    }

    private Entity byId(String id) {
        if (id.isEmpty() || worldObj.isRemote) return null;
        for (Object o : worldObj.loadedEntityList) {
            Entity e = (Entity) o;
            if (id.equals(
                e.getUniqueID()
                    .toString()))
                return e;
        }
        return null;
    }

    Entity getFeeder() {
        return byId(getFeederId());
    }

    Entity getRaccoon() {
        return byId(getRaccoonId());
    }

    public void peck() {
        dataWatcher.updateObject(ATTACK_TICK, 7);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return insect(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityBlueJay(worldObj);
    }

    @Override
    public boolean isOnSameTeam(EntityLivingBase e) {
        Entity raccoon = getRaccoon();
        if (raccoon instanceof EntityRaccoon && (e == raccoon || ((EntityRaccoon) raccoon).isOnSameTeam(e)))
            return true;
        return super.isOnSameTeam(e);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return source != DamageSource.inWall && super.attackEntityFrom(source, amount);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.blue_jay.idle";
    }

    @Override
    public void playLivingSound() {
        super.playLivingSound();
        raiseCrestTicks = 15;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.blue_jay.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    /** Alex's Mobs' loot: up to a feather, one more per looting level at most. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        int count = rand.nextInt(2) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
        if (count > 0) entityDropItem(new ItemStack(Items.feather, count), 0);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.BLUE_JAY_SPAWN_EGG);
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        net.minecraft.block.Block below = worldObj.getBlock(x, y - 1, z);
        return (MobConfig.blueJaySpawnRolls <= 1 || rand.nextInt(MobConfig.blueJaySpawnRolls) == 0)
            && (below == Blocks.grass || below.isLeaves(worldObj, x, y - 1, z) || below.isWood(worldObj, x, y - 1, z))
            && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    public boolean canTargetItem(ItemStack stack) {
        return stack.getItem() instanceof ItemFood || tempting(stack);
    }

    @Override
    public double getMaxDistToItem() {
        return 1;
    }

    /** It eats what it takes; a teaming food thrown its way has it follow the thrower, seeds have it sing. */
    @Override
    public void onGetItem(EntityItem item) {
        heal(3);
        String thrower = item.func_145800_j();
        EntityPlayer player = thrower == null ? null : worldObj.getPlayerEntityByName(thrower);
        ItemStack stack = item.getEntityItem();
        if (player != null && teamingFood(stack)) {
            setFeederId(
                player.getUniqueID()
                    .toString());
            setFeedTime(1200);
            mountEntity(null);
        }
        if (player != null && alertFood(stack)) setSingTime(40);
    }

    private static void consume(EntityPlayer p, ItemStack s) {
        if (!p.capabilities.isCreativeMode && --s.stackSize <= 0)
            p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (super.interact(player)) return true;
        ItemStack held = player.getHeldItem();
        if (teamingFood(held) && getFeedTime() <= 0) {
            if (!worldObj.isRemote) {
                heal(3);
                consume(player, held);
                setRaccoonId(null);
                mountEntity(null);
                setFeederId(
                    player.getUniqueID()
                        .toString());
                setFeedTime(1200);
            }
            return true;
        }
        if (alertFood(held) && getSingTime() <= 0) {
            if (!worldObj.isRemote) {
                heal(3);
                setSingTime(40);
                consume(player, held);
            }
            return true;
        }
        return false;
    }

    private boolean isTrusting() {
        return getFeedTime() > 0 || getSingTime() > 0 || !getRaccoonId().isEmpty() || aiItemFlag;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevCrestAmount = crestAmount;
        prevAttackProgress = attackProgress;
        prevFlapAmount = flapAmount;
        prevFlyProgress = flyProgress;
        prevBirdPitch = birdPitch;
        flyProgress = MathHelper.clamp_float(flyProgress + (isFlying() ? 1 : -1), 0, 5);
        attackProgress = MathHelper
            .clamp_float(attackProgress + (dataWatcher.getWatchableObjectInt(ATTACK_TICK) > 0 ? 1 : -1), 0, 5);
        float yMotion = (float) (posY - prevPosY);
        birdPitch = yMotion * 2 * -57.295776F;
        if (yMotion >= 0) flapAmount = Math.min(1, flapAmount + .25F);
        else if (yMotion < -.07F) flapAmount = Math.max(0, flapAmount - .25F);
        if (raiseCrestTicks > 0) {
            raiseCrestTicks--;
            crestAmount = .75F;
        } else {
            float target = dataWatcher.getWatchableObjectFloat(CREST_TARGET);
            crestAmount += MathHelper.clamp_float(target - crestAmount, -.3F, .3F);
        }
        if (ridingEntity instanceof EntityRaccoon)
            renderYawOffset = rotationYaw = ((EntityRaccoon) ridingEntity).renderYawOffset;
        if (worldObj.isRemote) {
            if (getSingTime() > 0 && getSingTime() % 5 == 0) songParticle();
            return;
        }
        if (dataWatcher.getWatchableObjectInt(ATTACK_TICK) > 0)
            dataWatcher.updateObject(ATTACK_TICK, dataWatcher.getWatchableObjectInt(ATTACK_TICK) - 1);
        if (isFlying()) {
            timeFlying++;
            if (ridingEntity != null || isInLove()) setFlying(false);
        } else timeFlying = 0;
        dataWatcher.updateObject(CREST_TARGET, getAttackTarget() != null ? 1F : !getRaccoonId().isEmpty() ? .5F : 0F);
        if (getFeedTime() > 0) {
            setFeedTime(getFeedTime() - 1);
            if (getFeedTime() == 0) setFeederId(null);
        }
        Entity raccoon = getRaccoon();
        if (raccoon instanceof EntityRaccoon) {
            EntityLivingBase target = getAttackTarget(), raccoonTarget = ((EntityRaccoon) raccoon).getAttackTarget();
            if (target != null && target.isEntityAlive()) {
                if (ridingEntity != null) mountEntity(null);
            } else if (raccoonTarget != null && raccoonTarget.isEntityAlive() && !isOnSameTeam(raccoonTarget))
                setAttackTarget(raccoonTarget);
        }
        int sing = getSingTime();
        if (sing > 0) {
            setSingTime(sing - 1);
            if (prevSingTime % 15 == 0) playSound("mobrewind:entity.blue_jay.song", getSoundVolume(), getSoundPitch());
        }
        if (prevSingTime < sing) {
            blueTime = BLUE_TIME;
            flag(FLAG_BLUE, true);
        }
        if (blueTime > 0 && --blueTime == 0) flag(FLAG_BLUE, false);
        prevSingTime = getSingTime();
    }

    private void songParticle() {
        double yaw = Math.toRadians(rotationYaw), forward = .3 * (isChild() ? .5 : 1);
        double fx = -Math.sin(yaw) * forward, fz = Math.cos(yaw) * forward;
        worldObj.spawnParticle("note", posX + fx, posY + .2 + height * .5, posZ + fz, rand.nextInt(24) / 24.0, 0, 0);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote || ridingEntity != null) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        if (isInWater() && motionY > 0) motionY *= .5;
        if (!isFlying()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        moveEntity(motionX, motionY, motionZ);
        double drag = isInWater() ? .8 : handleLavaMovement() ? .5 : .91F;
        motionX *= drag;
        motionZ *= drag;
        motionY *= drag == .91F ? .98 : drag;
        fallDistance = 0;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    /** Over water, lava, vines or the void, with nowhere to land. */
    boolean overWaterOrVoid() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), y = MathHelper.floor_double(posY);
        while (y > 0 && worldObj.isAirBlock(x, y, z)) y--;
        return y <= 0 || worldObj.getBlock(x, y, z)
            .getMaterial()
            .isLiquid() || worldObj.getBlock(x, y, z) == Blocks.vine;
    }

    /** Alex's Mobs' {@code getBlueJayGround}: the top of the solid ground or water at a column, from its height. */
    private int groundY(int x, int z) {
        int y = MathHelper.floor_double(posY);
        while (y < 255 && worldObj.getBlock(x, y, z)
            .getMaterial()
            .isLiquid()) y++;
        while (y > 0 && !worldObj.getBlock(x, y, z)
            .getMaterial()
            .isSolid()
            && !worldObj.getBlock(x, y, z)
                .getMaterial()
                .isLiquid())
            y--;
        return y;
    }

    /**
     * Alex's Mobs' {@code getBlockInViewAway}: a spot it can see five to ten blocks off a point, five to ten blocks up,
     * or just over leaves.
     */
    Vec3 inViewAway(double fromX, double fromZ) {
        float radius = 5 + rand.nextInt(5), sign = rand.nextBoolean() ? 1 : -1;
        double angle = Math.toRadians(renderYawOffset) + 3.15F + rand.nextFloat() * sign;
        int x = MathHelper.floor_double(fromX + radius * Math.sin(Math.PI + angle)),
            z = MathHelper.floor_double(fromZ + radius * Math.cos(angle)), ground = groundY(x, z);
        int y = ground + (worldObj.getBlock(x, ground, z)
            .isLeaves(worldObj, x, ground, z) ? 1 + rand.nextInt(3) : 5 + rand.nextInt(5));
        Vec3 at = Vec3.createVectorHelper(x + .5, y + .5, z + .5);
        return BirdFlight.clearLine(this, at.xCoord, at.yCoord, at.zCoord)
            && getDistanceSq(at.xCoord, at.yCoord, at.zCoord) > 1 ? at : null;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Flying", isFlying());
        tag.setInteger("BlueTime", blueTime);
        tag.setString("FeederUUID", getFeederId());
        tag.setString("RaccoonUUID", getRaccoonId());
        tag.setInteger("FeedTime", getFeedTime());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setFlying(tag.getBoolean("Flying"));
        blueTime = tag.getInteger("BlueTime");
        flag(FLAG_BLUE, blueTime > 0);
        setFeederId(tag.getString("FeederUUID"));
        setRaccoonId(tag.getString("RaccoonUUID"));
        setFeedTime(tag.getInteger("FeedTime"));
    }

    /** Its moving goals: on foot by path, in the air straight there. */
    private abstract static class Move extends ModernGoal<EntityBlueJay> {

        Move(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        void walk(double x, double y, double z) {
            navigation().moveTo(x, y, z, 1.0D);
        }

        void fly(double x, double y, double z, double speed) {
            mob.setFlying(true);
            navigation().moveTo(x, y, z, speed);
        }
    }

    /**
     * Alex's Mobs' {@code BlueJayAIMelee}: it circles over its target for one to two seconds, then dives at it,
     * pecking it once within three blocks and circling again.
     */
    private static final class MeleeGoal extends Move {

        private float circlingTime, circleDistance = 1, yLevel = 2;
        private boolean clockwise;
        private int maxCircleTime;

        MeleeGoal(String path) {
            super(path);
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive();
        }

        private void reset() {
            clockwise = random().nextBoolean();
            yLevel = random().nextInt(2);
            circlingTime = 0;
            maxCircleTime = 20 + random().nextInt(20);
            circleDistance = .5F + random().nextFloat() * 2;
        }

        @Override
        public void start() {
            reset();
        }

        @Override
        public void stop() {
            reset();
            if (mob.onGround) mob.setFlying(false);
        }

        @Override
        public void tick() {
            if (mob.isFlying()) circlingTime++;
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            if (mob.getDistanceToEntity(target) < 3) {
                mob.peck();
                // Generic damage, as Alex's Mobs': its target doesn't turn on it for a peck.
                target.attackEntityFrom(DamageSource.generic, 1);
                reset();
            }
            if (circlingTime > maxCircleTime) {
                fly(target.posX, target.posY + target.getEyeHeight() / 2, target.posZ, 1.6D);
                return;
            }
            double angle = .2268928F * (clockwise ? -circlingTime : circlingTime);
            double x = target.posX + circleDistance * Math.sin(angle), y = target.posY + yLevel,
                z = target.posZ + circleDistance * Math.cos(angle);
            if (!mob.worldObj
                .isAirBlock(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z))) {
                x = target.posX;
                y = target.posY;
                z = target.posZ;
            }
            fly(x, y + target.getEyeHeight() + .2, z, 1.6D);
        }
    }

    /**
     * Alex's Mobs' item target goal for the jay: food more than eight blocks off, or any while it is flying, it flies
     * to, over it until close, and up a block while it can't see it.
     */
    private static final class ItemGoal extends CreatureAITargetItems<EntityBlueJay> {

        ItemGoal(String path) {
            super(path, NAV, 1, 40, 16, item -> true, mob -> mob);
        }

        private boolean noTarget() {
            EntityLivingBase target = mob.getAttackTarget();
            return target == null || !target.isEntityAlive();
        }

        @Override
        public boolean canUse() {
            return super.canUse() && noTarget();
        }

        @Override
        public boolean canContinueToUse() {
            return super.canContinueToUse() && noTarget();
        }

        @Override
        public void stop() {
            super.stop();
            mob.aiItemFlag = false;
        }

        @Override
        public void tick() {
            super.tick();
            if (targetEntity == null) return;
            mob.aiItemFlag = true;
            float distance = mob.getDistanceToEntity(targetEntity);
            if (distance < 2) {
                moveControl().setWantedPosition(targetEntity.posX, targetEntity.posY, targetEntity.posZ, 1);
                mob.peck();
            }
            if (distance <= 8 && !mob.isFlying()) return;
            double dx = mob.posX - targetEntity.posX, dz = mob.posZ - targetEntity.posZ;
            double y = !mob.canEntityBeSeen(targetEntity) ? mob.posY + 1
                : targetEntity.posY + (Math.sqrt(dx * dx + dz * dz) < 5 ? 0 : 1.8);
            fly(targetEntity.posX, y, targetEntity.posZ);
        }

        private void fly(double x, double y, double z) {
            mob.setFlying(true);
            navigation().moveTo(x, y, z, 1.0D);
        }
    }

    /** Alex's Mobs' {@code FlyingAITempt}: it comes to a player holding its food, flying if it is flying. */
    private static final class TemptGoal extends Move {

        private EntityPlayer player;

        TemptGoal(String path) {
            super(path);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            player = mob.worldObj.getClosestPlayerToEntity(mob, 10);
            return player != null && (tempting(player.getHeldItem()));
        }

        @Override
        public boolean canContinueToUse() {
            return player != null && player.isEntityAlive()
                && mob.getDistanceSqToEntity(player) < 100
                && tempting(player.getHeldItem());
        }

        @Override
        public void stop() {
            player = null;
            navigation().stop();
        }

        @Override
        public void tick() {
            lookControl().setLookAt(player, 30, 30);
            if (mob.getDistanceSqToEntity(player) < 6.25) {
                navigation().stop();
                if (mob.isFlying() && mob.onGround) mob.setFlying(false);
            } else if (mob.isFlying()) fly(player.posX, player.posY + player.getEyeHeight(), player.posZ, 1.0D);
            else walk(player.posX, player.posY, player.posZ);
        }
    }

    /**
     * Alex's Mobs' {@code AIFollowFeederOrRaccoon}: it keeps with the raccoon it teamed up with, riding on its back,
     * or with the player who last fed it a teaming food.
     */
    private static final class FollowGoal extends Move {

        private Entity following;

        FollowGoal(String path) {
            super(path);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean noTarget() {
            EntityLivingBase target = mob.getAttackTarget();
            return target == null || !target.isEntityAlive();
        }

        @Override
        public boolean canUse() {
            if (mob.ridingEntity != null || !noTarget()) return false;
            following = mob.getRaccoon();
            if (following == null && mob.getFeedTime() > 0) following = mob.getFeeder();
            return following != null;
        }

        @Override
        public boolean canContinueToUse() {
            return following != null && following.isEntityAlive()
                && noTarget()
                && (following instanceof EntityRaccoon || mob.getFeedTime() > 0)
                && mob.ridingEntity == null;
        }

        @Override
        public void stop() {
            following = null;
            navigation().stop();
        }

        @Override
        public void tick() {
            double distance = mob.getDistanceToEntity(following);
            if (distance <= 6 && !mob.isFlying()) walk(following.posX, following.posY, following.posZ);
            else fly(following.posX, following.posY, following.posZ, 1.0D);
            if (mob.isFlying() && mob.onGround && distance < 3) mob.setFlying(false);
            if (following instanceof EntityRaccoon) {
                if (distance > 40) mob.setPositionAndUpdate(following.posX, following.posY, following.posZ);
                if (distance < 2.5) moveControl().setWantedPosition(following.posX, following.posY, following.posZ, 1);
                if (distance < 1 && following.riddenByEntity == null) mob.mountEntity(following);
            }
        }
    }

    /**
     * Alex's Mobs' {@code AIFlyIdle}: now and then it flies off somewhere it can see, lands after ten seconds aloft,
     * or hops about on the ground.
     */
    private static final class IdleGoal extends Move {

        private Vec3 target;
        private boolean flight;

        IdleGoal(String path) {
            super(path);
        }

        @Override
        public boolean canUse() {
            EntityLivingBase attack = mob.getAttackTarget();
            if (mob.riddenByEntity != null || mob.ridingEntity != null
                || attack != null && attack.isEntityAlive()
                || mob.aiItemFlag
                || mob.getSingTime() > 0) return false;
            if (random().nextInt(45) != 0 && !mob.isFlying()) return false;
            flight = mob.onGround ? random().nextBoolean() : random().nextInt(5) > 0 && mob.timeFlying < 200;
            if (mob.overWaterOrVoid()) flight = true;
            if (flight)
                target = mob.timeFlying >= 200 && !mob.overWaterOrVoid() ? BirdFlight.grounding(mob, mob.posX, mob.posZ)
                    : mob.inViewAway(mob.posX, mob.posZ);
            else target = RandomPositionGenerator.findRandomTarget(mob, 10, 7);
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return flight ? mob.isFlying() && mob.getDistanceSq(target.xCoord, target.yCoord, target.zCoord) > 5
                : !navigation().isDone() && mob.riddenByEntity == null;
        }

        @Override
        public void start() {
            if (flight) fly(target.xCoord, target.yCoord, target.zCoord, 1.0D);
            else walk(target.xCoord, target.yCoord, target.zCoord);
        }

        @Override
        public void tick() {
            if (flight) fly(target.xCoord, target.yCoord, target.zCoord, 1.0D);
            if (!flight && mob.isFlying() && mob.onGround) mob.setFlying(false);
            if (mob.isFlying() && mob.onGround && mob.timeFlying > 10) mob.setFlying(false);
        }

        @Override
        public void stop() {
            navigation().stop();
            target = null;
        }
    }

    /** Alex's Mobs' {@code AIScatter}: a player in survival or a wolf within four blocks sends it up and away. */
    private static final class ScatterGoal extends Move {

        private Entity threat;
        private Vec3 flightTarget;
        private int cooldown;

        ScatterGoal(String path) {
            super(path);
        }

        private static boolean scares(Entity e) {
            return e.isEntityAlive() && (e instanceof EntityWolf
                || e instanceof EntityPlayer && !((EntityPlayer) e).capabilities.isCreativeMode);
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            if (mob.ridingEntity != null || mob.riddenByEntity != null
                || target != null && target.isEntityAlive()
                || mob.isTrusting()) return false;
            boolean halfSecond = mob.worldObj.getTotalWorldTime() % 10 == 0;
            if (!halfSecond && random().nextInt(8) != 0) return false;
            threat = null;
            double best = Double.MAX_VALUE;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(Entity.class, mob.boundingBox.expand(4, 4, 4))) {
                Entity e = (Entity) o;
                if (e != mob && scares(e) && mob.getDistanceSqToEntity(e) < best) {
                    best = mob.getDistanceSqToEntity(e);
                    threat = e;
                }
            }
            return threat != null;
        }

        @Override
        public boolean canContinueToUse() {
            return threat != null;
        }

        @Override
        public void stop() {
            flightTarget = null;
            threat = null;
        }

        @Override
        public void tick() {
            if (cooldown > 0) cooldown--;
            if (flightTarget != null) {
                fly(flightTarget.xCoord, flightTarget.yCoord, flightTarget.zCoord, 1.0D);
                if (cooldown == 0
                    && !BirdFlight.clearLine(mob, flightTarget.xCoord, flightTarget.yCoord, flightTarget.zCoord)) {
                    cooldown = 30;
                    flightTarget = null;
                }
            }
            if (threat == null) return;
            if (mob.onGround || flightTarget == null
                || mob.getDistanceSq(flightTarget.xCoord, flightTarget.yCoord, flightTarget.zCoord) < 3) {
                Vec3 away = mob.inViewAway(threat.posX, threat.posZ);
                if (away != null && away.yCoord > mob.posY) flightTarget = away;
            }
            if (mob.getDistanceToEntity(threat) > 20) stop();
        }
    }
}

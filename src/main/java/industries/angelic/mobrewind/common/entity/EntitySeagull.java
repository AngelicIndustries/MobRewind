/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.entity.ai.BirdFlight;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' seagull: a beach bird that circles overhead, lands and walks about, flies off from players near it,
 * takes food lying about and swoops on a player with food in their hotbar to steal some, eating it later. Alex's Mobs'
 * treasure hunt for a lobster tail and a treasure map is left out, as 1.7.10 has no treasure maps.
 */
public final class EntitySeagull extends EntityAnimal implements TargetsDroppedItems, IModernBabyGrowthAnimal {

    /** On foot by path, out of water; in the air straight there, as its navigators go. */
    private static final NavProfile NAV = NavProfile.MODERN_WALKER.avoidingWater(true)
        .whenever(
            EntitySeagull::isFlying,
            NavProfile.of(Free.flyer())
                .direct());

    /** Alex's Mobs' seagull goals. */
    public static final Behavior<EntitySeagull> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntitySeagull>goalSelector()
                .add(0, "float", p -> new FloatGoal<>(p, NAV))
                // Alex's Mobs' target goals that move it, among the goals here so they don't steer beside them.
                .add(1, "items", ItemGoal::new)
                .add(2, "steal", StealGoal::new)
                .add(3, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                .add(4, "tempt", p -> new TemptGoal<EntitySeagull>(p, NAV, 1.0D, EntitySeagull::tempting, false) {

                    @Override
                    public boolean canUse() {
                        return !mob.aiItemFlag && super.canUse();
                    }
                })
                .add(5, "wander", WanderGoal::new)
                .add(6, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .add(7, "lookAtCreature", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityCreature.class, 6.0F))
                .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .add(9, "scatter", ScatterGoal::new)
                .build(),
            ModernGoals.controls(mob -> mob.ridingEntity != null)))
        .walk(WalkProfile.NATURAL)
        // Its MoveHelper pushes 0.03 a tick toward where it flies, FlightMoveController's 0.05 at 0.6, facing its way.
        .motor(
            SwitchMotor.flying(
                EntitySeagull::isFlying,
                FlightMotor.Profile.thrust(0.6F)
                    .facingTarget(false)))
        .build();

    private static final int FLYING = 20, ATTACK_TICK = 21, FLIGHT_LOOK_YAW = 22;

    public float prevFlyProgress, flyProgress, prevFlapAmount, flapAmount, prevAttackProgress, attackProgress;
    /** Only Alex's Mobs' treasure hunt sits it down; the model still reads them. */
    public float prevSitProgress, sitProgress;
    boolean aiItemFlag;
    int stealCooldown;
    private int timeFlying, flightLookCooldown, heldItemTime;
    private float targetFlightLookYaw;
    private int orbitX, orbitY, orbitZ;
    private boolean orbiting, orbitClockwise;
    private double orbitDist = 5;

    public EntitySeagull(World world) {
        super(world);
        setSize(.45F, .45F);
        stealCooldown = rand.nextInt(2500);
    }

    /** Alex's Mobs' {@code seagull_breedables}: cod. */
    public static boolean breedingFood(ItemStack stack) {
        return stack != null && stack.getItem() == Items.fish && stack.getItemDamage() == 0;
    }

    /** Alex's Mobs' {@code seagull_offerings}: lobster tails. */
    private static boolean offering(ItemStack stack) {
        return stack != null
            && (stack.getItem() == ModItems.LOBSTER_TAIL || stack.getItem() == ModItems.COOKED_LOBSTER_TAIL);
    }

    private static boolean tempting(ItemStack stack) {
        return breedingFood(stack) || offering(stack);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLYING, (byte) 0);
        dataWatcher.addObject(ATTACK_TICK, 0);
        dataWatcher.addObject(FLIGHT_LOOK_YAW, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(1);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public boolean isFlying() {
        return dataWatcher.getWatchableObjectByte(FLYING) != 0;
    }

    public void setFlying(boolean flying) {
        dataWatcher.updateObject(FLYING, (byte) (flying && !isChild() ? 1 : 0));
    }

    /** How far it turns its head aside as it flies. */
    public float getFlightLookYaw() {
        return dataWatcher.getWatchableObjectFloat(FLIGHT_LOOK_YAW);
    }

    public boolean isSitting() {
        return false;
    }

    public void peck() {
        dataWatcher.updateObject(ATTACK_TICK, 7);
    }

    /** Named Wingull, it wears Alex's Mobs' Wingull skin. */
    public boolean isWingull() {
        String name = EnumChatFormatting.getTextWithoutFormattingCodes(getCustomNameTag());
        return name != null && name.equalsIgnoreCase("wingull");
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return breedingFood(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntitySeagull(worldObj);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.seagull.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.seagull.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.SEAGULL_SPAWN_EGG);
    }

    /** Alex's Mobs' {@code canSeagullSpawn}: in the light, on anything but water, sand and stone shores alike. */
    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.seagullSpawnRolls <= 1 || rand.nextInt(MobConfig.seagullSpawnRolls) == 0)
            && worldObj.getBlockLightValue(x, y, z) > 8
            && !worldObj.getBlock(x, y - 1, z)
                .getMaterial()
                .isLiquid()
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    /** Hurt, it drops what it holds, and won't steal again for a while. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!super.attackEntityFrom(source, amount)) return false;
        dropHeld();
        return true;
    }

    private void dropHeld() {
        ItemStack held = getHeldItem();
        if (held == null || worldObj.isRemote) return;
        entityDropItem(held, 0);
        setCurrentItemOrArmor(0, null);
        stealCooldown = 1500 + rand.nextInt(1500);
    }

    /** Anything but feeding or breeding it makes it drop what it holds. */
    @Override
    public boolean interact(EntityPlayer player) {
        if (super.interact(player)) return true;
        if (getHeldItem() == null) return false;
        dropHeld();
        return true;
    }

    @Override
    public boolean canTargetItem(ItemStack stack) {
        return stack.getItem() instanceof ItemFood && !isSitting();
    }

    @Override
    public void onGetItem(EntityItem item) {
        ItemStack one = item.getEntityItem()
            .copy();
        one.stackSize = 1;
        if (getHeldItem() != null && !worldObj.isRemote) entityDropItem(getHeldItem(), 0);
        stealCooldown += 600 + rand.nextInt(1200);
        setFlying(true);
        setCurrentItemOrArmor(0, one);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevFlyProgress = flyProgress;
        prevFlapAmount = flapAmount;
        prevAttackProgress = attackProgress;
        prevSitProgress = sitProgress;
        flyProgress = MathHelper.clamp_float(flyProgress + (isFlying() ? 1 : -1), 0, 5);
        float rising = (float) (posY - prevPosY) * 57.295776F, turn = Math.abs(rotationYaw - prevRotationYaw);
        if (turn > 8) flapAmount = Math.min(1, flapAmount + .1F);
        else if (rising > 0) flapAmount = Math.min(rising * .2F, 1);
        else flapAmount -= Math.min(flapAmount, .05F);
        int attack = dataWatcher.getWatchableObjectInt(ATTACK_TICK);
        attackProgress = MathHelper.clamp_float(attackProgress + (attack > 0 ? 1 : -1), 0, 5);
        ItemStack held = getHeldItem();
        if (held != null) {
            if (++heldItemTime > 200 && canTargetItem(held)) {
                heldItemTime = 0;
                eat(held);
            }
        } else heldItemTime = 0;
        if (worldObj.isRemote) return;
        if (attack > 0) dataWatcher.updateObject(ATTACK_TICK, attack - 1);
        if (isFlying()) {
            lookAboutInFlight();
            if (onGround && !isInWater() && timeFlying > 30) setFlying(false);
            timeFlying++;
            if (ridingEntity != null || isInLove()) setFlying(false);
        } else timeFlying = 0;
        if (stealCooldown > 0) stealCooldown--;
    }

    /** It looks this way and that, up to 60 degrees aside, as it flies. */
    private void lookAboutInFlight() {
        float look = getFlightLookYaw(), off = Math.abs(look - targetFlightLookYaw);
        if (flightLookCooldown > 0) flightLookCooldown--;
        if (flightLookCooldown == 0 && rand.nextInt(4) == 0 && off < .5F) {
            targetFlightLookYaw = rand.nextFloat() * 120 - 60;
            flightLookCooldown = 3 + rand.nextInt(15);
        }
        if (off > .5F)
            dataWatcher.updateObject(FLIGHT_LOOK_YAW, look + Math.min(off, 4) * (look < targetFlightLookYaw ? 1 : -1));
    }

    /** Ten seconds after it takes food it eats it, healing. */
    private void eat(ItemStack held) {
        if (worldObj.isRemote) {
            String particle = "iconcrack_" + Item.getIdFromItem(held.getItem()) + "_" + held.getItemDamage();
            double angle = Math.toRadians(renderYawOffset), radius = width * .65F;
            for (int i = 0; i < 2 + rand.nextInt(2); i++) worldObj.spawnParticle(
                particle,
                posX + radius * Math.sin(Math.PI + angle),
                posY + height * .6F,
                posZ + radius * Math.cos(angle),
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02);
            return;
        }
        heal(4);
        playSound("random.eat", getSoundVolume(), getSoundPitch());
        Item item = held.getItem();
        if (item.hasContainerItem(held)) entityDropItem(item.getContainerItem(held), 0);
        if (--held.stackSize <= 0) setCurrentItemOrArmor(0, null);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote || ridingEntity != null || !isFlying()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        // No gravity while it flies, as Alex's Mobs'.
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

    /** Over water or the void, with nowhere to land. */
    boolean overWaterOrVoid() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), y = MathHelper.floor_double(posY);
        while (y > 0 && worldObj.isAirBlock(x, y, z)) y--;
        return y <= 0 || worldObj.getBlock(x, y, z)
            .getMaterial()
            .isLiquid();
    }

    /** Alex's Mobs' {@code getSeagullGround}: the top of the solid ground or water at a column, from its height. */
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

    /** Alex's Mobs' {@code getBlockInViewAway}: a spot it can see some blocks off a point, eight to eleven up. */
    Vec3 inViewAway(double fromX, double fromZ, float radiusAdd) {
        float radius = 5 + radiusAdd + rand.nextInt(5), sign = rand.nextBoolean() ? 1 : -1;
        double angle = Math.toRadians(renderYawOffset) + 3.15F + rand.nextFloat() * sign;
        int x = MathHelper.floor_double(fromX + radius * Math.sin(Math.PI + angle)),
            z = MathHelper.floor_double(fromZ + radius * Math.cos(angle));
        Vec3 at = Vec3.createVectorHelper(x + .5, groundY(x, z) + 8 + rand.nextInt(4) + .5, z + .5);
        return BirdFlight.clearLine(this, at.xCoord, at.yCoord, at.zCoord)
            && getDistanceSq(at.xCoord, at.yCoord, at.zCoord) > 1 ? at : null;
    }

    /** Alex's Mobs' {@code getBlockGrounding}: the ground straight below it, if it can see the spot over it. */
    private Vec3 grounding() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), y = MathHelper.floor_double(posY);
        while (y > 1 && !worldObj.getBlock(x, y, z)
            .getMaterial()
            .isSolid()) y--;
        return BirdFlight.clearLine(this, x + .5, y + 1.5, z + .5) ? Vec3.createVectorHelper(x + .5, y + .5, z + .5)
            : null;
    }

    /** A point on its circle round where it began to circle, five degrees on a tick per block across. */
    private Vec3 orbitPoint(float radius) {
        double angle = Math.toRadians(orbitDist * (orbitClockwise ? -ticksExisted : ticksExisted));
        double x = orbitX + radius * Math.sin(angle), y = orbitY + rand.nextInt(2),
            z = orbitZ + radius * Math.cos(angle);
        return worldObj.isAirBlock(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z))
            ? Vec3.createVectorHelper(x, y, z)
            : null;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Flying", isFlying());
        tag.setInteger("StealCooldown", stealCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setFlying(tag.getBoolean("Flying"));
        stealCooldown = tag.getInteger("StealCooldown");
    }

    /** Its moving goals: on foot by path, in the air straight there. */
    private abstract static class Move extends ModernGoal<EntitySeagull> {

        Move(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        void fly(double x, double y, double z, double speed) {
            mob.setFlying(true);
            navigation().moveTo(x, y, z, speed);
        }
    }

    /**
     * Alex's Mobs' item target goal for the seagull: food more than eight blocks off, or any while it is flying, it
     * flies to, over it until close, and up a block while it can't see it.
     */
    private static final class ItemGoal extends CreatureAITargetItems<EntitySeagull> {

        ItemGoal(String path) {
            super(path, NAV, 1, 15, 16, item -> true, mob -> mob);
        }

        private boolean free() {
            EntityLivingBase target = mob.getAttackTarget();
            return !mob.isSitting() && (target == null || !target.isEntityAlive());
        }

        @Override
        public boolean canUse() {
            return super.canUse() && free();
        }

        @Override
        public boolean canContinueToUse() {
            return super.canContinueToUse() && free();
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
                moveControl().setWantedPosition(targetEntity.posX, targetEntity.posY, targetEntity.posZ, 1.5);
                mob.peck();
            }
            if (distance <= 8 && !mob.isFlying()) {
                navigation().moveTo(targetEntity.posX, targetEntity.posY, targetEntity.posZ, 1.5D);
                return;
            }
            double dx = mob.posX - targetEntity.posX, dz = mob.posZ - targetEntity.posZ;
            double y = !mob.canEntityBeSeen(targetEntity) ? mob.posY + 1
                : targetEntity.posY + (Math.sqrt(dx * dx + dz * dz) < 5 ? 0 : 1.8);
            mob.setFlying(true);
            navigation().moveTo(targetEntity.posX, y, targetEntity.posZ, 1.5D);
        }
    }

    /**
     * Alex's Mobs' {@code SeagullAIStealFromPlayers}: now and then it swoops on the nearest player in survival within
     * ten blocks across with food in their hotbar, snatches some and flies off with it for three seconds.
     */
    private static final class StealGoal extends Move {

        private EntityPlayer target;
        private Vec3 flee;
        private int fleeTime;

        StealGoal(String path) {
            super(path);
        }

        private static boolean stealable(ItemStack stack) {
            if (stack == null || !(stack.getItem() instanceof ItemFood)) return false;
            Object name = Item.itemRegistry.getNameForObject(stack.getItem());
            for (String blocked : MobConfig.seagullStealingBlacklist) if (blocked.equals(name)) return false;
            return true;
        }

        private static List<ItemStack> foods(EntityPlayer player) {
            List<ItemStack> foods = new ArrayList<>();
            for (int i = 0; i < 9; i++) {
                ItemStack stack = player.inventory.mainInventory[i];
                if (stealable(stack)) foods.add(stack);
            }
            return foods;
        }

        @Override
        public boolean canUse() {
            boolean halfSecond = mob.worldObj.getTotalWorldTime() % 10 == 0;
            if (mob.getAge() >= 100 && !halfSecond || mob.isSitting() || !MobConfig.seagullStealing) return false;
            if (!halfSecond && random().nextInt(12) != 0 || mob.stealCooldown > 0 || mob.getHeldItem() != null)
                return false;
            target = null;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityPlayer.class, mob.boundingBox.expand(10, 25, 10))) {
                EntityPlayer player = (EntityPlayer) o;
                if (player.capabilities.isCreativeMode || !player.isEntityAlive() || foods(player).isEmpty()) continue;
                if (target == null || mob.getDistanceToEntity(player) < mob.getDistanceToEntity(target))
                    target = player;
            }
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && !target.capabilities.isCreativeMode && (mob.getHeldItem() == null || fleeTime > 0);
        }

        @Override
        public void start() {
            mob.aiItemFlag = true;
        }

        @Override
        public void stop() {
            mob.aiItemFlag = false;
            target = null;
            flee = null;
            fleeTime = 0;
        }

        @Override
        public void tick() {
            fly(target.posX, target.posY + target.getEyeHeight(), target.posZ, 1.2D);
            if (mob.getDistanceToEntity(target) < 2 && mob.getHeldItem() == null) {
                List<ItemStack> foods = foods(target);
                if (foods.isEmpty()) {
                    target = null;
                    return;
                }
                // Any of them; Alex's Mobs' pick never takes the last.
                ItemStack food = foods.get(random().nextInt(foods.size()));
                ItemStack one = food.copy();
                one.stackSize = 1;
                if (--food.stackSize <= 0) for (int i = 0; i < 9; i++)
                    if (target.inventory.mainInventory[i] == food) target.inventory.mainInventory[i] = null;
                mob.peck();
                mob.setCurrentItemOrArmor(0, one);
                fleeTime = 60;
                mob.stealCooldown = 1500 + random().nextInt(1500);
            }
            if (fleeTime <= 0) return;
            if (flee == null) flee = mob.inViewAway(target.posX, target.posZ, 4);
            if (flee != null) {
                fly(flee.xCoord, flee.yCoord, flee.zCoord, 1.2D);
                if (mob.getDistanceSq(flee.xCoord, flee.yCoord, flee.zCoord) < 5)
                    flee = mob.inViewAway(flee.xCoord, flee.zCoord, 4);
            }
            fleeTime--;
        }
    }

    /**
     * Alex's Mobs' {@code AIWanderIdle}: on the ground it walks about and now and then takes off; aloft it flies to
     * spots it can see, sometimes circles where it is for a while, and comes down to land after twenty seconds.
     */
    private static final class WanderGoal extends Move {

        private double x, y, z;
        private boolean flight;
        private int orbitResetCooldown, maxOrbitTime = 360, orbitTime;

        WanderGoal(String path) {
            super(path);
        }

        @Override
        public boolean canUse() {
            if (orbitResetCooldown < 0) orbitResetCooldown++;
            EntityLivingBase target = mob.getAttackTarget();
            if (target != null && target.isEntityAlive() && mob.riddenByEntity == null || mob.isSitting()
                || mob.ridingEntity != null) return false;
            if (random().nextInt(20) != 0 && !mob.isFlying() || mob.aiItemFlag) return false;
            if (mob.isChild()) flight = false;
            else if (mob.isInWater()) flight = true;
            else if (mob.onGround) flight = random().nextInt(10) == 0;
            else {
                if (orbitResetCooldown == 0 && random().nextInt(6) == 0) {
                    orbitResetCooldown = 100 + random().nextInt(300);
                    mob.orbiting = true;
                    mob.orbitX = MathHelper.floor_double(mob.posX);
                    mob.orbitY = MathHelper.floor_double(mob.posY);
                    mob.orbitZ = MathHelper.floor_double(mob.posZ);
                    mob.orbitDist = 4 + random().nextInt(5);
                    mob.orbitClockwise = random().nextBoolean();
                    orbitTime = 0;
                    maxOrbitTime = (int) (180 + 360 * random().nextFloat());
                }
                flight = random().nextInt(5) != 0 && mob.timeFlying < 400;
            }
            Vec3 to = position();
            if (to == null) return false;
            x = to.xCoord;
            y = to.yCoord;
            z = to.zCoord;
            return true;
        }

        private Vec3 position() {
            if (orbitResetCooldown > 0 && mob.orbiting) return mob.orbitPoint(4 + random().nextInt(4));
            if (mob.riddenByEntity != null || mob.overWaterOrVoid()) flight = true;
            if (flight)
                return mob.timeFlying >= 340 && mob.riddenByEntity == null && !mob.overWaterOrVoid() ? mob.grounding()
                    : mob.inViewAway(mob.posX, mob.posZ, 0);
            return RandomPositionGenerator.findRandomTarget(mob, 10, 7);
        }

        @Override
        public boolean canContinueToUse() {
            return flight ? mob.isFlying() && mob.getDistanceSq(x, y, z) > 5
                : !navigation().isDone() && mob.riddenByEntity == null;
        }

        @Override
        public void start() {
            if (flight) fly(x, y, z, 1.0D);
            else navigation().moveTo(x, y, z, 1.0D);
        }

        private void land() {
            mob.setFlying(false);
            orbitTime = 0;
            mob.orbiting = false;
            orbitResetCooldown = -400 - random().nextInt(400);
        }

        @Override
        public void tick() {
            if (orbitResetCooldown > 0) orbitResetCooldown--;
            if (orbitResetCooldown < 0) orbitResetCooldown++;
            if (orbitResetCooldown > 0 && mob.orbiting) {
                if (orbitTime < maxOrbitTime && !mob.isInWater()) orbitTime++;
                else {
                    orbitTime = 0;
                    mob.orbiting = false;
                    orbitResetCooldown = -400 - random().nextInt(400);
                }
            }
            if (mob.isCollidedHorizontally && !mob.onGround) navigation().stop();
            if (flight) fly(x, y, z, 1.0D);
            else if (!mob.isFlying() || mob.onGround) navigation().moveTo(x, y, z, 1.0D);
            if (!flight && mob.isFlying() && mob.onGround) land();
            int bx = MathHelper.floor_double(mob.posX), by = MathHelper.floor_double(mob.posY - .5),
                bz = MathHelper.floor_double(mob.posZ);
            if (mob.isFlying() && (!mob.worldObj.isAirBlock(bx, by, bz) || mob.onGround)
                && !mob.isInWater()
                && mob.timeFlying > 30) land();
        }

        @Override
        public void stop() {
            navigation().stop();
        }
    }

    /** Alex's Mobs' {@code AIScatter}: a player in survival or a wolf within two blocks sends it up and away. */
    private static final class ScatterGoal extends Move {

        private Entity threat;
        private Vec3 flightTarget;
        private int cooldown;

        ScatterGoal(String path) {
            super(path);
        }

        private static boolean scares(Entity e) {
            return e.isEntityAlive() && (e instanceof net.minecraft.entity.passive.EntityWolf
                || e instanceof EntityPlayer && !((EntityPlayer) e).capabilities.isCreativeMode);
        }

        @Override
        public boolean canUse() {
            if (mob.ridingEntity != null || mob.isSitting() || mob.aiItemFlag || mob.riddenByEntity != null)
                return false;
            boolean halfSecond = mob.worldObj.getTotalWorldTime() % 10 == 0;
            if (mob.getAge() >= 100 && !halfSecond || random().nextInt(8) != 0 && !halfSecond) return false;
            threat = null;
            double best = Double.MAX_VALUE;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(
                Entity.class,
                net.minecraft.util.AxisAlignedBB.getBoundingBox(
                    mob.posX - 2,
                    mob.posY - 1.5,
                    mob.posZ - 2,
                    mob.posX + 2,
                    mob.posY + 2.5,
                    mob.posZ + 2))) {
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
                Vec3 away = mob.inViewAway(threat.posX, threat.posZ, 0);
                if (away != null && away.yCoord > mob.posY) flightTarget = away;
            }
            if (mob.getDistanceToEntity(threat) > 20) stop();
        }
    }
}

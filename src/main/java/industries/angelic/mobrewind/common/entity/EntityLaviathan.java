/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.HerdPanic;
import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIHerdPanic;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Cell;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.DolphinMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.body.BodyPose;
import industries.angelic.behavioral.entity.body.BodyShape;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' laviathan: a huge, passive, blackstone-plated reptile of the Nether's lava lakes. Now and then it
 * rests at the surface venting smoke, which lures crimson mosquitoes into its beak. A straddlite saddle seats four
 * on its back and a straddlite tack lets the front rider steer it; geared, it no longer wanders or dives. Hurt, it
 * flees with its kind; kept in water it hardens into obsidian. Crimson mosquito larvae breed it and magma cream heals
 * it.
 * <p>
 * 1.7.10 lets an entity carry one rider: its riders sit on {@link EntityLaviathanSeat}s, one per seat, that it keeps
 * on its back.
 */
public final class EntityLaviathan extends EntityAnimal implements IEntityMultiPart, SemiAquatic, HerdPanic {

    /** Swimming through lava and water, walking ashore. */
    private static final NavProfile NAV = NavProfile.of(
        Free.swimmer()
            .alsoThrough(Cell.LAVA))
        .whenever(
            EntityLaviathan::isAshore,
            NavProfile.of(
                Ground.walker()
                    .lavaSafe(true)));

    /** Alex's Mobs' laviathan goals; with a rider steering, the rider moves it instead. */
    public static final Behavior<EntityLaviathan> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityLaviathan>goalSelector()
                    .add(
                        0,
                        "herdPanic",
                        p -> ModernGoals.onlyWhen(mob -> !mob.hasHeadGear(), new AnimalAIHerdPanic<>(p, NAV, 1.0D)))
                    .add(1, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(3, "tempt", p -> new TemptGoal<>(p, NAV, 1.1D, EntityLaviathan::tempting, false))
                    .add(4, "findLiquid", FindLiquidGoal::new)
                    .add(5, "swim", RandomSwimGoal::new)
                    .add(6, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .add(7, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                    .build(),
                ModernGoals.controls(mob -> mob.getControllingPlayer() != null)))
        // Alex's Mobs' head: 4 degrees a tick, at most 50 off its body. Its body turns 4 degrees a tick there, and so
        // does its heading here, ashore and swimming, where Alex's Mobs' turns 90 and 5: a heading that ran ahead would
        // leave the body behind and swing the head and neck off it.
        .walk(
            WalkProfile.NATURAL.withTurnRate(4)
                .withHead(4, 50, 50))
        // Its swim control: 25 degrees of pitch a tick, at three times the speed times 0.03.
        .motor(
            SwitchMotor.steering(
                mob -> !mob.isAshore(),
                DolphinMotor.of(
                    DolphinMotor.Profile.sinking(1.5F, 0F, 4F)
                        .withPitchTurn(25F)
                        .throughLava())))
        .rotationOwnedByMobWhile(mob -> mob.getControllingPlayer() != null)
        .fullDetail()
        // Its neck and head stay out of blocks: it turns its head and body, and goes, only so far as keeps them clear.
        .body(new NeckShape())
        .build();

    private static final int FLAGS = 20, HEAD_HEIGHT = 21, CHILL_TIME = 22, ATTACK_TICK = 23, CONTROLLER = 24;
    private static final int FLAG_OBSIDIAN = 1, FLAG_BODY_GEAR = 2, FLAG_HEAD_GEAR = 4;

    public final EntityLaviathanPart headPart, neckPart1, neckPart2, neckPart3, neckPart4, neckPart5, seat1, seat2,
        seat3, seat4;
    public final EntityLaviathanPart[] theEntireNeck, allParts, seatParts;
    /** Its riders' seats, on the server. */
    private final EntityLaviathanSeat[] seats = new EntityLaviathanSeat[4];
    public float prevHeadHeight, swimProgress, prevSwimProgress, biteProgress, prevBiteProgress;
    public int revengeCooldown;
    private int conversionTime, dismountCooldown, headPeakCooldown, blockBreakCounter;
    private double lastX, lastZ;

    public EntityLaviathan(World world) {
        super(world);
        setSize(3.3F, 2.4F);
        stepHeight = 1.3F;
        isImmuneToFire = true;
        headPart = new EntityLaviathanPart(this, "head", 1.2F, .9F);
        neckPart1 = new EntityLaviathanPart(this, "neck1", .9F, .9F);
        neckPart2 = new EntityLaviathanPart(this, "neck2", .9F, .9F);
        neckPart3 = new EntityLaviathanPart(this, "neck3", .9F, .9F);
        neckPart4 = new EntityLaviathanPart(this, "neck4", .9F, .9F);
        neckPart5 = new EntityLaviathanPart(this, "neck5", .9F, .9F);
        seat1 = new EntityLaviathanPart(this, "seat1", .9F, .4F);
        seat2 = new EntityLaviathanPart(this, "seat2", .9F, .4F);
        seat3 = new EntityLaviathanPart(this, "seat3", .9F, .4F);
        seat4 = new EntityLaviathanPart(this, "seat4", .9F, .4F);
        theEntireNeck = new EntityLaviathanPart[] { neckPart1, neckPart2, neckPart3, neckPart4, neckPart5, headPart };
        allParts = new EntityLaviathanPart[] { neckPart1, neckPart2, neckPart3, neckPart4, neckPart5, headPart, seat1,
            seat2, seat3, seat4 };
        seatParts = new EntityLaviathanPart[] { seat1, seat2, seat3, seat4 };
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(HEAD_HEIGHT, 0F);
        dataWatcher.addObject(CHILL_TIME, 0);
        dataWatcher.addObject(ATTACK_TICK, 0);
        dataWatcher.addObject(CONTROLLER, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(60);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.3F);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    /** Modern's armor of 10, or 30 as obsidian, which modern caps at 20 as 1.7.10 must. */
    @Override
    public int getTotalArmorValue() {
        return Math.min(20, super.getTotalArmorValue() + (isObsidian() ? 30 : 10));
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    protected void fall(float distance) {}

    /** It comes in lava, so it counts toward the cap of the creatures that spawn in liquids. */
    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        if (forSpawnCount && isNoDespawnRequired()) return false;
        return type == EnumCreatureType.waterCreature;
    }

    /** In lava under open air, deep or shallow. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        if (MobConfig.laviathanSpawnRolls > 1 && rand.nextInt(MobConfig.laviathanSpawnRolls) != 0) return false;
        if (worldObj.getBlock(x, y, z)
            .getMaterial() != Material.lava) return false;
        while (worldObj.getBlock(x, y, z)
            .getMaterial() == Material.lava && y < worldObj.getHeight()) y++;
        return worldObj.isAirBlock(x, y, z) && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.laviathan.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.laviathan.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.LAVIATHAN_SPAWN_EGG);
    }

    /** Blackstone, and magma blocks or obsidian; both from Et Futurum Requiem. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        drop(
            isObsidian() ? "minecraft:obsidian" : "etfuturum:magma",
            rand.nextInt(4) + Math.round(looting * rand.nextFloat()));
        drop("etfuturum:blackstone", rand.nextInt(4) + Math.round(looting * rand.nextFloat()));
    }

    private void drop(String name, int count) {
        Object item = Item.itemRegistry.getObject(name);
        if (item instanceof Item && count > 0) dropItem((Item) item, count);
    }

    /** Its saddle and tack come off as it dies. */
    @Override
    protected void dropEquipment(boolean byPlayer, int looting) {
        super.dropEquipment(byPlayer, looting);
        if (hasBodyGear()) dropItem(ModItems.STRADDLE_SADDLE, 1);
        if (hasHeadGear()) dropItem(ModItems.STRADDLE_HELMET, 1);
        setBodyGear(false);
        setHeadGear(false);
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean on) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (on ? flags | bit : flags & ~bit));
    }

    public boolean isObsidian() {
        return flag(FLAG_OBSIDIAN);
    }

    public void setObsidian(boolean obsidian) {
        flag(FLAG_OBSIDIAN, obsidian);
    }

    public boolean hasBodyGear() {
        return flag(FLAG_BODY_GEAR);
    }

    public void setBodyGear(boolean gear) {
        flag(FLAG_BODY_GEAR, gear);
    }

    public boolean hasHeadGear() {
        return flag(FLAG_HEAD_GEAR);
    }

    public void setHeadGear(boolean gear) {
        flag(FLAG_HEAD_GEAR, gear);
    }

    public float getHeadHeight() {
        return MathHelper.clamp_float(dataWatcher.getWatchableObjectFloat(HEAD_HEIGHT), -3, 3);
    }

    private void setHeadHeight(float height) {
        dataWatcher.updateObject(HEAD_HEIGHT, MathHelper.clamp_float(height, -3, 3));
    }

    public int getChillTime() {
        return dataWatcher.getWatchableObjectInt(CHILL_TIME);
    }

    public void setChillTime(int ticks) {
        dataWatcher.updateObject(CHILL_TIME, ticks);
    }

    /** Resting at the surface, venting smoke. */
    public boolean isChilling() {
        return getChillTime() > 0;
    }

    private static boolean tempting(ItemStack stack) {
        return stack.getItem() == ModItems.MOSQUITO_LARVA || stack.getItem() == Items.magma_cream;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack != null && stack.getItem() == ModItems.MOSQUITO_LARVA;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityLaviathan(worldObj);
    }

    /** In lava or water, or with its feet in them. */
    public boolean shouldSwim() {
        return fluidHeight() >= .1 || handleLavaMovement() || isInWater();
    }

    boolean isAshore() {
        return !handleLavaMovement() && !isInWater();
    }

    /** How deep the liquid it stands in reaches up its body. */
    public double fluidHeight() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ);
        int y = MathHelper.floor_double(boundingBox.minY);
        double top = boundingBox.minY;
        while (y < worldObj.getHeight()) {
            Material material = worldObj.getBlock(x, y, z)
                .getMaterial();
            if (material != Material.lava && material != Material.water) break;
            int meta = worldObj.getBlockMetadata(x, y, z);
            top = y + 1 - (meta >= 8 ? 0 : (meta + 1) / 9F);
            y++;
        }
        return Math.max(0, top - boundingBox.minY);
    }

    public float getHeadYaw(float partial) {
        float yaw;
        if (partial == 0) yaw = rotationYawHead - renderYawOffset;
        else {
            float body = prevRenderYawOffset + (renderYawOffset - prevRenderYawOffset) * partial;
            float head = prevRotationYawHead + (rotationYawHead - prevRotationYawHead) * partial;
            yaw = head - body;
        }
        return MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(yaw), -50, 50);
    }

    @Override
    public int getVerticalFaceSpeed() {
        return 50;
    }

    /** The front rider steers when it has both its saddle and its tack. */
    public EntityPlayer getControllingPlayer() {
        if (!worldObj.isRemote) return findController();
        Entity entity = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(CONTROLLER));
        return entity instanceof EntityPlayer ? (EntityPlayer) entity : null;
    }

    /** Whether anyone rides it. */
    public boolean isVehicle() {
        for (EntityLaviathanSeat seat : seats) if (seat != null && seat.riddenByEntity != null) return true;
        return false;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack stack = player.getCurrentEquippedItem();
        Item item = stack == null ? null : stack.getItem();
        // Clicks on a neck or seat part cannot fall back to vanilla's living-entity item handling.
        if (item == Items.name_tag && stack.hasDisplayName()) {
            return (player.capabilities.isCreativeMode ? stack.copy() : stack).interactWithEntity(player, this);
        }
        if (item == Items.magma_cream && getHealth() < getMaxHealth()) {
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
            heal(10);
            return true;
        }
        if (item == ModItems.STRADDLE_HELMET && !hasHeadGear() && !isChild()) {
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
            if (!worldObj.isRemote) setHeadGear(true);
            return true;
        }
        if (item == ModItems.STRADDLE_SADDLE && !hasBodyGear() && !isChild()) {
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
            if (!worldObj.isRemote) setBodyGear(true);
            return true;
        }
        if (super.interact(player)) return true;
        if (isBreedingItem(stack) || !hasBodyGear() || isChild()) return false;
        if (worldObj.isRemote) return true;
        if (player.isSneaking()) ejectRiders();
        else if (player.ridingEntity == null) {
            // The seat nearest to where the player looks.
            Vec3 eyes = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ),
                look = player.getLookVec();
            double reach = player.getDistanceToEntity(this);
            seatRider(
                player,
                eyes.xCoord + look.xCoord * reach,
                eyes.yCoord + look.yCoord * reach,
                eyes.zCoord + look.zCoord * reach);
        }
        return true;
    }

    /** Seats an entity on the open seat nearest a point. */
    boolean seatRider(Entity rider, double x, double y, double z) {
        if (!canSeat(rider)) return false;
        int closest = -1;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            if (seats[i] != null && !seats[i].isDead && seats[i].riddenByEntity != null) continue;
            double d = seatPosition(i).squareDistanceTo(x, y, z);
            if (d < best) {
                best = d;
                closest = i;
            }
        }
        if (closest < 0) return false;
        EntityLaviathanSeat seat = new EntityLaviathanSeat(worldObj, this, closest);
        if (!worldObj.spawnEntityInWorld(seat)) return false;
        if (seat.isDead || !isEntityAlive() || !rider.isEntityAlive() || !canSeat(rider)) {
            seat.setDead();
            return false;
        }
        seats[closest] = seat;
        rider.mountEntity(seat);
        return true;
    }

    private boolean canSeat(Entity rider) {
        return rider.ridingEntity == null && !isInsideOfMaterial(Material.lava) && !isInsideOfMaterial(Material.water);
    }

    private void ejectRiders() {
        for (EntityLaviathanSeat seat : seats)
            if (seat != null && seat.riddenByEntity != null) seat.riddenByEntity.mountEntity(null);
    }

    private static final float[] SEAT_ANGLE = { 145, -145, 35, -35 };
    private static final float[] SEAT_RADIUS = { .75F, .75F, .95F, .95F };

    /** A seat's base follows the current body pose, even before the first tick or just after teleporting. */
    Vec3 seatPosition(int index) {
        float yaw = (float) Math.toRadians(renderYawOffset);
        float radius = SEAT_RADIUS[index] * (isChild() ? .5F : 1);
        return Vec3.createVectorHelper(
            posX + partX(yaw, SEAT_ANGLE[index]) * radius,
            posY,
            posZ + partZ(yaw, SEAT_ANGLE[index]) * radius);
    }

    /** How high its riders sit. */
    @Override
    public double getMountedYOffset() {
        return height - .4F;
    }

    /** A seat lost its rider. */
    void seatEmptied(EntityLaviathanSeat seat) {
        for (int i = 0; i < 4; i++) if (seats[i] == seat) seats[i] = null;
        dismountCooldown = 40 + rand.nextInt(40);
    }

    private EntityPlayer findController() {
        if (!hasHeadGear() || !hasBodyGear()) return null;
        for (EntityLaviathanSeat seat : seats) if (seat != null && !seat.isDead
            && seat.riddenByEntity instanceof EntityPlayer
            && seat.riddenByEntity.ridingEntity == seat
            && seat.riddenByEntity.isEntityAlive()) return (EntityPlayer) seat.riddenByEntity;
        return null;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.inWall || source.isFireDamage()) return false;
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && source.getEntity() != null && !worldObj.isRemote) {
            revengeCooldown = 100 + rand.nextInt(150);
            setChillTime(0);
        }
        return hurt;
    }

    @Override
    public World func_82194_d() {
        return worldObj;
    }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float amount) {
        return attackEntityFrom(source, amount);
    }

    @Override
    public Entity[] getParts() {
        return allParts;
    }

    @Override
    public boolean canBeCollidedWith() {
        return isEntityAlive();
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Obsidian", isObsidian());
        tag.setBoolean("HeadGear", hasHeadGear());
        tag.setBoolean("BodyGear", hasBodyGear());
        tag.setInteger("ChillTime", getChillTime());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setObsidian(tag.getBoolean("Obsidian"));
        setHeadGear(tag.getBoolean("HeadGear"));
        setBodyGear(tag.getBoolean("BodyGear"));
        setChillTime(tag.getInteger("ChillTime"));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        // Its body follows its heading at 4 degrees a tick, as Alex's Mobs' swim control sets it; vanilla would leave a
        // body that stands still up to 75 degrees off it, and its neck and head with it.
        renderYawOffset = prevRenderYawOffset
            + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(rotationYaw - prevRenderYawOffset), -4, 4);
        prevSwimProgress = swimProgress;
        prevBiteProgress = biteProgress;
        prevHeadHeight = getHeadHeight();
        if (shouldSwim()) {
            if (swimProgress < 5) swimProgress++;
        } else if (swimProgress > 0) swimProgress--;
        if (!worldObj.isRemote) {
            if (!isObsidian() && isInWater()) {
                if (conversionTime < 300) conversionTime++;
                else setObsidian(true);
            }
            if (shouldSwim()) fallDistance = 0;
        }
        placeParts();
        if (!worldObj.isRemote) {
            EntityPlayer controller = findController();
            dataWatcher.updateObject(CONTROLLER, controller == null ? -1 : controller.getEntityId());
            if (getChillTime() > 0) setChillTime(getChillTime() - 1);
            else if (shouldSwim() && rand.nextInt(isVehicle() ? 200 : 2000) == 0 && revengeCooldown == 0)
                setChillTime(100 + rand.nextInt(500));
            if (revengeCooldown > 0) revengeCooldown--;
            if (headPeakCooldown > 0) headPeakCooldown--;
            if (revengeCooldown == 0 && getAITarget() != null) setRevengeTarget(null);
            if (getControllingPlayer() == null && (isChilling() || hasHeadGear() || dismountCooldown > 0)) bob();
            liftHead();
        }
        if (isChilling()) lureMosquitoes();
        int attackTick = dataWatcher.getWatchableObjectInt(ATTACK_TICK);
        if (!worldObj.isRemote && attackTick > 0) dataWatcher.updateObject(ATTACK_TICK, --attackTick);
        if (attackTick > 0 && biteProgress < 5) biteProgress++;
        if (attackTick <= 0 && biteProgress > 0) biteProgress--;
        if (dismountCooldown > 0) dismountCooldown--;
        if (!worldObj.isRemote && hasBodyGear()) boardSmallMobs();
        if (!worldObj.isRemote && isVehicle()) breakLilyPads();
        lastX = posX;
        lastZ = posZ;
    }

    /** Its neck after its head, the head as high and turned as it holds it, and its four seats on its back. */
    private void placeParts() {
        double[][] previous = new double[allParts.length][3];
        for (int i = 0; i < allParts.length; i++) {
            previous[i][0] = allParts[i].posX;
            previous[i][1] = allParts[i].posY;
            previous[i][2] = allParts[i].posZ;
        }
        float scale = isChild() ? .5F : 1, yaw = (float) Math.toRadians(renderYawOffset), neckBase = .8F;
        float headYaw = getHeadYaw(0), headHeight = getHeadHeight();
        float contraction = 2 * Math.abs(headHeight / 3) + .5F * Math.abs(headYaw / 50);
        float level = 1 - Math.abs(rotationPitch / 90);
        for (int l = 0; l < theEntireNeck.length; l++) {
            float f = (float) l / theEntireNeck.length;
            float reach = -(2.2F + l - f * contraction);
            float turn = yaw + (float) Math.toRadians(f * headYaw);
            setPartPosition(
                theEntireNeck[l],
                MathHelper.sin(turn) * level * reach,
                neckBase + Math.sin(f * Math.PI / 2) * headHeight * 1.1F,
                -MathHelper.cos(turn) * level * reach,
                scale);
        }
        for (int i = 0; i < seatParts.length; i++) {
            Vec3 at = seatPosition(i);
            seatParts[i].setPosition(at.xCoord, posY + 2 * scale, at.zCoord);
            seatParts[i].onUpdate();
        }
        if (worldObj.isRemote && isChilling()) vent(yaw);
        for (int i = 0; i < allParts.length; i++) {
            allParts[i].prevPosX = allParts[i].lastTickPosX = previous[i][0];
            allParts[i].prevPosY = allParts[i].lastTickPosY = previous[i][1];
            allParts[i].prevPosZ = allParts[i].lastTickPosZ = previous[i][2];
        }
    }

    private void setPartPosition(EntityLaviathanPart part, double x, double y, double z, float scale) {
        part.setPosition(posX + x * scale, posY + y * scale, posZ + z * scale);
        part.onUpdate();
    }

    private static float partX(float yaw, float degrees) {
        return MathHelper.sin((float) (yaw + Math.toRadians(degrees)));
    }

    private static float partZ(float yaw, float degrees) {
        return -MathHelper.cos((float) (yaw + Math.toRadians(degrees)));
    }

    /** Smoke from the vents on its back and its head while it rests. */
    private void vent(float yaw) {
        if (!isChild()) {
            float[][] vents = { { 158, 1.75F, 1 }, { -166, 1.48F, 1 }, { 14, 1.78F, .9F }, { -14, 1.6F, 1.1F } };
            for (float[] v : vents) worldObj.spawnParticle(
                "smoke",
                posX + partX(yaw, v[0]) * v[1],
                posY + height * v[2],
                posZ + partZ(yaw, v[0]) * v[1],
                0,
                rand.nextDouble() / 5,
                0);
        }
        worldObj.spawnParticle(
            "smoke",
            headPart.posX + (rand.nextDouble() - .5) * headPart.width * 1.2,
            headPart.posY + headPart.height * .9,
            headPart.posZ + (rand.nextDouble() - .5) * headPart.width * 1.2,
            0,
            rand.nextDouble() / 5,
            0);
    }

    /** Resting or geared, it bobs at the surface rather than sinking. */
    private void bob() {
        if (!shouldSwim()) return;
        double fluid = fluidHeight();
        if (fluid >= height) motionY = .12F;
        else if (fluid >= height * .5F) motionY = .08F;
        else motionY = 0;
    }

    /**
     * Its head rides between the lowest and highest it can reach clear of walls and liquid; resting half out of the
     * liquid, it lifts it up out of the surface.
     */
    private void liftHead() {
        if (!isChilling() && headPeakCooldown == 0) {
            // Alex's Mobs' height, between what's below and above its head; or the nearest that keeps it out of blocks.
            float wanted = .5F + (lowHeadHeight() + highHeadHeight()) / 2;
            setHeadHeight(
                getHeadHeight() + (BEHAVIOR.clearance()
                    .clearLift(this, wanted, -3, 3, .2F) - getHeadHeight()) * .2F);
        } else {
            double fluid = fluidHeight();
            if (fluid <= height * .5F && fluid >= height * .25F) {
                float motion = (float) (motionX * motionX + motionY * motionY + motionZ * motionZ);
                setHeadHeight(MathHelper.clamp_float(getHeadHeight() + .1F - .2F * motion, 0, 2));
                headPeakCooldown = 5;
            }
        }
    }

    /**
     * Where its neck parts and head sit, as {@link #placeParts} puts them, for a pose: the pose's head turn is its
     * neck's, its lift how high it holds its head.
     */
    private static final class NeckShape implements BodyShape<EntityLaviathan> {

        @Override
        public void parts(EntityLaviathan body, BodyPose pose, Parts out) {
            float scale = body.isChild() ? .5F : 1, level = 1 - Math.abs(pose.pitch / 90);
            float headYaw = MathHelper.clamp_float(pose.headYaw, -50, 50);
            float contraction = 2 * Math.abs(pose.lift / 3) + .5F * Math.abs(headYaw / 50);
            for (int l = 0; l < body.theEntireNeck.length; l++) {
                EntityLaviathanPart part = body.theEntireNeck[l];
                float f = (float) l / body.theEntireNeck.length, reach = -(2.2F + l - f * contraction) * level * scale;
                float turn = (float) Math.toRadians(pose.yaw + f * headYaw);
                double x = MathHelper.sin(turn) * reach, z = -MathHelper.cos(turn) * reach;
                double y = (.8F + Math.sin(f * Math.PI / 2) * pose.lift * 1.1F) * scale, half = part.width / 2;
                out.add(x - half, y, z - half, x + half, y + part.height, z + half);
            }
        }

        @Override
        public float lift(EntityLaviathan body) {
            return body.getHeadHeight();
        }
    }

    private float lowHeadHeight() {
        float at = 0;
        while (at > -3 && !headInWall((float) posY + at) && !headInLiquid((float) posY + at)) at -= .2F;
        return at;
    }

    private float highHeadHeight() {
        float at = 3;
        while (at > 0 && (!headInWall((float) posY + at) || headInLiquid((float) posY + at))) at -= .2F;
        return at;
    }

    private boolean headInWall(float y) {
        if (noClip) return false;
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            headPart.posX - .4,
            y,
            headPart.posZ - .4,
            headPart.posX + .4,
            y + 1.0E-6,
            headPart.posZ + .4);
        return !worldObj.func_147461_a(box)
            .isEmpty();
    }

    private boolean headInLiquid(float y) {
        return !noClip && worldObj
            .getBlock(
                MathHelper.floor_double(headPart.posX),
                MathHelper.floor_double(y),
                MathHelper.floor_double(headPart.posZ))
            .getMaterial()
            .isLiquid();
    }

    /** Its smoke draws crimson mosquitoes to its beak, and it snaps up those that reach it. */
    private void lureMosquitoes() {
        boolean keep = false, bite = false;
        for (Object o : worldObj.getEntitiesWithinAABB(EntityCrimsonMosquito.class, boundingBox.expand(30, 30, 30))) {
            EntityCrimsonMosquito mosquito = (EntityCrimsonMosquito) o;
            if (!healthy(mosquito)) continue;
            if (!worldObj.isRemote) mosquito.setLuringLaviathan(getEntityId());
            keep = true;
        }
        if (keep && !worldObj.isRemote) setChillTime(Math.max(20, getChillTime()));
        for (Object o : worldObj
            .getEntitiesWithinAABB(EntityCrimsonMosquito.class, headPart.boundingBox.expand(1, 1, 1))) {
            EntityCrimsonMosquito mosquito = (EntityCrimsonMosquito) o;
            if (!healthy(mosquito)) continue;
            bite = true;
            if (biteProgress == 5 && !worldObj.isRemote) {
                mosquito.attackEntityFrom(DamageSource.causeMobDamage(this), 1000);
                mosquito.setShrinking(true);
                setChillTime(0);
            }
        }
        if (bite && !worldObj.isRemote && dataWatcher.getWatchableObjectInt(ATTACK_TICK) <= 0 && biteProgress == 0)
            dataWatcher.updateObject(ATTACK_TICK, 7);
    }

    private static boolean healthy(EntityCrimsonMosquito mosquito) {
        return mosquito.isEntityAlive() && mosquito.getHealth() > 0 && !mosquito.isSick();
    }

    /** Where it lures crimson mosquitoes to: its beak. */
    public Vec3 getLureMosquitoPos() {
        return Vec3.createVectorHelper(headPart.posX, headPart.posY + headPart.height * .4, headPart.posZ);
    }

    /** Saddled, it takes small passive mobs it bumps into on board. */
    private void boardSmallMobs() {
        List<?> touching = worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox.expand(.2, -.01, .2));
        for (Object o : touching) {
            if (!(o instanceof EntityLiving) || o instanceof IMob
                || o instanceof EntityWaterMob
                || o instanceof EntityLaviathan
                || o instanceof EntityLaviathanPart) continue;
            EntityLiving mob = (EntityLiving) o;
            if (mob.ridingEntity != null || mob.width >= width) continue;
            seatRider(mob, mob.posX, mob.posY, mob.posZ);
        }
    }

    /** Ridden, it swims through lily pads. */
    private void breakLilyPads() {
        if (blockBreakCounter > 0) {
            blockBreakCounter--;
            return;
        }
        if (!worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing")) return;
        boolean broke = false;
        for (int x = (int) Math.round(boundingBox.minX); x <= (int) Math.round(boundingBox.maxX); x++)
            for (int y = (int) Math.round(boundingBox.minY) - 1; y <= (int) Math.round(boundingBox.maxY) + 1
                && y <= 127; y++)
                for (int z = (int) Math.round(boundingBox.minZ); z <= (int) Math.round(boundingBox.maxZ); z++)
                    if (worldObj.getBlock(x, y, z) == Blocks.waterlily) {
                        motionX *= .6;
                        motionZ *= .6;
                        worldObj.func_147480_a(x, y, z, true);
                        broke = true;
                    }
        if (broke) blockBreakCounter = 10;
    }

    /** Ashore it walks at a third of its speed, as Alex's Mobs' slow walk does; ridden, at its full speed. */
    @Override
    public float getAIMoveSpeed() {
        return super.getAIMoveSpeed() * (shouldSwim() || getControllingPlayer() != null ? 1 : .3F);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            // The tracker moves it; physics here would fight the server's positions. Its gait still follows.
            motionX = motionY = motionZ = 0;
            gait();
            return;
        }
        EntityPlayer rider = getControllingPlayer();
        boolean liquid = handleLavaMovement() || isInWater();
        if (rider != null) {
            setAttackTarget(null);
            rotationYaw = rider.rotationYaw;
            rotationPitch = rider.rotationPitch * .5F;
            rotationYawHead = rider.rotationYawHead;
            if (rider.moveForward != 0) {
                float back = rider.moveForward < 0 ? .5F : 1;
                strafe = rider.moveStrafing * .25F;
                forward = rider.moveForward * (shouldSwim() ? .75F : .25F) * back;
                setSprinting(true);
            } else {
                strafe = forward = 0;
                setSprinting(false);
            }
            if (liquid) {
                // It keeps to the surface, and climbs out over a bank it runs into.
                double fluid = fluidHeight(), half = height * .5;
                double up = fluid > half ? MathHelper.clamp_double(fluid - half, 0, .15)
                    : MathHelper.clamp_double(fluid - half, -.15, 0);
                if (isCollidedHorizontally) up += .4;
                float speed = (float) getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue();
                if (forward != 0) {
                    moveFlying(strafe, forward, speed);
                    motionY += up * speed;
                }
                moveEntity(motionX, motionY, motionZ);
                motionX *= .5;
                motionY *= .5;
                motionZ *= .5;
                gait();
                return;
            }
            setAIMoveSpeed((float) getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        if (liquid) {
            moveEntity(motionX, motionY, motionZ);
            double drag = isVehicle() ? .5 : .9;
            motionX *= drag;
            motionY *= drag;
            motionZ *= drag;
            // It sinks while it neither rests nor carries anyone.
            if (!isVehicle() && !isChilling()) motionY -= .01F;
            gait();
            return;
        }
        super.moveEntityWithHeading(strafe, forward);
    }

    /** Its legs swing with how far it went across since last tick. */
    private void gait() {
        prevLimbSwingAmount = limbSwingAmount;
        float moved = (float) Math.hypot(posX - lastX, posZ - lastZ);
        limbSwingAmount += (Math.min(moved * 4, 1) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    public boolean shouldEnterWater() {
        return !isVehicle();
    }

    @Override
    public boolean shouldLeaveWater() {
        return isVehicle();
    }

    @Override
    public boolean shouldStopMoving() {
        return false;
    }

    @Override
    public int getWaterSearchRange() {
        return 14;
    }

    @Override
    public void onPanic() {}

    @Override
    public boolean canPanic() {
        return true;
    }

    /**
     * Alex's Mobs' {@code AnimalAIFindWaterLava}: ashore and wanting the liquid, it heads for lava or water within its
     * search range, at once with a target and else with one chance in 30 a check.
     */
    private static final class FindLiquidGoal extends ModernGoal<EntityLaviathan> {

        private int x, y, z;

        FindLiquidGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean inLiquid() {
            return mob.worldObj
                .getBlock(
                    MathHelper.floor_double(mob.posX),
                    MathHelper.floor_double(mob.posY),
                    MathHelper.floor_double(mob.posZ))
                .getMaterial()
                .isLiquid();
        }

        @Override
        public boolean canUse() {
            if (!mob.onGround || inLiquid()
                || !mob.shouldEnterWater()
                || mob.getAttackTarget() == null && random().nextInt(30) != 0) return false;
            return pick();
        }

        @Override
        public boolean canContinueToUse() {
            return mob.shouldEnterWater() && !navigation().isDone() && !inLiquid();
        }

        @Override
        public void start() {
            navigation().moveTo(x, y, z, 1.0D);
        }

        @Override
        public void tick() {
            navigation().moveTo(x, y, z, 1.0D);
        }

        private boolean pick() {
            boolean found = false;
            int range = mob.getWaterSearchRange();
            for (int i = 0; i < 15; i++) {
                int bx = MathHelper.floor_double(mob.posX) + random().nextInt(range) - range / 2,
                    by = MathHelper.floor_double(mob.posY) + 3,
                    bz = MathHelper.floor_double(mob.posZ) + random().nextInt(range) - range / 2;
                while (mob.worldObj.isAirBlock(bx, by, bz) && by > 1) by--;
                if (mob.worldObj.getBlock(bx, by, bz)
                    .getMaterial()
                    .isLiquid()) {
                    x = bx;
                    y = by;
                    z = bz;
                    found = true;
                }
            }
            return found;
        }
    }

    /**
     * Alex's Mobs' {@code LaviathanAIRandomSwimming}: unridden, ungeared and with no target, one chance in 22 a check
     * in liquid and 44 ashore, it swims to a spot in lava or water up to 16 blocks off and 5 up or down, a third of the
     * time up at the surface.
     */
    private static final class RandomSwimGoal extends ModernGoal<EntityLaviathan> {

        private double x, y, z;

        RandomSwimGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            // Resting at the surface it stays put, so a mosquito its smoke draws can reach its beak; Alex's Mobs
            // lets it swim off mid-rest with the mosquito chasing its head.
            if (mob.isVehicle() || mob.isChilling()
                || mob.getAttackTarget() != null
                || mob.hasHeadGear()
                || mob.hasBodyGear()) return false;
            if (random().nextInt(mob.isAshore() ? 44 : 22) != 0) return false;
            return pick();
        }

        @Override
        public boolean canContinueToUse() {
            return !navigation().isDone() && !mob.isVehicle() && !mob.isChilling();
        }

        @Override
        public void start() {
            navigation().moveTo(x, y, z, 1.0D);
        }

        @Override
        public void stop() {
            navigation().stop();
        }

        private boolean liquid(int bx, int by, int bz) {
            return mob.worldObj.getBlock(bx, by, bz)
                .getMaterial()
                .isLiquid();
        }

        private boolean pick() {
            int bx = 0, by = 0, bz = 0;
            boolean found = false;
            for (int i = 0; i <= 10 && !found; i++) {
                bx = MathHelper.floor_double(mob.posX) + random().nextInt(33) - 16;
                by = MathHelper.floor_double(mob.posY) + random().nextInt(11) - 5;
                bz = MathHelper.floor_double(mob.posZ) + random().nextInt(33) - 16;
                found = liquid(bx, by, bz);
            }
            if (!found) return false;
            if (random().nextInt(3) == 0) {
                while (liquid(bx, by, bz) && by < mob.worldObj.getHeight()) by++;
                by--;
            }
            x = bx + .5;
            y = by + .5;
            z = bz + .5;
            return true;
        }
    }
}

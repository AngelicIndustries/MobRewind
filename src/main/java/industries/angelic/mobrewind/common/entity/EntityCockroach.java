/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.UUID;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFleeLight;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.AvoidEntityGoal;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.cockroach.CockroachOfferingEvent;
import industries.angelic.mobrewind.api.cockroach.CockroachRegistry;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

public class EntityCockroach extends EntityAnimal implements IShearable, IModernBabyGrowthAnimal, TargetsDroppedItems {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /**
     * Alex's Mobs' {@code registerGoals}, line for line on Behavioral, with its foods from {@link CockroachRegistry}
     * and its cave centipede for Alex's Mobs' centipede. It goes for food only while it wants food, so not while it
     * dances, is in love or was just hurt, and it holds still while it dances, as its original's {@code travel} has it.
     */
    public static final Behavior<EntityCockroach> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityCockroach>targetSelector()
                    .add(
                        1,
                        "targetItems",
                        p -> ModernGoals
                            .onlyWhen(EntityCockroach::wantsFood, new CreatureAITargetItems<>(p, NAV, false)))
                    .build(),
                ModernGoals.<EntityCockroach>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "panic", p -> new PanicGoal<>(p, NAV, 1.1D))
                    .add(2, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(3, "tempt", p -> new TemptGoal<>(p, NAV, 1.0D, CockroachRegistry::isFoodstuff, false))
                    .add(
                        4,
                        "avoidCentipede",
                        p -> new AvoidEntityGoal<>(p, NAV, EntityCaveCentipede.class, 16.0F, 1.3D, 1.0D))
                    .add(
                        4,
                        "avoidPlayer",
                        p -> ModernGoals.onlyWhen(
                            mob -> !mob.isBreaded(),
                            new AvoidEntityGoal<>(p, NAV, EntityPlayer.class, 8.0F, 1.3D, 1.0D)))
                    .add(
                        5,
                        "fleeLight",
                        p -> ModernGoals.onlyWhen(mob -> !mob.isBreaded(), new AnimalAIFleeLight<>(p, NAV, 1.0D)))
                    .add(6, "stroll", p -> new RandomStrollGoal<>(p, NAV, 1.0D, 80))
                    .add(7, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                    .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(mob -> mob.isDancing() || mob.danceProgress > 0)))
        .walk(WalkProfile.NATURAL)
        .build();

    private static final int FLAGS = 20, WINGS = 21;
    public float prevDanceProgress, danceProgress;
    public int timeUntilNextEgg;
    private UUID musician;
    private int musicTicks;
    private boolean recordPlaying;
    private int recordX, recordY, recordZ;

    public EntityCockroach(World world) {
        super(world);
        setSize(.7F, .3F);
        stepHeight = .6F;
        timeUntilNextEgg = 24000 + rand.nextInt(24000);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(WINGS, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(6);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue((double) .35F);
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        return type == EnumCreatureType.ambient;
    }

    private boolean flag(int mask) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & mask) != 0;
    }

    private void flag(int mask, boolean value) {
        byte f = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? f | mask : f & ~mask));
    }

    public boolean isDancing() {
        return flag(1);
    }

    public boolean isHeadless() {
        return flag(2);
    }

    public boolean hasMaracas() {
        return flag(4);
    }

    public boolean isBreaded() {
        return flag(8);
    }

    public boolean isSilent() {
        return flag(16);
    }

    public void setSilent(boolean silent) {
        flag(16, silent);
    }

    @Override
    protected float getSoundVolume() {
        return isSilent() ? 0 : super.getSoundVolume();
    }

    public void setDancing(boolean value) {
        flag(1, value);
        resizePose();
    }

    public void setHeadless(boolean value) {
        flag(2, value);
    }

    public void setMaracas(boolean value) {
        flag(4, value);
        if (!value) {
            setDancing(false);
            musician = null;
        }
    }

    public void setBreaded(boolean value) {
        flag(8, value);
    }

    public int getWingFlapTicks() {
        return dataWatcher.getWatchableObjectByte(WINGS) & 255;
    }

    public void setWingFlapTicks(int ticks) {
        dataWatcher.updateObject(WINGS, (byte) MathHelper.clamp_int(ticks, 0, 19));
    }

    public UUID getNearestMusicianId() {
        return musician;
    }

    public void setNearestMusician(UUID id) {
        musician = id;
    }

    @Override
    public float getEyeHeight() {
        return height * .85F;
    }

    @Override
    public void setScaleForAge(boolean child) {
        resizePose();
    }

    private void resizePose() {
        if (dataWatcher == null) return;
        float factor = isChild() ? .5F : 1;
        float w = .7F * factor, h = (isDancing() ? .9F : .3F) * factor;
        if (width != w || height != h) {
            double x = posX, y = posY, z = posZ;
            setSize(.7F, isDancing() ? .9F : .3F);
            setScale(factor);
            setPosition(x, y, z);
        }
    }

    @Override
    public boolean handleWaterMovement() {
        inWater = worldObj.handleMaterialAcceleration(boundingBox.contract(.001, .001, .001), Material.water, this);
        if (inWater) {
            fallDistance = 0;
            extinguish();
        }
        return inWater;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return CockroachRegistry.isBreedable(stack);
    }

    @Override
    public EntityCockroach createChild(EntityAgeable mate) {
        EntityCockroach baby = new EntityCockroach(worldObj);
        baby.setBreaded(true);
        return baby;
    }

    @Override
    protected boolean canDespawn() {
        return !hasCustomNameTag() && !isBreaded() && !isHeadless() && !isDancing() && !hasMaracas();
    }

    @Override
    public boolean canTargetItem(ItemStack s) {
        return CockroachRegistry.isDroppedFood(s);
    }

    public boolean wantsFood() {
        return isEntityAlive() && !isDancing() && !isInLove() && getAITarget() == null;
    }

    /**
     * The offering can still be refused by its event; the goal then leaves it where it lies. A container the food
     * leaves, a bowl say, is dropped here, before the goal takes the food, and taken back if the drop changed the
     * offering.
     */
    @Override
    public boolean mayTakeItem(EntityItem item) {
        if (worldObj.isRemote || item == null || item.isDead || !wantsFood() || getDistanceSqToEntity(item) >= 2)
            return false;
        ItemStack original = item.getEntityItem();
        if (!canTargetItem(original)) return false;
        if (MinecraftForge.EVENT_BUS.post(new CockroachOfferingEvent(this, item))) return false;
        if (!offeringStillValid(item, original)) return false;
        ItemStack one = original.copy();
        one.stackSize = 1;
        ItemStack container = one.getItem()
            .hasContainerItem(one)
                ? one.getItem()
                    .getContainerItem(one)
                : null;
        // A rejected container insertion must not duplicate the returned container on a later pickup.
        if (container != null) {
            EntityItem returned = new EntityItem(worldObj, posX, posY, posZ, container);
            returned.delayBeforeCanPickup = 10;
            if (!worldObj.spawnEntityInWorld(returned)) return false;
            // EntityJoinWorldEvent is another plugin callback: it may change the source offering.
            if (!offeringStillValid(item, original)) {
                returned.setDead();
                return false;
            }
        }
        return true;
    }

    /** Eats one of the offering, which the goal then takes from the stack on the ground. */
    @Override
    public void onGetItem(EntityItem item) {
        heal(5);
        if (CockroachRegistry.isFoodstuff(item.getEntityItem())) setBreaded(true);
        trace("FOOD");
    }

    /** Takes one of an offering at once, as the goal does once it reaches it. */
    public boolean consumeOffering(EntityItem item) {
        if (!mayTakeItem(item)) return false;
        onGetItem(item);
        ItemStack original = item.getEntityItem();
        if (--original.stackSize <= 0) item.setDead();
        return true;
    }

    private boolean offeringStillValid(EntityItem item, ItemStack original) {
        return wantsFood() && !item.isDead
            && item.getEntityItem() == original
            && original.stackSize > 0
            && canTargetItem(original)
            && getDistanceSqToEntity(item) < 2;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack hand = player.getCurrentEquippedItem();
        if (hand != null && hand.getItem() == ModItems.MARACA && isEntityAlive() && !hasMaracas()) {
            if (!worldObj.isRemote) {
                setMaracas(true);
                if (!player.capabilities.isCreativeMode && --hand.stackSize <= 0)
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                trace("MARACA_GIVE");
            }
            return true;
        }
        if (isEntityAlive() && hasMaracas() && (hand == null || hand.getItem() != ModItems.MARACA)) {
            if (!worldObj.isRemote) {
                EntityItem drop = new EntityItem(worldObj, posX, posY + .1, posZ, new ItemStack(ModItems.MARACA));
                drop.delayBeforeCanPickup = 10;
                if (worldObj.spawnEntityInWorld(drop)) {
                    setMaracas(false);
                    trace("MARACA_TAKE");
                }
            }
            return true;
        }
        return super.interact(player);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.fall || source == DamageSource.drown
            || source == DamageSource.inWall
            || source == DamageSource.anvil
            || source.isExplosion()) return false;
        float before = getHealth() + getAbsorptionAmount();
        boolean accepted = super.attackEntityFrom(source, amount);
        if (!worldObj.isRemote && accepted && before > getHealth() + getAbsorptionAmount()) {
            setWingFlapTicks(5 + rand.nextInt(15));
            if (getHealth() <= 1 && amount > 0 && !isHeadless() && rand.nextInt(3) == 0) {
                setHeadless(true);
                worldObj.setEntityState(this, (byte) 68);
            }
            trace("HURT");
        }
        return accepted;
    }

    @Override
    public boolean isShearable(ItemStack item, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return isEntityAlive() && !isChild() && !isHeadless();
    }

    @Override
    public ArrayList<ItemStack> onSheared(ItemStack item, net.minecraft.world.IBlockAccess world, int x, int y, int z,
        int fortune) {
        if (!worldObj.isRemote && isShearable(item, world, x, y, z)) {
            setHeadless(true);
            setWingFlapTicks(5 + rand.nextInt(15));
            playSound("mob.sheep.shear", 1, 1);
            worldObj.setEntityState(this, (byte) 68);
            trace("SHEAR");
        }
        return new ArrayList<>();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        resizePose();
        prevDanceProgress = danceProgress;
        if (worldObj.isRemote && recordPlaying
            && (getDistanceSq(recordX + .5, recordY + .5, recordZ + .5) >= 3.46 * 3.46
                || worldObj.getBlock(recordX, recordY, recordZ) != Blocks.jukebox))
            recordPlaying = false;
        boolean dancing = isDancing() || worldObj.isRemote && recordPlaying;
        danceProgress = MathHelper.clamp_float(danceProgress + (dancing ? 1 : -1), 0, 5);
        if (!worldObj.isRemote) {
            if (!onGround || rand.nextInt(200) == 0) setWingFlapTicks(5 + rand.nextInt(15));
            else if (getWingFlapTicks() > 0) setWingFlapTicks(getWingFlapTicks() - 1);
            if (hasMaracas()) {
                if (!isDancing()) notifyMusicians();
                setDancing(true);
                if (++musicTicks % 20 == 0 && rand.nextFloat() < .3F) notifyMusicians();
                if (musicTicks % 20 == 1 && !isSilent()) worldObj.setEntityState(this, (byte) 67);
            } else {
                musicTicks = 0;
                EntityCockroach source = findMusician();
                boolean following = source != null && source.isEntityAlive()
                    && source.hasMaracas()
                    && getDistanceSqToEntity(source) <= 100;
                if (!following) musician = null;
                setDancing(following);
            }
            if (isEntityAlive() && !isChild() && --timeUntilNextEgg <= 0) {
                EntityItem egg = entityDropItem(new ItemStack(ModItems.COCKROACH_OOTHECA), 0);
                if (egg != null) egg.delayBeforeCanPickup = 10;
                timeUntilNextEgg = 24000 + rand.nextInt(24000);
                trace("LAY");
            }
            if (ticksExisted % 20 == 0) trace("TICK");
        }
    }

    private EntityCockroach findMusician() {
        if (musician != null)
            for (Object o : worldObj.getEntitiesWithinAABB(EntityCockroach.class, boundingBox.expand(11, 11, 11)))
                if (musician.equals(((Entity) o).getUniqueID())) return (EntityCockroach) o;
        return null;
    }

    private void notifyMusicians() {
        for (Object o : worldObj.getEntitiesWithinAABB(EntityCockroach.class, boundingBox.expand(10, 10, 10))) {
            EntityCockroach r = (EntityCockroach) o;
            if (!r.hasMaracas()) r.setNearestMusician(getUniqueID());
        }
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (isDancing() || danceProgress > 0) strafe = forward = 0;
        super.moveEntityWithHeading(strafe, forward);
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:cockroach_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        int count = rand.nextInt(2) + Math.round(rand.nextFloat() * Math.max(0, looting));
        if (count > 0) entityDropItem(new ItemStack(ModItems.COCKROACH_WING_FRAGMENT, count), 0);
        if (hasMaracas()) {
            if (!isHeadless() && rand.nextFloat() < .2F + .01F * looting)
                entityDropItem(new ItemStack(ModItems.SOMBRERO), 0);
            entityDropItem(new ItemStack(ModItems.MARACA), 0);
        }
    }

    @Override
    public float getBlockPathWeight(int x, int y, int z) {
        return .5F - Math.max(
            worldObj.getSavedLightValue(EnumSkyBlock.Block, x, y, z),
            worldObj.getSavedLightValue(EnumSkyBlock.Sky, x, y, z));
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        if (!SpawnTerrain.covered(worldObj, x, y, z, 1) || !worldObj.getBlock(x, y - 1, z)
            .getMaterial()
            .isSolid()) return false;
        if (worldObj.getSavedLightValue(EnumSkyBlock.Sky, x, y, z) > rand.nextInt(32)) return false;
        int old = worldObj.skylightSubtracted;
        int light;
        try {
            if (worldObj.isThundering()) worldObj.skylightSubtracted = 10;
            light = worldObj.getBlockLightValue(x, y, z);
        } finally {
            worldObj.skylightSubtracted = old;
        }
        return light <= rand.nextInt(8)
            && (MobConfig.cockroachSpawnRolls <= 0 || rand.nextInt(MobConfig.cockroachSpawnRolls) == 0)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 5;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Maracas", hasMaracas());
        n.setBoolean("Dancing", isDancing());
        n.setBoolean("Breaded", isBreaded());
        n.setBoolean("Headless", isHeadless());
        n.setBoolean("Silent", isSilent());
        n.setInteger("EggTime", timeUntilNextEgg);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setMaracas(n.getBoolean("Maracas"));
        setDancing(hasMaracas());
        setBreaded(n.getBoolean("Breaded"));
        setHeadless(n.getBoolean("Headless"));
        setSilent(n.getBoolean("Silent"));
        if (n.hasKey("EggTime")) timeUntilNextEgg = MathHelper.clamp_int(n.getInteger("EggTime"), 1, 47999);
        musician = null;
        musicTicks = 0;
        setWingFlapTicks(0);
    }

    public void trace(String action) {
        if (MobConfig.debugCockroach && hasCustomNameTag() && getCustomNameTag().startsWith("CockroachTrace"))
            MobRewind.LOG.info(
                "[CockroachTrace] action={} id={} tick={} pos={},{},{} yaw={} dance={} progress={} musician={} maracas={} headless={} breaded={} egg={}",
                action,
                getEntityId(),
                ticksExisted,
                posX,
                posY,
                posZ,
                rotationYaw,
                isDancing(),
                danceProgress,
                musician,
                hasMaracas(),
                isHeadless(),
                isBreaded(),
                timeUntilNextEgg);
    }

    @SideOnly(Side.CLIENT)
    public void setRecordPlayingNearby(int x, int y, int z, boolean playing) {
        recordX = x;
        recordY = y;
        recordZ = z;
        recordPlaying = playing;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte status) {
        if (status == 67) industries.angelic.mobrewind.client.CockroachMusic.start(this);
        else if (status == 68) {
            for (int i = 0; i < 3; i++) worldObj.spawnParticle(
                "slime",
                posX + (rand.nextFloat() - .5) * width,
                posY + height,
                posZ + (rand.nextFloat() - .5) * width,
                0,
                0,
                0);
        } else super.handleHealthUpdate(status);
    }
}

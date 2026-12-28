/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.behavioral.compat.alexsmobs.Follower;
import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFindWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeaveWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.SemiAquaticAIRandomSwimming;
import industries.angelic.behavioral.compat.alexsmobs.goal.TameableAIFollowOwnerWater;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.RandomPos;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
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
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' mimic octopus: a shy reef octopus that takes on the colour of what it rests on, flees players and
 * predators, and copies a creeper it comes across. Lobster tails tame it. A tame one follows, wanders or sits, and
 * scares off what threatens its owner by turning into a creeper on land, or a guardian or pufferfish in water; shown
 * gunpowder, prismarine or a pufferfish it turns into one; an ink sac stops or restarts its changing. Fed mimicream it
 * learns to fight in those forms, and turns mimicube colours. Out of water it dries out unless kept moist with slime
 * balls or given a water bucket to hold.
 * <p>
 * Alex's Mobs keeps the mimicream upgrade in its from-bucket flag, so a bucketed octopus counts as upgraded and an
 * upgraded one never despawns; here they are apart. 1.7.10 has no guardians or pufferfish to copy. Scared mobs drop
 * their target; Alex's Mobs also steers them away, which Behavioral's brains don't allow from outside.
 */
public final class EntityMimicOctopus extends EntityTameable implements SemiAquatic, Follower, Bucketable, ModernGait {

    /** Alex's Mobs' wide ground navigator on land, its semi-aquatic one in water. */
    private static final NavProfile NAV = NavProfile.of(Either.of(Ground.walker(), Free.swimmer()));

    /** What it can turn into. */
    public enum MimicState {
        OVERLAY,
        CREEPER,
        GUARDIAN,
        PUFFERFISH,
        MIMICUBE
    }

    /** Alex's Mobs' mimic octopus goals. */
    public static final Behavior<EntityMimicOctopus> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityMimicOctopus>targetSelector()
                .add(1, "ownerHurtBy", p -> new TargetGoals.OwnerHurtBy<>(p, NAV))
                .add(2, "ownerHurt", p -> new TargetGoals.OwnerHurt<>(p, NAV))
                .add(
                    3,
                    "hurtBy",
                    p -> ModernGoals.onlyWhen(EntityMimicOctopus::isTamed, new TargetGoals.HurtBy<>(p, NAV, false)))
                .build(),
            ModernGoals.<EntityMimicOctopus>goalSelector()
                .add(0, "attack", AttackGoal::new)
                .add(1, "sit", p -> new SitWhenOrderedToGoal<>(p, NAV))
                .add(2, "followOwner", p -> new TameableAIFollowOwnerWater<>(p, NAV, 1.3D, 4.0F, 2.0F, false))
                .add(3, "findWater", p -> new AnimalAIFindWater<>(p, NAV))
                .add(3, "leaveWater", p -> new AnimalAILeaveWater<>(p, NAV))
                .add(
                    4,
                    "tempt",
                    p -> new TemptGoal<EntityMimicOctopus>(p, NAV, 1.0D, EntityMimicOctopus::tempting, false) {

                        @Override
                        public void tick() {
                            // Tempted, it drops its disguise.
                            mob.setMimickedBlock(-1);
                            super.tick();
                            mob.camoCooldown = 40;
                            mob.stopMimicCooldown = 40;
                        }
                    })
                .add(5, "flee", FleeGoal::new)
                .add(7, "breed", p -> new BreedGoal<>(p, NAV, .8D))
                .add(8, "mimicNearbyMobs", MimicNearbyMobsGoal::new)
                .add(10, "swim", SwimGoal::new)
                .add(11, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .add(11, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .build(),
            ModernGoals.controls(EntityMimicOctopus::orderedToSit)))
        .walk(WalkProfile.NATURAL)
        // AnimalSwimMoveControllerSink(this, 1.3F, 1F) in water, MoveControl on land.
        .motor(
            SwitchMotor
                .steering(EntityMimicOctopus::isInWater, DolphinMotor.of(DolphinMotor.Profile.sinking(1.3F, 1.0F))))
        .build();

    private static final int FLAGS = 20, MIMIC = 21, PREV_MIMIC = 22, MOISTNESS = 23, COMMAND = 24, MIMIC_BLOCK = 25,
        PREV_MIMIC_BLOCK = 26, LAST_SCARED = 27, LASER_TARGET = 28, PITCH = 29;
    private static final int FLAG_FROM_BUCKET = 1, FLAG_UPGRADED = 2, FLAG_STOP_CHANGE = 4;

    public float transProgress, prevTransProgress, colorShiftProgress, prevColorShiftProgress, groundProgress = 5,
        prevGroundProgress, sitProgress, prevSitProgress, prevOctopusPitch;
    private MimicState localMimicState = MimicState.OVERLAY;
    private int localMimicBlock = -1, laserTarget = -1;
    private int moistureAttackTime, camoCooldown, mimicCooldown, stopMimicCooldown = -1, fishFeedings,
        mimicreamFeedings, exclaimTime, guardianLaserTime;

    public EntityMimicOctopus(World world) {
        super(world);
        setSize(.9F, .6F);
        camoCooldown = 120 + rand.nextInt(1200);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(MIMIC, 0);
        dataWatcher.addObject(PREV_MIMIC, -1);
        dataWatcher.addObject(MOISTNESS, 60000);
        dataWatcher.addObject(COMMAND, 0);
        dataWatcher.addObject(MIMIC_BLOCK, -1);
        dataWatcher.addObject(PREV_MIMIC_BLOCK, -1);
        dataWatcher.addObject(LAST_SCARED, -1);
        dataWatcher.addObject(LASER_TARGET, -1);
        dataWatcher.addObject(PITCH, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(16);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2F);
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

    public boolean isFromBucket() {
        return flag(FLAG_FROM_BUCKET);
    }

    /** Fed enough mimicream to fight in its disguises. */
    public boolean isUpgraded() {
        return flag(FLAG_UPGRADED);
    }

    public boolean isStopChange() {
        return flag(FLAG_STOP_CHANGE);
    }

    public MimicState getMimicState() {
        return MimicState.values()[MathHelper.clamp_int(dataWatcher.getWatchableObjectInt(MIMIC), 0, 4)];
    }

    public void setMimicState(MimicState state) {
        if (getMimicState() != state) dataWatcher.updateObject(PREV_MIMIC, dataWatcher.getWatchableObjectInt(MIMIC));
        dataWatcher.updateObject(MIMIC, state.ordinal());
    }

    public MimicState getPrevMimicState() {
        int prev = dataWatcher.getWatchableObjectInt(PREV_MIMIC);
        return prev == -1 ? null : MimicState.values()[MathHelper.clamp_int(prev, 0, 4)];
    }

    /** The block it wears the colour of, as id << 4 | meta, or -1. */
    public int getMimickedBlock() {
        return dataWatcher.getWatchableObjectInt(MIMIC_BLOCK);
    }

    void setMimickedBlock(int block) {
        if (getMimickedBlock() != block) dataWatcher.updateObject(PREV_MIMIC_BLOCK, getMimickedBlock());
        dataWatcher.updateObject(MIMIC_BLOCK, block);
    }

    public int getPrevMimickedBlock() {
        return dataWatcher.getWatchableObjectInt(PREV_MIMIC_BLOCK);
    }

    public int getMoistness() {
        return dataWatcher.getWatchableObjectInt(MOISTNESS);
    }

    void setMoistness(int moistness) {
        dataWatcher.updateObject(MOISTNESS, moistness);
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

    /** Its body's pitch in water, with its swim. */
    public float getOctopusPitch() {
        return dataWatcher.getWatchableObjectFloat(PITCH);
    }

    public boolean isActiveCamo() {
        return getMimicState() == MimicState.OVERLAY && getMimickedBlock() != -1;
    }

    /** Whether it beams at something as a guardian: upgraded, in water and with a target. */
    public boolean hasGuardianLaser() {
        return dataWatcher.getWatchableObjectInt(LASER_TARGET) != -1 && isUpgraded() && isInWater();
    }

    /** The mob its guardian laser is on, or null. */
    public EntityLivingBase getGuardianLaser() {
        int id = dataWatcher.getWatchableObjectInt(LASER_TARGET);
        if (!hasGuardianLaser()) return null;
        if (!worldObj.isRemote) return getAttackTarget();
        Entity entity = worldObj.getEntityByID(id);
        return entity instanceof EntityLivingBase ? (EntityLivingBase) entity : null;
    }

    public float getLaserAttackAnimationScale(float partial) {
        return (guardianLaserTime + partial) / 30F;
    }

    private void setLaserTarget(int id) {
        dataWatcher.updateObject(LASER_TARGET, id);
    }

    private static boolean is(ItemStack stack, Item item, int meta) {
        return stack != null && stack.getItem() == item && (meta < 0 || stack.getItemDamage() == meta);
    }

    private static boolean named(ItemStack stack, String name) {
        return stack != null && name.equals(Item.itemRegistry.getNameForObject(stack.getItem()));
    }

    /** Alex's Mobs' {@code mimic_octopus_tameables}: lobster tails. */
    static boolean tameable(ItemStack stack) {
        return is(stack, ModItems.LOBSTER_TAIL, -1) || is(stack, ModItems.COOKED_LOBSTER_TAIL, -1);
    }

    /** Alex's Mobs' {@code mimic_octopus_breedables}: tropical fish, here a clownfish. */
    static boolean breedable(ItemStack stack) {
        return is(stack, Items.fish, 2);
    }

    static boolean tempting(ItemStack stack) {
        return tameable(stack) || breedable(stack);
    }

    /** The form its owner shows it: gunpowder or a creeper head, prismarine (Et Futurum's), or a pufferfish. */
    static MimicState stateForItem(ItemStack stack) {
        if (is(stack, Items.gunpowder, -1) || is(stack, Items.skull, 4)) return MimicState.CREEPER;
        if (named(stack, "etfuturum:prismarine_shard") || named(stack, "etfuturum:prismarine_crystals"))
            return MimicState.GUARDIAN;
        if (is(stack, Items.fish, 3)) return MimicState.PUFFERFISH;
        return null;
    }

    /** Alex's Mobs' {@code mimic_octopus_fears}, players besides. */
    static boolean fears(Entity entity) {
        if (!entity.isEntityAlive()) return false;
        if (entity instanceof EntityPlayer) return !((EntityPlayer) entity).capabilities.isCreativeMode;
        return entity instanceof EntityOrca || entity instanceof EntityHammerheadShark
            || entity instanceof EntityMantisShrimp
            || entity instanceof EntityCachalotWhale
            || entity instanceof EntityFrilledShark
            || entity instanceof EntityCatfish
            || entity instanceof EntityCaiman;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && breedable(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityMimicOctopus(worldObj);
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
    protected String getLivingSound() {
        return "mobrewind:entity.mimic_octopus.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.mimic_octopus.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.MIMIC_OCTOPUS_SPAWN_EGG);
    }

    /** An ink sac at most, more with looting. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        int count = rand.nextInt(2) + (looting > 0 ? rand.nextInt(looting + 1) : 0);
        if (count > 0) entityDropItem(new ItemStack(Items.dye, count, 0), 0);
    }

    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        return forSpawnCount ? type == EnumCreatureType.waterCreature : super.isCreatureType(type, false);
    }

    /** On the sea floor at sea level or below: stone, dirt, sand, gravel or clay. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        if (!(MobConfig.mimicOctopusSpawnRolls <= 1 || rand.nextInt(MobConfig.mimicOctopusSpawnRolls) == 0)
            || !worldObj.checkNoEntityCollision(boundingBox)
            || worldObj.getBlock(x, y, z)
                .getMaterial() != Material.water)
            return false;
        while (y > 0 && worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water) y--;
        Material floor = worldObj.getBlock(x, y, z)
            .getMaterial();
        return y <= SpawnTerrain.seaLevel(worldObj) && (floor == Material.rock || floor == Material.ground
            || floor == Material.grass
            || floor == Material.sand
            || floor == Material.clay);
    }

    @Override
    protected boolean canDespawn() {
        return !isTamed() && !isFromBucket() && !hasCustomNameTag();
    }

    private static void consume(EntityPlayer player, ItemStack stack) {
        if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    }

    private void eatingParticles(ItemStack stack) {
        worldObj.setEntityState(this, (byte) 70);
        playSound("random.eat", getSoundVolume(), getSoundPitch());
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() == Items.name_tag && held.hasDisplayName()) return false;
        MimicState shown = stateForItem(held);
        if (shown != null && isTamed()) {
            if (!worldObj.isRemote && mimicCooldown == 0) {
                setMimicState(shown);
                mimicCooldown = 20;
                stopMimicCooldown = isUpgraded() ? 120 : 1200;
                camoCooldown = stopMimicCooldown;
                setMimickedBlock(-1);
            }
            return true;
        }
        boolean tame = isTamed();
        if (tame && is(held, Items.dye, 0)) {
            if (!worldObj.isRemote) {
                flag(FLAG_STOP_CHANGE, !isStopChange());
                if (isStopChange()) eatingParticles(held);
                else {
                    worldObj.setEntityState(this, (byte) 6);
                    mimicEnvironment();
                }
            }
            return true;
        }
        if (!tame && tameable(held)) {
            if (!worldObj.isRemote) {
                consume(player, held);
                playSound("random.eat", getSoundVolume(), getSoundPitch());
                fishFeedings++;
                if (getMimicState() == MimicState.OVERLAY && getMimickedBlock() == -1) {
                    if (fishFeedings > 5 && rand.nextInt(2) == 0 || fishFeedings > 8) {
                        setTamed(true);
                        func_152115_b(
                            player.getUniqueID()
                                .toString());
                        setCommand(1);
                        worldObj.setEntityState(this, (byte) 7);
                    } else worldObj.setEntityState(this, (byte) 6);
                }
            }
            return true;
        }
        if (tame && tameable(held)) {
            if (getHealth() >= getMaxHealth()) return false;
            if (!worldObj.isRemote) {
                consume(player, held);
                playSound("random.eat", getSoundVolume(), getSoundPitch());
                heal(5);
            }
            return true;
        }
        if (tame) {
            if (held != null && held.getItem() == Items.water_bucket && Bucketable.pickUp(this, player)) return true;
            if (is(held, Items.slime_ball, -1) && getMoistness() < 24000) {
                if (!worldObj.isRemote) {
                    setMoistness(48000);
                    eatingParticles(held);
                    consume(player, held);
                }
                return true;
            }
            if (!isUpgraded() && is(held, ModItems.MIMICREAM, -1)) {
                if (!worldObj.isRemote) {
                    mimicreamFeedings++;
                    if (mimicreamFeedings > 5 || mimicreamFeedings > 2 && rand.nextInt(2) == 0) {
                        worldObj.setEntityState(this, (byte) 7);
                        flag(FLAG_UPGRADED, true);
                        setMimicState(MimicState.MIMICUBE);
                        flag(FLAG_STOP_CHANGE, false);
                        setMimickedBlock(-1);
                        stopMimicCooldown = 40;
                    }
                    eatingParticles(held);
                    consume(player, held);
                }
                return true;
            }
        }
        if (super.interact(player)) return true;
        if (!isTamed() || !func_152114_e(player) || isBreedingItem(held)) return false;
        if (worldObj.isRemote) return true;
        if (player.isSneaking()) {
            // Its owner hands it an item to hold, or takes back the one it holds; a water bucket keeps it moist.
            ItemStack holding = getHeldItem();
            if (holding == null && held != null) {
                ItemStack one = held.copy();
                one.stackSize = 1;
                setCurrentItemOrArmor(0, one);
                consume(player, held);
            } else if (holding != null) {
                entityDropItem(holding.copy(), 0);
                setCurrentItemOrArmor(0, null);
            }
            return true;
        }
        setCommand((getCommand() + 1) % 3);
        player.addChatMessage(
            new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) {
        if (id == 68) {
            if (exclaimTime == 0) exclaimTime = 20;
        } else if (id == 70) {
            for (int i = 6 + rand.nextInt(3); i > 0; i--) worldObj.spawnParticle(
                "slime",
                posX + (rand.nextFloat() - .5) * width,
                posY + height * .5 + rand.nextFloat() * height * .5,
                posZ + (rand.nextFloat() - .5) * width,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02);
        } else super.handleHealthUpdate(id);
    }

    @Override
    public ItemStack saveToBucket() {
        ItemStack bucket = new ItemStack(ModItems.MIMIC_OCTOPUS_BUCKET);
        NBTTagCompound data = new NBTTagCompound(), tag = new NBTTagCompound();
        writeEntityToNBT(data);
        tag.setTag("MimicOctopusData", data);
        bucket.setTagCompound(tag);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
        return bucket;
    }

    @Override
    public void loadFromBucket(ItemStack bucket) {
        if (bucket.hasTagCompound() && bucket.getTagCompound()
            .hasKey("MimicOctopusData"))
            readEntityFromNBT(
                bucket.getTagCompound()
                    .getCompoundTag("MimicOctopusData"));
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        setMoistness(60000);
        flag(FLAG_FROM_BUCKET, true);
    }

    /** Takes on the colour of the block it rests on, unless told to keep its form. */
    void mimicEnvironment() {
        if (isStopChange()) return;
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY + getEyeHeight()),
            z = MathHelper.floor_double(posZ);
        while (y > 1 && (worldObj.isAirBlock(x, y, z) || worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water)) y--;
        Block block = worldObj.getBlock(x, y, z);
        if (!worldObj.isAirBlock(x, y, z)) {
            setMimicState(MimicState.OVERLAY);
            setMimickedBlock(Block.getIdFromBlock(block) << 4 | worldObj.getBlockMetadata(x, y, z) & 15);
        }
        stopMimicCooldown = rand.nextInt(2200);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (localMimicBlock != getPrevMimickedBlock()) {
            localMimicBlock = getPrevMimickedBlock();
            colorShiftProgress = 0;
        }
        if (localMimicState != getPrevMimicState()) {
            localMimicState = getPrevMimicState();
            transProgress = 0;
        }
        int bx = MathHelper.floor_double(posX), by = MathHelper.floor_double(posY + getEyeHeight() - 1),
            bz = MathHelper.floor_double(posZ);
        boolean ground = worldObj.isSideSolid(bx, by, bz, net.minecraftforge.common.util.ForgeDirection.UP)
            && getMimicState() != MimicState.GUARDIAN || !isInWater()
            || orderedToSit();
        prevTransProgress = transProgress;
        prevColorShiftProgress = colorShiftProgress;
        prevGroundProgress = groundProgress;
        prevSitProgress = sitProgress;
        prevOctopusPitch = getOctopusPitch();
        transProgress = MathHelper
            .clamp_float(transProgress + (getPrevMimicState() != getMimicState() ? .25F : -.25F), 0, 5);
        colorShiftProgress = MathHelper
            .clamp_float(colorShiftProgress + (getPrevMimickedBlock() != getMimickedBlock() ? .25F : -.25F), 0, 5);
        groundProgress = MathHelper.clamp_float(groundProgress + (ground ? .5F : -.5F), 0, 5);
        sitProgress = MathHelper.clamp_float(sitProgress + (orderedToSit() ? .5F : -.5F), 0, 5);
        updateLaser();
        if (worldObj.isRemote) {
            if (exclaimTime > 0 && --exclaimTime == 0) {
                Entity scared = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(LAST_SCARED));
                if (scared != null && transProgress >= 5) MobRewind.proxy.spawnTigerShock(scared);
            }
            return;
        }
        if (isInWater()) Entities.syncAngle(this, PITCH, (float) -Math.toDegrees(motionY * 3));
        if (camoCooldown > 0) camoCooldown--;
        if (mimicCooldown > 0) mimicCooldown--;
        if (stopMimicCooldown > 0) stopMimicCooldown--;
        ItemStack holding = getHeldItem();
        if (!isWet() && (holding == null || holding.getItem() != Items.water_bucket)) {
            setMoistness(getMoistness() - 1);
            if (getMoistness() <= 0 && moistureAttackTime-- <= 0) {
                setCommand(getCommand() == 2 ? 0 : getCommand());
                attackEntityFrom(DamageSource.drown, rand.nextInt(2) == 0 ? 1 : 0);
                moistureAttackTime = 20;
            }
        } else setMoistness(60000);
        if (camoCooldown <= 0 && rand.nextInt(300) == 0) {
            mimicEnvironment();
            camoCooldown = rand.nextInt(2200) + 200;
        }
        if ((getMimicState() != MimicState.OVERLAY || getMimickedBlock() != -1) && stopMimicCooldown == 0
            && !isStopChange()) {
            setMimicState(MimicState.OVERLAY);
            setMimickedBlock(-1);
            stopMimicCooldown = -1;
        }
        if (ticksExisted % 40 == 0) heal(2);
    }

    /** Upgraded and in guardian form, it charges a beam for a second and a half and it strikes. */
    private void updateLaser() {
        int id = dataWatcher.getWatchableObjectInt(LASER_TARGET);
        if (id != laserTarget) {
            laserTarget = id;
            guardianLaserTime = 0;
        }
        EntityLivingBase target = getGuardianLaser();
        if (target == null) return;
        if (guardianLaserTime < 30) guardianLaserTime++;
        if (worldObj.isRemote) {
            double dx = target.posX - posX, dy = target.posY + target.height * .5 - (posY + getEyeHeight()),
                dz = target.posZ - posZ, length = Math.sqrt(dx * dx + dy * dy + dz * dz),
                scale = getLaserAttackAnimationScale(0);
            for (double d = rand.nextDouble(); d < length; d += 1.8 - scale + rand.nextDouble() * (1.7 - scale))
                worldObj.spawnParticle(
                    "bubble",
                    posX + dx / length * d,
                    posY + getEyeHeight() + dy / length * d,
                    posZ + dz / length * d,
                    0,
                    0,
                    0);
            return;
        }
        if (guardianLaserTime == 30) {
            target.attackEntityFrom(DamageSource.causeMobDamage(this), 5);
            guardianLaserTime = 0;
            setLaserTarget(-1);
        }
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

    /** Its gait follows how far it went, up and down too, twice as eager ashore. */
    @Override
    public float gaitTarget(double dx, double dy, double dz) {
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz) * (groundProgress < 2.5F ? 4 : 8);
    }

    @Override
    public boolean shouldEnterWater() {
        EntityLivingBase target = getAttackTarget();
        return !orderedToSit() && (target == null || target.isInWater());
    }

    @Override
    public boolean shouldLeaveWater() {
        EntityLivingBase target = getAttackTarget();
        return target != null && !target.isInWater();
    }

    @Override
    public boolean shouldStopMoving() {
        return orderedToSit();
    }

    @Override
    public int getWaterSearchRange() {
        return 16;
    }

    /** Whether something solid is between its eyes and that point. */
    boolean blocked(Vec3 target) {
        return worldObj.func_147447_a(
            Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ),
            Vec3.createVectorHelper(target.xCoord, target.yCoord, target.zCoord),
            false,
            true,
            false) != null;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("MimicState", getMimicState().ordinal());
        tag.setBoolean("Upgraded", isUpgraded());
        tag.setInteger("OctoCommand", getCommand());
        tag.setInteger("Moistness", getMoistness());
        tag.setBoolean("FromBucket", isFromBucket());
        tag.setBoolean("StopChange", isStopChange());
        int block = getMimickedBlock();
        if (block != -1) {
            Object name = Block.blockRegistry.getNameForObject(Block.getBlockById(block >> 4));
            if (name != null) {
                tag.setString("MimickedBlock", name.toString());
                tag.setInteger("MimickedMeta", block & 15);
            }
        }
        tag.setInteger("CamoCooldown", camoCooldown);
        tag.setInteger("MimicCooldown", mimicCooldown);
        tag.setInteger("StopMimicCooldown", stopMimicCooldown);
        tag.setInteger("FishFeedings", fishFeedings);
        tag.setInteger("MimicreamFeedings", mimicreamFeedings);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        dataWatcher.updateObject(MIMIC, MathHelper.clamp_int(tag.getInteger("MimicState"), 0, 4));
        flag(FLAG_UPGRADED, tag.getBoolean("Upgraded"));
        flag(FLAG_STOP_CHANGE, tag.getBoolean("StopChange"));
        flag(FLAG_FROM_BUCKET, tag.getBoolean("FromBucket"));
        setCommand(tag.getInteger("OctoCommand"));
        setMoistness(tag.hasKey("Moistness") ? tag.getInteger("Moistness") : 60000);
        int block = -1;
        if (tag.hasKey("MimickedBlock")) {
            Block found = Block.getBlockFromName(tag.getString("MimickedBlock"));
            if (found != null && found != Blocks.air)
                block = Block.getIdFromBlock(found) << 4 | tag.getInteger("MimickedMeta") & 15;
        }
        setMimickedBlock(block);
        camoCooldown = tag.getInteger("CamoCooldown");
        mimicCooldown = tag.getInteger("MimicCooldown");
        stopMimicCooldown = tag.hasKey("StopMimicCooldown") ? tag.getInteger("StopMimicCooldown") : -1;
        fishFeedings = tag.getInteger("FishFeedings");
        mimicreamFeedings = tag.getInteger("MimicreamFeedings");
    }

    /**
     * Alex's Mobs' mimic octopus {@code AIAttack}: a tame octopus with a target swims at it; close up it disguises
     * itself to scare it off, a creeper on land, a guardian or pufferfish in water, for three to six seconds, and if
     * upgraded fights in that form: the pufferfish poisons, the guardian beams, the creeper bursts harmlessly to
     * blocks.
     */
    private static final class AttackGoal extends ModernGoal<EntityMimicOctopus> {

        private int executionCooldown, scareMobTime;
        private Vec3 fleePosition;

        AttackGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (executionCooldown > 0) {
                mob.setLaserTarget(-1);
                executionCooldown--;
            }
            if (mob.isStopChange() && mob.getMimicState() == MimicState.OVERLAY) return false;
            EntityLivingBase target = mob.getAttackTarget();
            return executionCooldown == 0 && mob.isTamed() && target != null && target.isEntityAlive();
        }

        @Override
        public void stop() {
            fleePosition = null;
            scareMobTime = 0;
            executionCooldown = 100 + random().nextInt(200);
            if (mob.isUpgraded()) executionCooldown = 30;
            else {
                mob.setRevengeTarget(null);
                mob.setAttackTarget(null);
            }
            if (mob.stopMimicCooldown <= 0) mob.mimicEnvironment();
            mob.setLaserTarget(-1);
        }

        private Vec3 fleePosition(EntityLivingBase fleer) {
            for (int i = 0; i < 15; i++) {
                int x = MathHelper.floor_double(fleer.posX) + random().nextInt(32) - 16,
                    y = MathHelper.floor_double(fleer.posY) + random().nextInt(16),
                    z = MathHelper.floor_double(fleer.posZ) + random().nextInt(32) - 16;
                while (fleer.worldObj.isAirBlock(x, y, z) && y > 1) y--;
                if (!(fleer instanceof EntityCreature) || ((EntityCreature) fleer).getBlockPathWeight(x, y, z) >= 0)
                    return Vec3.createVectorHelper(x + .5, y + .5, z + .5);
            }
            return null;
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            if (scareMobTime > 0) {
                if (fleePosition == null
                    || target.getDistanceSq(fleePosition.xCoord, fleePosition.yCoord, fleePosition.zCoord)
                        < target.width * target.width * 2)
                    fleePosition = fleePosition(target);
                if (target instanceof EntityLiving) ((EntityLiving) target).setAttackTarget(null);
                if (target instanceof EntityCreature && fleePosition != null) ((EntityCreature) target).getNavigator()
                    .tryMoveToXYZ(fleePosition.xCoord, fleePosition.yCoord, fleePosition.zCoord, 1.5D);
                mob.camoCooldown = Math.max(mob.camoCooldown, 20);
                mob.stopMimicCooldown = Math.max(mob.stopMimicCooldown, 20);
                if (--scareMobTime == 0) {
                    stop();
                    return;
                }
            }
            double distance = mob.getDistanceToEntity(target);
            boolean move = true;
            if (distance < 7 && mob.canEntityBeSeen(target)
                && mob.getMimicState() == MimicState.GUARDIAN
                && mob.isUpgraded()) {
                mob.setLaserTarget(target.getEntityId());
                move = false;
            }
            if (distance < 3) {
                mob.dataWatcher.updateObject(LAST_SCARED, target.getEntityId());
                if (move) move = mob.isUpgraded() && distance > 2;
                navigation().stop();
                if (!mob.isStopChange()) {
                    mob.setMimickedBlock(-1);
                    MimicState prev = mob.getMimicState();
                    if (mob.isInWater()) {
                        if (prev != MimicState.GUARDIAN && prev != MimicState.PUFFERFISH)
                            mob.setMimicState(random().nextBoolean() ? MimicState.GUARDIAN : MimicState.PUFFERFISH);
                    } else mob.setMimicState(MimicState.CREEPER);
                }
                if (mob.getMimicState() != MimicState.OVERLAY) {
                    mob.mimicCooldown = 40;
                    mob.stopMimicCooldown = Math.max(mob.stopMimicCooldown, 60);
                }
                if (mob.isUpgraded() && mob.transProgress >= 5) fight(target);
                if (scareMobTime == 0) {
                    mob.worldObj.setEntityState(mob, (byte) 68);
                    scareMobTime = 60 + random().nextInt(60);
                }
            }
            if (move) {
                lookControl().setLookAt(target, 30, 30);
                navigation().moveTo(target, 1.2F);
            }
        }

        private void fight(EntityLivingBase target) {
            MimicState state = mob.getMimicState();
            if (state == MimicState.PUFFERFISH && mob.boundingBox.addCoord(2, 1.3, 2)
                .intersectsWith(target.boundingBox)) {
                target.attackEntityFrom(DamageSource.causeMobDamage(mob), 4);
                target.addPotionEffect(new PotionEffect(Potion.poison.id, 400, 2));
            }
            if (state == MimicState.GUARDIAN) {
                if (mob.boundingBox.addCoord(1, 1, 1)
                    .intersectsWith(target.boundingBox)) target.attackEntityFrom(DamageSource.causeMobDamage(mob), 1);
                mob.setLaserTarget(target.getEntityId());
            }
            if (state == MimicState.CREEPER) {
                mob.worldObj.newExplosion(mob, mob.posX, mob.posY, mob.posZ, 1 + random().nextFloat(), false, false);
                executionCooldown = 300;
            }
        }
    }

    /**
     * Alex's Mobs' mimic octopus {@code AIFlee}: wild, it flees players and its predators within ten blocks,
     * camouflaged, until twenty blocks off.
     */
    private static final class FleeGoal extends ModernGoal<EntityMimicOctopus> {

        private Entity threat;
        private Vec3 fleeTarget;
        private int cooldown;

        FleeGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.ridingEntity != null || mob.riddenByEntity != null || mob.isTamed()) return false;
            boolean due = (mob.worldObj.getTotalWorldTime() + mob.getEntityId()) % 10 == 0;
            if (!due && (mob.getAge() >= 100 || random().nextInt(8) != 0)) return false;
            threat = nearest(mob, 10, EntityMimicOctopus::fears);
            return threat != null;
        }

        @Override
        public boolean canContinueToUse() {
            return threat != null && !mob.isTamed() && mob.getDistanceToEntity(threat) < 20;
        }

        @Override
        public void stop() {
            fleeTarget = null;
            threat = null;
            mob.setMimicState(MimicState.OVERLAY);
            mob.setMimickedBlock(-1);
        }

        @Override
        public void tick() {
            if (cooldown > 0) cooldown--;
            if (!mob.isActiveCamo()) mob.mimicEnvironment();
            if (fleeTarget != null) {
                navigation().moveTo(fleeTarget.xCoord, fleeTarget.yCoord, fleeTarget.zCoord, 1.2F);
                if (cooldown == 0 && mob.blocked(fleeTarget)) {
                    cooldown = 30;
                    fleeTarget = null;
                }
            }
            if (threat == null) return;
            if (fleeTarget == null || mob.getDistanceSq(fleeTarget.xCoord, fleeTarget.yCoord, fleeTarget.zCoord) < 6) {
                Vec3 away = RandomPos.away(mob, navProfile(), 16, 7, RandomPos.Where.ANY, threat.posX, threat.posZ);
                if (away != null) fleeTarget = away;
            }
            if (mob.getDistanceToEntity(threat) > 20) stop();
        }
    }

    /** The nearest entity within {@code range} matching, or null. */
    private static Entity nearest(EntityMimicOctopus mob, double range, java.util.function.Predicate<Entity> test) {
        Entity nearest = null;
        double best = Double.MAX_VALUE;
        for (Object o : mob.worldObj.getEntitiesWithinAABBExcludingEntity(
            mob,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(
                mob.posX - range,
                mob.posY + .5 - range,
                mob.posZ - range,
                mob.posX + range,
                mob.posY + .5 + range,
                mob.posZ + range))) {
            Entity entity = (Entity) o;
            if (!test.test(entity)) continue;
            double d = mob.getDistanceSqToEntity(entity);
            if (d < best) {
                best = d;
                nearest = entity;
            }
        }
        return nearest;
    }

    /**
     * Alex's Mobs' mimic octopus {@code AIMimicNearbyMobs}: now and then it swims up to a creeper within ten blocks and
     * copies it for a minute.
     */
    private static final class MimicNearbyMobsGoal extends ModernGoal<EntityMimicOctopus> {

        private Entity model;

        MimicNearbyMobsGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.ridingEntity != null || mob.riddenByEntity != null
                || mob.getMimicState() != MimicState.OVERLAY
                || mob.mimicCooldown > 0) return false;
            boolean due = (mob.worldObj.getTotalWorldTime() + mob.getEntityId()) % 10 == 0;
            if (!due && (mob.getAge() >= 100 || random().nextInt(30) != 0)) return false;
            model = nearest(mob, 10, e -> e.isEntityAlive() && e instanceof EntityCreeper);
            return model != null;
        }

        @Override
        public boolean canContinueToUse() {
            return model != null && mob.getDistanceToEntity(model) < 10 && mob.getMimicState() == MimicState.OVERLAY;
        }

        @Override
        public void stop() {
            navigation().stop();
            model = null;
        }

        @Override
        public void tick() {
            if (model == null) return;
            navigation().moveTo(model, 1.2F);
            if (mob.getDistanceToEntity(model) < 5 && mob.canEntityBeSeen(model)) {
                mob.stopMimicCooldown = 1200;
                mob.camoCooldown = 1240;
                mob.mimicCooldown = 40;
                mob.setMimicState(MimicState.CREEPER);
                stop();
            }
        }
    }

    /**
     * Alex's Mobs' mimic octopus {@code AISwim}: it swims about now and then, mostly settling on the sea floor rather
     * than rising to the surface.
     */
    private static final class SwimGoal extends SemiAquaticAIRandomSwimming<EntityMimicOctopus> {

        SwimGoal(String path) {
            super(path, NAV, 1.0D, 35);
        }

        @Override
        protected Vec3 getPosition() {
            if (random().nextFloat() < .3F) {
                int x = MathHelper.floor_double(mob.posX), y = MathHelper.floor_double(mob.posY),
                    z = MathHelper.floor_double(mob.posZ);
                if (random().nextInt(5) == 0) {
                    while (y < 255 && mob.worldObj.getBlock(x, y + 1, z)
                        .getMaterial() == Material.water) y++;
                    if (mob.worldObj.getBlock(x, y, z)
                        .getMaterial() == Material.water) return Vec3.createVectorHelper(x + .5, y, z + .5);
                } else {
                    while (y > 1 && mob.worldObj.getBlock(x, y, z)
                        .getMaterial()
                        .isLiquid()) y--;
                    if (mob.worldObj.getBlock(x, y, z)
                        .isOpaqueCube()) return Vec3.createVectorHelper(x + .5, y + 1, z + .5);
                }
            }
            Vec3 spot = RandomPos.find(mob, navProfile(), 7, 3, RandomPos.Where.WATER);
            return spot != null ? spot : RandomPos.find(mob, navProfile(), 7, 3, RandomPos.Where.ANY);
        }
    }
}

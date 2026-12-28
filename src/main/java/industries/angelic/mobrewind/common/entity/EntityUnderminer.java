/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' underminer: the ghost of a miner haunting old mineshafts. It drifts through walls, fades from sight
 * when a player comes near, and mimes mining at the stone that hides an ore, showing where to dig. Hand it an ore
 * and it looks for more of that one. It fights only when hurt.
 */
public final class EntityUnderminer extends EntityCreature {

    /** Alex's Mobs' ground navigator; it floats along the path its ethereal move control flies it on. */
    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' underminer goals. */
    public static final Behavior<EntityUnderminer> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityUnderminer>targetSelector()
                    .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, true))
                    .build(),
                ModernGoals.<EntityUnderminer>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(0, "hide", HideGoal::new)
                    .add(1, "melee", p -> new MeleeAttackGoal<>(p, NAV, 1.2D, true))
                    .add(2, "mine", MineGoal::new)
                    // Alex's Mobs walks the halls of the mineshaft it haunts; 1.7.10's mineshafts aren't
                    // structures it can look up, so it strolls about slowly instead.
                    .add(3, "stroll", p -> new RandomStrollGoal<>(p, NAV, .5D, 60))
                    .add(4, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 8.0F))
                    .add(4, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls()))
        // Alex's Mobs' EtherealMoveController: half a flight controller's push, rising and sinking to where it goes.
        .motor(
            FlightMotor.of(
                FlightMotor.Profile.thrust(.5F)
                    .withYSupport()
                    .facingTarget(false)
                    .facingCourse()))
        .build();

    private static final int FLAGS = 20, VARIANT = 21, MINING_X = 22, MINING_Y = 23, MINING_Z = 24,
        MINING_PROGRESS = 25;
    private static final int FLAG_DWARF = 1, FLAG_HIDING = 2, FLAG_MINING = 4, FLAG_HAS_MINING_POS = 8;
    private static final Map<Block, Map<Integer, Boolean>> ORES = new HashMap<>();

    public float hidingProgress, prevHidingProgress;
    private int mineCooldown = 100, resetStackTime;
    private ItemStack lastGivenStack;
    private boolean mineAIFlag;
    private int lastStepX, lastStepY = Integer.MIN_VALUE, lastStepZ;

    public EntityUnderminer(World world) {
        super(world);
        setSize(.8F, 1.8F);
        equipmentDropChances[0] = .5F;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) FLAG_DWARF);
        dataWatcher.addObject(VARIANT, 0);
        dataWatcher.addObject(MINING_X, 0);
        dataWatcher.addObject(MINING_Y, 0);
        dataWatcher.addObject(MINING_Z, 0);
        dataWatcher.addObject(MINING_PROGRESS, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(64);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(3);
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

    /** Alex's Mobs' extra spooky one, named after Herobrine, is always the plain miner in the second coat. */
    public boolean isExtraSpooky() {
        return hasCustomNameTag() && getCustomNameTag().toLowerCase()
            .contains("herobrine");
    }

    public boolean isDwarf() {
        return flag(FLAG_DWARF) && !isExtraSpooky();
    }

    public void setDwarf(boolean dwarf) {
        flag(FLAG_DWARF, dwarf);
    }

    public int getVariant() {
        return isExtraSpooky() ? 1 : dataWatcher.getWatchableObjectInt(VARIANT);
    }

    public void setVariant(int variant) {
        dataWatcher.updateObject(VARIANT, MathHelper.clamp_int(variant, 0, 1));
    }

    public boolean isHiding() {
        return flag(FLAG_HIDING);
    }

    void setHiding(boolean hiding) {
        flag(FLAG_HIDING, hiding);
    }

    public boolean isFullyHidden() {
        return isHiding() && hidingProgress >= 10;
    }

    public boolean isVisuallyMining() {
        return flag(FLAG_MINING);
    }

    /** The block it mimes mining at, or null. */
    public ChunkCoordinates getMiningPos() {
        return flag(FLAG_HAS_MINING_POS)
            ? new ChunkCoordinates(
                dataWatcher.getWatchableObjectInt(MINING_X),
                dataWatcher.getWatchableObjectInt(MINING_Y),
                dataWatcher.getWatchableObjectInt(MINING_Z))
            : null;
    }

    void setMiningPos(ChunkCoordinates pos) {
        if (pos != null) {
            dataWatcher.updateObject(MINING_X, pos.posX);
            dataWatcher.updateObject(MINING_Y, pos.posY);
            dataWatcher.updateObject(MINING_Z, pos.posZ);
        }
        flag(FLAG_HAS_MINING_POS, pos != null);
    }

    public float getMiningProgress() {
        return dataWatcher.getWatchableObjectFloat(MINING_PROGRESS);
    }

    void setMiningProgress(float progress) {
        // Its cracks have ten stages: only a new one is sent.
        dataWatcher.updateObject(MINING_PROGRESS, Math.round(progress * 9) / 9F);
    }

    private boolean hasPick() {
        ItemStack held = getHeldItem();
        return held != null && held.getItem() == ModItems.GHOSTLY_PICKAXE;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        data = super.onSpawnWithEgg(data);
        setCurrentItemOrArmor(0, new ItemStack(ModItems.GHOSTLY_PICKAXE));
        if (rand.nextFloat() < .3F) {
            setVariant(rand.nextInt(2));
            setDwarf(false);
        } else setDwarf(true);
        return data;
    }

    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        return forSpawnCount ? type == EnumCreatureType.ambient : super.isCreatureType(type, false);
    }

    /**
     * Alex's Mobs spawns it in mineshafts, underground, in the dark and half as often as it might; here a rail,
     * fence or cobweb close by stands for the mineshaft, and one underminer haunts a stretch of it at a time.
     */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        if (rand.nextBoolean() || worldObj.getBlockLightValue(x, y, z) > rand.nextInt(3)
            || !SpawnTerrain.covered(worldObj, x, y, z, 1)) return false;
        if (MobConfig.underminerSpawnRolls > 1 && rand.nextInt(MobConfig.underminerSpawnRolls) != 0) return false;
        if (!worldObj.getEntitiesWithinAABB(EntityUnderminer.class, boundingBox.expand(32, 16, 32))
            .isEmpty()) return false;
        boolean shaft = false;
        for (int dx = -3; dx <= 3 && !shaft; dx++)
            for (int dy = -2; dy <= 2 && !shaft; dy++) for (int dz = -3; dz <= 3 && !shaft; dz++) {
                Block block = worldObj.getBlock(x + dx, y + dy, z + dz);
                shaft = block == Blocks.rail || block == Blocks.fence || block == Blocks.web;
            }
        return shaft && worldObj.getCollidingBoundingBoxes(this, boundingBox)
            .isEmpty();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    @Override
    protected boolean canDespawn() {
        return !hasCustomNameTag() && lastGivenStack == null;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.underminer.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.underminer.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.UNDERMINER_SPAWN_EGG);
    }

    /** It floats through walls, so they never smother it; nor can anyone hit it once it has faded away. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.inWall || isFullyHidden() && source != DamageSource.outOfWorld) return false;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isFullyHidden() && super.canBeCollidedWith();
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    public float getBrightness(float partial) {
        return 1;
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public int getBrightnessForRender(float partial) {
        return 15 << 20 | 15 << 4;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        swingItem();
        return target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
    }

    @Override
    public void onUpdate() {
        // Alex's Mobs' noPhysics for the tick: it drifts through blocks.
        noClip = true;
        super.onUpdate();
        noClip = false;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevHidingProgress = hidingProgress;
        hidingProgress = MathHelper.clamp_float(hidingProgress + (isHiding() ? 1 : -1), 0, 10);
        renderYawOffset = rotationYaw;
        if (isVisuallyMining()) swingItem();
        if (worldObj.isRemote) return;
        double speed = Math.sqrt(motionX * motionX + motionZ * motionZ),
            floor = MathHelper.clamp_double(distanceToFloor(), -1, 1);
        if (Math.abs(floor) > .01 && speed < .05 && !inWall()) motionY -= floor * .1;
        int bx = MathHelper.floor_double(posX), by = MathHelper.floor_double(posY), bz = MathHelper.floor_double(posZ);
        int sx = bx - lastStepX, sy = by - lastStepY, sz = bz - lastStepZ;
        if (lastStepY == Integer.MIN_VALUE || sx * sx + sy * sy + sz * sz > 2.5 && Math.abs(floor) < .5) {
            if (lastStepY != Integer.MIN_VALUE) {
                playSound("mobrewind:entity.underminer.step", 1, .75F + rand.nextFloat() * .25F);
                if (rand.nextFloat() < .015F && !worldObj.canBlockSeeTheSky(bx, by, bz))
                    playSound("ambient.cave.cave", 3, .75F + rand.nextFloat() * .25F);
            }
            lastStepX = bx;
            lastStepY = by;
            lastStepZ = bz;
        }
        EntityLivingBase target = getAttackTarget();
        setHiding(
            nearbySurvivalPlayer() != null && lastGivenStack == null && (target == null || !target.isEntityAlive()));
        if (mineCooldown > 0) mineCooldown--;
        if (resetStackTime > 0 && --resetStackTime == 0) lastGivenStack = null;
        pickUpOres();
    }

    /** The nearest player in survival within Alex's Mobs' 8-block fading distance. */
    EntityPlayer nearbySurvivalPlayer() {
        EntityPlayer nearest = null;
        double best = MobConfig.underminerDisappearDistance * MobConfig.underminerDisappearDistance;
        for (Object o : worldObj.playerEntities) {
            EntityPlayer player = (EntityPlayer) o;
            double distance = player.getDistanceSqToEntity(this);
            if (!player.capabilities.isCreativeMode && player.isEntityAlive() && distance < best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    /** How far its feet float above the floor below its head, negative inside the floor. */
    private double distanceToFloor() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ),
            y = MathHelper.floor_double(boundingBox.maxY);
        while (y > 0 && !worldObj.isSideSolid(x, y, z, net.minecraftforge.common.util.ForgeDirection.UP)) y--;
        return boundingBox.minY - (y + 1);
    }

    private boolean inWall() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY + getEyeHeight()),
            z = MathHelper.floor_double(posZ);
        return worldObj.getBlock(x, y, z)
            .isNormalCube();
    }

    /** It takes the ores players throw to it, then hunts for more of that ore for a few minutes. */
    private void pickUpOres() {
        for (Object o : worldObj.getEntitiesWithinAABB(EntityItem.class, boundingBox.expand(1, 0, 1))) {
            EntityItem item = (EntityItem) o;
            ItemStack stack = item.getEntityItem();
            if (item.isDead || item.delayBeforeCanPickup > 0 || !isOre(stack)) continue;
            onItemPickup(item, stack.stackSize);
            item.setDead();
            mineAIFlag = lastGivenStack == null || !lastGivenStack.isItemEqual(stack);
            lastGivenStack = stack.copy();
            resetStackTime = 2000 + rand.nextInt(1200);
            mineCooldown = 0;
            return;
        }
    }

    /** Forge's ore dictionary ores, Alex's Mobs' {@code forge:ores}. */
    public static boolean isOre(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return false;
        for (int id : OreDictionary.getOreIDs(stack)) if (OreDictionary.getOreName(id)
            .startsWith("ore")) return true;
        return false;
    }

    private boolean isOreBlock(Block block, int meta) {
        Item item = Item.getItemFromBlock(block);
        if (item == null) return false;
        if (lastGivenStack != null)
            return lastGivenStack.getItem() == item && lastGivenStack.getItemDamage() == block.damageDropped(meta);
        return ORES.computeIfAbsent(block, b -> new HashMap<>())
            .computeIfAbsent(meta, m -> isOre(new ItemStack(item, 1, block.damageDropped(m))));
    }

    /**
     * Alex's Mobs' search: up to eight ores within 16 blocks out and 8 up or down, each hidden behind a block it can
     * see, at most two blocks off the ore; returns the nearest of those hiding blocks.
     */
    private ChunkCoordinates nearestObscuredOre() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        if (!worldObj.checkChunksExist(x - 16, 0, z - 16, x + 16, 255, z + 16)) return null;
        ChunkCoordinates nearest = null;
        double best = Double.MAX_VALUE;
        int found = 0;
        for (int i = 0; i <= 8 && i >= -8 && found < 8; i = (i <= 0 ? 1 : 0) - i)
            for (int j = 0; j <= 16 && j >= -16 && found < 8; j = (j <= 0 ? 1 : 0) - j)
                for (int k = 0; k <= 16 && k >= -16 && found < 8; k = (k <= 0 ? 1 : 0) - k) {
                    int ox = x + j, oy = y + i, oz = z + k;
                    if (!isOreBlock(worldObj.getBlock(ox, oy, oz), worldObj.getBlockMetadata(ox, oy, oz))) continue;
                    ChunkCoordinates hiding = obscuringBlockOf(ox, oy, oz);
                    if (hiding == null) continue;
                    found++;
                    double distance = getDistanceSq(hiding.posX + .5, hiding.posY + .5, hiding.posZ + .5);
                    if (distance < best) {
                        best = distance;
                        nearest = hiding;
                    }
                }
        return nearest;
    }

    private ChunkCoordinates obscuringBlockOf(int x, int y, int z) {
        Vec3 eyes = Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ);
        MovingObjectPosition hit = worldObj
            .func_147447_a(eyes, Vec3.createVectorHelper(x + .5, y + .5, z + .5), false, true, false);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
            || hit.blockX == x && hit.blockY == y && hit.blockZ == z) return null;
        int dx = hit.blockX - x, dy = hit.blockY - y, dz = hit.blockZ - z;
        return dx * dx + dy * dy + dz * dz > 4 ? null : new ChunkCoordinates(hit.blockX, hit.blockY, hit.blockZ);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        // Alex's Mobs' travel: no gravity, 0.9 drag across and 0.6 up and down.
        moveFlying(strafe, forward, getAIMoveSpeed());
        moveEntity(motionX, motionY, motionZ);
        motionX *= .9;
        motionY *= .6;
        motionZ *= .9;
        MobLocomotion.updateHorizontalGait(this);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Dwarf", isDwarf());
        tag.setBoolean("Hiding", isHiding());
        tag.setInteger("Variant", getVariant());
        tag.setInteger("ResetItemTime", resetStackTime);
        tag.setInteger("MineCooldown", mineCooldown);
        if (lastGivenStack != null) tag.setTag("MineStack", lastGivenStack.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setDwarf(tag.getBoolean("Dwarf"));
        setHiding(tag.getBoolean("Hiding"));
        setVariant(tag.getInteger("Variant"));
        resetStackTime = tag.getInteger("ResetItemTime");
        mineCooldown = tag.getInteger("MineCooldown");
        lastGivenStack = tag.hasKey("MineStack") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("MineStack"))
            : null;
    }

    /** It watches the nearest player in survival as it fades from their sight. */
    private static final class HideGoal extends ModernGoal<EntityUnderminer> {

        HideGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mob.isHiding();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            EntityPlayer player = mob.nearbySurvivalPlayer();
            if (player != null) lookControl().setLookAt(player, 360, 360);
        }
    }

    /**
     * Alex's Mobs' {@code MineGoal}: now and then, picks in hand, it floats to the stone hiding the nearest ore and
     * mimes mining it for ten seconds; it stops when a player mines that stone, or when it is handed another ore.
     */
    private static final class MineGoal extends ModernGoal<EntityUnderminer> {

        private ChunkCoordinates target;
        private Block startBlock;
        private int startMeta, mineTime;

        MineGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.LOOK, Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.mineCooldown != 0 || !mob.hasPick() || mob.isHiding() || mob.inWall() || random().nextInt(30) != 0)
                return false;
            mob.mineAIFlag = false;
            target = mob.nearestObscuredOre();
            if (target == null) mob.mineCooldown = mob.resetStackTime > 0 ? 40 : 100;
            return target != null;
        }

        private boolean unchanged() {
            return mob.worldObj.getBlock(target.posX, target.posY, target.posZ) == startBlock
                && mob.worldObj.getBlockMetadata(target.posX, target.posY, target.posZ) == startMeta;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && startBlock != null
                && mob.hasPick()
                && !mob.isHiding()
                && !mob.mineAIFlag
                && unchanged()
                && mineTime < 200;
        }

        @Override
        public void start() {
            startBlock = mob.worldObj.getBlock(target.posX, target.posY, target.posZ);
            startMeta = mob.worldObj.getBlockMetadata(target.posX, target.posY, target.posZ);
        }

        @Override
        public void stop() {
            target = null;
            startBlock = null;
            mineTime = 0;
            mob.flag(FLAG_MINING, false);
            mob.setMiningPos(null);
            mob.setMiningProgress(0);
            mob.mineCooldown = mob.resetStackTime > 0 ? 40 : 200 + random().nextInt(200);
        }

        @Override
        public void tick() {
            if (target == null || startBlock == null) return;
            mineTime++;
            double cx = target.posX + .5, cy = target.posY + .5, cz = target.posZ + .5;
            if (mob.getDistanceSq(cx, cy, cz) < 6.5) {
                navigation().stop();
                mob.setMiningPos(target);
                mob.setMiningProgress((1 + (float) Math.cos(mineTime * .1F + Math.PI)) * .5F);
                double dx = cx - mob.posX, dy = cy - mob.posY, dz = cz - mob.posZ;
                float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
                moveControl().face(yaw, 0);
                lookControl().setLookAt(cx, cy, cz);
                mob.flag(FLAG_MINING, true);
                if (mineTime % 10 == 0) mob.playSound(
                    startBlock.stepSound.getBreakSound(),
                    startBlock.stepSound.getVolume() * .5F,
                    startBlock.stepSound.getPitch() * .8F);
            } else {
                mob.flag(FLAG_MINING, false);
                mob.setMiningPos(null);
                navigation().moveTo(cx, cy, cz, 1.0D);
            }
        }
    }
}

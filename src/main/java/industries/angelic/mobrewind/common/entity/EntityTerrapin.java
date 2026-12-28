/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.EggLayer;
import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFindWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeaveWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.LayEggGoal;
import industries.angelic.behavioral.compat.alexsmobs.goal.MateGoal;
import industries.angelic.behavioral.compat.alexsmobs.goal.SemiAquaticAIRandomSwimming;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreathAirGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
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
import industries.angelic.mobrewind.common.block.BlockReptileEgg;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.block.TileEntityTerrapinEgg;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' terrapin: a small river turtle in six species and endless patterns. Jump on one on land and it pulls
 * into its shell; jump on it again and it spins off like a kicked shell, bouncing off walls and bowling over what it
 * hits. Fed lily pads a pair mates and the female lays a clutch of eggs on the shore, whose young take after both.
 * Named
 * Koopa, it is one.
 * <p>
 * 1.7.10 has no seagrass: lily pads, or Et Futurum's seagrass, breed it. Its own launcher is spared the spinning
 * shell.
 */
public final class EntityTerrapin extends EntityAnimal implements SemiAquatic, Bucketable, EggLayer, ModernGait {

    /** Alex's Mobs' ground navigator on land, its semi-aquatic one in water. */
    private static final NavProfile NAV = NavProfile.of(Either.of(Ground.walker(), Free.swimmer()));

    /** Alex's Mobs' terrapin goals; its spin, done in its tick there, is a goal so the motor drives it. */
    public static final Behavior<EntityTerrapin> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityTerrapin>goalSelector()
                .add(0, "spin", SpinGoal::new)
                .add(0, "breathAir", p -> new BreathAirGoal<>(p, NAV))
                .add(1, "mate", p -> new MateGoal<EntityTerrapin>(p, NAV, 1.0D) {

                    @Override
                    protected void breed() {
                        if (partner instanceof EntityTerrapin)
                            mob.partnerData = new TileEntityTerrapinEgg.ParentData((EntityTerrapin) partner);
                        super.breed();
                    }
                })
                .add(1, "layEgg", p -> new LayEggGoal<>(p, NAV, 1.0D))
                .add(2, "tempt", p -> new TemptGoal<>(p, NAV, 1.1D, EntityTerrapin::breedable, false))
                .add(3, "findWater", p -> new AnimalAIFindWater<>(p, NAV))
                .add(3, "leaveWater", p -> new AnimalAILeaveWater<>(p, NAV))
                .add(4, "swim", p -> new SemiAquaticAIRandomSwimming<>(p, NAV, 1.0D, 30))
                .add(6, "panic", p -> new PanicGoal<>(p, NAV, 1.1D))
                .add(7, "stroll", p -> new RandomStrollGoal<>(p, NAV, 1.0D, 60))
                .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .add(8, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .build(),
            ModernGoals.controls(mob -> mob.hasRetreated() && !mob.isSpinning())))
        .walk(WalkProfile.NATURAL)
        // AnimalSwimMoveControllerSink(this, 2.5F, 1.15F) in water, MoveControl on land.
        .motor(
            SwitchMotor.steering(EntityTerrapin::isInWater, DolphinMotor.of(DolphinMotor.Profile.sinking(2.5F, 1.15F))))
        .build();

    private static final int TURTLE_TYPE = 20, SHELL_TYPE = 21, SKIN_TYPE = 22, TURTLE_COLOR = 23, SHELL_COLOR = 24,
        SKIN_COLOR = 25, FLAGS = 26;
    private static final int FLAG_RETREATED = 1, FLAG_SPINNING = 2, FLAG_EGG = 4, FLAG_FROM_BUCKET = 8;

    public float clientSpin, prevSwimProgress, swimProgress, prevRetreatProgress, retreatProgress, prevSpinProgress,
        spinProgress;
    public int spinCounter;
    private int maxRollTime = 50, swimTimer = -1000, hideInShellTimer, changeSpinAngleCooldown;
    private float spinYaw;
    private double spinX, spinZ;
    private EntityLivingBase lastLauncher;
    TileEntityTerrapinEgg.ParentData partnerData;

    public EntityTerrapin(World world) {
        super(world);
        setSize(.75F, .45F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(TURTLE_TYPE, 0);
        dataWatcher.addObject(SHELL_TYPE, 0);
        dataWatcher.addObject(SKIN_TYPE, 0);
        dataWatcher.addObject(TURTLE_COLOR, 0);
        dataWatcher.addObject(SHELL_COLOR, 0);
        dataWatcher.addObject(SKIN_COLOR, 0);
        dataWatcher.addObject(FLAGS, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.1F);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    /** Alex's Mobs' armor 10, which 1.7.10 mobs lack: it takes damage as if wearing it. */
    @Override
    public int getTotalArmorValue() {
        return 10;
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean on) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (on ? flags | bit : flags & ~bit));
    }

    public TerrapinTypes getTurtleType() {
        return TerrapinTypes.of(dataWatcher.getWatchableObjectInt(TURTLE_TYPE));
    }

    public void setTurtleType(TerrapinTypes type) {
        dataWatcher.updateObject(TURTLE_TYPE, type.ordinal());
    }

    public int getShellType() {
        return dataWatcher.getWatchableObjectInt(SHELL_TYPE);
    }

    public void setShellType(int type) {
        dataWatcher.updateObject(SHELL_TYPE, type);
    }

    public int getSkinType() {
        return dataWatcher.getWatchableObjectInt(SKIN_TYPE);
    }

    public void setSkinType(int type) {
        dataWatcher.updateObject(SKIN_TYPE, type);
    }

    public int getTurtleColor() {
        return dataWatcher.getWatchableObjectInt(TURTLE_COLOR);
    }

    public void setTurtleColor(int color) {
        dataWatcher.updateObject(TURTLE_COLOR, color);
    }

    public int getShellColor() {
        return dataWatcher.getWatchableObjectInt(SHELL_COLOR);
    }

    public void setShellColor(int color) {
        dataWatcher.updateObject(SHELL_COLOR, color);
    }

    public int getSkinColor() {
        return dataWatcher.getWatchableObjectInt(SKIN_COLOR);
    }

    public void setSkinColor(int color) {
        dataWatcher.updateObject(SKIN_COLOR, color);
    }

    public boolean hasRetreated() {
        return flag(FLAG_RETREATED);
    }

    public boolean isSpinning() {
        return flag(FLAG_SPINNING);
    }

    @Override
    public boolean hasEgg() {
        return flag(FLAG_EGG);
    }

    @Override
    public void setHasEgg(boolean egg) {
        flag(FLAG_EGG, egg);
    }

    public boolean isFromBucket() {
        return flag(FLAG_FROM_BUCKET);
    }

    /** Named Koopa, it is one. */
    public boolean isKoopa() {
        return getCustomNameTag().replaceAll("(?i)§[0-9a-fk-or]", "")
            .toLowerCase()
            .contains("koopa");
    }

    /** A wild terrapin's looks: a species by how common it is, patterns and colours at random. */
    public void randomizeLooks() {
        setTurtleType(TerrapinTypes.random(rand));
        setShellType(rand.nextInt(7));
        setSkinType(rand.nextInt(4));
        setTurtleColor(TerrapinTypes.randomColor(rand));
        setShellColor(TerrapinTypes.randomColor(rand));
        setSkinColor(TerrapinTypes.randomColor(rand));
    }

    /** Alex's Mobs' {@code terrapin_breedables}: seagrass, here lily pads or Et Futurum's seagrass. */
    static boolean breedable(ItemStack stack) {
        return stack != null && (stack.getItem() == Item.getItemFromBlock(Blocks.waterlily)
            || "etfuturum:seagrass".equals(Item.itemRegistry.getNameForObject(stack.getItem())));
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return breedable(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityTerrapin child = new EntityTerrapin(worldObj);
        child.randomizeLooks();
        return child;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setAir(4800);
        randomizeLooks();
        return super.onSpawnWithEgg(data);
    }

    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        return forSpawnCount ? type == EnumCreatureType.waterCreature : super.isCreatureType(type, false);
    }

    /** In water. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.terrapinSpawnRolls <= 1 || rand.nextInt(MobConfig.terrapinSpawnRolls) == 0)
            && worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water
            && worldObj.checkNoEntityCollision(boundingBox);
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 2;
    }

    @Override
    protected boolean canDespawn() {
        return !isFromBucket() && !hasCustomNameTag();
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
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.terrapin.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        if (!isSpinning()) super.func_145780_a(x, y, z, block);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.TERRAPIN_SPAWN_EGG);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (breedable(player.getHeldItem())) func_110163_bv();
        if (Bucketable.pickUp(this, player)) return true;
        return super.interact(player);
    }

    @Override
    public ItemStack saveToBucket() {
        ItemStack bucket = new ItemStack(ModItems.TERRAPIN_BUCKET);
        NBTTagCompound data = new NBTTagCompound(), tag = new NBTTagCompound();
        writeEntityToNBT(data);
        tag.setTag("TerrapinData", data);
        bucket.setTagCompound(tag);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
        return bucket;
    }

    @Override
    public void loadFromBucket(ItemStack bucket) {
        if (bucket.hasTagCompound() && bucket.getTagCompound()
            .hasKey("TerrapinData"))
            readEntityFromNBT(
                bucket.getTagCompound()
                    .getCompoundTag("TerrapinData"));
        else randomizeLooks();
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        flag(FLAG_FROM_BUCKET, true);
    }

    @Override
    public boolean isEggHabitat(World world, int x, int y, int z) {
        return world.getBlock(x, y, z) == Blocks.sand || BlockReptileEgg.isProperHabitat(world, x, y, z);
    }

    /** Alex's Mobs lays three terrapin eggs at once, remembering both parents. */
    @Override
    public boolean layEgg(World world, int x, int y, int z) {
        if (!world.isAirBlock(x, y + 1, z)) return false;
        world.playSoundEffect(x + .5, y + 1, z + .5, "dig.stone", .3F, .9F + rand.nextFloat() * .2F);
        if (!world.setBlock(x, y + 1, z, ModBlocks.TERRAPIN_EGG, BlockReptileEgg.metadata(0, 3), 3)) return false;
        TileEntity tile = world.getTileEntity(x, y + 1, z);
        if (tile instanceof TileEntityTerrapinEgg) {
            TileEntityTerrapinEgg egg = (TileEntityTerrapinEgg) tile;
            egg.parent1 = new TileEntityTerrapinEgg.ParentData(this);
            egg.parent2 = partnerData == null ? egg.parent1 : partnerData;
            egg.markDirty();
        }
        partnerData = null;
        func_146082_f(null);
        return true;
    }

    /** On land it pushes what it bumps with its own motion, as a sliding shell does. */
    @Override
    public void applyEntityCollision(Entity entity) {
        if (!isInWater() && !(entity instanceof EntityTerrapin)) {
            entity.motionX += motionX;
            entity.motionZ += motionZ;
        } else super.applyEntityCollision(entity);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevSwimProgress = swimProgress;
        prevRetreatProgress = retreatProgress;
        prevSpinProgress = spinProgress;
        swimProgress = MathHelper.clamp_float(swimProgress + (isInWater() ? 1 : -1), 0, 5);
        spinProgress = MathHelper.clamp_float(spinProgress + (isSpinning() ? 1 : -1), 0, 5);
        retreatProgress = MathHelper.clamp_float(retreatProgress + (hasRetreated() ? 1 : -1), 0, 5);
        if (isSpinning()) spinCounter++;
        else if (worldObj.isRemote) spinCounter = 0;
        if (worldObj.isRemote) return;
        if (isSpinning()) {
            if (spinCounter > 5 && isEntityAlive() && !isChild()) bowlOver();
            if (!isEntityAlive()) flag(FLAG_SPINNING, false);
        }
        if (isInWater()) swimTimer = Math.max(0, swimTimer + 1);
        else {
            swimTimer = Math.min(0, swimTimer - 1);
            for (Object o : worldObj.getEntitiesWithinAABB(EntityPlayer.class, boundingBox.expand(0, .15, 0))) {
                EntityPlayer player = (EntityPlayer) o;
                if (player.onGround || player.boundingBox.minY <= posY + getEyeHeight()) continue;
                if (!hasRetreated()) hideInShellTimer += 40 + rand.nextInt(40);
                else if (!isSpinning()) {
                    lastLauncher = player;
                    int spin = 100 + rand.nextInt(100);
                    hideInShellTimer = spin;
                    spinYaw = player.rotationYawHead;
                    maxRollTime = spin;
                    spinCounter = 0;
                    flag(FLAG_SPINNING, true);
                }
            }
        }
        stepHeight = swimProgress > 0 ? 1 : .6F;
        if (hideInShellTimer > 0) hideInShellTimer--;
        flag(FLAG_RETREATED, isSpinning() || hideInShellTimer > 0);
    }

    /** What the spinning shell hits takes four to eight damage. */
    private void bowlOver() {
        for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(.3, .3, .3))) {
            EntityLivingBase hit = (EntityLivingBase) o;
            if (hit == this || hit == lastLauncher || hit instanceof EntityTerrapin) continue;
            hit.attackEntityFrom(
                DamageSource.causeMobDamage(lastLauncher == null ? this : lastLauncher),
                4 + rand.nextFloat() * 4);
        }
    }

    private void setSpinHeading(float yaw) {
        double radians = Math.toRadians(yaw), speed = isChild() ? .3 : .5;
        spinYaw = yaw;
        spinX = -Math.sin(radians) * speed;
        spinZ = Math.cos(radians) * speed;
    }

    /** Pulled in, it stays put; in water it swims with drag, sinking a little. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (MobLocomotion.trackSwimming(this)) return;
        if (isSpinning() || hasRetreated()) {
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
        motionY -= .005;
        MobLocomotion.updateSwimGait(this);
    }

    /** Its legs follow how far it went across, any shuffle showing unless it spins. */
    @Override
    public float gaitTarget(double dx, double dy, double dz) {
        return (float) Math.hypot(dx, dz) * (isSpinning() ? 4 : 32);
    }

    @Override
    public boolean shouldEnterWater() {
        return getAttackTarget() == null && !shouldLeaveWater() && swimTimer <= -1000;
    }

    @Override
    public boolean shouldLeaveWater() {
        return swimTimer > 600 || hasEgg();
    }

    @Override
    public boolean shouldStopMoving() {
        return isSpinning() || hasRetreated();
    }

    @Override
    public int getWaterSearchRange() {
        return 10;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("TurtleType", getTurtleType().ordinal());
        tag.setInteger("ShellType", getShellType());
        tag.setInteger("SkinType", getSkinType());
        tag.setInteger("TurtleColor", getTurtleColor());
        tag.setInteger("ShellColor", getShellColor());
        tag.setInteger("SkinColor", getSkinColor());
        tag.setBoolean("HasEgg", hasEgg());
        tag.setBoolean("Bucketed", isFromBucket());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setTurtleType(TerrapinTypes.of(tag.getInteger("TurtleType")));
        setShellType(tag.getInteger("ShellType"));
        setSkinType(tag.getInteger("SkinType"));
        setTurtleColor(tag.getInteger("TurtleColor"));
        setShellColor(tag.getInteger("ShellColor"));
        setSkinColor(tag.getInteger("SkinColor"));
        setHasEgg(tag.getBoolean("HasEgg"));
        flag(FLAG_FROM_BUCKET, tag.getBoolean("Bucketed"));
    }

    /**
     * Alex's Mobs' terrapin spin, from its tick: kicked, it slides off along the kicker's heading half a block a tick,
     * bouncing off what it runs into at a slightly random angle, until its roll runs out or it hits too often.
     */
    private static final class SpinGoal extends ModernGoal<EntityTerrapin> {

        SpinGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return mob.isSpinning();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            mob.setSpinHeading(mob.spinYaw);
        }

        @Override
        public void stop() {
            mob.flag(FLAG_SPINNING, false);
            mob.hideInShellTimer = 10 + random().nextInt(30);
            mob.spinCounter = 0;
        }

        @Override
        public void tick() {
            if (mob.spinCounter > mob.maxRollTime) {
                stop();
                return;
            }
            if (mob.isCollidedHorizontally) {
                if (mob.changeSpinAngleCooldown == 0) {
                    mob.changeSpinAngleCooldown = 10;
                    // Off a wall facing east or west it reflects across the x axis, else across z.
                    boolean xWall = Math.abs(mob.spinX) > Math.abs(mob.spinZ);
                    float yaw = xWall ? -mob.spinYaw : 180 - mob.spinYaw;
                    mob.setSpinHeading(yaw + random().nextInt(40) - 20);
                } else mob.maxRollTime -= 30;
            }
            if (mob.changeSpinAngleCooldown > 0) mob.changeSpinAngleCooldown--;
            moveControl().launch(mob.spinX, mob.motionY, mob.spinZ);
        }
    }
}

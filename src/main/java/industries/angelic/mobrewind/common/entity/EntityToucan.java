/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.RandomPos;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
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
import industries.angelic.mobrewind.common.entity.ai.FlyingAITargetDroppedItems;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' toucan: a jungle bird that hops about the canopy and flies between trees. It takes fruit lying about or
 * given to it and eats it, then plants the matching sapling nearby after circling the spot. A golden apple turns it
 * golden for ten minutes, planting far more often; an enchanted one makes it golden for good, planting forever.
 */
public final class EntityToucan extends EntityAnimal
    implements FlyingAITargetDroppedItems.Flyer, IModernBabyGrowthAnimal {

    /** On foot by path; Alex's Mobs' LandRandomPos settles its random spots on the ground by it. */
    private static final NavProfile WALK = NavProfile.MODERN_WALKER;

    /** On foot by path; in the air straight there, as its navigators go. */
    private static final NavProfile NAV = WALK.whenever(
        EntityToucan::isFlying,
        NavProfile.of(Free.flyer())
            .direct());

    /** Alex's Mobs' toucan goals. */
    public static final Behavior<EntityToucan> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityToucan>goalSelector()
                .add(0, "float", p -> new FloatGoal<>(p, NAV))
                .add(1, "panic", p -> new PanicGoal<>(p, NAV, 1.3D))
                // Alex's Mobs' item target goal, among the goals here so it doesn't steer beside them.
                .add(2, "items", p -> new FlyingAITargetDroppedItems<>(p, NAV, 15, 16, 1.5D))
                .add(2, "plant", PlantGoal::new)
                .add(3, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                .add(4, "tempt", p -> new TemptGoal<EntityToucan>(p, NAV, 1.0D, EntityToucan::fruit, false) {

                    @Override
                    public boolean canUse() {
                        return !mob.aiItemFlag && super.canUse();
                    }
                })
                .add(5, "wander", WanderGoal::new)
                .add(7, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .add(8, "lookAtCreature", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityCreature.class, 6.0F))
                .add(9, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls(mob -> mob.ridingEntity != null)))
        .walk(WalkProfile.NATURAL)
        // FlightMoveController(this, 0.6F, false, true) in the air: facing its way, held up by its speed.
        .motor(
            SwitchMotor.flying(
                EntityToucan::isFlying,
                FlightMotor.Profile.thrust(0.6F)
                    .facingTarget(false)
                    .withYSupport()))
        .build();

    private static final int FLYING = 20, PECK_TICK = 21, VARIANT = 22, GOLDEN_TIME = 23, ENCHANTED = 24, SAPLING = 25;

    public float prevFlyProgress, flyProgress, prevPeckProgress, peckProgress;
    boolean aiItemFlag;
    private int timeFlying, heldItemTime;

    public EntityToucan(World world) {
        super(world);
        setSize(.45F, .45F);
    }

    /** A fruit in {@link MobConfig#toucanFruitMatches}, "item[@meta]|block[@meta]": the sapling it plants for it. */
    private static int[] saplingFor(ItemStack stack) {
        if (stack == null) return null;
        Object name = Item.itemRegistry.getNameForObject(stack.getItem());
        for (String match : MobConfig.toucanFruitMatches) {
            String[] split = match.split("\\|");
            if (split.length < 2) continue;
            String[] item = split[0].split("@"), block = split[1].split("@");
            if (!item[0].equals(name) || item.length > 1 && Integer.parseInt(item[1]) != stack.getItemDamage())
                continue;
            Block sapling = Block.getBlockFromName(block[0]);
            if (sapling == null || sapling == Blocks.air) continue;
            return new int[] { Block.getIdFromBlock(sapling), block.length > 1 ? Integer.parseInt(block[1]) : 0 };
        }
        return null;
    }

    static boolean fruit(ItemStack stack) {
        return saplingFor(stack) != null;
    }

    /** Alex's Mobs' {@code forge:eggs}. */
    public static boolean breedingFood(ItemStack stack) {
        if (stack == null) return false;
        if (stack.getItem() == Items.egg) return true;
        for (int id : OreDictionary.getOreIDs(stack)) {
            String name = OreDictionary.getOreName(id);
            if (name.equals("listAllegg") || name.equals("egg")) return true;
        }
        return false;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLYING, (byte) 0);
        dataWatcher.addObject(PECK_TICK, 0);
        dataWatcher.addObject(VARIANT, 0);
        dataWatcher.addObject(GOLDEN_TIME, 0);
        dataWatcher.addObject(ENCHANTED, (byte) 0);
        // The sapling it would plant: block id << 4 | meta, or -1 for none.
        dataWatcher.addObject(SAPLING, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(6);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public boolean isFlying() {
        return dataWatcher.getWatchableObjectByte(FLYING) != 0;
    }

    @Override
    public void setFlying(boolean flying) {
        if (flying && !AirTravel.canFly(this)) flying = false;
        if (!flying || !isChild()) dataWatcher.updateObject(FLYING, (byte) (flying ? 1 : 0));
    }

    @Override
    public void peck() {
        if (peckProgress == 0) dataWatcher.updateObject(PECK_TICK, 7);
    }

    @Override
    public void setItemFlag(boolean flag) {
        aiItemFlag = flag;
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(VARIANT);
    }

    void setVariant(int variant) {
        dataWatcher.updateObject(VARIANT, variant);
    }

    public int getGoldenTime() {
        return dataWatcher.getWatchableObjectInt(GOLDEN_TIME);
    }

    private void setGoldenTime(int time) {
        dataWatcher.updateObject(GOLDEN_TIME, time);
    }

    public boolean isEnchanted() {
        return dataWatcher.getWatchableObjectByte(ENCHANTED) != 0;
    }

    private void setEnchanted(boolean enchanted) {
        dataWatcher.updateObject(ENCHANTED, (byte) (enchanted ? 1 : 0));
    }

    public boolean isGolden() {
        return getGoldenTime() > 0 || getGoldenTime() == -1 || isEnchanted();
    }

    /** Named Sam, it wears Alex's Mobs' Sam skin. */
    public boolean isSam() {
        String name = EnumChatFormatting.getTextWithoutFormattingCodes(getCustomNameTag());
        return name != null && name.toLowerCase()
            .contains("sam");
    }

    /** The sapling it means to plant, or null. */
    public Block getSaplingBlock() {
        int sapling = dataWatcher.getWatchableObjectInt(SAPLING);
        return sapling < 0 ? null : Block.getBlockById(sapling >> 4);
    }

    int getSaplingMeta() {
        return dataWatcher.getWatchableObjectInt(SAPLING) & 15;
    }

    private void setSapling(int[] sapling) {
        dataWatcher.updateObject(SAPLING, sapling == null ? -1 : sapling[0] << 4 | sapling[1] & 15);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return breedingFood(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        EntityToucan child = new EntityToucan(worldObj);
        child.setVariant(getVariant());
        return child;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setVariant(rand.nextInt(4));
        return super.onSpawnWithEgg(data);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    public boolean isOnLadder() {
        return false;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.toucan.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.toucan.hurt";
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
        return new ItemStack(ModItems.TOUCAN_SPAWN_EGG);
    }

    /** Alex's Mobs': on grass or leaves at sea level or higher, light or dark. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        Block below = worldObj.getBlock(x, y - 1, z);
        return (MobConfig.toucanSpawnRolls <= 1 || rand.nextInt(MobConfig.toucanSpawnRolls) == 0)
            && y >= SpawnTerrain.seaLevel(worldObj)
            && (below == Blocks.grass || below.isLeaves(worldObj, x, y - 1, z))
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    /** It would rather walk to leaves. */
    @Override
    public float getBlockPathWeight(int x, int y, int z) {
        return worldObj.getBlock(x, y, z)
            .isLeaves(worldObj, x, y, z) ? 10 : super.getBlockPathWeight(x, y, z);
    }

    /** Given a fruit with nothing in its beak, it takes one. */
    @Override
    public boolean interact(EntityPlayer player) {
        if (super.interact(player)) return true;
        ItemStack held = player.getHeldItem();
        if (!fruit(held) || getHeldItem() != null) return false;
        if (!worldObj.isRemote) {
            peck();
            ItemStack one = held.copy();
            one.stackSize = 1;
            setCurrentItemOrArmor(0, one);
            if (!player.capabilities.isCreativeMode && --held.stackSize <= 0)
                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        }
        return true;
    }

    @Override
    public boolean canTargetItem(ItemStack stack) {
        return fruit(stack);
    }

    @Override
    public void onGetItem(EntityItem item) {
        ItemStack one = item.getEntityItem()
            .copy();
        one.stackSize = 1;
        if (getHeldItem() != null && !worldObj.isRemote) entityDropItem(getHeldItem(), 0);
        peck();
        setFlying(true);
        setCurrentItemOrArmor(0, one);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevFlyProgress = flyProgress;
        prevPeckProgress = peckProgress;
        if (getGoldenTime() > 0 && !worldObj.isRemote) setGoldenTime(getGoldenTime() - 1);
        flyProgress = MathHelper.clamp_float(flyProgress + (isFlying() ? 1 : -1), 0, 5);
        if (!worldObj.isRemote) {
            if (isFlying()) {
                if (!onGround && !isInWater()) motionY *= .6F;
                timeFlying++;
            } else timeFlying = 0;
        }
        int peck = dataWatcher.getWatchableObjectInt(PECK_TICK);
        if (peck > 0 && !worldObj.isRemote) dataWatcher.updateObject(PECK_TICK, peck - 1);
        peckProgress = MathHelper.clamp_float(peckProgress + (peck > 0 ? 1 : -1), 0, 5);
        if (worldObj.isRemote && peckProgress >= 5 && getHeldItem() == null && getSaplingBlock() != null)
            peckBlockEffect();
        ItemStack held = getHeldItem();
        if (held != null) {
            if (++heldItemTime > 10 && canTargetItem(held)) {
                heldItemTime = 0;
                eat(held);
            }
        } else heldItemTime = 0;
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        if (isFlying() && worldObj.getBlock(x, y, z) == Blocks.vine) {
            double yaw = Math.toRadians(rotationYaw);
            motionX += -Math.sin(yaw) * .2F;
            motionY += .4F;
            motionZ += Math.cos(yaw) * .2F;
        }
    }

    /** Half a second after it takes a fruit it eats it, healing, and would plant the fruit's sapling. */
    private void eat(ItemStack held) {
        double angle = Math.toRadians(renderYawOffset), radius = width * .65F;
        if (worldObj.isRemote) {
            String particle = "iconcrack_" + Item.getIdFromItem(held.getItem()) + "_" + held.getItemDamage();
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
        // Alex's Mobs' toucan_golden_foods and toucan_enchanted_golden_foods.
        if (item == Items.golden_apple && held.getItemDamage() == 0) setGoldenTime(12000);
        else if (item == Items.golden_apple) {
            setGoldenTime(-1);
            setEnchanted(true);
        }
        setSapling(saplingFor(held));
        if (--held.stackSize <= 0) setCurrentItemOrArmor(0, null);
    }

    /** Bits of the block under it fly up as it pecks at the ground for a sapling. */
    private void peckBlockEffect() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY - .2),
            z = MathHelper.floor_double(posZ);
        Block below = worldObj.getBlock(x, y, z);
        if (below.getMaterial()
            .isLiquid() || below == Blocks.air) return;
        double angle = Math.toRadians(renderYawOffset), radius = width * .65F;
        String particle = "blockcrack_" + Block.getIdFromBlock(below) + "_" + worldObj.getBlockMetadata(x, y, z);
        for (int i = 0; i < 2 + rand.nextInt(2); i++) worldObj.spawnParticle(
            particle,
            posX + radius * Math.sin(Math.PI + angle),
            posY + .1,
            posZ + radius * Math.cos(angle),
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote && isFlying() && !AirTravel.canFly(this)) {
            setFlying(false);
            motionY = Math.min(0, motionY);
        }
        if (worldObj.isRemote || ridingEntity != null || !isFlying()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        // No gravity while it flies, as Alex's Mobs'.
        double drag = isInWater() ? .8 : handleLavaMovement() ? .5 : .91F;
        AirTravel.travel(this, drag, drag == .91F ? .98 : drag);
        fallDistance = 0;
    }

    /** On the ground, or skimming it: what lets it land. */
    boolean grounded() {
        return onGround || BirdFlight.touchingGround(this);
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    /** The block it would land on straight below, the top of a column of air. */
    private int surfaceBelow() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), y = MathHelper.floor_double(posY);
        while (y > 1 && worldObj.isAirBlock(x, y, z)) y--;
        return y;
    }

    private boolean overWaterOrVoid() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), y = surfaceBelow();
        return y <= 1 || worldObj.getBlock(x, y, z)
            .getMaterial()
            .isLiquid() || worldObj.getBlock(x, y, z) == Blocks.vine;
    }

    private boolean overLeaves() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), y = surfaceBelow();
        Block block = worldObj.getBlock(x, y, z);
        return block.isLeaves(worldObj, x, y, z) || block == Blocks.vine;
    }

    /** Alex's Mobs' {@code getToucanGround}: the top of the solid ground or water at a column, from its height. */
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
     * Alex's Mobs' {@code getBlockInViewAway}: a spot it can see seven to fourteen blocks off, eight to eleven blocks
     * up when it is high already and eighteen to twenty-three when not, or just over leaves.
     */
    private Vec3 inViewAway() {
        float radius = 7 + rand.nextInt(8), sign = rand.nextBoolean() ? 1 : -1;
        double angle = Math.toRadians(renderYawOffset) + 3.15F + rand.nextFloat() * sign;
        int x = MathHelper.floor_double(posX + radius * Math.sin(Math.PI + angle)),
            z = MathHelper.floor_double(posZ + radius * Math.cos(angle)), ground = groundY(x, z);
        int up = worldObj.getBlock(x, ground, z)
            .isLeaves(worldObj, x, ground, z) ? 1 + rand.nextInt(3)
                : (int) posY - ground > 9 ? 8 + rand.nextInt(4) : 18 + rand.nextInt(6);
        Vec3 at = Vec3.createVectorHelper(x + .5, ground + up + .5, z + .5);
        return BirdFlight.clearLine(this, at.xCoord, at.yCoord, at.zCoord)
            && getDistanceSq(at.xCoord, at.yCoord, at.zCoord) > 1 ? at : null;
    }

    /** Alex's Mobs' {@code getBlockGrounding}: the solid ground straight below it, if it can see the spot over it. */
    private Vec3 grounding() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ), y = MathHelper.floor_double(posY);
        while (y > 1 && !worldObj.getBlock(x, y, z)
            .getMaterial()
            .isSolid()) y--;
        return BirdFlight.clearLine(this, x + .5, y + 1.5, z + .5) ? Vec3.createVectorHelper(x + .5, y + .5, z + .5)
            : null;
    }

    /** Whether nothing but the spot itself is between its eyes and the middle of the spot. */
    private boolean seesSpot(int x, int y, int z) {
        MovingObjectPosition hit = worldObj.func_147447_a(
            Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ),
            Vec3.createVectorHelper(x + .5, y + .5, z + .5),
            false,
            true,
            false);
        return hit == null || hit.blockX == x && hit.blockY == y && hit.blockZ == z;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        Block sapling = getSaplingBlock();
        if (sapling != null) {
            tag.setString("Sapling", Block.blockRegistry.getNameForObject(sapling));
            tag.setInteger("SaplingMeta", getSaplingMeta());
        }
        tag.setInteger("Variant", getVariant());
        tag.setInteger("GoldenTime", getGoldenTime());
        tag.setBoolean("Enchanted", isEnchanted());
        tag.setBoolean("Flying", isFlying());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        Block sapling = tag.hasKey("Sapling") ? Block.getBlockFromName(tag.getString("Sapling")) : null;
        setSapling(
            sapling == null || sapling == Blocks.air ? null
                : new int[] { Block.getIdFromBlock(sapling), tag.getInteger("SaplingMeta") });
        setVariant(tag.getInteger("Variant"));
        setGoldenTime(tag.getInteger("GoldenTime"));
        setEnchanted(tag.getBoolean("Enchanted"));
        setFlying(tag.getBoolean("Flying"));
    }

    /**
     * Alex's Mobs' {@code AIPlantTrees}: with a sapling in mind it picks a spot nearby where one would grow and that it
     * can see, circles over it for five to ten seconds, one to six when golden, comes down and pecks at it for three
     * seconds and plants the sapling; an enchanted toucan keeps the sapling in mind and plants again.
     */
    private static final class PlantGoal extends ModernGoal<EntityToucan> {

        private int x, y, z, runCooldown, encircleTime, plantTime;
        private boolean planting, clockwise;

        PlantGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.getSaplingBlock() == null || runCooldown-- > 0) return false;
            runCooldown = mob.isGolden() && !mob.isEnchanted() ? 50 + random().nextInt(40)
                : 200 + random().nextInt(200);
            if (!Entities.mayGrief(mob) || !findSpot()) return false;
            planting = true;
            clockwise = random().nextBoolean();
            encircleTime = (mob.isGolden() ? 20 : 100) + random().nextInt(100);
            return true;
        }

        /** Alex's Mobs' {@code getSaplingPlantPos}, its spread even both ways along x where Alex's Mobs' isn't. */
        private boolean findSpot() {
            Block sapling = mob.getSaplingBlock();
            int bx = MathHelper.floor_double(mob.posX), by = MathHelper.floor_double(mob.posY),
                bz = MathHelper.floor_double(mob.posZ);
            for (int i = 0; i < 15; i++) {
                int px = bx + random().nextInt(16) - 8, py = by + random().nextInt(8) - 4,
                    pz = bz + random().nextInt(16) - 8;
                if (sapling.canPlaceBlockAt(mob.worldObj, px, py, pz) && mob.worldObj.isAirBlock(px, py + 1, pz)
                    && mob.seesSpot(px, py, pz)) {
                    x = px;
                    y = py;
                    z = pz;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return planting && mob.getSaplingBlock() != null;
        }

        @Override
        public void stop() {
            mob.aiItemFlag = false;
            planting = false;
            plantTime = 0;
            encircleTime = 0;
        }

        @Override
        public void tick() {
            mob.aiItemFlag = true;
            double up = 3;
            if (encircleTime > 0) encircleTime--;
            double dx = x - MathHelper.floor_double(mob.posX), dz = z - MathHelper.floor_double(mob.posZ);
            if (dx * dx + dz * dz < 25 && encircleTime <= 0) up = 0;
            if (mob.getDistanceSq(x + .5, y + .5, z + .5) < 3) {
                mob.setFlying(false);
                mob.peck();
                if (++plantTime > 60) {
                    Block sapling = mob.getSaplingBlock();
                    if (sapling != null && Entities.mayGrief(mob) && sapling.canPlaceBlockAt(mob.worldObj, x, y, z)) {
                        mob.worldObj.setBlock(x, y, z, sapling, mob.getSaplingMeta(), 3);
                        if (!mob.isEnchanted()) mob.setSapling(null);
                    }
                    stop();
                }
                return;
            }
            int[] to = encircleTime > 0 ? circlePoint(up) : new int[] { x, y, z };
            if (to == null) return;
            double tx = to[0] + .5, ty = to[1] + up + .5, tz = to[2] + .5;
            if (encircleTime <= 0 && !mob.seesSpot(x, y, z)) {
                mob.setFlying(false);
                navigation().moveTo(tx, ty, tz, 1.0D);
            } else {
                mob.setFlying(true);
                navigation().moveTo(tx, ty, tz, 1.0D);
            }
        }

        /** Alex's Mobs' {@code getVultureCirclePos}: eight degrees a tick round the spot, three blocks out. */
        private int[] circlePoint(double up) {
            double angle = .13962634F * (clockwise ? -encircleTime : encircleTime);
            int cx = (int) (x + .5 + 3 * Math.sin(angle)), cy = (int) (y + 1 + up),
                cz = (int) (z + .5 + 3 * Math.cos(angle));
            return mob.worldObj.isAirBlock(cx, cy, cz) ? new int[] { cx, cy, cz } : null;
        }
    }

    /**
     * Alex's Mobs' {@code AIWanderIdle} for the toucan: on the ground it hops about, to other leaves when on leaves,
     * and
     * now and then takes off; aloft it flies to spots it can see and comes down on leaves or after ten seconds.
     */
    private static final class WanderGoal extends ModernGoal<EntityToucan> {

        private double x, y, z;
        private boolean flight;

        WanderGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            if (mob.riddenByEntity != null || mob.getSaplingBlock() != null
                || mob.aiItemFlag
                || target != null && target.isEntityAlive()
                || mob.ridingEntity != null) return false;
            if (random().nextInt(45) != 0 && !mob.isFlying()) return false;
            flight = mob.onGround ? random().nextInt(6) == 0 : random().nextInt(5) != 0 && mob.timeFlying < 200;
            Vec3 to = position();
            if (to == null) return false;
            x = to.xCoord;
            y = to.yCoord;
            z = to.zCoord;
            return true;
        }

        private Vec3 position() {
            if (mob.overWaterOrVoid()) flight = true;
            if (flight) {
                if (mob.timeFlying > 50 && mob.overLeaves() && !mob.onGround) return mob.grounding();
                return mob.timeFlying >= 200 && !mob.overWaterOrVoid() ? mob.grounding() : mob.inViewAway();
            }
            if (!mob.onGround) return mob.grounding();
            if (mob.overLeaves()) {
                int bx = MathHelper.floor_double(mob.posX), by = MathHelper.floor_double(mob.posY),
                    bz = MathHelper.floor_double(mob.posZ);
                for (int i = 0; i < 15; i++) {
                    int px = bx + random().nextInt(16) - 8, py = by + random().nextInt(8) - 4,
                        pz = bz + random().nextInt(16) - 8;
                    if (!mob.worldObj.getBlock(px, py + 1, pz)
                        .getMaterial()
                        .isSolid() && mob.worldObj.getBlock(px, py, pz)
                            .getMaterial()
                            .isSolid()
                        && mob.getBlockPathWeight(px, py, pz) >= 0)
                        return Vec3.createVectorHelper(px + .5, py + 1, pz + .5);
                }
            }
            return RandomPos.find(mob, WALK, 16, 7, RandomPos.Where.LAND);
        }

        @Override
        public boolean canContinueToUse() {
            if (mob.aiItemFlag) return false;
            return flight ? mob.isFlying() && mob.getDistanceSq(x, y, z) > 2
                : !navigation().isDone() && mob.riddenByEntity == null;
        }

        @Override
        public void start() {
            if (flight) mob.setFlying(true);
            navigation().moveTo(x, y, z, 1.0D);
        }

        @Override
        public void tick() {
            if (flight) navigation().moveTo(x, y, z, 1.0D);
            if (!flight && mob.isFlying() && mob.grounded()) mob.setFlying(false);
            if (mob.isFlying() && mob.grounded() && mob.timeFlying > 10) mob.setFlying(false);
        }

        @Override
        public void stop() {
            navigation().stop();
        }
    }
}

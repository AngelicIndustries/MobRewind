/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.BiomeDictionary;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAISwimBottom;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.compat.modern.goal.TryFindWaterGoal;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' catfish: a river and swamp fish that keeps to the bottom, in three sizes. A small or medium one
 * swallows items drifting near it and keeps three or nine stacks; a large one swallows a whole small mob. Hurt it, or
 * bring it to a block in {@link MobConfig#catfishSpitBlocks}, and it spits them back up. Blocks in
 * {@link MobConfig#catfishFascinations}, held or placed, draw it.
 * <p>
 * 1.7.10 has neither Alex's Mobs' sea pickles nor sea lanterns: a sponge makes it spit, and glowstone or Et Futurum's
 * sea lantern fascinate it. Alex's Mobs heals a damaged medium or large catfish fully each time it loads; this one
 * keeps its health.
 */
public final class EntityCatfish extends EntityWaterMob implements Bucketable {

    /** Alex's Mobs' {@code WaterBoundPathNavigation}. */
    private static final NavProfile NAV = NavProfile.of(Free.swimmer());

    /** Alex's Mobs' catfish goals; its spitting at sea pickles, done in its tick there, is a goal so it can turn. */
    public static final Behavior<EntityCatfish> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityCatfish>goalSelector()
                    .add(0, "spit", SpitGoal::new)
                    .add(1, "tryFindWater", p -> new TryFindWaterGoal<>(p, NAV))
                    .add(2, "panic", p -> new PanicGoal<>(p, NAV, 1.0D))
                    .add(3, "food", TargetFoodGoal::new)
                    .add(4, "tempt", p -> new TemptGoal<>(p, NAV, 1.0D, EntityCatfish::fascinating, false))
                    .add(5, "lantern", FascinateLanternGoal::new)
                    .add(6, "swimBottom", p -> new AnimalAISwimBottom<>(p, NAV, 1.0D, 7))
                    .build(),
                ModernGoals.controls()))
        // AquaticMoveController(this, 1, 15).
        .motor(AquaticMotor.of(1.0F, 15.0F))
        .build();

    private static final int SIZE = 20, SPIT_TIME = 21, FROM_BUCKET = 22;
    private static final float[][] SIZES = { { .9F, .6F }, { 1.25F, .9F }, { 1.9F, .9F } };

    /** Swallowed items: three stacks, or nine for a medium catfish. */
    private final ItemStack[] inventory = new ItemStack[9];
    /** A large catfish's swallowed mob, saved whole. */
    private NBTTagCompound swallowed;
    private int eatCooldown;
    private boolean naturalSpawn;

    public EntityCatfish(World world) {
        super(world);
        setSize(SIZES[0][0], SIZES[0][1]);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(SIZE, 0);
        dataWatcher.addObject(SPIT_TIME, 0);
        dataWatcher.addObject(FROM_BUCKET, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    /** 0 small, 1 medium, 2 large. */
    public int getCatfishSize() {
        return MathHelper.clamp_int(dataWatcher.getWatchableObjectInt(SIZE), 0, 2);
    }

    public void setCatfishSize(int size) {
        dataWatcher.updateObject(SIZE, MathHelper.clamp_int(size, 0, 2));
        resize();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10 * getCatfishSize() + 10);
        heal(50);
    }

    private void resize() {
        float[] size = SIZES[getCatfishSize()];
        if (Math.abs(width - size[0]) < 1E-6F) return;
        double x = posX, y = posY, z = posZ;
        setSize(size[0], size[1]);
        setPosition(x, y, z);
    }

    public boolean isSpitting() {
        return dataWatcher.getWatchableObjectInt(SPIT_TIME) > 0;
    }

    private void setSpitTime(int ticks) {
        dataWatcher.updateObject(SPIT_TIME, ticks);
    }

    public boolean isFromBucket() {
        return dataWatcher.getWatchableObjectByte(FROM_BUCKET) != 0;
    }

    private void setFromBucket(boolean fromBucket) {
        dataWatcher.updateObject(FROM_BUCKET, (byte) (fromBucket ? 1 : 0));
    }

    private int slots() {
        return getCatfishSize() == 1 ? 9 : 3;
    }

    /** A large catfish is full with a mob inside, a smaller one with no free slot. */
    public boolean isFull() {
        if (getCatfishSize() == 2) return swallowed != null;
        for (int i = 0; i < slots(); i++) if (inventory[i] == null) return false;
        return true;
    }

    /** The items it has swallowed, for tests and the like. */
    public int swallowedItems() {
        int count = 0;
        for (ItemStack stack : inventory) if (stack != null) count += stack.stackSize;
        return count;
    }

    /** The registry name of the mob a large catfish holds, or null. */
    public String swallowedMob() {
        return swallowed == null ? null : swallowed.getString("id");
    }

    boolean canSpit() {
        if (getCatfishSize() == 2) return swallowed != null;
        for (ItemStack stack : inventory) if (stack != null) return true;
        return false;
    }

    private static String[] cachedNames;
    private static Set<Block> cachedBlocks;
    private static String[] cachedSpitNames;
    private static Set<Block> cachedSpitBlocks;

    private static Set<Block> resolve(String[] names) {
        Set<Block> blocks = new HashSet<>();
        for (String name : names) {
            Block block = Block.getBlockFromName(name.trim());
            if (block != null && block != Blocks.air) blocks.add(block);
        }
        return blocks;
    }

    /** A block in {@link MobConfig#catfishFascinations}. */
    static boolean fascinating(Block block) {
        if (cachedNames != MobConfig.catfishFascinations) {
            cachedBlocks = resolve(MobConfig.catfishFascinations);
            cachedNames = MobConfig.catfishFascinations;
        }
        return cachedBlocks.contains(block);
    }

    /** One of those blocks, held. */
    static boolean fascinating(ItemStack stack) {
        return stack != null && fascinating(Block.getBlockFromItem(stack.getItem()));
    }

    /** A block in {@link MobConfig#catfishSpitBlocks}. */
    static boolean spitBlock(Block block) {
        if (cachedSpitNames != MobConfig.catfishSpitBlocks) {
            cachedSpitBlocks = resolve(MobConfig.catfishSpitBlocks);
            cachedSpitNames = MobConfig.catfishSpitBlocks;
        }
        return cachedSpitBlocks.contains(block);
    }

    /** A spit block it touches, or null. */
    int[] touchingSpitBlock() {
        int w = (int) Math.ceil(width / 2), h = (int) Math.ceil(height / 2);
        for (int i = -w; i <= w; i++) for (int j = -h; j <= h; j++) for (int k = -w; k <= w; k++) {
            int x = MathHelper.floor_double(posX + i), y = MathHelper.floor_double(posY + j),
                z = MathHelper.floor_double(posZ + k);
            if (spitBlock(worldObj.getBlock(x, y, z))) return new int[] { x, y, z };
        }
        return null;
    }

    /** Alex's Mobs' {@code getMouthVec}: the front of its head. */
    Vec3 mouth() {
        double yaw = Math.toRadians(rotationYaw), reach = width * .8;
        return Vec3.createVectorHelper(posX - Math.sin(yaw) * reach, posY + height * .25, posZ + Math.cos(yaw) * reach);
    }

    /**
     * Spits up a swallowed mob, at a quarter of its health, or its first stack of items, and won't eat for three to
     * six seconds.
     */
    void spit() {
        setSpitTime(10);
        eatCooldown = 60 + rand.nextInt(60);
        Vec3 mouth = mouth();
        if (getCatfishSize() == 2) {
            if (swallowed == null) return;
            Entity entity = EntityList.createEntityFromNBT(swallowed, worldObj);
            if (!(entity instanceof EntityLivingBase)) {
                swallowed = null;
                return;
            }
            EntityLivingBase alive = (EntityLivingBase) entity;
            alive.setHealth(Math.max(2, alive.getMaxHealth() * .25F));
            alive.setLocationAndAngles(
                mouth.xCoord,
                mouth.yCoord,
                mouth.zCoord,
                rand.nextFloat() * 360 - 180,
                alive.rotationPitch);
            alive.motionX = alive.motionY = alive.motionZ = 0;
            if (worldObj.spawnEntityInWorld(alive)) swallowed = null;
            return;
        }
        for (int i = 0; i < inventory.length; i++) {
            if (inventory[i] == null) continue;
            EntityItem item = new EntityItem(worldObj, mouth.xCoord, mouth.yCoord, mouth.zCoord, inventory[i]);
            item.motionX = item.motionY = item.motionZ = 0;
            item.delayBeforeCanPickup = 30;
            if (worldObj.spawnEntityInWorld(item)) inventory[i] = null;
            return;
        }
    }

    /** Alex's Mobs' {@code isFood}: a small mob for a large catfish, else an item that has drifted a moment. */
    boolean isFood(Entity entity) {
        if (entity == this || !entity.isEntityAlive()) return false;
        if (getCatfishSize() == 2) return entity instanceof EntityLiving && !(entity instanceof EntityCatfish)
            && entity.height <= 1
            && entity.riddenByEntity == null
            && entity.ridingEntity == null
            && !Arrays.asList(MobConfig.catfishIgnoreEating)
                .contains(EntityList.getEntityString(entity));
        return entity instanceof EntityItem && ((EntityItem) entity).age > 35;
    }

    /** Swallows a mob, if large, or an item's stack, if small or medium and it fits. */
    boolean swallow(Entity food) {
        if (getCatfishSize() == 2) {
            if (!(food instanceof EntityLiving) || swallowed != null) return false;
            NBTTagCompound tag = new NBTTagCompound();
            if (!food.writeToNBTOptional(tag)) return false;
            swallowed = tag;
        } else {
            if (!(food instanceof EntityItem) || isFull()) return false;
            ItemStack stack = ((EntityItem) food).getEntityItem();
            int count = stack.stackSize;
            for (int i = 0; i < slots() && stack.stackSize > 0; i++) {
                ItemStack slot = inventory[i];
                if (slot == null || !slot.isItemEqual(stack) || !ItemStack.areItemStackTagsEqual(slot, stack)) continue;
                int moved = Math.min(stack.stackSize, slot.getMaxStackSize() - slot.stackSize);
                slot.stackSize += moved;
                stack.stackSize -= moved;
            }
            for (int i = 0; i < slots() && stack.stackSize > 0; i++) {
                if (inventory[i] != null) continue;
                inventory[i] = stack.copy();
                stack.stackSize = 0;
            }
            if (stack.stackSize > 0) {
                ((EntityItem) food).setEntityItemStack(stack);
                return count != stack.stackSize;
            }
            onItemPickup(food, count);
        }
        food.setDead();
        playSound("random.eat", getSoundVolume(), getSoundPitch());
        return true;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setCatfishSize(rand.nextFloat() < .35F ? 1 : 0);
        if (rand.nextFloat() < .1F && (!naturalSpawn || BiomeDictionary.isBiomeOfType(
            worldObj.getBiomeGenForCoords(MathHelper.floor_double(posX), MathHelper.floor_double(posZ)),
            BiomeDictionary.Type.SWAMP))) setCatfishSize(2);
        return super.onSpawnWithEgg(data);
    }

    /** In water. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        if (!(MobConfig.catfishSpawnRolls <= 1 || rand.nextInt(MobConfig.catfishSpawnRolls) == 0)
            || worldObj.getBlock(x, y, z)
                .getMaterial() != Material.water
            || !worldObj.checkNoEntityCollision(boundingBox)) return false;
        naturalSpawn = true;
        return true;
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 2;
    }

    private boolean holdsSomething() {
        return swallowed != null || canSpit();
    }

    @Override
    protected boolean canDespawn() {
        return !isFromBucket() && !hasCustomNameTag() && !holdsSomething();
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    /** Alex's Mobs gives it the cod's sounds, which 1.7.10 lacks; it is as quiet as a squid. */
    @Override
    protected String getHurtSound() {
        return null;
    }

    @Override
    protected String getDeathSound() {
        return null;
    }

    /** Lower the bigger it is. */
    @Override
    protected float getSoundPitch() {
        return super.getSoundPitch() * (float) Math.sqrt((3 - getCatfishSize()) * .33F) * 1.2F;
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.CATFISH_SPAWN_EGG);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (spitItem(player.getHeldItem())) {
            if (!worldObj.isRemote) spit();
            return true;
        }
        return Bucketable.pickUp(this, player) || super.interact(player);
    }

    private static boolean spitItem(ItemStack stack) {
        return stack != null && spitBlock(Block.getBlockFromItem(stack.getItem()));
    }

    private Item bucket() {
        switch (getCatfishSize()) {
            case 1:
                return ModItems.MEDIUM_CATFISH_BUCKET;
            case 2:
                return ModItems.LARGE_CATFISH_BUCKET;
            default:
                return ModItems.SMALL_CATFISH_BUCKET;
        }
    }

    /** Everything it holds goes into the bucket with it. */
    @Override
    public ItemStack saveToBucket() {
        ItemStack bucket = new ItemStack(bucket());
        NBTTagCompound tag = new NBTTagCompound();
        writeEntityToNBT(tag);
        bucket.setTagCompound(tag);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
        return bucket;
    }

    @Override
    public void loadFromBucket(ItemStack bucket) {
        Item item = bucket.getItem();
        setCatfishSize(item == ModItems.LARGE_CATFISH_BUCKET ? 2 : item == ModItems.MEDIUM_CATFISH_BUCKET ? 1 : 0);
        if (bucket.hasTagCompound()) readEntityFromNBT(bucket.getTagCompound());
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        setFromBucket(true);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!super.attackEntityFrom(source, amount)) return false;
        if (!worldObj.isRemote) spit();
        return true;
    }

    /** What it swallowed comes out, whatever the loot rule. */
    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (worldObj.isRemote) return;
        for (int i = 0; i < inventory.length; i++) {
            if (inventory[i] != null) entityDropItem(inventory[i], 0);
            inventory[i] = null;
        }
        if (getCatfishSize() == 2) spit();
    }

    /** Alex's Mobs' catfish loot: more fish the bigger it is, cooked if it burned. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        int size = getCatfishSize();
        int count = size == 2 ? 4 + rand.nextInt(3) : size == 1 ? 2 + rand.nextInt(2) : rand.nextInt(2);
        if (looting > 0) count += rand.nextInt(looting + 1);
        if (count > 0) dropItem(isBurning() ? ModItems.COOKED_CATFISH : ModItems.RAW_CATFISH, count);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        resize();
        if (worldObj.isRemote) return;
        int spit = dataWatcher.getWatchableObjectInt(SPIT_TIME);
        if (spit > 0) setSpitTime(spit - 1);
        if (eatCooldown > 0) eatCooldown--;
    }

    /** In water it swims with drag, sinking a little. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (MobLocomotion.trackSwimming(this)) return;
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

    /** Whether nothing but the block itself is between its eyes and the middle of the block. */
    boolean sees(int x, int y, int z) {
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
        tag.setBoolean("FromBucket", isFromBucket());
        tag.setInteger("CatfishSize", getCatfishSize());
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < inventory.length; i++) {
            if (inventory[i] == null) continue;
            NBTTagCompound slot = new NBTTagCompound();
            slot.setByte("Slot", (byte) i);
            inventory[i].writeToNBT(slot);
            items.appendTag(slot);
        }
        tag.setTag("Items", items);
        if (swallowed != null) tag.setTag("Swallowed", swallowed);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        // Its size sets its health first, so the saved health then holds.
        setCatfishSize(tag.getInteger("CatfishSize"));
        super.readEntityFromNBT(tag);
        setFromBucket(tag.getBoolean("FromBucket"));
        Arrays.fill(inventory, null);
        NBTTagList items = tag.getTagList("Items", 10);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound slot = items.getCompoundTagAt(i);
            int index = slot.getByte("Slot") & 255;
            if (index < inventory.length) inventory[index] = ItemStack.loadItemStackFromNBT(slot);
        }
        swallowed = tag.hasKey("Swallowed", 10) ? tag.getCompoundTag("Swallowed") : null;
    }

    /**
     * Alex's Mobs' catfish spitting by a sea pickle: touching a spit block with something inside, it burps, turns
     * toward the block and spits everything up, a stack a tick.
     */
    private static final class SpitGoal extends ModernGoal<EntityCatfish> {

        SpitGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.noneOf(Flag.class));
        }

        @Override
        public boolean canUse() {
            return mob.canSpit() && mob.touchingSpitBlock() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            int[] block = mob.canSpit() ? mob.touchingSpitBlock() : null;
            if (block == null) return;
            if (!mob.isSpitting()) mob.playSound("random.burp", mob.getSoundVolume(), mob.getSoundPitch());
            Vec3 mouth = mob.mouth();
            double dx = block[0] + .5 - mouth.xCoord, dy = block[1] + .5 - mouth.yCoord,
                dz = block[2] + .5 - mouth.zCoord;
            moveControl().face(
                (float) Math.toDegrees(Math.atan2(dz, dx)) - 90,
                (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
            mob.spit();
        }
    }

    /**
     * Alex's Mobs' catfish {@code TargetFoodGoal}: every few seconds, unless full or just spat, it looks for food
     * within eight blocks, swims to the nearest, draws it toward its mouth from three blocks off and swallows it.
     */
    private static final class TargetFoodGoal extends ModernGoal<EntityCatfish> {

        private Entity food;
        private int executionCooldown = 50;

        TargetFoodGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isInWater() || mob.eatCooldown > 0) return false;
            if (executionCooldown > 0) {
                executionCooldown--;
                return false;
            }
            executionCooldown = 50 + random().nextInt(50);
            if (mob.isFull()) return false;
            Entity nearest = null;
            double best = Double.MAX_VALUE;
            for (Object o : mob.worldObj.getEntitiesWithinAABBExcludingEntity(mob, mob.boundingBox.expand(8, 8, 8))) {
                Entity entity = (Entity) o;
                if (!mob.isFood(entity)) continue;
                double d = mob.getDistanceSqToEntity(entity);
                if (d < best) {
                    best = d;
                    nearest = entity;
                }
            }
            food = nearest;
            return food != null;
        }

        @Override
        public boolean canContinueToUse() {
            return food != null && food.isEntityAlive() && !mob.isFull();
        }

        @Override
        public void stop() {
            food = null;
            executionCooldown = 5;
        }

        @Override
        public void tick() {
            if (food == null) return;
            navigation().moveTo(food.posX, food.boundingBox.minY + food.height * .5, food.posZ, 1.0D);
            float eatDist = mob.width * .65F + food.width;
            float distance = mob.getDistanceToEntity(food);
            if (distance >= eatDist + 3 || !mob.canEntityBeSeen(food)) return;
            Vec3 mouth = mob.mouth();
            Vec3 pull = Vec3
                .createVectorHelper(mouth.xCoord - food.posX, mouth.yCoord - food.posY, mouth.zCoord - food.posZ)
                .normalize();
            food.motionX += pull.xCoord * .1;
            food.motionY += pull.yCoord * .1;
            food.motionZ += pull.zCoord * .1;
            if (distance < eatDist && !mob.swallow(food)) food = null;
        }
    }

    /**
     * Alex's Mobs' catfish {@code FascinateLanternGoal}: every few seconds it looks for a fascinating block it can see
     * nearby, mostly below it, swims up to it and noses against it for a second or so.
     */
    private static final class FascinateLanternGoal extends ModernGoal<EntityCatfish> {

        private int[] destination;
        private int runDelay = 70, chillTime, maxChillTime = 200;

        FascinateLanternGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isInWater()) return false;
            if (runDelay > 0) {
                runDelay--;
                return false;
            }
            runDelay = 70 + random().nextInt(70);
            if (mob.isFull()) return false;
            destination = search();
            return destination != null;
        }

        @Override
        public boolean canContinueToUse() {
            return destination != null
                && fascinating(mob.worldObj.getBlock(destination[0], destination[1], destination[2]))
                && mob.getDistanceSq(destination[0] + .5, destination[1] + .5, destination[2] + .5) < 16 * 16
                && !mob.isFull();
        }

        @Override
        public void start() {
            chillTime = 0;
            maxChillTime = 10 + random().nextInt(20);
        }

        @Override
        public void stop() {
            destination = null;
        }

        @Override
        public void tick() {
            if (destination == null) return;
            double x = destination[0] + .5, y = destination[1] + .5, z = destination[2] + .5;
            navigation().moveTo(x, y, z, 1.0D);
            if (mob.getDistanceSq(x, y, z) < 1 + mob.width * .6F) {
                Vec3 face = Vec3.createVectorHelper(x - mob.posX, y - mob.posY, z - mob.posZ)
                    .normalize();
                mob.motionX += face.xCoord * .1;
                mob.motionY += face.yCoord * .1;
                mob.motionZ += face.zCoord * .1;
                if (chillTime++ > maxChillTime) destination = null;
            }
        }

        /** Nearest first, in rings out to sixteen blocks, from nine below to one above. */
        private int[] search() {
            int fx = MathHelper.floor_double(mob.posX), fy = MathHelper.floor_double(mob.posY),
                fz = MathHelper.floor_double(mob.posZ);
            for (int dy = -8; dy <= 2; dy++)
                for (int ring = 0; ring < 16; ring++) for (int dx = 0; dx <= ring; dx = dx > 0 ? -dx : 1 - dx)
                    for (int dz = dx < ring && dx > -ring ? ring : 0; dz <= ring; dz = dz > 0 ? -dz : 1 - dz) {
                        int x = fx + dx, y = fy + dy - 1, z = fz + dz;
                        if (fascinating(mob.worldObj.getBlock(x, y, z)) && mob.sees(x, y, z))
                            return new int[] { x, y, z };
                    }
            return null;
        }
    }
}

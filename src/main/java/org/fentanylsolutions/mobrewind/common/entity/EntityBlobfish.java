/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.block.material.Material;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.blobfish.BlobfishInteractEvent;
import org.fentanylsolutions.mobrewind.api.blobfish.BlobfishRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.AquaticMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.ModernRandomStrollGoal;
import org.fentanylsolutions.mobrewind.common.entity.ai.WaterPathNavigator;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

/** Watchers20bucket byte,21scale float,22pressure byte,23slime byte,24modern default flags byte. */
public final class EntityBlobfish extends EntityWaterMob {

    public float squishFactor, prevSquishFactor, squishAmount;
    private boolean wasOnGround;
    private static final String[] DEFAULT_FLAGS = { "NoAI", "Silent", "NoGravity", "Glowing", "Invulnerable" };

    public EntityBlobfish(World world) {
        super(world);
        setSize(.7F, .45F);
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(new WaterPathNavigator(this, world));
        ((AccessorEntityLiving) (Object) this).mobrewind$setMoveHelper(new AquaticMoveHelper(this));
        tasks.addTask(1, new FindWater());
        tasks.addTask(2, new EntityAIPanic(this, 1));
        tasks.addTask(3, new BottomSwim());
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Byte.valueOf((byte) 0));
        dataWatcher.addObject(21, Float.valueOf(1));
        dataWatcher.addObject(22, Byte.valueOf((byte) 0));
        dataWatcher.addObject(23, Byte.valueOf((byte) 0));
        dataWatcher.addObject(24, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITasks() {
        if (flag(1)) {
            getNavigator().clearPathEntity();
            setAIMoveSpeed(0);
            setMoveForward(0);
        } else super.updateAITasks();
    }

    public boolean isFromBucket() {
        return dataWatcher.getWatchableObjectByte(20) != 0;
    }

    public void setFromBucket(boolean value) {
        dataWatcher.updateObject(20, Byte.valueOf((byte) (value ? 1 : 0)));
    }

    public float getBlobfishScale() {
        return dataWatcher.getWatchableObjectFloat(21);
    }

    public static float validScale(float value) {
        return Float.isFinite(value) && value > 0 ? MathHelper.clamp_float(value, .25F, 4F) : 1;
    }

    public void setBlobfishScale(float value) {
        dataWatcher.updateObject(21, Float.valueOf(validScale(value)));
        resize();
    }

    private void resize() {
        float scale = getBlobfishScale();
        if (Math.abs(width - .7F * scale) < 1E-6F) return;
        double x = posX, y = posY, z = posZ;
        setSize(.7F * scale, .45F * scale);
        setPosition(x, y, z);
    }

    public boolean isDepressurized() {
        return dataWatcher.getWatchableObjectByte(22) != 0;
    }

    public void setDepressurized(boolean value) {
        dataWatcher.updateObject(22, Byte.valueOf((byte) (value ? 1 : 0)));
    }

    public boolean isSlimed() {
        return dataWatcher.getWatchableObjectByte(23) != 0;
    }

    public void setSlimed(boolean value) {
        dataWatcher.updateObject(23, Byte.valueOf((byte) (value ? 1 : 0)));
    }

    private boolean flag(int mask) {
        return (dataWatcher.getWatchableObjectByte(24) & mask) != 0;
    }

    @Override
    public boolean isEntityInvulnerable() {
        return flag(16) || super.isEntityInvulnerable();
    }

    @Override
    public float getEyeHeight() {
        return height * .65F;
    }

    @Override
    protected boolean canDespawn() {
        return !isFromBucket() && !isSlimed() && !hasCustomNameTag();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 4;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setBlobfishScale(.75F + rand.nextFloat() * .5F);
        return super.onSpawnWithEgg(data);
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

    public boolean hasPressure() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        for (int i = 0; i < 10; i++) {
            if (!worldObj.blockExists(x, y + i, z)) return false;
            net.minecraft.block.Block block = worldObj.getBlock(x, y + i, z);
            if (block.getMaterial() != Material.water && !pressureSolid(block, x, y + i, z)) return false;
        }
        return true;
    }

    private boolean pressureSolid(net.minecraft.block.Block block, int x, int y, int z) {
        // Explicit modern forced-solid properties survive even without a collision shape (e.g. signs/plates).
        if (block instanceof net.minecraft.block.BlockBasePressurePlate
            || block instanceof net.minecraft.block.BlockSign
            || block instanceof net.minecraft.block.BlockFence
            || block instanceof net.minecraft.block.BlockFenceGate
            || block instanceof net.minecraft.block.BlockWall
            || block == net.minecraft.init.Blocks.web
            || block == net.minecraft.init.Blocks.piston_extension
            || block == net.minecraft.init.Blocks.cake) return true;
        if (block == net.minecraft.init.Blocks.ladder || block == net.minecraft.init.Blocks.snow_layer) return false;
        // Modern legacySolid uses the collision bounds' mean edge length, or a full-height shape.
        net.minecraft.util.AxisAlignedBB box = block.getCollisionBoundingBoxFromPool(worldObj, x, y, z);
        return box != null
            && ((box.maxX - box.minX + box.maxY - box.minY + box.maxZ - box.minZ) / 3 >= .7291666666666666
                || box.maxY - box.minY >= 1);
    }

    @Override
    public void onEntityUpdate() {
        int air = getAir();
        // Prevent EntityWaterMob's independent 2HP dry damage; apply the source's 0/1HP rule once below.
        setAir(300);
        super.onEntityUpdate();
        if (!worldObj.isRemote) {
            if (isEntityAlive() && !isInWater() && !BlobfishRegistry.inBubbleColumn(this) && !isSlimed()) {
                setAir(air - 1);
                if (getAir() <= -20) {
                    setAir(0);
                    attackEntityFrom(DamageSource.drown, rand.nextInt(2) == 0 ? 1 : 0);
                    trace("DRY_DAMAGE");
                }
            } else setAir(2000);
        }
    }

    @Override
    public void onLivingUpdate() {
        // Modern move packets carry grounded state; 1.7 packets do not. This bit drives landing squish only.
        if (worldObj.isRemote) onGround = flag(32);
        resize();
        super.onLivingUpdate();
        if (!worldObj.isRemote) {
            int bits = dataWatcher.getWatchableObjectByte(24) & ~32;
            dataWatcher.updateObject(24, Byte.valueOf((byte) (bits | (onGround ? 32 : 0))));
        }
        prevSquishFactor = squishFactor;
        squishFactor += (squishAmount - squishFactor) * .5F;
        if (!isInWater()) {
            if (onGround && !wasOnGround) squishAmount = -.35F;
            else if (!onGround && wasOnGround) squishAmount = 2;
        }
        wasOnGround = onGround;
        squishAmount *= .6F;
        if (!worldObj.isRemote) {
            setDepressurized(!hasPressure());
            float pitch = MathHelper.clamp_float((float) (-motionY * 2.2 * 180 / Math.PI), -45, 45);
            rotationPitch += MathHelper.clamp_float(pitch - rotationPitch, -5, 5);
            rotationYawHead = rotationYaw;
            if (ticksExisted % 20 == 0) trace("TICK");
        }
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            gait();
            return;
        }
        if (isInWater() || flag(4)) {
            moveFlying(strafe, forward, getAIMoveSpeed());
            moveEntity(motionX, motionY, motionZ);
            double drag = isInWater() ? .9 : .91;
            motionX *= drag;
            motionY *= isInWater() ? .9 : .98;
            motionZ *= drag;
            if (isInWater() && getAttackTarget() == null) motionY -= .005;
            gait();
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private void gait() {
        prevLimbSwingAmount = limbSwingAmount;
        double dx = posX - prevPosX, dy = posY - prevPosY, dz = posZ - prevPosZ;
        float amount = Math.min(1, (float) Math.sqrt(dx * dx + dy * dy + dz * dz) * 4);
        limbSwingAmount += (amount - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {}

    @Override
    public void playSound(String sound, float volume, float pitch) {
        if (!flag(2) && sound != null) super.playSound(sound, volume, pitch);
    }

    @Override
    protected String getHurtSound() {
        return BlobfishRegistry.sound(BlobfishRegistry.Sound.HURT);
    }

    @Override
    protected String getDeathSound() {
        return BlobfishRegistry.sound(BlobfishRegistry.Sound.DEATH);
    }

    @Override
    protected String getSwimSound() {
        return BlobfishRegistry.sound(BlobfishRegistry.Sound.SWIM);
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        dropItem(ModItems.BLOBFISH, 1);
        if (rand.nextFloat() < .05F) entityDropItem(new ItemStack(Items.dye, 1, 15), 0);
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        return y <= MobConfig.blobfishSpawnHeight && worldObj.provider.dimensionId == 0
            && worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water
            && worldObj.getBlock(x, y + 1, z)
                .getMaterial() == Material.water
            && (MobConfig.blobfishSpawnRolls <= 1 || rand.nextInt(MobConfig.blobfishSpawnRolls) == 0)
            && super.getCanSpawnHere()
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    private void writeFlags(NBTTagCompound tag) {
        for (int i = 0; i < DEFAULT_FLAGS.length; i++) tag.setBoolean(DEFAULT_FLAGS[i], flag(1 << i));
    }

    private void readFlags(NBTTagCompound tag) {
        int flags = 0;
        for (int i = 0; i < DEFAULT_FLAGS.length; i++) if (tag.getBoolean(DEFAULT_FLAGS[i])) flags |= 1 << i;
        dataWatcher.updateObject(24, Byte.valueOf((byte) flags));
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("FromBucket", isFromBucket());
        tag.setBoolean("Depressurized", isDepressurized());
        tag.setBoolean("Slimed", isSlimed());
        tag.setFloat("BlobfishScale", getBlobfishScale());
        writeFlags(tag);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setFromBucket(tag.getBoolean("FromBucket"));
        setDepressurized(tag.getBoolean("Depressurized"));
        setSlimed(tag.getBoolean("Slimed"));
        setBlobfishScale(tag.hasKey("BlobfishScale", 99) ? tag.getFloat("BlobfishScale") : 1);
        readFlags(tag);
    }

    public ItemStack saveToBucket() {
        ItemStack bucket = new ItemStack(ModItems.BLOBFISH_BUCKET);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setFloat("BucketScale", getBlobfishScale());
        tag.setBoolean("Slimed", isSlimed());
        tag.setFloat("Health", getHealth());
        writeFlags(tag);
        bucket.setTagCompound(tag);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
        return bucket;
    }

    public void loadFromBucket(ItemStack bucket) {
        if (bucket.hasTagCompound()) {
            NBTTagCompound tag = bucket.getTagCompound();
            setBlobfishScale(tag.hasKey("BucketScale", 99) ? tag.getFloat("BucketScale") : 1);
            setSlimed(tag.getBoolean("Slimed"));
            readFlags(tag);
            float hp = tag.getFloat("Health");
            if (tag.hasKey("Health", 99) && Float.isFinite(hp) && hp > 0) setHealth(Math.min(getMaxHealth(), hp));
        } else setBlobfishScale(.75F + rand.nextFloat() * .5F);
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        setFromBucket(true);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held == null || held.stackSize <= 0 || !isEntityAlive()) return super.interact(player);
        boolean coat = held.getItem() == Items.slime_ball && !isSlimed(), bucket = held.getItem() == Items.water_bucket;
        if (!coat && !bucket) return super.interact(player);
        if (worldObj.isRemote) return true;
        if (player.getDistanceSqToEntity(this) > 36 || !player.canEntityBeSeen(this)
            || MinecraftForge.EVENT_BUS.post(new BlobfishInteractEvent(this, player, bucket))) return false;
        if (!isEntityAlive() || player.getHeldItem() != held || held.stackSize <= 0 || coat && isSlimed()) return false;
        if (coat) {
            setSlimed(true);
            if (!player.capabilities.isCreativeMode) --held.stackSize;
            worldObj.setEntityState(this, (byte) 92);
            trace("SLIMED");
        } else {
            ItemStack result = saveToBucket();
            if (!player.capabilities.isCreativeMode && --held.stackSize <= 0) player.setCurrentItemOrArmor(0, result);
            else if (!player.inventory.addItemStackToInventory(result)) player.entityDropItem(result, 0);
            playSound(BlobfishRegistry.sound(BlobfishRegistry.Sound.BUCKET_FILL), 1, 1);
            setDead();
            trace("BUCKET_CAPTURE");
        }
        return true;
    }

    @Override
    public void handleHealthUpdate(byte status) {
        if (status != 92) {
            super.handleHealthUpdate(status);
            return;
        }
        int count = 6 + rand.nextInt(3);
        for (int i = 0; i < count; i++) worldObj.spawnParticle(
            "iconcrack_" + Item.getIdFromItem(Items.slime_ball),
            posX + (rand.nextFloat() - .5) * width,
            posY + height * .5 + rand.nextFloat() * height * .5,
            posZ + (rand.nextFloat() - .5) * width,
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02,
            rand.nextGaussian() * .02);
    }

    public void trace(String event) {
        if (MobRewind.isDebugMode() && ticksExisted <= 3000
            && hasCustomNameTag()
            && getCustomNameTag().startsWith("BlobfishTrace"))
            MobRewind.LOG.info(
                "[Blobfish17] {} id={} tick={} pos={},{},{} water={} pressure={} slimed={} air={} hp={} scale={} yaw={} pitch={}",
                event,
                getEntityId(),
                ticksExisted,
                posX,
                posY,
                posZ,
                isInWater(),
                !isDepressurized(),
                isSlimed(),
                getAir(),
                getHealth(),
                getBlobfishScale(),
                rotationYaw,
                rotationPitch);
    }

    private final class BottomSwim extends ModernRandomStrollGoal {

        BottomSwim() {
            super(EntityBlobfish.this, 1, 7, 10, 7);
        }

        @Override
        protected Vec3 findTarget() {
            if (!isInWater()) return null;
            WaterPathNavigator navigator = (WaterPathNavigator) getNavigator();
            for (int attempt = 0; attempt < 11; attempt++) {
                Vec3 pos = RandomPositionGenerator.findRandomTarget(EntityBlobfish.this, 10, 7);
                if (pos == null) return null;
                int x = MathHelper.floor_double(pos.xCoord), y = MathHelper.floor_double(pos.yCoord),
                    z = MathHelper.floor_double(pos.zCoord);
                if (!navigator.clearWater(x, y, z)) continue;
                while (y > 1 && navigator.clearWater(x, y, z)) y--;
                y++;
                int up = 1 + rand.nextInt(3);
                for (int i = 0; i < up && navigator.clearWater(x, y + 1, z); i++) y++;
                return Vec3.createVectorHelper(x + .5, y + .5, z + .5);
            }
            return null;
        }
    }

    private final class FindWater extends EntityAIBase {

        int x, y, z, cooldown, elapsed;

        FindWater() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (isInWater() || !onGround || --cooldown > 0) return false;
            cooldown = 7;
            int bx = MathHelper.floor_double(posX), by = MathHelper.floor_double(posY),
                bz = MathHelper.floor_double(posZ);
            double best = 100;
            for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) for (int dy = -2; dy <= 2; dy++) {
                double d = dx * dx + dy * dy + dz * dz;
                if (d < best && worldObj.blockExists(bx + dx, by + dy, bz + dz)
                    && worldObj.getBlock(bx + dx, by + dy, bz + dz)
                        .getMaterial() == Material.water) {
                    x = bx + dx;
                    y = by + dy;
                    z = bz + dz;
                    best = d;
                }
            }
            return best < 100;
        }

        @Override
        public void startExecuting() {
            elapsed = 0;
            getNavigator().tryMoveToXYZ(x + .5, y, z + .5, 1);
        }

        @Override
        public boolean continueExecuting() {
            return !isInWater() && elapsed < 100 && (!getNavigator().noPath() || clearShoreApproach());
        }

        @Override
        public void updateTask() {
            elapsed++;
            if (clearShoreApproach()) {
                // Legacy ground A* can start in the water cell under the edge of this tiny body's box.
                // Finish the short, collision/support-checked approach with the same intent-yaw controller.
                getNavigator().clearPathEntity();
                getMoveHelper().setMoveTo(x + .5, y, z + .5, 1);
                if (elapsed % 20 == 1) trace("DRY_DIRECT");
            }
        }

        private boolean clearShoreApproach() {
            double dx = x + .5 - posX, dz = z + .5 - posZ;
            if (!onGround || y > posY || posY - y > 1.5 || dx * dx + dz * dz > 16) return false;
            if (!worldObj.getCollidingBoundingBoxes(EntityBlobfish.this, boundingBox.addCoord(dx, 0, dz))
                .isEmpty()) return false;
            int steps = Math.max(1, (int) Math.ceil(Math.sqrt(dx * dx + dz * dz) * 4));
            int by = MathHelper.floor_double(posY - .05);
            for (int step = 0; step <= steps; step++) {
                int bx = MathHelper.floor_double(posX + dx * step / steps),
                    bz = MathHelper.floor_double(posZ + dz * step / steps);
                if (!worldObj.blockExists(bx, by, bz)) return false;
                net.minecraft.block.Block support = worldObj.getBlock(bx, by, bz);
                if (support.getMaterial() != Material.water
                    && !support.isSideSolid(worldObj, bx, by, bz, net.minecraftforge.common.util.ForgeDirection.UP))
                    return false;
            }
            return worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water;
        }

        @Override
        public void resetTask() {
            getNavigator().clearPathEntity();
        }
    }
}

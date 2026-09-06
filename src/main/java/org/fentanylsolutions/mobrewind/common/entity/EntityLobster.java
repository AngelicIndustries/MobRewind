/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.lobster.LobsterRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.WaterPathNavigator;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

/** Bottom-walking, bucketable arthropod. Watchers20=int variant,21=int attack ticks,22=byte from bucket. */
public final class EntityLobster extends EntityWaterMob {

    public float attackProgress, prevAttackProgress;
    private int attackCooldown;

    public EntityLobster(World world) {
        super(world);
        setSize(.7F, .4F);
        stepHeight = .6F;
        ((AccessorEntityLiving) (Object) this).mobrewind$setNavigator(new WaterPathNavigator(this, world));
        tasks.addTask(1, new FindWaterGoal());
        tasks.addTask(3, new BottomWanderGoal());
        tasks.addTask(4, new EntityAILookIdle(this));
        tasks.addTask(5, new EntityAIWatchClosest(this, EntityPlayer.class, 6));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public boolean handleWaterMovement() {
        // Legacy Entity shrinks water queries by .4 at both ends: that inverts a .4-high lobster's box.
        inWater = worldObj.handleMaterialAcceleration(boundingBox.contract(.001, .001, .001), Material.water, this);
        if (inWater) {
            fallDistance = 0;
            extinguish();
        }
        return inWater;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Integer.valueOf(0));
        dataWatcher.addObject(21, Integer.valueOf(0));
        dataWatcher.addObject(22, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(5);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.15);
    }

    @Override
    public int getTotalArmorValue() {
        return 2;
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.ARTHROPOD;
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(20);
    }

    public void setVariant(int value) {
        dataWatcher.updateObject(20, Integer.valueOf(MathHelper.clamp_int(value, 0, 5)));
    }

    public boolean isFromBucket() {
        return dataWatcher.getWatchableObjectByte(22) != 0;
    }

    public void setFromBucket(boolean value) {
        dataWatcher.updateObject(22, Byte.valueOf((byte) (value ? 1 : 0)));
        if (value) func_110163_bv();
    }

    public int getAttackTicks() {
        return dataWatcher.getWatchableObjectInt(21);
    }

    public static int variantForRoll(float roll) {
        return roll <= .00001F ? 5 : roll <= .00002F ? 4 : roll <= .05F ? 3 : roll <= .1F ? 2 : roll <= .25F ? 1 : 0;
    }

    public static String variantName(int v) {
        switch (v) {
            case 1:
                return "blue";
            case 2:
                return "yellow";
            case 3:
                return "redblue";
            case 4:
                return "black";
            case 5:
                return "white";
            default:
                return "red";
        }
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setVariant(variantForRoll(rand.nextFloat()));
        return super.onSpawnWithEgg(data);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("Variant", getVariant());
        nbt.setBoolean("FromBucket", isFromBucket());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        setVariant(nbt.getInteger("Variant"));
        setFromBucket(nbt.getBoolean("FromBucket"));
    }

    @Override
    protected boolean canDespawn() {
        return !isFromBucket() && !hasCustomNameTag();
    }

    @Override
    public void onEntityUpdate() {
        setAir(300);
        super.onEntityUpdate();
        setAir(300);
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.lobster.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (worldObj.isRemote || !(target instanceof EntityLivingBase)
            || !target.isEntityAlive()
            || getDistanceToEntity(target) > 1
            || !canEntityBeSeen(target)) return false;
        dataWatcher.updateObject(21, Integer.valueOf(5));
        boolean hit = target.attackEntityFrom(
            DamageSource.causeMobDamage(this),
            (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
        trace("ATTACK_START", "target=" + target.getEntityId() + " accepted=" + hit);
        return hit;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevAttackProgress = attackProgress;
        int attack = getAttackTicks();
        if (attack > 0) {
            if (!worldObj.isRemote) {
                if (attackProgress == 3)
                    playSound("mobrewind:entity.lobster.attack", getSoundVolume(), getSoundPitch());
                EntityLivingBase target = getAttackTarget();
                if (attack == 2 && target != null
                    && target.isEntityAlive()
                    && getDistanceToEntity(target) < 1.3
                    && canEntityBeSeen(target)) {
                    boolean hit = target.attackEntityFrom(DamageSource.causeMobDamage(this), 2);
                    trace("PINCH_CONTACT", "accepted=" + hit + " health=" + target.getHealth());
                }
                dataWatcher.updateObject(21, Integer.valueOf(attack - 1));
            }
            attackProgress = Math.min(5, attackProgress + 1);
        } else attackProgress = Math.max(0, attackProgress - 1);
        if (!worldObj.isRemote) {
            if (attackCooldown > 0) --attackCooldown;
            EntityLivingBase target = getAttackTarget();
            if (target != null && target.isEntityAlive() && getDistanceToEntity(target) <= 1 && attackCooldown == 0) {
                getLookHelper().setLookPositionWithEntity(target, 180, 20);
                attackEntityAsMob(target);
                attackCooldown = 20;
            }
            if (ticksExisted % 20 == 0) trace(
                "TICK",
                "pos=" + posX
                    + ","
                    + posY
                    + ","
                    + posZ
                    + " variant="
                    + getVariant()
                    + " water="
                    + isInWater()
                    + " attack="
                    + attack
                    + " cooldown="
                    + attackCooldown);
        }
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            updateGait();
            return;
        }
        if (isInWater()) {
            moveFlying(strafe, forward, getAIMoveSpeed());
            moveEntity(motionX, motionY, motionZ);
            // A single bounded step jump; never repeatedly multiply an already airborne impulse.
            if (isJumping && onGround && isCollidedHorizontally) {
                motionX *= 1.4;
                motionY = .72;
                motionZ *= 1.4;
            } else {
                motionX *= .4;
                motionY = motionY * .4 - .08;
                motionZ *= .4;
            }
            updateGait();
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private void updateGait() {
        double dx = posX - prevPosX, dz = posZ - prevPosZ;
        prevLimbSwingAmount = limbSwingAmount;
        limbSwingAmount += (Math.min(1, Math.sqrt(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        int count = rand.nextInt(2) + Math.round(rand.nextFloat() * looting);
        if (count > 0) dropItem(isBurning() ? ModItems.COOKED_LOBSTER_TAIL : ModItems.LOBSTER_TAIL, count);
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 7;
    }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        return (LobsterRegistry.isSpawnSubstrate(worldObj.getBlock(x, y - 1, z)) || worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water)
            && (MobConfig.lobsterSpawnRolls <= 0 || rand.nextInt(MobConfig.lobsterSpawnRolls) == 0)
            && super.getCanSpawnHere()
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty();
    }

    public ItemStack saveToBucket() {
        ItemStack bucket = new ItemStack(ModItems.LOBSTER_BUCKET);
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setInteger("BucketVariantTag", getVariant());
        nbt.setFloat("Health", getHealth());
        bucket.setTagCompound(nbt);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
        return bucket;
    }

    public void loadFromBucket(ItemStack bucket) {
        if (bucket.hasTagCompound()) {
            NBTTagCompound nbt = bucket.getTagCompound();
            setVariant(nbt.getInteger("BucketVariantTag"));
            if (nbt.hasKey("Health", 99)) {
                float hp = nbt.getFloat("Health");
                if (Float.isFinite(hp) && hp > 0) setHealth(Math.min(getMaxHealth(), hp));
            }
        }
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        setFromBucket(true);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null || held.getItem() != Items.water_bucket || !isEntityAlive()) return super.interact(player);
        if (!worldObj.isRemote) {
            ItemStack bucket = saveToBucket();
            if (!player.capabilities.isCreativeMode) {
                --held.stackSize;
                if (held.stackSize <= 0) player.setCurrentItemOrArmor(0, bucket);
                else if (!player.inventory.addItemStackToInventory(bucket)) player.entityDropItem(bucket, 0);
            } else if (!player.inventory.addItemStackToInventory(bucket)) player.entityDropItem(bucket, 0);
            setDead();
            trace("BUCKET_PICKUP", "variant=" + getVariant());
        }
        return true;
    }

    public void trace(String event, String detail) {
        if (MobRewind.isDebugMode() && ticksExisted <= 1200
            && hasCustomNameTag()
            && getCustomNameTag().startsWith("LobsterTrace"))
            MobRewind.LOG.info("[LOBSTER17] {} id={} tick={} {}", event, getEntityId(), ticksExisted, detail);
    }

    private final class BottomWanderGoal extends EntityAIBase {

        double x, y, z;

        BottomWanderGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (rand.nextInt(isInWater() ? 10 : 50) != 0) return false;
            if (!isInWater()) {
                net.minecraft.util.Vec3 v = net.minecraft.entity.ai.RandomPositionGenerator
                    .findRandomTarget(EntityLobster.this, 10, 7);
                if (v == null) return false;
                x = v.xCoord;
                y = v.yCoord;
                z = v.zCoord;
                return true;
            }
            for (int i = 0; i < 15; i++) {
                int bx = MathHelper.floor_double(posX) + rand.nextInt(5) - 2,
                    bz = MathHelper.floor_double(posZ) + rand.nextInt(5) - 2, by = MathHelper.floor_double(posY) + 3;
                while (by > 1 && worldObj.blockExists(bx, by, bz)
                    && (worldObj.isAirBlock(bx, by, bz) || worldObj.getBlock(bx, by, bz)
                        .getMaterial() == Material.water))
                    --by;
                if (worldObj.getBlock(bx, by, bz)
                    .isNormalCube()
                    && worldObj.getBlock(bx, by + 1, bz)
                        .getMaterial() == Material.water) {
                    x = bx + .5;
                    y = by + 1;
                    z = bz + .5;
                    return true;
                }
            }
            return false;
        }

        @Override
        public void startExecuting() {
            getNavigator().tryMoveToXYZ(x, y, z, 1);
        }

        @Override
        public boolean continueExecuting() {
            return !getNavigator().noPath();
        }

        @Override
        public void resetTask() {
            getNavigator().clearPathEntity();
        }
    }

    private final class FindWaterGoal extends EntityAIBase {

        int x, y, z;

        FindWaterGoal() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (isInWater()) return false;
            double best = Double.MAX_VALUE;
            boolean found = false;
            int ox = MathHelper.floor_double(posX), oy = MathHelper.floor_double(posY),
                oz = MathHelper.floor_double(posZ);
            for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) for (int dy = -3; dy <= 1; dy++) {
                int bx = ox + dx, by = oy + dy, bz = oz + dz;
                double distance = dx * dx + dy * dy + dz * dz;
                if (distance < best && worldObj.blockExists(bx, by, bz)
                    && worldObj.getBlock(bx, by, bz)
                        .getMaterial() == Material.water) {
                    best = distance;
                    found = true;
                    x = bx;
                    y = by;
                    z = bz;
                }
            }
            return found;
        }

        @Override
        public void startExecuting() {
            getNavigator().tryMoveToXYZ(x + .5, y, z + .5, 1);
        }

        @Override
        public boolean continueExecuting() {
            return !isInWater() && !getNavigator().noPath();
        }

        @Override
        public void resetTask() {
            getNavigator().clearPathEntity();
        }
    }
}

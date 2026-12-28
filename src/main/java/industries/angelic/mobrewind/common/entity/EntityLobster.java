/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFindWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeaveWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.BottomFeederAIWander;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Ground;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.lobster.LobsterRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Bottom-walking, bucketable arthropod. Watchers20=int variant,21=int attack ticks,22=byte from bucket. */
public final class EntityLobster extends EntityWaterMob implements SemiAquatic {

    /** It sinks and walks the bottom, on land as in water, as Alex's Mobs' semi-aquatic navigator has it. */
    private static final NavProfile NAV = NavProfile.of(
        Ground.walker()
            .sinking(true));

    /** Alex's Mobs' {@code registerGoals}, line for line on Behavioral. */
    public static final Behavior<EntityLobster> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityLobster>targetSelector()
                    .add(1, "hurtByTarget", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    .build(),
                ModernGoals.<EntityLobster>goalSelector()
                    .add(1, "findWater", p -> new AnimalAIFindWater<>(p, NAV))
                    .add(1, "leaveWater", p -> new AnimalAILeaveWater<>(p, NAV))
                    .add(3, "bottomFeederWander", p -> new BottomFeederAIWander<>(p, NAV, 1.0D, 10, 50))
                    .add(4, "randomLookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .add(5, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                    .build(),
                ModernGoals.controls()))
        .walk(WalkProfile.NATURAL.sinking())
        .build();

    public float attackProgress, prevAttackProgress;
    private int attackCooldown;

    public EntityLobster(World world) {
        super(world);
        setSize(.7F, .4F);
        stepHeight = .6F;
    }

    @Override
    public boolean shouldEnterWater() {
        return true;
    }

    @Override
    public boolean shouldLeaveWater() {
        return false;
    }

    @Override
    public boolean shouldStopMoving() {
        return false;
    }

    @Override
    public int getWaterSearchRange() {
        return 5;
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
            // A single bounded step jump; never repeatedly multiply an already airborne impulse. Alex's Mobs' .72,
            // once, tops out a hair under a block in water's drag, so it would hop at a step forever.
            if (isJumping && onGround && isCollidedHorizontally) {
                motionX *= 1.4;
                motionY = .8;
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

    /** Its walk target value: the bottom of water first, for its random walks. */
    @Override
    public float getBlockPathWeight(int x, int y, int z) {
        return !worldObj.getBlock(x, y - 1, z)
            .getMaterial()
            .isLiquid()
            && worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water ? 10.0F : super.getBlockPathWeight(x, y, z);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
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
}

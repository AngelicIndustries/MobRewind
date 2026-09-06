/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.mimicube.MimicubeRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.MimicubeMoveHelper;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class EntityMimicube extends EntityMob implements IModernKnockbackEntity {

    private static final int ATTACK = 20, OFFHAND = 21, EATING = 22;
    public float squishAmount, squishFactor, prevSquishFactor;
    public float leftSwapProgress, prevLeftSwapProgress, rightSwapProgress, prevRightSwapProgress;
    public float helmetSwapProgress, prevHelmetSwapProgress, attackProgress, prevAttackProgress;
    private boolean wasOnGround;
    private int eatingTicks;
    private final MeleeGoal melee = new MeleeGoal();
    private final RangedGoal ranged = new RangedGoal();
    private final MimicubeMoveHelper movement;

    public EntityMimicube(World world) {
        super(world);
        setSize(.9F, .9F);
        stepHeight = .6F;
        experienceValue = 5;
        movement = new MimicubeMoveHelper(this);
        ((AccessorEntityLiving) this).mobrewind$setMoveHelper(movement);
        ((AccessorEntityLiving) this).mobrewind$setNavigator(new PathNavigate(this, world) {

            @Override
            public boolean tryMoveToXYZ(double x, double y, double z, double speed) {
                movement.setMoveTo(x, y, z, speed);
                return true;
            }

            @Override
            public boolean tryMoveToEntityLiving(Entity e, double speed) {
                return tryMoveToXYZ(e.posX, e.posY, e.posZ, speed);
            }

            @Override
            public void onUpdateNavigation() {}
        });
        tasks.addTask(1, new WanderGoal());
        tasks.addTask(2, new EntityAIWatchClosest(this, EntityPlayer.class, 8));
        tasks.addTask(2, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 10, true));
        targetTasks.addTask(3, new EntityAINearestAttackableTarget(this, EntityVillager.class, 10, true));
        setCombatTask();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(ATTACK, 0);
        dataWatcher.addObjectByDataType(OFFHAND, 5);
        dataWatcher.addObject(EATING, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.45F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void knockBack(Entity attacker, float damage, double x, double z) {
        ModernKnockback.apply(this, -x, -z, .4);
    }

    @Override
    public void mobrewind$applyBonusKnockback(double x, double z) {
        ModernKnockback.bonus(this, x, z);
    }

    @Override
    protected void setBeenAttacked() {
        velocityChanged = true;
    }

    @Override
    protected void jump() {
        motionY = .42F;
        if (isPotionActive(net.minecraft.potion.Potion.jump))
            motionY += (getActivePotionEffect(net.minecraft.potion.Potion.jump).getAmplifier() + 1) * .1F;
        isAirBorne = true;
        net.minecraftforge.common.ForgeHooks.onLivingJump(this);
    }

    @Override
    public void setCanPickUpLoot(boolean value) {
        super.setCanPickUpLoot(false);
    }

    @Override
    protected void dropEquipment(boolean player, int looting) {}

    @Override
    protected void dropFewItems(boolean player, int looting) {
        if (rand.nextInt(3) == 2) entityDropItem(new ItemStack(ModItems.MIMICREAM), 0);
    }

    @Override
    public boolean getCanSpawnHere() {
        return worldObj.difficultySetting != EnumDifficulty.PEACEFUL
            && (MobConfig.mimicubeSpawnRolls <= 1 || rand.nextInt(MobConfig.mimicubeSpawnRolls) == 0)
            && worldObj
                .getBlock(
                    MathHelper.floor_double(posX),
                    MathHelper.floor_double(boundingBox.minY) - 1,
                    MathHelper.floor_double(posZ))
                .isNormalCube()
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.mimicube.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    public ItemStack getOffhandItem() {
        return dataWatcher.getWatchableObjectItemStack(OFFHAND);
    }

    public void setOffhandItem(ItemStack stack) {
        ItemStack value = valid(stack);
        if (!sameItem(value, getOffhandItem())) swap((byte) 47);
        dataWatcher.updateObject(OFFHAND, value);
    }

    private static ItemStack valid(ItemStack s) {
        if (s == null || s.getItem() == null || s.stackSize <= 0) return null;
        ItemStack copy = s.copy();
        copy.stackSize = Math.min(copy.stackSize, copy.getMaxStackSize());
        return copy;
    }

    private static boolean sameItem(ItemStack a, ItemStack b) {
        return a == null ? b == null : b != null && a.getItem() == b.getItem();
    }

    public static ItemStack mimicStack(ItemStack s) {
        ItemStack copy = valid(s);
        if (copy != null && copy.isItemStackDamageable()) copy.setItemDamage(copy.getMaxDamage());
        return copy;
    }

    @Override
    public void setCurrentItemOrArmor(int slot, ItemStack stack) {
        if (slot < 0 || slot > 4) return;
        ItemStack value = valid(stack);
        if ((slot == 0 || slot == 4) && !sameItem(value, getEquipmentInSlot(slot))) swap((byte) (slot == 4 ? 45 : 46));
        super.setCurrentItemOrArmor(slot, value);
        if (slot == 0 && melee != null) setCombatTask();
    }

    private void swap(byte status) {
        if (status == 45) helmetSwapProgress = 5;
        if (status == 46) rightSwapProgress = 5;
        if (status == 47) leftSwapProgress = 5;
        if (!worldObj.isRemote) worldObj.setEntityState(this, status);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void handleHealthUpdate(byte status) {
        if (status >= 45 && status <= 47) swap(status);
        else super.handleHealthUpdate(status);
    }

    public boolean shouldShoot() {
        return MimicubeRegistry.weapon(getHeldItem()) != null;
    }

    public void setCombatTask() {
        if (worldObj == null || worldObj.isRemote) return;
        tasks.removeTask(melee);
        tasks.removeTask(ranged);
        tasks.addTask(4, shouldShoot() ? ranged : melee);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (worldObj.isRemote || isEntityInvulnerable() || amount <= 0) return false;
        if (blocksDamage(source)) {
            net.minecraftforge.common.ForgeHooks.onLivingAttack(this, source, amount);
            return false;
        }
        EntityLivingBase attacker = source.getEntity() instanceof EntityLivingBase
            ? (EntityLivingBase) source.getEntity()
            : null;
        ItemStack helmet = attacker == null ? null : mimicStack(attacker.getEquipmentInSlot(4));
        ItemStack main = attacker == null ? null : mimicStack(attacker.getHeldItem());
        ItemStack off = attacker == null ? null : mimicStack(MimicubeRegistry.offhand(attacker));
        float before = getHealth() + getAbsorptionAmount();
        boolean accepted = super.attackEntityFrom(source, amount);
        if (accepted && before > getHealth() + getAbsorptionAmount()) {
            if (helmet != null) setCurrentItemOrArmor(4, helmet);
            if (main != null) setCurrentItemOrArmor(0, main);
            if (off != null) setOffhandItem(off);
            trace("COPY");
        }
        return accepted;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (worldObj.isRemote) return false;
        dataWatcher.updateObject(ATTACK, 5);
        return true;
    }

    public boolean isBlocking() {
        return MimicubeRegistry.isShield(getHeldItem()) || MimicubeRegistry.isShield(getOffhandItem());
    }

    private boolean blocksDamage(DamageSource source) {
        if (source.isUnblockable() || !isBlocking()) return false;
        Entity incoming = source.getSourceOfDamage();
        if (incoming == null) return false;
        double dx = incoming.posX - posX, dz = incoming.posZ - posZ;
        double yaw = Math.toRadians(rotationYaw);
        return dx * -Math.sin(yaw) + dz * Math.cos(yaw) > 0;
    }

    @Override
    public void onUpdate() {
        prevSquishFactor = squishFactor;
        prevLeftSwapProgress = leftSwapProgress;
        prevRightSwapProgress = rightSwapProgress;
        prevHelmetSwapProgress = helmetSwapProgress;
        prevAttackProgress = attackProgress;
        super.onUpdate();
        squishFactor += (squishAmount - squishFactor) * .5F;
        leftSwapProgress = Math.max(0, leftSwapProgress - .5F);
        rightSwapProgress = Math.max(0, rightSwapProgress - .5F);
        helmetSwapProgress = Math.max(0, helmetSwapProgress - .5F);
        if (onGround && !wasOnGround) {
            squishAmount = -.35F;
            if (worldObj.isRemote) for (int i = 0; i < 8; i++) {
                float angle = rand.nextFloat() * (float) Math.PI * 2, r = .25F + rand.nextFloat() * .25F;
                worldObj.spawnParticle(
                    "iconcrack_" + Item.getIdFromItem(ModItems.MIMICREAM),
                    posX + Math.sin(angle) * r,
                    posY,
                    posZ + Math.cos(angle) * r,
                    0,
                    0,
                    0);
            }
            else playSound(
                "mobrewind:entity.mimicube.jump",
                1,
                ((rand.nextFloat() - rand.nextFloat()) * .2F + 1) / .8F);
        } else if (!onGround && wasOnGround) squishAmount = 2;
        wasOnGround = onGround;
        squishAmount *= .6F;
        if (isInWater()) motionY += .05;
        int attack = dataWatcher.getWatchableObjectInt(ATTACK);
        attackProgress = MathHelper.clamp_float(attackProgress + (attack > 0 ? 1 : -1), 0, 3);
        if (!worldObj.isRemote) {
            eat();
            EntityLivingBase target = getAttackTarget();
            if (target != null && target.isEntityAlive() && getDistanceSqToEntity(target) < 144) {
                movement.setMoveTo(target.posX, target.posY, target.posZ, movement.getSpeed());
                wasOnGround = true;
            }
            if (attack > 0) {
                if (attack == 2 && target != null
                    && target.isEntityAlive()
                    && getDistanceSqToEntity(target) < 2.3 * 2.3
                    && canEntityBeSeen(target)) {
                    super.attackEntityAsMob(target);
                    trace("MELEE");
                }
                dataWatcher.updateObject(ATTACK, attack - 1);
            }
            if (ticksExisted % 20 == 0) trace("TICK");
        } else if (dataWatcher.getWatchableObjectByte(EATING) != 0) {
            ItemStack food = dataWatcher.getWatchableObjectByte(EATING) == 2 ? getOffhandItem() : getHeldItem();
            if (food != null) for (int i = 0; i < 3; i++) worldObj.spawnParticle(
                "iconcrack_" + Item.getIdFromItem(food.getItem()) + "_" + food.getItemDamage(),
                posX + (rand.nextFloat() - .5) * width,
                posY + height * (.5 + rand.nextFloat() * .5),
                posZ + (rand.nextFloat() - .5) * width,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02);
        }
    }

    private void eat() {
        ItemStack off = getOffhandItem(), main = getHeldItem();
        int slot = getHealth() >= getMaxHealth() ? 0 : edible(off) ? 2 : edible(main) ? 1 : 0;
        dataWatcher.updateObject(EATING, (byte) slot);
        if (slot == 0) {
            eatingTicks = 0;
            return;
        }
        if (eatingTicks % 6 == 0) playSound("random.eat", 1, 1);
        if (++eatingTicks >= 100) {
            ItemStack food = (slot == 2 ? off : main).copy();
            food.stackSize--;
            if (slot == 2) setOffhandItem(food);
            else setCurrentItemOrArmor(0, food);
            heal(5);
            eatingTicks = 0;
            playSound("random.burp", 1, 1);
            trace("EAT");
        }
    }

    private static boolean edible(ItemStack s) {
        return s != null && s.stackSize > 0 && s.getItem() instanceof ItemFood;
    }

    public int getEatingTicks() {
        return eatingTicks;
    }

    public int getAttackTicks() {
        return dataWatcher.getWatchableObjectInt(ATTACK);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        if (getOffhandItem() != null) n.setTag("MimicubeOffhand", getOffhandItem().writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setOffhandItem(
            n.hasKey("MimicubeOffhand", 10) ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("MimicubeOffhand"))
                : null);
        for (int i = 0; i < 5; i++) super.setCurrentItemOrArmor(i, valid(getEquipmentInSlot(i)));
        super.setCanPickUpLoot(false);
        eatingTicks = 0;
        dataWatcher.updateObject(ATTACK, 0);
        dataWatcher.updateObject(EATING, (byte) 0);
        leftSwapProgress = rightSwapProgress = helmetSwapProgress = 0;
        setCombatTask();
    }

    public void shootArrow(EntityLivingBase target, float power) {
        if (worldObj.isRemote || !canEntityBeSeen(target)) return;
        EntityArrow arrow = new EntityArrow(worldObj);
        arrow.shootingEntity = this;
        arrow.setPosition(posX, posY + getEyeHeight() - .10000000149011612, posZ);
        java.util.Random projectileRandom = ((org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntity) arrow)
            .mobrewind$getRandom();
        arrow.setDamage(
            ModernProjectileMath.arrowDamage(projectileRandom, power, worldObj.difficultySetting.getDifficultyId()));
        double dx = target.posX - posX, dz = target.posZ - posZ;
        double dy = target.boundingBox.minY + target.height / 3 - arrow.posY;
        Vec3 velocity = ModernProjectileMath.shoot(
            projectileRandom,
            dx,
            dy + Math.sqrt(dx * dx + dz * dz) * (double) .2F,
            dz,
            1.6F,
            14 - worldObj.difficultySetting.getDifficultyId() * 4);
        arrow.motionX = velocity.xCoord;
        arrow.motionY = velocity.yCoord;
        arrow.motionZ = velocity.zCoord;
        arrow.prevRotationYaw = arrow.rotationYaw = (float) Math.toDegrees(Math.atan2(arrow.motionX, arrow.motionZ));
        arrow.prevRotationPitch = arrow.rotationPitch = (float) Math.toDegrees(
            Math.atan2(arrow.motionY, Math.sqrt(arrow.motionX * arrow.motionX + arrow.motionZ * arrow.motionZ)));
        int p = EnchantmentHelper.getEnchantmentLevel(Enchantment.power.effectId, getHeldItem());
        if (p > 0) arrow.setDamage(arrow.getDamage() + p * .5 + .5);
        arrow.setKnockbackStrength(EnchantmentHelper.getEnchantmentLevel(Enchantment.punch.effectId, getHeldItem()));
        if (EnchantmentHelper.getEnchantmentLevel(Enchantment.flame.effectId, getHeldItem()) > 0) arrow.setFire(100);
        arrow.canBePickedUp = 0;
        worldObj.spawnEntityInWorld(arrow);
        playSound("random.bow", 1, 1 / (rand.nextFloat() * .4F + .8F));
        trace("SHOOT");
    }

    private void trace(String event) {
        if (MobRewind.isDebugMode() && getCustomNameTag().startsWith("MimicubeTrace")) MobRewind.LOG.info(
            "[MimicubeTrace] {} id={} tick={} pos={},{},{} motion={},{},{} yaw={} ground={} target={} ranged={} attack={} eating={} hp={}",
            event,
            getEntityId(),
            ticksExisted,
            posX,
            posY,
            posZ,
            motionX,
            motionY,
            motionZ,
            rotationYaw,
            onGround,
            getAttackTarget() == null ? -1 : getAttackTarget().getEntityId(),
            shouldShoot(),
            getAttackTicks(),
            eatingTicks,
            getHealth());
    }

    private final class WanderGoal extends EntityAIBase {

        private Vec3 point;

        WanderGoal() {
            setMutexBits(1);
        }

        public boolean shouldExecute() {
            if (entityAge >= 100 || rand.nextInt(60) != 0) return false;
            point = RandomPositionGenerator.findRandomTarget(EntityMimicube.this, 10, 7);
            return point != null;
        }

        public boolean continueExecuting() {
            return false;
        }

        public void startExecuting() {
            movement.setMoveTo(point.xCoord, point.yCoord, point.zCoord, 1);
        }
    }

    private final class MeleeGoal extends EntityAIBase {

        private int cooldown;

        MeleeGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            return !shouldShoot() && getAttackTarget() != null && getAttackTarget().isEntityAlive();
        }

        public void updateTask() {
            EntityLivingBase t = getAttackTarget();
            getLookHelper().setLookPositionWithEntity(t, 30, 30);
            getNavigator().tryMoveToEntityLiving(t, 1.2);
            if (cooldown > 0) cooldown--;
            if (cooldown == 0 && getDistanceSqToEntity(t) <= width * 2 * width * 2 + t.width && canEntityBeSeen(t)) {
                cooldown = 20;
                attackEntityAsMob(t);
            }
        }
    }

    private final class RangedGoal extends EntityAIBase {

        private int seeTime, attackTime = -1, strafeTime = -1, drawTicks, crossbowCooldown;
        private boolean using, clockwise, backwards;

        RangedGoal() {
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            return shouldShoot() && getAttackTarget() != null && getAttackTarget().isEntityAlive();
        }

        public void resetTask() {
            seeTime = drawTicks = 0;
            attackTime = -1;
            using = false;
        }

        public void updateTask() {
            if (using) drawTicks++;
            if ((ticksExisted & 1) != 0) return;
            EntityLivingBase t = getAttackTarget();
            if (t == null) return;
            if (crossbowCooldown > 0) crossbowCooldown--;
            boolean visible = canEntityBeSeen(t);
            if (visible != (seeTime > 0)) seeTime = 0;
            seeTime += visible ? 1 : -1;
            double distance = getDistanceSqToEntity(t);
            if (distance <= 225 && seeTime >= 20) {
                getNavigator().clearPathEntity();
                strafeTime++;
            } else {
                getNavigator().tryMoveToEntityLiving(t, 1);
                strafeTime = -1;
            }
            if (strafeTime >= 20) {
                if (rand.nextFloat() < .3) clockwise = !clockwise;
                if (rand.nextFloat() < .3) backwards = !backwards;
                strafeTime = 0;
            }
            if (strafeTime >= 0) {
                if (distance > 225 * .75) backwards = false;
                else if (distance < 225 * .25) backwards = true;
                movement.strafe(backwards ? -.5F : .5F, clockwise ? .5F : -.5F);
                faceEntity(t, 30, 30);
            } else getLookHelper().setLookPositionWithEntity(t, 30, 30);
            MimicubeRegistry.RangedWeapon weapon = MimicubeRegistry.weapon(getHeldItem());
            if (weapon == null) return;
            boolean crossbow = weapon.isCrossbow();
            if (using || crossbow) {
                if (!visible && seeTime < -60) {
                    using = false;
                    drawTicks = 0;
                } else if (visible && (drawTicks >= 20 || crossbow && crossbowCooldown == 0)) {
                    float power = drawTicks / 20F;
                    power = Math.min(1, (power * power + power * 2) / 3);
                    using = false;
                    drawTicks = 0;
                    weapon.shoot(EntityMimicube.this, t, power);
                    attackTime = worldObj.difficultySetting == EnumDifficulty.HARD ? 10 : 30;
                    crossbowCooldown = 20;
                }
            } else if (--attackTime <= 0 && seeTime >= -60) {
                using = true;
                drawTicks = 0;
            }
        }
    }
}

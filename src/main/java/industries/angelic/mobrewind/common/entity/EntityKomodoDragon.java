/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.Locale;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.stats.StatList;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.Follower;
import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.TameableAIFollowOwner;
import industries.angelic.behavioral.compat.alexsmobs.goal.TameableAITempt;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.RandomPos;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.SitWhenOrderedToGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.komodo.KomodoRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Ground movement keeps vanilla's single body-yaw owner; wrestling and riding supply explicit intent. */
public class EntityKomodoDragon extends EntityTameable
    implements IModernBabyGrowthAnimal, TargetsDroppedItems, Follower {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    public static final Behavior<EntityKomodoDragon> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityKomodoDragon>targetSelector()
                    .add(1, "ownerHurtBy", p -> new TargetGoals.OwnerHurtBy<>(p, NAV))
                    .add(2, "ownerHurt", p -> new TargetGoals.OwnerHurt<>(p, NAV))
                    .add(3, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    .add(4, "targetItems", p -> new CreatureAITargetItems<>(p, NAV, false))
                    .add(6, "huntKomodos", p -> new Hunt(p, 0, 50))
                    .add(7, "huntPlayers", p -> new Hunt(p, 1, 150))
                    .add(8, "huntPrey", p -> new Hunt(p, 2, 180))
                    .build(),
                ModernGoals.<EntityKomodoDragon>goalSelector()
                    .add(0, "ridden", Ridden::new)
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "sit", p -> new SitWhenOrderedToGoal<>(p, NAV))
                    .add(2, "melee", p -> new MeleeAttackGoal<>(p, NAV, 2.0D, false))
                    .add(3, "followOwner", p -> new TameableAIFollowOwner<>(p, NAV, 1.2D, 6.0F, 3.0F, false))
                    .add(4, "jostle", Jostle::new)
                    .add(
                        5,
                        "tempt",
                        p -> ModernGoals.onlyWhile(
                            mob -> !mob.isTamed(),
                            new TameableAITempt<>(p, NAV, 1.1D, KomodoRegistry::isTamingFood, false)))
                    .add(5, "fleeAdult", FleeAdult::new)
                    .add(6, "breed", Breed::new)
                    .add(
                        6,
                        "stroll",
                        p -> ModernGoals.onlyWhile(
                            mob -> mob.freeToWander() && mob.jostlingPartner == null,
                            new RandomStrollGoal<>(p, NAV, 1.0D, 50)))
                    .add(7, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                    .add(8, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(mob -> mob.riddenByEntity instanceof EntityPlayer)))
        .walk(WalkProfile.NATURAL)
        .build();

    private static final int COMMAND = 20, FLAGS = 21, ANGLE = 22;
    public float prevJostleAngle, prevJostleProgress, jostleProgress, prevSitProgress, sitProgress;
    public int slaughterCooldown, timeUntilSpit = 24000 + rand.nextInt(12000), jostleCooldown = 100 + rand.nextInt(40),
        jostleTimer;
    private int riderAttackCooldown;
    private float nextJostleAngle;
    private EntityKomodoDragon jostlingPartner;
    private boolean jostleDirection, forceJostle;

    public EntityKomodoDragon(World world) {
        super(world);
        setSize(1.9F, .9F);
        stepHeight = .6F;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(COMMAND, 0);
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(ANGLE, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(4);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.23);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(COMMAND);
    }

    public void setCommand(int value) {
        dataWatcher.updateObject(COMMAND, MathHelper.clamp_int(value, 0, 2));
        setSitting(value == 2 && riddenByEntity == null);
    }

    public boolean isSaddled() {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & 1) != 0;
    }

    public void setSaddled(boolean value) {
        flag(1, value);
    }

    public boolean isJostling() {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & 2) != 0;
    }

    public void setJostling(boolean value) {
        flag(2, value);
        setScaleForAge(isChild());
    }

    private void flag(int bit, boolean value) {
        int flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? flags | bit : flags & ~bit));
    }

    public float getJostleAngle() {
        return dataWatcher.getWatchableObjectFloat(ANGLE);
    }

    public void setJostleAngle(float value) {
        dataWatcher.updateObject(ANGLE, MathHelper.clamp_float(value, -10, 10));
    }

    public EntityKomodoDragon getJostlingPartner() {
        return jostlingPartner;
    }

    public boolean isMaid() {
        String n = MobNameVariants.strip(getCommandSenderName());
        return n != null && (n.toLowerCase(Locale.ROOT)
            .contains("maid")
            || n.toLowerCase(Locale.ROOT)
                .contains("coda"));
    }

    @Override
    public void setScaleForAge(boolean child) {
        boolean standing = !child && isJostling();
        double oldX = posX, oldY = posY, oldZ = posZ;
        setSize(standing ? 1.35F : 1.9F, standing ? 1.85F : .9F);
        super.setScaleForAge(child);
        // Entity.setSize anchors minX/minZ and moves growing bodies diagonally; modern resizing is centered.
        setPosition(oldX, oldY, oldZ);
    }

    public boolean isOwner(EntityLivingBase e) {
        return e != null && isTamed()
            && e.getUniqueID()
                .toString()
                .equals(func_152113_b());
    }

    @Override
    public boolean func_152114_e(EntityLivingBase e) {
        return isOwner(e);
    }

    @Override
    public boolean isOnSameTeam(EntityLivingBase e) {
        if (isTamed() && (isOwner(e) || e instanceof EntityTameable && ((EntityTameable) e).isTamed()
            && !func_152113_b().isEmpty()
            && func_152113_b().equals(((EntityTameable) e).func_152113_b()))) return true;
        return super.isOnSameTeam(e);
    }

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) {
        return !isOnSameTeam(target);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || (!isChild() || slaughterCooldown > 0) && riddenByEntity == null && !isOnSameTeam(target))
            super.setAttackTarget(target);
    }

    @Override
    public boolean isPotionApplicable(PotionEffect effect) {
        return effect.getPotionID() != Potion.poison.id && super.isPotionApplicable(effect);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (isEntityInvulnerable()) return false;
        setSitting(false);
        Entity attacker = source.getEntity();
        if (isTamed() && attacker != null
            && !(attacker instanceof EntityPlayer)
            && !(attacker instanceof EntityArrow)
            && !(source.getSourceOfDamage() instanceof EntityArrow)) amount = (amount + 1) / 3;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (worldObj.isRemote || !(target instanceof EntityLivingBase)
            || !target.isEntityAlive()
            || isOnSameTeam((EntityLivingBase) target)
            || !canEntityBeSeen(target)) return false;
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        EntityLivingBase living = (EntityLivingBase) target;
        float before = living.getHealth() + living.getAbsorptionAmount();
        boolean hit = target.attackEntityFrom(DamageSource.causeMobDamage(this), damage)
            && living.getHealth() + living.getAbsorptionAmount() < before;
        if (hit) {
            int seconds = worldObj.difficultySetting.getDifficultyId() == 3 ? 20
                : worldObj.difficultySetting.getDifficultyId() == 2 ? 10 : 5;
            ((EntityLivingBase) target).addPotionEffect(new PotionEffect(Potion.poison.id, 20 * seconds, 0));
            setLastAttacker(target);
        }
        trace("BITE", "accepted=" + hit + " target=" + target.getEntityId());
        return hit;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && KomodoRegistry.isBreedingFood(stack);
    }

    @Override
    public EntityKomodoDragon createChild(EntityAgeable mate) {
        return new EntityKomodoDragon(worldObj);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other instanceof EntityKomodoDragon && other != this
            && isTamed()
            && ((EntityKomodoDragon) other).isTamed()
            && isInLove()
            && other.isInLove();
    }

    private static void consume(EntityPlayer player, ItemStack stack, int amount) {
        if (!player.capabilities.isCreativeMode) {
            stack.stackSize -= amount;
            if (stack.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        }
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() == ModItems.KOMODO_DRAGON_SPAWN_EGG) return held.getItem()
            .itemInteractionForEntity(held, player, this);
        if (held != null && held.getItem() == Items.name_tag) return false;
        if (held != null && KomodoRegistry.isTamingFood(held)) {
            if (!isTamed()) {
                if (!worldObj.isRemote) {
                    int count = held.stackSize;
                    boolean tame = count > 58 + rand.nextInt(16);
                    consume(player, held, count);
                    if (tame) {
                        setTamed(true);
                        func_152115_b(
                            player.getUniqueID()
                                .toString());
                        setAttackTarget(null);
                    }
                    worldObj.setEntityState(this, (byte) (tame ? 7 : 6));
                    trace("TAME", "count=" + count + " accepted=" + tame);
                }
                return true;
            }
            if (getHealth() < getMaxHealth()) {
                if (!worldObj.isRemote) {
                    consume(player, held, 1);
                    heal(10);
                }
                return true;
            }
        }
        if (super.interact(player)) return true;
        if (!isOwner(player)) return false;
        if (worldObj.isRemote) return true;
        if (held != null && held.getItem() == Items.saddle && !isSaddled()) {
            consume(player, held, 1);
            setSaddled(true);
            return true;
        }
        if (held != null && held.getItem() == Items.shears && isSaddled()) {
            setSaddled(false);
            dropItem(Items.saddle, 1);
            return true;
        }
        if (!player.isSneaking() && !isChild() && isSaddled() && riddenByEntity == null) {
            player.mountEntity(this);
            endJostle(false);
            setSitting(false);
            setAttackTarget(null);
            return true;
        }
        setCommand((getCommand() + 1) % 3);
        player.addChatMessage(
            new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
        return true;
    }

    @Override
    public void onLivingUpdate() {
        prevJostleAngle = getJostleAngle();
        if (!worldObj.isRemote) setSitting(getCommand() == 2 && riddenByEntity == null);
        super.onLivingUpdate();
        prevSitProgress = sitProgress;
        prevJostleProgress = jostleProgress;
        sitProgress = MathHelper.clamp_float(sitProgress + (isSitting() ? 1 : -1), 0, 5);
        jostleProgress = MathHelper.clamp_float(jostleProgress + (isJostling() ? 1 : -1), 0, 5);
        setScaleForAge(isChild());
        if (!worldObj.isRemote) {
            if (slaughterCooldown > 0) --slaughterCooldown;
            if (jostleCooldown > 0) --jostleCooldown;
            if (riderAttackCooldown > 0) --riderAttackCooldown;
            if (isEntityAlive() && !isChild() && --timeUntilSpit <= 0) {
                dropItem(ModItems.KOMODO_SPIT, 1);
                timeUntilSpit = 24000 + rand.nextInt(12000);
                trace("SPIT", "next=" + timeUntilSpit);
            }
            setJostleAngle(getJostleAngle() + Math.signum(nextJostleAngle - getJostleAngle()));
            if (riddenByEntity instanceof EntityPlayer) {
                EntityLivingBase prey = ((EntityPlayer) riddenByEntity).getLastAttacker();
                if (prey != null && prey != this
                    && prey.isEntityAlive()
                    && !isOnSameTeam(prey)
                    && getDistanceToEntity(prey) < width + 3
                    && riderAttackCooldown == 0) {
                    attackEntityAsMob(prey);
                    riderAttackCooldown = 20;
                }
            }
            if (jostlingPartner != null
                && (!Entities.present(jostlingPartner) || !canJostleNow() || !jostlingPartner.canJostleNow()))
                endJostle(false);
        }
        if (ticksExisted <= 1200 && ticksExisted % 20 == 0) trace(
            "TICK",
            "pos=" + posX
                + ","
                + posY
                + ","
                + posZ
                + " yaw="
                + rotationYaw
                + " motion="
                + motionX
                + ","
                + motionY
                + ","
                + motionZ
                + " jostle="
                + isJostling()
                + " partner="
                + (jostlingPartner == null ? -1 : jostlingPartner.getEntityId())
                + " timer="
                + jostleTimer
                + " angle="
                + getJostleAngle()
                + " love="
                + isInLove()
                + " size="
                + width
                + ","
                + height);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (riddenByEntity instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) riddenByEntity;
            rotationYaw = player.rotationYaw;
            rotationPitch = player.rotationPitch * .25F;
            renderYawOffset = rotationYawHead = rotationYaw;
            stepHeight = 1;
            strafe = player.moveForward != 0 ? player.moveStrafing * .25F : 0;
            forward = player.moveForward * .5F * (player.moveForward < 0 ? .5F : 1);
            if (!worldObj.isRemote) {
                setAttackTarget(null);
                setAIMoveSpeed(
                    (float) getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue() * 2);
                super.moveEntityWithHeading(strafe, forward);
            } else {
                motionX = motionY = motionZ = 0;
                updateRemoteGait();
            }
            return;
        }
        stepHeight = .6F;
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            updateRemoteGait();
            return;
        }
        if (isInWater()) {
            double oldY = posY;
            moveFlying(strafe, forward, .02F);
            moveEntity(motionX, motionY, motionZ);
            motionX *= .98;
            motionY *= .8;
            motionZ *= .98;
            motionY -= .02;
            if (isCollidedHorizontally && isOffsetPositionInLiquid(motionX, motionY + .6 - posY + oldY, motionZ))
                motionY = .3;
            updateRemoteGait();
        } else super.moveEntityWithHeading(strafe, forward);
    }

    private void updateRemoteGait() {
        prevLimbSwingAmount = limbSwingAmount;
        double dx = posX - prevPosX, dz = posZ - prevPosZ;
        float gait = Math.min(1, MathHelper.sqrt_double(dx * dx + dz * dz) * 4);
        limbSwingAmount += (gait - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    public void updateRiderPosition() {
        if (riddenByEntity != null) riddenByEntity
            .setPosition(posX, posY + getMountedYOffset() + MobLocomotion.riderOffset(riddenByEntity), posZ);
    }

    @Override
    public double getMountedYOffset() {
        return height - .2 + .12 * Math.cos(limbSwing * .7) * .7 * Math.min(.25, limbSwingAmount);
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {}

    @Override
    protected void dropEquipment(boolean player, int looting) {
        super.dropEquipment(player, looting);
        if (isSaddled() && !worldObj.isRemote) dropItem(Items.saddle, 1);
        setSaddled(false);
    }

    @Override
    public void setDead() {
        if (!worldObj.isRemote) endJostle(false);
        super.setDead();
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:komodo_dragon_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:komodo_dragon_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.KOMODO_DRAGON_SPAWN_EGG);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.komodoDragonSpawnRolls <= 1 || rand.nextInt(MobConfig.komodoDragonSpawnRolls) == 0)
            && KomodoRegistry.isSpawnSubstrate(worldObj.getBlock(x, y - 1, z))
            && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("SpitTime", timeUntilSpit);
        tag.setInteger("KomodoCommand", getCommand());
        tag.setInteger("JostlingCooldown", jostleCooldown);
        tag.setBoolean("Saddle", isSaddled());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("SpitTime")) timeUntilSpit = Math.max(0, tag.getInteger("SpitTime"));
        setCommand(tag.getInteger("KomodoCommand"));
        jostleCooldown = Math.max(0, tag.getInteger("JostlingCooldown"));
        setSaddled(tag.getBoolean("Saddle"));
        endJostle(false);
        setScaleForAge(isChild());
    }

    private boolean freeToWander() {
        return !isSitting() && riddenByEntity == null && !isInLove() && getAttackTarget() == null;
    }

    private boolean canJostleNow() {
        return isEntityAlive() && !isChild()
            && freeToWander()
            && ridingEntity == null
            && getCommand() != 1
            && jostleCooldown == 0;
    }

    private boolean canHunt() {
        return !isChild() && freeToWander() && jostlingPartner == null;
    }

    /** Dropped food it eats when it is free to: Alex's Mobs' {@code CreatureAITargetItems}. */
    @Override
    public boolean canTargetItem(ItemStack stack) {
        return KomodoRegistry.isDroppedFood(stack) && !isSitting()
            && riddenByEntity == null
            && !isInLove()
            && getAttackTarget() == null
            && jostlingPartner == null;
    }

    @Override
    public void onGetItem(EntityItem item) {
        heal(10);
        trace("FOOD", "health=" + getHealth());
    }

    /** It follows its owner when told to. */
    @Override
    public boolean shouldFollow() {
        return getCommand() == 1 && freeToWander();
    }

    void forceJostleWith(EntityKomodoDragon other) {
        if (other == this || other == null || !canJostleNow() || !other.canJostleNow()) return;
        jostlingPartner = other;
        other.jostlingPartner = this;
        forceJostle = other.forceJostle = true;
    }

    private void endJostle(boolean cooldown) {
        EntityKomodoDragon other = jostlingPartner;
        jostlingPartner = null;
        jostleTimer = 0;
        nextJostleAngle = 0;
        forceJostle = false;
        setJostling(false);
        if (cooldown) jostleCooldown = 700 + rand.nextInt(2000);
        if (other != null && other.jostlingPartner == this) {
            other.jostlingPartner = null;
            other.jostleTimer = 0;
            other.nextJostleAngle = 0;
            other.forceJostle = false;
            other.setJostling(false);
            if (cooldown) other.jostleCooldown = 700 + other.rand.nextInt(2000);
        }
    }

    private void pushFrom(EntityKomodoDragon other, float strength) {
        if (!onGround) return;
        double dx = posX - other.posX, dz = posZ - other.posZ, len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1E-4) return;
        motionX = motionX * .5 + dx / len * strength;
        motionY = .3;
        motionZ = motionZ * .5 + dz / len * strength;
        velocityChanged = true;
    }

    private void trace(String event, String detail) {
        if (hasCustomNameTag() && getCustomNameTag().startsWith("KomodoTrace")) MobRewind.LOG.info(
            "[KomodoTrace] side={} id={} tick={} event={} {}",
            worldObj.isRemote ? "client" : "server",
            getEntityId(),
            ticksExisted,
            event,
            detail);
    }

    /** A player riding it steers it: it hunts nothing and stops any jostle. */
    private static final class Ridden extends ModernGoal<EntityKomodoDragon> {

        Ridden(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return mob.riddenByEntity instanceof EntityPlayer;
        }

        @Override
        public void start() {
            mob.endJostle(false);
            navigation().stop();
        }

        @Override
        public void tick() {
            mob.setAttackTarget(null);
        }
    }

    /**
     * Alex's Mobs' {@code KomodoDragonAIJostle}: adults with nothing else to do pair up now and then, one check in 30,
     * with another within 16 blocks, and wrestle, shoving and circling each other within 2.4 blocks, for at most 25
     * seconds; then they push apart and won't jostle for 35 seconds to two minutes. Alex's Mobs snaps it to face its
     * partner; it turns to it.
     */
    private static final class Jostle extends ModernGoal<EntityKomodoDragon> {

        private float angle;

        Jostle(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.canJostleNow()) return false;
            if (mob.jostlingPartner != null) return true;
            if (!mob.forceJostle && random().nextInt(30) != 0) return false;
            EntityKomodoDragon nearest = null;
            double best = 256;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityKomodoDragon.class, mob.boundingBox.expand(16, 16, 16))) {
                EntityKomodoDragon e = (EntityKomodoDragon) o;
                double d = mob.getDistanceSqToEntity(e);
                if (e != mob && e.canJostleNow() && e.jostlingPartner == null && d < best) {
                    nearest = e;
                    best = d;
                }
            }
            if (nearest != null) mob.forceJostleWith(nearest);
            return mob.jostlingPartner != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.canJostleNow() && mob.jostlingPartner != null && mob.jostlingPartner.canJostleNow();
        }

        @Override
        public void start() {
            mob.jostleTimer = 0;
            angle = 0;
            mob.forceJostle = false;
            mob.jostleDirection = random().nextBoolean();
            if (mob.jostlingPartner != null) mob.jostlingPartner.jostleDirection = mob.jostleDirection;
        }

        @Override
        public void stop() {
            mob.endJostle(false);
            navigation().stop();
        }

        @Override
        public void tick() {
            EntityKomodoDragon other = mob.jostlingPartner;
            if (other == null) return;
            double dx = mob.posX - other.posX, dz = mob.posZ - other.posZ, d = Math.sqrt(dx * dx + dz * dz);
            lookControl().setLookAt(other, 30, 30);
            mob.setJostling(d <= 2.4);
            if (d < 1.8) {
                navigation().stop();
                moveControl().strafe(-.5F, 0, other);
            } else if (d > 2.4) navigation().moveTo(other, 1);
            else {
                navigation().stop();
                angle += mob.jostleDirection ? 1 : -1;
                if (angle >= 10) mob.jostleDirection = false;
                if (angle <= -10) mob.jostleDirection = true;
                moveControl().strafe(random().nextFloat() - .5F, mob.jostleDirection ? -.4F : .4F, other);
                if (random().nextInt(15) == 0) mob.pushFrom(other, .1F);
                mob.nextJostleAngle = angle;
                ++mob.jostleTimer;
                ++other.jostleTimer;
                if (mob.jostleTimer > 500 || Math.abs(mob.posY - other.posY) > 2) {
                    mob.pushFrom(other, .4F);
                    other.pushFrom(mob, .4F);
                    mob.trace("JOSTLE_END", "timer=" + mob.jostleTimer);
                    mob.endJostle(true);
                }
            }
        }
    }

    /**
     * Alex's Mobs' {@code KomodoDragonAIBreed}: in love, it goes to a mate in love within 8 blocks and after three
     * seconds together has two or three young; with no mate, it has them alone after six seconds, as komodo dragons
     * can.
     */
    private static final class Breed extends ModernGoal<EntityKomodoDragon> {

        private EntityKomodoDragon mate;
        private int time;

        Breed(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.isInLove() || mob.isSitting() || mob.riddenByEntity != null) return false;
            mate = null;
            double best = 64;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityKomodoDragon.class, mob.boundingBox.expand(8, 8, 8))) {
                EntityKomodoDragon e = (EntityKomodoDragon) o;
                double d = mob.getDistanceSqToEntity(e);
                if (mob.canMateWith(e) && d < best) {
                    best = d;
                    mate = e;
                }
            }
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.isInLove() && !mob.isSitting()
                && mob.riddenByEntity == null
                && time < (mate == null ? 120 : 60)
                && (mate == null || mate.isEntityAlive() && mate.isInLove());
        }

        @Override
        public void start() {
            time = 0;
        }

        @Override
        public void stop() {
            time = 0;
            mate = null;
            navigation().stop();
        }

        @Override
        public void tick() {
            time++;
            if (mate != null) {
                lookControl().setLookAt(mate, 10, 30);
                navigation().moveTo(mate, 1);
            } else navigation().stop();
            if (time >= (mate == null ? 120 : 60) && (mate == null || mob.getDistanceSqToEntity(mate) < 9))
                mob.spawnBabies(mate == null ? mob : mate);
        }
    }

    int spawnBabies(EntityKomodoDragon mate) {
        if (worldObj.isRemote || !isInLove() || !mate.isInLove()) return 0;
        int count = 2 + rand.nextInt(2), spawned = 0;
        EntityPlayer breeder = func_146083_cb() != null ? func_146083_cb() : mate.func_146083_cb();
        for (int i = 0; i < count; i++) {
            EntityKomodoDragon baby = createChild(mate);
            baby.setGrowingAge(-24000);
            baby.setLocationAndAngles(posX, posY, posZ, 0, 0);
            if (worldObj.spawnEntityInWorld(baby)) {
                spawned++;
                if (worldObj.getGameRules()
                    .getGameRuleBooleanValue("doMobLoot"))
                    worldObj.spawnEntityInWorld(new EntityXPOrb(worldObj, posX, posY, posZ, 1 + rand.nextInt(7)));
            }
        }
        if (spawned > 0) {
            setGrowingAge(6000);
            mate.setGrowingAge(6000);
            resetInLove();
            mate.resetInLove();
            slaughterCooldown = 200;
            worldObj.setEntityState(this, (byte) 18);
            if (breeder != null) breeder.triggerAchievement(StatList.field_151186_x);
        }
        trace("BREED", "paired=" + (mate != this) + " spawned=" + spawned);
        return spawned;
    }

    /**
     * Its three {@code NearestAttackableTargetGoal}s, as Mob Rewind's searched them: hurt or young komodo dragons
     * within 16 blocks (one check in 50), players (one in 150) and what the komodo registry calls prey (one in 180,
     * seen or not), while it is free to hunt.
     */
    private static final class Hunt extends ModernGoal<EntityKomodoDragon> {

        private final int kind, chance;
        private EntityLivingBase prey;

        Hunt(String path, int kind, int chance) {
            super(path, NAV);
            this.kind = kind;
            this.chance = chance;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        private boolean candidate(EntityLivingBase e) {
            if (e == mob || !e.isEntityAlive()
                || mob.isOnSameTeam(e)
                || e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.disableDamage) return false;
            if (kind == 0)
                return e instanceof EntityKomodoDragon && (e.isChild() || e.getHealth() <= e.getMaxHealth() * .7F);
            if (kind == 1) return e instanceof EntityPlayer;
            return KomodoRegistry.isPrey(e);
        }

        @Override
        public boolean canUse() {
            if (!mob.canHunt() || random().nextInt(chance) != 0) return false;
            double best = 256;
            prey = null;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, mob.boundingBox.expand(16, kind == 2 ? 16 : 4, 16))) {
                EntityLivingBase e = (EntityLivingBase) o;
                double d = mob.getDistanceSqToEntity(e);
                if (candidate(e) && d < best && (kind == 2 || mob.canEntityBeSeen(e))) {
                    best = d;
                    prey = e;
                }
            }
            return prey != null;
        }

        @Override
        public void start() {
            mob.setAttackTarget(prey);
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.isInLove() && !mob.isSitting()
                && mob.riddenByEntity == null
                && prey != null
                && mob.getAttackTarget() == prey
                && candidate(prey)
                && mob.getDistanceSqToEntity(prey) < 1024;
        }

        @Override
        public void stop() {
            if (mob.getAttackTarget() == prey) mob.setAttackTarget(null);
            prey = null;
        }
    }

    /** Alex's Mobs' {@code AnimalAIFleeAdult}: young, it runs from an adult within about 4 blocks, as far as 32. */
    private static final class FleeAdult extends ModernGoal<EntityKomodoDragon> {

        private EntityKomodoDragon adult;
        private Vec3 away;

        FleeAdult(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isChild() || !mob.freeToWander()) return false;
            adult = null;
            double best = Double.MAX_VALUE;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityKomodoDragon.class, mob.boundingBox.expand(32, 4, 32))) {
                EntityKomodoDragon e = (EntityKomodoDragon) o;
                double d = mob.getDistanceSqToEntity(e);
                if (!e.isChild() && e.isEntityAlive() && d < best) {
                    best = d;
                    adult = e;
                }
            }
            if (adult == null || best > 19) return false;
            away = RandomPos.away(mob, navProfile(), 32, 7, RandomPos.Where.LAND, adult.posX, adult.posZ);
            return away != null && adult.getDistanceSq(away.xCoord, away.yCoord, away.zCoord) > best;
        }

        @Override
        public void start() {
            navigation().moveTo(away.xCoord, away.yCoord, away.zCoord, 1.25);
        }

        @Override
        public boolean canContinueToUse() {
            return mob.isChild() && adult != null && adult.isEntityAlive() && !navigation().isDone();
        }

        @Override
        public void stop() {
            adult = null;
            navigation().stop();
        }
    }

}

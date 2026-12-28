/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.Follower;
import industries.angelic.behavioral.compat.alexsmobs.goal.TameableAIFollowOwner;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.capuchin.CapuchinRegistry;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

public class EntityCapuchinMonkey extends EntityTameable implements IAnimatedEntity, IModernBabyGrowthAnimal, Follower {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    public static final Behavior<EntityCapuchinMonkey> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityCapuchinMonkey>targetSelector()
                    .add(2, "ownerHurtBy", p -> new TargetGoals.OwnerHurtBy<>(p, NAV))
                    .add(3, "ownerHurt", p -> new TargetGoals.OwnerHurt<>(p, NAV))
                    .add(
                        4,
                        "hurtBy",
                        p -> ModernGoals.onlyWhen(
                            mob -> !(mob.getAITarget() instanceof EntityCapuchinMonkey),
                            new TargetGoals.HurtBy<>(p, NAV, true, EntityCapuchinMonkey.class, EntityTossedItem.class)))
                    .add(5, "balloons", BalloonGoal::new)
                    .build(),
                ModernGoals.<EntityCapuchinMonkey>goalSelector()
                    .add(1, "float", p -> new FloatGoal<>(p, NAV))
                    .add(2, "sit", SitGoal::new)
                    .add(3, "melee", MeleeGoal::new)
                    .add(3, "ranged", RangedGoal::new)
                    // Alex's Mobs' CreatureAITargetItems, among the goals here so it doesn't steer beside them.
                    .add(4, "food", FoodGoal::new)
                    .add(4, "tempt", TemptGoal::new)
                    .add(6, "followOwner", p -> new TameableAIFollowOwner<>(p, NAV, 1.0D, 10.0F, 2.0F, false))
                    .add(
                        7,
                        "breed",
                        p -> ModernGoals.onlyWhile(
                            mob -> mob.ridingEntity == null && !mob.isSitting(),
                            new BreedGoal<>(p, NAV, 1.0D)))
                    .add(
                        8,
                        "stroll",
                        p -> ModernGoals
                            .onlyWhile(EntityCapuchinMonkey::free, new RandomStrollGoal<>(p, NAV, 1.0D, 60)))
                    .add(10, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 8.0F))
                    .add(10, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(mob -> mob.ridingEntity != null)))
        .walk(WalkProfile.NATURAL)
        // On its owner's head it turns with them.
        .rotationOwnedByMobWhile(mob -> mob.ridingEntity != null)
        .build();

    /** It follows its owner when told to. */
    @Override
    public boolean shouldFollow() {
        return getCommand() == 1 && free();
    }

    public static final Animation ANIMATION_THROW = Animation.create(12), ANIMATION_HEADTILT = Animation.create(15),
        ANIMATION_SCRATCH = Animation.create(20);
    private static final Animation[] ANIMATIONS = { ANIMATION_THROW, ANIMATION_SCRATCH, ANIMATION_HEADTILT };
    private static final int COMMAND = 20, VARIANT = 21, DART = 22, DART_TARGET = 23;
    public float prevSitProgress, sitProgress;
    public boolean forcedSit, attackDecision;
    private int animationTick, sittingTime, maxSitTime = 75, rideCooldown;
    private Animation animation = NO_ANIMATION;
    private EntityItem activeFood;

    public EntityCapuchinMonkey(World world) {
        super(world);
        setSize(.65F, .75F);
        stepHeight = 2;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(COMMAND, 0);
        dataWatcher.addObject(VARIANT, 0);
        dataWatcher.addObject(DART, (byte) 0);
        dataWatcher.addObject(DART_TARGET, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.4);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public int getCommand() {
        return dataWatcher.getWatchableObjectInt(COMMAND);
    }

    public void setCommand(int command) {
        dataWatcher.updateObject(COMMAND, MathHelper.clamp_int(command, 0, 2));
        forcedSit = command == 2;
        setSitting(forcedSit);
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(VARIANT);
    }

    public void setVariant(int variant) {
        dataWatcher.updateObject(VARIANT, MathHelper.clamp_int(variant, 0, 3));
    }

    public boolean hasDart() {
        return dataWatcher.getWatchableObjectByte(DART) != 0;
    }

    public void setDart(boolean dart) {
        dataWatcher.updateObject(DART, (byte) (dart ? 1 : 0));
        if (dart) attackDecision = true;
    }

    public void setDartTarget(Entity e) {
        dataWatcher.updateObject(DART_TARGET, e == null ? -1 : e.getEntityId());
        if (e instanceof EntityLivingBase) setAttackTarget((EntityLivingBase) e);
    }

    public Entity getDartTarget() {
        Entity e = hasDart() ? worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(DART_TARGET)) : null;
        return e != null && e.isEntityAlive() ? e : getAttackTarget();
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

    public boolean allied(Entity e) {
        return e == this || e instanceof EntityLivingBase && isOnSameTeam((EntityLivingBase) e);
    }

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) {
        return !allied(target);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || !allied(target)) super.setAttackTarget(target);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.inWall || isEntityInvulnerable()) return false;
        Entity attacker = source.getEntity();
        if (isTamed() && attacker != null
            && !(attacker instanceof EntityPlayer)
            && !(source.getSourceOfDamage() instanceof EntityArrow)) amount = (amount + 1) / 4;
        return super.attackEntityFrom(source, amount);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return isTamed() && CapuchinRegistry.isBreedingFood(stack);
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return other instanceof EntityCapuchinMonkey && other != this
            && isTamed()
            && ((EntityCapuchinMonkey) other).isTamed()
            && isInLove()
            && other.isInLove();
    }

    @Override
    public EntityCapuchinMonkey createChild(EntityAgeable mate) {
        EntityCapuchinMonkey baby = new EntityCapuchinMonkey(worldObj);
        baby.setVariant(getVariant());
        return baby;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        Group group = data instanceof Group ? (Group) data : new Group(rand.nextInt(4));
        setVariant(group.variant);
        if (group.count++ > 0 && rand.nextFloat() <= .05F) setGrowingAge(-24000);
        super.onSpawnWithEgg(group);
        return group;
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 8;
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.capuchinMonkeySpawnRolls <= 1 || rand.nextInt(MobConfig.capuchinMonkeySpawnRolls) == 0)
            && CapuchinRegistry.isSpawnSubstrate(worldObj.getBlock(x, y - 1, z))
            && worldObj.getBlockLightValue(x, y, z) > 8
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:capuchin_monkey_idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:capuchin_monkey_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {}

    @Override
    protected void dropEquipment(boolean recentlyHit, int looting) {
        super.dropEquipment(recentlyHit, looting);
        if (hasDart() && !worldObj.isRemote) dropItem(ModItems.ANCIENT_DART, 1);
        setDart(false);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.CAPUCHIN_MONKEY_SPAWN_EGG);
    }

    private static void consume(EntityPlayer p, ItemStack s) {
        if (!p.capabilities.isCreativeMode && --s.stackSize <= 0)
            p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
    }

    @Override
    public boolean interact(EntityPlayer p) {
        ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() == ModItems.CAPUCHIN_MONKEY_SPAWN_EGG) return held.getItem()
            .itemInteractionForEntity(held, p, this);
        if (held != null && held.getItem() == Items.name_tag) return false;
        if (CapuchinRegistry.isTamingFood(held)) {
            if (!isTamed()) {
                if (!worldObj.isRemote) {
                    consume(p, held);
                    boolean success = rand.nextInt(5) == 0;
                    if (success) {
                        setTamed(true);
                        func_152115_b(
                            p.getUniqueID()
                                .toString());
                        setAttackTarget(null);
                    }
                    worldObj.setEntityState(this, (byte) (success ? 7 : 6));
                    trace("TAME", "success=" + success);
                }
                return true;
            }
            if (!isBreedingItem(held) && getHealth() < getMaxHealth()) {
                if (!worldObj.isRemote) {
                    consume(p, held);
                    heal(5);
                }
                return true;
            }
        }
        if (super.interact(p)) return true;
        if (!isOwner(p) || CapuchinRegistry.isDroppedFood(held)) return false;
        if (worldObj.isRemote) return true;
        if (held != null && held.getItem() == ModItems.ANCIENT_DART && !hasDart()) {
            setDart(true);
            consume(p, held);
            return true;
        }
        if (held != null && held.getItem() == Items.shears && hasDart()) {
            setDart(false);
            held.damageItem(1, p);
            return true;
        }
        if (p.isSneaking() && p.riddenByEntity == null && ridingEntity == null) {
            mountEntity(p);
            rideCooldown = 20;
            attackDecision = true;
            return true;
        }
        setCommand((getCommand() + 1) % 3);
        p.addChatMessage(
            new ChatComponentTranslation("entity.mobrewind.command_" + getCommand(), getCommandSenderName()));
        return true;
    }

    @Override
    public void onLivingUpdate() {
        if (ridingEntity instanceof EntityLivingBase && isOwner((EntityLivingBase) ridingEntity)) attackDecision = true;
        super.onLivingUpdate();
        prevSitProgress = sitProgress;
        sitProgress = MathHelper.clamp_float(sitProgress + (isSitting() ? 1 : -1), 0, 10);
        stepHeight = 2;
        if (!worldObj.isRemote) {
            if (rideCooldown > 0) --rideCooldown;
            if (!forcedSit && isSitting() && ++sittingTime > maxSitTime) {
                setSitting(false);
                sittingTime = 0;
                maxSitTime = 75 + rand.nextInt(50);
            }
            if (!forcedSit && isSitting() && (getDartTarget() != null || getCommand() == 1 || isInLove()))
                setSitting(false);
            if (getAnimation() == NO_ANIMATION && !isSitting()
                && !isInLove()
                && getCommand() != 1
                && ridingEntity == null
                && rand.nextInt(1500) == 0) {
                maxSitTime = 300 + rand.nextInt(250);
                setSitting(true);
            }
            if (getAnimation() == NO_ANIMATION && rand.nextInt(300) == 0) setAnimation(ANIMATION_HEADTILT);
            if (getAnimation() == ANIMATION_SCRATCH && animationTick == 10) scratch();
            if (getAnimation() == ANIMATION_THROW && animationTick == 5) throwAtTarget();
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
        if (ticksExisted <= 1200 && ticksExisted % 20 == 0) trace(
            "TICK",
            "pos=" + posX
                + ","
                + posY
                + ","
                + posZ
                + " motion="
                + motionX
                + ","
                + motionY
                + ","
                + motionZ
                + " yaw="
                + rotationYaw
                + " ranged="
                + attackDecision
                + " dart="
                + hasDart()
                + " riding="
                + (ridingEntity == null ? -1 : ridingEntity.getEntityId())
                + " animation="
                + animationName()
                + " frame="
                + animationTick
                + " love="
                + isInLove());
    }

    @Override
    public boolean attackEntityAsMob(Entity e) {
        if (worldObj.isRemote || e == null || allied(e)) return false;
        if (getAnimation() == NO_ANIMATION) setAnimation(ANIMATION_SCRATCH);
        return true;
    }

    void scratch() {
        EntityLivingBase target = getAttackTarget();
        if (target == null || !target.isEntityAlive()
            || allied(target)
            || getDistanceSqToEntity(target) > width * 2 * width * 2 + target.width
            || !canEntityBeSeen(target)) return;
        float before = target.getHealth() + target.getAbsorptionAmount();
        boolean hit = target.attackEntityFrom(
            DamageSource.causeMobDamage(this),
            (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue())
            && target.getHealth() + target.getAbsorptionAmount() < before;
        if (hit) {
            double dx = target.posX - posX, dz = target.posZ - posZ, len = Math.sqrt(dx * dx + dz * dz);
            if (len > 1E-4) {
                target.motionX = target.motionX * .5 + dx / len;
                target.motionZ = target.motionZ * .5 + dz / len;
                target.motionY = Math.min(.4, target.motionY * .5 + .4);
                target.velocityChanged = true;
            }
            float yaw = (float) Math.toRadians(rotationYaw);
            motionX -= MathHelper.sin(yaw) * .3;
            motionZ += MathHelper.cos(yaw) * .3;
            setLastAttacker(target);
        }
        setAttackDecision(target);
        trace("SCRATCH", "accepted=" + hit + " frame=" + animationTick);
    }

    boolean throwAtTarget() {
        Entity target = getDartTarget();
        if (target == null || !target.isEntityAlive() || allied(target) || !canEntityBeSeen(target)) return false;
        double dx = target.posX + target.motionX - posX, dz = target.posZ + target.motionZ - posZ,
            dy = target.posY + target.getEyeHeight() - 1.1 - posY;
        double distance = Math.sqrt(dx * dx + dz * dz);
        EntityTossedItem projectile = new EntityTossedItem(worldObj, this);
        projectile.setDart(hasDart());
        projectile.setThrowableHeading(dx, dy + distance * .2, dz, hasDart() ? 1.15F : .75F, 8);
        boolean spawned = worldObj.spawnEntityInWorld(projectile);
        if (spawned) setAttackDecision(target);
        trace(
            "THROW",
            "frame=" + animationTick
                + " spawned="
                + spawned
                + " dart="
                + hasDart()
                + " velocity="
                + projectile.motionX
                + ","
                + projectile.motionY
                + ","
                + projectile.motionZ);
        return spawned;
    }

    public void setAttackDecision(Entity target) {
        attackDecision = target instanceof IMob || hasDart() || ridingEntity != null || !attackDecision;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (ridingEntity != null) {
            motionX = motionY = motionZ = 0;
            limbSwingAmount = prevLimbSwingAmount = 0;
            return;
        }
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            prevLimbSwingAmount = limbSwingAmount;
            double dx = posX - prevPosX, dz = posZ - prevPosZ;
            limbSwingAmount += (Math.min(1, MathHelper.sqrt_double(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
            limbSwing += limbSwingAmount;
            return;
        }
        if (isSitting()) strafe = forward = 0;
        super.moveEntityWithHeading(strafe, forward);
    }

    @Override
    public void updateRidden() {
        Entity vehicle = ridingEntity;
        if (vehicle instanceof EntityLivingBase && isOwner((EntityLivingBase) vehicle)) {
            if (!vehicle.isEntityAlive()) {
                mountEntity(null);
                return;
            }
            motionX = motionY = motionZ = 0;
            onUpdate();
            if (ridingEntity != null) {
                rotationYaw = vehicle.rotationYaw;
                rotationYawHead = renderYawOffset = ((EntityLivingBase) vehicle).rotationYawHead;
                // A player's posY is at its eyes on clients and its feet on the server; its box is the same on both.
                setPosition(vehicle.posX, vehicle.boundingBox.maxY + .1, vehicle.posZ);
                limbSwing = limbSwingAmount = prevLimbSwingAmount = 0;
                if (!worldObj.isRemote && rideCooldown == 0 && vehicle.isSneaking()) {
                    mountEntity(null);
                    attackDecision = false;
                }
            }
        } else super.updateRidden();
    }

    void eatDroppedItem(EntityItem item) {
        ItemStack stack = item.getEntityItem();
        heal(5);
        if (CapuchinRegistry.isBanana(stack) && rand.nextInt(4) == 0)
            entityDropItem(new ItemStack(ModBlocks.BANANA_PEEL), 0);
        String thrower = item.func_145800_j();
        EntityPlayer player = thrower == null ? null : worldObj.getPlayerEntityByName(thrower);
        if (!isTamed() && player != null && CapuchinRegistry.isTamingFood(stack)) {
            boolean success = rand.nextInt(5) == 0;
            if (success) {
                setTamed(true);
                func_152115_b(
                    player.getUniqueID()
                        .toString());
                setAttackTarget(null);
            }
            worldObj.setEntityState(this, (byte) (success ? 7 : 6));
        }
        if (--stack.stackSize <= 0) item.setDead();
        else item.setEntityItemStack(stack);
        trace("FOOD", "health=" + getHealth() + " tame=" + isTamed());
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("MonkeySitting", isSitting());
        tag.setBoolean("HasDart", hasDart());
        tag.setBoolean("ForcedToSit", forcedSit);
        tag.setInteger("Command", getCommand());
        tag.setInteger("Variant", getVariant());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setCommand(tag.getInteger("Command"));
        forcedSit = tag.getBoolean("ForcedToSit");
        setSitting(tag.getBoolean("MonkeySitting"));
        setDart(tag.getBoolean("HasDart"));
        setVariant(tag.getInteger("Variant"));
        setDartTarget(null);
        animation = NO_ANIMATION;
        animationTick = rideCooldown = sittingTime = 0;
    }

    @Override
    public Animation getAnimation() {
        return animation == null ? NO_ANIMATION : animation;
    }

    @Override
    public void setAnimation(Animation value) {
        if (value != getAnimation()) animationTick = 0;
        animation = value;
    }

    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int value) {
        animationTick = value;
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    private String animationName() {
        return getAnimation() == ANIMATION_THROW ? "THROW"
            : getAnimation() == ANIMATION_SCRATCH ? "SCRATCH"
                : getAnimation() == ANIMATION_HEADTILT ? "HEADTILT" : "NONE";
    }

    private boolean free() {
        return !isSitting() && ridingEntity == null && !isInLove() && getDartTarget() == null && activeFood == null;
    }

    private void trace(String event, String detail) {
        if (hasCustomNameTag() && getCustomNameTag().startsWith("CapuchinTrace")) MobRewind.LOG.info(
            "[CapuchinTrace] side={} id={} tick={} event={} {}",
            worldObj.isRemote ? "client" : "server",
            getEntityId(),
            ticksExisted,
            event,
            detail);
    }

    private static final class Group implements IEntityLivingData {

        final int variant;
        int count;

        Group(int variant) {
            this.variant = variant;
        }
    }

    private static final class SitGoal extends ModernGoal<EntityCapuchinMonkey> {

        SitGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return mob.isSitting() && mob.ridingEntity == null && !mob.isInWater();
        }

        @Override
        public void start() {
            navigation().stop();
            moveControl().stop();
        }

        @Override
        public void tick() {
            navigation().stop();
            moveControl().stop();
        }
    }

    private static final class MeleeGoal extends ModernGoal<EntityCapuchinMonkey> {

        int repath;

        MeleeGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase t = mob.getAttackTarget();
            return t != null && t.isEntityAlive()
                && !mob.allied(t)
                && !mob.attackDecision
                && !mob.isSitting()
                && mob.ridingEntity == null
                && !mob.isInLove();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void stop() {
            navigation().stop();
        }

        @Override
        public void tick() {
            EntityLivingBase t = mob.getAttackTarget();
            lookControl().setLookAt(t, 30, 30);
            if (--repath <= 0) {
                navigation().moveTo(t, 1);
                repath = 4 + random().nextInt(7);
            }
            if (mob.getDistanceSqToEntity(t) <= mob.width * 2 * mob.width * 2 + t.width && mob.canEntityBeSeen(t))
                mob.attackEntityAsMob(t);
        }
    }

    private static final class RangedGoal extends ModernGoal<EntityCapuchinMonkey> {

        int seen, strafeTime = -1;
        boolean clockwise, backward;
        double maxDistance;

        RangedGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Entity t = mob.getDartTarget();
            return t != null && t.isEntityAlive()
                && !mob.allied(t)
                && mob.attackDecision
                && !mob.isSitting()
                && !mob.isInLove();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            maxDistance = 225 * (mob.hasDart() ? 2 : 1);
        }

        @Override
        public void stop() {
            seen = 0;
            strafeTime = -1;
            navigation().stop();
            moveControl().stop();
            if (mob.getAnimation() == ANIMATION_THROW) mob.setAnimation(NO_ANIMATION);
        }

        @Override
        public void tick() {
            Entity t = mob.getDartTarget();
            if (t == null) return;
            double distance = mob.getDistanceSqToEntity(t);
            boolean visible = mob.canEntityBeSeen(t);
            if (visible != (seen > 0)) seen = 0;
            seen += visible ? 1 : -1;
            if (distance <= maxDistance && seen >= 20) {
                navigation().stop();
                strafeTime++;
            } else {
                if (mob.ridingEntity == null) navigation().moveTo(t.posX, t.posY, t.posZ, 1);
                strafeTime = -1;
            }
            if (strafeTime >= 20) {
                if (random().nextFloat() < .3) clockwise = !clockwise;
                if (random().nextFloat() < .3) backward = !backward;
                strafeTime = 0;
            }
            if (strafeTime > -1 && mob.ridingEntity == null) {
                if (distance > maxDistance * .75) backward = false;
                else if (distance < maxDistance * .25) backward = true;
                moveControl().strafe(backward ? -.5F : .5F, clockwise ? .5F : -.5F, t);
            } else lookControl().setLookAt(t, 30, 30);
            if (visible) mob.setAnimation(ANIMATION_THROW);
        }
    }

    private static final class TemptGoal extends ModernGoal<EntityCapuchinMonkey> {

        EntityPlayer player;
        double x, y, z;
        float yaw, pitch;
        int cooldown;

        TemptGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (!mob.free()) return false;
            player = mob.worldObj.getClosestPlayerToEntity(mob, 10);
            return player != null && CapuchinRegistry.isTamingFood(player.getHeldItem());
        }

        @Override
        public void start() {
            x = player.posX;
            y = player.posY;
            z = player.posZ;
            yaw = player.rotationYaw;
            pitch = player.rotationPitch;
        }

        @Override
        public boolean canContinueToUse() {
            if (player == null || !player.isEntityAlive()
                || !mob.free()
                || !CapuchinRegistry.isTamingFood(player.getHeldItem())
                || mob.getDistanceSqToEntity(player) > 100) return false;
            if (mob.getDistanceSqToEntity(player) < 36) {
                if (player.getDistanceSq(x, y, z) > .01 || Math.abs(player.rotationPitch - pitch) > 5
                    || Math.abs(MathHelper.wrapAngleTo180_float(player.rotationYaw - yaw)) > 5) return false;
            } else {
                x = player.posX;
                y = player.posY;
                z = player.posZ;
            }
            yaw = player.rotationYaw;
            pitch = player.rotationPitch;
            return true;
        }

        @Override
        public void stop() {
            player = null;
            navigation().stop();
            cooldown = 34;
        }

        @Override
        public void tick() {
            lookControl().setLookAt(player, 30, mob.getVerticalFaceSpeed());
            if (mob.getDistanceSqToEntity(player) < 6.25) {
                navigation().stop();
                if ((mob.ticksExisted & 1) == 1 && random().nextInt(14) == 0) mob.setAnimation(ANIMATION_HEADTILT);
            } else navigation().moveTo(player, 1.1);
        }
    }

    private static final class FoodGoal extends ModernGoal<EntityCapuchinMonkey> {

        EntityItem food;
        int repath;

        FoodGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean allowed() {
            return !mob.isSitting() && mob.ridingEntity == null && !mob.isInLove() && mob.getDartTarget() == null;
        }

        @Override
        public boolean canUse() {
            if (!allowed() || random().nextInt(10) != 0) return false;
            food = null;
            double best = Double.MAX_VALUE;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(
                EntityItem.class,
                AxisAlignedBB.getBoundingBox(
                    mob.posX - 8.5,
                    mob.posY - 8.5,
                    mob.posZ - 8.5,
                    mob.posX + 9.5,
                    mob.posY + 9.5,
                    mob.posZ + 9.5))) {
                EntityItem e = (EntityItem) o;
                double d = mob.getDistanceSqToEntity(e);
                if (!e.isDead && CapuchinRegistry.isDroppedFood(e.getEntityItem())
                    && d < best
                    && mob.canEntityBeSeen(e)) {
                    best = d;
                    food = e;
                }
            }
            return food != null;
        }

        @Override
        public void start() {
            mob.activeFood = food;
            repath = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return allowed() && food != null
                && !food.isDead
                && CapuchinRegistry.isDroppedFood(food.getEntityItem())
                && mob.getDistanceSqToEntity(food) < 324;
        }

        @Override
        public void stop() {
            food = mob.activeFood = null;
            navigation().stop();
        }

        @Override
        public void tick() {
            if (--repath <= 0) {
                navigation().moveTo(food.posX, food.posY, food.posZ, 1);
                repath = 10;
            }
            if (mob.getDistanceSqToEntity(food) < 2 && mob.canEntityBeSeen(food)) {
                mob.eatDroppedItem(food);
                food = mob.activeFood = null;
                navigation().stop();
            }
        }
    }

    private static final class BalloonGoal extends ModernGoal<EntityCapuchinMonkey> {

        Entity target;
        int unseen;

        BalloonGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (!mob.hasDart() || mob.isInLove()
                || mob.isSitting()
                || mob.getAttackTarget() != null
                || random().nextInt(40) != 0) return false;
            target = null;
            double best = 256;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(Entity.class, mob.boundingBox.expand(16, 16, 16))) {
                Entity e = (Entity) o;
                double d = mob.getDistanceSqToEntity(e);
                if (e.isEntityAlive() && !mob.allied(e)
                    && CapuchinRegistry.isDartTarget(e)
                    && d < best
                    && mob.canEntityBeSeen(e)) {
                    target = e;
                    best = d;
                }
            }
            return target != null;
        }

        @Override
        public void start() {
            unseen = 0;
            mob.setDartTarget(target);
            mob.attackDecision = true;
        }

        @Override
        public boolean canContinueToUse() {
            if (target == null || !target.isEntityAlive()
                || !mob.hasDart()
                || mob.isInLove()
                || mob.isSitting()
                || mob.allied(target)
                || mob.getDistanceSqToEntity(target) > 256) return false;
            if (mob.canEntityBeSeen(target)) unseen = 0;
            return ++unseen <= 60;
        }

        @Override
        public void stop() {
            if (mob.getDartTarget() == target) mob.setAttackTarget(null);
            mob.setDartTarget(null);
            target = null;
        }
    }
}

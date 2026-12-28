/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.TargetsDroppedItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.shoebill.ShoebillFishingEvent;
import industries.angelic.mobrewind.api.shoebill.ShoebillOfferingEvent;
import industries.angelic.mobrewind.api.shoebill.ShoebillRegistry;
import industries.angelic.mobrewind.common.entity.ai.ShoebillGoals;
import industries.angelic.mobrewind.config.MobConfig;

public class EntityShoebill extends EntityAnimal implements IAnimatedEntity, TargetsDroppedItems {

    /** {@code GroundPathNavigatorWide} on foot, {@code DirectPathNavigator} in the air. */
    private static final NavProfile NAV = NavProfile.MODERN_WALKER.whenever(
        EntityShoebill::isFlying,
        NavProfile.of(Free.flyer())
            .direct());

    public static final Behavior<EntityShoebill> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityShoebill>targetSelector()
                    .add(
                        1,
                        "fish",
                        p -> ModernGoals.onlyWhen(
                            EntityShoebill::calm,
                            new EntityAINearestTarget3D<>(
                                p,
                                NAV,
                                EntityLivingBase.class,
                                30,
                                false,
                                true,
                                e -> ShoebillRegistry.preyRank(e) == 1)))
                    .add(2, "targetItems", p -> new CreatureAITargetItems<>(p, NAV, false, 10))
                    .add(
                        3,
                        "hurtBy",
                        p -> ModernGoals.onlyWhen(
                            mob -> mob.revengeCooldown == 0,
                            // setAlertOthers(): shoebills nearby join in.
                            new TargetGoals.HurtBy<>(p, NAV, true, EntityPlayer.class)))
                    // Baby snapping turtles, crocodiles, caimans and the like, which Alex's Mobs lists one by one.
                    .add(
                        4,
                        "babyReptiles",
                        p -> ModernGoals.onlyWhen(
                            EntityShoebill::calm,
                            new TargetGoals.NearestAttackable<>(
                                p,
                                NAV,
                                EntityLivingBase.class,
                                40,
                                false,
                                e -> ShoebillRegistry.preyRank(e) == 2)))
                    .add(
                        8,
                        "terrapins",
                        p -> ModernGoals.onlyWhen(
                            EntityShoebill::calm,
                            new EntityAINearestTarget3D<>(
                                p,
                                NAV,
                                EntityLivingBase.class,
                                100,
                                false,
                                true,
                                e -> ShoebillRegistry.preyRank(e) == 3)))
                    .build(),
                ModernGoals.<EntityShoebill>goalSelector()
                    .add(0, "wade", p -> new ShoebillGoals.Wade(p, NAV))
                    .add(1, "fish", p -> new ShoebillGoals.Fish(p, NAV))
                    .add(
                        3,
                        "melee",
                        p -> ModernGoals.onlyWhile(
                            mob -> !mob.isFlying() && mob.revengeCooldown == 0,
                            new MeleeAttackGoal<>(p, NAV, 1.2D, true)))
                    .add(4, "flightFlee", p -> new ShoebillGoals.FlightFlee(p, NAV))
                    .add(5, "tempt", p -> new TemptGoal<>(p, NAV, 1.1D, ShoebillRegistry::isFood, false))
                    .add(
                        6,
                        "stroll",
                        p -> ModernGoals.onlyWhile(EntityShoebill::calm, new RandomStrollGoal<>(p, NAV, 1.0D, 1400)))
                    .add(7, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .add(7, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                    .build(),
                ModernGoals.controls()))
        .walk(WalkProfile.NATURAL)
        // FlightMoveController(this, 0.7F, false) in the air, walking on foot.
        .motor(
            SwitchMotor.flying(
                EntityShoebill::isFlying,
                FlightMotor.Profile.thrust(0.7F)
                    .facingTarget(false)))
        .build();

    public static final Animation ANIMATION_FISH = Animation.create(40), ANIMATION_BEAKSHAKE = Animation.create(20),
        ANIMATION_ATTACK = Animation.create(20);
    private static final Animation[] ANIMATIONS = { ANIMATION_FISH, ANIMATION_BEAKSHAKE, ANIMATION_ATTACK };
    private Animation animation = NO_ANIMATION;
    private int animationTick;
    private EntityLivingBase strikeTarget;
    private ItemStack pendingCatch;
    public int fishingCooldown = 1200 + rand.nextInt(1200), revengeCooldown, luckLevel, lureLevel;
    public float prevFlyProgress, flyProgress;
    private boolean fishing;
    /** Ticks it has stood fishing, for QA. */
    public int fishIdle;

    public EntityShoebill(World world) {
        super(world);
        setSize(.8F, 1.5F);
        setScale(isChild() ? .5F : 1);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(10);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue((double) .2F);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(4);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public void setScaleForAge(boolean child) {
        double x = posX, y = posY, z = posZ;
        setSize(.8F, 1.5F);
        super.setScaleForAge(child);
        setPosition(x, y, z);
    }

    @Override
    public boolean isBreedingItem(ItemStack s) {
        return false;
    }

    @Override
    public EntityShoebill createChild(EntityAgeable e) {
        return new EntityShoebill(worldObj);
    }

    public boolean isFlying() {
        return dataWatcher.getWatchableObjectByte(20) != 0;
    }

    public void setFlying(boolean value) {
        if (value && !AirTravel.canFly(this)) value = false;
        if (!worldObj.isRemote && value != isFlying()) trace(value ? "FLIGHT_START" : "FLIGHT_STOP");
        dataWatcher.updateObject(20, (byte) (value ? 1 : 0));
    }

    public void setFishing(boolean value) {
        fishing = value;
    }

    public boolean calm() {
        return isEntityAlive() && !isFlying() && revengeCooldown == 0 && getAttackTarget() == null;
    }

    public boolean wantsFood() {
        return calm() && pendingCatch == null && !fishing;
    }

    public boolean canTargetItem(ItemStack s) {
        return ShoebillRegistry.isFood(s) || luckLevel < 10 && ShoebillRegistry.isLuck(s)
            || lureLevel < 10 && ShoebillRegistry.isLure(s);
    }

    /** Eats one of a dropped item within reach, as its item goal does, if it may. */
    public boolean consumeOffering(EntityItem item) {
        if (worldObj.isRemote || item == null
            || item.isDead
            || getDistanceSqToEntity(item) >= 2
            || !canTargetItem(item.getEntityItem())
            || !mayTakeItem(item)) return false;
        onGetItem(item);
        if (--item.getEntityItem().stackSize <= 0) item.setDead();
        return true;
    }

    /** An offering is refused while it can't eat, or by {@link ShoebillOfferingEvent}. */
    @Override
    public boolean mayTakeItem(EntityItem item) {
        return !worldObj.isRemote && wantsFood()
            && !MinecraftForge.EVENT_BUS.post(new ShoebillOfferingEvent(this, item))
            && wantsFood()
            && !item.isDead;
    }

    @Override
    public void onGetItem(EntityItem item) {
        ItemStack s = item.getEntityItem();
        ItemStack eaten = s.copy();
        eaten.stackSize = 1;
        if (ShoebillRegistry.isLuck(s)) luckLevel = Math.min(10, luckLevel + 1);
        else if (ShoebillRegistry.isLure(s)) lureLevel = Math.min(10, lureLevel + 1);
        heal(5);
        eating(eaten);
        trace("OFFERING");
    }

    /** {@code isTargetBlocked}: whether a block is in the way from its eyes to the point. */
    public boolean isTargetBlocked(double x, double y, double z) {
        return worldObj.rayTraceBlocks(
            net.minecraft.util.Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ),
            net.minecraft.util.Vec3.createVectorHelper(x, y, z),
            false) != null;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack s = player.getCurrentEquippedItem();
        if (!isEntityAlive() || !ShoebillRegistry.isLuck(s) && !ShoebillRegistry.isLure(s))
            return super.interact(player);
        if (!worldObj.isRemote) {
            boolean luck = ShoebillRegistry.isLuck(s);
            if ((luck ? luckLevel : lureLevel) < 10) {
                if (luck) luckLevel++;
                else {
                    lureLevel++;
                    fishingCooldown = MathHelper.clamp_int(fishingCooldown - 200, 200, 2400);
                }
                eating(s);
                if (!player.capabilities.isCreativeMode && --s.stackSize <= 0)
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                trace("HAND_FEED");
            } else if (getAnimation() == NO_ANIMATION) setAnimation(ANIMATION_BEAKSHAKE);
        }
        return true;
    }

    private void eating(ItemStack s) {
        String sound = ShoebillRegistry.eatingSound();
        if (sound != null) playSound(sound, getSoundVolume(), getSoundPitch());
        if (worldObj instanceof WorldServer) ((WorldServer) worldObj).func_147487_a(
            "iconcrack_" + Item.getIdFromItem(s.getItem()) + "_" + s.getItemDamage(),
            posX,
            posY + height * .6,
            posZ,
            6 + rand.nextInt(3),
            width * .3,
            height * .2,
            width * .3,
            .02);
    }

    public void resetFishingCooldown() {
        fishingCooldown = Math.max(1200 + rand.nextInt(1200) - lureLevel * 120, 200);
    }

    public boolean hasPendingCatch() {
        return pendingCatch != null;
    }

    public void finishFishing() {
        if (worldObj.isRemote || pendingCatch != null || !calm()) return;
        resetFishingCooldown();
        ShoebillFishingEvent event = new ShoebillFishingEvent(this, ShoebillFishingLoot.roll(rand, luckLevel));
        if (!MinecraftForge.EVENT_BUS.post(event) && isEntityAlive()
            && event.reward != null
            && event.reward.stackSize > 0) {
            pendingCatch = event.reward.copy();
            deliverCatch();
        }
        playSound("game.neutral.swim.splash", .7F, .5F + rand.nextFloat());
        trace("CATCH");
    }

    private void deliverCatch() {
        if (pendingCatch == null || !isEntityAlive()) return;
        EntityItem drop = new EntityItem(worldObj, posX + .5, posY, posZ, pendingCatch.copy());
        if (worldObj.spawnEntityInWorld(drop)) pendingCatch = null;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (target instanceof EntityLivingBase && getAnimation() == NO_ANIMATION) {
            strikeTarget = (EntityLivingBase) target;
            setAnimation(ANIMATION_ATTACK);
        }
        return true;
    }

    public boolean canStrike(EntityLivingBase target) {
        return target != null && target.isEntityAlive()
            && getDistanceSqToEntity(target) <= width * 2 * width * 2 + target.width
            && canEntityBeSeen(target);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        float before = getHealth() + getAbsorptionAmount();
        boolean hit = super.attackEntityFrom(source, amount);
        if (hit && !worldObj.isRemote
            && getHealth() + getAbsorptionAmount() < before
            && source.getEntity() != null
            && !(source.getEntity() instanceof EntityLivingBase
                && ShoebillRegistry.isFish((EntityLivingBase) source.getEntity()))) {
            int timer = 100 + rand.nextInt(150);
            revengeCooldown = timer;
            setAttackTarget(null);
            for (Object o : worldObj.getEntitiesWithinAABB(EntityShoebill.class, boundingBox.expand(15, 7.5, 15))) {
                EntityShoebill other = (EntityShoebill) o;
                if (other.isEntityAlive()) {
                    other.revengeCooldown = timer;
                    other.setAttackTarget(null);
                }
            }
            trace("DAMAGE_ALARM");
        }
        return hit;
    }

    @Override
    public void onLivingUpdate() {
        if (!worldObj.isRemote) {
            if (revengeCooldown > 0) revengeCooldown--;
            if (revengeCooldown == 0 && getAITarget() != null) setRevengeTarget(null);
            if (fishingCooldown > 0) fishingCooldown--;
            if (ticksExisted % 20 == 0) deliverCatch();
            if (getAnimation() == NO_ANIMATION && rand.nextInt(700) == 0) setAnimation(ANIMATION_BEAKSHAKE);
            stepHeight = isInWater() ? 1.2F : .6F;
        }
        super.onLivingUpdate();
        prevFlyProgress = flyProgress;
        flyProgress = MathHelper.clamp_float(flyProgress + (isFlying() ? 1 : -1), 0, 5);
        if (!worldObj.isRemote && getAnimation() == ANIMATION_ATTACK && getAnimationTick() == 9) {
            EntityLivingBase t = strikeTarget;
            if (t == getAttackTarget() && canStrike(t) && revengeCooldown == 0) {
                float hp = t.getHealth() + t.getAbsorptionAmount();
                double vx = t.motionX, vy = t.motionY, vz = t.motionZ;
                boolean changed = t.velocityChanged;
                if (t.attackEntityFrom(
                    DamageSource.causeMobDamage(this),
                    (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue())
                    && t.getHealth() + t.getAbsorptionAmount() < hp)
                    ModernKnockback.apply(t, t.posX - posX, t.posZ - posZ, .3);
                else {
                    // Legacy hurt can apply its own impulse even when LivingHurtEvent canceled the health loss.
                    t.motionX = vx;
                    t.motionY = vy;
                    t.motionZ = vz;
                    t.velocityChanged = changed;
                }
            }
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
        if (!worldObj.isRemote && ticksExisted % 10 == 0) trace("TICK");
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote && isFlying() && !AirTravel.canFly(this)) {
            setFlying(false);
            motionY = Math.min(0, motionY);
        }
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            fallDistance = 0;
            // Position interpolation already moved the client entity; do not simulate physics twice, but
            // do advance/decay gait for walking, wading and flight (including after a hurt status packet).
            MobLocomotion.updateHorizontalGait(this);
            return;
        }
        if (isInWater()) {
            double oldY = posY;
            moveFlying(strafe, forward, .02F);
            moveEntity(motionX, motionY, motionZ);
            motionX *= .98F;
            motionZ *= .98F;
            motionY *= .8F;
            if (!isFlying()) motionY -= .02;
            if (isCollidedHorizontally && isOffsetPositionInLiquid(motionX, motionY + .6 - posY + oldY, motionZ))
                motionY = .3;
        } else if (isFlying()) {
            moveFlying(strafe, forward, .02F);
            AirTravel.travel(this, .91F, .98F);
        } else {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        MobLocomotion.updateHorizontalGait(this);
        fallDistance = 0;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        if (!isFlying()) return super.func_110146_f(yaw, limb);
        renderYawOffset = rotationYaw;
        prevRenderYawOffset = prevRotationYaw;
        rotationYawHead = rotationYaw + MathHelper.wrapAngleTo180_float(rotationYawHead - rotationYaw);
        return limb;
    }

    public double waterDepth() {
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ),
            y = MathHelper.floor_double(boundingBox.minY);
        while (y < 256 && worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water) y++;
        return y - boundingBox.minY;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:shoebill_hurt";
    }

    @Override
    protected String getHurtSound() {
        return getLivingSound();
    }

    @Override
    protected String getDeathSound() {
        return getLivingSound();
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        int count = rand.nextInt(5) + Math.round(rand.nextFloat() * Math.max(0, looting));
        if (count > 0) entityDropItem(new ItemStack(Items.feather, count), 0);
        if (pendingCatch != null) {
            entityDropItem(pendingCatch.copy(), 0);
            pendingCatch = null;
        }
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        return (MobConfig.shoebillSpawnRolls == 0 || rand.nextInt(MobConfig.shoebillSpawnRolls) == 0)
            && super.getCanSpawnHere();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Flying", isFlying());
        n.setInteger("FishingTimer", fishingCooldown);
        n.setInteger("FishingLuck", luckLevel);
        n.setInteger("FishingLure", lureLevel);
        n.setInteger("RevengeCooldownTimer", revengeCooldown);
        if (pendingCatch != null) n.setTag("PendingCatch", pendingCatch.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setFlying(n.getBoolean("Flying"));
        if (n.hasKey("FishingTimer")) fishingCooldown = MathHelper.clamp_int(n.getInteger("FishingTimer"), 0, 2400);
        luckLevel = MathHelper.clamp_int(n.getInteger("FishingLuck"), 0, 10);
        lureLevel = MathHelper.clamp_int(n.getInteger("FishingLure"), 0, 10);
        revengeCooldown = MathHelper.clamp_int(n.getInteger("RevengeCooldownTimer"), 0, 249);
        pendingCatch = n.hasKey("PendingCatch", 10) ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("PendingCatch"))
            : null;
        if (pendingCatch != null && pendingCatch.stackSize <= 0) pendingCatch = null;
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation a) {
        if (a != animation) {
            animation = a == null ? NO_ANIMATION : a;
            animationTick = 0;
        }
    }

    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int t) {
        animationTick = t;
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    public void trace(String action) {
        if (MobRewind.isDebugMode() && (MobConfig.debugShoebill || getCustomNameTag().startsWith("ShoebillTrace")))
            MobRewind.LOG.info(
                "[ShoebillTrace] action={} id={} tick={} pos={},{},{} motion={},{},{} yaw={} fly={} revenge={} fishCd={} luck={} lure={} anim={} frame={} idle={} move={}",
                action,
                getEntityId(),
                ticksExisted,
                posX,
                posY,
                posZ,
                motionX,
                motionY,
                motionZ,
                rotationYaw,
                isFlying(),
                revengeCooldown,
                fishingCooldown,
                luckLevel,
                lureLevel,
                animation == ANIMATION_FISH ? "FISH"
                    : animation == ANIMATION_ATTACK ? "ATTACK" : animation == ANIMATION_BEAKSHAKE ? "SHAKE" : "NONE",
                animationTick,
                fishIdle,
                fishing ? "fishing" : "-");
    }
}

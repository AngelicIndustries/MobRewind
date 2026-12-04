/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemSpade;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIHurtByTargetNotBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIPanicBaby;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.MeleeAttackGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' bison: a shaggy plains grazer in herds. It charges players who come within 3 blocks, lowering its head
 * first and flinging them far; bulls jostle each other now and then. It grows a snow coat in snowfall, keeps one put
 * on with a snow block until it is shovelled off, can be shorn for fur that grows back after five meals of grass, and
 * breeds on wheat.
 */
public final class EntityBison extends EntityAnimal implements IAnimatedEntity, IShearable {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' bison goals. */
    public static final Behavior<EntityBison> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityBison>targetSelector()
                    .add(1, "nearPlayers", p -> new AttackNearPlayers(p, NAV))
                    .add(2, "hurtBy", p -> new AnimalAIHurtByTargetNotBaby<>(p, NAV, false))
                    .build(),
                ModernGoals.<EntityBison>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "melee", p -> new MeleeAttackGoal<>(p, NAV, 1.0D, true))
                    .add(3, "panicBaby", p -> new AnimalAIPanicBaby<>(p, NAV, 1.25D))
                    .add(4, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                    .add(4, "tempt", p -> new TemptGoal<>(p, NAV, 1.0D, TemptGoal.anyOf(Items.wheat), false))
                    .add(5, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.1D))
                    .add(6, "jostle", p -> new ChargeFurthest(p, NAV))
                    .add(7, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 70, 1.0D, 18, 7))
                    .add(7, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 15.0F))
                    .add(7, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(EntityBison::bracing)))
        .walk(WalkProfile.NATURAL)
        .build();

    public static final Animation ANIMATION_PREPARE_CHARGE = Animation.create(40);
    public static final Animation ANIMATION_EAT = Animation.create(35);
    public static final Animation ANIMATION_ATTACK = Animation.create(15);
    private static final Animation[] ANIMATIONS = { ANIMATION_PREPARE_CHARGE, ANIMATION_ATTACK, ANIMATION_EAT };
    private static final int FLAGS = 20;
    private static final int SHEARED = 1, SNOWY = 2, CHARGING = 4;

    public float prevChargeProgress, chargeProgress;
    private Animation animation = NO_ANIMATION;
    private int animationTick, snowTimer, blockBreakCounter, chargeCooldown, feedingsSinceLastShear;
    private boolean permanentSnow, chargedSpeed;
    private EntityBison chargePartner;

    public EntityBison(World world) {
        super(world);
        setSize(2.4F, 2.1F);
        stepHeight = 1.1F;
        chargeCooldown = rand.nextInt(2000);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(40);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(8);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    private boolean flag(int mask) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & mask) != 0;
    }

    private void flag(int mask, boolean value) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (value ? flags | mask : flags & ~mask));
    }

    public boolean isSheared() {
        return flag(SHEARED);
    }

    public void setSheared(boolean sheared) {
        flag(SHEARED, sheared);
    }

    public boolean isSnowy() {
        return flag(SNOWY);
    }

    public void setSnowy(boolean snowy) {
        flag(SNOWY, snowy);
    }

    public boolean isCharging() {
        return flag(CHARGING);
    }

    public void setCharging(boolean charging) {
        flag(CHARGING, charging);
    }

    /** Lowering its head to charge, it stands its ground. */
    public boolean bracing() {
        return animation == ANIMATION_PREPARE_CHARGE && !isCharging();
    }

    public boolean validCharger() {
        return !isChild() && isEntityAlive() && chargeCooldown == 0 && !isInWater();
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack != null && stack.getItem() == Items.wheat;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntityBison(worldObj);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        // Alex's Mobs makes one in four of a herd a calf.
        IEntityLivingData result = super.onSpawnWithEgg(data);
        if (rand.nextFloat() < .25F) setGrowingAge(-24000);
        return result;
    }

    @Override
    public boolean interact(EntityPlayer player) {
        boolean bred = super.interact(player);
        ItemStack stack = player.getCurrentEquippedItem();
        if (bred || stack == null) return bred;
        if (stack.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.snow) && !isSnowy()) {
            if (!worldObj.isRemote) {
                permanentSnow = true;
                setSnowy(true);
                playSound("dig.snow", getSoundVolume(), getSoundPitch());
                if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0)
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            }
            return true;
        }
        if (stack.getItem() instanceof ItemSpade && isSnowy()) {
            if (!worldObj.isRemote) {
                permanentSnow = false;
                setSnowy(false);
                if (!player.capabilities.isCreativeMode) stack.damageItem(1, player);
                playSound("dig.snow", getSoundVolume(), getSoundPitch());
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (animation == NO_ANIMATION) startAnimation(ANIMATION_ATTACK);
        return true;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        prevChargeProgress = chargeProgress;
        chargeProgress = MathHelper.clamp_float(chargeProgress + (isCharging() ? 1 : -1), 0, 5);
        if (!worldObj.isRemote) serverTick();
        if (chargeCooldown > 0) chargeCooldown--;
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    private void serverTick() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        if (snowTimer-- <= 0) {
            snowTimer = 200 + rand.nextInt(400);
            if (isSnowy()) {
                if (!permanentSnow
                    && (isBurning() || isInWater() || !EntityGrizzlyBear.isSnowingAt(worldObj, x, y + 1, z)))
                    setSnowy(false);
            } else if (EntityGrizzlyBear.isSnowingAt(worldObj, x, y, z)) setSnowy(true);
        }
        EntityLivingBase target = getAttackTarget();
        boolean fighting = target != null && target.isEntityAlive();
        if (motionX * motionX + motionY * motionY + motionZ * motionZ < .05 && animation == NO_ANIMATION
            && !fighting
            && rand.nextInt(600) == 0
            && worldObj.getBlock(x, y - 1, z) == Blocks.grass) startAnimation(ANIMATION_EAT);
        if (animation == ANIMATION_EAT && animationTick == 30 && worldObj.getBlock(x, y - 1, z) == Blocks.grass) {
            feedingsSinceLastShear++;
            worldObj.playAuxSFX(2001, x, y - 1, z, Block.getIdFromBlock(Blocks.grass));
            worldObj.setBlock(x, y - 1, z, Blocks.dirt, 0, 2);
        }
        if (isCharging() != chargedSpeed) {
            chargedSpeed = isCharging();
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(chargedSpeed ? .65 : .25);
        }
        if (fighting && isEntityAlive()) {
            double distance = getDistanceToEntity(target);
            if (distance < width + 3) {
                if (animation == ANIMATION_ATTACK && animationTick > 8
                    && distance < width + 1
                    && canEntityBeSeen(target)) {
                    float damage = target instanceof EntityWolf ? 2
                        : (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue();
                    launch(target, isCharging());
                    if (isCharging()) {
                        damage += 3;
                        setCharging(false);
                    }
                    target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
                }
            } else if (!isCharging()) {
                if (animation == NO_ANIMATION) startAnimation(ANIMATION_PREPARE_CHARGE);
                else if (animation == ANIMATION_PREPARE_CHARGE && animationTick > 30) setCharging(true);
            }
        }
        if (feedingsSinceLastShear >= 5 && isSheared()) {
            feedingsSinceLastShear = 0;
            setSheared(false);
        }
        if (isCharging() && (target == null && chargePartner == null || isInWater())) setCharging(false);
        breakSnow();
    }

    /** It tramples thin snow it walks through, where mobs may grief, and is slowed by it. */
    private void breakSnow() {
        if (blockBreakCounter > 0) {
            blockBreakCounter--;
            return;
        }
        if (!worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing")) return;
        boolean broke = false;
        for (int a = (int) Math.round(boundingBox.minX); a <= (int) Math.round(boundingBox.maxX); a++)
            for (int b = (int) Math.round(boundingBox.minY) - 1; b <= (int) Math.round(boundingBox.maxY) + 1
                && b <= 127; b++)
                for (int c = (int) Math.round(boundingBox.minZ); c <= (int) Math.round(boundingBox.maxZ); c++)
                    if (worldObj.getBlock(a, b, c) == Blocks.snow_layer && worldObj.getBlockMetadata(a, b, c) == 0) {
                        motionX *= .6;
                        motionZ *= .6;
                        broke = true;
                        worldObj.func_147480_a(a, b, c, true);
                    }
        if (broke) blockBreakCounter = isCharging() && getAttackTarget() != null ? 2 : 20;
    }

    /** Tosses it away, far and high from a charge. */
    private void launch(EntityLivingBase target, boolean huge) {
        float rot = (float) Math.toRadians(180 + rotationYaw);
        double strength = (huge ? 4 : .6) * (1 - target.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
            .getAttributeValue());
        target.motionX += MathHelper.sin(rot) * strength;
        target.motionY = huge ? 1 : .5;
        target.motionZ += -MathHelper.cos(rot) * strength;
        target.onGround = false;
        target.isAirBorne = true;
        if (target instanceof EntityPlayerMP) target.velocityChanged = true;
    }

    /** Knocked back by another bison it butts heads with. */
    private void jostledBy(EntityBison other, float strength) {
        double dx = other.posX - posX, dz = other.posZ - posZ, length = Math.max(Math.sqrt(dx * dx + dz * dz), 1e-4);
        isAirBorne = true;
        motionX = motionX / 2 - dx / length * strength;
        motionY = .3;
        motionZ = motionZ / 2 - dz / length * strength;
    }

    private void resetChargeCooldown() {
        setCharging(false);
        chargePartner = null;
        chargeCooldown = 1000 + rand.nextInt(2000);
    }

    @Override
    public boolean isShearable(ItemStack item, IBlockAccess world, int x, int y, int z) {
        return !isSheared() && !isChild();
    }

    @Override
    public ArrayList<ItemStack> onSheared(ItemStack item, IBlockAccess world, int x, int y, int z, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<>();
        for (int i = 0; i < 2 + rand.nextInt(2); i++) drops.add(new ItemStack(ModItems.BISON_FUR));
        feedingsSinceLastShear = 0;
        setSheared(true);
        playSound("mob.sheep.shear", 1, 1);
        return drops;
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {
        int beef = 6 + rand.nextInt(3) + (looting > 0 ? rand.nextInt(looting * 2 + 1) : 0);
        dropItem(isBurning() ? Items.cooked_beef : Items.beef, beef);
        int fur = rand.nextInt(3);
        if (fur > 0 && !isSheared()) dropItem(ModItems.BISON_FUR, fur);
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {
        playSound("mob.cow.step", .1F, 1);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.bison.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.bison.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    public boolean getCanSpawnHere() {
        return (MobConfig.bisonSpawnRolls <= 1 || rand.nextInt(MobConfig.bisonSpawnRolls) == 0)
            && super.getCanSpawnHere();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Snowy", isSnowy());
        tag.setBoolean("Sheared", isSheared());
        tag.setBoolean("SnowPerm", permanentSnow);
        tag.setInteger("ChargeCooldown", chargeCooldown);
        tag.setInteger("Feedings", feedingsSinceLastShear);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setSnowy(tag.getBoolean("Snowy"));
        setSheared(tag.getBoolean("Sheared"));
        permanentSnow = tag.getBoolean("SnowPerm");
        chargeCooldown = tag.getInteger("ChargeCooldown");
        feedingsSinceLastShear = tag.getInteger("Feedings");
    }

    private void startAnimation(Animation next) {
        AnimationHandler.INSTANCE.sendAnimationMessage(this, next);
    }

    @Override
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation animation) {
        this.animation = animation;
    }

    @Override
    public int getAnimationTick() {
        return animationTick;
    }

    @Override
    public void setAnimationTick(int tick) {
        animationTick = tick;
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    private static float yawTo(Entity from, Entity to) {
        return (float) Math.toDegrees(Math.atan2(to.posZ - from.posZ, to.posX - from.posX)) - 90;
    }

    /** Players within 3 blocks, now and then, unless it is a calf or in love. */
    static final class AttackNearPlayers extends TargetGoals.NearestAttackable<EntityBison, EntityPlayer> {

        AttackNearPlayers(String path, NavProfile nav) {
            super(path, nav, EntityPlayer.class, 80, true, true, player -> true);
        }

        @Override
        public boolean canUse() {
            return !mob.isChild() && !mob.isInLove() && super.canUse();
        }

        @Override
        protected double getFollowDistance() {
            return 3;
        }
    }

    /**
     * Alex's Mobs' {@code AIChargeFurthest}: now and then a bull picks the furthest other bull within 15 blocks, and
     * the two face each other, lower their heads and charge; butting heads, both are knocked back and wait a minute or
     * two before the next. Flags: move, look.
     */
    static final class ChargeFurthest extends ModernGoal<EntityBison> {

        ChargeFurthest(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.validCharger()) return false;
            EntityBison partner = mob.chargePartner;
            if (partner != null && partner.validCharger() && partner != mob) {
                partner.chargePartner = mob;
                return true;
            }
            if (random().nextInt(100) != 0) return false;
            EntityBison furthest = null;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityBison.class, mob.boundingBox.expand(15, 15, 15))) {
                EntityBison other = (EntityBison) o;
                if (other.chargeCooldown == 0 && !other.isChild()
                    && other != mob
                    && (furthest == null || mob.getDistanceToEntity(furthest) < mob.getDistanceToEntity(other)))
                    furthest = other;
            }
            if (furthest == null) return false;
            mob.chargePartner = furthest;
            furthest.chargePartner = mob;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            EntityBison partner = mob.chargePartner;
            return mob.validCharger() && partner != null && partner.validCharger() && partner != mob;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            EntityBison partner = mob.chargePartner;
            if (partner == null) return;
            lookControl().setLookAt(partner, 30, 30);
            if (!mob.isCharging()) {
                moveControl().face(yawTo(mob, partner), mob.rotationPitch);
                if (mob.animation == NO_ANIMATION
                    || mob.animation == ANIMATION_PREPARE_CHARGE && mob.animationTick > 35) mob.setCharging(true);
                return;
            }
            float distance = mob.getDistanceToEntity(partner);
            navigation().moveTo(partner, 1.0D);
            if (!mob.canEntityBeSeen(partner)) return;
            if (distance < mob.width + 1 && mob.animation == ANIMATION_ATTACK) {
                if (mob.animationTick <= 8) return;
                boolean bumped = false;
                if (mob.onGround) {
                    mob.jostledBy(partner, .2F);
                    bumped = true;
                }
                if (partner.onGround) {
                    partner.jostledBy(mob, .9F);
                    bumped = true;
                }
                if (bumped) mob.resetChargeCooldown();
            } else
                if (distance < mob.width + 3 && mob.animation != ANIMATION_ATTACK) mob.startAnimation(ANIMATION_ATTACK);
        }

        @Override
        public void stop() {
            navigation().stop();
        }
    }
}

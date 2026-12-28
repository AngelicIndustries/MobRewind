/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;
import java.util.Locale;
import java.util.regex.Pattern;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.guster.GusterRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Storm monster. Server chooses the victim and duration. A carried local player integrates the orbit. */
public final class EntityGuster extends EntityMob implements IModernKnockbackEntity {

    /** {@code GroundPathNavigatorWide}, keeping out of water. */
    private static final NavProfile NAV = NavProfile.MODERN_WALKER.avoidingWater(true);

    public static final Behavior<EntityGuster> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityGuster>targetSelector()
                    .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    .add(2, "players", p -> new TargetGoals.NearestAttackable<>(p, NAV, EntityPlayer.class, true))
                    .add(3, "villagers", p -> new TargetGoals.NearestAttackable<>(p, NAV, EntityVillager.class, true))
                    .build(),
                ModernGoals.<EntityGuster>goalSelector()
                    .add(0, "melee", MeleeGoal::new)
                    .add(1, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 60, 1.0D, 10, 7))
                    .add(2, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 8.0F))
                    .add(2, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                ModernGoals.controls(mob -> mob.noAI)))
        .walk(WalkProfile.NATURAL)
        .build();

    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9A-FK-OR]");

    private static final int VARIANT = 20, LIFT = 21;
    // The first player on a 1.7 dedicated server can have entity ID zero.
    private static final int NO_LIFT = -1;
    private int liftingTime, maxLiftTime = 40, shootingTicks;
    private boolean noAI;
    private Entity lifted;

    public EntityGuster(World world) {
        super(world);
        setSize(1.42F, 2.35F);
        stepHeight = 1;
        isImmuneToFire = true;
        experienceValue = 5;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(VARIANT, 0);
        dataWatcher.addObject(LIFT, NO_LIFT);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(16);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(1);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void updateAITasks() {
        if (!noAI) super.updateAITasks();
    }

    public void setNoAI(boolean value) {
        noAI = value;
        Hosts.setNoAI(this, value);
        if (value) {
            setAttackTarget(null);
            releaseLift();
        }
    }

    public boolean isNoAI() {
        return noAI;
    }

    public int getVariant() {
        return dataWatcher.getWatchableObjectInt(VARIANT);
    }

    public void setVariant(int value) {
        dataWatcher.updateObject(VARIANT, MathHelper.clamp_int(value, 0, 2));
    }

    public boolean isGooglyEyes() {
        return FORMATTING.matcher(getCustomNameTag())
            .replaceAll("")
            .toLowerCase(Locale.ROOT)
            .contains("tweester");
    }

    public static int getColorForVariant(int variant) {
        return variant == 2 ? 0x4E3D33 : variant == 1 ? 0xC66127 : 0xF3C389;
    }

    @Override
    public float getEyeHeight() {
        return 1;
    }

    @Override
    public int getTalkInterval() {
        return 80;
    }

    @Override
    protected String getLivingSound() {
        return MobRewind.MODID + ":guster_idle";
    }

    @Override
    protected String getHurtSound() {
        return MobRewind.MODID + ":guster_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block block) {}

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    public void knockBack(Entity attacker, float amount, double x, double z) {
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
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.fall || source.isFireDamage()) return false;
        float health = getHealth() + getAbsorptionAmount();
        double x = motionX, y = motionY, z = motionZ;
        EntityLivingBase oldRevenge = getAITarget(), oldTarget = getAttackTarget();
        Entity oldLegacyTarget = entityToAttack;
        EntityPlayer oldPlayer = attackingPlayer;
        int oldRecent = recentlyHit;
        boolean result = super.attackEntityFrom(source, source.isProjectile() ? (amount + 1) / 3 : amount);
        if (getHealth() + getAbsorptionAmount() >= health) {
            motionX = x;
            motionY = y;
            motionZ = z;
            setRevengeTarget(oldRevenge);
            setAttackTarget(oldTarget);
            entityToAttack = oldLegacyTarget;
            attackingPlayer = oldPlayer;
            recentlyHit = oldRecent;
            return false;
        }
        return result;
    }

    public Entity getLiftedEntity() {
        if (worldObj.isRemote) {
            int id = dataWatcher.getWatchableObjectInt(LIFT);
            return id == NO_LIFT ? null : worldObj.getEntityByID(id);
        }
        return lifted != null && !lifted.isDead && lifted.worldObj == worldObj ? lifted : null;
    }

    public boolean hasLiftedEntity() {
        return worldObj.isRemote ? dataWatcher.getWatchableObjectInt(LIFT) != NO_LIFT : lifted != null;
    }

    public boolean beginLift(Entity target) {
        if (noAI || liftingTime < 0
            || hasLiftedEntity()
            || target instanceof EntityGuster
            || !GusterMotion.eligible(this, target)
            || getDistanceSqToEntity(target) > 9) return false;
        lifted = target;
        // Publish the lift only after the first server motion event has passed.
        maxLiftTime = 30 + rand.nextInt(30);
        trace("LIFT_START", "target=" + target.getEntityId() + " max=" + maxLiftTime);
        return true;
    }

    public void releaseLift() {
        if (hasLiftedEntity()) trace("LIFT_END", "time=" + liftingTime);
        lifted = null;
        dataWatcher.updateObject(LIFT, NO_LIFT);
        liftingTime = -20;
    }

    @Override
    public void applyEntityCollision(Entity other) {
        if (!worldObj.isRemote) beginLift(other);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) {
            tickLocalLift();
            if (isEntityAlive()) for (int i = 0; i < 4; i++) MobRewind.proxy.spawnGusterParticle(
                true,
                getVariant(),
                posX + (rand.nextFloat() * 2 - 1) * width * .95,
                posY,
                posZ + (rand.nextFloat() * 2 - 1) * width * .95,
                posX,
                posY + rand.nextFloat() * height + .2,
                posZ);
            return;
        }
        if (!isEntityAlive()) {
            releaseLift();
            return;
        }
        // Modern water sensitivity attempts one damage every tick; normal hurt resistance gates accepted hits.
        if (isWet()) attackEntityFrom(DamageSource.drown, 1);
        if (!noAI) tickWind();
        if (!onGround && motionY < 0) motionY *= .6;
        fallDistance = 0;
        if (MobConfig.debugGuster && ticksExisted % 20 == 0) trace(
            "STATE",
            "pos=" + posX
                + ","
                + posY
                + ","
                + posZ
                + " yaw="
                + rotationYaw
                + " lift="
                + dataWatcher.getWatchableObjectInt(LIFT)
                + " time="
                + liftingTime
                + " shoot="
                + shootingTicks
                + " hp="
                + getHealth());
    }

    private void tickLocalLift() {
        Entity carry = getLiftedEntity();
        // On a remote world only EntityPlayerSP runs its own travel (isClientWorld).
        if (!(carry instanceof EntityPlayer) || !((EntityPlayer) carry).isClientWorld()) {
            liftingTime = 0;
            return;
        }
        if (isEntityAlive() && liftingTime < 60) GusterMotion.orbit(this, carry, ++liftingTime);
    }

    private void tickWind() {
        Entity carry = getLiftedEntity();
        if (hasLiftedEntity() && carry == null) releaseLift();
        if (carry != null) {
            if (!GusterMotion.orbit(this, carry, ++liftingTime) || liftingTime > maxLiftTime) releaseLift();
            else if (liftingTime == 1) dataWatcher.updateObject(LIFT, carry.getEntityId());
        } else if (liftingTime < 0) liftingTime++;
        else {
            if (ticksExisted % 15 == 0) {
                EntityItem closest = null;
                for (Object o : worldObj.getEntitiesWithinAABB(EntityItem.class, boundingBox.expand(.8F, .8F, .8F))) {
                    EntityItem item = (EntityItem) o;
                    if (MobConfig.debugGuster) trace(
                        "ITEM_SCAN",
                        "item=" + item.getEntityId()
                            + " ground="
                            + item.onGround
                            + " dead="
                            + item.isDead
                            + " pos="
                            + item.posX
                            + ","
                            + item.posY
                            + ","
                            + item.posZ
                            + " d2="
                            + getDistanceSqToEntity(item));
                    if (item.onGround && !item.isDead
                        && (closest == null || getDistanceSqToEntity(item) < getDistanceSqToEntity(closest)))
                        closest = item;
                }
                if (closest != null) beginLift(closest);
            }
            EntityLivingBase target = getAttackTarget();
            if (!hasLiftedEntity() && target != null
                && getDistanceToEntity(target) < width + 1
                && canEntityBeSeen(target)) beginLift(target);
        }
        if (shootingTicks <= 0) {
            EntityLivingBase target = getAttackTarget();
            if (target != null && target != carry
                && target.isEntityAlive()
                && getDistanceSqToEntity(target) <= 1024
                && canEntityBeSeen(target)) spit(target);
            shootingTicks = 40 + rand.nextInt(40);
        } else shootingTicks--;
    }

    public boolean spit(EntityLivingBase target) {
        if (worldObj.isRemote || target == null || !target.isEntityAlive() || !canEntityBeSeen(target)) return false;
        EntitySandShot shot = new EntitySandShot(worldObj, this);
        double dx = target.posX - posX, dz = target.posZ - posZ;
        shot.shoot(dx, target.posY + target.height / 3 - shot.posY + Math.sqrt(dx * dx + dz * dz) * .35F, dz, 1, 10);
        shot.setVariant(getVariant());
        if (!worldObj.spawnEntityInWorld(shot)) return false;
        playSound("dig.sand", 1, 1 + (rand.nextFloat() - rand.nextFloat()) * .2F);
        trace("SHOT", "target=" + target.getEntityId());
        return true;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!worldObj.isRemote) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        motionX = motionY = motionZ = 0;
        prevLimbSwingAmount = limbSwingAmount;
        float speed = Math.min(
            1,
            (float) Math.sqrt((posX - prevPosX) * (posX - prevPosX) + (posZ - prevPosZ) * (posZ - prevPosZ)) * 4);
        limbSwingAmount += (speed - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setVariant(
            GusterRegistry
                .variant(worldObj.getBiomeGenForCoords(MathHelper.floor_double(posX), MathHelper.floor_double(posZ))));
        rotationPitch = 0;
        setAir(300);
        return super.onSpawnWithEgg(data);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        boolean sand = GusterRegistry
            .isSand(new ItemStack(worldObj.getBlock(x, y - 1, z), 1, worldObj.getBlockMetadata(x, y - 1, z)));
        return worldObj.difficultySetting != EnumDifficulty.PEACEFUL && sand
            && (!MobConfig.gusterSpawnWeatherLimit || worldObj.isRaining()
                || worldObj.isThundering()
                || GusterRegistry.variant(worldObj.getBiomeGenForCoords(x, z)) == 2)
            && (MobConfig.gusterSpawnRolls <= 1 || rand.nextInt(MobConfig.gusterSpawnRolls) == 0)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    @Override
    protected void dropFewItems(boolean player, int looting) {
        if (rand.nextFloat() < .2F + looting * .1F) entityDropItem(new ItemStack(ModItems.GUSTER_EYE), 0);
        int count = rand.nextInt(4) + Math.round(rand.nextFloat() * Math.max(0, looting));
        if (count > 0) entityDropItem(
            new ItemStack(
                getVariant() == 2 ? Blocks.soul_sand : isBurning() ? Blocks.glass : Blocks.sand,
                count,
                getVariant() == 1 && !isBurning() ? 1 : 0),
            0);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setInteger("Variant", getVariant());
        n.setBoolean("NoAI", noAI);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setVariant(n.getInteger("Variant"));
        setNoAI(n.getBoolean("NoAI"));
    }

    public void trace(String event, String detail) {
        if (MobConfig.debugGuster)
            MobRewind.LOG.info("[GusterTrace] {} id={} tick={} {}", event, getEntityId(), ticksExisted, detail);
    }

    /**
     * Alex's Mobs' {@code MeleeGoal}: it goes for its target, and holds still while its gust lifts it; the gust does
     * the harm.
     */
    private static final class MeleeGoal extends ModernGoal<EntityGuster> {

        MeleeGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !mob.noAI && mob.getAttackTarget() != null
                && mob.getAttackTarget()
                    .isEntityAlive();
        }

        @Override
        public void stop() {
            navigation().stop();
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            if (mob.getLiftedEntity() == target) navigation().stop();
            else navigation().moveTo(target, 1.25D);
            lookControl().setLookAt(target, 30, 30);
        }
    }
}

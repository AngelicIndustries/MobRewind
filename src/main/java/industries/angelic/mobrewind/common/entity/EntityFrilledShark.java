/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.AnimationHandler;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAISwimBottom;
import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.FollowBoatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.RandomSwimmingGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.compat.modern.goal.TryFindWaterGoal;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.AquaticMotor;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.vanilla.SquidBehavior;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' frilled shark: an eel-like shark of the deep ocean that hunts squid, drawing them into its jaws, and
 * blobfish, and turns on zombies in the water as it does on drowned. Its bite bleeds what it bites. Away from deep
 * water above it looks depressurized. A water bucket scoops it up; named Kamata-kun it is a kaiju.
 */
public final class EntityFrilledShark extends EntityWaterMob implements IAnimatedEntity, Bucketable, ModernGait {

    /** Alex's Mobs' water-bound navigator. */
    private static final NavProfile NAV = NavProfile.of(Free.swimmer());

    public static final Animation ANIMATION_ATTACK = Animation.create(17);
    private static final Animation[] ANIMATIONS = { ANIMATION_ATTACK };

    /** Alex's Mobs' frilled shark goals; 1.7.10 has no schooling fish for it, and zombies stand for drowned. */
    public static final Behavior<EntityFrilledShark> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityFrilledShark>targetSelector()
                .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                .add(
                    2,
                    "squid",
                    p -> new EntityAINearestTarget3D<>(p, NAV, EntitySquid.class, 40, false, true, e -> true))
                .add(
                    4,
                    "blobfish",
                    p -> new EntityAINearestTarget3D<>(p, NAV, EntityBlobfish.class, 70, false, true, e -> true))
                .add(
                    5,
                    "drowned",
                    p -> new EntityAINearestTarget3D<>(p, NAV, EntityZombie.class, 4, false, true, Entity::isInWater))
                .build(),
            ModernGoals.<EntityFrilledShark>goalSelector()
                .add(1, "tryFindWater", p -> new TryFindWaterGoal<>(p, NAV))
                .add(2, "melee", MeleeGoal::new)
                .add(3, "swimBottom", p -> new AnimalAISwimBottom<>(p, NAV, .8F, 7))
                .add(4, "swim", p -> new RandomSwimmingGoal<>(p, NAV, .8F, 3))
                .add(5, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .add(6, "followBoat", p -> new FollowBoatGoal<>(p, NAV))
                .build(),
            ModernGoals.controls()))
        // AquaticMoveController(this, 1).
        .motor(AquaticMotor.of(1.0F))
        .build();

    private static final int DEPRESSURIZED = 20, FROM_BUCKET = 21;

    public float prevOnLandProgress, onLandProgress;
    private Animation animation = NO_ANIMATION;
    private int animationTick;
    private boolean naturalSpawn;

    public EntityFrilledShark(World world) {
        super(world);
        setSize(1.3F, .4F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DEPRESSURIZED, (byte) 0);
        dataWatcher.addObject(FROM_BUCKET, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(3);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public boolean isDepressurized() {
        return dataWatcher.getWatchableObjectByte(DEPRESSURIZED) != 0;
    }

    private void setDepressurized(boolean depressurized) {
        dataWatcher.updateObject(DEPRESSURIZED, (byte) (depressurized ? 1 : 0));
    }

    public boolean isFromBucket() {
        return dataWatcher.getWatchableObjectByte(FROM_BUCKET) != 0;
    }

    private void setFromBucket(boolean fromBucket) {
        dataWatcher.updateObject(FROM_BUCKET, (byte) (fromBucket ? 1 : 0));
    }

    /** Named Kamata-kun, it wears Alex's Mobs' kaiju skin. */
    public boolean isKaiju() {
        String name = EnumChatFormatting.getTextWithoutFormattingCodes(getCustomNameTag());
        if (name == null) return false;
        String lower = name.toLowerCase();
        return lower.contains("kamata kun") || lower.contains("kamata-kun");
    }

    @Override
    protected boolean canDespawn() {
        return !isFromBucket() && !hasCustomNameTag();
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

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.FRILLED_SHARK_SPAWN_EGG);
    }

    /** Alex's Mobs': anywhere in water two blocks deep. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        if (!(MobConfig.frilledSharkSpawnRolls <= 1 || rand.nextInt(MobConfig.frilledSharkSpawnRolls) == 0)
            || worldObj.getBlock(x, y, z)
                .getMaterial() != Material.water
            || worldObj.getBlock(x, y + 1, z)
                .getMaterial() != Material.water
            || !worldObj.checkNoEntityCollision(boundingBox)) return false;
        naturalSpawn = true;
        return true;
    }

    /** Spawned naturally, it starts on the bottom, as Alex's Mobs' {@code doInitialPosing}. */
    @Override
    public net.minecraft.entity.IEntityLivingData onSpawnWithEgg(net.minecraft.entity.IEntityLivingData data) {
        if (naturalSpawn) {
            int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
            while (y > 1 && worldObj.getBlock(x, y - 1, z)
                .getMaterial() == Material.water) y--;
            setPosition(x + .5, y, z + .5);
        }
        return super.onSpawnWithEgg(data);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        return Bucketable.pickUp(this, player) || super.interact(player);
    }

    @Override
    public ItemStack saveToBucket() {
        ItemStack bucket = new ItemStack(ModItems.FRILLED_SHARK_BUCKET);
        NBTTagCompound data = new NBTTagCompound(), tag = new NBTTagCompound();
        writeEntityToNBT(data);
        tag.setTag("FrilledSharkData", data);
        bucket.setTagCompound(tag);
        if (hasCustomNameTag()) bucket.setStackDisplayName(getCustomNameTag());
        return bucket;
    }

    @Override
    public void loadFromBucket(ItemStack bucket) {
        if (bucket.hasTagCompound() && bucket.getTagCompound()
            .hasKey("FrilledSharkData"))
            readEntityFromNBT(
                bucket.getTagCompound()
                    .getCompoundTag("FrilledSharkData"));
        if (bucket.hasDisplayName()) setCustomNameTag(bucket.getDisplayName());
        setFromBucket(true);
    }

    /** Zombies, standing for drowned, hurt it half as much. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return super.attackEntityFrom(source, source.getEntity() instanceof EntityZombie ? amount * .5F : amount);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevOnLandProgress = onLandProgress;
        onLandProgress = MathHelper.clamp_float(onLandProgress + (isInWater() ? -1 : 1), 0, 5);
        if (!worldObj.isRemote) {
            if (isInWater()) motionY *= .8;
            setDepressurized(!hasClearance());
            bite();
        }
        AnimationHandler.INSTANCE.updateAnimations(this);
    }

    /** Twelve ticks into its attack it lunges and bites, bleeding what it bites; a squid now and then gives a tooth. */
    private void bite() {
        EntityLivingBase target = getAttackTarget();
        if (target == null || animation != ANIMATION_ATTACK || animationTick != 12) return;
        double yaw = Math.toRadians(rotationYaw);
        motionX += -Math.sin(yaw) * .06;
        motionZ += Math.cos(yaw) * .06;
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue();
        if (target.attackEntityFrom(DamageSource.causeMobDamage(this), damage)) {
            target.addPotionEffect(new PotionEffect(ModEffects.EXSANGUINATION.id, 60, 2));
            if (rand.nextInt(15) == 0 && target instanceof EntitySquid)
                entityDropItem(new ItemStack(ModItems.SERRATED_SHARK_TOOTH), 0);
        }
    }

    /** Whether there are ten blocks of water above it. */
    private boolean hasClearance() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(posZ);
        for (int i = 0; i < 10; i++) if (worldObj.getBlock(x, y + i, z)
            .getMaterial() != Material.water) return false;
        return true;
    }

    /** In water it swims with drag, sinking while it has nothing to chase. */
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
        motionY *= .6;
        motionZ *= .9;
        if (getAttackTarget() == null) motionY -= .005;
        MobLocomotion.updateSwimGait(this);
    }

    /** Its gait follows how far it swam, up and down too. */
    @Override
    public float gaitTarget(double dx, double dy, double dz) {
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz) * 8;
    }

    /** Alex's Mobs' {@code doHurtTarget}: it starts its bite, which lands later. */
    void startBite() {
        if (animation == NO_ANIMATION) AnimationHandler.INSTANCE.sendAnimationMessage(this, ANIMATION_ATTACK);
    }

    /** Teeth glint as it draws a squid in, as Alex's Mobs' teeth glint particles. */
    @Override
    public void handleHealthUpdate(byte id) {
        if (id != 68) {
            super.handleHealthUpdate(id);
            return;
        }
        double angle = Math.toRadians(renderYawOffset), radius = width * .8F;
        worldObj.spawnParticle(
            "fireworksSpark",
            posX + radius * Math.sin(Math.PI + angle) + rand.nextGaussian() * .1,
            posY + height * .15F + rand.nextGaussian() * .1,
            posZ + radius * Math.cos(angle) + rand.nextGaussian() * .1,
            motionX,
            motionY,
            motionZ);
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
    public Animation getAnimation() {
        return animation;
    }

    @Override
    public void setAnimation(Animation next) {
        animation = next == null ? NO_ANIMATION : next;
    }

    @Override
    public Animation[] getAnimations() {
        return ANIMATIONS;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("FromBucket", isFromBucket());
        tag.setBoolean("Depressurized", isDepressurized());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setFromBucket(tag.getBoolean("FromBucket"));
        setDepressurized(tag.getBoolean("Depressurized"));
    }

    /**
     * Alex's Mobs' frilled shark {@code AIMelee}: it closes in, slowing within ten blocks while it draws a squid toward
     * its mouth, and bites from under two; players and zombies it rushes.
     */
    private static final class MeleeGoal extends ModernGoal<EntityFrilledShark> {

        MeleeGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive();
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            double speed = 1.0D, distance = mob.getDistanceToEntity(target);
            if (distance < 10) {
                if (distance < 1.9) {
                    mob.startBite();
                    speed = .8F;
                } else {
                    speed = .6F;
                    lookControl().setLookAt(target, 70, 70);
                    if (target instanceof EntitySquid) {
                        float pull = .07F;
                        SquidBehavior.drawToward(
                            (EntitySquid) target,
                            (float) (mob.posX - target.posX) * pull,
                            (float) (mob.posY - target.posY - target.getEyeHeight()) * pull,
                            (float) (mob.posZ - target.posZ) * pull);
                        mob.worldObj.setEntityState(mob, (byte) 68);
                    }
                }
            }
            if (target instanceof EntityZombie || target instanceof EntityPlayer) speed = 1.0D;
            navigation().moveTo(target, speed);
        }
    }
}

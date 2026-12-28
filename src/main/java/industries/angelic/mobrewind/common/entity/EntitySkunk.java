/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.AvoidEntityGoal;
import industries.angelic.behavioral.compat.modern.goal.BreedGoal;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.FollowParentGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TemptGoal;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.block.BlockSkunkSpray;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' skunk: a shy forest animal that flees players and bears. Chased or hurt long enough, it turns its back,
 * stands on its forepaws and sprays, leaving nausea on whatever it hits and stinking spray on the blocks.
 */
public final class EntitySkunk extends EntityAnimal {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' skunk goals. */
    public static final Behavior<EntitySkunk> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntitySkunk>goalSelector()
                .add(0, "float", p -> new FloatGoal<>(p, NAV))
                // Alex's Mobs ranks it with panic, so a skunk fleeing a blow sprays only once it stops running,
                // if its spray hasn't run out by then; here spraying stops the flight.
                .add(0, "spray", SprayGoal::new)
                .add(1, "panic", p -> new PanicGoal<EntitySkunk>(p, NAV, 1.5D) {

                    @Override
                    public void tick() {
                        super.tick();
                        mob.harassedTime += 10;
                    }
                })
                .add(2, "breed", p -> new BreedGoal<>(p, NAV, 1.0D))
                .add(3, "tempt", p -> new TemptGoal<>(p, NAV, 1.1D, EntitySkunk::food, false))
                .add(
                    3,
                    "avoid",
                    p -> new AvoidEntityGoal<EntitySkunk, EntityLivingBase>(
                        p,
                        NAV,
                        EntityLivingBase.class,
                        10.0F,
                        1.3D,
                        1.1D,
                        EntitySkunk::feared) {

                        @Override
                        public boolean canUse() {
                            return super.canUse() && mob.getSprayTime() <= 0;
                        }

                        @Override
                        public boolean canContinueToUse() {
                            return super.canContinueToUse() && mob.getSprayTime() <= 0;
                        }

                        @Override
                        public void tick() {
                            super.tick();
                            if (toAvoid != null) {
                                mob.sprayAt = Vec3.createVectorHelper(toAvoid.posX, toAvoid.posY, toAvoid.posZ);
                                mob.sprayTarget = toAvoid;
                            }
                            mob.harassedTime += 4;
                        }
                    })
                .add(4, "stroll", p -> new RandomStrollGoal<>(p, NAV, 1.0D, 60))
                .add(5, "followParent", p -> new FollowParentGoal<>(p, NAV, 1.0D))
                .add(6, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 6.0F))
                .add(7, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .build(),
            ModernGoals.controls()))
        .walk(WalkProfile.NATURAL)
        .build();

    private static final List<Predicate<ItemStack>> FOODS = new ArrayList<>();
    private static final List<Predicate<EntityLivingBase>> FEARS = new ArrayList<>();
    static {
        // Alex's Mobs breeds it on sweet berries, which 1.7.10 has only with Et Futurum.
        registerFood(s -> s.getItem() == Items.egg);
        registerFear(e -> e instanceof EntityPlayer);
        registerFear(e -> e instanceof EntityGrizzlyBear);
    }

    private static final int SPRAY_TIME = 20;
    private static final byte SPRAY_PARTICLES = 48;

    public float sprayProgress, prevSprayProgress;
    private int harassedTime, sprayCooldown;
    private Vec3 sprayAt;
    /** What it last fled or was hurt by, not saved: after a reload it aims at {@link #sprayAt}. */
    private EntityLivingBase sprayTarget;

    public EntitySkunk(World world) {
        super(world);
        setSize(.85F, .65F);
    }

    /** Lets an item breed and tempt it, besides eggs. */
    public static void registerFood(Predicate<ItemStack> food) {
        FOODS.add(food);
    }

    /** Lets it flee, and in the end spray, something besides players and grizzly bears. */
    public static void registerFear(Predicate<EntityLivingBase> fear) {
        FEARS.add(fear);
    }

    public static boolean food(ItemStack stack) {
        if (stack == null) return false;
        for (Predicate<ItemStack> food : FOODS) if (food.test(stack)) return true;
        return false;
    }

    private static boolean feared(EntityLivingBase entity) {
        if (!AvoidEntityGoal.notCreative(entity)) return false;
        for (Predicate<EntityLivingBase> fear : FEARS) if (fear.test(entity)) return true;
        return false;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(SPRAY_TIME, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25);
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(1);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    public int getSprayTime() {
        return dataWatcher.getWatchableObjectInt(SPRAY_TIME);
    }

    void setSprayTime(int time) {
        dataWatcher.updateObject(SPRAY_TIME, time);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return food(stack);
    }

    @Override
    public EntityAgeable createChild(EntityAgeable mate) {
        return new EntitySkunk(worldObj);
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        return (MobConfig.skunkSpawnRolls <= 1 || rand.nextInt(MobConfig.skunkSpawnRolls) == 0)
            && super.getCanSpawnHere();
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.skunk.idle";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.skunk.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.SKUNK_SPAWN_EGG);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevSprayProgress = sprayProgress;
        int spray = getSprayTime();
        sprayProgress = MathHelper.clamp_float(sprayProgress + (spray > 0 ? 1 : -1), 0, 5);
        if (worldObj.isRemote) return;
        if (spray > 0) {
            setSprayTime(--spray);
            if (spray == 0) lingeringCloud();
            else if (spray % 6 == 0) playSound("mobrewind:entity.skunk.spray", getSoundVolume(), getSoundPitch());
        }
        if (harassedTime > 200 && sprayCooldown == 0 && !isChild()) {
            harassedTime = 0;
            sprayCooldown = 200 + rand.nextInt(200);
            setSprayTime(60 + rand.nextInt(60));
        }
        if (harassedTime > 0) harassedTime--;
        if (sprayCooldown > 0) sprayCooldown--;
        Entity lastHurt = getAITarget();
        if (lastHurt != null) {
            sprayAt = Vec3.createVectorHelper(lastHurt.posX, lastHurt.posY, lastHurt.posZ);
            if (lastHurt instanceof EntityLivingBase) sprayTarget = (EntityLivingBase) lastHurt;
        }
    }

    /**
     * When it stops spraying, its own potion effects go to what stands behind it. Alex's Mobs leaves a lingering cloud
     * of them; 1.7.10 has none, so they land at once.
     */
    private void lingeringCloud() {
        @SuppressWarnings("unchecked")
        List<PotionEffect> effects = new ArrayList<>(getActivePotionEffects());
        if (effects.isEmpty()) return;
        double yaw = Math.toRadians(rotationYaw), x = posX + Math.sin(yaw) * 2.5, y = posY + .4,
            z = posZ - Math.cos(yaw) * 2.5;
        for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(5, 3, 5))) {
            EntityLivingBase e = (EntityLivingBase) o;
            if (e instanceof EntitySkunk || e.getDistanceSq(x, y, z) > 2.5 * 2.5) continue;
            for (PotionEffect effect : effects) e.addPotionEffect(
                new PotionEffect(effect.getPotionID(), effect.getDuration() / 2, effect.getAmplifier()));
        }
    }

    @Override
    public void handleHealthUpdate(byte id) {
        if (id != SPRAY_PARTICLES) {
            super.handleHealthUpdate(id);
            return;
        }
        double yaw = Math.toRadians(rotationYaw), bx = Math.sin(yaw) * .4, bz = -Math.cos(yaw) * .4,
            scale = rand.nextFloat() * .5 + 1;
        for (int i = 0; i < 3; i++) MobRewind.proxy.smelly(
            worldObj,
            posX + bx,
            posY + .4,
            posZ + bz,
            bx * scale + rand.nextGaussian() * .1,
            rand.nextGaussian() * .1,
            bz * scale + rand.nextGaussian() * .1);
    }

    /** Alex's Mobs' spray: back to what it fears, it stands on its forepaws and sprays for three to six seconds. */
    private static final class SprayGoal extends ModernGoal<EntitySkunk> {

        private int actualSprayTime;

        SprayGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.LOOK, Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.getSprayTime() > 0;
        }

        @Override
        public void stop() {
            actualSprayTime = 0;
        }

        @Override
        public void tick() {
            navigation().stop();
            Vec3 at = sprayAt();
            float yaw = (float) Math.toDegrees(Math.atan2(mob.posZ - at.zCoord, mob.posX - at.xCoord)) - 90;
            moveControl().face(yaw, 0);
            if (mob.sprayProgress < 5) return;
            mob.worldObj.setEntityState(mob, SPRAY_PARTICLES);
            if (actualSprayTime++ > 10 && mob.getRNG()
                .nextInt(2) == 0) spray();
        }

        private void spray() {
            float xAdd = mob.getRNG()
                .nextFloat() * 20 - 10,
                yAdd = mob.getRNG()
                    .nextFloat() * 20 - 10;
            double pitch = Math.toRadians(xAdd - mob.rotationPitch), yaw = Math.toRadians(yAdd - mob.rotationYaw),
                back = -5 * Math.cos(pitch);
            Vec3 from = Vec3.createVectorHelper(mob.posX, mob.posY + mob.getEyeHeight(), mob.posZ);
            Vec3 direction = Vec3.createVectorHelper(back * Math.sin(yaw), -5 * Math.sin(pitch), back * Math.cos(yaw));
            Vec3 to = from.addVector(direction.xCoord, direction.yCoord, direction.zCoord);
            // 1.7.10's block trace moves the start it is given, which the entity checks below still need.
            MovingObjectPosition hit = mob.worldObj
                .func_147447_a(Vec3.createVectorHelper(from.xCoord, from.yCoord, from.zCoord), to, false, true, false);
            double reach = 1;
            if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
                ForgeDirection side = ForgeDirection.getOrientation(hit.sideHit);
                BlockSkunkSpray.place(
                    mob.worldObj,
                    hit.blockX + side.offsetX,
                    hit.blockY + side.offsetY,
                    hit.blockZ + side.offsetZ,
                    side.getOpposite());
                reach = hit.hitVec.distanceTo(from) / 5;
            }
            double ex = from.xCoord + direction.xCoord * reach, ey = from.yCoord + direction.yCoord * reach,
                ez = from.zCoord + direction.zCoord * reach;
            net.minecraft.util.AxisAlignedBB box = net.minecraft.util.AxisAlignedBB
                .getBoundingBox(
                    Math.min(from.xCoord, ex),
                    Math.min(from.yCoord, ey + 1.5),
                    Math.min(from.zCoord, ez),
                    Math.max(from.xCoord, ex),
                    Math.max(from.yCoord, ey + 1.5),
                    Math.max(from.zCoord, ez))
                .expand(1, 1, 1);
            @SuppressWarnings("unchecked")
            List<PotionEffect> effects = new ArrayList<>(mob.getActivePotionEffects());
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                if (o instanceof EntitySkunk) continue;
                EntityLivingBase e = (EntityLivingBase) o;
                e.addPotionEffect(new PotionEffect(Potion.confusion.id, 300));
                for (PotionEffect effect : effects) e.addPotionEffect(new PotionEffect(effect));
            }
        }

        /**
         * Where it turns its back: on whatever it fled or was hurt by, wherever that is now. Alex's Mobs aims at where
         * it last saw it while fleeing, which a chaser still closing in has left.
         */
        private Vec3 sprayAt() {
            EntityLivingBase target = mob.sprayTarget;
            if (target != null && target.isEntityAlive()
                && target.worldObj == mob.worldObj
                && mob.getDistanceSqToEntity(target) < 16 * 16)
                return Vec3.createVectorHelper(target.posX, target.posY, target.posZ);
            if (mob.sprayAt != null) return mob.sprayAt;
            EntityLivingBase last = mob.getAITarget();
            if (last != null) return Vec3.createVectorHelper(last.posX, last.posY, last.posZ);
            double yaw = Math.toRadians(mob.rotationYaw);
            return Vec3.createVectorHelper(mob.posX + Math.sin(yaw), mob.posY + .4, mob.posZ - Math.cos(yaw));
        }
    }
}

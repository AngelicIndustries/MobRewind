/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.SemiAquatic;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAILeaveWater;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' murmur: an undead figure in red deep in the caves whose head, a {@link EntityMurmurHead} of its own,
 * strikes out on a neck that stretches up to 64 blocks to bite what it finds, and draws back again. The body only
 * walks, and follows when its quarry gets far off. Hits on the head hurt the body by half.
 * <p>
 * Its head is grown anew each time the body loads rather than saved, so a murmur never ends up with two heads or
 * none, as Alex's Mobs' can after a reload; and Alex's Mobs' head takes hits the body shrugs off and can die apart
 * from it, where this one's never does.
 */
public final class EntityMurmur extends EntityMob implements SemiAquatic {

    private static final NavProfile NAV = NavProfile.MODERN_WALKER;

    /** Alex's Mobs' murmur goals, with its head's pull on the body as a goal of the body's own. */
    public static final Behavior<EntityMurmur> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntityMurmur>targetSelector()
                    .add(0, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                    .build(),
                ModernGoals.<EntityMurmur>goalSelector()
                    .add(0, "float", p -> new FloatGoal<>(p, NAV))
                    .add(1, "leaveWater", p -> new AnimalAILeaveWater<>(p, NAV))
                    .add(1, "followQuarry", FollowQuarryGoal::new)
                    .add(2, "wander", p -> new AnimalAIWanderRanged<>(p, NAV, 55, 1.0D, 14, 7))
                    .build(),
                ModernGoals.controls()))
        .walk(WalkProfile.NATURAL)
        .build();

    private static final int HEAD_ID = 20;

    /** The world tick it last ticked on, for its head to see it went away. */
    long lastTicked;

    public EntityMurmur(World world) {
        super(world);
        setSize(.7F, 1.45F);
        experienceValue = 10;
        lastTicked = world.getTotalWorldTime();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(HEAD_ID, -1);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(48);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(3);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(.3F);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2F);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    /** Modern undead don't drown. */
    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public float getEyeHeight() {
        return height * 1.2F;
    }

    /** Deep in the caves, out of the sky. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.murmurSpawnRolls <= 1 || rand.nextInt(MobConfig.murmurSpawnRolls) == 0)
            && SpawnTerrain.covered(worldObj, x, y, z, MobConfig.murmurMinimumDepth)
            && super.getCanSpawnHere();
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.murmur.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.MURMUR_SPAWN_EGG);
    }

    /** Its kimono one time in ten, else red wool from it; and its elastic tendons, more of each with looting. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        if (rand.nextInt(10) == 0) dropItem(ModItems.UNSETTLING_KIMONO, 1);
        else {
            int wool = rand.nextInt(2) + Math.round(looting * rand.nextFloat());
            if (wool > 0) entityDropItem(new ItemStack(Blocks.wool, wool, 14), 0);
        }
        int tendons = rand.nextInt(3) + Math.round(looting * rand.nextFloat());
        if (tendons > 0) dropItem(ModItems.ELASTIC_TENDON, tendons);
    }

    /** Its head, on either side, if it has one in the world. */
    public EntityMurmurHead getHead() {
        Entity head = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(HEAD_ID));
        return head instanceof EntityMurmurHead ? (EntityMurmurHead) head : null;
    }

    public boolean isAngry() {
        EntityMurmurHead head = getHead();
        return head != null && head.isAngry();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        lastTicked = worldObj.getTotalWorldTime();
        if (worldObj.isRemote || isDead || getHealth() <= 0) return;
        EntityMurmurHead head = getHead();
        if (head != null && !head.isDead && head.getBody() == this && lastTicked - head.lastTicked <= 20) return;
        // A head that went away with its chunk, or never was: grow one.
        if (head != null) head.setDead();
        head = new EntityMurmurHead(worldObj, this);
        worldObj.spawnEntityInWorld(head);
        dataWatcher.updateObject(HEAD_ID, head.getEntityId());
    }

    /** Where its neck leaves its shoulders, bobbing as it walks and toppling with it as it dies. */
    public Vec3 getNeckBottom(float partialTick) {
        double x = prevPosX + (posX - prevPosX) * partialTick, y = prevPosY + (posY - prevPosY) * partialTick,
            z = prevPosZ + (posZ - prevPosZ) * partialTick;
        double ox = 0, oy = height - .4F + walkBounce(partialTick), oz = 0;
        if (deathTime > 0) {
            float f = MathHelper.sqrt_float((deathTime + partialTick - 1) / 20F * 1.6F);
            if (f > 1) f = 1;
            ox += f * .1F;
            oy += f * .4F;
            // Over on its side about z, then turned with its body.
            double roll = f * Math.PI / 2, cos = Math.cos(roll), sin = Math.sin(roll);
            double rx = ox * cos + oy * sin, ry = oy * cos - ox * sin;
            double yaw = -renderYawOffset * Math.PI / 180, cy = Math.cos(yaw), sy = Math.sin(yaw);
            ox = rx * cy + oz * sy;
            oz = oz * cy - rx * sy;
            oy = ry;
        }
        return Vec3.createVectorHelper(x + ox, y + oy, z + oz);
    }

    /** How high its walk bobs it. */
    public double walkBounce(float partialTick) {
        float amount = prevLimbSwingAmount + (limbSwingAmount - prevLimbSwingAmount) * partialTick;
        float swing = limbSwing - limbSwingAmount * (1 - partialTick);
        return Math.abs(Math.sin(swing * .9F) * amount * .25D);
    }

    @Override
    public boolean shouldEnterWater() {
        return false;
    }

    @Override
    public boolean shouldLeaveWater() {
        return true;
    }

    @Override
    public boolean shouldStopMoving() {
        return false;
    }

    @Override
    public int getWaterSearchRange() {
        return 5;
    }

    /**
     * What Alex's Mobs' head attack does to the body: with its head striking for three seconds and the quarry more
     * than 16 blocks off, it walks after it.
     */
    private static final class FollowQuarryGoal extends ModernGoal<EntityMurmur> {

        FollowQuarryGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean pulled() {
            EntityLivingBase target = mob.getAttackTarget();
            EntityMurmurHead head = mob.getHead();
            return target != null && target.isEntityAlive()
                && head != null
                && head.attackTicks > 30
                && mob.getDistanceToEntity(target) > 16;
        }

        @Override
        public boolean canUse() {
            return pulled();
        }

        @Override
        public boolean canContinueToUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive() && !navigation().isDone();
        }

        @Override
        public void start() {
            navigation().moveTo(mob.getAttackTarget(), 1.35D);
        }

        @Override
        public void tick() {
            if (pulled() && mob.ticksExisted % 10 == 0) navigation().moveTo(mob.getAttackTarget(), 1.35D);
        }
    }
}

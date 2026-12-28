/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' skreecher: a small blind deep-cave creature that hangs from the ceiling by its tongue, creeps along it
 * and, finding a player below, follows them and claps and screeches to call the cave down on them.
 * <p>
 * 1.7.10 has no deep dark, sculk or wardens: it spawns deep in dark stone caves, and its clapping sets the monsters
 * nearby that can hear it on its quarry, as Alex's Mobs' angers wardens. {@link MobConfig#skreecherAlarm} turns that
 * off.
 */
public final class EntitySkreecher extends EntityMob {

    private static final NavProfile WALK = NavProfile.MODERN_WALKER;

    /** On foot by path; on the ceiling through the air, as Alex's Mobs' flying navigator. */
    private static final NavProfile NAV = WALK.whenever(EntitySkreecher::isClinging, NavProfile.of(Free.flyer()));

    /** Alex's Mobs' skreecher goals. */
    public static final Behavior<EntitySkreecher> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntitySkreecher>targetSelector()
                .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                .add(
                    2,
                    "players",
                    p -> new EntityAINearestTarget3D<EntitySkreecher, EntityPlayer>(p, NAV, EntityPlayer.class, true) {

                        // It hears the whole column below and above it.
                        @Override
                        protected AxisAlignedBB getTargetSearchArea(double range) {
                            AxisAlignedBB box = mob.boundingBox.expand(16, 1, 16);
                            return AxisAlignedBB.getBoundingBox(box.minX, 0, box.minZ, box.maxX, 256, box.maxZ);
                        }
                    })
                .build(),
            ModernGoals.<EntitySkreecher>goalSelector()
                .add(0, "float", p -> new FloatGoal<>(p, NAV))
                .add(2, "followTarget", FollowTargetGoal::new)
                .add(3, "wander", WanderUpsideDownGoal::new)
                .add(6, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                .add(7, "lookAtLiving", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityLivingBase.class, 30.0F))
                .build(),
            ModernGoals.controls()))
        .walk(WalkProfile.NATURAL)
        // Its ceiling move control pushes 0.035 a tick toward where it goes, facing its target if it has one.
        .motor(
            SwitchMotor.flying(
                EntitySkreecher::isClinging,
                FlightMotor.Profile.thrust(.7F)
                    .facingTarget(true)))
        .build();

    private static final int FLAGS = 20, DIST_TO_CEILING = 21;
    private static final int FLAG_CLINGING = 1, FLAG_JUMPING_UP = 2, FLAG_CLAPPING = 4;
    private static final float MAX_DIST_TO_CEILING = 4;

    public float prevClingProgress, clingProgress, prevClapProgress, clapProgress, prevDistanceToCeiling;
    private int clapTick, clingCooldown;
    private boolean hasRaisedAlarm;

    public EntitySkreecher(World world) {
        super(world);
        setSize(.99F, 1.35F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLAGS, (byte) 0);
        dataWatcher.addObject(DIST_TO_CEILING, 0F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(1);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2F);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(64);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    private boolean flag(int bit) {
        return (dataWatcher.getWatchableObjectByte(FLAGS) & bit) != 0;
    }

    private void flag(int bit, boolean on) {
        byte flags = dataWatcher.getWatchableObjectByte(FLAGS);
        dataWatcher.updateObject(FLAGS, (byte) (on ? flags | bit : flags & ~bit));
    }

    public boolean isClinging() {
        return flag(FLAG_CLINGING);
    }

    void setClinging(boolean clinging) {
        flag(FLAG_CLINGING, clinging);
    }

    public boolean isJumpingUp() {
        return flag(FLAG_JUMPING_UP);
    }

    public boolean isClapping() {
        return flag(FLAG_CLAPPING);
    }

    void setClapping(boolean clapping) {
        flag(FLAG_CLAPPING, clapping);
        if (!clapping) clapTick = 0;
    }

    /** How far below the ceiling it hangs, its tongue's length. */
    public float getDistanceToCeiling() {
        return dataWatcher.getWatchableObjectFloat(DIST_TO_CEILING);
    }

    private void setDistanceToCeiling(float distance) {
        dataWatcher.updateObject(DIST_TO_CEILING, distance);
    }

    /** The first block above that is solid underneath. */
    int ceilingOf(int x, int y, int z) {
        while (!worldObj.isSideSolid(x, y, z, ForgeDirection.DOWN) && y < worldObj.getHeight()) y++;
        return y;
    }

    private float distanceToCeiling() {
        int ceiling = ceilingOf(
            MathHelper.floor_double(posX),
            MathHelper.floor_double(posY),
            MathHelper.floor_double(posZ));
        return (float) (ceiling - boundingBox.maxY);
    }

    /** Deep in dark stone caves, never where it could see the sky. */
    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return (MobConfig.skreecherSpawnRolls <= 1 || rand.nextInt(MobConfig.skreecherSpawnRolls) == 0)
            && SpawnTerrain.covered(worldObj, x, y, z, 44)
            && worldObj.getBlock(x, y - 1, z)
                .getMaterial() == Material.rock
            && super.getCanSpawnHere();
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.skreecher.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public ItemStack getPickedResult(MovingObjectPosition hit) {
        return new ItemStack(ModItems.SKREECHER_SPAWN_EGG);
    }

    /** A skreecher soul, when a player kills it. */
    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {
        if (byPlayer) dropItem(ModItems.SKREECHER_SOUL, 1);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!worldObj.isRemote) {
            setClinging(false);
            setClapping(false);
            clingCooldown = 200 + rand.nextInt(200);
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevClapProgress = clapProgress;
        prevClingProgress = clingProgress;
        prevDistanceToCeiling = getDistanceToCeiling();
        boolean clingVisually = isClinging() || isJumpingUp();
        if (clingVisually && clingProgress < 5) clingProgress++;
        if (!clingVisually && clingProgress > 0 && getDistanceToCeiling() == 0) clingProgress--;
        clapProgress = MathHelper.clamp_float(clapProgress + (isClapping() ? 1 : -1), 0, 5);
        if (worldObj.isRemote) return;
        float ceiling = distanceToCeiling(), gap = Math.max(ceiling - getDistanceToCeiling(), 0);
        if (isClinging()) {
            if (ceiling > MAX_DIST_TO_CEILING || !isEntityAlive() || clingCooldown > 0 || isInWater())
                setClinging(false);
            float goal = Math.min(ceiling, MAX_DIST_TO_CEILING), now = getDistanceToCeiling();
            if (now < goal) setDistanceToCeiling(Math.min(goal, prevDistanceToCeiling + .15F));
            if (now > goal) setDistanceToCeiling(Math.max(goal, prevDistanceToCeiling - .15F));
            if (getDistanceToCeiling() < 1) gap = -.03F;
            motionY += gap * .5F;
        } else {
            if (ceiling < MAX_DIST_TO_CEILING && clingCooldown <= 0) setClinging(true);
            setDistanceToCeiling(Math.max(0, prevDistanceToCeiling - .5F));
            if (onGround && clingCooldown <= 0
                && !isJumpingUp()
                && isEntityAlive()
                && rand.nextFloat() < .0085F
                && ceiling > MAX_DIST_TO_CEILING
                && !canSeeSky()) flag(FLAG_JUMPING_UP, true);
        }
        if (isJumpingUp()) {
            if (isEntityAlive() && !canSeeSky() && (!isCollidedVertically || onGround)) {
                setDistanceToCeiling(1.5F);
                motionY += .2F;
            } else flag(FLAG_JUMPING_UP, false);
        }
        if (clingCooldown > 0) clingCooldown--;
        if (!isEntityAlive() || clingCooldown > 0 && isClinging()) motionY -= .25;
        if (isClapping()) clap();
        float width = .99F, height = isClinging() ? .95F : 1.35F;
        if (this.height != height) {
            double x = posX, y = posY, z = posZ;
            setSize(width, height);
            setPosition(x, y, z);
        }
    }

    private boolean canSeeSky() {
        return worldObj.canBlockSeeTheSky(
            MathHelper.floor_double(posX),
            MathHelper.floor_double(posY),
            MathHelper.floor_double(posZ));
    }

    /**
     * Clapping, it screeches and calls; after five seconds it raises the alarm once, then stops with its quarry out of
     * sight.
     */
    private void clap() {
        if (!isEntityAlive() || clingCooldown > 0) return;
        if (clapTick % 8 == 0) {
            playSound("mobrewind:entity.skreecher.clap", getSoundVolume() * 3, getSoundPitch());
            industries.angelic.mobrewind.common.block.BlockSculkBoomer.hear(worldObj, posX, posY, posZ);
            worldObj.setEntityState(this, (byte) 66);
            alarm();
        } else
            if (clapTick % 15 == 0) playSound("mobrewind:entity.skreecher.call", getSoundVolume() * 4, getSoundPitch());
        if (clapTick >= 100 && !hasRaisedAlarm) hasRaisedAlarm = true;
        clapTick++;
        EntityLivingBase target = getAttackTarget();
        if (target == null || !target.isEntityAlive()
            || !canEntityBeSeen(target)
            || target.isPotionActive(Potion.invisibility)
            || isPotionActive(Potion.blindness)
            || Math.hypot(target.posX - posX, target.posZ - posZ) > 20) setClapping(false);
    }

    /** What would be wardens in modern versions: monsters around that can see it take its quarry. */
    private void alarm() {
        EntityLivingBase target = getAttackTarget();
        if (!MobConfig.skreecherAlarm || target == null) return;
        AxisAlignedBB box = AxisAlignedBB
            .getBoundingBox(posX - 35, posY - 25, posZ - 35, posX + 35, posY + (isClinging() ? 5 : 25), posZ + 35);
        for (Object o : worldObj.getEntitiesWithinAABB(EntityCreature.class, box)) {
            EntityCreature monster = (EntityCreature) o;
            if (monster == this || !(monster instanceof IMob) || monster instanceof EntitySkreecher) continue;
            if (!monster.canEntityBeSeen(this)) continue;
            // New-AI monsters chase their attack target, old-AI ones their entity to attack.
            if (monster.getAttackTarget() == null) monster.setAttackTarget(target);
            if (monster.getEntityToAttack() == null) monster.setTarget(target);
        }
    }

    /** A burst of sound rings out from it. */
    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public void handleHealthUpdate(byte id) {
        if (id != 66) {
            super.handleHealthUpdate(id);
            return;
        }
        double dir = isClinging() ? -.5 : .1;
        for (int i = 0; i < 6; i++) worldObj.spawnParticle(
            "note",
            posX + (rand.nextDouble() - .5) * width,
            posY + getEyeHeight(),
            posZ + (rand.nextDouble() - .5) * width,
            rand.nextDouble(),
            dir,
            0);
    }

    /** Hanging from the ceiling it swims through the air with drag; on foot it walks. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote || !isClinging() || isInWater()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        moveFlying(strafe, forward, getAIMoveSpeed());
        moveEntity(motionX, motionY, motionZ);
        motionX *= .75;
        motionY *= .75;
        motionZ *= .75;
        MobLocomotion.updateHorizontalGait(this);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Clinging", isClinging());
        tag.setDouble("CeilDist", getDistanceToCeiling());
        tag.setBoolean("RaisedAlarm", hasRaisedAlarm);
        tag.setInteger("ClingCooldown", clingCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setClinging(tag.getBoolean("Clinging"));
        setDistanceToCeiling((float) tag.getDouble("CeilDist"));
        hasRaisedAlarm = tag.getBoolean("RaisedAlarm");
        clingCooldown = tag.getInteger("ClingCooldown");
    }

    /**
     * Alex's Mobs' skreecher {@code FollowTargetGoal}: it screeches on finding its quarry, follows along the ceiling
     * or the ground, and claps once within two and a half blocks.
     */
    private static final class FollowTargetGoal extends ModernGoal<EntitySkreecher> {

        FollowTargetGoal(String path) {
            super(path, NAV);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive() && mob.clingCooldown <= 0;
        }

        @Override
        public void start() {
            mob.playSound("mobrewind:entity.skreecher.detect", mob.getSoundVolume() * 6, mob.getSoundPitch());
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            if (mob.isClinging()) {
                int ceiling = mob.ceilingOf(
                    MathHelper.floor_double(target.posX),
                    MathHelper.floor_double(target.posY) + 1,
                    MathHelper.floor_double(target.posZ));
                navigation().moveTo(target.posX, ceiling - random().nextFloat() * 4, target.posZ, 1.2F);
            } else navigation().moveTo(target.posX, target.posY, target.posZ, 1.0D);
            lookControl().setLookAt(target, 360, 180);
            if (Math.hypot(target.posX - mob.posX, target.posZ - mob.posZ) < 2.5 && mob.clingCooldown == 0)
                mob.setClapping(true);
        }
    }

    /**
     * Alex's Mobs' {@code WanderUpsideDownGoal}: on the ceiling it creeps to a spot under it within sixteen blocks.
     * Alex's Mobs means to try fifteen spots but takes the first, open sky or floor alike, as it looks for the ceiling
     * from four blocks down, and drops off ceiling edges going there; this one keeps to open spots at its height under
     * a ceiling not far above its own.
     */
    private static final class WanderUpsideDownGoal extends RandomStrollGoal<EntitySkreecher> {

        WanderUpsideDownGoal(String path) {
            super(path, NAV, 1.0D, 25, true);
        }

        @Override
        protected Vec3 getPosition() {
            if (!mob.isClinging()) return super.getPosition();
            int y = MathHelper.floor_double(mob.posY);
            for (int i = 0; i < 15; i++) {
                int x = MathHelper.floor_double(mob.posX) + random().nextInt(32) - 16,
                    z = MathHelper.floor_double(mob.posZ) + random().nextInt(32) - 16;
                if (!mob.worldObj.isAirBlock(x, y, z)) continue;
                int ceiling = mob.ceilingOf(x, y, z), below = ceiling - 1 - random().nextInt(4);
                if (ceiling > y + 6 || !mob.worldObj.isAirBlock(x, below, z)) continue;
                return Vec3.createVectorHelper(x + .5, below + .5, z + .5);
            }
            return null;
        }
    }
}

/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.LookGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.SwitchMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.soulvulture.SoulVultureRegistry;
import industries.angelic.mobrewind.common.entity.ai.SoulVultureGoals;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Undead, fireproof perch hunter. All flight and hit transactions are server authoritative. */
public final class EntitySoulVulture extends EntityMob {

    /** {@code GroundPathNavigatorWide} on foot, {@code DirectPathNavigator} in the air. */
    private static final NavProfile NAV = NavProfile.MODERN_WALKER.whenever(
        EntitySoulVulture::isFlying,
        NavProfile.of(Free.flyer())
            .direct());

    public static final Behavior<EntitySoulVulture> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntitySoulVulture>targetSelector()
                    .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false, EntitySoulVulture.class))
                    .add(2, "players", p -> new EntityAINearestTarget3D<>(p, NAV, EntityPlayer.class, true))
                    .add(
                        2,
                        "piglins",
                        p -> new EntityAINearestTarget3D<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            10,
                            true,
                            false,
                            SoulVultureRegistry::isPiglin))
                    .add(
                        3,
                        "villagers",
                        p -> new EntityAINearestTarget3D<>(
                            p,
                            NAV,
                            EntityLivingBase.class,
                            10,
                            true,
                            false,
                            SoulVultureRegistry::isVillager))
                    .build(),
                ModernGoals.<EntitySoulVulture>goalSelector()
                    .add(1, "circlePerch", p -> new SoulVultureGoals.Circle(p, NAV))
                    .add(2, "flyRandom", p -> new SoulVultureGoals.RandomFlight(p, NAV))
                    .add(3, "tackle", p -> new SoulVultureGoals.Tackle(p, NAV))
                    .add(4, "lookAtPlayer", p -> new LookGoals.LookAtPlayer<>(p, NAV, EntityPlayer.class, 20.0F))
                    .add(5, "lookAround", p -> new LookGoals.RandomLookAround<>(p, NAV))
                    .build(),
                // Its flight control arrives within 0.3 blocks.
                ModernGoals.controls(mob -> false, 0.3D)))
        .walk(WalkProfile.NATURAL)
        // FlightMoveController's push in the air, facing where it is sent, walking on foot.
        .motor(
            SwitchMotor.flying(
                EntitySoulVulture::isFlying,
                FlightMotor.Profile.thrust(1.0F)
                    .facingCourse()))
        .build();

    private static final int FLY = 20, TACKLE = 21, SOUL = 22;
    private ChunkCoordinates perch;
    private int perchSearchCooldown, landingCooldown, tackleCooldown;
    public float prevFlyProgress, flyProgress, prevTackleProgress, tackleProgress;
    /** How long its circling goal has circled its perch, for QA. */
    public int circleTicks;

    public EntitySoulVulture(World world) {
        super(world);
        setSize(.9F, 1.3F);
        isImmuneToFire = true;
        experienceValue = 5;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLY, (byte) 0);
        dataWatcher.addObject(TACKLE, (byte) 0);
        dataWatcher.addObject(SOUL, 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(12);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(4);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(18);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.25F);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    public boolean isFlying() {
        return dataWatcher.getWatchableObjectByte(FLY) != 0;
    }

    public void setFlying(boolean value) {
        if (value && !AirTravel.canFly(this)) value = false;
        if (value == isFlying()) return;
        dataWatcher.updateObject(FLY, (byte) (value ? 1 : 0));
        fallDistance = 0;
    }

    public boolean isTackling() {
        return dataWatcher.getWatchableObjectByte(TACKLE) != 0;
    }

    public void setTackling(boolean value) {
        dataWatcher.updateObject(TACKLE, (byte) (value ? 1 : 0));
    }

    public int getSoulLevel() {
        return dataWatcher.getWatchableObjectInt(SOUL);
    }

    public void setSoulLevel(int value) {
        dataWatcher.updateObject(SOUL, MathHelper.clamp_int(value, 0, 5));
    }

    public boolean hasSoulHeart() {
        return getSoulLevel() > 2;
    }

    public ChunkCoordinates getPerchPos() {
        return perch == null ? null : new ChunkCoordinates(perch);
    }

    public void setPerchPos(ChunkCoordinates value) {
        perch = value == null ? null : new ChunkCoordinates(value);
    }

    public int getLandingCooldown() {
        return landingCooldown;
    }

    public int getTackleCooldown() {
        return tackleCooldown;
    }

    public void setLandingCooldown(int value) {
        landingCooldown = MathHelper.clamp_int(value, 0, 1600);
    }

    /** As its perch circling ends: free to dive at once. */
    public void resetTackleCooldown() {
        tackleCooldown = 0;
    }

    public boolean shouldSwoop() {
        return validVictim(getAttackTarget()) && tackleCooldown == 0;
    }

    public boolean validVictim(EntityLivingBase v) {
        return v != null && v != this
            && v.isEntityAlive()
            && v.worldObj == worldObj
            && !(v instanceof EntityPlayer && ((EntityPlayer) v).capabilities.disableDamage);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        prevFlyProgress = flyProgress;
        prevTackleProgress = tackleProgress;
        flyProgress = MathHelper.clamp_float(flyProgress + (isFlying() ? 1 : -1), 0, 5);
        tackleProgress = MathHelper.clamp_float(tackleProgress + (isTackling() ? 1 : -1), 0, 5);
        if (worldObj.isRemote) {
            if (hasSoulHeart()) spawnSoulTrail();
            return;
        }
        if (perchSearchCooldown > 0) --perchSearchCooldown;
        EntityLivingBase victim = getAttackTarget();
        if (victim != null && !validVictim(victim)) {
            setAttackTarget(null);
            victim = null;
            setTackling(false);
        }
        if (victim != null) perch = new ChunkCoordinates(
            MathHelper.floor_double(victim.posX),
            MathHelper.floor_double(victim.posY) + 7,
            MathHelper.floor_double(victim.posZ));
        else if (perch != null && !isPerchBlock(perch)) perch = null;
        if (perch == null && perchSearchCooldown == 0) {
            perchSearchCooldown = 20 + rand.nextInt(20);
            perch = findNewPerchPos();
        }
        if (!isFlying() && (landingCooldown == 0 || victim != null)) setFlying(true);
        if (landingCooldown > 0 && isFlying() && onGround && victim == null) setFlying(false);
        if (landingCooldown > 0) --landingCooldown;
        if (tackleCooldown > 0) --tackleCooldown;
        if (MobRewind.isDebugMode() && hasCustomNameTag()
            && getCustomNameTag().startsWith("SoulVultureTrace")
            && ticksExisted <= 2400
            && ticksExisted % 10 == 0) trace("TICK");
    }

    public boolean isPerchBlock(ChunkCoordinates p) {
        return p != null && p.posY >= 0
            && p.posY < 254
            && worldObj.blockExists(p.posX, p.posY, p.posZ)
            && worldObj.isAirBlock(p.posX, p.posY + 1, p.posZ)
            && worldObj.isAirBlock(p.posX, p.posY + 2, p.posZ)
            && SoulVultureRegistry.isPerch(worldObj, p.posX, p.posY, p.posZ);
    }

    public ChunkCoordinates findNewPerchPos() {
        ChunkCoordinates below = new ChunkCoordinates(
            MathHelper.floor_double(posX),
            MathHelper.floor_double(boundingBox.minY - .2),
            MathHelper.floor_double(posZ));
        if (isPerchBlock(below)) return below;
        ChunkCoordinates result = null;
        for (int i = 0; i < 15; i++) {
            int x = MathHelper.floor_double(posX) + rand.nextInt(14) - 7,
                z = MathHelper.floor_double(posZ) + rand.nextInt(14) - 7,
                y = Math.min(253, MathHelper.floor_double(posY) + 3);
            if (!worldObj.blockExists(x, y, z)) continue;
            while (y > 1 && worldObj.isAirBlock(x, y, z)) y--;
            ChunkCoordinates p = new ChunkCoordinates(x, y, z);
            if (isPerchBlock(p)) result = p;
        }
        return result;
    }

    public boolean clearTarget(double x, double y, double z) {
        if (y < 1 || y + height >= 256
            || !worldObj
                .blockExists(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z)))
            return false;
        AxisAlignedBB box = boundingBox.copy()
            .offset(x - posX, y - posY, z - posZ);
        return worldObj.func_147461_a(box)
            .isEmpty()
            && worldObj.func_147447_a(
                Vec3.createVectorHelper(posX, posY + getEyeHeight(), posZ),
                Vec3.createVectorHelper(x, y + height * .5, z),
                false,
                true,
                false) == null;
    }

    public boolean landOnPerch() {
        if (getAttackTarget() != null || !isPerchBlock(perch)) return false;
        double x = perch.posX + .5, z = perch.posZ + .5, y = perch.posY + 1;
        // Only settle on the actual support, never an unrelated ceiling collision or near-miss alongside it.
        if (Math.abs(posX - x) > .25 || Math.abs(posZ - z) > .25 || posY < y - .01 || posY > y + .35) return false;
        if (worldObj.func_147461_a(
            boundingBox.copy()
                .offset(0, -.36, 0))
            .isEmpty()) return false;
        setFlying(false);
        motionX = motionY = motionZ = 0;
        landingCooldown = 400 + rand.nextInt(1200);
        trace("LAND");
        return true;
    }

    public boolean tackle(EntityLivingBase victim) {
        if (worldObj.isRemote || tackleCooldown > 0
            || !validVictim(victim)
            || getAttackTarget() != victim
            || !canEntityBeSeen(victim)
            || !clearEye(this)
            || !clearEye(victim)
            || !boundingBox.expand(.3, .3, .3)
                .intersectsWith(victim.boundingBox))
            return false;
        tackleCooldown = 100 + rand.nextInt(200);
        float dmg = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        float before = victim.getHealth() + victim.getAbsorptionAmount();
        double mx = victim.motionX, my = victim.motionY, mz = victim.motionZ;
        victim.attackEntityFrom(DamageSource.causeMobDamage(this), dmg);
        boolean accepted = victim.getHealth() + victim.getAbsorptionAmount() < before;
        if (!accepted) {
            victim.motionX = mx;
            victim.motionY = my;
            victim.motionZ = mz;
        }
        if (accepted && isEntityAlive() && getHealth() < getMaxHealth() - dmg && getSoulLevel() < 5) {
            setSoulLevel(getSoulLevel() + 1);
            heal(dmg);
            worldObj.setEntityState(this, (byte) 68);
        }
        setTackling(false);
        trace(accepted ? "STEAL_HIT" : "HIT_REJECTED");
        return accepted;
    }

    private boolean clearEye(EntityLivingBase e) {
        double y = e.posY + e.getEyeHeight();
        return worldObj
            .func_147461_a(
                AxisAlignedBB
                    .getBoundingBox(e.posX - .001, y - .001, e.posZ - .001, e.posX + .001, y + .001, e.posZ + .001))
            .isEmpty();
    }

    @Override
    public boolean attackEntityAsMob(net.minecraft.entity.Entity target) {
        return target instanceof EntityLivingBase && tackle((EntityLivingBase) target);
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
            MobLocomotion.updateHorizontalGait(this);
            return;
        }
        if (!isFlying()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        double drag = isInWater() ? .8 : handleLavaMovement() ? .5 : .91F;
        AirTravel.travel(this, drag, drag == .91F ? .98 : drag);
        MobLocomotion.updateHorizontalGait(this);
        fallDistance = 0;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected void func_145780_a(int x, int y, int z, Block b) {}

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY),
            z = MathHelper.floor_double(posZ);
        return worldObj.difficultySetting != EnumDifficulty.PEACEFUL
            && SoulVultureRegistry.isSpawnBase(worldObj, x, y - 1, z)
            && World.doesBlockHaveSolidTopSurface(worldObj, x, y - 1, z)
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && !worldObj.isAnyLiquid(boundingBox)
            && (MobConfig.soulVultureSpawnRolls <= 0 || rand.nextInt(MobConfig.soulVultureSpawnRolls) == 0);
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.soul_vulture.ambient";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.soul_vulture.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    @Override
    protected void dropFewItems(boolean recent, int looting) {
        int bones = rand.nextInt(3) + Math.round(rand.nextFloat() * Math.max(0, looting)),
            coal = rand.nextInt(2) + Math.round(rand.nextFloat() * Math.max(0, looting));
        if (bones > 0) dropItem(Items.bone, bones);
        if (coal > 0) dropItem(Items.coal, coal);
        if (hasSoulHeart() && rand.nextBoolean()) dropItem(ModItems.SOUL_HEART, 1);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setBoolean("Flying", isFlying());
        n.setInteger("SoulLevel", getSoulLevel());
        n.setInteger("LandingCooldown", landingCooldown);
        if (perch != null) {
            n.setInteger("PerchX", perch.posX);
            n.setInteger("PerchY", perch.posY);
            n.setInteger("PerchZ", perch.posZ);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        setFlying(n.getBoolean("Flying"));
        setSoulLevel(n.getInteger("SoulLevel"));
        setLandingCooldown(n.getInteger("LandingCooldown"));
        perch = n.hasKey("PerchX", 99) && n.hasKey("PerchY", 99)
            && n.hasKey("PerchZ", 99)
            && n.getInteger("PerchY") >= 0
            && n.getInteger("PerchY") < 254
                ? new ChunkCoordinates(n.getInteger("PerchX"), n.getInteger("PerchY"), n.getInteger("PerchZ"))
                : null;
        setTackling(false);
        tackleCooldown = perchSearchCooldown = 0;
    }

    @Override
    public void handleHealthUpdate(byte id) {
        if (id == 68) {
            for (int i = 0, n = 6 + rand.nextInt(3); i < n; i++) MobRewind.proxy.spawnSoulVultureParticle(
                false,
                posX + (rand.nextFloat() - .5) * width,
                posY + height * (.5 + rand.nextFloat() * .5),
                posZ + (rand.nextFloat() - .5) * width,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02,
                rand.nextGaussian() * .02);
        } else super.handleHealthUpdate(id);
    }

    private void spawnSoulTrail() {
        double radius = .25 + rand.nextFloat(), spread = 15 + 65 * flyProgress * .2 + rand.nextInt(5),
            angle = Math.toRadians((rand.nextBoolean() ? 1 : -1) * (spread + 180) + renderYawOffset),
            yaw = Math.toRadians(renderYawOffset), speed = Math
                .sqrt(Math.pow(posX - prevPosX, 2) + Math.pow(posY - prevPosY, 2) + Math.pow(posZ - prevPosZ, 2));
        MobRewind.proxy.spawnSoulVultureParticle(
            true,
            posX + radius * Math.sin(Math.PI + angle),
            posY + .2 + rand.nextFloat() * .3,
            posZ + radius * Math.cos(angle),
            -speed * Math.sin(Math.PI + yaw),
            rand.nextFloat() * .1,
            -speed * Math.cos(yaw));
    }

    public void trace(String state) {
        if (MobRewind.isDebugMode()) MobRewind.LOG.info(
            "[SoulVultureTrace] {} id={} tick={} pos={},{},{} velocity={},{},{} yaw={} body={} fly={} tackle={} soul={} health={} perch={} rest={} attackCd={} intent={}",
            state,
            getEntityId(),
            ticksExisted,
            posX,
            posY,
            posZ,
            motionX,
            motionY,
            motionZ,
            rotationYaw,
            renderYawOffset,
            isFlying(),
            isTackling(),
            getSoulLevel(),
            getHealth(),
            perch,
            landingCooldown,
            tackleCooldown,
            "-");
    }
}

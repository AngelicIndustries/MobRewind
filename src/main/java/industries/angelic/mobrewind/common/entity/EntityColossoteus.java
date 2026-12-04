package industries.angelic.mobrewind.common.entity;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import industries.angelic.behavioral.compat.alexsmobs.goal.EntityAINearestTarget3D;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.common.entity.ai.ColossoteusCombatRules;
import industries.angelic.mobrewind.common.entity.ai.ColossoteusGoals;
import industries.angelic.mobrewind.common.entity.ai.ColossoteusMotor;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;
import industries.angelic.mobrewind.thirdparty.ThirdPartyAssets;
import io.netty.buffer.ByteBuf;

/** Original 1.7.10 implementation. Geometry, animations and sounds come only from the user's original jar. */
public final class EntityColossoteus extends EntityMob
    implements GeoEntity, IEntityMultiPart, IEntityAdditionalSpawnData {

    public static final int ROAR = 1, BITE = 2, SONAR = 3;

    /**
     * It swims through water its whole body fits in. Paths across open water are short searches; a smaller budget
     * keeps one it can't finish from costing a tick, as each step of its body checks a hundred and forty blocks.
     */
    private static final NavProfile NAV = NavProfile.of(Free.swimmer())
        .withBudget(400, 400);

    public static final Behavior<EntityColossoteus> BEHAVIOR = Behavior.builder(
        Nodes.parallel(
            "ai",
            ModernGoals.<EntityColossoteus>targetSelector()
                .add(0, "reengage", p -> new ColossoteusGoals.Reengage(p, NAV))
                .add(1, "hurtBy", p -> new TargetGoals.HurtBy<>(p, NAV, false))
                .add(2, "players", p -> new Prey<EntityPlayer>(p, EntityPlayer.class, 10, target -> true) {

                    private boolean retaining;

                    @Override
                    public boolean canContinueToUse() {
                        retaining = true;
                        try {
                            return super.canContinueToUse();
                        } finally {
                            retaining = false;
                        }
                    }

                    @Override
                    protected double getFollowDistance() {
                        // It finds prey as far as it follows, but keeps it through a wide turn of its long body.
                        return retaining ? Math.max(64, super.getFollowDistance()) : super.getFollowDistance();
                    }
                })
                // Not in the original: it takes villagers as it takes players.
                .add(3, "villagers", p -> new Prey<>(p, EntityVillager.class, 10, target -> true))
                .add(
                    4,
                    "swimmers",
                    p -> new Prey<>(
                        p,
                        EntityLivingBase.class,
                        20,
                        e -> e instanceof EntityWaterMob || e instanceof EntityCachalotWhale
                            || e instanceof EntityOrca))
                .build(),
            ModernGoals.<EntityColossoteus>goalSelector()
                .add(0, "escapeShallows", p -> new ColossoteusGoals.EscapeShallows(p, NAV))
                .add(1, "retreat", p -> new ColossoteusGoals.Retreat(p, NAV))
                .add(2, "leap", p -> new ColossoteusGoals.Leap(p, NAV))
                .add(3, "sonar", p -> new ColossoteusGoals.Sonar(p, NAV))
                .add(4, "hunt", p -> new ColossoteusGoals.Hunt(p, NAV))
                .add(5, "wander", p -> new ColossoteusGoals.Wander(p, NAV))
                .build(),
            // Its motor stops within 0.6 blocks of where it is sent, not within its size as modern's would.
            ModernGoals.controls(EntityColossoteus::isNoAI, 0.6)))
        .motor((body, behavior) -> new ColossoteusMotor(body))
        .headAlongBody()
        .rotationOwnedByMob()
        .build();

    /** How long it passes over prey it gave up on as out of its reach, as a villager standing back from the shore. */
    private static final int GIVE_UP_TIME = 400;

    /**
     * Its target goals, which pass over prey it gave up on for a while: the nearest prey is often one it can't reach,
     * and taking it again at once kept it waiting on it while others stood within a leap.
     */
    private static class Prey<T extends EntityLivingBase> extends EntityAINearestTarget3D<EntityColossoteus, T> {

        Prey(String path, Class<T> type, int chance, java.util.function.Predicate<T> which) {
            super(path, NAV, type, chance, false, false, which);
        }

        @Override
        protected boolean canAttack(EntityLivingBase target) {
            return !mob.gaveUpOn(target) && super.canAttack(target);
        }
    }

    private final java.util.Map<Entity, Integer> givenUp = new java.util.WeakHashMap<>();
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    /** What its goals ask of its motor, and what the motor asks of its travel. */
    private ColossoteusMotor.Depth swimDepth = ColossoteusMotor.Depth.DEEP;
    private Float aimPitch;
    public float swimVertical, swimThrust;
    public double waterCeiling = Double.POSITIVE_INFINITY, waterFloor = Double.NEGATIVE_INFINITY;
    private int biteCooldown, sonarCooldown, leapCooldown;
    /** Its answer to being shot from where it can't reach: see {@link ColossoteusGoals.Retreat}. */
    private final ColossoteusCombatRules.RangedPressure pressure = new ColossoteusCombatRules.RangedPressure();
    private EntityLivingBase shooter;
    private Vec3 threat;
    private boolean retreating, hitWhileRetreating;
    private int reengageTicks, quietTicks = ColossoteusCombatRules.RETREAT_TIME;
    private final EntityColossoteusPart[] bodyParts = new EntityColossoteusPart[ColossoteusRig.PARTS.length];
    public final ColossoteusTrace diagnostics = new ColossoteusTrace(this);
    private int animationTicks;
    private boolean noAI, announced, killedByLiving;
    private int animationServerAnchor, animationClientAnchor;
    private boolean animationClockAnchored;

    public EntityColossoteus(World world) {
        super(world);
        setSize(6, 4);
        for (int i = 0; i < bodyParts.length; i++)
            bodyParts[i] = new EntityColossoteusPart(this, ColossoteusRig.PARTS[i]);
        stepHeight = 1;
        experienceValue = 60;
        ignoreFrustumCheck = true; // The authored tail extends well outside its 6x4 gameplay collider.
        renderDistanceWeight = 8;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, 0);
        dataWatcher.addObject(22, (byte) 0);
        dataWatcher.addObject(23, 0);
        dataWatcher.addObject(24, 0F); // Exact server yaw/pitch: byte look packets cancel turns on position-only
                                       // updates.
        dataWatcher.addObject(25, 0F);
        dataWatcher.addObject(26, (byte) 0); // Server-selected trace identity; client replica UUIDs can differ.
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(600);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(7);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(40);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public int getTotalArmorValue() {
        return 10;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    protected void despawnEntity() {
        // Skip vanilla's twitchy >32-block random despawn. This mini-boss only despawns once every player is
        // beyond the configured range (0 = never), so it stays put while you fight and swim around it.
        if (worldObj.isRemote) return;
        int range = MobConfig.colossoteusDespawnRange;
        if (range <= 0) return;
        net.minecraft.entity.player.EntityPlayer closest = worldObj.getClosestPlayerToEntity(this, -1D);
        if (closest != null && closest.getDistanceSqToEntity(this) > (double) range * range) setDead();
    }

    @Override
    public float getEyeHeight() {
        // The imported head is above the 6x4 movement box. Its old belly-height ray hit the bank itself.
        return 6;
    }

    @Override
    protected void fall(float distance) {} // No legacy beach/fall damage loops for this large swimmer.

    @Override
    protected String getLivingSound() {
        return "thalassophobia:entity.colossoteus.ambient";
    }

    @Override
    protected String getHurtSound() {
        return null;
    }

    @Override
    protected String getDeathSound() {
        return null;
    }

    public boolean isNoAI() {
        return noAI;
    }

    public int getActionAnimation() {
        return dataWatcher.getWatchableObjectByte(20);
    }

    public int getActionStart() {
        return dataWatcher.getWatchableObjectInt(21);
    }

    public int getPreviousAction() {
        return dataWatcher.getWatchableObjectByte(22);
    }

    public int getPreviousActionStart() {
        return dataWatcher.getWatchableObjectInt(23);
    }

    @Override
    public Entity[] getParts() {
        return bodyParts;
    }

    public EntityColossoteusPart[] getBodyParts() {
        return bodyParts;
    }

    @Override
    public World func_82194_d() {
        return worldObj;
    }

    @Override
    public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float amount) {
        trace("PART_HIT", "part=" + part.field_146032_b + " projectile=" + source.isProjectile());
        return part instanceof EntityColossoteusPart && ((EntityColossoteusPart) part).getParent() == this
            && part.canBeCollidedWith()
            && attackEntityFrom(source, amount);
    }

    public void updateBodyParts() {
        if (bodyParts == null || bodyParts[0] == null) return;
        ColossoteusRig rig = ColossoteusRig.get();
        double[][] boxes = rig == null ? null : rig.bounds(rig.pose(this, 1), rotationYaw);
        for (int i = 0; i < bodyParts.length; i++) bodyParts[i].place(boxes == null ? null : boxes[i]);
    }

    @Override
    public void setPosition(double x, double y, double z) {
        super.setPosition(x, y, z);
        updateBodyParts();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote) {
            dataWatcher.updateObject(24, rotationYaw);
            dataWatcher.updateObject(25, rotationPitch);
            dataWatcher.updateObject(26, (byte) (diagnostics.enabled() ? 1 : 0));
        }
        updateBodyParts();
        if (diagnostics.enabled()) diagnostics.tick(diagnosticState());
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps) {
        if (diagnostics.enabled()) diagnostics.event(
            "PACKET",
            "destination=" + ColossoteusTrace.point(x, y, z)
                + " yaw="
                + yaw
                + " pitch="
                + pitch
                + " steps="
                + steps
                + " error="
                + ColossoteusTrace.point(x - posX, y - posY, z - posZ)
                + " yawError="
                + MathHelper.wrapAngleTo180_float(yaw - rotationYaw));
        // Vanilla still owns position interpolation. Orientation comes from the precise watched values below.
        super.setPositionAndRotation2(x, y, z, rotationYaw, rotationPitch, steps);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeInt((int) worldObj.getTotalWorldTime());
        buffer.writeFloat(rotationYaw);
        buffer.writeFloat(rotationPitch);
        buffer.writeBoolean(diagnostics.enabled());
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        animationServerAnchor = buffer.readInt();
        animationClientAnchor = ticksExisted;
        animationClockAnchored = true;
        rotationYaw = prevRotationYaw = renderYawOffset = prevRenderYawOffset = buffer.readFloat();
        rotationYawHead = prevRotationYawHead = rotationYaw;
        rotationPitch = prevRotationPitch = buffer.readFloat();
        dataWatcher.updateObject(24, rotationYaw);
        dataWatcher.updateObject(25, rotationPitch);
        dataWatcher.updateObject(26, (byte) (buffer.readBoolean() ? 1 : 0));
    }

    public double animationTime(float partial) {
        if (!worldObj.isRemote || !animationClockAnchored) return (int) worldObj.getTotalWorldTime() + (double) partial;
        return ColossoteusPresentation
            .animationTime(animationServerAnchor, animationClientAnchor, ticksExisted, partial);
    }

    /**
     * Which of its parts would sit in blocks at this heading, where its root is, one bit each: its body is far longer
     * than the box it moves by, and a turn sweeps the tail through whatever is beside it.
     */
    public int partsInBlocks(float yaw) {
        return partsInBlocks(yaw, rotationPitch);
    }

    /** {@link #partsInBlocks(float)} at a pitch too, which swings its tail up or down. */
    public int partsInBlocks(float yaw, float pitch) {
        return partsInBlocksAt(posX, posY, posZ, yaw, pitch);
    }

    /** {@link #partsInBlocks(float, float)} were its root at a point, posed as it is now. */
    public int partsInBlocksAt(double x, double y, double z, float yaw, float pitch) {
        ColossoteusRig rig = ColossoteusRig.get();
        if (rig == null) return 0;
        float oldPitch = rotationPitch, oldPrevPitch = prevRotationPitch;
        rotationPitch = prevRotationPitch = pitch;
        double[][] bounds;
        try {
            bounds = rig.bounds(rig.pose(this, 1), yaw);
        } finally {
            rotationPitch = oldPitch;
            prevRotationPitch = oldPrevPitch;
        }
        int inside = 0;
        for (int i = 0; i < bounds.length; i++) {
            double[] b = bounds[i];
            if (b == null || !Double.isFinite(b[0]) || !Double.isFinite(b[5])) continue;
            AxisAlignedBB box = AxisAlignedBB
                .getBoundingBox(x + b[0], y + b[1], z + b[2], x + b[3], y + b[4], z + b[5]);
            if (!worldObj.func_147461_a(box)
                .isEmpty()) inside |= 1 << i;
        }
        return inside;
    }

    /** Whether swimming this far along its body, ahead or, negative, astern, would put a clear part in blocks. */
    public boolean wayBlocked(double distance) {
        double yaw = Math.toRadians(rotationYaw);
        return (partsInBlocksMoved(-Math.sin(yaw) * distance, 0, Math.cos(yaw) * distance)
            & ~partsInBlocksMoved(0, 0, 0)) != 0;
    }

    /** Which of its parts, where they are now, would sit in blocks moved by this much, one bit each. */
    private int partsInBlocksMoved(double dx, double dy, double dz) {
        int inside = 0;
        for (int i = 0; i < bodyParts.length; i++) {
            EntityColossoteusPart part = bodyParts[i];
            if (part.canBeCollidedWith() && !worldObj.func_147461_a(part.boundingBox.getOffsetBoundingBox(dx, dy, dz))
                .isEmpty()) inside |= 1 << i;
        }
        return inside;
    }

    /** Gives up its prey as out of reach: its target goals pass over it for {@link #GIVE_UP_TIME} ticks. */
    public void giveUp(EntityLivingBase target) {
        if (target != null) givenUp.put(target, ticksExisted + GIVE_UP_TIME);
        traceCombat("GIVE_UP", "target=" + (target == null ? "none" : target.getEntityId()));
        setAttackTarget(null);
    }

    public boolean gaveUpOn(Entity target) {
        Integer until = givenUp.get(target);
        return until != null && ticksExisted < until;
    }

    public boolean isLunging() {
        return swimDepth == ColossoteusMotor.Depth.BREACH;
    }

    public void traceCombat(String event, String detail) {
        trace(event, detail);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // ColossoteusRig samples the shared server-clock pose, including four-tick transitions. Rendering must
        // not start a separate tail animation when a late-tracking client first sees an existing adult.
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    public void playAction(int action, int duration) {
        if (worldObj.isRemote) return;
        if (getActionAnimation() != action) {
            dataWatcher.updateObject(22, (byte) getActionAnimation());
            dataWatcher.updateObject(23, getActionStart());
            dataWatcher.updateObject(21, (int) worldObj.getTotalWorldTime());
        }
        dataWatcher.updateObject(20, (byte) action);
        animationTicks = duration;
        trace("ANIMATION", "action=" + action + " duration=" + duration);
    }

    public void roar(boolean far) {
        if (worldObj.isRemote || !isEntityAlive()) return;
        playSound("thalassophobia:entity.colossoteus.roar_" + (far ? "far" : "near"), far ? 4 : 3, 1);
        playAction(ROAR, 60);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        announced = false;
        return super.onSpawnWithEgg(data);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote) {
            rotationYaw = ColossoteusPresentation.followAngle(prevRotationYaw, dataWatcher.getWatchableObjectFloat(24));
            rotationPitch = ColossoteusPresentation
                .followAngle(prevRotationPitch, dataWatcher.getWatchableObjectFloat(25));
            return;
        }
        if (animationTicks > 0 && --animationTicks == 0) playAction(0, 0);
        if (biteCooldown > 0) biteCooldown--;
        if (sonarCooldown > 0) sonarCooldown--;
        if (leapCooldown > 0) leapCooldown--;
        if (reengageTicks > 0) reengageTicks--;
        if (quietTicks < ColossoteusCombatRules.RETREAT_TIME) quietTicks++;
        if (!announced && ticksExisted > 1) {
            announced = true;
            if (!noAI && isInWater() && getActionAnimation() == 0) roar(false);
        }
    }

    /** Bite whatever its goals lined up. Boats lose their hull and hand their riders half a bite. */
    public boolean bite(EntityLivingBase target, double reachSq) {
        if (worldObj.isRemote || target == null
            || target.worldObj != worldObj
            || !target.isEntityAlive()
            || target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.isCreativeMode
            || mouthDistanceSq(target) > reachSq
            || !(isLunging() ? jawsSee(target) : canEntityBeSeen(target))) return false;
        Entity boat = ColossoteusBoatCombat.boat(target);
        boolean accepted = boat != null ? ColossoteusBoatCombat.bite(this, boat)
            : target.attackEntityFrom(
                DamageSource.causeMobDamage(this),
                (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
        if (accepted) playAction(BITE, 16);
        trace("BITE", "target=" + target.getEntityId() + " accepted=" + accepted);
        return accepted;
    }

    /**
     * Breaching, it bites what its jaws can see from over the bank. Its eyes, high on its root, can still be under the
     * bank's edge then, where the bank hides the shore.
     */
    private boolean jawsSee(Entity target) {
        return worldObj.rayTraceBlocks(
            Vec3.createVectorHelper(mouthX(), mouthY(), mouthZ()),
            Vec3.createVectorHelper(target.posX, target.posY + target.getEyeHeight(), target.posZ),
            false) == null;
    }

    public double mouthX() {
        return posX - Math.sin(Math.toRadians(rotationYaw)) * 3;
    }

    public double mouthY() {
        if (isLunging() && bodyParts[1].canBeCollidedWith()) return bodyParts[1].boundingBox.maxY - .75;
        return posY + 4;
    }

    public double mouthZ() {
        return posZ + Math.cos(Math.toRadians(rotationYaw)) * 3;
    }

    public double mouthDistanceSq(EntityLivingBase target) {
        Entity boat = ColossoteusBoatCombat.boat(target);
        return boat == null ? target.getDistanceSq(mouthX(), mouthY(), mouthZ())
            : ColossoteusBoatCombat.mouthDistanceSq(this, boat);
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            updateGait();
            return;
        }
        if (isInWater() || isLunging()) {
            // 1.7 zeros sub-.005 residual motion before travel. Restore neutral buoyancy instead of adding
            // .005 anew every idle tick (which would turn that legacy cutoff into a permanent upward drift).
            if (!noAI) motionY = Math.abs(motionY) < .005 ? 0 : motionY + .005;
            float up = noAI ? 0 : swimVertical * .98F;
            if (noAI) strafe = forward = 0;
            double norm = Math.max(1, Math.sqrt(strafe * strafe + up * up + forward * forward));
            double burst = isLunging() ? 1.8 : 1;
            double acceleration = industries.angelic.mobrewind.common.entity.ai.ColossoteusCombatRules.SWIM_ACCEL
                * swimThrust
                * burst
                / norm;
            double yaw = Math.toRadians(rotationYaw);
            // A long fish swims along its body axis, including reverse withdrawal; it does not strafe like a boat.
            double axial = -motionX * Math.sin(yaw) + motionZ * Math.cos(yaw);
            motionX = -Math.sin(yaw) * axial;
            motionZ = Math.cos(yaw) * axial;
            strafe = 0;
            motionX += (strafe * Math.cos(yaw) - forward * Math.sin(yaw)) * acceleration;
            motionZ += (forward * Math.cos(yaw) + strafe * Math.sin(yaw)) * acceleration;
            motionY += up * acceleration;
            if (!noAI && motionY > 0) motionY = Math.min(motionY, Math.max(0, waterCeiling - posY));
            if (!noAI && motionY < 0) motionY = Math.max(motionY, Math.min(0, waterFloor - posY));
            // Its body is far bigger than the box it moves by: a move along an axis that would put a part in blocks
            // that isn't already is dropped, so its head and tail don't pass through walls.
            int inside = partsInBlocksMoved(0, 0, 0);
            if (motionX != 0 && (partsInBlocksMoved(motionX, 0, 0) & ~inside) != 0) motionX = 0;
            if (motionY != 0 && (partsInBlocksMoved(0, motionY, 0) & ~inside) != 0) motionY = 0;
            if (motionZ != 0 && (partsInBlocksMoved(0, 0, motionZ) & ~inside) != 0) motionZ = 0;
            moveEntity(motionX, motionY, motionZ);
            // A bank may cancel only one world axis. Do not retain the other axis as a sideways wall-slide.
            if (isCollidedHorizontally) motionX = motionZ = 0;
            motionX *= .8;
            motionZ *= .8;
            motionY = motionY * .8 - (noAI ? 0 : .005);
        } else super.moveEntityWithHeading(noAI ? 0 : strafe, noAI ? 0 : forward);
        updateGait();
    }

    private void updateGait() {
        double dx = posX - prevPosX, dz = posZ - prevPosZ;
        prevLimbSwingAmount = limbSwingAmount;
        limbSwingAmount += (Math.min(1, Math.sqrt(dx * dx + dz * dz) * 4) - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYawHead = rotationYaw;
        prevRenderYawOffset = prevRotationYawHead = prevRotationYaw;
        return limb;
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public void setRotationYawHead(float ignored) {
        rotationYawHead = rotationYaw;
        prevRotationYawHead = prevRotationYaw;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (diagnostics.enabled()) trace(
            "DAMAGE_REQUEST",
            "type=" + source.getDamageType()
                + " amount="
                + amount
                + " projectile="
                + source.isProjectile()
                + " attacker="
                + diagnostics.subject(source.getEntity())
                + " direct="
                + diagnostics.subject(source.getSourceOfDamage())
                + " hp="
                + getHealth()
                + " hurtResistant="
                + hurtResistantTime
                + " "
                + diagnosticState());
        if (source == DamageSource.drown || source == DamageSource.fall) {
            trace("DAMAGE_IGNORED", source.getDamageType());
            return false;
        }
        float before = getHealth();
        boolean accepted = super.attackEntityFrom(source, amount);
        if (accepted && isEntityAlive()) playSound("thalassophobia:entity.colossoteus.hurt", 3, 1);
        if (!worldObj.isRemote && accepted
            && isEntityAlive()
            && getHealth() < before
            && source.isProjectile()
            && source.getEntity() instanceof EntityLivingBase) rangedHit((EntityLivingBase) source.getEntity());
        if (diagnostics.enabled()) trace(
            "DAMAGE_RESULT",
            "accepted=" + accepted
                + " healthLost="
                + (before - getHealth())
                + " hp="
                + getHealth()
                + " "
                + diagnosticState());
        return accepted;
    }

    @Override
    public void onDeath(DamageSource source) {
        killedByLiving = source.getEntity() instanceof EntityLivingBase;
        super.onDeath(source);
        playSound("thalassophobia:entity.colossoteus.dies", 2, 1);
    }

    @Override
    protected void dropFewItems(boolean playerKill, int looting) {
        if (!playerKill && !killedByLiving) return;
        if (playerKill) {
            dropItem(ModItems.COLOSSOTEUS_SONAR_ORGAN, 1);
            dropItem(ModItems.COLOSSOTEUS_FOSSIL, 1);
        }
        dropItem(ModItems.THALASSOPHOBIA_RAW_FISH, playerKill ? 13 : 8);
    }

    public int breakFragileBlocks() {
        if (worldObj.isRemote || !MobConfig.colossoteusBlockBreaking
            || !worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing"))
            return 0;
        int changed = 0, cx = MathHelper.floor_double(posX), cy = MathHelper.floor_double(posY),
            cz = MathHelper.floor_double(posZ);
        for (int x = cx - 5; x <= cx + 5; x++)
            for (int y = cy - 1; y <= cy + 8; y++) for (int z = cz - 5; z <= cz + 5; z++) {
                if (!worldObj.blockExists(x, y, z) || worldObj.getTileEntity(x, y, z) != null) continue;
                Block block = worldObj.getBlock(x, y, z);
                Material material = block.getMaterial();
                if (block.getBlockHardness(worldObj, x, y, z) < 0
                    || !(material == Material.glass || material == Material.wood
                        || material == Material.leaves
                        || material == Material.ice
                        || block == Blocks.iron_bars
                        || block == Blocks.stonebrick))
                    continue;
                if (block.canEntityDestroy(worldObj, x, y, z, this) && worldObj.setBlockToAir(x, y, z)) changed++;
            }
        if (changed > 0) trace("BREAK", "count=" + changed);
        return changed;
    }

    @Override
    public boolean getCanSpawnHere() {
        return ThirdPartyAssets.has("thalassophobia") && MobConfig.enableColossoteusSpawning
            && worldObj.difficultySetting != net.minecraft.world.EnumDifficulty.PEACEFUL
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox)
                .isEmpty()
            && worldObj
                .getBlock(MathHelper.floor_double(posX), MathHelper.floor_double(posY), MathHelper.floor_double(posZ))
                .getMaterial() == Material.water
            && worldObj
                .getBlock(
                    MathHelper.floor_double(posX),
                    MathHelper.floor_double(posY + 1),
                    MathHelper.floor_double(posZ))
                .getMaterial() == Material.water;
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("NoAI", noAI);
        tag.setBoolean("Announced", announced);
        tag.setInteger("ColossoteusSonarCooldown", sonarCooldown);
        tag.setBoolean("TraceColossoteus", diagnostics.enabled());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        noAI = tag.getBoolean("NoAI");
        Hosts.setNoAI(this, noAI);
        announced = tag.getBoolean("Announced");
        setSonarCooldown(tag.getInteger("ColossoteusSonarCooldown"));
        animationTicks = 0;
        dataWatcher.updateObject(20, (byte) 0);
    }

    // ---- what its goals and motor share --------------------------------

    public ColossoteusMotor.Depth swimDepth() {
        return swimDepth;
    }

    public void setSwimDepth(ColossoteusMotor.Depth depth) {
        swimDepth = depth;
    }

    /** The pitch its nose aims at while it swims, as for a sonar charge, or null for where it swims. */
    public Float aimPitch() {
        return aimPitch;
    }

    public void aim(Float pitch) {
        aimPitch = pitch;
    }

    public int biteCooldown() {
        return biteCooldown;
    }

    public void setBiteCooldown(int ticks) {
        biteCooldown = ticks;
    }

    public int leapCooldown() {
        return leapCooldown;
    }

    public void setLeapCooldown(int ticks) {
        leapCooldown = ticks;
    }

    public int sonarCooldown() {
        return sonarCooldown;
    }

    public void setSonarCooldown(int ticks) {
        sonarCooldown = MathHelper.clamp_int(ticks, 0, ColossoteusCombatRules.SONAR_COOLDOWN);
    }

    /** A sonar charge broken off: it waits at least two seconds for the next. */
    public void cancelSonar() {
        sonarCooldown = Math.max(40, sonarCooldown);
    }

    /** True when the root sits too near the surface to submerge the body, in shallows or beached on a shelf. */
    public boolean isBeachedShallow() {
        double surface = ColossoteusMotor.surface(this, posX, posZ);
        if (Double.isFinite(surface) && posY > surface - 5) return true;
        // Resting on a shelf well above the depth it wants: it can't sink through rock and would lie with its head
        // out.
        return isCollidedVertically && posY > waterCeiling + 2;
    }

    /** Every damaging arrow or other projectile that lands. */
    private void rangedHit(EntityLivingBase attacker) {
        if (noAI || attacker == this || !eligible(attacker)) return;
        shooter = attacker;
        threat = Vec3.createVectorHelper(attacker.posX, attacker.posY, attacker.posZ);
        quietTicks = 0;
        // A foe who comes into the water gets a fight, not another flight.
        if (ColossoteusCombatRules
            .swimmerEndsRetreat(true, ColossoteusBoatCombat.aquatic(attacker), getDistanceSqToEntity(attacker))) {
            pressure.reset();
            if (retreating) retreating = false;
            else {
                reengageTicks = ColossoteusCombatRules.REENGAGE_TIME;
                setAttackTarget(attacker);
            }
            return;
        }
        if (retreating) {
            hitWhileRetreating = true;
            return;
        }
        if (pressure.record(worldObj.getTotalWorldTime())) {
            retreating = true;
            reengageTicks = 0;
        }
    }

    public boolean retreatRequested() {
        return retreating;
    }

    /** Whether it was shot again since last asked, while fleeing. */
    public boolean consumeRangedHitDuringRetreat() {
        boolean hit = hitWhileRetreating;
        hitWhileRetreating = false;
        return hit;
    }

    /** The flight is over: it comes back for the shooter for the next thirty seconds. */
    public void finishRetreat() {
        pressure.reset();
        retreating = hitWhileRetreating = false;
        reengageTicks = ColossoteusCombatRules.REENGAGE_TIME;
        if (eligible(shooter)) setAttackTarget(shooter);
        traceCombat("RETREAT_END", "shooter=" + (shooter == null ? -1 : shooter.getEntityId()));
    }

    /** The shooter it is coming back for, while it still is and they are within 256 blocks. */
    public EntityLivingBase reengageTarget() {
        return reengageTicks > 0 && !retreating && eligible(shooter) && getDistanceSqToEntity(shooter) <= 256 * 256
            ? shooter
            : null;
    }

    public EntityLivingBase shooter() {
        return eligible(shooter) ? shooter : null;
    }

    public Vec3 threat() {
        if (eligible(shooter)) threat = Vec3.createVectorHelper(shooter.posX, shooter.posY, shooter.posZ);
        return threat;
    }

    public int quietTicks() {
        return quietTicks;
    }

    private boolean eligible(EntityLivingBase target) {
        return target != null && target.worldObj == worldObj
            && target.isEntityAlive()
            && (!(target instanceof EntityPlayer) || !((EntityPlayer) target).capabilities.isCreativeMode);
    }

    public String diagnosticState() {
        return "depth=" + swimDepth
            + " aim="
            + aimPitch
            + " forward="
            + moveForward
            + " vertical="
            + swimVertical
            + " thrust="
            + swimThrust
            + " ceiling="
            + waterCeiling
            + " floor="
            + waterFloor
            + " sonarCooldown="
            + sonarCooldown
            + " biteCooldown="
            + biteCooldown
            + " leapCooldown="
            + leapCooldown
            + " retreating="
            + retreating
            + " reengage="
            + reengageTicks
            + " shooter="
            + diagnostics.subject(shooter);
    }

    private void trace(String event, String detail) {
        diagnostics.event(event, detail);
    }
}

package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityLookHelper;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.entity.ai.ColossoteusBrain;
import org.fentanylsolutions.mobrewind.common.entity.ai.ColossoteusMover;
import org.fentanylsolutions.mobrewind.common.entity.ai.EntityAINearestTarget3D;
import org.fentanylsolutions.mobrewind.common.entity.ai.WaterPathNavigator;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityLiving;
import org.fentanylsolutions.mobrewind.thirdparty.ThirdPartyAssets;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** Original 1.7.10 implementation. Geometry, animations and sounds come only from the user's original jar. */
public final class EntityColossoteus extends EntityMob
    implements GeoEntity, IEntityMultiPart, IEntityAdditionalSpawnData {

    public static final int ROAR = 1, BITE = 2, SONAR = 3;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final ColossoteusMover movement;
    private final ColossoteusBrain brain;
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
        movement = new ColossoteusMover(this);
        AccessorEntityLiving access = (AccessorEntityLiving) (Object) this;
        access.mobrewind$setMoveHelper(movement);
        access.mobrewind$setNavigator(
            new WaterPathNavigator(this, world, 7.5, 4, p -> movement.preferredDepth(p.xCoord, p.yCoord, p.zCoord)));
        access.mobrewind$setLookHelper(new EntityLookHelper(this) {

            @Override
            public void onUpdateLook() {
                rotationYawHead = renderYawOffset = rotationYaw;
            }
        });
        brain = new ColossoteusBrain(this);
        tasks.addTask(0, brain);
        targetTasks.addTask(0, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(1, new EntityAINearestTarget3D(this, EntityPlayer.class, 10, false, false, null) {

            private boolean retaining;

            @Override
            public boolean continueExecuting() {
                retaining = true;
                try {
                    return super.continueExecuting();
                } finally {
                    retaining = false;
                }
            }

            @Override
            protected double getTargetDistance() {
                // Keep acquisition unchanged, but retain an opponent while making room for a wide turn.
                // Dropping it at the 40-block sonar limit aborted clearance and sank the body into a shelf.
                return retaining ? Math.max(64, super.getTargetDistance()) : super.getTargetDistance();
            }
        });
        targetTasks.addTask(
            2,
            new EntityAINearestTarget3D(
                this,
                EntityLivingBase.class,
                20,
                false,
                false,
                e -> e instanceof EntityWaterMob || e instanceof EntityCachalotWhale || e instanceof EntityOrca));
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
        if (diagnostics.enabled()) diagnostics.tick(brain.diagnosticState());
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

    public ColossoteusBrain brain() {
        return brain;
    }

    public ColossoteusMover mover() {
        return movement;
    }

    public boolean isLunging() {
        return brain != null && brain.lunging();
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
        if (!announced && ticksExisted > 1) {
            announced = true;
            if (!noAI && isInWater() && getActionAnimation() == 0) roar(false);
        }
    }

    /** Retreat/approach fallback when a target is beyond the navigator's bounded water search. */
    public boolean approachWater(double x, double y, double z) {
        double dx = x - posX, dy = y - posY, dz = z - posZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double scale = Math.min(1, 24 / Math.max(1, distance));
        for (int down : new int[] { 0, 2, 4 })
            if (getNavigator().tryMoveToXYZ(posX + dx * scale, posY + dy * scale - down, posZ + dz * scale, 1))
                return true;
        return false;
    }

    /** Bite whatever the brain lined up. Boats lose their hull and hand their riders half a bite. */
    public boolean bite(EntityLivingBase target, double reachSq) {
        if (worldObj.isRemote || target == null
            || target.worldObj != worldObj
            || !target.isEntityAlive()
            || target instanceof EntityPlayer && ((EntityPlayer) target).capabilities.isCreativeMode
            || mouthDistanceSq(target) > reachSq
            || !canEntityBeSeen(target)) return false;
        Entity boat = ColossoteusBoatCombat.boat(target);
        boolean accepted = boat != null ? ColossoteusBoatCombat.bite(this, boat)
            : target.attackEntityFrom(
                DamageSource.causeMobDamage(this),
                (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
        if (accepted) playAction(BITE, 16);
        trace("BITE", "target=" + target.getEntityId() + " accepted=" + accepted);
        return accepted;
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
        if (isInWater() || movement.breaching()) {
            // 1.7 zeros sub-.005 residual motion before travel. Restore neutral buoyancy instead of adding
            // .005 anew every idle tick (which would turn that legacy cutoff into a permanent upward drift).
            if (!noAI) motionY = Math.abs(motionY) < .005 ? 0 : motionY + .005;
            float up = noAI ? 0 : movement.verticalInput() * .98F;
            if (noAI) strafe = forward = 0;
            double norm = Math.max(1, Math.sqrt(strafe * strafe + up * up + forward * forward));
            double burst = movement.breaching() ? 1.8 : 1;
            double acceleration = org.fentanylsolutions.mobrewind.common.entity.ai.ColossoteusCombatRules.SWIM_ACCEL
                * movement.thrustScale()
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
            if (!noAI && motionY > 0) motionY = Math.min(motionY, Math.max(0, movement.waterCeiling() - posY));
            if (!noAI && motionY < 0) motionY = Math.max(motionY, Math.min(0, movement.waterFloor() - posY));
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
    public void handleHealthUpdate(byte event) {
        float limb = limbSwingAmount, previous = prevLimbSwingAmount;
        super.handleHealthUpdate(event);
        if (event == 2) {
            limbSwingAmount = limb;
            prevLimbSwingAmount = previous;
        }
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
                + brain.diagnosticState());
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
            && source.getEntity() instanceof EntityLivingBase) brain.rangedHit((EntityLivingBase) source.getEntity());
        if (diagnostics.enabled()) trace(
            "DAMAGE_RESULT",
            "accepted=" + accepted
                + " healthLost="
                + (before - getHealth())
                + " hp="
                + getHealth()
                + " "
                + brain.diagnosticState());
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
        tag.setInteger("ColossoteusSonarCooldown", brain.sonarCooldown());
        tag.setBoolean("TraceColossoteus", diagnostics.enabled());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        noAI = tag.getBoolean("NoAI");
        announced = tag.getBoolean("Announced");
        brain.setSonarCooldown(tag.getInteger("ColossoteusSonarCooldown"));
        animationTicks = 0;
        dataWatcher.updateObject(20, (byte) 0);
    }

    private void trace(String event, String detail) {
        diagnostics.event(event, detail);
    }
}

/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLeashKnot;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.core.nav.Free;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.FlightMotor;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.spectre.SpectreRegistry;
import industries.angelic.mobrewind.common.entity.ai.SpectreGoals;
import industries.angelic.mobrewind.config.MobConfig;

/** Passive, intangible End guide. Server alone owns flight and both ends of its unusually long lead. */
public final class EntitySpectre extends EntityAnimal {

    /** It flies by its move control alone. */
    private static final NavProfile NAV = NavProfile.of(Free.flyer())
        .direct();

    public static final Behavior<EntitySpectre> BEHAVIOR = Behavior
        .builder(
            Nodes.parallel(
                "ai",
                ModernGoals.<EntitySpectre>goalSelector()
                    .add(0, "tether", p -> new SpectreGoals.Tether(p, NAV))
                    .add(1, "temptHeart", p -> new SpectreGoals.Heart(p, NAV))
                    .add(2, "fly", p -> new SpectreGoals.Fly(p, NAV))
                    .build(),
                // Its move control arrives within 0.3 blocks.
                ModernGoals.controls(mob -> false, 0.3D)))
        // Its move control pushes as FlightMoveController does; it faces where it is sent, so its lead and knocks
        // don't turn it, and brakes before heights, as it carries others through terrain.
        .motor(
            FlightMotor.of(
                FlightMotor.Profile.thrust(1.0F)
                    .facingTarget(false)
                    .facingCourse()
                    .brakingVertically()))
        // It pitches along its flight.
        .headOwnedByMob()
        .build();

    private boolean lured;
    private NBTTagCompound pendingLeash;
    private int leashRestoreTicks;
    public float birdPitch, prevBirdPitch;

    public EntitySpectre(World world) {
        super(world);
        setSize(3.15F, .8F);
        setScale(1);
        isImmuneToFire = true;
        noClip = true;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, 2);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(2);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(50);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(64);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return false;
    }

    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return null;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!SpectreRegistry.permitsDamage(source)) return false;
        float before = getHealth() + getAbsorptionAmount();
        double mx = motionX, my = motionY, mz = motionZ;
        boolean result = super.attackEntityFrom(source, amount);
        if (getHealth() + getAbsorptionAmount() >= before) {
            motionX = mx;
            motionY = my;
            motionZ = mz;
        }
        return result;
    }

    public boolean isFlying() {
        return true;
    }

    public int getCardinalInt() {
        return dataWatcher.getWatchableObjectInt(20);
    }

    public void setCardinalInt(int dir) {
        dataWatcher.updateObject(20, dir >= 2 && dir <= 5 ? dir : 2);
    }

    public void randomizeDirection() {
        setCardinalInt(2 + rand.nextInt(4));
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        randomizeDirection();
        rotationPitch = 0;
        return super.onSpawnWithEgg(data);
    }

    public boolean isLured() {
        return lured;
    }

    public void setLured(boolean value) {
        lured = value;
    }

    /** Halves its speed, as its move control does when it gets where it was going. */
    public void dampFlight() {
        motionX *= .5;
        motionY *= .5;
        motionZ *= .5;
    }

    public boolean hasNormalTether() {
        Entity h = getLeashedToEntity();
        return getLeashed() && h != null
            && !h.isDead
            && h.worldObj == worldObj
            && (h instanceof EntityLeashKnot || h.ridingEntity != null);
    }

    public int surfaceHeight(int x, int z) {
        int y = Math.min(255, worldObj.getHeightValue(x, z));
        for (; y > 0; y--) {
            Block b = worldObj.getBlock(x, y - 1, z);
            if (!b.isLeaves(worldObj, x, y - 1, z) && (b.getMaterial()
                .blocksMovement()
                || b.getMaterial()
                    .isLiquid()))
                return y;
        }
        return 0;
    }

    @Override
    public void onLivingUpdate() {
        noClip = true;
        prevBirdPitch = birdPitch;
        super.onLivingUpdate();
        if (!worldObj.isRemote) {
            float desired = MathHelper.clamp_float((float) (-motionY * .5 * 180 / Math.PI), -35, 35);
            birdPitch += MathHelper.clamp_float(desired - birdPitch, -3, 3);
            rotationPitch = birdPitch;
            tickHolderPull();
            if (MobRewind.isDebugMode() && hasCustomNameTag()
                && getCustomNameTag().startsWith("SpectreTrace")
                && ticksExisted <= 3000
                && ticksExisted % 10 == 0) trace("TICK");
        } else birdPitch = rotationPitch;
        fallDistance = 0;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            return;
        }
        noClip = true;
        double drag = isInWater() ? .8 : handleLavaMovement() ? .5 : .91F;
        AirTravel.travel(this, drag, drag == .91F ? .98 : drag);
        fallDistance = 0;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    protected void fall(float amount) {}

    @Override
    protected void updateFallState(double distance, boolean ground) {
        fallDistance = 0;
    }

    @Override
    protected void dropFewItems(boolean recent, int looting) {}

    @Override
    public float getBrightness(float partial) {
        return 1;
    }

    @Override
    public int getBrightnessForRender(float partial) {
        return 15728880;
    }

    @Override
    protected String getLivingSound() {
        return "mobrewind:entity.spectre.ambient";
    }

    @Override
    protected String getHurtSound() {
        return "mobrewind:entity.spectre.hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }

    public static double pullAxis(double normalized) {
        return Math.copySign(normalized * normalized * .4, normalized);
    }

    @Override
    protected void updateLeashedState() {
        if (worldObj.isRemote) return;
        restoreLead();
        Entity h = getLeashedToEntity();
        if (!getLeashed()) return;
        if (h == null || h.isDead || !isEntityAlive() || h.worldObj != worldObj) {
            clearLeashed(true, true);
            return;
        }
        double d = getDistanceToEntity(h);
        if (hasNormalTether()) {
            if (d > 10) {
                clearLeashed(true, true);
                return;
            }
            if (d > 6) addPull(this, h, d);
        } else if (d > 30) addPull(this, h, d);
    }

    private static void addPull(Entity from, Entity toward, double distance) {
        if (!Double.isFinite(distance) || distance < 1E-4) return;
        from.motionX += pullAxis((toward.posX - from.posX) / distance);
        from.motionY += pullAxis((toward.posY - from.posY) / distance);
        from.motionZ += pullAxis((toward.posZ - from.posZ) / distance);
        from.velocityChanged = true;
    }

    private void tickHolderPull() {
        Entity h = getLeashedToEntity();
        if (!getLeashed() || h == null || h instanceof EntityLeashKnot || h.isDead || h.worldObj != worldObj) return;
        if (h.isSneaking()) {
            clearLeashed(true, true);
            trace("SNEAK_DETACH");
            return;
        }
        double distance = getDistanceToEntity(h);
        if (distance > 10) addPull(h, this, distance);
        h.fallDistance = 0;
        if (h.motionY < 0) {
            h.motionY *= .7F;
            h.velocityChanged = true;
        }
    }

    private void restoreLead() {
        if (pendingLeash == null) return;
        Entity h = null;
        if (pendingLeash.hasKey("UUIDMost", 4) && pendingLeash.hasKey("UUIDLeast", 4)) {
            UUID id = new UUID(pendingLeash.getLong("UUIDMost"), pendingLeash.getLong("UUIDLeast"));
            for (Object o : worldObj.loadedEntityList) {
                Entity e = (Entity) o;
                if (!e.isDead && e instanceof EntityLivingBase
                    && e.getUniqueID()
                        .equals(id)) {
                    h = e;
                    break;
                }
            }
            if (h == null) for (Object o : worldObj.playerEntities) {
                EntityPlayer p = (EntityPlayer) o;
                if (!p.isDead && p.getUniqueID()
                    .equals(id)) {
                    h = p;
                    break;
                }
            }
        } else if (pendingLeash.hasKey("X", 99) && pendingLeash.hasKey("Y", 99) && pendingLeash.hasKey("Z", 99)) {
            int x = pendingLeash.getInteger("X"), y = pendingLeash.getInteger("Y"), z = pendingLeash.getInteger("Z");
            if (worldObj.blockExists(x, y, z) && getDistanceSq(x, y, z) < 1024) {
                h = EntityLeashKnot.getKnotForBlock(worldObj, x, y, z);
                if (h == null) h = EntityLeashKnot.func_110129_a(worldObj, x, y, z);
            }
        }
        if (h != null) {
            pendingLeash = null;
            leashRestoreTicks = 0;
            setLeashedToEntity(h, true);
            trace("LEASH_RESTORED");
        } else if (++leashRestoreTicks >= 100) {
            pendingLeash = null;
            leashRestoreTicks = 0;
            dropItem(Items.lead, 1);
            trace("LEASH_EXPIRED");
        }
    }

    @Override
    public boolean allowLeashing() {
        return pendingLeash == null && super.allowLeashing();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setInteger("Cardinal", getCardinalInt());
        if (pendingLeash != null) {
            n.setBoolean("Leashed", true);
            n.setTag("Leash", pendingLeash.copy());
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        NBTTagCompound safe = (NBTTagCompound) n.copy();
        pendingLeash = n.getBoolean("Leashed") && n.hasKey("Leash", 10) ? (NBTTagCompound) n.getCompoundTag("Leash")
            .copy() : null;
        safe.setBoolean("Leashed", false);
        safe.removeTag("Leash");
        super.readEntityFromNBT(safe);
        setCardinalInt(n.hasKey("Cardinal", 99) ? n.getInteger("Cardinal") : 2);
        lured = false;
        leashRestoreTicks = 0;
        birdPitch = prevBirdPitch = rotationPitch = 0;
        noClip = true;
    }

    @Override
    public boolean getCanSpawnHere() {
        if (!SpawnRules.builtin(getClass())) return SpawnRules.accepts(this);
        return posY > 0 && posY < worldObj.getHeight() - 6
            && (MobConfig.spectreSpawnRolls <= 1 || rand.nextInt(MobConfig.spectreSpawnRolls) == 0);
    }

    public void trace(String label) {
        if (MobRewind.isDebugMode()) MobRewind.LOG.info(
            "[SpectreTrace] {} id={} tick={} pos={},{},{} motion={},{},{} yaw={} body={} pitch={} cardinal={} lure={} leash={} holder={} health={}",
            label,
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
            birdPitch,
            getCardinalInt(),
            lured,
            getLeashed(),
            getLeashedToEntity() == null ? -1 : getLeashedToEntity().getEntityId(),
            getHealth());
    }
}

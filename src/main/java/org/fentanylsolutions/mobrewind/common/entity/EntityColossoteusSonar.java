package org.fentanylsolutions.mobrewind.common.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Owned, bounded underwater pulse; replaces the reference's nearby-selector teleport command chain. */
public final class EntityColossoteusSonar extends Entity {

    public static final int LIFETIME = 100;
    public static final double SPEED = .6;
    private EntityColossoteus owner;
    private UUID ownerId;
    private final Set<UUID> hit = new HashSet<>();
    private int age, interpolationTicks;
    private double targetX, targetY, targetZ;
    private float targetYaw, targetPitch;

    public EntityColossoteusSonar(World world) {
        super(world);
        setSize(2, 2);
        noClip = true;
    }

    /** The pulse always travels straight along the owner's facing; the brain only fires while aimed. */
    public EntityColossoteusSonar(World world, EntityColossoteus owner) {
        this(world);
        this.owner = owner;
        ownerId = owner.getUniqueID();
        setPosition(owner.posX, owner.posY + 2.5, owner.posZ);
        double yaw = Math.toRadians(owner.rotationYaw), pitch = Math.toRadians(owner.rotationPitch);
        motionX = -Math.sin(yaw) * Math.cos(pitch) * SPEED;
        motionY = -Math.sin(pitch) * SPEED;
        motionZ = Math.cos(yaw) * Math.cos(pitch) * SPEED;
        rotationYaw = prevRotationYaw = owner.rotationYaw;
        rotationPitch = prevRotationPitch = owner.rotationPitch;
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        age++;
        if (worldObj.isRemote) {
            if (interpolationTicks > 0) {
                setPosition(
                    posX + (targetX - posX) / interpolationTicks,
                    posY + (targetY - posY) / interpolationTicks,
                    posZ + (targetZ - posZ) / interpolationTicks);
                rotationYaw += MathHelper.wrapAngleTo180_float(targetYaw - rotationYaw) / interpolationTicks;
                rotationPitch += (targetPitch - rotationPitch) / interpolationTicks;
                interpolationTicks--;
            }
            return;
        }
        if (age > LIFETIME || !worldObj.isMaterialInBB(boundingBox, Material.water)) {
            setDead();
            return;
        }
        AxisAlignedBB swept = boundingBox.addCoord(motionX, motionY, motionZ)
            .expand(.25, .25, .25);
        setPosition(posX + motionX, posY + motionY, posZ + motionZ);
        for (Object value : worldObj.getEntitiesWithinAABB(EntityPlayer.class, swept)) {
            EntityPlayer player = (EntityPlayer) value;
            if (!player.isEntityAlive() || player.capabilities.isCreativeMode
                || player.isBlocking()
                || hit.contains(player.getUniqueID())) continue;
            hit.add(player.getUniqueID());
            player.attackEntityFrom(
                new EntityDamageSource("colossoteus_sonar", owner).setDamageBypassesArmor()
                    .setMagicDamage(),
                18);
        }
        for (Object value : worldObj.getEntitiesWithinAABBExcludingEntity(this, swept)) {
            Entity boat = (Entity) value;
            if (!ColossoteusBoatCombat.floating(boat) || !hit.add(boat.getUniqueID())) continue;
            ColossoteusBoatCombat.breakHull(this.owner, boat, new EntityDamageSource("colossoteus_sonar", owner));
        }
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps) {
        targetX = x;
        targetY = y;
        targetZ = z;
        targetYaw = yaw;
        targetPitch = pitch;
        interpolationTicks = Math.max(1, steps);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        tag.setInteger("Age", age);
        if (ownerId != null) tag.setString("Owner", ownerId.toString());
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        age = Math.max(0, Math.min(LIFETIME, tag.getInteger("Age")));
        if (tag.hasKey("Owner")) try {
            ownerId = UUID.fromString(tag.getString("Owner"));
        } catch (IllegalArgumentException ignored) {
            ownerId = null;
        }
        // Pulses are transient, not a saved hazard that may outlive their owner or replay damage after reload.
        age = LIFETIME;
    }
}

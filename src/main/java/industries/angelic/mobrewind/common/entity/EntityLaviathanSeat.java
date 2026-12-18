/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/**
 * One rider's seat on a laviathan's back, as modern's laviathan carries four passengers and a 1.7.10 entity only one
 * rider. It exists while someone sits on it, follows its laviathan on both sides and is never saved.
 */
public final class EntityLaviathanSeat extends Entity implements IEntityAdditionalSpawnData, DismountPosition {

    private EntityLaviathan laviathan;
    private int laviathanId = -1, index;

    public EntityLaviathanSeat(World world) {
        super(world);
        setSize(.5F, .25F);
        noClip = true;
    }

    EntityLaviathanSeat(World world, EntityLaviathan laviathan, int index) {
        this(world);
        this.laviathan = laviathan;
        laviathanId = laviathan.getEntityId();
        this.index = index;
        Vec3 at = laviathan.seatPosition(index);
        setPosition(at.xCoord, at.yCoord, at.zCoord);
    }

    @Override
    protected void entityInit() {}

    public EntityLaviathan getLaviathan() {
        if (laviathan == null && laviathanId != -1) {
            Entity entity = worldObj.getEntityByID(laviathanId);
            if (entity instanceof EntityLaviathan) laviathan = (EntityLaviathan) entity;
        }
        return laviathan;
    }

    public int getIndex() {
        return index;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        EntityLaviathan laviathan = getLaviathan();
        if (!worldObj.isRemote) {
            if (laviathan == null || laviathan.isDead || riddenByEntity == null && ticksExisted > 5) {
                if (riddenByEntity != null) riddenByEntity.mountEntity(null);
                if (laviathan != null) laviathan.seatEmptied(this);
                setDead();
                return;
            }
        }
        if (laviathan == null) return;
        Vec3 at = laviathan.seatPosition(index);
        setPosition(at.xCoord, at.yCoord, at.zCoord);
    }

    /** Its laviathan places it on clients too, so the tracker's coarser positions are not wanted. */
    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) {
        if (getLaviathan() == null) super.setPositionAndRotation2(x, y, z, yaw, pitch, increments);
    }

    @Override
    public void updateRiderPosition() {
        EntityLaviathan laviathan = getLaviathan();
        if (riddenByEntity == null || laviathan == null) return;
        riddenByEntity.setPosition(
            posX,
            laviathan.posY + laviathan.getMountedYOffset() + MobLocomotion.riderOffset(riddenByEntity),
            posZ);
    }

    private static final double[] DISMOUNT_ANGLES = { 0, -22.5, 22.5, -45, 45 };

    /** Search from the animal's edge, not the invisible seat at the bottom of its body. */
    @Override
    public Vec3 dismountPosition(EntityLivingBase rider) {
        EntityLaviathan mount = getLaviathan();
        if (mount == null) return null;
        double distance = (mount.width + 1 + rider.width + 1E-5) / 2;
        for (double turn : DISMOUNT_ANGLES) {
            double yaw = Math.toRadians(rider.rotationYaw + turn);
            double dx = -Math.sin(yaw), dz = Math.cos(yaw);
            double scale = distance / Math.max(Math.abs(dx), Math.abs(dz));
            double x = Math.floor(mount.posX + dx * scale) + .5;
            double z = Math.floor(mount.posZ + dz * scale) + .5;
            for (double top = mount.boundingBox.maxY; top > mount.boundingBox.minY - .5; top--) {
                double y = Math.floor(top);
                // Use the collision surface so stairs and slabs can be a landing too.
                AxisAlignedBB column = AxisAlignedBB.getBoundingBox(x - .01, y - 1, z - .01, x + .01, y + 1, z + .01);
                double floor = Double.NEGATIVE_INFINITY;
                for (Object o : worldObj.func_147461_a(column)) floor = Math.max(floor, ((AxisAlignedBB) o).maxY);
                if (floor < y || floor >= y + 1) continue;
                AxisAlignedBB box = rider.boundingBox
                    .getOffsetBoundingBox(x - rider.posX, floor - rider.boundingBox.minY, z - rider.posZ);
                if (!worldObj.isMaterialInBB(box, Material.lava) && worldObj.getCollidingBoundingBoxes(rider, box)
                    .isEmpty()) return Vec3.createVectorHelper(x, floor, z);
            }
        }
        return Vec3.createVectorHelper(mount.posX, mount.boundingBox.maxY, mount.posZ);
    }

    @Override
    public double getMountedYOffset() {
        return 0;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    public boolean writeMountToNBT(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeInt(laviathanId);
        buffer.writeByte(index);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        laviathanId = buffer.readInt();
        index = buffer.readByte();
    }
}

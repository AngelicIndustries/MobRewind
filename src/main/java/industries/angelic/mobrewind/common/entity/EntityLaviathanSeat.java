/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/**
 * One rider's seat on a laviathan's back, as modern's laviathan carries four passengers and a 1.7.10 entity only one
 * rider. It exists while someone sits on it, follows its laviathan on both sides and is never saved.
 */
public final class EntityLaviathanSeat extends Entity implements IEntityAdditionalSpawnData {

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

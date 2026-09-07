/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.block;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.mobrewind.api.voidworm.VoidWormActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.voidworm.VoidWormRegistry;

/** Source 5-tick windup and generic5 bite cadence, with fresh tile/power/victim checks after callbacks. */
public final class TileEntityVoidWormBeak extends TileEntity {

    private float chompProgress, previousChomp;
    public int ticksExisted;
    private boolean ticking;

    public float getChompProgress(float partial) {
        return previousChomp + (chompProgress - previousChomp) * Math.max(0, Math.min(1, partial));
    }

    private boolean powered() {
        return !isInvalid() && worldObj != null
            && VoidWormRegistry.loaded(worldObj, xCoord, yCoord, zCoord)
            && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && worldObj.getBlock(xCoord, yCoord, zCoord) instanceof BlockVoidWormBeak
            && (worldObj.getBlockMetadata(xCoord, yCoord, zCoord) & 8) != 0;
    }

    @Override
    public void updateEntity() {
        if (ticking || worldObj == null) return;
        ticking = true;
        try {
            previousChomp = chompProgress;
            chompProgress = Math.max(0, Math.min(5, chompProgress + (powered() ? 1 : -1)));
            if (!worldObj.isRemote && chompProgress >= 5 && ticksExisted % 5 == 0) {
                AxisAlignedBB box = AxisAlignedBB
                    .getBoundingBox(xCoord, yCoord, zCoord, xCoord + 1, yCoord + 1, zCoord + 1);
                int budget = 64;
                for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                    if (--budget < 0 || !powered()) break;
                    EntityLivingBase target = (EntityLivingBase) o;
                    if (!target.isEntityAlive()
                        || !VoidWormRegistry.permit(Kind.BEAK, worldObj, null, target, xCoord, yCoord, zCoord, null)
                        || !powered()
                        || !target.isEntityAlive()
                        || target.worldObj != worldObj
                        || !box.intersectsWith(target.boundingBox)) continue;
                    target.attackEntityFrom(DamageSource.generic, 5);
                }
            }
            ticksExisted = ticksExisted == Integer.MAX_VALUE ? 0 : ticksExisted + 1;
        } finally {
            ticking = false;
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound n) {
        super.writeToNBT(n);
        n.setInteger("Ticks", ticksExisted);
        n.setFloat("Chomp", chompProgress);
    }

    @Override
    public void readFromNBT(NBTTagCompound n) {
        super.readFromNBT(n);
        ticksExisted = Math.max(0, n.getInteger("Ticks"));
        float p = n.getFloat("Chomp");
        chompProgress = previousChomp = Float.isFinite(p) ? Math.max(0, Math.min(5, p)) : 0;
    }

    @Override
    public net.minecraft.network.Packet getDescriptionPacket() {
        NBTTagCompound data = new NBTTagCompound();
        writeToNBT(data);
        return new net.minecraft.network.play.server.S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, data);
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager manager,
        net.minecraft.network.play.server.S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
    }
}

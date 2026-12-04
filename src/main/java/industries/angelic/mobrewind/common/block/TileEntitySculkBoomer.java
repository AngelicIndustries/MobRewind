/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

/**
 * Alex's Mobs' sculk boomer's tile entity: heard, it opens and screams for a second, a ring of sound running out to
 * four blocks that hurts for 6 to 8 and throws back what it reaches; then it rests five seconds.
 */
public final class TileEntitySculkBoomer extends TileEntity {

    /** Below zero while it screams, counting up to it; above zero while it rests. */
    private int screamTime;
    private boolean prevOpen;

    void hear(double x, double y, double z) {
        if (screamTime != 0 || muffled(x, y, z)) return;
        screamTime = -20;
    }

    /** Wool between it and the sound muffles it, as wool keeps vibrations from modern's sculk. */
    private boolean muffled(double x, double y, double z) {
        Vec3 from = Vec3.createVectorHelper(x, y, z),
            to = Vec3.createVectorHelper(xCoord + .5, yCoord + .5, zCoord + .5);
        for (int i = 0; i < 16; i++) {
            MovingObjectPosition hit = worldObj.func_147447_a(from, to, false, true, false);
            if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
                || hit.blockX == xCoord && hit.blockY == yCoord && hit.blockZ == zCoord) return false;
            if (worldObj.getBlock(hit.blockX, hit.blockY, hit.blockZ) == Blocks.wool) return true;
            // Past the block it hit, on toward the boomer (1.7.10's a.subtract(b) is b - a).
            Vec3 step = from.subtract(to)
                .normalize();
            from = hit.hitVec.addVector(step.xCoord * .05, step.yCoord * .05, step.zCoord * .05);
        }
        return false;
    }

    public boolean isScreaming() {
        return screamTime < 0;
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote || !(getBlockType() instanceof BlockSculkBoomer)) return;
        int meta = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        if (screamTime < 0 && (meta & BlockSculkBoomer.POWERED) == 0) {
            meta |= BlockSculkBoomer.OPEN;
            if (++screamTime >= 0) {
                screamTime = 100;
                meta &= ~BlockSculkBoomer.OPEN;
            }
            float progress = 1 - screamTime / -20F;
            double cx = xCoord + .5, cy = yCoord + .5, cz = zCoord + .5;
            AxisAlignedBB box = AxisAlignedBB
                .getBoundingBox(xCoord - 4, yCoord - .25, zCoord - 4, xCoord + 4, yCoord + .25, zCoord + 4);
            if (screamTime < 0) for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                EntityLivingBase entity = (EntityLivingBase) o;
                double distance = .5 + Math.hypot(entity.posX - cx, entity.posZ - cz);
                if (distance < 4 * progress && distance > 3.5 * progress
                    && !muffled(entity.posX, entity.posY, entity.posZ)) {
                    entity.attackEntityFrom(DamageSource.magic, 6 + worldObj.rand.nextInt(3));
                    entity.knockBack(null, 0, cx - entity.posX, cz - entity.posZ);
                }
            }
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, meta, 3);
        } else if (screamTime > 0) screamTime--;
        boolean open = (worldObj.getBlockMetadata(xCoord, yCoord, zCoord) & BlockSculkBoomer.OPEN) != 0;
        if (!prevOpen && open) {
            boolean fart = worldObj.rand.nextInt(100) == 0;
            worldObj.playSoundEffect(
                xCoord + .5,
                yCoord + .5,
                zCoord + .5,
                fart ? "mobrewind:block.sculk_boomer.fart" : "mobrewind:block.sculk_boomer.boom",
                4,
                worldObj.rand.nextFloat() * .2F + .9F);
            worldObj.addBlockEvent(xCoord, yCoord, zCoord, getBlockType(), 1, 0);
        }
        prevOpen = open;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        screamTime = tag.getInteger("ScreamCooldown");
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("ScreamCooldown", screamTime);
    }
}

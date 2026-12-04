/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import industries.angelic.mobrewind.common.event.Lassos;
import industries.angelic.mobrewind.common.item.ModItems;
import io.netty.buffer.ByteBuf;

/**
 * Alex's Mobs' thrown vine lasso: a creature it lands on is lassoed to its thrower; anything else, or flying more than
 * 15 blocks from its thrower, and it comes back to the thrower's inventory.
 */
public final class EntityVineLasso extends EntityThrowable implements IEntityAdditionalSpawnData {

    private int throwerId = -1;

    public EntityVineLasso(World world) {
        super(world);
        setSize(.5F, .5F);
    }

    public EntityVineLasso(World world, EntityLivingBase thrower) {
        super(world, thrower);
        setSize(.5F, .5F);
        throwerId = thrower.getEntityId();
        setPosition(thrower.posX, thrower.boundingBox.minY + thrower.getEyeHeight() + .15, thrower.posZ);
        if (thrower instanceof EntityPlayer) setPosition(posX, thrower.boundingBox.minY + 1.62 + .15, posZ);
    }

    /** Its thrower, on either side. */
    public Entity thrower() {
        if (getThrower() != null) return getThrower();
        return throwerId == -1 ? null : worldObj.getEntityByID(throwerId);
    }

    @Override
    protected float getGravityVelocity() {
        return .02F;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        Entity thrower = thrower();
        if (!worldObj.isRemote && !isDead && thrower != null && getDistanceToEntity(thrower) > 15) comeBack();
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote) return;
        EntityLivingBase thrower = getThrower();
        if (hit.entityHit != null) {
            if (hit.entityHit == thrower || !(hit.entityHit instanceof EntityLivingBase)
                || Lassos.lassoedTo((EntityLivingBase) hit.entityHit) != null) return;
            setDead();
            if (thrower != null) Lassos.lasso(thrower, (EntityLivingBase) hit.entityHit);
            return;
        }
        comeBack();
    }

    /** Back into its thrower's inventory, or dropped where it is. */
    private void comeBack() {
        setDead();
        ItemStack lasso = new ItemStack(ModItems.VINE_LASSO);
        Entity thrower = thrower();
        if (thrower instanceof EntityPlayer && ((EntityPlayer) thrower).inventory.addItemStackToInventory(lasso)) {
            ((EntityPlayer) thrower).inventoryContainer.detectAndSendChanges();
            return;
        }
        worldObj.spawnEntityInWorld(new EntityItem(worldObj, posX, posY, posZ, lasso));
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeInt(throwerId);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        throwerId = buffer.readInt();
    }
}

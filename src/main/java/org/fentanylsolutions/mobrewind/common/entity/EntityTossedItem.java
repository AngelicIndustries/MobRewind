/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class EntityTossedItem extends EntityThrowable {

    private EntityLivingBase owner;
    private UUID ownerUUID;
    private final Set<Integer> hitEntities = new HashSet<>();

    public EntityTossedItem(World world) {
        super(world);
        setSize(.5F, .5F);
        isImmuneToFire = true;
    }

    public EntityTossedItem(World world, EntityLivingBase owner) {
        super(world, owner);
        setSize(.5F, .5F);
        isImmuneToFire = true;
        this.owner = owner;
        ownerUUID = owner.getUniqueID();
        dataWatcher.updateObject(17, owner.getEntityId());
        setPosition(owner.posX, owner.posY + owner.getEyeHeight() - .1, owner.posZ);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(16, (byte) 0);
        dataWatcher.addObject(17, -1);
    }

    public boolean isDart() {
        return dataWatcher.getWatchableObjectByte(16) != 0;
    }

    public void setDart(boolean value) {
        dataWatcher.updateObject(16, (byte) (value ? 1 : 0));
    }

    public Item getThrownItem() {
        return isDart() ? ModItems.ANCIENT_DART : Item.getItemFromBlock(Blocks.cobblestone);
    }

    @Override
    protected float getGravityVelocity() {
        return .03F;
    }

    @Override
    public EntityLivingBase getThrower() {
        if (owner != null) return owner;
        Entity byId = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(17));
        if (byId instanceof EntityLivingBase && (ownerUUID == null || ownerUUID.equals(byId.getUniqueID())))
            return owner = (EntityLivingBase) byId;
        if (!worldObj.isRemote && ownerUUID != null && (ticksExisted == 0 || ticksExisted % 20 == 0))
            for (Object o : worldObj.loadedEntityList)
                if (o instanceof EntityLivingBase && ownerUUID.equals(((Entity) o).getUniqueID())) {
                    owner = (EntityLivingBase) o;
                    dataWatcher.updateObject(17, owner.getEntityId());
                    return owner;
                }
        return super.getThrower();
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote) return;
        EntityLivingBase shooter = getThrower();
        Entity target = hit.entityHit;
        if (target != null && shooter instanceof EntityCapuchinMonkey
            && !((EntityCapuchinMonkey) shooter).allied(target)
            && !(target instanceof EntityCapuchinMonkey && !((EntityCapuchinMonkey) shooter).isTamed())
            && hitEntities.add(target.getEntityId()))
            target.attackEntityFrom(DamageSource.causeThrownDamage(this, shooter), isDart() ? 8 : 4);
        if (!isDart() || target == null) {
            worldObj.setEntityState(this, (byte) 3);
            setDead();
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && ticksExisted > 1200) setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("Dart", isDart());
        if (ownerUUID != null) tag.setString("TossOwnerUUID", ownerUUID.toString());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        setDart(tag.getBoolean("Dart"));
        owner = null;
        ownerUUID = null;
        hitEntities.clear();
        if (tag.hasKey("TossOwnerUUID")) try {
            ownerUUID = UUID.fromString(tag.getString("TossOwnerUUID"));
        } catch (IllegalArgumentException ignored) {}
        dataWatcher.updateObject(17, -1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte state) {
        if (state == 3) {
            for (int i = 0; i < 8; i++) worldObj.spawnParticle(
                "iconcrack_" + Item.getIdFromItem(getThrownItem()),
                posX,
                posY,
                posZ,
                (rand.nextFloat() - .5) * .08,
                (rand.nextFloat() - .5) * .08,
                (rand.nextFloat() - .5) * .08);
        } else super.handleHealthUpdate(state);
    }
}

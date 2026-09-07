/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry;

/** Short cosmetic firework with optional typed glider attachment. Flight integration is server authoritative. */
public final class EntityEnderiophageRocket extends Entity {

    private int life, lifetime;
    private EntityLivingBase boosted;
    private UUID boostedUuid;

    public EntityEnderiophageRocket(World w) {
        super(w);
        setSize(.5F, .5F);
        isImmuneToFire = true;
        lifetime = 18 + rand.nextInt(14);
    }

    public EntityEnderiophageRocket(World w, double x, double y, double z) {
        this(w);
        setPosition(x, y, z);
        motionX = rand.nextGaussian() * .001;
        motionY = .05;
        motionZ = rand.nextGaussian() * .001;
    }

    public EntityEnderiophageRocket(World w, EntityLivingBase p) {
        this(w, p.posX, p.posY, p.posZ);
        boosted = p;
        boostedUuid = p.getUniqueID();
        dataWatcher.updateObject(20, p.getEntityId());
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, -1);
    }

    public int getLife() {
        return life;
    }

    public int getLifetime() {
        return lifetime;
    }

    public boolean isBoosting() {
        return dataWatcher.getWatchableObjectInt(20) >= 0 || boostedUuid != null;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (worldObj.isRemote) {
            MobRewind.proxy.phageParticles(this, false);
            return;
        }
        if (life == 0) playSound("fireworks.launch", 3, 1);
        if (isBoosting()) {
            if (boosted == null && boostedUuid != null) for (Object o : worldObj.loadedEntityList)
                if (o instanceof EntityLivingBase && ((Entity) o).getUniqueID()
                    .equals(boostedUuid)) {
                        boosted = (EntityLivingBase) o;
                        dataWatcher.updateObject(20, boosted.getEntityId());
                        break;
                    }
            if (boosted != null && boosted.isEntityAlive()
                && boosted.worldObj == worldObj
                && EnderiophageRegistry.gliding(boosted)) {
                Vec3 look = boosted.getLookVec();
                boosted.motionX += look.xCoord * .1 + (look.xCoord * 1.5 - boosted.motionX) * .5;
                boosted.motionY += look.yCoord * .1 + (look.yCoord * 1.5 - boosted.motionY) * .5;
                boosted.motionZ += look.zCoord * .1 + (look.zCoord * 1.5 - boosted.motionZ) * .5;
                boosted.velocityChanged = true;
                setPosition(boosted.posX, boosted.posY, boosted.posZ);
                motionX = boosted.motionX;
                motionY = boosted.motionY;
                motionZ = boosted.motionZ;
            } else {
                setDead();
                return;
            }
        } else {
            motionX *= 1.15;
            motionZ *= 1.15;
            motionY += .04;
            moveEntity(motionX, motionY, motionZ);
        }
        double h = Math.sqrt(motionX * motionX + motionZ * motionZ);
        float yaw = (float) Math.toDegrees(Math.atan2(motionX, motionZ)),
            pitch = (float) Math.toDegrees(Math.atan2(motionY, h));
        rotationYaw += MathHelper.wrapAngleTo180_float(yaw - rotationYaw) * .2F;
        rotationPitch += MathHelper.wrapAngleTo180_float(pitch - rotationPitch) * .2F;
        if (++life > lifetime) {
            worldObj.setEntityState(this, (byte) 17);
            setDead();
        }
    }

    @Override
    public void handleHealthUpdate(byte id) {
        if (id == 17) MobRewind.proxy.phageParticles(this, true);
        else super.handleHealthUpdate(id);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound n) {
        n.setInteger("Life", life);
        n.setInteger("LifeTime", lifetime);
        if (boostedUuid != null) n.setString("Boosted", boostedUuid.toString());
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound n) {
        life = Math.max(0, n.getInteger("Life"));
        lifetime = MathHelper.clamp_int(n.getInteger("LifeTime"), 18, 31);
        if (n.hasKey("Boosted")) try {
            boostedUuid = UUID.fromString(n.getString("Boosted"));
        } catch (IllegalArgumentException ignored) {
            boostedUuid = null;
        }
    }

    @Override
    public boolean canAttackWithItem() {
        return false;
    }
}

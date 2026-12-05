/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.UUID;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Harmless sound wave; combat return authority is bound to owner, target UUID and target generation. */
public final class EntityCachalotEcho extends Entity
    implements IProjectile, cpw.mods.fml.common.registry.IEntityAdditionalSpawnData {

    private UUID ownerId, targetId;
    private EntityLivingBase owner;
    private int epoch, age;
    private boolean impacting;

    public EntityCachalotEcho(World w) {
        super(w);
        setSize(2, 2);
        isImmuneToFire = true;
        noClip = true;
    }

    public EntityCachalotEcho(World w, EntityCachalotWhale shooter, EntityLivingBase target, int generation) {
        this(w);
        setOwner(shooter);
        targetId = target.getUniqueID();
        epoch = generation;
    }

    public EntityCachalotEcho(World w, EntityLivingBase player, boolean right, boolean green) {
        this(w);
        setOwner(player);
        flag(2, true);
        flag(4, green);
        flag(8, true);
        age = 15;
        double yaw = Math.toRadians(player.rotationYawHead + (right ? 90 : -90));
        setPosition(
            player.posX - player.width * .5 * Math.sin(yaw),
            player.posY + 1,
            player.posZ + player.width * .5 * Math.cos(yaw));
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, (byte) 0);
        dataWatcher.addObject(21, -1);
    }

    private boolean flag(int mask) {
        return (dataWatcher.getWatchableObjectByte(20) & mask) != 0;
    }

    private void flag(int mask, boolean value) {
        int flags = dataWatcher.getWatchableObjectByte(20);
        dataWatcher.updateObject(20, (byte) (value ? flags | mask : flags & ~mask));
    }

    public boolean isReturning() {
        return flag(1);
    }

    public void setReturning(boolean v) {
        flag(1, v);
    }

    public boolean isFasterAnimation() {
        return flag(2);
    }

    public boolean isGreen() {
        return flag(4);
    }

    public boolean isPlayerLaunched() {
        return flag(8);
    }

    public int getEchoAge() {
        return age;
    }

    @Override
    public void writeSpawnData(io.netty.buffer.ByteBuf out) {
        out.writeInt(age);
        out.writeDouble(motionX);
        out.writeDouble(motionY);
        out.writeDouble(motionZ);
    }

    @Override
    public void readSpawnData(io.netty.buffer.ByteBuf in) {
        age = Math.max(0, in.readInt());
        motionX = in.readDouble();
        motionY = in.readDouble();
        motionZ = in.readDouble();
        orient();
        prevRotationYaw = rotationYaw;
        prevRotationPitch = rotationPitch;
    }

    private void setOwner(EntityLivingBase e) {
        owner = e;
        ownerId = e.getUniqueID();
        dataWatcher.updateObject(21, e.getEntityId());
    }

    public EntityLivingBase getOwner() {
        if (owner != null && owner.isEntityAlive() && owner.worldObj == worldObj) return owner;
        Entity e = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(21));
        if (e instanceof EntityLivingBase && (worldObj.isRemote || e.getUniqueID()
            .equals(ownerId))) return owner = (EntityLivingBase) e;
        return null;
    }

    @Override
    public void setThrowableHeading(double x, double y, double z, float speed, float error) {
        double length = Math.sqrt(x * x + y * y + z * z);
        if (!Double.isFinite(length) || length < 1E-8) {
            motionX = motionY = motionZ = 0;
            return;
        }
        motionX = (x / length + rand.nextGaussian() * .0075 * error) * speed;
        motionY = (y / length + rand.nextGaussian() * .0075 * error) * speed;
        motionZ = (z / length + rand.nextGaussian() * .0075 * error) * speed;
        orient();
        prevRotationYaw = rotationYaw;
        prevRotationPitch = rotationPitch;
    }

    private void orient() {
        rotationYaw = (float) Math.toDegrees(Math.atan2(motionX, motionZ)) - 90;
        rotationPitch = (float) Math.toDegrees(Math.atan2(motionY, Math.sqrt(motionX * motionX + motionZ * motionZ)));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        age++;
        if (!worldObj.isRemote) {
            if (age > 100 || !Double.isFinite(motionX + motionY + motionZ)) {
                setDead();
                return;
            }
            if (!isPlayerLaunched()) {
                EntityLivingBase shooter = getOwner();
                if (!(shooter instanceof EntityCachalotWhale) || ((EntityCachalotWhale) shooter).isNoAI()
                    || !isInWater()
                        && worldObj.getBlock((int) Math.floor(posX), (int) Math.floor(posY), (int) Math.floor(posZ))
                            .getMaterial() != Material.water) {
                    setDead();
                    return;
                }
                EntityCachalotWhale whale = (EntityCachalotWhale) shooter;
                EntityLivingBase victim = whale.getAttackTarget();
                if (victim == null || !victim.isEntityAlive()
                    || !victim.getUniqueID()
                        .equals(targetId)
                    || whale.getEchoEpoch() != epoch) {
                    setDead();
                    return;
                }
                if (isReturning()
                    && getDistanceSqToEntity(whale.headPart) < whale.headPart.width * whale.headPart.width) {
                    whale.receiveEcho(targetId, epoch);
                    setDead();
                    return;
                }
                Vec3 from = Vec3.createVectorHelper(posX, posY, posZ), to = from.addVector(motionX, motionY, motionZ);
                // 1.7.10's block trace moves the start it is given, which the entity checks below still need.
                MovingObjectPosition block = worldObj
                    .rayTraceBlocks(Vec3.createVectorHelper(from.xCoord, from.yCoord, from.zCoord), to, false);
                double best = block == null ? Double.MAX_VALUE : from.squareDistanceTo(block.hitVec);
                Entity hit = null;
                for (Object o : worldObj.getEntitiesWithinAABBExcludingEntity(
                    this,
                    boundingBox.addCoord(motionX, motionY, motionZ)
                        .expand(1, 1, 1))) {
                    Entity candidate = (Entity) o;
                    if (!candidate.canBeCollidedWith() || candidate == shooter
                        || candidate instanceof EntityCachalotPart
                            && ((EntityCachalotPart) candidate).getParent() == shooter
                            && !isReturning())
                        continue;
                    if (isReturning() && !(candidate instanceof EntityCachalotPart
                        && ((EntityCachalotPart) candidate).getParent() == shooter)) continue;
                    MovingObjectPosition cross = candidate.boundingBox.expand(.3, .3, .3)
                        .calculateIntercept(from, to);
                    if (cross != null && from.squareDistanceTo(cross.hitVec) < best) {
                        best = from.squareDistanceTo(cross.hitVec);
                        hit = candidate;
                    }
                }
                if (hit != null) {
                    impact(hit);
                    if (isDead) return;
                } else if (block != null) {
                    setDead();
                    return;
                }
            }
        }
        setPosition(posX + motionX, posY + motionY, posZ + motionZ);
        motionX *= .99F;
        motionY *= .99F;
        motionZ *= .99F;
        orient();
    }

    public boolean impact(Entity hit) {
        if (worldObj.isRemote || impacting || isPlayerLaunched() || isDead) return false;
        EntityLivingBase e = getOwner();
        if (!(e instanceof EntityCachalotWhale)) return false;
        EntityCachalotWhale whale = (EntityCachalotWhale) e;
        EntityLivingBase target = whale.getAttackTarget();
        if (target == null || !target.getUniqueID()
            .equals(targetId) || epoch != whale.getEchoEpoch() || whale.isNoAI()) return false;
        impacting = true;
        try {
            if (isReturning()) {
                if (hit != whale
                    && !(hit instanceof EntityCachalotPart && ((EntityCachalotPart) hit).getParent() == whale))
                    return false;
                boolean accepted = whale.receiveEcho(targetId, epoch);
                setDead();
                return accepted;
            }
            if (hit == whale || hit instanceof EntityCachalotPart && ((EntityCachalotPart) hit).getParent() == whale)
                return false;
            EntityCachalotEcho reply = new EntityCachalotEcho(worldObj, whale, target, epoch);
            reply.setReturning(true);
            reply.setPosition(posX, posY, posZ);
            Vec3 mouth = whale.getReturnEchoVector();
            reply.setThrowableHeading(mouth.xCoord - posX, mouth.yCoord - posY, mouth.zCoord - posZ, 1, 0);
            boolean accepted = worldObj.spawnEntityInWorld(reply);
            setDead();
            return accepted;
        } finally {
            impacting = false;
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound n) {
        if (ownerId != null) n.setString("Owner", ownerId.toString());
        if (targetId != null) n.setString("Target", targetId.toString());
        n.setInteger("Epoch", epoch);
        n.setInteger("EchoAge", age);
        n.setByte("EchoFlags", dataWatcher.getWatchableObjectByte(20));
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound n) {
        try {
            ownerId = UUID.fromString(n.getString("Owner"));
        } catch (IllegalArgumentException ignored) {
            ownerId = null;
        }
        try {
            targetId = UUID.fromString(n.getString("Target"));
        } catch (IllegalArgumentException ignored) {
            targetId = null;
        }
        epoch = n.getInteger("Epoch");
        age = Math.max(0, n.getInteger("EchoAge"));
        dataWatcher.updateObject(20, n.getByte("EchoFlags"));
        owner = null;
        if (!worldObj.isRemote && ownerId != null) for (Object o : worldObj.loadedEntityList) {
            Entity e = (Entity) o;
            if (e instanceof EntityLivingBase && e.getUniqueID()
                .equals(ownerId)) {
                setOwner((EntityLivingBase) e);
                break;
            }
        }
    }
}

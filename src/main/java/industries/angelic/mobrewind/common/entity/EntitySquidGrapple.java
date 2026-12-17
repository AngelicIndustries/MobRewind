/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;

/**
 * Alex's Mobs' squid grapple tentacle: shot from a grappling squok, it falls fast and sticks to the first block it
 * hits, then pulls its owner toward it, less while the owner moves on their own, and spares them fall damage on the
 * way. It lets go and flies back when its owner sneaks, when its block goes, or when a fifth is shot while four
 * hold. It is never saved.
 *
 * <p>
 * Alex's Mobs counts a tentacle on its way back toward the four; here only holding ones count.
 */
public final class EntitySquidGrapple extends Entity implements IEntityAdditionalSpawnData {

    /** How many tentacles one owner may have out. */
    public static final int MAX_HOOKS = 4;

    private static final int OWNER = 16, STUCK_X = 17, STUCK_Y = 18, STUCK_Z = 19, FACE = 20, WITHDRAWING = 21;
    private static final Map<EntityLivingBase, List<EntitySquidGrapple>> HOOKS = new WeakHashMap<>();

    private int ticksWithdrawing;

    public EntitySquidGrapple(World world) {
        super(world);
        setSize(.5F, .5F);
        ignoreFrustumCheck = true;
    }

    /** At its owner's side by their right hand or their left, a little below their eyes. */
    public EntitySquidGrapple(World world, EntityLivingBase owner, boolean right) {
        this(world);
        dataWatcher.updateObject(OWNER, owner.getEntityId());
        float rot = (float) Math.toRadians(owner.rotationYawHead + (right ? 60 : -60));
        setPosition(
            owner.posX - owner.width * .5 * MathHelper.sin(rot),
            eyeY(owner) - .2,
            owner.posZ + owner.width * .5 * MathHelper.cos(rot));
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(OWNER, -1);
        dataWatcher.addObject(STUCK_X, 0);
        dataWatcher.addObject(STUCK_Y, -1);
        dataWatcher.addObject(STUCK_Z, 0);
        dataWatcher.addObject(FACE, 0);
        dataWatcher.addObject(WITHDRAWING, (byte) 0);
    }

    private static double eyeY(Entity entity) {
        return entity.boundingBox.minY + (entity instanceof EntityPlayer ? 1.62 : entity.getEyeHeight());
    }

    /** Sent off along a heading at a speed, a little off true as an arrow is. */
    public void shoot(double x, double y, double z, float speed, float inaccuracy) {
        double length = MathHelper.sqrt_double(x * x + y * y + z * z);
        motionX = (x / length + rand.nextGaussian() * .0075 * inaccuracy) * speed;
        motionY = (y / length + rand.nextGaussian() * .0075 * inaccuracy) * speed;
        motionZ = (z / length + rand.nextGaussian() * .0075 * inaccuracy) * speed;
    }

    public Entity getOwner() {
        int id = dataWatcher.getWatchableObjectInt(OWNER);
        return id == -1 ? null : worldObj.getEntityByID(id);
    }

    /** Whether it holds fast to a block. */
    public boolean isStuck() {
        return dataWatcher.getWatchableObjectInt(STUCK_Y) >= 0;
    }

    public int stuckX() {
        return dataWatcher.getWatchableObjectInt(STUCK_X);
    }

    public int stuckY() {
        return dataWatcher.getWatchableObjectInt(STUCK_Y);
    }

    public int stuckZ() {
        return dataWatcher.getWatchableObjectInt(STUCK_Z);
    }

    /** The face of its block it holds to. */
    public ForgeDirection face() {
        return ForgeDirection.getOrientation(dataWatcher.getWatchableObjectInt(FACE));
    }

    private void stick(int x, int y, int z, int face) {
        dataWatcher.updateObject(STUCK_X, x);
        dataWatcher.updateObject(STUCK_Y, y);
        dataWatcher.updateObject(STUCK_Z, z);
        dataWatcher.updateObject(FACE, face);
    }

    public boolean isWithdrawing() {
        return dataWatcher.getWatchableObjectByte(WITHDRAWING) != 0;
    }

    /** Lets go and flies back to its owner. */
    public void withdraw() {
        dataWatcher.updateObject(WITHDRAWING, (byte) 1);
        dataWatcher.updateObject(STUCK_Y, -1);
    }

    /**
     * Counts a tentacle its owner has just shot; if that makes five holding, the oldest lets go. Server side.
     */
    public static void fired(EntityLivingBase owner, EntitySquidGrapple hook) {
        List<EntitySquidGrapple> hooks = HOOKS.computeIfAbsent(owner, o -> new ArrayList<>());
        hooks.removeIf(h -> h.isDead || h.isWithdrawing());
        if (hooks.size() >= MAX_HOOKS) hooks.remove(0)
            .withdraw();
        hooks.add(hook);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        Entity owner = getOwner();
        if (!worldObj.isRemote) {
            if (owner == null || !owner.isEntityAlive()) {
                setDead();
                return;
            }
            if (owner.isSneaking()) withdraw();
        }
        if (isWithdrawing()) {
            if (owner != null) flyBack(owner);
        } else if (isStuck()) hold(owner);
        else fly();
    }

    private void flyBack(Entity owner) {
        ticksWithdrawing++;
        double dx = owner.posX - posX, dy = eyeY(owner) - .2 - posY, dz = owner.posZ - posZ;
        double distance = MathHelper.sqrt_double(dx * dx + dy * dy + dz * dz);
        if (distance <= 1.2 || ticksWithdrawing >= 200) {
            if (!worldObj.isRemote) setDead();
            return;
        }
        motionX = dx / distance * 1.2;
        motionY = dy / distance * 1.2;
        motionZ = dz / distance * 1.2;
        rotationYaw = MathHelper.wrapAngleTo180_float((float) -Math.toDegrees(Math.atan2(dx, dz))) - 180;
        rotationPitch = (float) Math.toDegrees(Math.atan2(dy, MathHelper.sqrt_double(dx * dx + dz * dz)));
        prevRotationYaw = rotationYaw;
        prevRotationPitch = rotationPitch;
        setPosition(posX + motionX, posY + motionY, posZ + motionZ);
    }

    private void fly() {
        Vec3 from = Vec3.createVectorHelper(posX, posY, posZ),
            to = Vec3.createVectorHelper(posX + motionX, posY + motionY, posZ + motionZ);
        MovingObjectPosition hit = worldObj.func_147447_a(from, to, false, true, false);
        if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            motionX = motionY = motionZ = 0;
            if (!worldObj.isRemote) {
                stick(hit.blockX, hit.blockY, hit.blockZ, hit.sideHit);
                hold(getOwner());
            } else setPosition(hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
            return;
        }
        // Buried in a solid block it stops.
        Material in = worldObj
            .getBlock(MathHelper.floor_double(posX), MathHelper.floor_double(posY), MathHelper.floor_double(posZ))
            .getMaterial();
        if (in == Material.air || in.isLiquid()) setPosition(to.xCoord, to.yCoord, to.zCoord);
        else motionX = motionY = motionZ = 0;
        motionX *= .99;
        motionY = motionY * .99 - .1;
        motionZ *= .99;
    }

    /** Fast to its block's face, pulling its owner toward it. */
    private void hold(Entity owner) {
        ForgeDirection face = face();
        setPosition(
            stuckX() + .5 + face.offsetX * .55,
            stuckY() + .5 + face.offsetY * .55,
            stuckZ() + .5 + face.offsetZ * .55);
        float pitch = rotationPitch, yaw = rotationYaw;
        switch (face) {
            case UP:
                pitch = 0;
                break;
            case DOWN:
                pitch = 180;
                break;
            case NORTH:
                pitch = -90;
                yaw = 0;
                break;
            case EAST:
                pitch = -90;
                yaw = 90;
                break;
            case SOUTH:
                pitch = -90;
                yaw = 180;
                break;
            case WEST:
                pitch = -90;
                yaw = -90;
                break;
            default:
        }
        setRotation(yaw, pitch);
        if (owner != null && getDistanceSq(owner.posX, owner.boundingBox.minY, owner.posZ) > 4) {
            float swing = 1;
            if (owner instanceof EntityLivingBase) {
                EntityLivingBase living = (EntityLivingBase) owner;
                swing -= (float) Math.min(
                    1,
                    Math.sqrt(living.moveStrafing * living.moveStrafing + living.moveForward * living.moveForward)
                        * .333);
            }
            double dx = posX - owner.posX,
                dy = posY - (eyeY(owner) - owner.boundingBox.minY) / 2 - owner.boundingBox.minY, dz = posZ - owner.posZ;
            double length = MathHelper.sqrt_double(dx * dx + dy * dy + dz * dz);
            if (length > 0) {
                owner.motionX += dx / length * .2 * swing;
                owner.motionY += dy / length * .2 * swing;
                owner.motionZ += dz / length * .2 * swing;
            }
            if (!owner.onGround) owner.fallDistance = 0;
        }
        if (!worldObj.isRemote && worldObj.getBlock(stuckX(), stuckY(), stuckZ())
            .getMaterial() == Material.air) withdraw();
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {}

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isInRangeToRenderDist(double distanceSq) {
        return distanceSq < 64 * 64 * renderDistanceWeight * renderDistanceWeight;
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeDouble(motionX);
        buffer.writeDouble(motionY);
        buffer.writeDouble(motionZ);
        buffer.writeFloat(rotationYaw);
        buffer.writeFloat(rotationPitch);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        motionX = buffer.readDouble();
        motionY = buffer.readDouble();
        motionZ = buffer.readDouble();
        setRotation(buffer.readFloat(), buffer.readFloat());
        prevRotationYaw = rotationYaw;
        prevRotationPitch = rotationPitch;
    }
}

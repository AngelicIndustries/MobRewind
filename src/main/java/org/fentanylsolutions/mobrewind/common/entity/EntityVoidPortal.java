/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.mobrewind.api.voidworm.VoidWormActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.voidworm.VoidWormRegistry;

/** A published, two-ended travel contract. Unaccepted or half-created pairs cannot transport anything. */
public final class EntityVoidPortal extends Entity {

    private static final Set<Entity> CREATING = Collections.newSetFromMap(new IdentityHashMap<Entity, Boolean>());
    private UUID sister;
    private int exitDimension, destinationX, destinationY, destinationZ;
    private boolean hasDestination, openingSound, closingSound, acting;

    public EntityVoidPortal(World world) {
        super(world);
        setSize(3, .3F);
        noClip = true;
        isImmuneToFire = true;
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(20, 0); // DOWN in Forge's six-face order
        dataWatcher.addObject(21, 300);
        dataWatcher.addObject(22, (byte) 0); // shattered, then published
        dataWatcher.addObject(23, 0); // persistent animation age
    }

    public int getAttachmentFacing() {
        return dataWatcher.getWatchableObjectInt(20);
    }

    public void setAttachmentFacing(int face) {
        dataWatcher.updateObject(20, Math.max(0, Math.min(5, face)));
        resizePortal();
    }

    public int getLifespan() {
        return dataWatcher.getWatchableObjectInt(21);
    }

    public void setLifespan(int life) {
        dataWatcher.updateObject(21, Math.max(0, Math.min(10000, life)));
    }

    public int getPortalAge() {
        return dataWatcher.getWatchableObjectInt(23);
    }

    public boolean isShattered() {
        return (dataWatcher.getWatchableObjectByte(22) & 1) != 0;
    }

    public boolean isPublished() {
        return (dataWatcher.getWatchableObjectByte(22) & 2) != 0;
    }

    public UUID getSisterId() {
        return sister;
    }

    public int getExitDimension() {
        return exitDimension;
    }

    public Vec3 getDestination() {
        return hasDestination ? Vec3.createVectorHelper(destinationX + .5, destinationY + .5, destinationZ + .5) : null;
    }

    public EntityVoidPortal getLoadedSister() {
        WorldServer destination = DimensionManager.getWorld(exitDimension);
        if (destination != null && sister != null) for (Object o : destination.loadedEntityList) {
            if (o instanceof EntityVoidPortal && !((Entity) o).isDead && sister.equals(((Entity) o).getUniqueID()))
                return (EntityVoidPortal) o;
        }
        return null;
    }

    /** One bounded extension on accepted entry, never a per-tick refresh while a worm is nearby. */
    void keepOpenForTransit(int segments) {
        int remaining = VoidWormTransit.duration(segments) + 21;
        setLifespan(Math.max(getLifespan(), remaining));
        EntityVoidPortal other = getLoadedSister();
        if (other != null) other.setLifespan(Math.max(other.getLifespan(), remaining));
    }

    /** Caller owns payment and passes its fresh inventory/AI condition. No chunk generation occurs here. */
    public static EntityVoidPortal createPair(Entity actor, WorldServer start, Vec3 from, int face, WorldServer end,
        Vec3 to, int endFace, int life, boolean shattered, BooleanSupplier fresh) {
        if (actor == null || actor.isDead
            || actor.worldObj != start
            || start == null
            || end == null
            || !endpointLoaded(start, from)
            || !endpointLoaded(end, to)
            || !CREATING.add(actor)) return null;
        EntityVoidPortal a = new EntityVoidPortal(start), b = new EntityVoidPortal(end);
        boolean committed = false;
        try {
            a.setPosition(from.xCoord, from.yCoord, from.zCoord);
            b.setPosition(Math.floor(to.xCoord) + .5, Math.floor(to.yCoord) + .5, Math.floor(to.zCoord) + .5);
            a.setAttachmentFacing(face);
            b.setAttachmentFacing(endFace);
            a.setLifespan(life);
            b.setLifespan(life);
            a.dataWatcher.updateObject(22, (byte) (shattered ? 1 : 0));
            b.dataWatcher.updateObject(22, (byte) (shattered ? 1 : 0));
            a.linkTo(b);
            b.linkTo(a);
            if (!fresh.getAsBoolean() || !permission(actor, a)
                || !permission(actor, b)
                || !fresh.getAsBoolean()
                || actor.isDead
                || actor.worldObj != start
                || !endpointLoaded(start, from)
                || !endpointLoaded(end, to)) return null;
            if (!start.spawnEntityInWorld(a) || a.isDead || actor.isDead || !fresh.getAsBoolean()) return null;
            if (!end.spawnEntityInWorld(b) || b.isDead
                || a.isDead
                || actor.isDead
                || actor.worldObj != start
                || !fresh.getAsBoolean()
                || start.getEntityByID(a.getEntityId()) != a
                || end.getEntityByID(b.getEntityId()) != b) return null;
            a.dataWatcher.updateObject(22, (byte) (shattered ? 3 : 2));
            b.dataWatcher.updateObject(22, (byte) (shattered ? 3 : 2));
            committed = true;
            return a;
        } finally {
            if (!committed) {
                a.setDead();
                b.setDead();
            }
            CREATING.remove(actor);
        }
    }

    private static boolean permission(Entity actor, EntityVoidPortal portal) {
        return VoidWormRegistry.permit(
            Kind.PORTAL,
            portal.worldObj,
            actor,
            portal,
            MathHelper.floor_double(portal.posX),
            MathHelper.floor_double(portal.posY),
            MathHelper.floor_double(portal.posZ),
            null);
    }

    private void linkTo(EntityVoidPortal other) {
        sister = other.getUniqueID();
        exitDimension = other.worldObj.provider.dimensionId;
        destinationX = MathHelper.floor_double(other.posX);
        destinationY = MathHelper.floor_double(other.posY);
        destinationZ = MathHelper.floor_double(other.posZ);
        hasDestination = true;
    }

    private static boolean endpointLoaded(World world, Vec3 v) {
        return v != null && Double.isFinite(v.xCoord + v.yCoord + v.zCoord)
            && v.yCoord >= 0
            && v.yCoord < world.getHeight()
            && VoidWormRegistry.loadedBounds(
                world,
                AxisAlignedBB.getBoundingBox(
                    v.xCoord - 3,
                    v.yCoord - 3,
                    v.zCoord - 3,
                    v.xCoord + 3,
                    v.yCoord + 3,
                    v.zCoord + 3));
    }

    private void resizePortal() {
        int face = getAttachmentFacing();
        double x = face >= 4 ? .15 : 1.5, y = face <= 1 ? .15 : 1.5, z = face == 2 || face == 3 ? .15 : 1.5;
        boundingBox.setBounds(posX - x, posY - y, posZ - z, posX + x, posY + y, posZ + z);
    }

    @Override
    public void setPosition(double x, double y, double z) {
        super.setPosition(x, y, z);
        if (dataWatcher != null) resizePortal();
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        resizePortal();
        motionX = motionY = motionZ = 0;
        if (worldObj.isRemote) {
            org.fentanylsolutions.mobrewind.MobRewind.proxy.voidWormParticles(this, false);
            return;
        }
        if (isDead) return;
        if (!isPublished()) {
            if (ticksExisted > 1) setDead();
            return;
        }
        if (!openingSound) {
            playSound("mobrewind:entity.void_portal.open", 1, 1 + rand.nextFloat() * .2F);
            openingSound = true;
        }
        dataWatcher.updateObject(23, Math.min(10001, getPortalAge() + 1));
        if (hasDestination && getPortalAge() > 20 && getLifespan() > 20 && !acting) {
            acting = true;
            try {
                AxisAlignedBB query = boundingBox.expand(1.5, 1.5, 1.5);
                if (VoidWormRegistry.loadedBounds(worldObj, query)) {
                    int budget = 64;
                    for (Object o : new ArrayList<>(worldObj.getEntitiesWithinAABBExcludingEntity(this, query))) {
                        if (--budget < 0 || isDead) break;
                        Entity e = (Entity) o;
                        if (e instanceof EntityVoidWorm || triggerBounds().intersectsWith(e.boundingBox)) travel(e);
                    }
                }
            } finally {
                acting = false;
            }
        }
        setLifespan(getLifespan() - 1);
        if (getLifespan() <= 20 && !closingSound) {
            playSound("mobrewind:entity.void_portal.close", 1, 1 + rand.nextFloat() * .2F);
            closingSound = true;
        }
        if (getLifespan() <= 0) setDead();
    }

    /** Shrink only the two broad axes; shrinking the .3-thick axis by .4 would invert its collision slab. */
    AxisAlignedBB triggerBounds() {
        int f = getAttachmentFacing();
        return boundingBox.expand(f >= 4 ? 0 : -.2, f <= 1 ? 0 : -.2, f == 2 || f == 3 ? 0 : -.2);
    }

    public boolean travel(Entity e) {
        if (!eligible(e)) return false;
        WorldServer end = DimensionManager.getWorld(exitDimension);
        Vec3 destination = getDestination();
        if (end == null || destination == null) return false;
        if (e instanceof EntityVoidWorm) {
            if (end != worldObj) return false; // heads have a saved one-world biological ledger
        } else {
            ForgeDirection facing = ForgeDirection.getOrientation(getAttachmentFacing())
                .getOpposite();
            destination = destination.addVector(2 * facing.offsetX, 2 * facing.offsetY, 2 * facing.offsetZ);
        }
        return VoidWormTravel.transfer(this, e, end, destination);
    }

    boolean eligible(Entity e) {
        return e != null && !e.isDead
            && e.worldObj == worldObj
            && worldObj.getEntityByID(e.getEntityId()) == e
            && !isDead
            && isPublished()
            && getPortalAge() > 20
            && getLifespan() > 20
            && hasDestination
            && e.timeUntilPortal <= 0
            && !e.isSneaking()
            && !(e instanceof EntityVoidPortal)
            && !(e instanceof EntityVoidWormPart)
            && e.getParts() == null
            && !VoidWormRegistry.portalIgnored(e)
            && e.ridingEntity == null
            && e.riddenByEntity == null
            && (e instanceof EntityVoidWorm ? boundingBox.expand(1.5, 1.5, 1.5) : triggerBounds())
                .intersectsWith(e.boundingBox);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound n) {
        n.setInteger("AttachFace", getAttachmentFacing());
        n.setInteger("Lifespan", getLifespan());
        n.setInteger("PortalAge", getPortalAge());
        n.setByte("Flags", dataWatcher.getWatchableObjectByte(22));
        n.setBoolean("Opened", openingSound);
        n.setBoolean("Closed", closingSound);
        if (hasDestination) {
            n.setInteger("DX", destinationX);
            n.setInteger("DY", destinationY);
            n.setInteger("DZ", destinationZ);
        }
        n.setInteger("ExitDimension", exitDimension);
        if (sister != null) n.setString("SisterUUID", sister.toString());
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound n) {
        setAttachmentFacing(n.getInteger("AttachFace"));
        setLifespan(n.getInteger("Lifespan"));
        dataWatcher.updateObject(23, Math.max(0, Math.min(10001, n.getInteger("PortalAge"))));
        dataWatcher.updateObject(22, (byte) (n.getByte("Flags") & 3));
        openingSound = n.getBoolean("Opened");
        closingSound = n.getBoolean("Closed");
        destinationX = n.getInteger("DX");
        destinationY = n.getInteger("DY");
        destinationZ = n.getInteger("DZ");
        hasDestination = n.hasKey("DX", 99) && Math.abs((long) destinationX) <= 29999980
            && Math.abs((long) destinationZ) <= 29999980
            && destinationY >= 0
            && destinationY < 4096;
        exitDimension = n.getInteger("ExitDimension");
        sister = EntityVoidWorm.uuid(n.getString("SisterUUID"));
    }
}

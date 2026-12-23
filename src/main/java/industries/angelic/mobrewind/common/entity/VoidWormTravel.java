package industries.angelic.mobrewind.common.entity;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S07PacketRespawn;
import net.minecraft.network.play.server.S1DPacketEntityEffect;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;

import cpw.mods.fml.common.FMLCommonHandler;
import industries.angelic.mobrewind.api.voidworm.VoidWormActionEvent.Kind;
import industries.angelic.mobrewind.api.voidworm.VoidWormRegistry;

/** Same-world movement and acceptance-before-removal cross-world transfer. No vanilla portal or terrain creation. */
final class VoidWormTravel {

    private static final Set<Entity> TRANSFERRING = Collections.newSetFromMap(new IdentityHashMap<Entity, Boolean>());

    static boolean transfer(EntityVoidPortal portal, Entity e, WorldServer end, Vec3 to) {
        if (!portal.eligible(e) || !TRANSFERRING.add(e)) return false;
        try {
            WorldServer start = (WorldServer) e.worldObj;
            double x = e.posX, y = e.posY, z = e.posZ;
            NBTTagCompound before = save(e);
            if (!safe(end, e, to) || !VoidWormRegistry.permit(
                Kind.TELEPORT,
                start,
                portal,
                e,
                MathHelper.floor_double(to.xCoord),
                MathHelper.floor_double(to.yCoord),
                MathHelper.floor_double(to.zCoord),
                null) || !fresh(portal, e, before, start, x, y, z) || !safe(end, e, to)) return false;
            if (e instanceof EntityVoidWorm) {
                EntityVoidWorm worm = (EntityVoidWorm) e;
                if (!worm.beginTransit(to)) return false;
                portal.keepOpenForTransit(worm.getSegmentCount());
                return true;
            }
            if (start == end) {
                place(e, to);
                e.timeUntilPortal = Math.max(100, e.getPortalCooldown());
                return true;
            }
            if (e instanceof EntityPlayerMP) {
                transferPlayer((EntityPlayerMP) e, start, end, to);
                return e.worldObj == end && !e.isDead;
            }
            // Creating an unsupported legacy type must leave its original untouched.
            String type = EntityList.getEntityString(e);
            if (type == null) return false;
            for (Object o : end.loadedEntityList) if (!((Entity) o).isDead && e.getUniqueID()
                .equals(((Entity) o).getUniqueID())) return false;
            Entity copy = EntityList.createEntityByName(type, end);
            if (copy == null) return false;
            boolean committed = false;
            try {
                copy.readFromNBT((NBTTagCompound) before.copy());
                copy.setWorld(end);
                copy.dimension = end.provider.dimensionId;
                copy.forceSpawn = false; // A copied forceSpawn must not bypass Forge's destination-join veto.
                place(copy, to);
                copy.timeUntilPortal = Math.max(100, copy.getPortalCooldown());
                if (!end.spawnEntityInWorld(copy) || copy.isDead
                    || copy.worldObj != end
                    || end.getEntityByID(copy.getEntityId()) != copy
                    || !fresh(portal, e, before, start, x, y, z)
                    || !safe(end, copy, to)) return false;
                empty(e);
                start.removeEntity(e);
                committed = true;
                return true;
            } finally {
                if (!committed) {
                    empty(copy);
                    copy.setDead();
                }
            }
        } finally {
            TRANSFERRING.remove(e);
        }
    }

    /** Chest minecarts and the like drop what they hold as they are removed, though the other one holds it now. */
    private static void empty(Entity e) {
        if (!(e instanceof IInventory)) return;
        IInventory inventory = (IInventory) e;
        for (int i = 0; i < inventory.getSizeInventory(); i++) inventory.setInventorySlotContents(i, null);
    }

    private static NBTTagCompound save(Entity e) {
        NBTTagCompound n = new NBTTagCompound();
        e.writeToNBT(n);
        return n;
    }

    private static boolean fresh(EntityVoidPortal portal, Entity e, NBTTagCompound n, WorldServer start, double x,
        double y, double z) {
        return portal.eligible(e) && e.worldObj == start
            && e.posX == x
            && e.posY == y
            && e.posZ == z
            && n.equals(save(e));
    }

    private static boolean safe(WorldServer world, Entity e, Vec3 v) {
        if (v == null || !Double.isFinite(v.xCoord + v.yCoord + v.zCoord)
            || v.yCoord < 0
            || v.yCoord + e.height >= world.getHeight()) return false;
        AxisAlignedBB box = e.boundingBox.getOffsetBoundingBox(v.xCoord - e.posX, v.yCoord - e.posY, v.zCoord - e.posZ);
        return VoidWormRegistry.loadedBounds(world, box.expand(1, 0, 1))
            && (e instanceof EntityVoidWorm || world.getCollidingBoundingBoxes(e, box)
                .isEmpty());
    }

    private static void place(Entity e, Vec3 v) {
        e.setLocationAndAngles(v.xCoord, v.yCoord, v.zCoord, e.rotationYaw, e.rotationPitch);
        e.prevPosX = e.lastTickPosX = e.posX;
        e.prevPosY = e.lastTickPosY = e.posY;
        e.prevPosZ = e.lastTickPosZ = e.posZ;
        e.fallDistance = 0;
        if (e instanceof EntityPlayerMP) ((EntityPlayerMP) e).playerNetServerHandler
            .setPlayerLocation(e.posX, e.posY, e.posZ, e.rotationYaw, e.rotationPitch);
    }

    /**
     * Native player protocol, without transferEntityToWorld's scaled intermediate coordinate or End spawn platform.
     * Legacy World treats player joins as mandatory; integrations veto through Kind.TELEPORT before this commit.
     */
    private static void transferPlayer(EntityPlayerMP p, WorldServer start, WorldServer end, Vec3 v) {
        ServerConfigurationManager manager = MinecraftServer.getServer()
            .getConfigurationManager();
        int oldDimension = p.dimension;
        p.closeScreen();
        p.dimension = end.provider.dimensionId;
        p.playerNetServerHandler.sendPacket(
            new S07PacketRespawn(
                p.dimension,
                end.difficultySetting,
                end.getWorldInfo()
                    .getTerrainType(),
                p.theItemInWorldManager.getGameType()));
        start.removePlayerEntityDangerously(p);
        p.isDead = false;
        p.setWorld(end);
        p.setLocationAndAngles(v.xCoord, v.yCoord, v.zCoord, p.rotationYaw, p.rotationPitch);
        p.timeUntilPortal = Math.max(100, p.getPortalCooldown());
        p.fallDistance = 0;
        end.spawnEntityInWorld(p);
        manager.func_72375_a(p, start);
        p.playerNetServerHandler.setPlayerLocation(p.posX, p.posY, p.posZ, p.rotationYaw, p.rotationPitch);
        p.theItemInWorldManager.setWorld(end);
        manager.updateTimeAndWeatherForPlayer(p, end);
        manager.syncPlayerInventory(p);
        for (Object effect : p.getActivePotionEffects())
            p.playerNetServerHandler.sendPacket(new S1DPacketEntityEffect(p.getEntityId(), (PotionEffect) effect));
        FMLCommonHandler.instance()
            .firePlayerChangedDimensionEvent(p, oldDimension, p.dimension);
    }

    private VoidWormTravel() {}
}

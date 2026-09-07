package org.fentanylsolutions.mobrewind.common.entity;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;

/** Extra observer origin only inside an authorized camera's nine subscribed chunks. Server thread only. */
public final class FalconryTracking {

    private static final Map<EntityPlayerMP, EntityBaldEagle> CAMERAS = new HashMap<>();

    private FalconryTracking() {}

    static void open(EntityPlayerMP p, EntityBaldEagle a) {
        CAMERAS.put(p, a);
    }

    static void close(EntityPlayerMP p) {
        CAMERAS.remove(p);
    }

    public static double offset(Entity target, EntityPlayerMP p, double normal, boolean x) {
        EntityBaldEagle a = CAMERAS.get(p);
        if (a == null || !a.isEntityAlive() || !a.isControlled() || !a.isOwner(p) || a.worldObj != target.worldObj)
            return normal;
        int ax = net.minecraft.util.MathHelper.floor_double(a.posX) >> 4,
            az = net.minecraft.util.MathHelper.floor_double(a.posZ) >> 4;
        if (Math.abs((net.minecraft.util.MathHelper.floor_double(target.posX) >> 4) - ax) > 1
            || Math.abs((net.minecraft.util.MathHelper.floor_double(target.posZ) >> 4) - az) > 1) return normal;
        // Native tracker still checks the actual chunk subscription and sends native spawn/metadata/equipment packets.
        return x ? a.posX - target.posX : a.posZ - target.posZ;
    }
}

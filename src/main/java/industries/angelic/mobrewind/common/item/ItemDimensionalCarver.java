/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import java.util.Map;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumAction;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.collect.MapMaker;

import industries.angelic.mobrewind.api.voidworm.VoidWormActionEvent.Kind;
import industries.angelic.mobrewind.api.voidworm.VoidWormRegistry;
import industries.angelic.mobrewind.common.entity.EntityVoidPortal;

/** Full-duration held use, with a per-player/side session rather than portable stale anchor NBT on the item. */
public final class ItemDimensionalCarver extends Item {

    public static final int MAX_TIME = 200;
    private final boolean shattered;
    // By identity: in singleplayer the client's and the server's player are equal.
    private final Map<EntityPlayer, Use> sessions = new MapMaker().weakKeys()
        .makeMap();
    private final Map<EntityPlayer, Integer> cooldowns = new MapMaker().weakKeys()
        .makeMap();

    private static final class Use {

        final ItemStack stack, snapshot;
        final World world;
        final Vec3 anchor;
        final int slot;
        final boolean creative;
        final long started;
        boolean completing;

        Use(ItemStack s, EntityPlayer p, Vec3 anchor) {
            stack = s;
            snapshot = s.copy();
            world = p.worldObj;
            slot = p.inventory.currentItem;
            creative = p.capabilities.isCreativeMode;
            this.anchor = anchor;
            started = p.ticksExisted;
        }
    }

    public ItemDimensionalCarver(boolean shattered) {
        this.shattered = shattered;
        String name = shattered ? "shattered_dimensional_carver" : "dimensional_carver";
        setUnlocalizedName(name);
        setTextureName("mobrewind:dimensional_carver");
        setMaxStackSize(1);
        setMaxDamage(shattered ? 4 : 20);
        setCreativeTab(CreativeTabs.tabTools);
    }

    public boolean isShattered() {
        return shattered;
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        return shattered ? EnumRarity.rare : EnumRarity.epic;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack s) {
        return MAX_TIME;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack s) {
        return EnumAction.none;
    }

    public boolean coolingDown(EntityPlayer p) {
        long remaining = cooldowns.getOrDefault(p, 0) - p.ticksExisted;
        return remaining > 0 && remaining <= 200;
    }

    public Vec3 getActiveAnchor(EntityPlayer p) {
        Use use = sessions.get(p);
        return use != null && fresh(use, p) ? use.anchor : null;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        Use previous = sessions.get(p);
        if (previous != null && previous.completing || coolingDown(p) || s.getItemDamage() >= s.getMaxDamage())
            return s;
        Vec3 eye = Vec3.createVectorHelper(p.posX, p.posY + p.getEyeHeight(), p.posZ), look = p.getLookVec();
        Vec3 anchor = eye.addVector(look.xCoord * 1.5, look.yCoord * 1.5, look.zCoord * 1.5);
        if (!VoidWormRegistry.loadedBounds(
            w,
            AxisAlignedBB.getBoundingBox(
                Math.min(eye.xCoord, anchor.xCoord),
                Math.min(eye.yCoord, anchor.yCoord),
                Math.min(eye.zCoord, anchor.zCoord),
                Math.max(eye.xCoord, anchor.xCoord),
                Math.max(eye.yCoord, anchor.yCoord),
                Math.max(eye.zCoord, anchor.zCoord))))
            return s;
        MovingObjectPosition hit = w.rayTraceBlocks(eye, anchor, true);
        if (hit != null && hit.hitVec != null) anchor = hit.hitVec;
        ForgeDirection direction = ForgeDirection.getOrientation(nearestFace(look));
        anchor = anchor.addVector(-direction.offsetX * .1, -direction.offsetY * .1, -direction.offsetZ * .1);
        sessions.put(p, new Use(s, p, anchor));
        p.setItemInUse(s, MAX_TIME);
        industries.angelic.mobrewind.MobRewind.proxy.carverParticles(p, anchor, true);
        return s;
    }

    @Override
    public void onUsingTick(ItemStack s, EntityPlayer p, int count) {
        Use use = sessions.get(p);
        if (use == null || use.completing) return;
        if (!fresh(use, p) || p.getDistanceSq(use.anchor.xCoord, use.anchor.yCoord, use.anchor.zCoord) > 9) {
            stop(p, 40);
            return;
        }
        p.swingItem();
        industries.angelic.mobrewind.MobRewind.proxy.carverParticles(p, use.anchor, false);
        if (count % 5 == 0 && !p.worldObj.isRemote)
            p.worldObj.playSoundAtEntity(p, "mobrewind:carver.hit", 1, .5F + itemRand.nextFloat());
        if (count == 1 && !p.worldObj.isRemote) {
            // The server's held-use clock is authoritative; a caller cannot invoke a fresh session as a finished one.
            if (p.ticksExisted - use.started < 198) {
                stop(p, 40);
                return;
            }
            use.completing = true;
            boolean accepted = false;
            try {
                accepted = complete(use, p);
            } finally {
                stop(p, accepted ? 200 : 40);
            }
        }
    }

    private boolean complete(Use use, EntityPlayer p) {
        if (!fresh(use, p) || !VoidWormRegistry.permit(
            Kind.CARVE,
            use.world,
            p,
            null,
            MathHelper.floor_double(use.anchor.xCoord),
            MathHelper.floor_double(use.anchor.yCoord),
            MathHelper.floor_double(use.anchor.zCoord),
            use.stack) || !fresh(use, p)) return false;
        int facing = ForgeDirection.getOrientation(nearestFace(p.getLookVec()))
            .getOpposite()
            .ordinal();
        if (facing == 1) facing = 0;
        WorldServer end = (WorldServer) use.world;
        Vec3 target;
        if (shattered) target = shatteredDestination(p.posX, p.posY, p.posZ, facing, use.world.getHeight());
        else {
            int dimension = p instanceof EntityPlayerMP ? p.worldObj.provider.getRespawnDimension((EntityPlayerMP) p)
                : 0;
            end = MinecraftServer.getServer()
                .worldServerForDimension(dimension);
            if (end == null || end.provider.dimensionId != dimension) return false;
            ChunkCoordinates bed = p.getBedLocation(dimension);
            ChunkCoordinates spawn = bed != null ? bed : end.getSpawnPoint();
            target = Vec3.createVectorHelper(
                spawn.posX + .5,
                Math.min(end.getHeight() - 6, Math.max(1, spawn.posY + 2)),
                spawn.posZ + .5);
        }
        // Only an explicitly completed player tool use may prepare these bounded nine destination chunks.
        int cx = MathHelper.floor_double(target.xCoord) >> 4, cz = MathHelper.floor_double(target.zCoord) >> 4;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) end.theChunkProviderServer.loadChunk(cx + dx, cz + dz);
        if (!fresh(use, p)) return false;
        Vec3 safe = safeEndpoint(end, p, target, facing);
        if (safe == null) return false;
        EntityVoidPortal portal = EntityVoidPortal.createPair(
            p,
            (WorldServer) use.world,
            use.anchor,
            facing,
            end,
            safe,
            shattered ? ForgeDirection.getOrientation(facing)
                .getOpposite()
                .ordinal() : 0,
            shattered ? 2000 : 1200,
            shattered,
            () -> fresh(use, p) && p.getDistanceSq(use.anchor.xCoord, use.anchor.yCoord, use.anchor.zCoord) <= 9);
        if (portal == null) return false;
        if (!use.creative) use.stack.damageItem(1, p);
        p.inventory.markDirty();
        p.worldObj.playSoundAtEntity(p, "random.glass", 1, .5F);
        return true;
    }

    public static Vec3 shatteredDestination(double x, double y, double z, int facing, int height) {
        ForgeDirection travel = ForgeDirection.getOrientation(facing)
            .getOpposite();
        if (facing <= 1) return Vec3.createVectorHelper(Math.floor(x), facing == 0 ? 1 : height - 5, Math.floor(z));
        return Vec3.createVectorHelper(
            Math.max(-29999970, Math.min(29999970, Math.floor(x) + travel.offsetX * 1000000)),
            Math.max(1, Math.min(height - 5, Math.floor(y))),
            Math.max(-29999970, Math.min(29999970, Math.floor(z) + travel.offsetZ * 1000000)));
    }

    private static Vec3 safeEndpoint(WorldServer w, EntityPlayer p, Vec3 target, int face) {
        ForgeDirection offset = ForgeDirection.getOrientation(face)
            .getOpposite();
        for (int step = 0; step <= 16; step++) {
            int dy = step == 0 ? 0 : (step + 1) / 2 * (step % 2 == 1 ? 1 : -1);
            for (int radius = 0; radius <= 2; radius++)
                for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    double x = Math.floor(target.xCoord) + dx + .5, y = Math.floor(target.yCoord) + dy + .5,
                        z = Math.floor(target.zCoord) + dz + .5;
                    double ex = x + offset.offsetX * 2, ey = y + offset.offsetY * 2, ez = z + offset.offsetZ * 2;
                    if (y < 1 || ey < 1 || ey + p.height >= w.getHeight()) continue;
                    AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
                        ex - p.width * .5,
                        ey,
                        ez - p.width * .5,
                        ex + p.width * .5,
                        ey + p.height,
                        ez + p.width * .5);
                    if (VoidWormRegistry.loadedBounds(w, box) && w.getCollidingBoundingBoxes(p, box)
                        .isEmpty() && !w.isAnyLiquid(box)) return Vec3.createVectorHelper(x, y, z);
                }
        }
        return null; // Never carve a protection-blind hole or substitute an arbitrary distant location.
    }

    private boolean fresh(Use u, EntityPlayer p) {
        return p.isEntityAlive() && p.worldObj == u.world
            && p.inventory.currentItem == u.slot
            && p.getHeldItem() == u.stack
            && activeStack(p) == u.stack
            && u.stack.stackSize > 0
            && u.stack.getItem() == this
            && ItemStack.areItemStacksEqual(u.stack, u.snapshot)
            && p.capabilities.isCreativeMode == u.creative;
    }

    private void stop(EntityPlayer p, int cooldown) {
        sessions.remove(p);
        cooldowns.put(p, p.ticksExisted + cooldown);
        p.clearItemInUse();
    }

    public static ItemStack activeStack(EntityPlayer p) {
        return ((industries.angelic.mobrewind.mixins.early.minecraft.AccessorVoidWormItemUse) p)
            .mobrewind$carverUseStack();
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack s, World w, EntityPlayer p, int remaining) {
        sessions.remove(p);
    }

    @Override
    public ItemStack onEaten(ItemStack s, World w, EntityPlayer p) {
        sessions.remove(p);
        return s;
    }

    public static int nearestFace(Vec3 v) {
        return Math.abs(v.yCoord) > Math.max(Math.abs(v.xCoord), Math.abs(v.zCoord)) ? v.yCoord > 0 ? 1 : 0
            : Math.abs(v.xCoord) > Math.abs(v.zCoord) ? v.xCoord > 0 ? 5 : 4 : v.zCoord > 0 ? 3 : 2;
    }
}

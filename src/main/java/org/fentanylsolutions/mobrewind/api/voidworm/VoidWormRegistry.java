package org.fentanylsolutions.mobrewind.api.voidworm;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.registry.GameRegistry;

/** Exact source categories with public provider/protection extension points, no registry-name substrings. */
public final class VoidWormRegistry {

    private static final List<Predicate<Block>> BREAKABLES = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Entity>> PORTAL_IGNORES = new CopyOnWriteArrayList<>();
    private static final List<Consumer<EntityPlayer>> SHIELD_DISABLERS = new CopyOnWriteArrayList<>();

    /** An exact shield provider may implement the modern accepted-crystal-hit disable operation here. */
    public static void registerShieldDisabler(Consumer<EntityPlayer> action) {
        SHIELD_DISABLERS.add(Objects.requireNonNull(action));
    }

    public static void disableShield(EntityPlayer player) {
        for (Consumer<EntityPlayer> action : SHIELD_DISABLERS) action.accept(player);
    }

    public static void registerBreakable(Predicate<Block> p) {
        BREAKABLES.add(Objects.requireNonNull(p));
    }

    public static void registerPortalIgnore(Predicate<Entity> p) {
        PORTAL_IGNORES.add(Objects.requireNonNull(p));
    }

    public static boolean portalIgnored(Entity e) {
        for (Predicate<Entity> p : PORTAL_IGNORES) if (p.test(e)) return true;
        return false;
    }

    public static boolean breakable(World w, int x, int y, int z) {
        if (!loaded(w, x, y, z)) return false;
        Block b = w.getBlock(x, y, z);
        if (b.isLeaves(w, x, y, z)) return true;
        for (Predicate<Block> p : BREAKABLES) if (p.test(b)) return true;
        return b == GameRegistry.findBlock("etfuturum", "bamboo")
            || b == GameRegistry.findBlock("etfuturum", "chorus_plant")
            || b == GameRegistry.findBlock("etfuturum", "chorus_flower");
    }

    public static boolean loaded(World w, int x, int y, int z) {
        return w != null && y >= 0
            && y < w.getHeight()
            && Math.abs((long) x) <= 29999980
            && Math.abs((long) z) <= 29999980
            && w.blockExists(x, y, z);
    }

    /** Checks all intersected XZ chunks without loading any; callers may deliberately fly above/below build height. */
    public static boolean loadedBounds(World w, AxisAlignedBB box) {
        if (w == null || box == null
            || !Double.isFinite(box.minX + box.maxX + box.minY + box.maxY + box.minZ + box.maxZ)
            || Math.abs(box.minX) > 29999980
            || Math.abs(box.maxX) > 29999980
            || Math.abs(box.minZ) > 29999980
            || Math.abs(box.maxZ) > 29999980) return false;
        int minX = MathHelper.floor_double(box.minX) >> 4, maxX = MathHelper.floor_double(box.maxX) >> 4;
        int minZ = MathHelper.floor_double(box.minZ) >> 4, maxZ = MathHelper.floor_double(box.maxZ) >> 4;
        if (maxX - minX > 8 || maxZ - minZ > 8) return false;
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) if (!w.getChunkProvider()
            .chunkExists(x, z)) return false;
        return true;
    }

    public static boolean permit(VoidWormActionEvent.Kind kind, World w, Entity actor, Entity subject, int x, int y,
        int z, ItemStack s) {
        return w != null && !w.isRemote
            && !MinecraftForge.EVENT_BUS.post(new VoidWormActionEvent(kind, w, actor, subject, x, y, z, s));
    }

    public static boolean permit(VoidWormActionEvent.Kind kind, Entity actor, Entity subject) {
        return actor != null && permit(
            kind,
            actor.worldObj,
            actor,
            subject,
            MathHelper.floor_double(actor.posX),
            MathHelper.floor_double(actor.posY),
            MathHelper.floor_double(actor.posZ),
            null);
    }

    private VoidWormRegistry() {}
}

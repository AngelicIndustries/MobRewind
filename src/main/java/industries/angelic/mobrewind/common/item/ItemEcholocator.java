/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.api.cachalot.CachalotActionEvent;
import industries.angelic.mobrewind.common.entity.EntityCachalotEcho;
import industries.angelic.mobrewind.common.entity.PupfishChunk;

/**
 * Loaded-world cave/portal search, dimension-aware cache, per-player cooldown, accepted-spawn payment. The pupfish
 * locator sends a green echo toward the {@link PupfishChunk}.
 */
public final class ItemEcholocator extends Item {

    /** What it finds: caves, End portals, or the {@link PupfishChunk}. */
    public enum Kind {

        ECHO("echolocator", 100),
        ENDER("endolocator", 25),
        PUPFISH("pupfish_locator", 200);

        final String name;
        final int uses;

        Kind(String name, int uses) {
            this.name = name;
            this.uses = uses;
        }
    }

    private final Kind kind;
    private final boolean ender;
    private boolean using;
    private static final Map<Chunk, PortalCache> PORTALS = new WeakHashMap<>();
    @SideOnly(Side.CLIENT)
    private IIcon inChunk;

    public ItemEcholocator(Kind kind) {
        this.kind = kind;
        this.ender = kind == Kind.ENDER;
        setMaxStackSize(1);
        setMaxDamage(kind.uses);
        setUnlocalizedName(kind.name);
        setTextureName("mobrewind:" + kind.name);
        setCreativeTab(CreativeTabs.tabTools);
    }

    public boolean isEnder() {
        return ender;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister icons) {
        super.registerIcons(icons);
        if (kind == Kind.PUPFISH) inChunk = icons.registerIcon("mobrewind:pupfish_locator_in_chunk");
    }

    /** A pupfish locator held in the chunk it last pointed to shows a pupfish. */
    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconIndex(ItemStack stack) {
        if (kind != Kind.PUPFISH || !stack.hasTagCompound()
            || !stack.getTagCompound()
                .hasKey("PupfishChunkX"))
            return super.getIconIndex(stack);
        net.minecraft.entity.player.EntityPlayer player = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
        NBTTagCompound tag = stack.getTagCompound();
        return player != null && player.dimension == 0
            && MathHelper.floor_double(player.posX) >> 4 == tag.getInteger("PupfishChunkX")
            && MathHelper.floor_double(player.posZ) >> 4 == tag.getInteger("PupfishChunkZ") ? inChunk
                : super.getIconIndex(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return getIconIndex(stack);
    }

    public static boolean cave(World w, int x, int y, int z) {
        return y >= 0 && y < w.getActualHeight()
            && w.blockExists(x, y, z)
            && w.isAirBlock(x, y, z)
            && w.getSavedLightValue(EnumSkyBlock.Sky, x, y, z) == 0
            && w.getSavedLightValue(EnumSkyBlock.Block, x, y, z) < 4;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote || using || stack == null || stack.stackSize <= 0 || player.getHeldItem() != stack)
            return stack;
        String cooldown = kind == Kind.PUPFISH ? "MobRewindPupfishLocatorReady"
            : ender ? "MobRewindEndolocatorReady" : "MobRewindEcholocatorReady";
        long now = world.getTotalWorldTime(), ready = player.getEntityData()
            .getLong(cooldown);
        if (ready > now && ready <= now + 5) return stack;
        player.getEntityData()
            .setLong(cooldown, now + 5);
        int slot = player.inventory.currentItem;
        ItemStack snapshot = stack.copy();
        boolean creative = player.capabilities.isCreativeMode;
        using = true;
        try {
            ChunkPosition destination = find(world, player, stack);
            if (destination == null) return stack;
            if (MinecraftForge.EVENT_BUS.post(
                new CachalotActionEvent(
                    CachalotActionEvent.Kind.LOCATE,
                    player,
                    null,
                    stack,
                    destination.chunkPosX,
                    destination.chunkPosY,
                    destination.chunkPosZ))
                || !fresh(player, world, slot, stack, snapshot, creative)) return stack;
            if (kind == Kind.ECHO && !cave(world, destination.chunkPosX, destination.chunkPosY, destination.chunkPosZ))
                return stack;
            EntityCachalotEcho echo = new EntityCachalotEcho(world, player, true, kind == Kind.PUPFISH);
            echo.setThrowableHeading(
                destination.chunkPosX + .5 - echo.posX,
                destination.chunkPosY + .5 - echo.posY,
                destination.chunkPosZ + .5 - echo.posZ,
                .4F,
                .3F);
            if (!world.spawnEntityInWorld(echo)) {
                echo.setDead();
                return stack;
            }
            // Join listeners may change the hand. Revoke the unpaid echo rather than charging a replacement stack.
            if (!fresh(player, world, slot, stack, snapshot, creative) || kind == Kind.ECHO
                && !cave(world, destination.chunkPosX, destination.chunkPosY, destination.chunkPosZ)) {
                echo.setDead();
                return player.getHeldItem();
            }
            if (kind == Kind.PUPFISH) {
                NBTTagCompound tag = stack.hasTagCompound() ? (NBTTagCompound) stack.getTagCompound()
                    .copy() : new NBTTagCompound();
                tag.setInteger("PupfishChunkX", destination.chunkPosX >> 4);
                tag.setInteger("PupfishChunkZ", destination.chunkPosZ >> 4);
                stack.setTagCompound(tag);
            } else if (!ender) {
                NBTTagCompound tag = stack.hasTagCompound() ? (NBTTagCompound) stack.getTagCompound()
                    .copy() : new NBTTagCompound();
                tag.setBoolean("ValidCavePos", true);
                tag.setInteger("CaveX", destination.chunkPosX);
                tag.setInteger("CaveY", destination.chunkPosY);
                tag.setInteger("CaveZ", destination.chunkPosZ);
                tag.setInteger("CaveDimension", world.provider.dimensionId);
                stack.setTagCompound(tag);
            }
            if (!creative) stack.damageItem(1, player);
            world.playSoundAtEntity(player, "mobrewind:cachalot_whale_click", 1, 1);
            return stack;
        } finally {
            using = false;
        }
    }

    private static boolean fresh(EntityPlayer p, World w, int slot, ItemStack held, ItemStack copy, boolean creative) {
        return p.isEntityAlive() && p.worldObj == w
            && p.inventory.currentItem == slot
            && p.getHeldItem() == held
            && ItemStack.areItemStacksEqual(held, copy)
            && p.capabilities.isCreativeMode == creative;
    }

    public ChunkPosition find(World world, EntityPlayer player, ItemStack stack) {
        int x = MathHelper.floor_double(player.posX), y = MathHelper.floor_double(player.posY),
            z = MathHelper.floor_double(player.posZ);
        if (kind == Kind.PUPFISH) {
            // Alex's Mobs points at the chunk's middle at the holder's height, and falls silent inside it.
            ChunkCoordIntPair chunk = PupfishChunk.of(world);
            if (chunk == null || x >> 4 == chunk.chunkXPos && z >> 4 == chunk.chunkZPos) return null;
            return new ChunkPosition((chunk.chunkXPos << 4) + 8, y, (chunk.chunkZPos << 4) + 8);
        }
        if (ender) {
            ChunkPosition portal = nearestPortal(world, x, y, z, 128);
            return portal != null ? portal
                : world.provider.dimensionId == 0 ? world.findClosestStructure("Stronghold", x, y, z) : null;
        }
        if (stack.hasTagCompound()) {
            NBTTagCompound n = stack.getTagCompound();
            int cx = n.getInteger("CaveX"), cy = n.getInteger("CaveY"), cz = n.getInteger("CaveZ");
            if (n.getBoolean("ValidCavePos") && n.hasKey("CaveDimension")
                && n.getInteger("CaveDimension") == world.provider.dimensionId
                && player.getDistanceSq(cx, cy, cz) <= 1000000
                && cave(world, cx, cy, cz)) return new ChunkPosition(cx, cy, cz);
        }
        for (int i = 0; i < 256; i++) {
            int cx = x + world.rand.nextInt(128) - 64, cy = y + world.rand.nextInt(128) / 2 - 64,
                cz = z + world.rand.nextInt(128) - 64;
            if (cave(world, cx, cy, cz)) return new ChunkPosition(cx, cy, cz);
        }
        return null;
    }

    /** 1.7 has no POI manager. Scan native section ID arrays once per loaded chunk/10s, never generate chunks. */
    public static ChunkPosition nearestPortal(World world, int x, int y, int z, int range) {
        ChunkPosition best = null;
        double distance = Double.MAX_VALUE;
        long now = world.getTotalWorldTime();
        int blockId = net.minecraft.block.Block.getIdFromBlock(Blocks.end_portal_frame);
        for (int cx = (x - range) >> 4; cx <= (x + range) >> 4; cx++)
            for (int cz = (z - range) >> 4; cz <= (z + range) >> 4; cz++) {
                if (!world.getChunkProvider()
                    .chunkExists(cx, cz)) continue;
                Chunk chunk = world.getChunkFromChunkCoords(cx, cz);
                PortalCache cache = PORTALS.get(chunk);
                if (cache == null || now - cache.time >= 200 || now < cache.time) {
                    cache = new PortalCache(now);
                    PORTALS.put(chunk, cache);
                    for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) if (section != null) {
                        byte[] ids = section.getBlockLSBArray();
                        for (int index = 0; index < ids.length; index++) if ((ids[index] & 255) == (blockId & 255)) {
                            int lx = index & 15, ly = (index >> 8) & 15, lz = (index >> 4) & 15;
                            if (section.getBlockByExtId(lx, ly, lz) == Blocks.end_portal_frame) cache.positions
                                .add(new ChunkPosition((cx << 4) + lx, section.getYLocation() + ly, (cz << 4) + lz));
                        }
                    }
                }
                for (ChunkPosition p : cache.positions) {
                    double dx = p.chunkPosX - x, dy = p.chunkPosY - y, dz = p.chunkPosZ - z,
                        d = dx * dx + dy * dy + dz * dz;
                    if (Math.abs(dx) <= range && Math.abs(dz) <= range
                        && d < distance
                        && world.getBlock(p.chunkPosX, p.chunkPosY, p.chunkPosZ) == Blocks.end_portal_frame) {
                        distance = d;
                        best = p;
                    }
                }
            }
        return best;
    }

    public static void invalidatePortalCache() {
        PORTALS.clear();
    }

    private static final class PortalCache {

        final long time;
        final List<ChunkPosition> positions = new ArrayList<>();

        PortalCache(long time) {
            this.time = time;
        }
    }
}

package industries.angelic.mobrewind.common.entity.ai;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFurnace;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BlockEvent;

import industries.angelic.mobrewind.api.mantisshrimp.MantisShrimpRegistry;
import industries.angelic.mobrewind.api.mantisshrimp.MantisShrimpWorkEvent;
import industries.angelic.mobrewind.common.entity.EntityMantisShrimp;
import industries.angelic.mobrewind.common.item.ModItems;

/** Job transactions never consume the sample. Native container contents are escrowed before breaking. */
public final class MantisShrimpWork {

    private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();
    private static final Map<TileEntity, HeatState> HEAT = new IdentityHashMap<>();

    public static boolean matching(EntityMantisShrimp mob, int x, int y, int z) {
        if (!mob.worldObj.blockExists(x, y, z)) return false;
        ItemStack s = mob.getHeldItem();
        Block b = mob.worldObj.getBlock(x, y, z);
        return s != null && s.stackSize > 0
            && s.getItem() == Item.getItemFromBlock(b)
            && (!s.getHasSubtypes() || s.getItemDamage() == b.damageDropped(mob.worldObj.getBlockMetadata(x, y, z)))
            && b.getBlockHardness(mob.worldObj, x, y, z) >= 0
            && b.canEntityDestroy(mob.worldObj, x, y, z, mob);
    }

    private static boolean allowed(EntityMantisShrimp mob, MantisShrimpWorkEvent.Kind kind, ChunkCoordinates p,
        ItemStack sample) {
        return mob.worldObj instanceof WorldServer && mob.worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing")
            && !MinecraftForge.EVENT_BUS.post(new MantisShrimpWorkEvent(mob, kind, p, sample));
    }

    private static boolean unchanged(EntityMantisShrimp mob, ChunkCoordinates p, Block b, int meta, TileEntity tile,
        ItemStack held) {
        return mob.worldObj.getBlock(p.posX, p.posY, p.posZ) == b
            && mob.worldObj.getBlockMetadata(p.posX, p.posY, p.posZ) == meta
            && mob.worldObj.getTileEntity(p.posX, p.posY, p.posZ) == tile
            && ItemStack.areItemStacksEqual(held, mob.getHeldItem());
    }

    private static boolean inventorySame(IInventory inventory, List<ItemStack> contents) {
        if (inventory == null) return true;
        if (inventory.getSizeInventory() != contents.size()) return false;
        for (int i = 0; i < contents.size(); i++)
            if (!ItemStack.areItemStacksEqual(contents.get(i), inventory.getStackInSlot(i))) return false;
        return true;
    }

    private static boolean miningRange(EntityMantisShrimp mob, ChunkCoordinates p) {
        if (p == null) return false;
        double dx = p.posX - net.minecraft.util.MathHelper.floor_double(mob.posX),
            dz = p.posZ - net.minecraft.util.MathHelper.floor_double(mob.posZ);
        return dx * dx + dz * dz < 2.3 * 2.3 && Math.abs(p.posY - mob.posY - mob.height * .5) <= 2
            && mob.clearBlock(p.posX, p.posY, p.posZ);
    }

    private static boolean cookingRange(EntityMantisShrimp mob, ChunkCoordinates p) {
        return p != null && mob.getDistanceSq(p.posX + .5, p.posY + 1, p.posZ + .5) < 3.9F * 3.9F;
    }

    public static boolean mine(EntityMantisShrimp mob, ChunkCoordinates p) {
        if (Boolean.TRUE.equals(ACTIVE.get()) || !(mob.worldObj instanceof WorldServer)
            || !mob.free()
            || mob.isChild()
            || mob.getCommand() != 3
            || p == null
            || !matching(mob, p.posX, p.posY, p.posZ)
            || !miningRange(mob, p)) return false;
        ACTIVE.set(true);
        try {
            WorldServer w = (WorldServer) mob.worldObj;
            Block b = w.getBlock(p.posX, p.posY, p.posZ);
            int meta = w.getBlockMetadata(p.posX, p.posY, p.posZ);
            TileEntity tile = w.getTileEntity(p.posX, p.posY, p.posZ);
            IInventory inv = tile instanceof IInventory ? (IInventory) tile : null;
            if (tile != null && inv == null) return false; // Non-inventory tiles require their own transactional
                                                           // adapter.
            ItemStack held = mob.getHeldItem()
                .copy();
            List<ItemStack> contents = new ArrayList<>();
            if (inv != null) for (int i = 0; i < inv.getSizeInventory(); i++) contents.add(
                inv.getStackInSlot(i) == null ? null
                    : inv.getStackInSlot(i)
                        .copy());
            if (!allowed(mob, MantisShrimpWorkEvent.Kind.MINE, p, held)
                || MinecraftForge.EVENT_BUS.post(
                    new BlockEvent.BreakEvent(p.posX, p.posY, p.posZ, w, b, meta, FakePlayerFactory.getMinecraft(w)))
                || !unchanged(mob, p, b, meta, tile, held)
                || !inventorySame(inv, contents)) return false;
            ArrayList<ItemStack> drops = b.getDrops(w, p.posX, p.posY, p.posZ, meta, 0);
            float chance = ForgeEventFactory.fireBlockHarvesting(
                drops,
                w,
                b,
                p.posX,
                p.posY,
                p.posZ,
                meta,
                0,
                1,
                false,
                FakePlayerFactory.getMinecraft(w));
            if (!unchanged(mob, p, b, meta, tile, held) || !inventorySame(inv, contents)) return false;
            List<ItemStack> payout = new ArrayList<>();
            for (ItemStack s : drops) if (s != null && s.stackSize > 0
                && mob.getRNG()
                    .nextFloat() <= chance)
                payout.add(s.copy());
            for (ItemStack s : contents) if (s != null) payout.add(s.copy());
            List<EntityItem> spawned = new ArrayList<>();
            for (ItemStack s : payout) {
                EntityItem item = new EntityItem(w, p.posX + .5, p.posY + .5, p.posZ + .5, s);
                item.delayBeforeCanPickup = 10;
                if (!w.spawnEntityInWorld(item)) {
                    for (EntityItem old : spawned) old.setDead();
                    return false;
                }
                spawned.add(item);
            }
            if (!unchanged(mob, p, b, meta, tile, held) || !inventorySame(inv, contents)
                || !mob.free()
                || !miningRange(mob, p)
                || mob.getCommand() != 3
                || !w.getGameRules()
                    .getGameRuleBooleanValue("mobGriefing")) {
                for (EntityItem old : spawned) old.setDead();
                return false;
            }
            if (inv != null) for (int i = 0; i < contents.size(); i++) inv.setInventorySlotContents(i, null);
            if (!w.setBlockToAir(p.posX, p.posY, p.posZ)) {
                for (EntityItem old : spawned) old.setDead();
                if (w.getTileEntity(p.posX, p.posY, p.posZ) == tile && inv != null)
                    for (int i = 0; i < contents.size(); i++) inv.setInventorySlotContents(i, contents.get(i));
                return false;
            }
            w.playAuxSFX(2001, p.posX, p.posY, p.posZ, Block.getIdFromBlock(b) + (meta << 12));
            mob.trace("MINE");
            return true;
        } finally {
            ACTIVE.remove();
        }
    }

    public static boolean furnace(World w, ChunkCoordinates p) {
        Block b = w.getBlock(p.posX, p.posY, p.posZ);
        return b == Blocks.furnace || b == Blocks.lit_furnace
            || cpw.mods.fml.common.Loader.isModLoaded("etfuturum")
                && (b instanceof ganymedes01.etfuturum.blocks.BlockSmoker
                    || b instanceof ganymedes01.etfuturum.blocks.BlockBlastFurnace)
            || MantisShrimpRegistry.campfire(b);
    }

    private static boolean lit(Block b) {
        return b == Blocks.lit_furnace || cpw.mods.fml.common.Loader.isModLoaded("etfuturum")
            && (b == ganymedes01.etfuturum.ModBlocks.LIT_SMOKER.get()
                || b == ganymedes01.etfuturum.ModBlocks.LIT_BLAST_FURNACE.get());
    }

    private static boolean burning(TileEntity tile) {
        return tile instanceof TileEntityFurnace && ((TileEntityFurnace) tile).furnaceBurnTime > 0
            || cpw.mods.fml.common.Loader.isModLoaded("etfuturum")
                && (tile instanceof ganymedes01.etfuturum.tileentities.TileEntitySmoker
                    && ((ganymedes01.etfuturum.tileentities.TileEntitySmoker) tile).furnaceBurnTime > 0
                    || tile instanceof ganymedes01.etfuturum.tileentities.TileEntityBlastFurnace
                        && ((ganymedes01.etfuturum.tileentities.TileEntityBlastFurnace) tile).furnaceBurnTime > 0);
    }

    private static void light(World w, ChunkCoordinates p, boolean value) {
        Block b = w.getBlock(p.posX, p.posY, p.posZ);
        if (b == Blocks.furnace || b == Blocks.lit_furnace) {
            BlockFurnace.updateFurnaceBlockState(value, w, p.posX, p.posY, p.posZ);
            return;
        }
        if (!cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) return;
        if (b instanceof ganymedes01.etfuturum.blocks.BlockSmoker)
            ganymedes01.etfuturum.blocks.BlockSmoker.updateFurnaceBlockState(value, w, p.posX, p.posY, p.posZ);
        else if (b instanceof ganymedes01.etfuturum.blocks.BlockBlastFurnace)
            ganymedes01.etfuturum.blocks.BlockBlastFurnace.updateFurnaceBlockState(value, w, p.posX, p.posY, p.posZ);
    }

    private static final class HeatState {

        private final World world;
        private final ChunkCoordinates position;
        private final TileEntity tile;
        private final Block litBlock;
        private final boolean changed;
        private int users;
        private boolean retired;

        private HeatState(World world, ChunkCoordinates p, TileEntity tile, boolean changed) {
            this.world = world;
            position = new ChunkCoordinates(p);
            this.tile = tile;
            this.changed = changed;
            litBlock = world.getBlock(p.posX, p.posY, p.posZ);
        }

        private boolean valid() {
            return !retired && world.blockExists(position.posX, position.posY, position.posZ)
                && world.getTileEntity(position.posX, position.posY, position.posZ) == tile
                && world.getBlock(position.posX, position.posY, position.posZ) == litBlock;
        }
    }

    public static final class Heat implements AutoCloseable {

        private final HeatState state;
        private boolean closed;

        private Heat(World world, ChunkCoordinates p, TileEntity tile, boolean changed) {
            HeatState existing = tile == null ? null : HEAT.get(tile);
            if (existing == null || !existing.valid()) {
                existing = new HeatState(world, p, tile, changed);
                if (tile != null) HEAT.put(tile, existing);
            }
            state = existing;
            state.users++;
        }

        public boolean valid() {
            return !closed && state.valid();
        }

        @Override
        public void close() {
            if (closed) return;
            closed = true;
            if (--state.users == 0) {
                HEAT.remove(state.tile, state);
                if (state.valid() && state.changed && !burning(state.tile)) light(state.world, state.position, false);
            }
        }
    }

    public static Heat heat(EntityMantisShrimp mob, ChunkCoordinates p) {
        if (Boolean.TRUE.equals(ACTIVE.get()) || !(mob.worldObj instanceof WorldServer)
            || !cookingRange(mob, p)
            || !furnace(mob.worldObj, p)) return null;
        ACTIVE.set(true);
        try {
            WorldServer w = (WorldServer) mob.worldObj;
            Block b = w.getBlock(p.posX, p.posY, p.posZ);
            int meta = w.getBlockMetadata(p.posX, p.posY, p.posZ);
            TileEntity tile = w.getTileEntity(p.posX, p.posY, p.posZ);
            ItemStack sample = mob.getHeldItem() == null ? null
                : mob.getHeldItem()
                    .copy();
            boolean campfire = MantisShrimpRegistry.campfire(b);
            if (tile == null && !campfire || !allowed(mob, MantisShrimpWorkEvent.Kind.HEAT, p, sample)
                || MinecraftForge.EVENT_BUS.post(
                    new BlockEvent.BreakEvent(p.posX, p.posY, p.posZ, w, b, meta, FakePlayerFactory.getMinecraft(w)))
                || !unchanged(mob, p, b, meta, tile, sample)
                || !cookingRange(mob, p)) return null;
            boolean changed = !campfire && !lit(b);
            if (changed) light(w, p, true);
            if (w.getTileEntity(p.posX, p.posY, p.posZ) != tile
                || !campfire && !lit(w.getBlock(p.posX, p.posY, p.posZ))) return null;
            Heat heat = new Heat(w, p, tile, changed);
            mob.setCookingHeat(heat);
            return heat;
        } finally {
            ACTIVE.remove();
        }
    }

    /** Release owned visual heat while the chunk is still available, without retaining unloaded worlds. */
    public static void unload(World world, Integer chunkX, Integer chunkZ) {
        for (HeatState state : new ArrayList<>(HEAT.values())) if (state.world == world
            && (chunkX == null || state.position.posX >> 4 == chunkX && state.position.posZ >> 4 == chunkZ)) {
                if (state.valid() && state.changed && !burning(state.tile)) light(state.world, state.position, false);
                state.retired = true;
                HEAT.remove(state.tile, state);
            }
    }

    public static boolean cook(EntityMantisShrimp mob, ChunkCoordinates p, Heat heat) {
        if (Boolean.TRUE.equals(ACTIVE.get()) || !mob.availableForCooking()
            || !cookingRange(mob, p)
            || heat == null
            || !heat.valid()
            || !MantisShrimpRegistry.rice(mob.getHeldItem())) return false;
        ACTIVE.set(true);
        try {
            ItemStack held = mob.getHeldItem()
                .copy();
            if (!allowed(mob, MantisShrimpWorkEvent.Kind.COOK, p, held) || !heat.valid()
                || !mob.availableForCooking()
                || !cookingRange(mob, p)
                || !ItemStack.areItemStacksEqual(held, mob.getHeldItem())) return false;
            mob.setCurrentItemOrArmor(0, new ItemStack(ModItems.SHRIMP_FRIED_RICE, held.stackSize));
            mob.trace("COOK");
            return true;
        } finally {
            ACTIVE.remove();
        }
    }

    private MantisShrimpWork() {}
}

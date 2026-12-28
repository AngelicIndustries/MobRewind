/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.BlockEvent;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.cachalot.CachalotActionEvent;
import industries.angelic.mobrewind.api.cachalot.CachalotActionEvent.Kind;
import industries.angelic.mobrewind.api.cachalot.CachalotRegistry;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.item.ItemEcholocator;
import industries.angelic.mobrewind.config.MobConfig;

/** Persistent storm schedule, one END-phase tick, loaded full-size spawn checks and accepted-join bookkeeping. */
public final class BeachedCachalotSpawner {

    private static boolean registered;

    public static void register() {
        if (registered) return;
        registered = true;
        BeachedCachalotSpawner handler = new BeachedCachalotSpawner();
        FMLCommonHandler.instance()
            .bus()
            .register(handler);
        MinecraftForge.EVENT_BUS.register(handler);
    }

    @SubscribeEvent
    public void changed(BlockEvent e) {
        if (!e.world.isRemote) ItemEcholocator.invalidatePortalCache();
    }

    @SubscribeEvent
    public void unload(net.minecraftforge.event.world.WorldEvent.Unload e) {
        if (!e.world.isRemote) ItemEcholocator.invalidatePortalCache();
    }

    @SubscribeEvent
    public void tick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote
            || !(event.world instanceof WorldServer)
            || event.world.provider.dimensionId != 0
            || !MobConfig.beachedCachalotWhales
            || !MobConfig.enableCachalotWhaleSpawning) return;
        tickWorld((WorldServer) event.world);
    }

    public static Data data(World world) {
        String name = "mobrewind_cachalot_beach_" + world.provider.dimensionId;
        Data d = (Data) world.loadItemData(Data.class, name);
        if (d == null) {
            d = new Data(name);
            world.setItemData(name, d);
        }
        return d;
    }

    public static void tickWorld(WorldServer world) {
        Data d = data(world);
        if (d.acting) return;
        if (!d.initialized) {
            d.initialized = true;
            d.delay = MobConfig.beachedCachalotWhaleSpawnDelay;
            d.chance = 25;
        }
        d.timer = Math.max(-1200, d.timer - 1);
        d.markDirty();
        if (d.timer > 0 || !world.isThundering()) return;
        d.timer = 1200;
        d.delay = Math.max(0, d.delay - 1200);
        if (d.delay > 0) return;
        d.delay = MobConfig.beachedCachalotWhaleSpawnDelay;
        if (!world.getGameRules()
            .getGameRuleBooleanValue("doMobSpawning") || world.playerEntities.isEmpty()) return;
        int chance = d.chance;
        d.chance = MathHelper.clamp_int(d.chance + MobConfig.beachedCachalotWhaleSpawnChance, 5, 100);
        if (world.rand.nextInt(100) > chance || world.rand.nextInt(5) != 0) return;
        EntityPlayer player = (EntityPlayer) world.playerEntities.get(world.rand.nextInt(world.playerEntities.size()));
        if (!player.isEntityAlive()) return;
        for (int i = 0; i < 10; i++) {
            int x = MathHelper.floor_double(player.posX) + world.rand.nextInt(168) - 84,
                z = MathHelper.floor_double(player.posZ) + world.rand.nextInt(168) - 84;
            if (!world.getChunkProvider()
                .chunkExists(x >> 4, z >> 4)) continue;
            int y = world.getHeightValue(x, z);
            if (player.getDistanceSq(x, y, z) <= 225 || !CachalotRegistry.beach(SpawnTerrain.biome(world, x, y, z)))
                continue;
            if (attempt(world, player, x, y, z, d)) break;
        }
    }

    public static boolean attempt(WorldServer world, EntityPlayer player, int x, int y, int z, Data d) {
        if (!SpawnRules.permitsPlacement(EntityCachalotWhale.class, y + 2)) return false;
        if (d.acting || player == null || !player.isEntityAlive() || player.worldObj != world || !clear(world, x, y, z))
            return false;
        d.acting = true;
        try {
            EntityCachalotWhale whale = new EntityCachalotWhale(world);
            whale.setLocationAndAngles(x + .5, y + 2.5, z + .5, world.rand.nextFloat() * 360 - 180, 0);
            whale.onSpawnWithEgg(null);
            whale.setBeached(true);
            whale.setDespawnBeach(true);
            whale.setHomeArea(x, y + 2, z, 16);
            if (MinecraftForge.EVENT_BUS.post(new CachalotActionEvent(Kind.BEACH_SPAWN, whale, player, null, x, y, z))
                || !player.isEntityAlive()
                || player.worldObj != world
                || !clear(world, x, y, z)
                || !world.getGameRules()
                    .getGameRuleBooleanValue("doMobSpawning"))
                return false;
            if (!world.spawnEntityInWorld(whale)) {
                whale.setDead();
                return false;
            }
            d.lastWhale = whale.getUniqueID()
                .toString();
            d.chance = MobConfig.beachedCachalotWhaleSpawnChance;
            d.markDirty();
            return true;
        } finally {
            d.acting = false;
        }
    }

    private static boolean clear(World world, int x, int y, int z) {
        if (y < 1 || y + 7 >= world.getActualHeight()
            || !world.checkChunksExist(x - 5, y - 1, z - 5, x + 5, y + 7, z + 5)
            || !world.getBlock(x, y - 1, z)
                .isSideSolid(world, x, y - 1, z, ForgeDirection.UP))
            return false;
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - 4, y + .01, z - 4, x + 5, y + 6.5, z + 5);
        return world.func_147461_a(box)
            .isEmpty() && !world.isAnyLiquid(box)
            && world.checkNoEntityCollision(box);
    }

    public static final class Data extends WorldSavedData {

        public int timer = 1200, delay, chance;
        public String lastWhale = "";
        public boolean initialized;
        private boolean acting;

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            timer = MathHelper.clamp_int(n.getInteger("Timer"), -1200, 1200);
            delay = Math.max(0, n.getInteger("Delay"));
            chance = MathHelper.clamp_int(n.getInteger("Chance"), 0, 100);
            lastWhale = n.getString("LastWhale");
            initialized = n.getBoolean("Initialized");
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            n.setInteger("Timer", timer);
            n.setInteger("Delay", delay);
            n.setInteger("Chance", chance);
            n.setString("LastWhale", lastWhale);
            n.setBoolean("Initialized", initialized);
        }
    }

    private BeachedCachalotSpawner() {}
}

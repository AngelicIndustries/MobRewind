package org.fentanylsolutions.mobrewind.common.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.item.ItemBloodSprayer;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Debug-only integration trace for the complete Crimson Mosquito feeding and conversion loops. */
public final class CrimsonMosquitoQaCommand extends CommandBase {

    private static final String PREFIX = "[MosquitoQA] ";

    private enum Stage {
        IDLE,
        DRAIN_AND_SPIT,
        CONVERSION,
        COMPLETE
    }

    private Stage stage = Stage.IDLE;
    private WorldServer overworld;
    private WorldServer nether;
    private ForgeChunkManager.Ticket overworldTicket;
    private ForgeChunkManager.Ticket netherTicket;
    private final Set<ChunkCoordIntPair> overworldForcedChunks = new HashSet<>();
    private final Set<ChunkCoordIntPair> netherForcedChunks = new HashSet<>();
    private int originX;
    private int originY;
    private int originZ;
    private int stageTicks;
    private int passed;
    private int failed;
    private EntityCrimsonMosquito mosquito;
    private EntityPig victim;
    private EntityFly fly;
    private EntityCrimsonMosquito converted;
    private final Set<Integer> projectileIds = new HashSet<>();
    private int mountTick = -1;
    private int fullTick = -1;
    private int detachTick = -1;
    private int firstShotTick = -1;
    private final java.util.List<Integer> biteTimes = new java.util.ArrayList<>();
    private final java.util.List<Integer> shotTimes = new java.util.ArrayList<>();
    private int conversionTick = -1;
    private boolean sawInitialConversionScale;
    private boolean oldMobSpawning;

    @Override
    public String getCommandName() {
        return "mobrewind_mosquitoqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_mosquitoqa <start|status|cleanup>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        ForgeChunkManager.setForcedChunkLoadingCallback(getModInstance(), new ForgeChunkManager.LoadingCallback() {

            @Override
            public void ticketsLoaded(List<ForgeChunkManager.Ticket> tickets, World world) {
                for (ForgeChunkManager.Ticket ticket : tickets) ForgeChunkManager.releaseTicket(ticket);
            }
        });
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) {
        String action = arguments.length == 0 ? "status" : arguments[0];
        if ("start".equalsIgnoreCase(action)) start(sender);
        else if ("status".equalsIgnoreCase(action)) sender.addChatMessage(
            new ChatComponentText(
                PREFIX + "stage=" + stage + " ticks=" + stageTicks + " passed=" + passed + " failed=" + failed));
        else if ("cleanup".equalsIgnoreCase(action)) {
            cleanup();
            sender.addChatMessage(new ChatComponentText(PREFIX + "test entities cleaned"));
        } else throw new net.minecraft.command.WrongUsageException(getCommandUsage(sender));
    }

    private void start(ICommandSender sender) {
        if (stage != Stage.IDLE && stage != Stage.COMPLETE) {
            sender.addChatMessage(new ChatComponentText(PREFIX + "already running: " + stage));
            return;
        }
        MinecraftServer server = MinecraftServer.getServer();
        overworld = server.worldServerForDimension(0);
        nether = server.worldServerForDimension(-1);
        ChunkCoordinates spawn = overworld.getSpawnPoint();
        originX = spawn.posX + 320;
        originY = 180;
        originZ = spawn.posZ + 320;
        oldMobSpawning = overworld.getGameRules()
            .getGameRuleBooleanValue("doMobSpawning");
        overworld.getGameRules()
            .setOrCreateGameRule("doMobSpawning", "false");
        passed = failed = 0;
        requestChunkTickets();
        forceChunksAround(overworldTicket, overworldForcedChunks, originX >> 4, originZ >> 4);
        forceChunksAround(netherTicket, netherForcedChunks, originX >> 4, originZ >> 4);
        for (WorldServer world : new WorldServer[] { overworld, nether }) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                world.theChunkProviderServer.loadChunk((originX >> 4) + dx, (originZ >> 4) + dz);
            preparePlatform(world);
        }
        cleanupEntities();
        runImmediateChecks();
        beginDrainAndSpit();
        sender.addChatMessage(new ChatComponentText(PREFIX + "started; watch the server log for assertions"));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (stage == Stage.IDLE || stage == Stage.COMPLETE) return;
        if (event.phase == TickEvent.Phase.START) {
            for (WorldServer world : MinecraftServer.getServer().worldServers)
                if (world != null) world.resetUpdateEntityTick();
            WorldServer activeWorld = stage == Stage.CONVERSION ? nether : overworld;
            if (activeWorld != null) {
                int centerBlockX = stage == Stage.CONVERSION && fly != null
                    ? net.minecraft.util.MathHelper.floor_double(fly.posX)
                    : originX;
                int centerBlockZ = stage == Stage.CONVERSION && fly != null
                    ? net.minecraft.util.MathHelper.floor_double(fly.posZ)
                    : originZ;
                int centerChunkX = centerBlockX >> 4;
                int centerChunkZ = centerBlockZ >> 4;
                ForgeChunkManager.Ticket ticket = stage == Stage.CONVERSION ? netherTicket : overworldTicket;
                Set<ChunkCoordIntPair> chunks = stage == Stage.CONVERSION ? netherForcedChunks : overworldForcedChunks;
                forceChunksAround(ticket, chunks, centerChunkX, centerChunkZ);
                for (int chunkX = centerChunkX - 1; chunkX <= centerChunkX + 1; ++chunkX)
                    for (int chunkZ = centerChunkZ - 1; chunkZ <= centerChunkZ + 1; ++chunkZ)
                        activeWorld.theChunkProviderServer.loadChunk(chunkX, chunkZ);
            }
            return;
        }
        try {
            ++stageTicks;
            if (stage == Stage.DRAIN_AND_SPIT) tickDrainAndSpit();
            else if (stage == Stage.CONVERSION) tickConversion();
        } catch (Throwable throwable) {
            fail("harness_exception", throwable.toString());
            MobRewind.LOG.error(PREFIX + "Unhandled QA exception", throwable);
            finish();
        }
    }

    private void runImmediateChecks() {
        CrimsonMosquitoRegressionChecks.run(overworld, nether, originX, originY, originZ, this::check);
        EntityCrimsonMosquito probe = new EntityCrimsonMosquito(overworld);
        check(
            "attributes",
            close(probe.getMaxHealth(), 10) && close(attribute(probe, SharedMonsterAttributes.followRange), 32)
                && close(attribute(probe, SharedMonsterAttributes.attackDamage), 5)
                && close(attribute(probe, SharedMonsterAttributes.movementSpeed), 0.25D),
            "health=10 follow=32 attack=5 speed=.25");
        check(
            "dimensions_and_classification",
            close(probe.width, 1.25F) && close(probe.height, 1.15F)
                && probe.getCreatureAttribute() == net.minecraft.entity.EnumCreatureAttribute.ARTHROPOD,
            "grounded=1.25x1.15 arthropod");

        probe.setFlying(true);
        probe.setBloodLevel(3);
        probe.setFromFly(true);
        probe.setMosquitoScale(0.65F);
        NBTTagCompound saved = new NBTTagCompound();
        probe.writeToNBT(saved);
        EntityCrimsonMosquito loaded = new EntityCrimsonMosquito(overworld);
        loaded.readFromNBT(saved);
        check(
            "state_nbt",
            loaded.isFlying() && loaded.getBloodLevel() == 3
                && loaded.isFromFly()
                && close(loaded.getMosquitoScale(), 0.65F),
            "flight/blood/fromFly/scale survive reload");

        ItemStack sprayer = new ItemStack(ModItems.BLOOD_SPRAYER);
        sprayer.setItemDamage(ItemBloodSprayer.DURABILITY - 1);
        check("sprayer_empty_boundary", !ItemBloodSprayer.isUsable(sprayer), "damage=99 is reload state");
        sprayer.setItemDamage(ItemBloodSprayer.DURABILITY - 2);
        check("sprayer_last_shot_boundary", ItemBloodSprayer.isUsable(sprayer), "damage=98 fires once");
    }

    private void beginDrainAndSpit() {
        stage = Stage.DRAIN_AND_SPIT;
        stageTicks = 0;
        projectileIds.clear();
        mountTick = fullTick = detachTick = firstShotTick = -1;
        biteTimes.clear();
        shotTimes.clear();
        victim = new EntityPig(overworld) {

            @Override
            public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
                if (source.getEntity() == mosquito && mosquito.ridingEntity == this)
                    biteTimes.add(mosquito.getDrinkTimeForQa());
                return super.attackEntityFrom(source, amount);
            }
        };
        victim.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(100);
        victim.setHealth(100);
        victim.setLocationAndAngles(originX + 2, originY + 1, originZ, 0, 0);
        victim.func_110163_bv();
        victim.forceSpawn = true;
        boolean victimSpawned = overworld.spawnEntityInWorld(victim);
        mosquito = new EntityCrimsonMosquito(overworld);
        mosquito.setCustomNameTag("MosquitoTraceQaDrain");
        mosquito.setLocationAndAngles(originX, originY + 1, originZ, 0, 0);
        mosquito.func_110163_bv();
        mosquito.setAttackTarget(victim);
        mosquito.forceSpawn = true;
        boolean mosquitoSpawned = overworld.spawnEntityInWorld(mosquito);
        log(
            "STAGE DRAIN_AND_SPIT mosquito=%d spawned=%s victim=%d spawned=%s",
            mosquito.getEntityId(),
            mosquitoSpawned,
            victim.getEntityId(),
            victimSpawned);
    }

    private void tickDrainAndSpit() {
        collectProjectiles();
        if (mosquito.getShotsFiredForQa() > shotTimes.size()) shotTimes.add(stageTicks);
        if (mountTick < 0 && mosquito.ridingEntity == victim) mountTick = stageTicks;
        if (fullTick < 0 && mosquito.getBloodLevel() == EntityCrimsonMosquito.FULL_BLOOD_LEVEL) fullTick = stageTicks;
        if (fullTick >= 0 && detachTick < 0 && mosquito.ridingEntity == null) detachTick = stageTicks;
        if (firstShotTick < 0 && mosquito.getShotsFiredForQa() > 0) firstShotTick = stageTicks;

        if (mosquito.getShotsFiredForQa() >= EntityCrimsonMosquito.FULL_BLOOD_LEVEL && mosquito.getBloodLevel() == 0) {
            check("mounted", mountTick > 0 && mountTick <= 100, "mountTick=" + mountTick);
            check(
                "four_bites_at_20_tick_intervals",
                biteTimes.equals(java.util.Arrays.asList(20, 40, 60, 80)),
                "drinkTimes=" + biteTimes + " mountTick=" + mountTick + " fullTick=" + fullTick);
            boolean cadence = shotTimes.size() == 4;
            for (int i = 1; i < shotTimes.size(); i++) cadence &= shotTimes.get(i) - shotTimes.get(i - 1) >= 40;
            check("modern_retreat_goal_cadence", cadence, "shotTicks=" + shotTimes);
            check("full_detach", detachTick == fullTick, "fullTick=" + fullTick + " detachTick=" + detachTick);
            check(
                "retreat_then_shoot",
                firstShotTick > detachTick && firstShotTick - detachTick <= 120,
                "detachTick=" + detachTick + " firstShotTick=" + firstShotTick);
            check(
                "four_projectiles",
                mosquito.getShotsFiredForQa() >= 4,
                "spawned=" + mosquito.getShotsFiredForQa() + " sampled=" + projectileIds.size());
            beginConversion();
        } else if (stageTicks > 700 || mosquito.isDead || victim.isDead) {
            fail(
                "drain_and_spit_timeout",
                "ticks=" + stageTicks
                    + " mosquitoDead="
                    + mosquito.isDead
                    + " victimDead="
                    + victim.isDead
                    + " mount="
                    + mountTick
                    + " full="
                    + fullTick
                    + " detach="
                    + detachTick
                    + " shots="
                    + projectileIds.size()
                    + " spawned="
                    + mosquito.getShotsFiredForQa()
                    + " blood="
                    + mosquito.getBloodLevel());
            beginConversion();
        }
    }

    private void collectProjectiles() {
        @SuppressWarnings("unchecked")
        List<EntityMosquitoSpit> spits = overworld.getEntitiesWithinAABB(
            EntityMosquitoSpit.class,
            AxisAlignedBB
                .getBoundingBox(originX - 32, originY - 8, originZ - 32, originX + 32, originY + 32, originZ + 32));
        for (EntityMosquitoSpit spit : spits) projectileIds.add(spit.getEntityId());
    }

    private void beginConversion() {
        cleanupEntities(overworld);
        mosquito = null;
        victim = null;
        stage = Stage.CONVERSION;
        stageTicks = 0;
        conversionTick = -1;
        sawInitialConversionScale = false;
        converted = null;
        fly = new EntityFly(nether);
        fly.setCustomNameTag("MosquitoTraceFlyQa");
        fly.setNoDespawn(true);
        fly.forceSpawn = true;
        fly.setLocationAndAngles(originX, originY + 1, originZ, 0, 0);
        boolean spawned = nether.spawnEntityInWorld(fly);
        log("STAGE CONVERSION fly=%d spawned=%s", fly.getEntityId(), spawned);
    }

    private void tickConversion() {
        if (converted == null) converted = findConvertedMosquito();
        if (converted != null && conversionTick < 0) {
            conversionTick = stageTicks;
            sawInitialConversionScale = converted.isFromFly() && converted.getMosquitoScale() <= 0.25F;
        }
        if (converted != null && converted.getMosquitoScale() >= 1) {
            check(
                "fly_conversion_timing",
                conversionTick >= 300 && conversionTick <= 303,
                "conversionTick=" + conversionTick);
            check("from_fly_state", converted.isFromFly(), "fromFly=" + converted.isFromFly());
            check("from_fly_initial_scale", sawInitialConversionScale, "initial scale was <=.25");
            check(
                "from_fly_growth",
                stageTicks - conversionTick >= 14 && stageTicks - conversionTick <= 18,
                "growthTicks=" + (stageTicks - conversionTick) + " scale=" + converted.getMosquitoScale());
            finish();
        } else if (stageTicks > 340) {
            fail(
                "fly_conversion_timeout",
                "ticks=" + stageTicks
                    + " flyDead="
                    + (fly == null || fly.isDead)
                    + " flyTicks="
                    + (fly == null ? -1 : fly.ticksExisted)
                    + " conversionTime="
                    + (fly == null ? -1 : fly.getConversionTime())
                    + " dimension="
                    + (fly == null || fly.worldObj == null ? Integer.MIN_VALUE : fly.worldObj.provider.dimensionId)
                    + " conversionTick="
                    + conversionTick
                    + " converted="
                    + (converted != null)
                    + " scale="
                    + (converted == null ? -1 : converted.getMosquitoScale()));
            finish();
        }
    }

    private EntityCrimsonMosquito findConvertedMosquito() {
        @SuppressWarnings("unchecked")
        List<EntityCrimsonMosquito> entities = nether.getEntitiesWithinAABB(
            EntityCrimsonMosquito.class,
            AxisAlignedBB
                .getBoundingBox(originX - 64, originY - 32, originZ - 64, originX + 64, originY + 64, originZ + 64));
        for (EntityCrimsonMosquito entity : entities)
            if (entity.hasCustomNameTag() && "MosquitoTraceConverted".equals(entity.getCustomNameTag())) return entity;
        return null;
    }

    private void finish() {
        stage = Stage.COMPLETE;
        overworld.getGameRules()
            .setOrCreateGameRule("doMobSpawning", Boolean.toString(oldMobSpawning));
        log("COMPLETE passed=%d failed=%d", passed, failed);
        cleanupEntities();
        releaseChunkTickets();
    }

    private void cleanup() {
        cleanupEntities();
        if (overworld != null) overworld.getGameRules()
            .setOrCreateGameRule("doMobSpawning", Boolean.toString(oldMobSpawning));
        releaseChunkTickets();
        stage = Stage.IDLE;
    }

    private void cleanupEntities() {
        cleanupEntities(overworld);
        cleanupEntities(nether);
    }

    private void cleanupEntities(WorldServer world) {
        if (world == null) return;
        @SuppressWarnings("unchecked")
        List<Entity> entities = world.getEntitiesWithinAABB(
            Entity.class,
            AxisAlignedBB.getBoundingBox(originX - 80, 0, originZ - 80, originX + 80, 256, originZ + 80));
        for (Entity entity : entities)
            if (entity instanceof EntityCrimsonMosquito || entity instanceof EntityMosquitoSpit
                || entity instanceof EntityFly
                || entity instanceof EntityPig) entity.setDead();
    }

    private void preparePlatform(WorldServer world) {
        for (int x = originX - 12; x <= originX + 12; ++x) {
            for (int z = originZ - 12; z <= originZ + 12; ++z) {
                world.setBlock(x, originY, z, Blocks.stone, 0, 2);
                for (int y = originY + 1; y <= originY + 10; ++y) world.setBlockToAir(x, y, z);
            }
        }
        world.getChunkFromBlockCoords(originX, originZ);
    }

    private void requestChunkTickets() {
        releaseChunkTickets();
        Object mod = getModInstance();
        overworldTicket = ForgeChunkManager.requestTicket(mod, overworld, ForgeChunkManager.Type.NORMAL);
        netherTicket = ForgeChunkManager.requestTicket(mod, nether, ForgeChunkManager.Type.NORMAL);
        check(
            "chunk_tickets",
            overworldTicket != null && netherTicket != null,
            "overworld=" + (overworldTicket != null) + " nether=" + (netherTicket != null));
    }

    private static void forceChunksAround(ForgeChunkManager.Ticket ticket, Set<ChunkCoordIntPair> forced, int centerX,
        int centerZ) {
        if (ticket == null) return;
        Set<ChunkCoordIntPair> next = new HashSet<>();
        for (int x = centerX - 1; x <= centerX + 1; ++x) {
            for (int z = centerZ - 1; z <= centerZ + 1; ++z) {
                ChunkCoordIntPair chunk = new ChunkCoordIntPair(x, z);
                next.add(chunk);
                if (!forced.contains(chunk)) ForgeChunkManager.forceChunk(ticket, chunk);
            }
        }
        for (ChunkCoordIntPair chunk : forced) if (!next.contains(chunk)) ForgeChunkManager.unforceChunk(ticket, chunk);
        forced.clear();
        forced.addAll(next);
    }

    private void releaseChunkTickets() {
        if (overworldTicket != null) ForgeChunkManager.releaseTicket(overworldTicket);
        if (netherTicket != null) ForgeChunkManager.releaseTicket(netherTicket);
        overworldTicket = null;
        netherTicket = null;
        overworldForcedChunks.clear();
        netherForcedChunks.clear();
    }

    private static Object getModInstance() {
        return Loader.instance()
            .getIndexedModList()
            .get(MobRewind.MODID)
            .getMod();
    }

    private void check(String name, boolean condition, String details) {
        if (condition) {
            ++passed;
            log("PASS %s %s", name, details);
        } else fail(name, details);
    }

    private void fail(String name, String details) {
        ++failed;
        log("FAIL %s %s", name, details);
    }

    private static double attribute(EntityCrimsonMosquito entity,
        net.minecraft.entity.ai.attributes.IAttribute attribute) {
        return entity.getEntityAttribute(attribute)
            .getBaseValue();
    }

    private static boolean close(double first, double second) {
        return Math.abs(first - second) < 0.0001D;
    }

    private static void log(String format, Object... arguments) {
        MobRewind.LOG.info(PREFIX + String.format(java.util.Locale.ROOT, format, arguments));
    }

}

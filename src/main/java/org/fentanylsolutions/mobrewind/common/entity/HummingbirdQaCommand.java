package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.EntityInteractEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.hummingbird.HummingbirdFoodRegistry;
import org.fentanylsolutions.mobrewind.api.hummingbird.HummingbirdPollinationRegistry;
import org.fentanylsolutions.mobrewind.api.hummingbird.HummingbirdSpawnHabitatRegistry;
import org.fentanylsolutions.mobrewind.common.block.BlockHummingbirdFeeder;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.block.TileEntityHummingbirdFeeder;
import org.fentanylsolutions.mobrewind.common.item.ItemHummingbirdSpawnEgg;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Debug-only, real-world integration suite for server-observable Hummingbird behavior. */
public final class HummingbirdQaCommand extends CommandBase {

    private final QaChunkLease qaChunks = new QaChunkLease();

    private static final String PREFIX = "[HummingbirdQA] ";
    private static final UUID PLAYER_ID = UUID.fromString("cf5dbfdb-a83e-47d7-a9de-8d927f387842");
    private static final int ARENA_RADIUS = 24;

    private enum Stage {
        IDLE,
        DIRECT_FLIGHT,
        TEMPTATION,
        POLLINATION,
        FEEDER,
        BREEDING,
        COMPLETE
    }

    private Stage stage = Stage.IDLE;
    private WorldServer world;
    private FakePlayer player;
    private int originX;
    private int originY;
    private int originZ;
    private int stageTicks;
    private int passed;
    private int failed;
    private EntityHummingbird bird;
    private EntityHummingbird secondBird;
    private double stageStartDistance;
    private double minimumTargetDistance;
    private double minimumY;
    private double maximumY;
    private boolean collisionSeen;
    private long oldWorldTime;
    private boolean oldMobLoot;
    private boolean oldMobSpawning;

    @Override
    public String getCommandName() {
        return "mobrewind_hummingbirdqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_hummingbirdqa <start|status|cleanup>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) {
        String action = arguments.length == 0 ? "status" : arguments[0];
        if ("start".equalsIgnoreCase(action)) start(sender);
        else if ("cleanup".equalsIgnoreCase(action)) {
            cleanup();
            sender.addChatMessage(new ChatComponentText(PREFIX + "arena and test entities cleaned"));
        } else if ("status".equalsIgnoreCase(action)) sender.addChatMessage(
            new ChatComponentText(PREFIX + "stage=" + stage + " passed=" + passed + " failed=" + failed));
        else throw new net.minecraft.command.WrongUsageException(getCommandUsage(sender));
    }

    private void start(ICommandSender sender) {
        if (stage != Stage.IDLE && stage != Stage.COMPLETE) {
            sender.addChatMessage(new ChatComponentText(PREFIX + "already running: " + stage));
            return;
        }
        world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        ChunkCoordinates spawn = world.getSpawnPoint();
        originX = spawn.posX + 112;
        originZ = spawn.posZ + 112;
        originY = Math.min(220, Math.max(80, world.getHeightValue(originX, originZ) + 8));
        player = FakePlayerFactory.get(world, new GameProfile(PLAYER_ID, "HummingbirdQaPlayer"));
        passed = 0;
        failed = 0;
        oldWorldTime = world.getWorldTime();
        oldMobLoot = world.getGameRules()
            .getGameRuleBooleanValue("doMobLoot");
        oldMobSpawning = world.getGameRules()
            .getGameRuleBooleanValue("doMobSpawning");
        world.getGameRules()
            .setOrCreateGameRule("doMobSpawning", "false");
        cleanupArenaEntities();
        prepareArena();
        log("START arena=(%d,%d,%d)", originX, originY, originZ);
        sender.addChatMessage(new ChatComponentText(PREFIX + "started; watch server log for assertions"));
        runImmediateChecks();
        beginDirectFlight();
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (stage == Stage.IDLE || stage == Stage.COMPLETE) return;
        if (event.phase == TickEvent.Phase.START) {
            for (WorldServer serverWorld : MinecraftServer.getServer().worldServers)
                if (serverWorld != null) serverWorld.resetUpdateEntityTick();
            return;
        }
        try {
            ++stageTicks;
            switch (stage) {
                case DIRECT_FLIGHT:
                    tickDirectFlight();
                    break;
                case TEMPTATION:
                    tickTemptation();
                    break;
                case POLLINATION:
                    tickPollination();
                    break;
                case FEEDER:
                    tickFeeder();
                    break;
                case BREEDING:
                    tickBreeding();
                    break;
                default:
                    break;
            }
        } catch (Throwable throwable) {
            fail("harness_exception", throwable.toString());
            MobRewind.LOG.error(PREFIX + "Unhandled integration-suite exception", throwable);
            finish();
        }
    }

    private void runImmediateChecks() {
        testEntityContract();
        testRegistriesAndSpawn();
        testNbt();
        testFeederBlock();
        testEggSurfaces();
        testBabyGrowth();
    }

    private void testEntityContract() {
        EntityHummingbird entity = new EntityHummingbird(world);
        boolean attributes = close(entity.width, 0.45F) && close(entity.height, 0.45F)
            && close(entity.getEyeHeight(), 0.225F)
            && entity.getMaxHealth() == 4
            && entity.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed)
                .getBaseValue() == 0.45D
            && entity.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.attackDamage)
                .getBaseValue() == 0;
        check("dimensions_and_attributes", attributes, "adult size, eye, health, movement, attack");
        entity.setGrowingAge(-24000);
        check(
            "baby_collision_scale",
            close(entity.width, 0.225F) && close(entity.height, 0.225F) && close(entity.getEyeHeight(), 0.1125F),
            String
                .format(Locale.ROOT, "size=(%.4f,%.4f) eye=%.4f", entity.width, entity.height, entity.getEyeHeight()));
        entity.setGrowingAge(0);
        check("adult_collision_scale_restored", close(entity.width, 0.45F), "width=" + entity.width);
        String[] sounds = entity.getSoundContractForQa();
        check(
            "sound_routing_and_interval",
            entity.getTalkInterval() == 60 && "mobrewind:entity.hummingbird.ambient".equals(sounds[0])
                && "mobrewind:entity.hummingbird.hurt".equals(sounds[1])
                && sounds[1].equals(sounds[2]),
            "ambient/hurt/death IDs and 60-tick interval");
        float health = entity.getHealth();
        entity.applyFallForQa(100);
        check("fall_damage_immunity", entity.getHealth() == health, "health=" + entity.getHealth());
        check("max_spawn_cluster", entity.getMaxSpawnedInChunk() == 7, "max=7");
        check(
            "creature_classification",
            entity.isCreatureType(EnumCreatureType.creature, false)
                && !entity.isCreatureType(EnumCreatureType.ambient, false),
            "creature=true ambient=false");
        ItemStack picked = entity.getPickedResult(null);
        check(
            "middle_click_pick_result",
            picked != null && picked.getItem() == ModItems.HUMMINGBIRD_SPAWN_EGG,
            "returns Hummingbird spawn egg");
        boolean[] variants = new boolean[3];
        for (int i = 0; i < 64; ++i) {
            entity.onSpawnWithEgg(null);
            variants[entity.getVariant()] = true;
        }
        check("three_variant_spawn_range", variants[0] && variants[1] && variants[2], "variants 0-2 observed");
    }

    private void testRegistriesAndSpawn() {
        check(
            "flower_and_sweetener_defaults",
            HummingbirdFoodRegistry.isBreedingFood(new ItemStack(Blocks.red_flower))
                && HummingbirdFoodRegistry.isBreedingFood(new ItemStack(Blocks.double_plant, 1, 0))
                && HummingbirdFoodRegistry.isFeederSweetener(new ItemStack(Items.sugar)),
            "flowers breed; sugar fills feeder");
        int x = originX - 18;
        int y = originY + 1;
        int z = originZ - 18;
        world.setBlock(x, y - 1, z, Blocks.grass);
        world.setBlock(x + 2, y - 1, z, Blocks.log);
        world.setBlock(x + 4, y - 1, z, Blocks.leaves);
        check(
            "spawn_habitat_defaults",
            HummingbirdSpawnHabitatRegistry.isHabitat(world, x, y - 1, z)
                && HummingbirdSpawnHabitatRegistry.isHabitat(world, x + 2, y - 1, z)
                && HummingbirdSpawnHabitatRegistry.isHabitat(world, x + 4, y - 1, z),
            "grass/log/leaves accepted");
        world.setBlock(x + 6, y, z, Blocks.red_flower);
        world.setBlock(x + 8, y, z, Blocks.wheat, 0, 3);
        check(
            "pollination_defaults",
            HummingbirdPollinationRegistry.isTarget(world, x + 6, y, z)
                && HummingbirdPollinationRegistry.isTarget(world, x + 8, y, z),
            "flower and crop accepted");
        EntityHummingbird spawnCandidate = new EntityHummingbird(world);
        spawnCandidate.setLocationAndAngles(x + 0.5D, y, z + 0.5D, 0, 0);
        check("runtime_spawn_predicate", spawnCandidate.getCanSpawnHere(), "bright grass placement accepted");
        for (int clearX = x; clearX <= x + 8; ++clearX)
            for (int clearY = y - 1; clearY <= y + 1; ++clearY) world.setBlockToAir(clearX, clearY, z);
    }

    private void testNbt() {
        EntityHummingbird saved = new EntityHummingbird(world);
        saved.setVariant(2);
        saved.setCropsPollinated(3);
        saved.setPollinateCooldownForQa(77);
        saved.setFeederPos(new ChunkCoordinates(12, 34, 56));
        NBTTagCompound nbt = new NBTTagCompound();
        saved.writeEntityToNBT(nbt);
        EntityHummingbird loaded = new EntityHummingbird(world);
        loaded.readEntityFromNBT(nbt);
        ChunkCoordinates feeder = loaded.getFeederPos();
        check(
            "nbt_round_trip",
            loaded.getVariant() == 2 && loaded.getCropsPollinated() == 3
                && loaded.getPollinateCooldown() == 77
                && feeder != null
                && feeder.posX == 12
                && feeder.posY == 34
                && feeder.posZ == 56,
            "variant/crops/cooldown/feeder restored");
    }

    private void testFeederBlock() {
        int x = originX - 14;
        int y = originY;
        int z = originZ + 14;
        world.setBlock(x, y - 1, z, Blocks.stone);
        world.setBlock(x, y, z, ModBlocks.HUMMINGBIRD_FEEDER, BlockHummingbirdFeeder.metadata(0, false), 3);
        check(
            "feeder_poi_marker",
            world.getTileEntity(x, y, z) instanceof TileEntityHummingbirdFeeder,
            "non-ticking POI tile present");
        setHeld(new ItemStack(Items.potionitem, 1, 0));
        boolean water = ModBlocks.HUMMINGBIRD_FEEDER.onBlockActivated(world, x, y, z, player, 1, 0.5F, 0.5F, 0.5F);
        check(
            "feeder_water_first",
            water && BlockHummingbirdFeeder.getContents(world.getBlockMetadata(x, y, z)) == 1
                && inventoryContains(Items.glass_bottle),
            "water consumed and bottle returned");
        setHeld(new ItemStack(Items.sugar));
        boolean sugar = ModBlocks.HUMMINGBIRD_FEEDER.onBlockActivated(world, x, y, z, player, 1, 0.5F, 0.5F, 0.5F);
        check(
            "feeder_sugar_completes",
            sugar && BlockHummingbirdFeeder.getContents(world.getBlockMetadata(x, y, z)) == 3,
            "contents=3");
        world.setBlockToAir(x, y, z);
        world.setBlockToAir(x, y - 1, z);

        world.setBlock(x + 2, y + 1, z, Blocks.fence);
        boolean canHangFromFence = ModBlocks.HUMMINGBIRD_FEEDER.canPlaceBlockAt(world, x + 2, y, z);
        int hangingMetadata = ModBlocks.HUMMINGBIRD_FEEDER.onBlockPlaced(world, x + 2, y, z, 0, 0.5F, 0, 0.5F, 0);
        world.setBlock(x + 2, y, z, ModBlocks.HUMMINGBIRD_FEEDER, hangingMetadata, 3);
        int metadata = world.getBlockMetadata(x + 2, y, z);
        check(
            "hanging_feeder_fence_support",
            canHangFromFence && BlockHummingbirdFeeder.isHanging(metadata),
            "underside placement uses the hanging state");
        world.setBlockToAir(x + 2, y, z);
        world.setBlockToAir(x + 2, y + 1, z);
        boolean stalePoi = false;
        for (ChunkCoordinates position : TileEntityHummingbirdFeeder.getLoadedFeeders(world))
            if (position.posX == x + 2 && position.posY == y && position.posZ == z) stalePoi = true;
        check("broken_feeder_unregisters_poi", !stalePoi, "removed feeder is absent from the POI registry");
    }

    private void testEggSurfaces() {
        ItemHummingbirdSpawnEgg egg = (ItemHummingbirdSpawnEgg) ModItems.HUMMINGBIRD_SPAWN_EGG;
        int x = originX + 15;
        int y = originY;
        int z = originZ - 15;
        world.setBlock(x, y - 1, z, Blocks.stone);
        ItemStack namedEgg = new ItemStack(egg, 2);
        namedEgg.setStackDisplayName("HummingbirdQaEggName");
        int before = birdsNear(x, y, z, 4).size();
        egg.onItemUse(namedEgg, player, world, x, y - 1, z, 1, 0.5F, 1, 0.5F);
        List<EntityHummingbird> afterBlock = birdsNear(x, y, z, 4);
        EntityHummingbird adult = findNamed(afterBlock, "HummingbirdQaEggName");
        check(
            "egg_block_and_name",
            afterBlock.size() == before + 1 && adult != null && namedEgg.stackSize == 1,
            "spawned=" + (afterBlock.size() - before));
        if (adult != null) {
            ItemStack babyEgg = new ItemStack(egg);
            int childrenBefore = countChildren(afterBlock);
            boolean used = egg.itemInteractionForEntity(babyEgg, player, adult);
            check(
                "egg_adult_click_baby",
                used && countChildren(birdsNear(x, y, z, 4)) == childrenBefore + 1,
                "baby added");
        }
        for (EntityHummingbird entity : birdsNear(x, y, z, 6)) entity.setDead();

        int spawnerX = x + 5;
        world.setBlock(spawnerX, y, z, Blocks.mob_spawner);
        ItemStack spawnerEgg = new ItemStack(egg);
        egg.onItemUse(spawnerEgg, player, world, spawnerX, y, z, 1, 0, 0, 0);
        TileEntityMobSpawner spawner = (TileEntityMobSpawner) world.getTileEntity(spawnerX, y, z);
        check(
            "egg_assigns_spawner",
            "mobrewind.hummingbird".equals(
                spawner.func_145881_a()
                    .getEntityNameToSpawn()),
            "Hummingbird EntityId assigned");
        world.setBlockToAir(spawnerX, y, z);

        int dispenserX = x + 10;
        world.setBlock(dispenserX, y, z, Blocks.dispenser, 5, 3);
        TileEntityDispenser dispenser = (TileEntityDispenser) world.getTileEntity(dispenserX, y, z);
        dispenser.setInventorySlotContents(0, new ItemStack(egg));
        int dispenserBefore = birdsNear(dispenserX, y, z, 5).size();
        Blocks.dispenser.updateTick(world, dispenserX, y, z, world.rand);
        int dispenserAfter = birdsNear(dispenserX, y, z, 5).size();
        check("egg_dispenser_behavior", dispenserAfter == dispenserBefore + 1, "one bird dispensed");
        for (EntityHummingbird entity : birdsNear(dispenserX, y, z, 6)) entity.setDead();
        world.setBlockToAir(dispenserX, y, z);
    }

    private void testBabyGrowth() {
        EntityHummingbird baby = new EntityHummingbird(world);
        baby.setGrowingAge(-24000);
        setHeld(new ItemStack(Blocks.red_flower, 2, 0));
        MinecraftForge.EVENT_BUS.post(new EntityInteractEvent(player, baby));
        check(
            "baby_growth_ten_percent",
            baby.getGrowingAge() == -21600 && heldSize() == 1,
            "age=" + baby.getGrowingAge() + " remaining=" + heldSize());
    }

    private void beginDirectFlight() {
        clearDynamicEntities();
        stage = Stage.DIRECT_FLIGHT;
        stageTicks = 0;
        bird = spawnBird(originX - 8, originY + 3, originZ, false);
        bird.setFlightTargetForQa(originX + 7.5D, originY + 7, originZ + 5.5D, 1);
        minimumTargetDistance = Double.MAX_VALUE;
        minimumY = bird.posY;
        maximumY = bird.posY;
        collisionSeen = false;
        log("STAGE direct_flight bird=%d", bird.getEntityId());
    }

    private void tickDirectFlight() {
        double distance = distanceTo(bird, originX + 7.5D, originY + 7, originZ + 5.5D);
        minimumTargetDistance = Math.min(minimumTargetDistance, distance);
        minimumY = Math.min(minimumY, bird.posY);
        maximumY = Math.max(maximumY, bird.posY);
        collisionSeen |= bird.isCollidedHorizontally || bird.isCollidedVertically;
        if (stageTicks < 180) return;
        check(
            "direct_3d_flight_reaches_target",
            bird.isEntityAlive() && minimumTargetDistance < 0.8D && maximumY - minimumY > 2,
            String.format(Locale.ROOT, "closest=%.3f yRange=%.3f", minimumTargetDistance, maximumY - minimumY));
        check("direct_3d_flight_no_collision", !collisionSeen, "collisionSeen=" + collisionSeen);
        beginTemptation();
    }

    private void beginTemptation() {
        clearDynamicEntities();
        stage = Stage.TEMPTATION;
        stageTicks = 0;
        bird = spawnBird(originX - 4, originY + 3, originZ, false);
        player.setPosition(originX + 4.5D, originY + 3, originZ + 0.5D);
        setHeld(new ItemStack(Blocks.red_flower));
        if (!world.playerEntities.contains(player)) world.playerEntities.add(player);
        stageStartDistance = bird.getDistanceSqToEntity(player);
        log("STAGE temptation bird=%d", bird.getEntityId());
    }

    private void tickTemptation() {
        if (stageTicks < 120) return;
        double distance = bird.getDistanceSqToEntity(player);
        check(
            "flower_temptation_moves_toward_player",
            distance < stageStartDistance - 16,
            String.format(Locale.ROOT, "distanceSq %.3f->%.3f", stageStartDistance, distance));
        // Keep the fake player registered until the suite ends. Legacy activation-range optimizers suspend animal AI
        // in playerless chunks even while the dedicated server's entity loop itself remains awake.
        setHeld(null);
        beginPollination();
    }

    private void beginPollination() {
        clearDynamicEntities();
        stage = Stage.POLLINATION;
        stageTicks = 0;
        world.setBlock(originX, originY - 1, originZ, Blocks.farmland);
        world.setBlock(originX, originY, originZ, Blocks.wheat, 0, 3);
        bird = spawnBird(originX, originY + 2, originZ, false);
        bird.setCropsPollinated(3);
        bird.setPollinateCooldownForQa(0);
        log("STAGE pollination bird=%d", bird.getEntityId());
    }

    private void tickPollination() {
        int growth = world.getBlockMetadata(originX, originY, originZ);
        if (stageTicks < 180 && (growth == 0 || bird.getCropsPollinated() != 0)) return;
        check("fourth_pollination_grows_crop", growth >= 2 && growth <= 5, "cropMetadata=" + growth);
        check(
            "pollination_counter_and_cooldown",
            bird.getCropsPollinated() == 0 && bird.getPollinateCooldown() > 0,
            "count=" + bird.getCropsPollinated() + " cooldown=" + bird.getPollinateCooldown());
        beginFeeder();
    }

    private void beginFeeder() {
        clearDynamicEntities();
        world.setBlockToAir(originX, originY, originZ);
        world.setBlock(originX, originY - 1, originZ, Blocks.stone);
        world.setBlock(
            originX,
            originY,
            originZ,
            ModBlocks.HUMMINGBIRD_FEEDER,
            BlockHummingbirdFeeder.metadata(3, false),
            3);
        stage = Stage.FEEDER;
        stageTicks = 0;
        bird = spawnBird(originX, originY + 2, originZ, false);
        bird.setCustomNameTag("FeederTrace");
        bird.setCropsPollinated(0);
        bird.setPollinateCooldownForQa(90);
        bird.setSipCooldownForQa(0);
        log("STAGE feeder bird=%d", bird.getEntityId());
    }

    private void tickFeeder() {
        // A feeder TileEntity placed by the harness may enter loadedTileEntityList one tick after the bird's
        // first goal scan. Permit the source-equivalent 800-1998 wall-tick retry interval before judging the goal.
        if (stageTicks < 2100 && bird.getCropsPollinated() == 0) return;
        ChunkCoordinates feeder = bird.getFeederPos();
        check(
            "feeder_seek_and_56_goal_tick_sip",
            bird.getCropsPollinated() == 1 && feeder != null
                && feeder.posX == originX
                && feeder.posY == originY
                && feeder.posZ == originZ
                && bird.ticksExisted == 111,
            "crops=" + bird.getCropsPollinated() + " feeder=" + coordinates(feeder) + " ticks=" + bird.ticksExisted);
        check("feeder_sets_sip_cooldown", bird.getSipCooldown() > 0, "sipCooldown=" + bird.getSipCooldown());
        beginBreeding();
    }

    private void beginBreeding() {
        clearDynamicEntities();
        world.setBlockToAir(originX, originY, originZ);
        stage = Stage.BREEDING;
        stageTicks = 0;
        bird = spawnBird(originX - 1, originY + 3, originZ, false);
        secondBird = spawnBird(originX + 1, originY + 3, originZ, false);
        bird.func_146082_f(player);
        secondBird.func_146082_f(player);
        log("STAGE breeding parents=%d,%d", bird.getEntityId(), secondBird.getEntityId());
    }

    private void tickBreeding() {
        int children = countChildren(birdsNear(originX, originY + 3, originZ, 16));
        if (stageTicks < 240 && children == 0) return;
        List<EntityHummingbird> birds = birdsNear(originX, originY + 3, originZ, 16);
        check("aerial_breeding_creates_one_child", children == 1, "birds=" + birds.size() + " children=" + children);
        int experience = countExperience(originX, originY + 3, originZ, 16);
        check("mating_experience_range", experience >= 1 && experience <= 7, "xp=" + experience);
        finish();
    }

    private void finish() {
        restoreSettings();
        clearArena();
        stage = Stage.COMPLETE;
        log("SUMMARY passed=%d failed=%d result=%s", passed, failed, failed == 0 ? "PASS" : "FAIL");
    }

    private void cleanup() {
        if (world == null) world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        restoreSettings();
        clearArena();
        stage = Stage.IDLE;
    }

    private void clearArena() {
        cleanupArenaEntities();
        if (originX != 0 || originZ != 0) {
            for (int x = originX - ARENA_RADIUS; x <= originX + ARENA_RADIUS; ++x)
                for (int z = originZ - ARENA_RADIUS; z <= originZ + ARENA_RADIUS; ++z)
                    for (int y = originY - 2; y <= originY + 16; ++y) world.setBlockToAir(x, y, z);
        }
    }

    private void restoreSettings() {
        qaChunks.close();
        removeQaPlayerObserver();
        if (world != null) {
            world.setWorldTime(oldWorldTime);
            world.getGameRules()
                .setOrCreateGameRule("doMobLoot", oldMobLoot ? "true" : "false");
            world.getGameRules()
                .setOrCreateGameRule("doMobSpawning", oldMobSpawning ? "true" : "false");
        }
    }

    private void prepareArena() {
        qaChunks.around(world, originX, originZ);
        for (int x = originX - ARENA_RADIUS; x <= originX + ARENA_RADIUS; ++x) {
            for (int z = originZ - ARENA_RADIUS; z <= originZ + ARENA_RADIUS; ++z) {
                for (int y = originY - 2; y <= originY + 16; ++y) world.setBlockToAir(x, y, z);
                world.setBlock(x, originY - 1, z, Blocks.stone);
            }
        }
        world.setWorldTime(6000);
        world.getWorldInfo()
            .setRaining(false);
        world.getWorldInfo()
            .setThundering(false);
    }

    private void clearDynamicEntities() {
        cleanupArenaEntities();
        setHeld(null);
    }

    private void cleanupArenaEntities() {
        if (world == null || originX == 0 && originZ == 0) return;
        @SuppressWarnings("unchecked")
        List<Entity> entities = world.getEntitiesWithinAABBExcludingEntity(
            null,
            AxisAlignedBB.getBoundingBox(
                originX - ARENA_RADIUS,
                0,
                originZ - ARENA_RADIUS,
                originX + ARENA_RADIUS,
                256,
                originZ + ARENA_RADIUS));
        for (Entity entity : entities) if (!(entity instanceof EntityPlayer)) entity.setDead();
    }

    private EntityHummingbird spawnBird(double x, double y, double z, boolean child) {
        EntityHummingbird entity = new EntityHummingbird(world);
        entity.setLocationAndAngles(x + 0.5D, y, z + 0.5D, 0, 0);
        entity.setCustomNameTag("HummingbirdQa");
        if (child) entity.setGrowingAge(-24000);
        world.spawnEntityInWorld(entity);
        return entity;
    }

    private void setHeld(ItemStack stack) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, stack);
    }

    private boolean inventoryContains(net.minecraft.item.Item item) {
        for (ItemStack stack : player.inventory.mainInventory)
            if (stack != null && stack.getItem() == item) return true;
        return false;
    }

    private void removeQaPlayerObserver() {
        if (player == null) return;
        setHeld(null);
        if (world != null) world.playerEntities.remove(player);
    }

    private int heldSize() {
        return player.getCurrentEquippedItem() == null ? 0 : player.getCurrentEquippedItem().stackSize;
    }

    private List<EntityHummingbird> birdsNear(double x, double y, double z, double radius) {
        @SuppressWarnings("unchecked")
        List<EntityHummingbird> birds = world.getEntitiesWithinAABB(
            EntityHummingbird.class,
            AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius));
        return birds;
    }

    private static int countChildren(List<EntityHummingbird> birds) {
        int children = 0;
        for (EntityAnimal entity : birds) if (entity.isChild()) ++children;
        return children;
    }

    private static EntityHummingbird findNamed(List<EntityHummingbird> birds, String name) {
        for (EntityHummingbird entity : birds) if (name.equals(entity.getCustomNameTag())) return entity;
        return null;
    }

    private int countExperience(double x, double y, double z, double radius) {
        @SuppressWarnings("unchecked")
        List<net.minecraft.entity.item.EntityXPOrb> orbs = world.getEntitiesWithinAABB(
            net.minecraft.entity.item.EntityXPOrb.class,
            AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius));
        int experience = 0;
        for (net.minecraft.entity.item.EntityXPOrb orb : orbs) experience += orb.getXpValue();
        return experience;
    }

    private static double distanceTo(Entity entity, double x, double y, double z) {
        double dx = entity.posX - x;
        double dy = entity.posY - y;
        double dz = entity.posZ - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static boolean close(float value, float expected) {
        return Math.abs(value - expected) < 0.0001F;
    }

    private static String coordinates(ChunkCoordinates coordinates) {
        return coordinates == null ? "null" : coordinates.posX + "," + coordinates.posY + "," + coordinates.posZ;
    }

    private void check(String name, boolean condition, String detail) {
        if (condition) {
            ++passed;
            log("PASS %s: %s", name, detail);
        } else fail(name, detail);
    }

    private void fail(String name, String detail) {
        ++failed;
        log("FAIL %s: %s", name, detail);
    }

    private static void log(String format, Object... arguments) {
        MobRewind.LOG.info(PREFIX + String.format(Locale.ROOT, format, arguments));
    }
}

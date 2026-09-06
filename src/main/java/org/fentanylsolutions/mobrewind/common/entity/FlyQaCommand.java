package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.MobSpawnerBaseLogic;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.EntityInteractEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.fly.FlyFoodRegistry;
import org.fentanylsolutions.mobrewind.api.fly.FlyHabitatRegistry;
import org.fentanylsolutions.mobrewind.api.fly.FlyTargetRegistry;
import org.fentanylsolutions.mobrewind.common.item.ItemFlySpawnEgg;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Debug-only, real-world integration suite for server-observable Fly behavior. */
public final class FlyQaCommand extends CommandBase {

    private final QaChunkLease qaChunks = new QaChunkLease();

    private static final String PREFIX = "[FlyQA] ";
    private static final UUID PLAYER_ID = UUID.fromString("78941ea6-0bd1-4fc3-a8f8-e806af24c90a");
    private static final int ARENA_RADIUS = 24;

    private enum Stage {
        IDLE,
        DIRECT_FLIGHT,
        TEMPTATION_PRIORITY,
        OBSTACLE_FLIGHT,
        SPIDER_AVOIDANCE,
        FOLLOW_PARENT_AVOIDANCE,
        SPIDER_ATTACK_ON,
        SPIDER_ATTACK_OFF,
        ZOMBIE_HARASSMENT,
        BREEDING,
        NETHER,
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
    private EntityFly fly;
    private EntityFly secondFly;
    private EntitySpider spider;
    private EntityZombie zombie;
    private float stageStartHealth;
    private double stageStartDistance;
    private double minimumTargetDistance;
    private double minY;
    private double maxY;
    private boolean collisionSeen;
    private boolean clippingSeen;
    private boolean followParentSeen;
    private boolean avoidSpiderSeen;
    private int firstZombieDamageTick = -1;
    private int secondZombieDamageTick = -1;
    private float lastZombieHealth;
    private boolean oldSpiderConfig;
    private long oldWorldTime;
    private boolean oldMobLoot;
    private boolean oldMobSpawning;

    @Override
    public String getCommandName() {
        return "mobrewind_flyqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_flyqa <start|status|cleanup>";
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
        if ("start".equalsIgnoreCase(action)) {
            if (stage != Stage.IDLE && stage != Stage.COMPLETE) {
                sender.addChatMessage(new ChatComponentText(PREFIX + "already running: " + stage));
                return;
            }
            start(sender);
        } else if ("cleanup".equalsIgnoreCase(action)) {
            cleanup();
            sender.addChatMessage(new ChatComponentText(PREFIX + "arena and test entities cleaned"));
        } else if ("status".equalsIgnoreCase(action)) {
            sender.addChatMessage(
                new ChatComponentText(PREFIX + "stage=" + stage + " passed=" + passed + " failed=" + failed));
        } else throw new net.minecraft.command.WrongUsageException(getCommandUsage(sender));
    }

    private void start(ICommandSender sender) {
        world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        ChunkCoordinates spawn = world.getSpawnPoint();
        originX = spawn.posX + 64;
        originZ = spawn.posZ + 64;
        originY = Math.min(220, Math.max(80, world.getHeightValue(originX, originZ) + 8));
        player = FakePlayerFactory.get(world, new GameProfile(PLAYER_ID, "FlyQaPlayer"));
        passed = 0;
        failed = 0;
        firstZombieDamageTick = -1;
        secondZombieDamageTick = -1;
        oldSpiderConfig = MobConfig.spidersAttackFlies;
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
            // A dedicated server with no connected players stops updating entities after its idle grace period.
            // Keep each QA dimension's entity loop awake without adding a fake network player to the server.
            for (WorldServer serverWorld : MinecraftServer.getServer().worldServers)
                if (serverWorld != null) serverWorld.resetUpdateEntityTick();
            if (stage == Stage.NETHER && fly != null) {
                WorldServer flyWorld = (WorldServer) fly.worldObj;
                qaChunks.around(flyWorld, MathHelper.floor_double(fly.posX), MathHelper.floor_double(fly.posZ));
                int centerChunkX = MathHelper.floor_double(fly.posX) >> 4;
                int centerChunkZ = MathHelper.floor_double(fly.posZ) >> 4;
                for (int chunkX = centerChunkX - 1; chunkX <= centerChunkX + 1; ++chunkX)
                    for (int chunkZ = centerChunkZ - 1; chunkZ <= centerChunkZ + 1; ++chunkZ)
                        flyWorld.theChunkProviderServer.loadChunk(chunkX, chunkZ);
            }
            return;
        }
        try {
            ++stageTicks;
            switch (stage) {
                case DIRECT_FLIGHT:
                    tickDirectFlight();
                    break;
                case TEMPTATION_PRIORITY:
                    tickTemptationPriority();
                    break;
                case OBSTACLE_FLIGHT:
                    tickObstacleFlight();
                    break;
                case SPIDER_AVOIDANCE:
                    tickSpiderAvoidance();
                    break;
                case FOLLOW_PARENT_AVOIDANCE:
                    tickFollowParentAvoidance();
                    break;
                case SPIDER_ATTACK_ON:
                    tickSpiderAttackOn();
                    break;
                case SPIDER_ATTACK_OFF:
                    tickSpiderAttackOff();
                    break;
                case ZOMBIE_HARASSMENT:
                    tickZombieHarassment();
                    break;
                case BREEDING:
                    tickBreeding();
                    break;
                case NETHER:
                    tickNether();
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
        check(
            "maggot_food_values",
            ModItems.MAGGOT instanceof ItemFood
                && ((ItemFood) ModItems.MAGGOT).func_150905_g(new ItemStack(ModItems.MAGGOT)) == 1
                && Math.abs(((ItemFood) ModItems.MAGGOT).func_150906_h(new ItemStack(ModItems.MAGGOT)) - 0.2F)
                    < 0.0001F,
            "food=1 saturationModifier=0.2");
        check(
            "fly_food_registry",
            FlyFoodRegistry.isHealingFood(new ItemStack(Items.sugar))
                && FlyFoodRegistry.isBreedingFood(new ItemStack(Items.rotten_flesh)),
            "sugar heals; rotten flesh breeds");
        EntityRoadrunner roadrunner = new EntityRoadrunner(world);
        check("roadrunner_maggot_food", roadrunner.isBreedingItem(new ItemStack(ModItems.MAGGOT)), "Maggot accepted");
        check(
            "roadrunner_spider_eye_removed",
            !roadrunner.isBreedingItem(new ItemStack(Items.spider_eye)),
            "Spider Eye rejected");
        check(
            "default_targets",
            FlyTargetRegistry.isTarget(new EntityZombie(world))
                && !FlyTargetRegistry.isTarget(new EntityPigZombie(world))
                && !FlyTargetRegistry.isTarget(new EntityVillager(world)),
            "Zombie only; Pig Zombie/Villager excluded");

        testEntityContract();

        EntityFly accounting = new EntityFly(world);
        check(
            "ambient_classification",
            accounting.isCreatureType(EnumCreatureType.ambient, false)
                && !accounting.isCreatureType(EnumCreatureType.creature, false),
            "ambient=true creature=false");
        check("fresh_counts_against_cap", accounting.isCreatureType(EnumCreatureType.ambient, true), "fresh=true");
        accounting.setNoDespawn(true);
        check(
            "fly_persistent_excluded_from_cap",
            !accounting.isCreatureType(EnumCreatureType.ambient, true),
            "NoFlyDespawn excluded");
        accounting.setNoDespawn(false);
        accounting.setCustomNameTag("FlyQaNamed");
        check("named_excluded_from_cap", !accounting.isCreatureType(EnumCreatureType.ambient, true), "named excluded");
        EntityFly basePersistent = new EntityFly(world);
        basePersistent.func_110163_bv();
        check(
            "base_persistent_excluded_from_cap",
            !basePersistent.isCreatureType(EnumCreatureType.ambient, true),
            "persistenceRequired excluded");
        EntityFly leashed = new EntityFly(world);
        leashed.setLeashedToEntity(player, false);
        check("leashed_excluded_from_cap", !leashed.isCreatureType(EnumCreatureType.ambient, true), "leashed excluded");

        EntityFly saved = new EntityFly(world);
        saved.setNoDespawn(true);
        saved.setGrowingAge(-12345);
        NBTTagCompound tag = new NBTTagCompound();
        saved.writeToNBT(tag);
        EntityFly loaded = new EntityFly(world);
        loaded.readFromNBT(tag);
        check(
            "nbt_round_trip",
            loaded.isNoDespawn() && loaded.getGrowingAge() == -12345,
            "NoFlyDespawn=true age=" + loaded.getGrowingAge());

        testSugarInteraction();
        testBabyGrowthInteraction();
        testEggSurfaces();
        testSpawnerPredicateBypass();
        testSpawnRules();
        testRouteHazards();
        testLootSuppression();
    }

    private void testEntityContract() {
        EntityFly entity = new EntityFly(world);
        boolean attributes = Math.abs(entity.width - 0.35F) < 0.0001F && Math.abs(entity.height - 0.35F) < 0.0001F
            && Math.abs(entity.getEyeHeight() - 0.175F) < 0.0001F
            && entity.getMaxHealth() == 2
            && entity.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.movementSpeed)
                .getBaseValue() == 0.25D
            && entity.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.followRange)
                .getBaseValue() == 16D
            && entity.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.attackDamage)
                .getBaseValue() == 1D;
        check("entity_dimensions_and_attributes", attributes, "adult size, eye, health, speed, range, attack");
        entity.setGrowingAge(-24000);
        check(
            "baby_collision_scale",
            Math.abs(entity.width - 0.175F) < 0.0001F && Math.abs(entity.height - 0.175F) < 0.0001F
                && Math.abs(entity.getEyeHeight() - 0.0875F) < 0.0001F,
            String
                .format(Locale.ROOT, "size=(%.4f,%.4f) eye=%.4f", entity.width, entity.height, entity.getEyeHeight()));
        entity.setGrowingAge(0);
        check(
            "adult_collision_scale_restored",
            Math.abs(entity.width - 0.35F) < 0.0001F && Math.abs(entity.height - 0.35F) < 0.0001F,
            String.format(Locale.ROOT, "size=(%.4f,%.4f)", entity.width, entity.height));
        check(
            "entity_arthropod_classification",
            entity.getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD,
            "attribute=ARTHROPOD");

        String[] sounds = entity.getSoundContractForQa();
        check(
            "sound_routing_and_interval",
            entity.getTalkInterval() == 30 && "mobrewind:entity.fly.ambient".equals(sounds[0])
                && "mobrewind:entity.fly.hurt".equals(sounds[1])
                && sounds[1].equals(sounds[2]),
            "ambient/hurt/death IDs and 30-tick interval");

        float health = entity.getHealth();
        entity.applyFallForQa(100);
        check("fall_damage_immunity", entity.getHealth() == health, "health=" + entity.getHealth());

        check(
            "goal_arbitration_layout",
            entity.hasTaskContractForQa("MateGoal", 1, 1) && entity.hasTaskContractForQa("TemptGoal", 2, 1)
                && entity.hasTaskContractForQa("FollowParentGoal", 3, 0)
                && entity.hasTaskContractForQa("AvoidSpiderGoal", 3, 1)
                && entity.hasTaskContractForQa("AnnoyZombieGoal", 4, 1)
                && entity.hasTaskContractForQa("WanderGoal", 5, 1)
                && entity.hasTaskContractForQa("FloatGoal", 6, 0),
            "priorities and mutex bits preserve arbitration/Follow Parent overlap");

        check("fresh_natural_despawn_eligible", entity.canDespawnForQa(), "fresh Fly can despawn");
        entity.setNoDespawn(true);
        check("fly_persistence_blocks_despawn", !entity.canDespawnForQa(), "NoFlyDespawn blocks despawn");
        entity.setNoDespawn(false);
        entity.setCustomNameTag("FlyQaPersistent");
        check("name_blocks_despawn", !entity.canDespawnForQa(), "custom name blocks despawn");

        EntityFly distantFresh = new EntityFly(world);
        distantFresh.setLocationAndAngles(originX, originY, originZ, 0, 0);
        player.setPosition(originX + 200, originY, originZ);
        world.playerEntities.add(player);
        distantFresh.evaluateDespawnForQa();
        world.playerEntities.remove(player);
        check("fresh_natural_despawn_at_legacy_distance", distantFresh.isDead, "fresh Fly removed beyond 128 blocks");

        ItemStack picked = entity.getPickedResult(null);
        check(
            "middle_click_pick_result",
            picked != null && picked.getItem() == ModItems.FLY_SPAWN_EGG,
            "returns Fly spawn egg");
    }

    private void testSugarInteraction() {
        EntityFly sugarFly = new EntityFly(world);
        sugarFly.setHealth(1);
        setHeld(new ItemStack(Items.sugar, 2));
        boolean interacted = sugarFly.interact(player);
        check(
            "sugar_injured",
            interacted && sugarFly.getHealth() == 2 && sugarFly.isNoDespawn() && heldSize() == 1,
            "health=" + sugarFly.getHealth() + " remaining=" + heldSize());
        sugarFly.setNoDespawn(false);
        sugarFly.setHealth(2);
        setHeld(new ItemStack(Items.sugar, 1));
        interacted = sugarFly.interact(player);
        check(
            "sugar_full_health_consumes",
            interacted && sugarFly.getHealth() == 2
                && sugarFly.isNoDespawn()
                && player.getCurrentEquippedItem() == null,
            "full-health sugar consumed");
    }

    private void testBabyGrowthInteraction() {
        EntityFly baby = new EntityFly(world);
        baby.setGrowingAge(-24000);
        setHeld(new ItemStack(Items.rotten_flesh, 2));
        MinecraftForge.EVENT_BUS.post(new EntityInteractEvent(player, baby));
        check(
            "baby_growth_ten_percent",
            baby.getGrowingAge() == -21600 && heldSize() == 1,
            "age=" + baby.getGrowingAge() + " remaining=" + heldSize());
        check("baby_food_does_not_persist", !baby.isNoDespawn(), "NoFlyDespawn=false");
    }

    private void testEggSurfaces() {
        ItemFlySpawnEgg egg = (ItemFlySpawnEgg) ModItems.FLY_SPAWN_EGG;
        int x = originX - 18;
        int y = originY;
        int z = originZ - 18;
        world.setBlock(x, y - 1, z, Blocks.stone);
        ItemStack namedEgg = new ItemStack(egg, 2);
        namedEgg.setStackDisplayName("FlyQaEggName");
        int before = fliesNear(x, y, z, 3).size();
        egg.onItemUse(namedEgg, player, world, x, y - 1, z, 1, 0.5F, 1, 0.5F);
        List<EntityFly> afterBlock = fliesNear(x, y, z, 3);
        EntityFly adult = afterBlock.isEmpty() ? null : afterBlock.get(afterBlock.size() - 1);
        check(
            "egg_block_and_name",
            afterBlock.size() == before + 1 && adult != null
                && "FlyQaEggName".equals(adult.getCustomNameTag())
                && namedEgg.stackSize == 1,
            "spawned=" + (afterBlock.size() - before) + " remaining=" + namedEgg.stackSize);
        if (adult != null) {
            ItemStack babyEgg = new ItemStack(egg, 1);
            babyEgg.setStackDisplayName("FlyQaEggBaby");
            int childrenBefore = countChildren(fliesNear(x, y, z, 4));
            boolean used = egg.itemInteractionForEntity(babyEgg, player, adult);
            List<EntityFly> afterBaby = fliesNear(x, y, z, 4);
            EntityFly namedBaby = findNamed(afterBaby, "FlyQaEggBaby");
            check(
                "egg_adult_click_baby",
                used && countChildren(afterBaby) == childrenBefore + 1 && namedBaby != null,
                "childAdded=" + (countChildren(afterBaby) - childrenBefore));
        }
        for (EntityFly entity : fliesNear(x, y, z, 6)) entity.setDead();

        int spawnerX = x + 5;
        world.setBlock(spawnerX, y, z, Blocks.mob_spawner);
        ItemStack spawnerEgg = new ItemStack(egg, 1);
        boolean assigned = egg.onItemUse(spawnerEgg, player, world, spawnerX, y, z, 1, 0, 0, 0);
        TileEntityMobSpawner spawner = (TileEntityMobSpawner) world.getTileEntity(spawnerX, y, z);
        NBTTagCompound spawnerTag = new NBTTagCompound();
        spawner.writeToNBT(spawnerTag);
        check(
            "egg_assigns_spawner",
            assigned && "mobrewind.fly".equals(spawnerTag.getString("EntityId")),
            "EntityId=" + spawnerTag.getString("EntityId"));
        world.setBlockToAir(spawnerX, y, z);

        int dispenserX = x + 10;
        world.setBlock(dispenserX, y, z, Blocks.dispenser, 5, 3);
        TileEntityDispenser dispenser = (TileEntityDispenser) world.getTileEntity(dispenserX, y, z);
        dispenser.setInventorySlotContents(0, new ItemStack(egg, 1));
        int dispenserBefore = fliesNear(dispenserX, y, z, 5).size();
        Blocks.dispenser.updateTick(world, dispenserX, y, z, world.rand);
        int dispenserAfter = fliesNear(dispenserX, y, z, 5).size();
        check(
            "egg_dispenser_behavior",
            dispenserAfter == dispenserBefore + 1,
            "spawned=" + (dispenserAfter - dispenserBefore));
        for (EntityFly entity : fliesNear(dispenserX, y, z, 6)) entity.setDead();
        world.setBlockToAir(dispenserX, y, z);
    }

    private void testSpawnRules() {
        int x = originX + 18;
        int z = originZ - 18;
        world.setWorldTime(6000);
        world.setBlock(x, originY - 1, z, Blocks.stone);
        EntityFly candidate = new EntityFly(world);
        candidate.setLocationAndAngles(x + 0.5D, originY, z + 0.5D, 0, 0);
        boolean accepted = false;
        for (int attempt = 0; attempt < 256; ++attempt) accepted |= candidate.getCanSpawnHere();
        check("spawn_valid_day_surface", accepted, "accepted within 256 source-roll attempts");
        candidate.setPosition(x + 0.5D, 63, z + 0.5D);
        boolean belowRejected = true;
        for (int attempt = 0; attempt < 64; ++attempt) belowRejected &= !candidate.getCanSpawnHere();
        check("spawn_rejects_below_y64", belowRejected, "Y=63 rejected");
        candidate.setPosition(x + 0.5D, originY, z + 0.5D);
        world.setBlock(x, originY - 1, z, Blocks.planks);
        boolean substrateRejected = true;
        for (int attempt = 0; attempt < 64; ++attempt) substrateRejected &= !candidate.getCanSpawnHere();
        check("spawn_rejects_wrong_substrate", substrateRejected, "planks rejected");
        world.setBlock(x, originY - 1, z, Blocks.stone);
        world.setBlock(x + 1, originY, z, Blocks.torch);
        boolean emittedLightRejected = true;
        for (int attempt = 0; attempt < 64; ++attempt) emittedLightRejected &= !candidate.getCanSpawnHere();
        check("spawn_rejects_emitted_light", emittedLightRejected, "torch-lit position rejected");
        world.setBlockToAir(x + 1, originY, z);
        world.setWorldTime(18000);
        world.calculateInitialSkylight();
        boolean nightRejected = true;
        for (int attempt = 0; attempt < 128; ++attempt) nightRejected &= !candidate.getCanSpawnHere();
        check("spawn_rejects_night", nightRejected, "night rejected");
        world.setWorldTime(6000);
        world.calculateInitialSkylight();
        Block[] habitats = { Blocks.stone, Blocks.dirt, Blocks.grass, Blocks.mycelium, Blocks.sand, Blocks.gravel,
            Blocks.hardened_clay, Blocks.stained_hardened_clay };
        boolean habitatsAccepted = true;
        for (Block habitat : habitats) {
            world.setBlock(x, originY - 1, z, habitat);
            habitatsAccepted &= FlyHabitatRegistry.isHabitat(world, x, originY - 1, z);
        }
        check("runtime_habitat_defaults", habitatsAccepted, "all eight legacy block families accepted");

        EntityFly clusterOne = spawnFly(x + 2, originY, z, false);
        EntityFly clusterTwo = spawnFly(x - 2, originY, z, false);
        boolean clusterRejected = true;
        for (int attempt = 0; attempt < 64; ++attempt) clusterRejected &= !candidate.getCanSpawnHere();
        check(
            "spawn_cluster_hard_cap",
            clusterRejected && candidate.getMaxSpawnedInChunk() == 2,
            "third placement rejected; max=2");
        clusterOne.setDead();
        clusterTwo.setDead();

        IEntityLivingData group = new EntityFly(world).onSpawnWithEgg(null);
        boolean laterBabyObserved = false;
        for (int attempt = 0; attempt < 512; ++attempt) {
            EntityFly member = new EntityFly(world);
            member.onSpawnWithEgg(group);
            laterBabyObserved |= member.isChild();
        }
        check("later_group_member_can_be_baby", laterBabyObserved, "observed within 512 deterministic trials");
    }

    private void testSpawnerPredicateBypass() {
        final int x = originX - 14;
        final int y = 50;
        final int z = originZ + 14;
        for (int blockX = x - 2; blockX <= x + 2; ++blockX) {
            for (int blockZ = z - 2; blockZ <= z + 2; ++blockZ) {
                for (int blockY = y - 2; blockY <= y + 3; ++blockY) world.setBlockToAir(blockX, blockY, blockZ);
                world.setBlock(blockX, y - 1, blockZ, Blocks.stone);
            }
        }
        int before = fliesNear(x, y, z, 8).size();
        MobSpawnerBaseLogic logic = new MobSpawnerBaseLogic() {

            @Override
            public boolean isActivated() {
                return true;
            }

            @Override
            public void func_98267_a(int event) {}

            @Override
            public net.minecraft.world.World getSpawnerWorld() {
                return world;
            }

            @Override
            public int getSpawnerX() {
                return x;
            }

            @Override
            public int getSpawnerY() {
                return y;
            }

            @Override
            public int getSpawnerZ() {
                return z;
            }
        };
        logic.setEntityName("mobrewind.fly");
        logic.spawnDelay = 0;
        logic.updateSpawner();
        int after = fliesNear(x, y, z, 8).size();
        check("spawner_bypasses_natural_predicate", after > before, "spawnedBelowY64=" + (after - before));
        for (EntityFly entity : fliesNear(x, y, z, 8)) entity.setDead();
    }

    private void testRouteHazards() {
        EntityFly probe = new EntityFly(world);
        probe.setLocationAndAngles(originX - 12.5D, originY + 4, originZ - 10.5D, 0, 0);
        probe.prepareForQaManualFlight();
        double targetX = probe.posX + 8;
        double targetY = probe.boundingBox.minY + probe.height * 0.5D;
        double targetZ = probe.posZ;
        check("route_clear_air", probe.isFlightRouteOpenForQa(targetX, targetY, targetZ), "clear route accepted");
        int hazardX = MathHelper.floor_double(probe.posX + 4);
        int hazardY = MathHelper.floor_double(targetY);
        int hazardZ = MathHelper.floor_double(targetZ);
        Block[] hazards = { Blocks.stone, Blocks.water, Blocks.fire, Blocks.lava, Blocks.fence, Blocks.cocoa };
        String[] names = { "solid", "water", "fire", "lava", "fence", "cocoa" };
        for (int index = 0; index < hazards.length; ++index) {
            if (hazards[index] == Blocks.fire) world.setBlock(hazardX, hazardY - 1, hazardZ, Blocks.netherrack);
            if (hazards[index] == Blocks.cocoa) world.setBlock(hazardX, hazardY, hazardZ + 1, Blocks.log, 3, 3);
            world.setBlock(hazardX, hazardY, hazardZ, hazards[index]);
            boolean placed = world.getBlock(hazardX, hazardY, hazardZ) == hazards[index];
            check(
                "route_rejects_" + names[index],
                placed && !probe.isFlightRouteOpenForQa(targetX, targetY, targetZ),
                names[index] + " placed=" + placed);
            world.setBlockToAir(hazardX, hazardY, hazardZ);
            world.setBlockToAir(hazardX, hazardY - 1, hazardZ);
            world.setBlockToAir(hazardX, hazardY, hazardZ + 1);
        }
        world.setBlock(hazardX, hazardY, hazardZ + 1, Blocks.lava);
        check(
            "route_rejects_adjacent_lava",
            !probe.isFlightRouteOpenForQa(targetX, targetY, targetZ),
            "adjacent danger rejected");
        world.setBlockToAir(hazardX, hazardY, hazardZ + 1);
        world.setBlock(hazardX, hazardY, hazardZ, Blocks.water);
        check(
            "target_rejects_liquid",
            !probe.isOpenFlightTargetForQa(hazardX + 0.5D, hazardY, hazardZ + 0.5D),
            "water target rejected");
        world.setBlockToAir(hazardX, hazardY, hazardZ);
    }

    private void testLootSuppression() {
        world.getGameRules()
            .setOrCreateGameRule("doMobLoot", "false");
        int x = originX + 15;
        int y = originY + 2;
        int z = originZ + 15;
        EntityFly noLoot = spawnFly(x, y, z, false);
        noLoot.attackEntityFrom(DamageSource.generic, 100);
        check("doMobLoot_false_suppresses_maggots", countMaggots(x, y, z, 4) == 0, "drops=0");
        EntityFly baby = spawnFly(x + 3, y, z, true);
        baby.attackEntityFrom(DamageSource.generic, 100);
        check("baby_suppresses_maggots", countMaggots(x + 3, y, z, 3) == 0, "drops=0");
        world.getGameRules()
            .setOrCreateGameRule("doMobLoot", "true");
        int adultX = x - 8;
        for (int attempt = 0; attempt < 16; ++attempt) {
            EntityFly adult = spawnFly(adultX, y, z, false);
            adult.attackEntityFrom(DamageSource.generic, 100);
        }
        int adultDrops = countMaggots(adultX, y, z, 4);
        check("adult_maggot_runtime_range", adultDrops > 0 && adultDrops <= 32, "sixteenAdultsDrops=" + adultDrops);

        boolean xpRange = true;
        for (int attempt = 0; attempt < 64; ++attempt) {
            int xp = new EntityFly(world).getExperiencePointsForQa(player);
            xpRange &= xp >= 1 && xp <= 3;
        }
        check("adult_experience_range", xpRange, "64 runtime rolls remained within 1-3");
        world.getGameRules()
            .setOrCreateGameRule("doMobLoot", oldMobLoot ? "true" : "false");
    }

    private void beginDirectFlight() {
        clearDynamicEntities();
        stage = Stage.DIRECT_FLIGHT;
        stageTicks = 0;
        fly = spawnFly(originX - 10, originY + 4, originZ, false);
        fly.prepareForQaManualFlight();
        fly.setFlightTargetForQa(originX + 0.5D, originY + 7.175D, originZ + 7.5D, 1);
        minimumTargetDistance = Double.MAX_VALUE;
        minY = fly.posY;
        maxY = fly.posY;
        collisionSeen = false;
        log("STAGE direct_flight fly=%d", fly.getEntityId());
    }

    private void tickDirectFlight() {
        double distance = distanceTo(fly, originX, originY + 7, originZ + 7);
        minimumTargetDistance = Math.min(minimumTargetDistance, distance);
        minY = Math.min(minY, fly.posY);
        maxY = Math.max(maxY, fly.posY);
        collisionSeen |= fly.isCollidedHorizontally || fly.isCollidedVertically;
        if (stageTicks < 140) return;
        check(
            "direct_3d_flight_reaches_target",
            fly.isEntityAlive() && minimumTargetDistance < 0.3D,
            String.format(
                Locale.ROOT,
                "closest=%.4f final=%.4f yRange=%.4f",
                minimumTargetDistance,
                distance,
                maxY - minY));
        check("direct_3d_flight_no_collision", !collisionSeen, "collisionSeen=" + collisionSeen);
        beginTemptationPriority();
    }

    private void beginTemptationPriority() {
        clearDynamicEntities();
        stage = Stage.TEMPTATION_PRIORITY;
        stageTicks = 0;
        fly = spawnFly(originX, originY + 3, originZ, false);
        zombie = new EntityZombie(world);
        zombie.setLocationAndAngles(originX + 1.5D, originY + 3, originZ + 0.5D, 0, 0);
        zombie.setHealth(5);
        zombie.setCurrentItemOrArmor(4, new ItemStack(Blocks.pumpkin));
        world.spawnEntityInWorld(zombie);
        player.setPosition(originX + 7.5D, originY + 3, originZ + 0.5D);
        setHeld(new ItemStack(Items.sugar));
        if (!world.playerEntities.contains(player)) world.playerEntities.add(player);
        stageStartDistance = fly.getDistanceSqToEntity(player);
        stageStartHealth = zombie.getHealth();
        log("STAGE temptation_priority fly=%d zombie=%d", fly.getEntityId(), zombie.getEntityId());
    }

    private void tickTemptationPriority() {
        if (stageTicks < 100) return;
        double distance = fly.getDistanceSqToEntity(player);
        check(
            "temptation_moves_toward_player",
            distance < stageStartDistance - 9,
            String.format(Locale.ROOT, "distanceSq %.3f->%.3f", stageStartDistance, distance));
        check(
            "temptation_outranks_annoyance",
            zombie.getHealth() == stageStartHealth,
            "nearbyZombieHealth=" + zombie.getHealth());
        removeQaPlayerObserver();
        beginObstacleFlight();
    }

    private void beginObstacleFlight() {
        clearDynamicEntities();
        for (int z = originZ - 3; z <= originZ + 3; ++z) {
            for (int y = originY; y <= originY + 7; ++y) world.setBlock(originX, y, z, Blocks.stone);
        }
        stage = Stage.OBSTACLE_FLIGHT;
        stageTicks = 0;
        fly = spawnFly(originX - 8, originY + 3, originZ, false);
        fly.prepareForQaManualFlight();
        collisionSeen = false;
        clippingSeen = false;
        log("STAGE obstacle_flight fly=%d", fly.getEntityId());
    }

    private void tickObstacleFlight() {
        fly.setFlightTargetForQa(originX + 8.5D, originY + 3.175D, originZ + 0.5D, 1);
        collisionSeen |= fly.isCollidedHorizontally || fly.isCollidedVertically;
        clippingSeen |= !world.getCollidingBoundingBoxes(fly, fly.boundingBox)
            .isEmpty();
        if (stageTicks < 400 && fly.posX < originX + 7) return;
        double distance = distanceTo(fly, originX + 8, originY + 3, originZ);
        check(
            "wall_reroute_reaches_far_side",
            fly.isEntityAlive() && fly.posX > originX + 1.5D && distance < 2,
            String.format(
                Locale.ROOT,
                "position=(%.2f,%.2f,%.2f) distance=%.3f",
                fly.posX,
                fly.posY,
                fly.posZ,
                distance));
        check(
            "wall_reroute_no_clipping",
            !clippingSeen,
            "clippingSeen=" + clippingSeen + " collisionRecoveryUsed=" + collisionSeen);
        beginSpiderAvoidance();
    }

    private void beginSpiderAvoidance() {
        clearDynamicEntities();
        clearObstacleWall();
        MobConfig.spidersAttackFlies = false;
        world.setWorldTime(18000);
        stage = Stage.SPIDER_AVOIDANCE;
        stageTicks = 0;
        fly = spawnFly(originX, originY + 3, originZ, false);
        spider = new EntitySpider(world);
        spider.setLocationAndAngles(originX + 3, originY + 3, originZ, 0, 0);
        world.spawnEntityInWorld(spider);
        zombie = new EntityZombie(world);
        zombie.setLocationAndAngles(originX - 2, originY + 3, originZ, 0, 0);
        zombie.setHealth(5);
        world.spawnEntityInWorld(zombie);
        stageStartDistance = fly.getDistanceSqToEntity(spider);
        stageStartHealth = zombie.getHealth();
        log("STAGE spider_avoidance fly=%d spider=%d", fly.getEntityId(), spider.getEntityId());
    }

    private void tickSpiderAvoidance() {
        if (stageTicks < 100) return;
        double distance = fly.getDistanceSqToEntity(spider);
        check(
            "fly_avoids_spider",
            fly.isEntityAlive() && distance >= stageStartDistance + 4,
            String.format(Locale.ROOT, "distanceSq %.3f->%.3f", stageStartDistance, distance));
        check(
            "spider_avoidance_outranks_annoyance",
            zombie.getHealth() == stageStartHealth,
            "nearbyZombieHealth=" + zombie.getHealth());
        beginFollowParentAvoidance();
    }

    private void beginFollowParentAvoidance() {
        clearDynamicEntities();
        stage = Stage.FOLLOW_PARENT_AVOIDANCE;
        stageTicks = 0;
        fly = spawnFly(originX - 5, originY + 3, originZ, true);
        secondFly = spawnFly(originX + 2, originY + 3, originZ, false);
        spider = new EntitySpider(world);
        spider.setLocationAndAngles(originX - 3, originY + 3, originZ, 0, 0);
        world.spawnEntityInWorld(spider);
        stageStartDistance = fly.getDistanceSqToEntity(spider);
        followParentSeen = false;
        avoidSpiderSeen = false;
        log(
            "STAGE follow_parent_avoidance child=%d parent=%d spider=%d",
            fly.getEntityId(),
            secondFly.getEntityId(),
            spider.getEntityId());
    }

    private void tickFollowParentAvoidance() {
        followParentSeen |= fly.isTaskRunningForQa("FollowParentGoal");
        avoidSpiderSeen |= fly.isTaskRunningForQa("AvoidSpiderGoal");
        if (stageTicks < 100) return;
        check(
            "follow_parent_coexists_with_avoidance",
            followParentSeen && avoidSpiderSeen,
            "followSeen=" + followParentSeen + " avoidSeen=" + avoidSpiderSeen);
        check(
            "child_avoids_spider_while_following",
            fly.getDistanceSqToEntity(spider) > stageStartDistance + 4,
            String.format(Locale.ROOT, "distanceSq %.3f->%.3f", stageStartDistance, fly.getDistanceSqToEntity(spider)));
        beginSpiderAttackOn();
    }

    private void beginSpiderAttackOn() {
        clearDynamicEntities();
        MobConfig.spidersAttackFlies = true;
        world.setWorldTime(18000);
        stage = Stage.SPIDER_ATTACK_ON;
        stageTicks = 0;
        fly = spawnFly(originX, originY, originZ, false);
        fly.setCustomNameTag("FlyQaSpiderOn");
        spider = new EntitySpider(world);
        spider.setLocationAndAngles(originX + 2, originY, originZ, 0, 0);
        world.spawnEntityInWorld(spider);
        log("STAGE spider_attack_on fly=%d spider=%d", fly.getEntityId(), spider.getEntityId());
    }

    private void tickSpiderAttackOn() {
        if (fly.isEntityAlive() && stageTicks < 240) return;
        check("spider_attacks_fly_when_enabled", !fly.isEntityAlive(), "elapsedTicks=" + stageTicks);
        beginSpiderAttackOff();
    }

    private void beginSpiderAttackOff() {
        clearDynamicEntities();
        MobConfig.spidersAttackFlies = false;
        stage = Stage.SPIDER_ATTACK_OFF;
        stageTicks = 0;
        fly = spawnFly(originX, originY, originZ, false);
        fly.setCustomNameTag("FlyQaSpiderOff");
        spider = new EntitySpider(world);
        spider.setLocationAndAngles(originX + 2, originY, originZ, 0, 0);
        world.spawnEntityInWorld(spider);
        stageStartHealth = fly.getHealth();
        log("STAGE spider_attack_off fly=%d spider=%d", fly.getEntityId(), spider.getEntityId());
    }

    private void tickSpiderAttackOff() {
        if (stageTicks < 160) return;
        check(
            "spider_ignores_fly_when_disabled",
            fly.isEntityAlive() && fly.getHealth() == stageStartHealth,
            "health=" + fly.getHealth());
        beginZombieHarassment();
    }

    private void beginZombieHarassment() {
        clearDynamicEntities();
        MobConfig.spidersAttackFlies = oldSpiderConfig;
        stage = Stage.ZOMBIE_HARASSMENT;
        stageTicks = 0;
        fly = spawnFly(originX, originY + 2, originZ, false);
        zombie = new EntityZombie(world);
        fly.setPosition(originX + 0.5D, originY, originZ + 0.5D);
        zombie.setLocationAndAngles(originX + 1.5D, originY, originZ + 0.5D, 0, 0);
        zombie.setHealth(5);
        zombie.setCurrentItemOrArmor(4, new ItemStack(Blocks.pumpkin));
        world.spawnEntityInWorld(zombie);
        lastZombieHealth = zombie.getHealth();
        log("STAGE zombie_harassment fly=%d zombie=%d", fly.getEntityId(), zombie.getEntityId());
    }

    private void tickZombieHarassment() {
        if (zombie.getHealth() < lastZombieHealth) {
            if (firstZombieDamageTick < 0) firstZombieDamageTick = stageTicks;
            else if (secondZombieDamageTick < 0) secondZombieDamageTick = stageTicks;
            log("EVENT zombie_damage tick=%d health=%.1f", stageTicks, zombie.getHealth());
            lastZombieHealth = zombie.getHealth();
        }
        if (stageTicks < 1000 && zombie.getHealth() > 2) return;
        check(
            "zombie_harassment_stops_at_two",
            zombie.getHealth() == 2,
            "health=" + zombie.getHealth() + " elapsed=" + stageTicks);
        check(
            "zombie_harassment_cooldown",
            firstZombieDamageTick >= 0 && secondZombieDamageTick - firstZombieDamageTick >= 180,
            "damageTicks=" + firstZombieDamageTick + "," + secondZombieDamageTick);
        beginBreeding();
    }

    private void beginBreeding() {
        clearDynamicEntities();
        stage = Stage.BREEDING;
        stageTicks = 0;
        EntityFly first = spawnFly(originX - 1, originY + 3, originZ, false);
        EntityFly second = spawnFly(originX + 1, originY + 3, originZ, false);
        first.setCustomNameTag("FlyQaBreedOne");
        second.setCustomNameTag("FlyQaBreedTwo");
        first.func_146082_f(player);
        second.func_146082_f(player);
        fly = first;
        secondFly = second;
        log("STAGE breeding parents=%d,%d", first.getEntityId(), second.getEntityId());
    }

    private void tickBreeding() {
        if (stageTicks % 20 == 0) {
            log(
                "EVENT breeding tick=%d love=%s,%s alive=%s,%s distanceSq=%.3f persistent=%s,%s",
                stageTicks,
                fly.isInLove(),
                secondFly.isInLove(),
                fly.isEntityAlive(),
                secondFly.isEntityAlive(),
                fly.getDistanceSqToEntity(secondFly),
                fly.isNoDespawn(),
                secondFly.isNoDespawn());
        }
        if (stageTicks < 240 && countChildren(fliesNear(originX, originY + 3, originZ, 16)) == 0) return;
        List<EntityFly> flies = fliesNear(originX, originY + 3, originZ, 16);
        int children = countChildren(flies);
        boolean allPersistent = true;
        for (EntityFly entity : flies) allPersistent &= entity.isNoDespawn();
        check("aerial_breeding_creates_one_child", children == 1, "flies=" + flies.size() + " children=" + children);
        check("breeding_persists_family", flies.size() == 3 && allPersistent, "allPersistent=" + allPersistent);
        int xp = countExperience(originX, originY + 3, originZ, 16);
        check("mating_experience_range", xp >= 1 && xp <= 7, "xp=" + xp);
        beginNether();
    }

    private void beginNether() {
        clearDynamicEntities();
        stage = Stage.NETHER;
        stageTicks = 0;
        WorldServer nether = MinecraftServer.getServer()
            .worldServerForDimension(-1);
        fly = new EntityFly(nether);
        ChunkCoordinates spawn = nether.getSpawnPoint();
        qaChunks.around(nether, spawn.posX, spawn.posZ);
        fly.setLocationAndAngles(
            spawn.posX + 0.5D,
            Math.max(40, nether.getHeightValue(spawn.posX, spawn.posZ) + 3),
            spawn.posZ + 0.5D,
            0,
            0);
        fly.setCustomNameTag("FlyQaNether");
        check("nether_fixture_spawn", nether.spawnEntityInWorld(fly), "loaded and forced before insertion");
        log("STAGE nether fly=%d", fly.getEntityId());
    }

    private void tickNether() {
        if (stageTicks < 360) return;
        WorldServer nether = MinecraftServer.getServer()
            .worldServerForDimension(-1);
        @SuppressWarnings("unchecked")
        List<EntityCrimsonMosquito> mosquitoes = nether
            .getEntitiesWithinAABB(EntityCrimsonMosquito.class, fly.boundingBox.expand(32, 32, 32));
        EntityCrimsonMosquito converted = mosquitoes.isEmpty() ? null : mosquitoes.get(0);
        check(
            "nether_conversion_restored",
            !fly.isEntityAlive() && converted != null && converted.isFromFly(),
            "flyAlive=" + fly.isEntityAlive() + " converted=" + (converted != null));
        check("nether_conversion_persistence", fly.isNoDespawn(), "NoFlyDespawn=" + fly.isNoDespawn());
        finish();
    }

    private void finish() {
        restoreSettings();
        stage = Stage.COMPLETE;
        log("SUMMARY passed=%d failed=%d result=%s", passed, failed, failed == 0 ? "PASS" : "FAIL");
    }

    private void cleanup() {
        if (world == null) world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        restoreSettings();
        cleanupArenaEntities();
        if (originX != 0 || originZ != 0) {
            for (int x = originX - ARENA_RADIUS; x <= originX + ARENA_RADIUS; ++x) {
                for (int z = originZ - ARENA_RADIUS; z <= originZ + ARENA_RADIUS; ++z) {
                    for (int y = originY - 2; y <= originY + 16; ++y) world.setBlockToAir(x, y, z);
                }
            }
        }
        stage = Stage.IDLE;
    }

    private void restoreSettings() {
        qaChunks.close();
        removeQaPlayerObserver();
        MobConfig.spidersAttackFlies = oldSpiderConfig;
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

    private void clearObstacleWall() {
        for (int z = originZ - 3; z <= originZ + 3; ++z) {
            for (int y = originY; y <= originY + 7; ++y) world.setBlockToAir(originX, y, z);
        }
        for (int x = originX - 3; x <= originX + 3; ++x) {
            for (int z = originZ - 3; z <= originZ + 3; ++z) world.setBlock(x, originY - 1, z, Blocks.stone);
        }
    }

    private void clearDynamicEntities() {
        cleanupArenaEntities();
    }

    private void cleanupArenaEntities() {
        if (world == null || originX == 0 && originZ == 0) return;
        @SuppressWarnings("unchecked")
        List<Entity> entities = world.getEntitiesWithinAABBExcludingEntity(
            null,
            AxisAlignedBB.getBoundingBox(
                originX - ARENA_RADIUS,
                originY - 4,
                originZ - ARENA_RADIUS,
                originX + ARENA_RADIUS,
                originY + 20,
                originZ + ARENA_RADIUS));
        for (Entity entity : entities) {
            if (!(entity instanceof net.minecraft.entity.player.EntityPlayer)) entity.setDead();
        }
    }

    private EntityFly spawnFly(double x, double y, double z, boolean child) {
        EntityFly entity = new EntityFly(world);
        entity.setLocationAndAngles(x + 0.5D, y, z + 0.5D, 0, 0);
        if (child) entity.setGrowingAge(-24000);
        world.spawnEntityInWorld(entity);
        return entity;
    }

    private void setHeld(ItemStack stack) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, stack);
    }

    private void removeQaPlayerObserver() {
        if (player == null) return;
        player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        if (world != null) world.playerEntities.remove(player);
    }

    private int heldSize() {
        return player.getCurrentEquippedItem() == null ? 0 : player.getCurrentEquippedItem().stackSize;
    }

    private List<EntityFly> fliesNear(double x, double y, double z, double radius) {
        @SuppressWarnings("unchecked")
        List<EntityFly> flies = world.getEntitiesWithinAABB(
            EntityFly.class,
            AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius));
        return flies;
    }

    private int countChildren(List<EntityFly> flies) {
        int children = 0;
        for (EntityFly entity : flies) if (entity.isChild()) ++children;
        return children;
    }

    private EntityFly findNamed(List<EntityFly> flies, String name) {
        for (EntityFly entity : flies) if (name.equals(entity.getCustomNameTag())) return entity;
        return null;
    }

    private int countMaggots(double x, double y, double z, double radius) {
        @SuppressWarnings("unchecked")
        List<EntityItem> items = world.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius));
        int count = 0;
        for (EntityItem item : items) {
            if (item.getEntityItem() != null && item.getEntityItem()
                .getItem() == ModItems.MAGGOT) count += item.getEntityItem().stackSize;
        }
        return count;
    }

    private int countExperience(double x, double y, double z, double radius) {
        @SuppressWarnings("unchecked")
        List<EntityXPOrb> orbs = world.getEntitiesWithinAABB(
            EntityXPOrb.class,
            AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius));
        int count = 0;
        for (EntityXPOrb orb : orbs) count += orb.getXpValue();
        return count;
    }

    private double distanceTo(Entity entity, double x, double y, double z) {
        double dx = entity.posX - (x + 0.5D);
        double dy = entity.posY - y;
        double dz = entity.posZ - (z + 0.5D);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private <T extends Entity> T nearest(Class<T> type, double x, double y, double z, double radius) {
        @SuppressWarnings("unchecked")
        List<T> entities = world.getEntitiesWithinAABB(
            type,
            AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius));
        T nearest = null;
        double best = Double.MAX_VALUE;
        for (T entity : entities) {
            double distance = entity.getDistanceSq(x, y, z);
            if (distance < best) {
                best = distance;
                nearest = entity;
            }
        }
        return nearest;
    }

    private String healthOf(EntityLivingBase entity) {
        return entity == null ? "missing" : Float.toString(entity.getHealth());
    }

    private void check(String name, boolean condition, String detail) {
        if (condition) {
            ++passed;
            log("PASS %s :: %s", name, detail);
        } else fail(name, detail);
    }

    private void fail(String name, String detail) {
        ++failed;
        log("FAIL %s :: %s", name, detail);
    }

    private void log(String format, Object... arguments) {
        MobRewind.LOG.info(PREFIX + String.format(Locale.ROOT, format, arguments));
    }
}

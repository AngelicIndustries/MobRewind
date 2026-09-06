package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.orca.OrcaBreakableRegistry;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Debug-only headless integration suite for server-observable Orca behavior. */
public final class OrcaQaCommand extends CommandBase {

    private final QaChunkLease qaChunks = new QaChunkLease();

    private static final String PREFIX = "[OrcaQA] ";
    private static final UUID PLAYER_ID = UUID.fromString("b4dc0044-a276-47a2-9c15-1bcc6aeb92aa");
    private static final int ARENA_X_RADIUS = 26;
    private static final int ARENA_Z_RADIUS = 14;

    private enum Stage {
        IDLE,
        SWIM,
        BREATH,
        BREACH,
        SHORE,
        MIGHT,
        BOAT,
        BEACH,
        COMPLETE
    }

    private Stage stage = Stage.IDLE;
    private WorldServer world;
    private FakePlayer player;
    private EntityOrca orca;
    private int originX;
    private int originY;
    private int originZ;
    private int stageTicks;
    private int passed;
    private int failed;
    private boolean oldMobSpawning;
    private long oldWorldTime;
    private double stageStartDistance;
    private double minimumDistance;
    private double startY;
    private double maximumY;
    private boolean leftWater;
    private boolean returnedToWater;
    private float shoreStartHealth;
    private double shoreStartX;
    private double shoreMaximumX;
    private double shorePreviousX;
    private double shorePreviousZ;
    private float shorePreviousYaw;
    private float shoreMaximumYawChange;
    private int shoreLastYawDirection;
    private int shoreYawReversals;
    private double shoreMaximumTickMovement;

    @Override
    public String getCommandName() {
        return "mobrewind_orcaqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_orcaqa <start|beach|status|cleanup>";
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
        else if ("beach".equalsIgnoreCase(action)) beach(sender);
        else if ("status".equalsIgnoreCase(action)) sender.addChatMessage(
            new ChatComponentText(
                PREFIX + "stage="
                    + stage
                    + " passed="
                    + passed
                    + " failed="
                    + failed
                    + " arena=("
                    + originX
                    + ","
                    + originY
                    + ","
                    + originZ
                    + ")"));
        else if ("cleanup".equalsIgnoreCase(action)) {
            cleanup();
            sender.addChatMessage(new ChatComponentText(PREFIX + "arena and test entities cleaned"));
        } else throw new net.minecraft.command.WrongUsageException(getCommandUsage(sender));
    }

    private void start(ICommandSender sender) {
        if (stage != Stage.IDLE && stage != Stage.COMPLETE) {
            sender.addChatMessage(new ChatComponentText(PREFIX + "already running: " + stage));
            return;
        }
        world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        ChunkCoordinates spawn = world.getSpawnPoint();
        originX = spawn.posX + 176;
        originZ = spawn.posZ + 176;
        // Keep the repeatable fixture below the source Orca's intentional y=127 block-breaking ceiling.
        originY = 80;
        player = new NetworklessQaPlayer(world, new GameProfile(PLAYER_ID, "OrcaQaPlayer"));
        oldMobSpawning = world.getGameRules()
            .getGameRuleBooleanValue("doMobSpawning");
        oldWorldTime = world.getWorldTime();
        world.getGameRules()
            .setOrCreateGameRule("doMobSpawning", "false");
        passed = 0;
        failed = 0;
        cleanupArenaEntities();
        prepareArena();
        installPlayerObserver();
        log("START arena=(%d,%d,%d)", originX, originY, originZ);
        sender.addChatMessage(new ChatComponentText(PREFIX + "started; watch server log for assertions"));
        runImmediateChecks();
        beginSwim();
    }

    private void beach(ICommandSender sender) {
        if (stage != Stage.IDLE && stage != Stage.COMPLETE) {
            sender.addChatMessage(new ChatComponentText(PREFIX + "already running: " + stage));
            return;
        }
        world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        ChunkCoordinates spawn = world.getSpawnPoint();
        originX = spawn.posX + 12;
        originY = 96;
        originZ = spawn.posZ;
        player = null;
        oldMobSpawning = world.getGameRules()
            .getGameRuleBooleanValue("doMobSpawning");
        oldWorldTime = world.getWorldTime();
        world.getGameRules()
            .setOrCreateGameRule("doMobSpawning", "false");
        passed = 0;
        failed = 0;
        cleanupArenaEntities();
        prepareBeach();
        EntityOrca first = spawnOrca(originX + 5, originY + 5, originZ - 5, "OrcaTraceBeach1");
        EntityOrca second = spawnOrca(originX + 11, originY + 5, originZ, "OrcaTraceBeach2");
        EntityOrca third = spawnOrca(originX + 17, originY + 5, originZ + 5, "OrcaTraceBeach3");
        first.rotationYaw = first.renderYawOffset = first.rotationYawHead = 0;
        second.rotationYaw = second.renderYawOffset = second.rotationYawHead = 90;
        third.rotationYaw = third.renderYawOffset = third.rotationYawHead = 180;
        stage = Stage.BEACH;
        stageTicks = 0;
        world.setWorldTime(6000);
        world.getWorldInfo()
            .setRaining(false);
        world.getWorldInfo()
            .setThundering(false);
        log(
            "BEACH arena=(%d,%d,%d) orcas=(%d,%d,%d)",
            originX,
            originY,
            originZ,
            first.getEntityId(),
            second.getEntityId(),
            third.getEntityId());
        sender.addChatMessage(
            new ChatComponentText(PREFIX + "beach ready; /tp " + originX + " " + (originY + 10) + " " + originZ));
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
            if (stage == Stage.SWIM) tickSwim();
            else if (stage == Stage.BREATH) tickBreath();
            else if (stage == Stage.BREACH) tickBreach();
            else if (stage == Stage.SHORE) tickShore();
            else if (stage == Stage.MIGHT) tickMight();
            else if (stage == Stage.BOAT) tickBoat();
        } catch (Throwable throwable) {
            fail("harness_exception", throwable.toString());
            MobRewind.LOG.error(PREFIX + "Unhandled integration-suite exception", throwable);
            finish();
        }
    }

    private void runImmediateChecks() {
        EntityOrca entity = new EntityOrca(world);
        boolean attributes = close(entity.width, 3.75F) && close(entity.height, 1.75F)
            && close(entity.getEyeHeight(), 1)
            && close(entity.getMaxHealth(), 60)
            && close(
                entity.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue(),
                64)
            && close(
                entity.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                    .getBaseValue(),
                0.7D)
            && close(
                entity.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue(),
                1.35D)
            && close(
                entity.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue(),
                10);
        check("dimensions_and_attributes", attributes, "size, eye, health, follow, resistance, movement, attack");
        entity.setGrowingAge(-24000);
        check(
            "baby_collision_scale",
            close(entity.width, 1.875F) && close(entity.height, 0.875F),
            String.format(Locale.ROOT, "size=(%.3f,%.3f)", entity.width, entity.height));
        entity.setGrowingAge(0);
        check("adult_collision_scale_restored", close(entity.width, 3.75F), "width=" + entity.width);
        String[] sounds = entity.getSoundContractForQa();
        check(
            "sound_routing",
            "mobrewind:entity.orca.ambient".equals(sounds[0]) && "mobrewind:entity.orca.hurt".equals(sounds[1])
                && "mobrewind:entity.orca.death".equals(sounds[2]),
            "ambient/hurt/death IDs");
        check(
            "capacity_and_cluster_contract",
            EntityOrca.MAX_AIR == 4800 && EntityOrca.MAX_MOISTNESS == 2400 && entity.getMaxSpawnedInChunk() == 4,
            "air=4800 moisture=2400 cluster=4");
        check(
            "middle_click_pick_result",
            entity.getPickedResult(null) != null && entity.getPickedResult(null)
                .getItem() == ModItems.ORCA_SPAWN_EGG,
            "returns Orca spawn egg");
        check("fresh_natural_despawn_eligible", entity.canDespawnForQa(), "untamed unnamed Orca can despawn");
        check("orcas_might_registered", ModEffects.ORCAS_MIGHT != null, "numeric potion registered");
        testLiquidSpawnEgg();
        testVariantsAndNbt();
        testBreakables();
        testDryOutAndLandHop();
        testAnimatedCombat();
    }

    private void testLiquidSpawnEgg() {
        int x = originX + 20;
        int y = originY + 10;
        int z = originZ;
        world.setBlock(x, y, z, Blocks.water, 0, 2);
        player.setPosition(x + 0.5D, y + 3, z + 0.5D);
        player.rotationYaw = 0;
        player.prevRotationYaw = 0;
        player.rotationPitch = 90;
        player.prevRotationPitch = 90;
        boolean oldCreative = player.capabilities.isCreativeMode;
        player.capabilities.isCreativeMode = false;
        ItemStack egg = new ItemStack(ModItems.ORCA_SPAWN_EGG, 2);
        egg.setStackDisplayName("LiquidEggQa");
        ModItems.ORCA_SPAWN_EGG.onItemRightClick(egg, world, player);

        @SuppressWarnings("unchecked")
        List<EntityOrca> spawned = world.getEntitiesWithinAABB(
            EntityOrca.class,
            AxisAlignedBB.getBoundingBox(x - 2, y - 2, z - 2, x + 3, y + 3, z + 3));
        EntityOrca matching = null;
        for (EntityOrca candidate : spawned) if ("LiquidEggQa".equals(candidate.getCustomNameTag())) {
            matching = candidate;
            break;
        }
        check(
            "spawn_egg_targets_liquid_source",
            matching != null && egg.stackSize == 1 && matching.getMoistness() == EntityOrca.MAX_MOISTNESS,
            "spawned=" + (matching != null) + " stack=" + egg.stackSize);
        if (matching != null) matching.setDead();
        player.capabilities.isCreativeMode = oldCreative;
        player.rotationPitch = 0;
        player.prevRotationPitch = 0;
        world.setBlockToAir(x, y, z);
    }

    private void testVariantsAndNbt() {
        int[][] positions = { { 1, -1 }, { -1, -1 }, { 1, 1 }, { -1, 1 } };
        boolean variants = true;
        for (int expected = 0; expected < positions.length; ++expected) {
            EntityOrca candidate = new EntityOrca(world);
            candidate.setLocationAndAngles(positions[expected][0], originY + 2, positions[expected][1], 0, 0);
            candidate.onSpawnWithEgg(null);
            variants &= candidate.getVariant() == expected && candidate.getAir() == 4800
                && candidate.getMoistness() == 2400;
        }
        check("coordinate_variants_and_spawn_state", variants, "NE/NW/SE/SW plus air/moisture initialized");

        EntityOrca saved = new EntityOrca(world);
        saved.setVariant(3);
        saved.setMoistness(777);
        NBTTagCompound nbt = new NBTTagCompound();
        saved.writeEntityToNBT(nbt);
        EntityOrca loaded = new EntityOrca(world);
        loaded.readEntityFromNBT(nbt);
        check(
            "nbt_round_trip",
            loaded.getVariant() == 3 && loaded.getMoistness() == 777,
            "variant=" + loaded.getVariant() + " moisture=" + loaded.getMoistness());
    }

    private void testBreakables() {
        int y = originY + 3;
        EntityOrca breaker = spawnOrca(originX, y, originZ, "OrcaTrace");
        world.setBlock(originX + 1, y, originZ, Blocks.ice);
        world.setBlock(originX - 1, y, originZ, Blocks.waterlily);
        check(
            "breakable_registry_defaults",
            OrcaBreakableRegistry.isBreakable(world, originX + 1, y, originZ)
                && OrcaBreakableRegistry.isBreakable(world, originX - 1, y, originZ)
                && OrcaBreakableRegistry.isIceReplacement(world, originX + 1, y, originZ),
            "ice and lily pad registered; ice classified for conversion");
        breaker.runBlockBreakForQa();
        check(
            "ice_converts_and_lily_breaks",
            world.getBlock(originX + 1, y, originZ) == Blocks.water && world.isAirBlock(originX - 1, y, originZ),
            "ice->water and lily->air");
        breaker.setDead();
    }

    private void testDryOutAndLandHop() {
        EntityOrca dry = new EntityOrca(world);
        // Keep the synthetic grounded entity outside the water-target scan's vertical range; the live SHORE stage
        // below owns the targeted-return assertion.
        dry.setLocationAndAngles(originX, originY + 20, originZ, 0, 0);
        dry.setMoistness(1);
        dry.onGround = true;
        dry.jumpCooldown = 100;
        dry.rotationPitch = 45;
        dry.motionX = 4;
        dry.motionZ = -3;
        float health = dry.getHealth();
        dry.runDryStateForQa();
        double horizontalSpeed = Math.sqrt(dry.motionX * dry.motionX + dry.motionZ * dry.motionZ);
        double facingX = EntityOrca.shoreHopMotionX(dry.rotationYaw, 1);
        double facingZ = EntityOrca.shoreHopMotionZ(dry.rotationYaw, 1);
        double forwardAlignment = facingX * dry.motionX + facingZ * dry.motionZ;
        check(
            "dry_out_damage_and_land_hop",
            dry.getMoistness() == 0 && dry.getHealth() == health - 1
                && dry.motionY == 0.5D
                && !dry.onGround
                && dry.jumpCooldown == 0
                && dry.rotationPitch == 0
                && Math.abs(dry.rotationYaw) <= 10.0001F
                && horizontalSpeed >= 0.079999D
                && horizontalSpeed <= 0.200001D
                && close(dry.renderYawOffset, dry.rotationYaw)
                && close(dry.rotationYawHead, dry.rotationYaw)
                && close(forwardAlignment, horizontalSpeed),
            "moisture=" + dry.getMoistness()
                + " health="
                + dry.getHealth()
                + " motionY="
                + dry.motionY
                + " yaw="
                + dry.rotationYaw
                + " forwardAlignment="
                + forwardAlignment
                + " horizontalSpeed="
                + horizontalSpeed);

        health = dry.getHealth();
        dry.applyFallForQa(100);
        check("shore_landing_has_no_fall_damage", dry.getHealth() == health, "health=" + dry.getHealth());
    }

    private void testAnimatedCombat() {
        EntityOrca attacker = spawnOrca(originX, originY + 3, originZ, "OrcaTrace");
        EntityPig biteTarget = new EntityPig(world);
        biteTarget.setLocationAndAngles(originX, originY + 3, originZ + 1, 0, 0);
        world.spawnEntityInWorld(biteTarget);
        float biteHealth = biteTarget.getHealth();
        attacker.runAnimatedCombatForQa(EntityOrca.ANIMATION_BITE, 4, biteTarget);
        check(
            "bite_damage_at_tick_four",
            biteTarget.getHealth() == biteHealth - 10,
            "health=" + biteTarget.getHealth());

        EntityPig tailTarget = new EntityPig(world);
        tailTarget.setLocationAndAngles(originX, originY + 3, originZ + 1, 0, 0);
        world.spawnEntityInWorld(tailTarget);
        float tailHealth = tailTarget.getHealth();
        attacker.runAnimatedCombatForQa(EntityOrca.ANIMATION_TAILSWING, 6, tailTarget);
        double knockback = tailTarget.motionX * tailTarget.motionX + tailTarget.motionY * tailTarget.motionY
            + tailTarget.motionZ * tailTarget.motionZ;
        check(
            "tail_damage_and_knockback_at_tick_six",
            tailTarget.getHealth() == tailHealth - 10 && knockback > 0.01D,
            "health=" + tailTarget.getHealth() + " motionSq=" + knockback);
        attacker.setDead();
        biteTarget.setDead();
        tailTarget.setDead();
    }

    private void beginSwim() {
        cleanupArenaEntities();
        stage = Stage.SWIM;
        stageTicks = 0;
        player.setPosition(originX, originY + 10, originZ + 10);
        player.setSprinting(false);
        orca = spawnOrca(originX - 12, originY + 2, originZ, "OrcaTrace");
        double targetX = originX + 12.5D;
        double targetY = originY + 4.5D;
        double targetZ = originZ + 0.5D;
        orca.setQaMoveOverride(targetX, targetY, targetZ, 1);
        stageStartDistance = distanceTo(orca, targetX, targetY, targetZ);
        minimumDistance = stageStartDistance;
        log("STAGE swim orca=%d startDistance=%.3f", orca.getEntityId(), stageStartDistance);
    }

    private void tickSwim() {
        double distance = distanceTo(orca, originX + 12.5D, originY + 4.5D, originZ + 0.5D);
        minimumDistance = Math.min(minimumDistance, distance);
        if (stageTicks < 220 && minimumDistance > 2) return;
        check(
            "direct_3d_swim_reaches_target",
            orca.isEntityAlive() && minimumDistance < 2 && minimumDistance < stageStartDistance - 15,
            String.format(Locale.ROOT, "distance %.3f->%.3f", stageStartDistance, minimumDistance));
        check(
            "swim_retains_air_and_moisture",
            orca.getAir() < 4800 && orca.getAir() > 4500 && orca.getMoistness() == 2400,
            "air=" + orca.getAir() + " moisture=" + orca.getMoistness());
        beginBreath();
    }

    private void beginBreath() {
        cleanupArenaEntities();
        stage = Stage.BREATH;
        stageTicks = 0;
        player.setPosition(originX, originY + 10, originZ + 10);
        orca = spawnOrca(originX, originY + 1, originZ, "OrcaTrace");
        orca.setAir(139);
        startY = orca.posY;
        maximumY = startY;
        log("STAGE breath orca=%d startY=%.3f air=%d", orca.getEntityId(), startY, orca.getAir());
    }

    private void tickBreath() {
        maximumY = Math.max(maximumY, orca.posY);
        if (stageTicks < 240 && orca.getAir() < EntityOrca.MAX_AIR) return;
        check(
            "low_air_orca_surfaces_and_refills",
            orca.isEntityAlive() && orca.getAir() == EntityOrca.MAX_AIR && maximumY > startY + 1.5D,
            String.format(Locale.ROOT, "startY=%.3f maxY=%.3f air=%d", startY, maximumY, orca.getAir()));
        beginBreach();
    }

    private void beginBreach() {
        cleanupArenaEntities();
        stage = Stage.BREACH;
        stageTicks = 0;
        player.setPosition(originX, originY + 10, originZ + 10);
        orca = spawnOrca(originX - 8, originY + 5, originZ, "OrcaTrace");
        orca.forceBreachForQa(1, 0, 1.1F, 160);
        startY = orca.posY;
        maximumY = startY;
        leftWater = false;
        returnedToWater = false;
        log("STAGE breach orca=%d startY=%.3f", orca.getEntityId(), startY);
    }

    private void tickBreach() {
        maximumY = Math.max(maximumY, orca.posY);
        if (!orca.isInWater()) leftWater = true;
        if (leftWater && orca.isInWater()) returnedToWater = true;
        if (stageTicks < 220 && !returnedToWater) return;
        check(
            "breach_arc_leaves_and_reenters_water",
            orca.isEntityAlive() && leftWater && returnedToWater && maximumY > startY + 1.5D,
            String.format(
                Locale.ROOT,
                "startY=%.3f maxY=%.3f left=%s returned=%s",
                startY,
                maximumY,
                leftWater,
                returnedToWater));
        beginShore();
    }

    private void beginShore() {
        cleanupArenaEntities();
        prepareShoreRegression();
        stage = Stage.SHORE;
        stageTicks = 0;
        orca = spawnOrca(originX + 8, originY + 6, originZ, "OrcaTraceShoreRegression");
        // Minecraft yaw -90 faces positive X. Water is to negative X, so this starts exactly backward.
        orca.rotationYaw = -90;
        orca.renderYawOffset = -90;
        orca.rotationYawHead = -90;
        // Keep an incompatible swim target active inland for the entire stage. Before dry-land move-helper
        // isolation, it pulled yaw back toward +X every airborne tick while the shore controller only corrected yaw
        // on landing, producing real server-side reversals. This is intentionally separate from the client-only
        // head-packet interpolation regression covered by EntityOrcaContractTest.
        orca.setQaMoveOverride(originX + 20.5D, originY + 6, originZ + 0.5D, 1);
        shoreStartHealth = orca.getHealth();
        shoreStartX = orca.posX;
        shoreMaximumX = shoreStartX;
        shorePreviousX = orca.posX;
        shorePreviousZ = orca.posZ;
        shorePreviousYaw = orca.rotationYaw;
        shoreMaximumYawChange = 0;
        shoreLastYawDirection = 0;
        shoreYawReversals = 0;
        shoreMaximumTickMovement = 0;
        log(
            "STAGE shore orca=%d start=(%.3f,%.3f,%.3f) yaw=%.1f waterDirection=-X hostileMoveTarget=+X",
            orca.getEntityId(),
            orca.posX,
            orca.posY,
            orca.posZ,
            orca.rotationYaw);
    }

    private void tickShore() {
        double deltaX = orca.posX - shorePreviousX;
        double deltaZ = orca.posZ - shorePreviousZ;
        shoreMaximumTickMovement = Math.max(shoreMaximumTickMovement, Math.sqrt(deltaX * deltaX + deltaZ * deltaZ));
        float yawChange = MathHelper.wrapAngleTo180_float(orca.rotationYaw - shorePreviousYaw);
        shoreMaximumYawChange = Math.max(shoreMaximumYawChange, Math.abs(yawChange));
        if (Math.abs(yawChange) > 0.1F) {
            int direction = yawChange < 0 ? -1 : 1;
            if (shoreLastYawDirection != 0 && direction != shoreLastYawDirection) ++shoreYawReversals;
            shoreLastYawDirection = direction;
        }
        shoreMaximumX = Math.max(shoreMaximumX, orca.posX);
        shorePreviousX = orca.posX;
        shorePreviousZ = orca.posZ;
        shorePreviousYaw = orca.rotationYaw;
        if (stageTicks < 500 && !orca.isWet()) return;

        check(
            "backward_facing_orca_returns_over_uneven_shore",
            orca.isEntityAlive() && orca.isWet()
                && orca.getHealth() == shoreStartHealth
                && shoreMaximumX <= shoreStartX + 2
                && shoreMaximumYawChange <= 20.01F
                && shoreYawReversals == 0
                && shoreMaximumTickMovement <= 0.35D,
            String.format(
                Locale.ROOT,
                "wet=%s health=%.1f->%.1f x(start/max/end)=%.3f/%.3f/%.3f maxYawTick=%.3f yawReversals=%d maxMoveTick=%.3f ticks=%d",
                orca.isWet(),
                shoreStartHealth,
                orca.getHealth(),
                shoreStartX,
                shoreMaximumX,
                orca.posX,
                shoreMaximumYawChange,
                shoreYawReversals,
                shoreMaximumTickMovement,
                stageTicks));
        cleanupArenaEntities();
        prepareArena();
        beginMight();
    }

    private void beginMight() {
        cleanupArenaEntities();
        stage = Stage.MIGHT;
        stageTicks = 0;
        player.setHealth(player.getMaxHealth());
        player.setPosition(originX + 7.5D, originY + 2, originZ + 0.5D);
        player.setSprinting(true);
        player.handleWaterMovement();
        if (ModEffects.ORCAS_MIGHT != null) player.removePotionEffect(ModEffects.ORCAS_MIGHT.id);
        orca = spawnOrca(originX - 7, originY + 2, originZ, "OrcaTrace");
        stageStartDistance = orca.getDistanceSqToEntity(player);
        minimumDistance = stageStartDistance;
        log("STAGE might orca=%d playerInWater=%s", orca.getEntityId(), player.isInWater());
    }

    private void tickMight() {
        player.handleWaterMovement();
        minimumDistance = Math.min(minimumDistance, orca.getDistanceSqToEntity(player));
        boolean hasMight = ModEffects.ORCAS_MIGHT != null && player.isPotionActive(ModEffects.ORCAS_MIGHT);
        if (stageTicks < 240 && !hasMight) return;
        check(
            "sprint_swimmer_follow_and_might",
            hasMight && minimumDistance < stageStartDistance,
            String.format(
                Locale.ROOT,
                "effect=%s distanceSq %.3f->%.3f playerInWater=%s",
                hasMight,
                stageStartDistance,
                minimumDistance,
                player.isInWater()));
        if (hasMight) {
            orca.setAttackTarget(player);
            orca.removeMightForQa();
        }
        check(
            "hostile_orca_removes_might",
            ModEffects.ORCAS_MIGHT == null || !player.isPotionActive(ModEffects.ORCAS_MIGHT),
            "effect removed when player becomes attack target");
        beginBoat();
    }

    private void beginBoat() {
        cleanupArenaEntities();
        stage = Stage.BOAT;
        stageTicks = 0;
        setPlayerMount(null);
        // This stage finds the rider through the nearby boat, so it does not need the observer in the world's
        // player index. Keeping a networkless FakePlayer there makes 1.7's tracker try to send packets when
        // Et Futurum creates a modern boat seat.
        world.playerEntities.remove(player);
        player.setPosition(originX + 1.5D, originY + 2, originZ + 0.5D);
        player.rotationYaw = 0;
        player.moveForward = 1;
        player.moveStrafing = 0;
        player.setSprinting(false);
        // Et Futurum replaces entities whose class is exactly EntityBoat during EntityJoinWorldEvent.
        // A trivial subclass keeps this a vanilla control. BoatQaCommand separately tests actual EFR boats.
        EntityBoat boat = new QaBoat(world, player.posX, player.posY, player.posZ);
        boat.rotationYaw = player.rotationYaw;
        boat.motionZ = 0.08D;
        boolean boatSpawned = world.spawnEntityInWorld(boat);
        setPlayerMount(boat);
        orca = spawnOrca(originX - 3.5D, originY + 2, originZ, "OrcaTrace");
        // Prevent a source-priority random-swim roll from occupying MOVE before this focused boat assertion starts.
        orca.enableQaBoatTest();
        log(
            "BOAT fixture boat=%d spawned=%s dead=%s rider=%s riderInput=(%.1f,%.1f)",
            boat.getEntityId(),
            boatSpawned,
            boat.isDead,
            boat.riddenByEntity == null ? "none"
                : boat.riddenByEntity.getClass()
                    .getName(),
            player.moveStrafing,
            player.moveForward);
        stageStartDistance = orca.getDistanceSqToEntity(player);
        minimumDistance = stageStartDistance;
        log(
            "STAGE boat orca=%d startDistanceSq=%.3f mounted=%s",
            orca.getEntityId(),
            stageStartDistance,
            player.ridingEntity instanceof EntityBoat);
    }

    private void tickBoat() {
        player.moveForward = 1;
        minimumDistance = Math.min(minimumDistance, orca.getDistanceSqToEntity(player));
        if (stageTicks < 160 && minimumDistance > 16) return;
        check(
            "moving_boat_follow_goal_closes_distance",
            orca.isEntityAlive() && player.ridingEntity instanceof EntityBoat
                && minimumDistance < 16
                && minimumDistance < stageStartDistance - 4,
            String.format(Locale.ROOT, "distanceSq %.3f->%.3f", stageStartDistance, minimumDistance));
        finish();
    }

    private EntityOrca spawnOrca(double x, double y, double z, String name) {
        EntityOrca entity = new EntityOrca(world);
        entity.setLocationAndAngles(x + 0.5D, y, z + 0.5D, 0, 0);
        entity.setCustomNameTag(name);
        entity.onSpawnWithEgg(null);
        world.spawnEntityInWorld(entity);
        return entity;
    }

    private void prepareArena() {
        qaChunks.around(world, originX, originZ);
        for (int x = originX - ARENA_X_RADIUS; x <= originX + ARENA_X_RADIUS; ++x) {
            for (int z = originZ - ARENA_Z_RADIUS; z <= originZ + ARENA_Z_RADIUS; ++z) {
                for (int y = originY - 2; y <= originY + 24; ++y) world.setBlockToAir(x, y, z);
                world.setBlock(x, originY - 1, z, Blocks.stone);
                for (int y = originY; y <= originY + 5; ++y) world.setBlock(x, y, z, Blocks.water, 0, 2);
            }
        }
        world.setWorldTime(6000);
        world.getWorldInfo()
            .setRaining(false);
        world.getWorldInfo()
            .setThundering(false);
    }

    private void prepareShoreRegression() {
        prepareArena();
        // Replace the positive-X half with a level beach, then put a one-block ridge directly between the Orca
        // and the water. This catches both the old aimless inland hopping and collision repeatedly cancelling the
        // first forward frame of every hop.
        for (int x = originX; x <= originX + ARENA_X_RADIUS; ++x) {
            for (int z = originZ - ARENA_Z_RADIUS; z <= originZ + ARENA_Z_RADIUS; ++z) {
                for (int y = originY; y <= originY + 5; ++y) world.setBlock(x, y, z, Blocks.stone);
                world.setBlock(x, originY + 5, z, Blocks.sand);
            }
        }
        for (int z = originZ - 4; z <= originZ + 4; ++z) {
            world.setBlock(originX + 4, originY + 6, z, Blocks.sand);
        }
    }

    private void prepareBeach() {
        for (int x = originX - ARENA_X_RADIUS; x <= originX + ARENA_X_RADIUS; ++x) {
            for (int z = originZ - ARENA_Z_RADIUS; z <= originZ + ARENA_Z_RADIUS; ++z) {
                for (int y = originY - 2; y <= originY + 24; ++y) world.setBlockToAir(x, y, z);
                if (x < originX) {
                    world.setBlock(x, originY - 1, z, Blocks.stone);
                    for (int y = originY; y <= originY + 4; ++y) world.setBlock(x, y, z, Blocks.water, 0, 2);
                } else {
                    for (int y = originY - 1; y <= originY + 3; ++y) world.setBlock(x, y, z, Blocks.stone);
                    world.setBlock(x, originY + 4, z, Blocks.sand);
                }
            }
        }
    }

    private void installPlayerObserver() {
        player.setPosition(originX, originY + 10, originZ + 10);
        if (!world.playerEntities.contains(player)) world.playerEntities.add(player);
    }

    private void cleanup() {
        if (world == null) world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        restoreSettings();
        clearArena();
        stage = Stage.IDLE;
    }

    private void finish() {
        restoreSettings();
        clearArena();
        stage = Stage.COMPLETE;
        log("SUMMARY passed=%d failed=%d result=%s", passed, failed, failed == 0 ? "PASS" : "FAIL");
    }

    private void restoreSettings() {
        qaChunks.close();
        if (player != null) {
            player.moveForward = 0;
            player.moveStrafing = 0;
            setPlayerMount(null);
        }
        if (player != null && world != null) world.playerEntities.remove(player);
        if (world != null) {
            world.setWorldTime(oldWorldTime);
            world.getGameRules()
                .setOrCreateGameRule("doMobSpawning", oldMobSpawning ? "true" : "false");
        }
    }

    private void clearArena() {
        cleanupArenaEntities();
        if (world == null || originX == 0 && originZ == 0) return;
        for (int x = originX - ARENA_X_RADIUS; x <= originX + ARENA_X_RADIUS; ++x)
            for (int z = originZ - ARENA_Z_RADIUS; z <= originZ + ARENA_Z_RADIUS; ++z)
                for (int y = originY - 2; y <= originY + 24; ++y) world.setBlockToAir(x, y, z);
    }

    private void cleanupArenaEntities() {
        if (world == null || originX == 0 && originZ == 0) return;
        @SuppressWarnings("unchecked")
        List<Entity> entities = world.getEntitiesWithinAABBExcludingEntity(
            null,
            AxisAlignedBB.getBoundingBox(
                originX - ARENA_X_RADIUS,
                0,
                originZ - ARENA_Z_RADIUS,
                originX + ARENA_X_RADIUS,
                256,
                originZ + ARENA_Z_RADIUS));
        for (Entity entity : entities) if (!(entity instanceof EntityPlayer)) entity.setDead();
    }

    private void setPlayerMount(Entity mount) {
        if (player == null) return;
        if (player.ridingEntity != null && player.ridingEntity.riddenByEntity == player)
            player.ridingEntity.riddenByEntity = null;
        player.ridingEntity = mount;
        if (mount != null) mount.riddenByEntity = player;
    }

    private void check(String name, boolean condition, String details) {
        if (condition) {
            ++passed;
            log("PASS %s: %s", name, details);
        } else fail(name, details);
    }

    private void fail(String name, String details) {
        ++failed;
        log("FAIL %s: %s", name, details);
    }

    private static double distanceTo(Entity entity, double x, double y, double z) {
        double dx = entity.posX - x;
        double dy = entity.posY - y;
        double dz = entity.posZ - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static boolean close(double value, double expected) {
        return Math.abs(value - expected) < 1.0E-5D;
    }

    private static void log(String format, Object... parameters) {
        MobRewind.LOG.info(PREFIX + String.format(Locale.ROOT, format, parameters));
    }

    /** FakePlayer's vanilla MP callbacks assume a network handler; this headless observer deliberately has none. */
    private static final class NetworklessQaPlayer extends FakePlayer {

        NetworklessQaPlayer(WorldServer world, GameProfile profile) {
            super(world, profile);
        }

        @Override
        protected void onNewPotionEffect(PotionEffect effect) {
            // Orca's Might intentionally has no 1.7 attribute modifier; the active-effect map is already updated.
        }

        @Override
        protected void onChangedPotionEffect(PotionEffect effect, boolean reapplyAttributes) {}

        @Override
        protected void onFinishedPotionEffect(PotionEffect effect) {}
    }

    private static final class QaBoat extends EntityBoat {

        QaBoat(WorldServer world, double x, double y, double z) {
            super(world, x, y, z);
        }
    }
}

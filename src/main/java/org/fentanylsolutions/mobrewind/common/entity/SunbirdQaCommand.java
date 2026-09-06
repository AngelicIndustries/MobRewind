package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.sunbird.SunbirdScorchTargetRegistry;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Debug-only headless integration suite for server-observable Sunbird behavior. */
public final class SunbirdQaCommand extends CommandBase {

    private final QaChunkLease qaChunks = new QaChunkLease();

    private static final String PREFIX = "[SunbirdQA] ";
    private static final UUID PLAYER_ID = UUID.fromString("48f5bbf2-0bd1-4d3a-a6f2-e32d08ab2f01");
    private static final int ARENA_RADIUS = 20;
    private static final int ARENA_SPAWN_OFFSET = 96;

    private enum Stage {
        IDLE,
        DIRECT_FLIGHT,
        HIT_RECOVERY,
        PLAYER_HIT_PROBE,
        SCORCH,
        BEACON,
        COMPLETE
    }

    private Stage stage = Stage.IDLE;
    private WorldServer world;
    private FakePlayer player;
    private EntitySunbird sunbird;
    private EntityZombie zombie;
    private int originX;
    private int originY;
    private int originZ;
    private int stageTicks;
    private int passed;
    private int failed;

    private double targetX;
    private double targetY;
    private double targetZ;
    private double startDistance;
    private double minimumDistance;
    private double previousX;
    private double previousY;
    private double previousZ;
    private float previousYaw;
    private double maximumTickMovement;
    private float maximumYawChange;
    private boolean travelAndBodyYawAligned;
    private boolean hitAccepted;
    private boolean hitKnockbackOpposedFlight;
    private float hitMaximumYawChange;
    private int hitYawReversals;
    private float previousHitYawDelta;
    private int hitMotionReversals;
    private double previousHitMotionX;

    private EntityPlayerMP probePlayer;
    private EntitySunbird probeSunbird;
    private boolean probeHitAccepted;
    private double probePreviousX;
    private double probePreviousY;
    private double probePreviousZ;
    private float probePreviousYaw;
    private double probeMaximumTickMovement;
    private float probeMaximumYawChange;
    private int probeHorizontalCollisionTicks;
    private int probeVerticalCollisionTicks;

    private int scorchStartTick;
    private float maximumScorchProgress;
    private boolean scorchFireSeen;

    private int beaconX;
    private int beaconY;
    private int beaconZ;
    private boolean activeBeaconSeen;
    private boolean beaconFound;
    private boolean orbitTargetSeen;
    private boolean beaconBroken;
    private int beaconBrokenTick;

    @Override
    public String getCommandName() {
        return "mobrewind_sunbirdqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_sunbirdqa <start|hitprobe <player>|status|cleanup>";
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
        else if ("hitprobe".equalsIgnoreCase(action)) {
            if (arguments.length < 2) throw new net.minecraft.command.WrongUsageException(getCommandUsage(sender));
            startPlayerHitProbe(sender, getPlayer(sender, arguments[1]));
        } else if ("status".equalsIgnoreCase(action)) sender.addChatMessage(
            new ChatComponentText(
                PREFIX + "stage=" + stage + " passed=" + passed + " failed=" + failed + " ticks=" + stageTicks));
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
        cleanupPlayerHitProbe();
        ChunkCoordinates spawn = world.getSpawnPoint();
        originX = spawn.posX + ARENA_SPAWN_OFFSET;
        originY = 180;
        originZ = spawn.posZ + ARENA_SPAWN_OFFSET;
        player = new NetworklessQaPlayer(world, new GameProfile(PLAYER_ID, "SunbirdQaPlayer"));
        player.setPosition(originX, originY + 10, originZ);
        if (!world.playerEntities.contains(player)) world.playerEntities.add(player);
        passed = 0;
        failed = 0;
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
            if (stage == Stage.DIRECT_FLIGHT) tickDirectFlight();
            else if (stage == Stage.HIT_RECOVERY) tickHitRecovery();
            else if (stage == Stage.PLAYER_HIT_PROBE) tickPlayerHitProbe();
            else if (stage == Stage.SCORCH) tickScorch();
            else if (stage == Stage.BEACON) tickBeacon();
        } catch (Throwable throwable) {
            fail("harness_exception", throwable.toString());
            MobRewind.LOG.error(PREFIX + "Unhandled integration-suite exception", throwable);
            finish();
        }
    }

    private void runImmediateChecks() {
        testEntityContract();
        testEffectsAndDamage();
        testScorchRegistry();
        testNbt();
        testSpawnEgg();
    }

    private void testEntityContract() {
        EntitySunbird entity = new EntitySunbird(world);
        boolean attributes = close(entity.width, 2.75F) && close(entity.height, 1.5F)
            && close(entity.getEyeHeight(), 0.75F)
            && close(entity.getMaxHealth(), 20)
            && close(
                entity.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue(),
                64)
            && close(
                entity.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue(),
                2)
            && close(
                entity.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue(),
                1);
        check("dimensions_and_attributes", attributes, "size, eye, health, follow, attack, movement");
        entity.setGrowingAge(-24000);
        check(
            "baby_collision_scale",
            close(entity.width, 1.375F) && close(entity.height, 0.75F),
            String.format(Locale.ROOT, "size=(%.3f,%.3f)", entity.width, entity.height));
        entity.setGrowingAge(0);
        String[] sounds = entity.getSoundContractForQa();
        check(
            "sound_routing",
            "mobrewind:entity.sunbird.ambient".equals(sounds[0]) && "mobrewind:entity.sunbird.hurt".equals(sounds[1])
                && sounds[1].equals(sounds[2]),
            "ambient plus shared hurt/death sound");
        float health = entity.getHealth();
        entity.applyFallForQa(100);
        check(
            "flight_physics_contract",
            entity.isImmuneToFire() && entity.getHealth() == health && entity.getBrightness(0) == 1,
            "fire immune, no fall damage, full brightness");
        check(
            "solitary_unbreedable_contract",
            entity.getMaxSpawnedInChunk() == 1 && !entity.isBreedingItem(new ItemStack(Items.wheat))
                && entity.createChild(entity) == null,
            "cluster=1, no food, no offspring");
        ItemStack picked = entity.getPickedResult(null);
        check(
            "middle_click_pick_result",
            picked != null && picked.getItem() == ModItems.SUNBIRD_SPAWN_EGG,
            "returns Sunbird spawn egg");
    }

    private void testEffectsAndDamage() {
        check(
            "effects_registered",
            ModEffects.SUNBIRD_BLESSING != null && ModEffects.SUNBIRD_CURSE != null
                && ModEffects.SUNBIRD_BLESSING.id != ModEffects.SUNBIRD_CURSE.id,
            "blessing and curse occupy distinct IDs");

        clearSunbirdEffects();
        EntitySunbird aura = new EntitySunbird(world);
        boolean firstBless = aura.blessPlayerForQa(player);
        PotionEffect blessing = player.getActivePotionEffect(ModEffects.SUNBIRD_BLESSING);
        boolean secondBless = aura.blessPlayerForQa(player);
        check(
            "blessing_guard_and_duration",
            firstBless && !secondBless && blessing != null && blessing.getDuration() == EntitySunbird.BLESSING_DURATION,
            "first application=600 ticks; active effect is not refreshed");

        player.onGround = false;
        player.setSneaking(false);
        player.motionY = -1;
        player.fallDistance = 12;
        ModEffects.SUNBIRD_BLESSING.performEffect(player, 0);
        check(
            "blessing_fall_physics",
            close(player.motionY, -0.6D) && player.fallDistance == 0,
            "falling velocity multiplied by 0.6 and fall distance cleared");

        clearSunbirdEffects();
        player.capabilities.isCreativeMode = false;
        player.capabilities.isFlying = false;
        player.onGround = false;
        player.motionY = 0;
        ModEffects.SUNBIRD_CURSE.performEffect(player, 0);
        boolean survivalFall = close(player.motionY, -0.2D);
        player.capabilities.isCreativeMode = true;
        player.capabilities.isFlying = true;
        player.motionY = 0;
        ModEffects.SUNBIRD_CURSE.performEffect(player, 0);
        check(
            "curse_fall_physics",
            survivalFall && close(player.motionY, 0),
            "survival pulled down by 0.2; flying creative exempt");
        player.capabilities.isCreativeMode = false;
        player.capabilities.isFlying = false;

        clearSunbirdEffects();
        player.addPotionEffect(new PotionEffect(ModEffects.SUNBIRD_BLESSING.id, 600));
        EntitySunbird victim = new EntitySunbird(world);
        boolean accepted = victim.attackEntityFrom(DamageSource.causePlayerDamage(player), 1);
        PotionEffect curse = player.getActivePotionEffect(ModEffects.SUNBIRD_CURSE);
        check(
            "attacking_converts_blessing_to_curse",
            accepted && !player.isPotionActive(ModEffects.SUNBIRD_BLESSING)
                && curse != null
                && curse.getDuration() == EntitySunbird.CURSE_DURATION,
            "accepted living-attacker damage grants 600-tick curse");
        clearSunbirdEffects();
        player.onGround = true;
    }

    private void testScorchRegistry() {
        EntityZombie zombieTarget = new EntityZombie(world);
        EntityZombie villagerZombie = new EntityZombie(world);
        villagerZombie.setVillager(true);
        check(
            "scorch_target_defaults",
            SunbirdScorchTargetRegistry.isTarget(zombieTarget)
                && SunbirdScorchTargetRegistry.isTarget(new EntitySkeleton(world))
                && SunbirdScorchTargetRegistry.isTarget(new EntityWither(world))
                && !SunbirdScorchTargetRegistry.isTarget(villagerZombie)
                && !SunbirdScorchTargetRegistry.isTarget(new EntityCreeper(world)),
            "zombies/skeletons/wither included; villager zombies/creepers excluded");
    }

    private void testNbt() {
        EntitySunbird saved = new EntitySunbird(world);
        saved.setBeaconPosForQa(new ChunkCoordinates(12, 34, 56));
        NBTTagCompound nbt = new NBTTagCompound();
        saved.writeEntityToNBT(nbt);
        EntitySunbird loaded = new EntitySunbird(world);
        loaded.readEntityFromNBT(nbt);
        ChunkCoordinates beacon = loaded.getBeaconPosForQa();
        check(
            "beacon_nbt_round_trip",
            beacon != null && beacon.posX == 12 && beacon.posY == 34 && beacon.posZ == 56,
            "BeaconPosX/Y/Z restored");
    }

    private void testSpawnEgg() {
        int x = originX - 18;
        int y = originY;
        int z = originZ - 18;
        world.setBlock(x, y - 1, z, Blocks.stone);
        ItemStack egg = new ItemStack(ModItems.SUNBIRD_SPAWN_EGG, 2);
        egg.setStackDisplayName("SunbirdEggQa");
        boolean used = ModItems.SUNBIRD_SPAWN_EGG.onItemUse(egg, player, world, x, y - 1, z, 1, 0.5F, 1, 0.5F);
        @SuppressWarnings("unchecked")
        List<EntitySunbird> spawned = world.getEntitiesWithinAABB(
            EntitySunbird.class,
            AxisAlignedBB.getBoundingBox(x - 3, y - 2, z - 3, x + 4, y + 4, z + 4));
        EntitySunbird matching = null;
        for (EntitySunbird candidate : spawned) if ("SunbirdEggQa".equals(candidate.getCustomNameTag())) {
            matching = candidate;
            break;
        }
        check(
            "spawn_egg_surface_and_name",
            used && matching != null
                && egg.stackSize == 1
                && world.getCollidingBoundingBoxes(matching, matching.boundingBox)
                    .isEmpty(),
            "top-face spawn succeeds clear of terrain, consumes one, and transfers display name");
        if (matching != null) matching.setDead();
        world.setBlockToAir(x, y - 1, z);

        int wallX = x + 8;
        world.setBlock(wallX, y, z, Blocks.stone);
        world.setBlock(wallX + 2, y, z, Blocks.stone);
        ItemStack sideEgg = new ItemStack(ModItems.SUNBIRD_SPAWN_EGG, 2);
        sideEgg.setStackDisplayName("SunbirdCollisionQa");
        boolean sideUsed = ModItems.SUNBIRD_SPAWN_EGG.onItemUse(sideEgg, player, world, wallX, y, z, 5, 1, 0.5F, 0.5F);
        @SuppressWarnings("unchecked")
        List<EntitySunbird> sideSpawned = world.getEntitiesWithinAABB(
            EntitySunbird.class,
            AxisAlignedBB.getBoundingBox(wallX - 4, y - 2, z - 5, wallX + 9, y + 20, z + 6));
        EntitySunbird recovered = null;
        for (EntitySunbird candidate : sideSpawned) if ("SunbirdCollisionQa".equals(candidate.getCustomNameTag())) {
            recovered = candidate;
            break;
        }
        check(
            "spawn_egg_blocked_side_recovery",
            sideUsed && recovered != null
                && sideEgg.stackSize == 1
                && world.getCollidingBoundingBoxes(recovered, recovered.boundingBox)
                    .isEmpty(),
            recovered == null ? "no Sunbird spawned" : String.format(Locale.ROOT, "clear posY=%.3f", recovered.posY));
        if (recovered != null) recovered.setDead();
        world.setBlockToAir(wallX, y, z);
        world.setBlockToAir(wallX + 2, y, z);
    }

    private void beginDirectFlight() {
        cleanupArenaEntities();
        stage = Stage.DIRECT_FLIGHT;
        stageTicks = 0;
        sunbird = spawnSunbird(originX - 15.5D, originY + 10, originZ + 0.5D, "SunbirdTraceQaFlight");
        sunbird.rotationYaw = -90;
        sunbird.renderYawOffset = -90;
        sunbird.rotationYawHead = -90;
        targetX = originX + 15.5D;
        targetY = originY + 22;
        targetZ = originZ + 0.5D;
        sunbird.enableMoveOverrideForQa(targetX, targetY, targetZ, 1);
        startDistance = distanceTo(sunbird, targetX, targetY, targetZ);
        minimumDistance = startDistance;
        previousX = sunbird.posX;
        previousY = sunbird.posY;
        previousZ = sunbird.posZ;
        previousYaw = sunbird.rotationYaw;
        maximumTickMovement = 0;
        maximumYawChange = 0;
        travelAndBodyYawAligned = true;
        log("STAGE direct_flight bird=%d startDistance=%.3f", sunbird.getEntityId(), startDistance);
    }

    private void tickDirectFlight() {
        double dx = sunbird.posX - previousX;
        double dy = sunbird.posY - previousY;
        double dz = sunbird.posZ - previousZ;
        maximumTickMovement = Math.max(maximumTickMovement, Math.sqrt(dx * dx + dy * dy + dz * dz));
        float yawChange = Math.abs(MathHelper.wrapAngleTo180_float(sunbird.rotationYaw - previousYaw));
        maximumYawChange = Math.max(maximumYawChange, yawChange);
        travelAndBodyYawAligned &= Math
            .abs(MathHelper.wrapAngleTo180_float(sunbird.rotationYaw - sunbird.renderYawOffset)) < 0.01F;
        minimumDistance = Math.min(minimumDistance, distanceTo(sunbird, targetX, targetY, targetZ));
        previousX = sunbird.posX;
        previousY = sunbird.posY;
        previousZ = sunbird.posZ;
        previousYaw = sunbird.rotationYaw;
        if (stageTicks < 220 && minimumDistance > 2.5D) return;
        check(
            "direct_3d_flight_reaches_target",
            sunbird.isEntityAlive() && minimumDistance <= 2.5D && minimumDistance < startDistance - 20,
            String.format(Locale.ROOT, "distance %.3f->%.3f", startDistance, minimumDistance));
        check(
            "flight_has_bounded_motion_and_single_body_yaw_writer",
            maximumTickMovement < 0.8D && maximumYawChange < 0.1F && travelAndBodyYawAligned,
            String.format(
                Locale.ROOT,
                "maxMoveTick=%.3f maxYawTick=%.3f travelBodyAligned=%s",
                maximumTickMovement,
                maximumYawChange,
                travelAndBodyYawAligned));
        beginHitRecovery();
    }

    private void beginHitRecovery() {
        cleanupArenaEntities();
        stage = Stage.HIT_RECOVERY;
        stageTicks = 0;
        sunbird = spawnSunbird(originX - 12.5D, originY + 10, originZ + 0.5D, "SunbirdTraceQaHit");
        sunbird.rotationYaw = -90;
        sunbird.renderYawOffset = -90;
        sunbird.rotationYawHead = -90;
        targetX = originX + 15.5D;
        targetY = sunbird.posY;
        targetZ = sunbird.posZ;
        sunbird.enableMoveOverrideForQa(targetX, targetY, targetZ, 1);
        hitAccepted = false;
        hitKnockbackOpposedFlight = false;
        hitMaximumYawChange = 0;
        hitYawReversals = 0;
        previousHitYawDelta = 0;
        hitMotionReversals = 0;
        previousHitMotionX = 0;
        previousYaw = sunbird.rotationYaw;
        log("STAGE hit_recovery bird=%d", sunbird.getEntityId());
    }

    private void tickHitRecovery() {
        if (stageTicks == 20) {
            player.setPosition(sunbird.posX + 2, sunbird.posY, sunbird.posZ);
            hitAccepted = sunbird.attackEntityFrom(DamageSource.causePlayerDamage(player), 1);
            hitKnockbackOpposedFlight = sunbird.motionX < -0.01D;
            previousHitMotionX = sunbird.motionX;
            previousYaw = sunbird.rotationYaw;
            log(
                "HIT accepted=%s motion=(%.5f,%.5f,%.5f) yaw=%.3f",
                hitAccepted,
                sunbird.motionX,
                sunbird.motionY,
                sunbird.motionZ,
                sunbird.rotationYaw);
            return;
        }
        if (stageTicks > 20) {
            float yawDelta = MathHelper.wrapAngleTo180_float(sunbird.rotationYaw - previousYaw);
            hitMaximumYawChange = Math.max(hitMaximumYawChange, Math.abs(yawDelta));
            if (Math.abs(yawDelta) > 0.5F && Math.abs(previousHitYawDelta) > 0.5F
                && Math.signum(yawDelta) != Math.signum(previousHitYawDelta)) ++hitYawReversals;
            if (Math.abs(sunbird.motionX) > 0.01D && Math.abs(previousHitMotionX) > 0.01D
                && Math.signum(sunbird.motionX) != Math.signum(previousHitMotionX)) ++hitMotionReversals;
            if (Math.abs(yawDelta) > 0.5F) previousHitYawDelta = yawDelta;
            if (Math.abs(sunbird.motionX) > 0.01D) previousHitMotionX = sunbird.motionX;
            previousYaw = sunbird.rotationYaw;
        }
        if (stageTicks < 80) return;
        check(
            "hit_knockback_recovers_without_body_yaw_snap",
            hitAccepted && hitKnockbackOpposedFlight
                && hitMaximumYawChange < 1
                && hitYawReversals == 0
                && hitMotionReversals == 1
                && sunbird.motionX > 0,
            String.format(
                Locale.ROOT,
                "opposed=%s maxYawTick=%.3f yawReversals=%d motionReversals=%d finalMotion=(%.5f,%.5f,%.5f)",
                hitKnockbackOpposedFlight,
                hitMaximumYawChange,
                hitYawReversals,
                hitMotionReversals,
                sunbird.motionX,
                sunbird.motionY,
                sunbird.motionZ));
        beginScorch();
    }

    private void startPlayerHitProbe(ICommandSender sender, EntityPlayerMP target) {
        if (stage != Stage.IDLE && stage != Stage.COMPLETE) {
            sender.addChatMessage(new ChatComponentText(PREFIX + "already running: " + stage));
            return;
        }
        cleanupPlayerHitProbe();
        WorldServer probeWorld = (WorldServer) target.worldObj;
        double yawRadians = Math.toRadians(target.rotationYaw);
        double forwardX = -Math.sin(yawRadians);
        double forwardZ = Math.cos(yawRadians);
        double x = target.posX + forwardX * 5;
        double y = target.posY + 3;
        double z = target.posZ + forwardZ * 5;

        probePlayer = target;
        probeSunbird = new EntitySunbird(probeWorld);
        probeSunbird.setLocationAndAngles(x, y, z, target.rotationYaw, 0);
        probeSunbird.setCustomNameTag("SunbirdHitProbe");
        probeSunbird.onSpawnWithEgg(null);
        probeSunbird.resolveInitialBlockCollision();
        probeSunbird.rotationYaw = target.rotationYaw;
        probeSunbird.prevRotationYaw = target.rotationYaw;
        probeSunbird.renderYawOffset = target.rotationYaw;
        probeSunbird.prevRenderYawOffset = target.rotationYaw;
        probeSunbird.rotationYawHead = target.rotationYaw;
        probeSunbird.prevRotationYawHead = target.rotationYaw;
        probeSunbird.enableMoveOverrideForQa(
            probeSunbird.posX + forwardX * 15,
            probeSunbird.posY + 1,
            probeSunbird.posZ + forwardZ * 15,
            1);
        if (!probeWorld.spawnEntityInWorld(probeSunbird)) {
            sender.addChatMessage(new ChatComponentText(PREFIX + "could not spawn the hit-probe bird"));
            cleanupPlayerHitProbe();
            return;
        }

        stage = Stage.PLAYER_HIT_PROBE;
        stageTicks = 0;
        probeHitAccepted = false;
        probePreviousX = probeSunbird.posX;
        probePreviousY = probeSunbird.posY;
        probePreviousZ = probeSunbird.posZ;
        probePreviousYaw = probeSunbird.rotationYaw;
        probeMaximumTickMovement = 0;
        probeMaximumYawChange = 0;
        probeHorizontalCollisionTicks = 0;
        probeVerticalCollisionTicks = 0;
        log(
            "PLAYER_HIT_PROBE_START player=%s playerId=%d bird=%d dimension=%d pos=(%.5f,%.5f,%.5f) yaw=%.3f",
            target.getCommandSenderName(),
            target.getEntityId(),
            probeSunbird.getEntityId(),
            target.dimension,
            probeSunbird.posX,
            probeSunbird.posY,
            probeSunbird.posZ,
            probeSunbird.rotationYaw);
        sender.addChatMessage(
            new ChatComponentText(PREFIX + "spawned SunbirdHitProbe; server will hit it in one second"));
    }

    private void tickPlayerHitProbe() {
        if (probePlayer == null || probePlayer.isDead || probeSunbird == null || probeSunbird.isDead) {
            log(
                "PLAYER_HIT_PROBE_ABORT tick=%d playerAlive=%s birdAlive=%s",
                stageTicks,
                probePlayer != null && !probePlayer.isDead,
                probeSunbird != null && !probeSunbird.isDead);
            stage = Stage.COMPLETE;
            return;
        }
        if (probePlayer.worldObj != probeSunbird.worldObj) {
            log("PLAYER_HIT_PROBE_ABORT tick=%d reason=dimension_changed", stageTicks);
            stage = Stage.COMPLETE;
            return;
        }
        if (stageTicks == 20) {
            probePlayer.swingItem();
            probeHitAccepted = probeSunbird.attackEntityFrom(DamageSource.causePlayerDamage(probePlayer), 1);
            probePreviousX = probeSunbird.posX;
            probePreviousY = probeSunbird.posY;
            probePreviousZ = probeSunbird.posZ;
            probePreviousYaw = probeSunbird.rotationYaw;
            log(
                "PLAYER_HIT_PROBE_DAMAGE accepted=%s playerPos=(%.5f,%.5f,%.5f) birdPos=(%.5f,%.5f,%.5f) motion=(%.5f,%.5f,%.5f) yaw=%.3f",
                probeHitAccepted,
                probePlayer.posX,
                probePlayer.posY,
                probePlayer.posZ,
                probeSunbird.posX,
                probeSunbird.posY,
                probeSunbird.posZ,
                probeSunbird.motionX,
                probeSunbird.motionY,
                probeSunbird.motionZ,
                probeSunbird.rotationYaw);
            return;
        }
        if (stageTicks > 20) {
            double dx = probeSunbird.posX - probePreviousX;
            double dy = probeSunbird.posY - probePreviousY;
            double dz = probeSunbird.posZ - probePreviousZ;
            probeMaximumTickMovement = Math.max(probeMaximumTickMovement, Math.sqrt(dx * dx + dy * dy + dz * dz));
            probeMaximumYawChange = Math.max(
                probeMaximumYawChange,
                Math.abs(MathHelper.wrapAngleTo180_float(probeSunbird.rotationYaw - probePreviousYaw)));
            if (probeSunbird.isCollidedHorizontally) ++probeHorizontalCollisionTicks;
            if (probeSunbird.isCollidedVertically) ++probeVerticalCollisionTicks;
            probePreviousX = probeSunbird.posX;
            probePreviousY = probeSunbird.posY;
            probePreviousZ = probeSunbird.posZ;
            probePreviousYaw = probeSunbird.rotationYaw;
        }
        if (stageTicks < 140) return;
        log(
            "PLAYER_HIT_PROBE_RESULT accepted=%s maxMoveTick=%.5f maxYawTick=%.3f collisionTicks=(horizontal=%d,vertical=%d) finalPos=(%.5f,%.5f,%.5f) finalMotion=(%.5f,%.5f,%.5f) finalYaw=%.3f",
            probeHitAccepted,
            probeMaximumTickMovement,
            probeMaximumYawChange,
            probeHorizontalCollisionTicks,
            probeVerticalCollisionTicks,
            probeSunbird.posX,
            probeSunbird.posY,
            probeSunbird.posZ,
            probeSunbird.motionX,
            probeSunbird.motionY,
            probeSunbird.motionZ,
            probeSunbird.rotationYaw);
        stage = Stage.COMPLETE;
    }

    private void beginScorch() {
        cleanupArenaEntities();
        stage = Stage.SCORCH;
        stageTicks = 0;
        sunbird = spawnSunbird(originX + 0.5D, originY + 10, originZ + 0.5D, "SunbirdTraceQaScorch");
        sunbird.enableMoveOverrideForQa(sunbird.posX, sunbird.posY, sunbird.posZ, 1);
        int cageX = originX + 4;
        int cageZ = originZ;
        for (int x = cageX - 2; x <= cageX + 2; ++x) {
            for (int z = cageZ - 2; z <= cageZ + 2; ++z) {
                world.setBlock(x, originY - 1, z, Blocks.stone);
                world.setBlock(x, originY + 4, z, Blocks.stone);
                if (x == cageX - 2 || x == cageX + 2 || z == cageZ - 2 || z == cageZ + 2)
                    for (int y = originY; y <= originY + 3; ++y) world.setBlock(x, y, z, Blocks.stone);
            }
        }
        zombie = new EntityZombie(world);
        zombie.setLocationAndAngles(cageX + 0.5D, originY, cageZ + 0.5D, 0, 0);
        zombie.setCustomNameTag("SunbirdQaScorchTarget");
        world.spawnEntityInWorld(zombie);
        scorchStartTick = -1;
        maximumScorchProgress = 0;
        scorchFireSeen = false;
        log("STAGE scorch bird=%d zombie=%d", sunbird.getEntityId(), zombie.getEntityId());
    }

    private void tickScorch() {
        if (sunbird.isScorching() && scorchStartTick < 0) scorchStartTick = stageTicks;
        maximumScorchProgress = Math.max(maximumScorchProgress, sunbird.getScorchProgressForQa());
        scorchFireSeen |= zombie != null && zombie.isEntityAlive() && zombie.isBurning();
        boolean completed = scorchStartTick >= 0 && !sunbird.isScorching() && sunbird.getScorchPulseCountForQa() >= 7;
        if (stageTicks < 210 && !completed) return;
        int duration = scorchStartTick < 0 ? -1 : stageTicks - scorchStartTick;
        check(
            "aura_starts_and_charges_scorch",
            scorchStartTick >= 95 && scorchStartTick <= 105 && close(maximumScorchProgress, 20),
            "startTick=" + scorchStartTick + " maxCharge=" + maximumScorchProgress);
        check(
            "scorch_exactly_seven_pulses_then_stops",
            sunbird.getScorchPulseCountForQa() == 7 && !sunbird.isScorching() && duration >= 48 && duration <= 56,
            "pulses=" + sunbird.getScorchPulseCountForQa() + " duration=" + duration);
        check(
            "scorch_ignites_registered_target",
            scorchFireSeen && zombie != null && zombie.isEntityAlive(),
            "fireSeen=" + scorchFireSeen + " targetAlive=" + (zombie != null && zombie.isEntityAlive()));
        beginBeacon();
    }

    private void beginBeacon() {
        cleanupArenaEntities();
        prepareArena();
        stage = Stage.BEACON;
        stageTicks = 0;
        beaconX = originX;
        beaconY = originY;
        beaconZ = originZ;
        for (int x = beaconX - 1; x <= beaconX + 1; ++x)
            for (int z = beaconZ - 1; z <= beaconZ + 1; ++z) world.setBlock(x, beaconY - 1, z, Blocks.iron_block);
        world.setBlock(beaconX, beaconY, beaconZ, Blocks.beacon);
        for (int y = beaconY + 1; y < world.getActualHeight(); ++y) world.setBlockToAir(beaconX, y, beaconZ);
        sunbird = spawnSunbird(beaconX + 18.5D, beaconY + 10, beaconZ + 0.5D, "SunbirdTraceQaBeacon");
        sunbird.setBeaconSearchCooldownForQa(0);
        startDistance = distanceTo(sunbird, beaconX + 0.5D, beaconY + 2.5D, beaconZ + 0.5D);
        minimumDistance = startDistance;
        activeBeaconSeen = false;
        beaconFound = false;
        orbitTargetSeen = false;
        beaconBroken = false;
        beaconBrokenTick = -1;
        log("STAGE beacon bird=%d startDistance=%.3f", sunbird.getEntityId(), startDistance);
    }

    private void tickBeacon() {
        TileEntity tile = world.getTileEntity(beaconX, beaconY, beaconZ);
        activeBeaconSeen |= tile instanceof TileEntityBeacon && ((TileEntityBeacon) tile).getLevels() > 0;
        ChunkCoordinates tracked = sunbird.getBeaconPosForQa();
        if (tracked == null && !beaconBroken) sunbird.setBeaconSearchCooldownForQa(0);
        if (tracked != null && !beaconFound) {
            beaconFound = true;
            sunbird.stopFlightForQa();
            log("BEACON discovered at tick=%d pos=%s", stageTicks, tracked);
        }
        if (beaconFound && !beaconBroken && sunbird.isFlightUpdatingForQa()) {
            double[] target = sunbird.getFlightTargetForQa();
            double targetDx = target[0] - (beaconX + 0.5D);
            double targetDz = target[2] - (beaconZ + 0.5D);
            double horizontal = Math.sqrt(targetDx * targetDx + targetDz * targetDz);
            if (horizontal >= 3.5D && horizontal <= 6.5D && target[1] >= beaconY + 2.4D && target[1] <= beaconY + 4)
                orbitTargetSeen = true;
        }
        minimumDistance = Math
            .min(minimumDistance, distanceTo(sunbird, beaconX + 0.5D, beaconY + 2.5D, beaconZ + 0.5D));
        if (!beaconBroken && stageTicks >= 220) {
            world.setBlockToAir(beaconX, beaconY, beaconZ);
            sunbird.setBeaconSearchCooldownForQa(0);
            beaconBroken = true;
            beaconBrokenTick = stageTicks;
            log("BEACON removed at tick=%d", stageTicks);
        }
        if (!beaconBroken || stageTicks < beaconBrokenTick + 10 && sunbird.getBeaconPosForQa() != null) return;
        check(
            "active_beacon_discovered",
            activeBeaconSeen && beaconFound,
            "active=" + activeBeaconSeen + " found=" + beaconFound);
        check(
            "beacon_orbit_target_and_approach",
            orbitTargetSeen && minimumDistance < startDistance - 7,
            String.format(
                Locale.ROOT,
                "orbitTarget=%s distance %.3f->%.3f",
                orbitTargetSeen,
                startDistance,
                minimumDistance));
        check(
            "invalid_beacon_forgotten",
            sunbird.getBeaconPosForQa() == null,
            "tracked=" + sunbird.getBeaconPosForQa());
        finish();
    }

    private EntitySunbird spawnSunbird(double x, double y, double z, String name) {
        EntitySunbird entity = new EntitySunbird(world);
        entity.setLocationAndAngles(x, y, z, 0, 0);
        entity.setCustomNameTag(name);
        entity.onSpawnWithEgg(null);
        world.spawnEntityInWorld(entity);
        return entity;
    }

    private void prepareArena() {
        qaChunks.around(world, originX, originZ);
        for (int x = originX - ARENA_RADIUS; x <= originX + ARENA_RADIUS; ++x) {
            for (int z = originZ - ARENA_RADIUS; z <= originZ + ARENA_RADIUS; ++z) {
                for (int y = originY - 2; y <= originY + 40; ++y)
                    if (!world.isAirBlock(x, y, z)) world.setBlockToAir(x, y, z);
            }
        }
    }

    private void cleanup() {
        if (world == null) world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        if (originX == 0 && originZ == 0) {
            ChunkCoordinates spawn = world.getSpawnPoint();
            originX = spawn.posX + ARENA_SPAWN_OFFSET;
            originY = 180;
            originZ = spawn.posZ + ARENA_SPAWN_OFFSET;
        }
        cleanupPlayerHitProbe();
        restoreSettings();
        clearArena();
        stage = Stage.IDLE;
    }

    private void cleanupPlayerHitProbe() {
        if (probeSunbird != null && !probeSunbird.isDead) probeSunbird.setDead();
        if (probePlayer != null && ModEffects.SUNBIRD_CURSE != null)
            probePlayer.removePotionEffect(ModEffects.SUNBIRD_CURSE.id);
        probeSunbird = null;
        probePlayer = null;
    }

    private void finish() {
        restoreSettings();
        clearArena();
        stage = Stage.COMPLETE;
        log("SUMMARY passed=%d failed=%d result=%s", passed, failed, failed == 0 ? "PASS" : "FAIL");
    }

    private void restoreSettings() {
        qaChunks.close();
        clearSunbirdEffects();
        if (player != null && world != null) world.playerEntities.remove(player);
    }

    private void clearArena() {
        cleanupArenaEntities();
        if (world == null || originX == 0 && originZ == 0) return;
        for (int x = originX - ARENA_RADIUS; x <= originX + ARENA_RADIUS; ++x)
            for (int z = originZ - ARENA_RADIUS; z <= originZ + ARENA_RADIUS; ++z)
                for (int y = originY - 2; y <= originY + 40; ++y)
                    if (!world.isAirBlock(x, y, z)) world.setBlockToAir(x, y, z);
        for (int y = originY + 41; y < world.getActualHeight(); ++y)
            if (!world.isAirBlock(originX, y, originZ)) world.setBlockToAir(originX, y, originZ);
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

    private void clearSunbirdEffects() {
        if (player == null) return;
        if (ModEffects.SUNBIRD_BLESSING != null) player.removePotionEffect(ModEffects.SUNBIRD_BLESSING.id);
        if (ModEffects.SUNBIRD_CURSE != null) player.removePotionEffect(ModEffects.SUNBIRD_CURSE.id);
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

    /** FakePlayer callbacks normally assume a network handler, which a headless fixture deliberately lacks. */
    private static final class NetworklessQaPlayer extends FakePlayer {

        NetworklessQaPlayer(WorldServer world, GameProfile profile) {
            super(world, profile);
        }

        @Override
        protected void onNewPotionEffect(PotionEffect effect) {}

        @Override
        protected void onChangedPotionEffect(PotionEffect effect, boolean reapplyAttributes) {}

        @Override
        protected void onFinishedPotionEffect(PotionEffect effect) {}
    }
}

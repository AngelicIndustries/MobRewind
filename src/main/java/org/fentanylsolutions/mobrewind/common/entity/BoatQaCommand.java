package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.boat.BoatRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.OrcaMoveHelper;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Actual vanilla/EFR boat entities, with isolated production goals and unchanged movement controllers. */
public final class BoatQaCommand extends CommandBase {

    private final QaChunkLease chunks = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private FakePlayer driver;
    private Entity boat;
    private EntityLiving mob;
    private EntityAIBase goal;
    private int x, z, stage, ticks, passed, failed;
    private double startDistance, minimumDistance;
    private boolean ran;
    private boolean retained;
    private int intentSamples, boatIntentSamples;
    private int escortSamples, nearBoatSamples;
    private double startZ, escortDistanceSum, maxEscortDistance;

    public String getCommandName() {
        return "mobrewind_boatqa";
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_boatqa <start|status|cleanup>";
    }

    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    public void processCommand(ICommandSender sender, String[] args) {
        String action = args.length == 0 ? "status" : args[0];
        if ("start".equals(action)) {
            if (stage != 0) throw new net.minecraft.command.CommandException("QA already running");
            passed = failed = 0;
            try {
                world = MinecraftServer.getServer()
                    .worldServerForDimension(0);
                x = world.getSpawnPoint().posX + 1400;
                z = world.getSpawnPoint().posZ + 1400;
                chunks.around(world, x, z);
                for (int dx = -18; dx <= 18; dx++)
                    for (int dz = -18; dz <= 18; dz++) for (int y = 180; y <= 194; y++) world.setBlock(
                        x + dx,
                        y,
                        z + dz,
                        y == 180 ? Blocks.stone : y < 192 ? Blocks.water : Blocks.air,
                        0,
                        2);
                // Do not put a networkless player in the world's tracking/player lists.
                driver = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "BoatQaDriver")) {

                    @Override
                    public void setPositionAndUpdate(double px, double py, double pz) {
                        // EFR's real boat removal dismounts its rider; this fixture has no network connection.
                        setPosition(px, py, pz);
                    }
                };
                driver.capabilities.isCreativeMode = true;
                next(1);
            } catch (Throwable error) {
                fail(error);
            }
        } else if ("cleanup".equals(action)) finish();
        sender.addChatMessage(
            new ChatComponentText("[BoatQA] stage=" + stage + " passed=" + passed + " failed=" + failed));
    }

    private void next(int nextStage) throws ReflectiveOperationException {
        cleanupEntities();
        stage = nextStage;
        if (stage > 8 || stage > 2 && !Loader.isModLoaded("etfuturum")) {
            if (stage == 3) MobRewind.LOG.info("[BoatQA] SKIP EFR cases: provider absent");
            finish();
            return;
        }
        ticks = 0;
        ran = false;
        retained = true;
        intentSamples = boatIntentSamples = 0;
        escortSamples = nearBoatSamples = 0;
        escortDistanceSum = maxEscortDistance = 0;
        if (stage >= 7) {
            int floor = stage == 8 ? 189 : 180;
            for (int dx = -28; dx <= 28; dx++) for (int dz = -28; dz <= 28; dz++) for (int y = 180; y <= 194; y++) world
                .setBlock(x + dx, y, z + dz, y <= floor ? Blocks.stone : y < 192 ? Blocks.water : Blocks.air, 0, 2);
        }
        // EFR replaces exactly EntityBoat on join; keep a subclass only for the vanilla control cases.
        boat = stage <= 2 ? new VanillaBoat(world)
            : (Entity) Class.forName("ganymedes01.etfuturum.entities.EntityNewBoat")
                .getConstructor(World.class)
                .newInstance(world);
        boat.setPosition(x + .5, 191.5, z + .5);
        check(
            "spawn_boat",
            world.spawnEntityInWorld(boat),
            boat.getClass()
                .getName());
        owned.add(boat);
        mount(driver, boat);
        driver.setPosition(boat.posX, boat.posY + boat.getMountedYOffset(), boat.posZ);
        driver.rotationYaw = 0;
        contracts();
        driver.moveForward = 1;
        boolean sharkCase = stage < 7 && stage % 2 == 1;
        mob = sharkCase ? new EntityHammerheadShark(world) : new EntityOrca(world);
        String goalName = sharkCase ? "BoatGoal" : "FollowBoatGoal";
        goal = null;
        for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<>(mob.tasks.taskEntries)) {
            if (entry.action.getClass()
                .getSimpleName()
                .equals(goalName)) goal = entry.action;
            else if (stage <= 4) mob.tasks.removeTask(entry.action);
        }
        for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<>(mob.targetTasks.taskEntries))
            mob.targetTasks.removeTask(entry.action);
        if (goal == null) throw new IllegalStateException("Missing production " + goalName);
        mob.getRNG()
            .setSeed(100);
        mob.setCustomNameTag(sharkCase ? "HammerheadTraceBoatQa" : "OrcaTraceBoatQa");
        mob.func_110163_bv();
        mob.setPosition(x + .5, 190, z - 4.5);
        if (stage >= 7) {
            boat.setPosition(x + .5, 191.5, z - 12.5);
            driver.setPosition(boat.posX, boat.posY + boat.getMountedYOffset(), boat.posZ);
            mob.setPosition(x + .5, 190, z - 17.5);
            mob.setAir(EntityOrca.MAX_AIR);
        }
        check("spawn_mob", world.spawnEntityInWorld(mob), goalName);
        owned.add(mob);
        startDistance = minimumDistance = mob.getDistanceSqToEntity(boat);
        startZ = mob.posZ;
        MobRewind.LOG.info(
            "[BoatQA] STAGE {} {} {} startDistanceSq={}",
            stage,
            mob.getClass()
                .getSimpleName() + (stage > 4 ? "_allGoals" : "_isolatedGoal"),
            boat.getClass()
                .getSimpleName(),
            startDistance);
    }

    private AxisAlignedBB area() {
        return AxisAlignedBB.getBoundingBox(x - 8, 187, z - 8, x + 8, 196, z + 8);
    }

    private void contracts() throws ReflectiveOperationException {
        check("driver", BoatRegistry.getPlayerDriver(boat) == driver, "actual controlling passenger");
        driver.moveForward = driver.moveStrafing = 0;
        boat.motionZ = .2;
        check("idle_drifting_ignored", BoatRegistry.findMovingBoat(world, area()) == null, "velocity is not input");
        for (int input = 0; input < 3; input++) {
            driver.moveForward = input == 0 ? 1 : input == 1 ? -1 : 0;
            driver.moveStrafing = input == 2 ? 1 : 0;
            check("input_" + input, BoatRegistry.findMovingBoat(world, area()) == boat, "forward/back/turn");
        }
        driver.moveForward = 1;
        driver.moveStrafing = 0;
        driver.ridingEntity = null;
        check("stale_mount_ignored", BoatRegistry.getPlayerDriver(boat) == null, "rider backlink required");
        boat.riddenByEntity = null;
        check("empty_ignored", BoatRegistry.getPlayerDriver(boat) == null, "empty");
        EntityCow cow = new EntityCow(world);
        mount(cow, boat);
        check("animal_driver_ignored", BoatRegistry.getPlayerDriver(boat) == null, "cow is not player");
        mount(cow, null);
        mount(driver, boat);
        boat.isDead = true;
        check("dead_boat_ignored", BoatRegistry.getPlayerDriver(boat) == null, "removed boat");
        boat.isDead = false;
        EntityMinecartEmpty cart = new EntityMinecartEmpty(world);
        mount(driver, cart);
        check("minecart_ignored", BoatRegistry.getPlayerDriver(cart) == null, "not every ridden entity is a boat");
        mount(driver, boat);
        if (stage > 2) {
            Class<?> seatType = Class.forName("ganymedes01.etfuturum.entities.EntityNewBoatSeat");
            Entity seat = (Entity) boat.getClass()
                .getMethod("getSeat")
                .invoke(boat);
            if (seat == null) {
                seat = (Entity) seatType.getConstructor(World.class, boat.getClass())
                    .newInstance(world, boat);
                boat.getClass()
                    .getMethod("setSeat", seatType)
                    .invoke(boat, seat);
            }
            owned.add(seat);
            FakePlayer passenger = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "BoatQaPassenger"));
            mount(passenger, seat);
            driver.moveForward = 0;
            passenger.moveForward = 1;
            check(
                "secondary_seat_not_driver",
                BoatRegistry.getPlayerDriver(seat) == null && BoatRegistry.getPlayerDriver(boat) == driver,
                "driver identity survives second passenger");
            check(
                "passenger_input_ignored",
                BoatRegistry.findMovingBoat(world, area()) == null,
                "only second passenger presses forward");
            mount(passenger, null);
        }
        boat.motionX = boat.motionY = boat.motionZ = 0;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (stage == 0) return;
        try {
            if (event.phase == TickEvent.Phase.START) {
                world.resetUpdateEntityTick();
                if (!boat.isDead) {
                    // Hold the destination to isolate approach; the real boat still ticks and resolves its driver.
                    if (stage >= 7) {
                        // A prescribed slow bend supplies repeatable moving destinations, not fake stationary input.
                        double bend = 3 * Math.sin(ticks * .01);
                        boat.setPosition(x + .5 + bend, 191.5, z - 12.5 + ticks * .1);
                        driver.rotationYaw = boat.rotationYaw = (float) -Math
                            .toDegrees(Math.atan2(.03 * Math.cos(ticks * .01), .1));
                    } else boat.setPosition(x + .5, 191.5, z + .5);
                    boat.motionX = boat.motionY = boat.motionZ = 0;
                    driver.setPosition(boat.posX, boat.posY + boat.getMountedYOffset(), boat.posZ);
                }
                return;
            }
            ++ticks;
            if (stage >= 7) {
                movingEscort();
                return;
            }
            if (ticks <= 80) {
                ran |= running();
                if (ticks > 4) retained &= running();
                minimumDistance = Math.min(minimumDistance, mob.getDistanceSqToEntity(boat));
                if (ticks > 12 && mob instanceof EntityOrca
                    && running()
                    && mob.getMoveHelper()
                        .isUpdating()) {
                    intentSamples++;
                    if ("boat".equals(((OrcaMoveHelper) mob.getMoveHelper()).getIntentSource())) boatIntentSamples++;
                }
            }
            if (ticks == 80) {
                check("production_goal_acquired", ran, "actual selector started boat goal");
                check("production_goal_retained", retained, "no random-swim eviction while driver has input");
                if (mob instanceof EntityOrca) check(
                    "boat_intent_controls_motion",
                    intentSamples >= 40 && boatIntentSamples >= intentSamples * .9,
                    "boat=" + boatIntentSamples + "/" + intentSamples + " active controller samples");
                check(
                    "production_controller_approach",
                    minimumDistance < startDistance - 4,
                    "distanceSq=" + startDistance + "->" + minimumDistance);
                driver.moveForward = 0;
            } else if (ticks == 86) {
                check(
                    "idle_continuation",
                    running() == (mob instanceof EntityHammerheadShark),
                    "existing contract: shark retains, orca releases on stopped input");
                // Orcas swim ahead of boats and may have left the five-block acquisition box while coasting.
                mob.setPosition(x + .5, 190, z - 4.5);
                mob.motionX = mob.motionY = mob.motionZ = 0;
                driver.moveForward = 1;
            } else if (ticks == 96) {
                check("moving_reacquired", running(), "driver resumes");
                mount(driver, null);
            } else if (ticks == 102) {
                check("dismount_stops_goal", !running() && !goal.continueExecuting(), "no stale driver follow");
                mob.setPosition(x + .5, 190, z - 4.5);
                mob.motionX = mob.motionY = mob.motionZ = 0;
                mount(driver, boat);
            } else if (ticks == 112) {
                check("remount_reacquired", running(), "same boat after remount");
                boat.setDead();
            } else if (ticks == 118) {
                check("removed_boat_stops_goal", !running() && !goal.continueExecuting(), "removed boat");
                next(stage + 1);
            }
        } catch (Throwable error) {
            fail(error);
        }
    }

    private void movingEscort() throws ReflectiveOperationException {
        if (ticks > 20 && running()
            && mob.isInWater()
            && mob.getMoveHelper()
                .isUpdating()) {
            intentSamples++;
            if ("boat".equals(((OrcaMoveHelper) mob.getMoveHelper()).getIntentSource())) boatIntentSamples++;
        }
        if (ticks > 40) {
            double distance = mob.getDistanceToEntity(boat);
            escortSamples++;
            if (distance < 12) nearBoatSamples++;
            escortDistanceSum += distance;
            maxEscortDistance = Math.max(maxEscortDistance, distance);
        }
        if (ticks != 300) return;
        check("moving_boat_retained", running(), "full movement goals; deep or two-block water");
        check(
            "moving_boat_intent",
            intentSamples >= 150 && boatIntentSamples >= intentSamples * .9,
            "boat=" + boatIntentSamples + "/" + intentSamples);
        check(
            "sustained_moving_escort",
            nearBoatSamples >= escortSamples * .9 && mob.posZ - startZ > 20,
            "near=" + nearBoatSamples
                + "/"
                + escortSamples
                + " meanDistance="
                + escortDistanceSum / escortSamples
                + " maxDistance="
                + maxEscortDistance
                + " progress="
                + (mob.posZ - startZ));
        next(stage + 1);
    }

    private boolean running() {
        for (EntityAITasks.EntityAITaskEntry entry : ((AccessorEntityAITasks) (Object) mob.tasks)
            .mobrewind$getExecutingTaskEntries()) if (entry.action == goal) return true;
        return false;
    }

    private static void mount(Entity passenger, Entity vehicle) {
        if (passenger.ridingEntity != null && passenger.ridingEntity.riddenByEntity == passenger)
            passenger.ridingEntity.riddenByEntity = null;
        passenger.ridingEntity = vehicle;
        if (vehicle != null) vehicle.riddenByEntity = passenger;
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[BoatQA] {} stage={} {}: {}", ok ? "PASS" : "FAIL", stage, name, detail);
    }

    private void fail(Throwable error) {
        failed++;
        MobRewind.LOG.error("[BoatQA] Harness exception", error);
        finish();
    }

    private void cleanupEntities() {
        if (driver != null) mount(driver, null);
        for (Entity entity : owned) entity.setDead();
        owned.clear();
    }

    private void finish() {
        cleanupEntities();
        chunks.close();
        stage = 0;
        MobRewind.LOG.info("[BoatQA] COMPLETE passed={} failed={}", passed, failed);
    }

    private static final class VanillaBoat extends EntityBoat {

        VanillaBoat(World world) {
            super(world);
        }
    }
}

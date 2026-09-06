package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.endergrade.EndergradeRegistry;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Playerless live fixtures, isolated high platform, bounded logs and scoped event cancellation. */
public final class EndergradeQaCommand extends CommandBase {

    private final QaChunkLease chunks = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private EntityEndergrade mob, mate;
    private EntityItem food;
    private int x, z, stage, ticks, passed, failed, actionTick;
    private boolean oldGriefing;
    private final FlowerCanceller canceller = new FlowerCanceller();

    public String getCommandName() {
        return "mobrewind_endergradeqa";
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_endergradeqa <start|status|cleanup>";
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
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX + 900;
            z = world.getSpawnPoint().posZ + 900;
            passed = failed = 0;
            oldGriefing = world.getGameRules()
                .getGameRuleBooleanValue("mobGriefing");
            try {
                chunks.around(world, x, z);
                clearArenaRemnants();
                for (int dx = -16; dx <= 16; dx++) for (int dz = -16; dz <= 16; dz++) {
                    world.setBlock(x + dx, 180, z + dz, Blocks.stone, 0, 2);
                    for (int y = 181; y < 193; y++) world.setBlockToAir(x + dx, y, z + dz);
                }
                immediate();
                next(1);
            } catch (Throwable error) {
                fail(error);
            }
        } else if ("cleanup".equals(action)) finish();
        sender.addChatMessage(
            new ChatComponentText("[EndergradeQA] stage=" + stage + " passed=" + passed + " failed=" + failed));
    }

    private EntityEndergrade probe() {
        EntityEndergrade e = new EntityEndergrade(world);
        e.setLocationAndAngles(x + .5, 184, z + .5, 0, 0);
        e.setCustomNameTag("EndergradeTraceQa");
        e.getRNG()
            .setSeed(123);
        return e;
    }

    private void immediate() {
        EntityEndergrade e = probe();
        RattlesnakeQaCommand.freeze(e);
        check(
            "attributes",
            e.getMaxHealth() == 20 && near(e.width, .95)
                && near(e.height, .85)
                && near(
                    e.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getBaseValue(),
                    .15)
                && e.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue() == 2,
            "20/.95/.85/.15/2");
        e.setGrowingAge(-24000);
        for (int i = 0; i < 100; i++) {
            e.onUpdate();
            check(
                "baby_box_" + i,
                near(e.width, .475) && near(e.height, .425)
                    && near(e.boundingBox.maxX - e.boundingBox.minX, .475)
                    && near(e.boundingBox.maxY - e.boundingBox.minY, .425),
                "age=" + e.getGrowingAge());
        }
        e.setGrowingAge(-1);
        e.onUpdate();
        check(
            "natural_maturity",
            e.getGrowingAge() == 0 && near(e.width, .95) && near(e.height, .85),
            "age=" + e.getGrowingAge());
        check("no_gravity", near(e.posY, 184), "y=" + e.posY);
        e.fall(100);
        check("no_fall_damage", e.getHealth() == 20, "health=" + e.getHealth());
        e.getMoveHelper()
            .setMoveTo(e.posX + 10, e.posY, e.posZ, 1);
        e.getMoveHelper()
            .onUpdateMoveHelper();
        check("flight_acceleration", near(e.motionX, .005) && near(e.motionY, 0), "motionX=" + e.motionX);
        float heading = e.rotationYaw;
        e.attackEntityFrom(DamageSource.generic, 1);
        e.motionX = -.2;
        e.motionZ = .1;
        e.getMoveHelper()
            .onUpdateMoveHelper();
        check("recoil_keeps_intent_yaw", near(e.rotationYaw, heading), "yaw=" + e.rotationYaw);
        e.motionX = e.motionY = e.motionZ = 0;
        e.getNavigator()
            .clearPathEntity();
        e.bite();
        for (int i = 1; i <= 10; i++) {
            e.onUpdate();
            check(
                "bite_blend_" + i,
                e.getBiteTicks() == Math.max(0, 5 - i) && e.biteProgress == (i <= 5 ? i : 10 - i),
                "progress=" + e.biteProgress);
        }
        FakePlayer player = FakePlayerFactory
            .get(world, new GameProfile(UUID.fromString("6a9f0df4-7126-4900-ae53-5c2027cb6c60"), "EndergradeQA"));
        ItemStack previous = player.getCurrentEquippedItem();
        if (player.playerNetServerHandler == null)
            player.playerNetServerHandler = new net.minecraft.network.NetHandlerPlayServer(
                MinecraftServer.getServer(),
                new net.minecraft.network.NetworkManager(false),
                player);
        boolean creative = player.capabilities.isCreativeMode;
        try {
            player.capabilities.isCreativeMode = false;
            player.setCurrentItemOrArmor(0, new ItemStack(Items.saddle, 2));
            check(
                "saddle_survival",
                e.interact(player) && e.isSaddled() && player.getCurrentEquippedItem().stackSize == 1,
                "one consumed");
            player.setCurrentItemOrArmor(0, new ItemStack(ModItems.CHORUS_ON_A_STICK));
            check(
                "mount_and_control",
                e.interact(player) && e.riddenByEntity == player && e.canBeSteered(),
                "stick controls");
            player.setCurrentItemOrArmor(0, new ItemStack(Items.stick));
            check("wrong_item_no_control", !e.canBeSteered(), "ordinary stick rejected");
            player.setCurrentItemOrArmor(0, new ItemStack(ModItems.CHORUS_ON_A_STICK));
            player.rotationYaw = 90;
            player.rotationPitch = -45;
            player.moveForward = 1;
            e.moveEntityWithHeading(0, 0);
            check(
                "rider_steering",
                e.motionX < 0 && e.motionY > 0 && near(e.rotationYaw, 90),
                "motion=" + e.motionX + "," + e.motionY);
            ridingPitchRegression(e, player);
            ridingGroundRegression(e, player);
            player.mountEntity(null);
            player.moveForward = 0;
            EntityEndergrade baby = probe();
            baby.setGrowingAge(-24000);
            player.capabilities.isCreativeMode = true;
            player.setCurrentItemOrArmor(0, new ItemStack(Items.saddle));
            check(
                "source_baby_saddle_creative",
                baby.interact(player) && baby.isSaddled() && player.getCurrentEquippedItem().stackSize == 1,
                "OG permits baby saddles");
        } finally {
            player.mountEntity(null);
            player.setCurrentItemOrArmor(0, previous);
            player.capabilities.isCreativeMode = creative;
            player.moveForward = 0;
        }
        e.setCurrentItemOrArmor(0, new ItemStack(Items.apple));
        e.setGrowingAge(-24000);
        NBTTagCompound tag = new NBTTagCompound();
        e.writeToNBT(tag);
        EntityEndergrade loaded = probe();
        loaded.readFromNBT(tag);
        check(
            "nbt_saddle_age_held",
            loaded.isSaddled() && loaded.isChild()
                && loaded.getHeldItem()
                    .getItem() == Items.apple
                && loaded.getBiteTicks() == 0,
            "saddle/age/equipment saved; animation transient");
        loaded.captureDrops = true;
        loaded.dropEquipment(true, 0);
        int saddles = 0;
        for (EntityItem drop : loaded.capturedDrops) if (drop.getEntityItem()
            .getItem() == Items.saddle) saddles += drop.getEntityItem().stackSize;
        check("single_saddle_drop", saddles == 1, "saddles=" + saddles);
        check(
            "chorus_dependencies",
            EndergradeRegistry.chorusFruit() != null && EndergradeRegistry.chorusFlower() != null,
            "EFR exact providers");
        check(
            "food_contract",
            e.isBreedingItem(new ItemStack(EndergradeRegistry.chorusFruit()))
                && EndergradeRegistry.isFood(new ItemStack(EndergradeRegistry.chorusFlower()))
                && !e.isBreedingItem(new ItemStack(EndergradeRegistry.chorusFlower()))
                && !e.isBreedingItem(new ItemStack(Items.apple)),
            "fruit breeds; flower only forages");
        check(
            "main_end_excluded",
            !EndergradeRegistry.isHabitat(net.minecraft.world.biome.BiomeGenBase.sky),
            "no silent biome widening");
    }

    private void spawn(Entity e) {
        owned.add(e);
        check(
            "spawn",
            world.spawnEntityInWorld(e),
            e.getClass()
                .getSimpleName());
    }

    private void ridingPitchRegression(EntityEndergrade e, FakePlayer player) {
        // Same empty-space, accumulated-velocity fixture as OG EndergradeParityProbe.
        // Use full legacy entity ticks, including the .003 deadband, travel and pose update.
        for (float look : new float[] { -90, -45, 45, 90 }) {
            player.rotationYaw = 0;
            player.rotationPitch = look;
            player.moveForward = 1;
            player.moveStrafing = 0;
            e.motionX = e.motionY = e.motionZ = 0;
            e.tartigradePitch = e.prevTartigradePitch = 0;
            boolean bounded = true;
            for (int tick = 1; tick <= 200; tick++) {
                e.setPosition(x + .5, 200, z + .5);
                e.onGround = false;
                float previousPitch = e.tartigradePitch;
                e.onUpdate();
                bounded &= Math.abs(e.tartigradePitch) <= EntityEndergrade.MAX_FLIGHT_PITCH
                    && Math.abs(e.tartigradePitch - previousPitch) <= EntityEndergrade.MAX_FLIGHT_PITCH_STEP;
                if (tick == 1 || tick == 20 || tick == 100 || tick == 200) MobRewind.LOG.info(
                    "[ENDERGRADE_RIDE17] look={} tick={} velocityY={} velocityZ={} rawPitch={} bodyPitch={}",
                    look,
                    tick,
                    e.motionY,
                    e.motionZ,
                    -Math.toDegrees(e.motionY * 3),
                    e.tartigradePitch);
            }
            double expectedY = Math.abs(look) == 90 ? .24807878720904403 : .1804093110732093;
            double expectedZ = Math.abs(look) == 90 ? .1488779765864468 : .15311395719895554;
            check(
                "ridden_200_tick_og_velocity_" + look,
                near(e.motionY, -Math.signum(look) * expectedY) && near(e.motionZ, expectedZ),
                "motion=" + e.motionY + "," + e.motionZ);
            check("ridden_200_tick_bounded_pitch_" + look, bounded, "pitch=" + e.tartigradePitch);
        }
        // A collision or authoritative position correction may change movement instantly, but never the pose.
        player.moveForward = 0;
        e.motionX = e.motionY = e.motionZ = 0;
        e.setPosition(x + .5, 200, z + .5);
        float previousPitch = e.tartigradePitch;
        e.onUpdate();
        check(
            "ridden_collision_pose_eases",
            Math.abs(e.tartigradePitch - previousPitch) <= EntityEndergrade.MAX_FLIGHT_PITCH_STEP,
            "pitch=" + previousPitch + "->" + e.tartigradePitch);
        e.tartigradePitch = e.prevTartigradePitch = 0;
        e.setPosition(x + .5, 184, z + .5);
    }

    private void ridingGroundRegression(EntityEndergrade e, FakePlayer player) {
        try {
            double airCruise = 0;
            for (String scenario : new String[] { "air", "stone_level", "stone_down", "ice_down", "slab", "fence" }) {
                boolean ground = !scenario.equals("air");
                net.minecraft.block.Block surface = scenario.equals("ice_down") ? Blocks.ice
                    : scenario.equals("slab") ? Blocks.stone_slab
                        : scenario.equals("fence") ? Blocks.fence : Blocks.stone;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) world.setBlock(x + dx, 180, z + dz, surface, 0, 2);
                double y = !ground ? 200 : scenario.equals("slab") ? 180.5 : scenario.equals("fence") ? 181.5 : 181;
                player.rotationYaw = 0;
                player.rotationPitch = scenario.endsWith("down") ? 45 : 0;
                player.moveForward = 1;
                player.moveStrafing = 0;
                e.motionX = e.motionY = e.motionZ = 0;
                e.onGround = false; // Require real sole contact, not a flag forced by the fixture.
                int groundTicks = 0;
                double lastDistance = 0;
                for (int tick = 1; tick <= 200; tick++) {
                    e.setPosition(x + .5, y, z + .5);
                    e.onUpdate();
                    if (e.onGround) groundTicks++;
                    lastDistance = e.posZ - (z + .5);
                    if (tick == 1 || tick == 20 || tick == 200) MobRewind.LOG.info(
                        "[ENDERGRADE_GROUND17] scenario={} tick={} ground={} deltaZ={} velocityZ={} groundTicks={}",
                        scenario,
                        tick,
                        e.onGround,
                        lastDistance,
                        e.motionZ,
                        groundTicks);
                }
                check("ground_contact_" + scenario, groundTicks == (ground ? 200 : 0), "ticks=" + groundTicks);
                if (!ground) {
                    airCruise = lastDistance;
                    check("air_level_og_speed", near(e.motionZ, .15773338796613282), "z=" + e.motionZ);
                } else {
                    check("ground_slower_" + scenario, lastDistance < airCruise * .5, "distance=" + lastDistance);
                    if (scenario.equals("stone_down")) check(
                        "ground_stone_og_speed",
                        near(e.motionZ, .045529477482990466) && near(lastDistance, .0833873117117605),
                        "z=" + e.motionZ + " distance=" + lastDistance);
                }
                player.moveForward = 0;
                for (int tick = 0; tick < 15; tick++) e.onUpdate();
                if (ground && !scenario.equals("ice_down"))
                    check("ground_release_stops_" + scenario, e.motionZ == 0 && e.onGround, "z=" + e.motionZ);
                player.moveForward = 1;
                player.rotationPitch = -45;
                e.onUpdate();
                check("ground_takeoff_" + scenario, !e.onGround && e.motionY > 0 && e.posY > y, "y=" + e.posY);
            }
            e.setPosition(x + 16.5, 181, z + .5);
            e.motionX = 2;
            e.motionY = e.motionZ = 0;
            player.moveForward = 0;
            e.onUpdate();
            check("ground_ledge_releases_contact", !e.onGround && e.posX > x + 17, "x=" + e.posX);
        } finally {
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) world.setBlock(x + dx, 180, z + dz, Blocks.stone, 0, 2);
            e.motionX = e.motionY = e.motionZ = 0;
            e.tartigradePitch = e.prevTartigradePitch = 0;
            e.setPosition(x + .5, 184, z + .5);
            player.moveForward = 0;
        }
    }

    private void clearEntities() {
        for (Entity e : owned) e.setDead();
        owned.clear();
    }

    private void next(int value) {
        clearEntities();
        MinecraftForge.EVENT_BUS.unregister(canceller);
        stage = value;
        ticks = 0;
        actionTick = -1;
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "true");
        world.setBlockToAir(x, 183, z);
        if (stage == 1) {
            mob = probe();
            mob.setPosition(x + .5, 181, z + .5);
            mob.setHealth(10);
            spawn(mob);
            food = new EntityItem(world, x + .8, 181.25, z + .5, new ItemStack(EndergradeRegistry.chorusFruit(), 3));
            food.motionX = food.motionY = food.motionZ = 0;
            spawn(food);
        } else if (stage >= 2 && stage <= 4) {
            world.setBlock(x, 182, z, Blocks.end_stone, 0, 2);
            world.setBlock(x, 183, z, EndergradeRegistry.chorusFlower(), 5, 2);
            mob = probe();
            mob.setPosition(x + 1.5, 183, z + .5);
            mob.setCurrentItemOrArmor(0, new ItemStack(Items.stick));
            // Prevent unrelated wander from moving a reached-target timing fixture; retain actual flower goal.
            for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry entry : new ArrayList<>(mob.tasks.taskEntries))
                if (entry.priority != 1) mob.tasks.removeTask(entry.action);
            spawn(mob);
            if (stage == 3) world.getGameRules()
                .setOrCreateGameRule("mobGriefing", "false");
            if (stage == 4) MinecraftForge.EVENT_BUS.register(canceller);
        } else if (stage == 5) {
            world.setBlockToAir(x, 182, z);
            mob = probe();
            mate = probe();
            mate.setPosition(x + 2, 184, z + .5);
            mob.func_146082_f(null);
            mate.func_146082_f(null);
            spawn(mob);
            spawn(mate);
            food = new EntityItem(world, x + 1.5, 184, z + .5, new ItemStack(EndergradeRegistry.chorusFruit(), 3));
            spawn(food);
        } else finish();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (stage == 0 || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            if (stage == 1 && ticks == 160) {
                check(
                    "live_forage_heal",
                    mob.getHealth() == 15,
                    "health=" + mob.getHealth()
                        + " held="
                        + mob.getHeldItem()
                        + " food="
                        + food.getEntityItem()
                        + " dead="
                        + food.isDead
                        + " foodPos="
                        + food.posX
                        + ","
                        + food.posY
                        + ","
                        + food.posZ);
                check(
                    "held_item_gate",
                    mob.getHeldItem() != null && mob.getHeldItem().stackSize == 1
                        && !food.isDead
                        && food.getEntityItem().stackSize == 2,
                    "one item consumed across 160 ticks");
                next(2);
            } else if (stage >= 2 && stage <= 4) {
                boolean broken = world.isAirBlock(x, 183, z);
                if (broken && actionTick < 0) actionTick = ticks;
                if (ticks == 100) {
                    check(
                        "flower_stage_" + stage,
                        stage == 2 ? broken && actionTick >= 21 && actionTick <= 24 : !broken,
                        "firstBreak=" + actionTick + " cancelled=" + canceller.count);
                    if (stage == 4) check("break_event_reached", canceller.count > 0, "count=" + canceller.count);
                    next(stage + 1);
                }
            } else if (stage == 5) {
                List<EntityEndergrade> nearby = world
                    .getEntitiesWithinAABB(EntityEndergrade.class, mob.boundingBox.expand(16, 16, 16));
                EntityEndergrade baby = null;
                for (EntityEndergrade e : nearby) if (e.isChild()) baby = e;
                if (baby != null || ticks == 240) {
                    check("live_breeding", baby != null && !mob.isInLove() && !mate.isInLove(), "tick=" + ticks);
                    check(
                        "breeding_beats_dropped_food",
                        !food.isDead && food.getEntityItem().stackSize == 3,
                        "food retained");
                    if (baby != null) {
                        owned.add(baby);
                        check(
                            "offspring_box",
                            near(baby.width, .475) && near(baby.height, .425),
                            "width=" + baby.width);
                    }
                    next(6);
                }
            }
        } catch (Throwable error) {
            fail(error);
        }
    }

    public final class FlowerCanceller {

        int count;

        @SubscribeEvent
        public void breaking(BlockEvent.BreakEvent event) {
            if (event.world == world && event.x == x && event.y == 183 && event.z == z) {
                count++;
                event.setCanceled(true);
            }
        }
    }

    private void fail(Throwable error) {
        check("exception", false, error.toString());
        MobRewind.LOG.error("[EndergradeQA] exception", error);
        finish();
    }

    private void finish() {
        clearEntities();
        MinecraftForge.EVENT_BUS.unregister(canceller);
        if (world != null) world.getGameRules()
            .setOrCreateGameRule("mobGriefing", Boolean.toString(oldGriefing));
        chunks.close();
        stage = 0;
        MobRewind.LOG.info("[EndergradeQA] COMPLETE passed={} failed={}", passed, failed);
    }

    private void clearArenaRemnants() {
        // This high platform belongs exclusively to this disposable fixture. A JVM crash can leave
        // dropped chorus or named probes behind, otherwise a second run observes somebody else's bite.
        for (Object value : world.getEntitiesWithinAABB(
            Entity.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 20, 180, z - 20, x + 20, 210, z + 20))) {
            Entity e = (Entity) value;
            if (e instanceof EntityItem || e instanceof EntityEndergrade && ((EntityEndergrade) e).hasCustomNameTag()
                && ((EntityEndergrade) e).getCustomNameTag()
                    .equals("EndergradeTraceQa"))
                e.setDead();
        }
    }

    private boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    private void check(String name, boolean pass, String detail) {
        if (pass) passed++;
        else failed++;
        MobRewind.LOG.info("[EndergradeQA] {} {} {}", pass ? "PASS" : "FAIL", name, detail);
    }
}

package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.item.ItemLobsterBucket;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Full live shark circle/charge, shore turn and bottom walker/transaction tests. */
public final class AquaticQaCommand extends CommandBase {

    private final QaChunkLease chunks = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private int x, z, stage, ticks, passed, failed, firstHit, damageEvents;
    private float previousHealth, previousYaw;
    private double maxYawStep;
    private boolean retainedHuntTarget;
    private EntityHammerheadShark shark;
    private EntityLobster lobster;
    private EntityCow victim;

    public String getCommandName() {
        return "mobrewind_aquaticqa";
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_aquaticqa <start|hunt|status|cleanup>";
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
        if ("start".equals(action) || "hunt".equals(action)) {
            if (stage != 0) throw new net.minecraft.command.CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX + 1100;
            z = world.getSpawnPoint().posZ + 1100;
            passed = failed = 0;
            try {
                chunks.around(world, x, z);
                for (Object o : world.getEntitiesWithinAABB(EntityLiving.class, arena())) {
                    EntityLiving e = (EntityLiving) o;
                    if (e.hasCustomNameTag() && e.getCustomNameTag()
                        .endsWith("AquaticQa")) e.setDead();
                }
                prepare(false);
                if ("hunt".equals(action)) next(5);
                else {
                    immediate();
                    next(1);
                }
            } catch (Throwable error) {
                fail(error);
            }
        } else if ("cleanup".equals(action)) finish();
        sender.addChatMessage(
            new ChatComponentText("[AquaticQA] stage=" + stage + " passed=" + passed + " failed=" + failed));
    }

    private AxisAlignedBB arena() {
        return AxisAlignedBB.getBoundingBox(x - 24, 179, z - 24, x + 24, 205, z + 24);
    }

    private void prepare(boolean water) {
        for (int dx = -20; dx <= 20; dx++) for (int dz = -20; dz <= 20; dz++) for (int y = 180; y <= 193; y++) world
            .setBlock(x + dx, y, z + dz, y == 180 ? Blocks.stone : water && y < 192 ? Blocks.water : Blocks.air, 0, 2);
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setLocationAndAngles(x + dx, y, z + dz, 0, 0);
        if (e instanceof EntityLiving) {
            EntityLiving living = (EntityLiving) e;
            living.setCustomNameTag((e instanceof EntityLobster ? "LobsterTrace" : "HammerheadTrace") + "AquaticQa");
            // A code-assigned name does not set vanilla persistence. Other QA observers may be far away.
            living.func_110163_bv();
        }
        check(
            "spawn",
            world.spawnEntityInWorld(e),
            e.getClass()
                .getSimpleName());
        owned.add(e);
        return e;
    }

    private EntityCow victim(double y) {
        EntityCow e = new EntityCow(world) {

            @Override
            public void knockBack(Entity source, float amount, double dx, double dz) {}

            @Override
            public boolean canBePushed() {
                return false;
            }

            @Override
            public boolean canBreatheUnderwater() {
                return true;
            }
        };
        RattlesnakeQaCommand.freeze(e);
        e.entityCollisionReduction = 1;
        e.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(100);
        e.setHealth(100);
        return add(e, .5, y, .5);
    }

    private void immediate() {
        EntityHammerheadShark s = new EntityHammerheadShark(world);
        s.setPosition(x + .5, 186, z + .5);
        RattlesnakeQaCommand.freeze(s);
        check(
            "shark_attributes",
            s.getMaxHealth() == 30 && near(s.width, 2.4)
                && near(s.height, 1.25)
                && s.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue() == 5,
            "30/2.4/1.25/5");
        EntityCow cow = victim(186);
        cow.setPosition(x + .5, 186, z + 1.5);
        s.captureDrops = true;
        s.getRNG()
            .setSeed(100);
        check("shark_positive_hit", s.biteTarget(cow) && cow.getHealth() == 95, "health=" + cow.getHealth());
        cow.hurtResistantTime = 0;
        world.setBlock(x, 186, z + 1, Blocks.stone);
        world.setBlock(x, 187, z + 1, Blocks.stone);
        check("shark_wall_blocks", !s.biteTarget(cow) && cow.getHealth() == 95, "fresh LOS");
        world.setBlockToAir(x, 186, z + 1);
        world.setBlockToAir(x, 187, z + 1);
        EntityCow rejecting = new EntityCow(world) {

            @Override
            public boolean attackEntityFrom(DamageSource source, float amount) {
                return false;
            }
        };
        rejecting.setPosition(x + .5, 186, z + 1.5);
        int before = s.capturedDrops.size();
        check(
            "shark_rejected_no_tooth",
            !s.biteTarget(rejecting) && s.capturedDrops.size() == before,
            "no rejected-hit loot");
        int teeth = 0;
        for (int i = 0; i < 256; i++) {
            cow.setHealth(100);
            cow.hurtResistantTime = 0;
            s.capturedDrops.clear();
            s.biteTarget(cow);
            teeth += s.capturedDrops.size();
        }
        check("tooth_probability", teeth > 50 && teeth < 105, "count=" + teeth + "/256");
        cow.setHealth(100);
        cow.hurtResistantTime = 0;
        EntitySharkToothArrow arrow = new EntitySharkToothArrow(world);
        check(
            "arrow_aquatic_hurt_resistance",
            arrow.hit(cow, DamageSource.causeArrowDamage(arrow, arrow), 4) && cow.getHealth() == 93,
            "total7, health=" + cow.getHealth());
        check(
            "arrow_rejected",
            !arrow.hit(rejecting, DamageSource.causeArrowDamage(arrow, arrow), 4),
            "first rejection retained");
        check("arrow_no_water_drag", !arrow.isInWater(), "source override");
        EntityLobster l = new EntityLobster(world);
        RattlesnakeQaCommand.freeze(l);
        l.setPosition(x + 8.5, 181, z + .5);
        check(
            "lobster_attributes",
            l.getMaxHealth() == 5 && l.getTotalArmorValue() == 2 && near(l.width, .7) && near(l.height, .4),
            "5/2/.7/.4");
        for (int i = 0; i < 6; i++) {
            l.setVariant(i);
            l.setHealth(3);
            l.setFromBucket(true);
            l.setCustomNameTag("LobsterTraceBucketAquaticQa");
            NBTTagCompound tag = new NBTTagCompound();
            l.writeToNBT(tag);
            EntityLobster loaded = new EntityLobster(world);
            loaded.readFromNBT(tag);
            check(
                "lobster_nbt_" + i,
                loaded.getVariant() == i && loaded.getHealth() == 3 && loaded.isFromBucket() && !loaded.canDespawn(),
                "NBT roundtrip");
            EntityLobster bucketed = new EntityLobster(world);
            bucketed.loadFromBucket(l.saveToBucket());
            check(
                "bucket_data_" + i,
                bucketed.getVariant() == i && bucketed.getHealth() == 3
                    && bucketed.isFromBucket()
                    && bucketed.hasCustomNameTag(),
                "bucket roundtrip");
        }
        l.setVariant(-40);
        check("variant_negative_clamped", l.getVariant() == 0, "variant=" + l.getVariant());
        l.setVariant(99);
        check("variant_high_clamped", l.getVariant() == 5, "variant=" + l.getVariant());
        for (int i = 0; i < 400; i++) l.onUpdate();
        check(
            "lobster_land_breath",
            l.getHealth() == 3 && l.getAir() == 300,
            "health=" + l.getHealth() + " air=" + l.getAir());
        l.captureDrops = true;
        int tails = 0;
        for (int i = 0; i < 128; i++) {
            l.capturedDrops.clear();
            l.dropFewItems(true, 0);
            tails += l.capturedDrops.size();
        }
        check("lobster_tail_distribution", tails > 40 && tails < 90, "count=" + tails + "/128");
        l.setFire(10);
        l.capturedDrops.clear();
        for (int i = 0; i < 20 && l.capturedDrops.isEmpty(); i++) l.dropFewItems(true, 0);
        check(
            "lobster_cooked_drop",
            !l.capturedDrops.isEmpty() && l.capturedDrops.get(0)
                .getEntityItem()
                .getItem() == ModItems.COOKED_LOBSTER_TAIL,
            "fire cooks");
        bucketTransactions(l.saveToBucket());
        EntityEndergrade flight = new EntityEndergrade(world);
        RattlesnakeQaCommand.freeze(flight);
        flight.setPosition(x, 186, z);
        flight.getMoveHelper()
            .setMoveTo(x + 20, 186, z, 1);
        for (int i = 0; i < 40; i++) flight.onUpdate();
        check(
            "endergrade_deadband_regression",
            flight.motionX > .03 && flight.posX > x + 1,
            "dx=" + (flight.posX - x) + " vx=" + flight.motionX);
        clear();
    }

    private void bucketTransactions(ItemStack bucket) {
        ItemLobsterBucket item = (ItemLobsterBucket) ModItems.LOBSTER_BUCKET;
        FakePlayer player = FakePlayerFactory.getMinecraft(world);
        ItemStack previous = player.getCurrentEquippedItem();
        player.setCurrentItemOrArmor(0, bucket);
        int bx = x + 10, bz = z + 10;
        world.setBlockToAir(bx, 181, bz);
        BucketCanceller cancel = new BucketCanceller(bx, bz);
        try {
            cancel.place = true;
            MinecraftForge.EVENT_BUS.register(cancel);
            check(
                "bucket_place_cancel",
                !item.empty(world, player, bucket, bx, 181, bz, 1) && world.isAirBlock(bx, 181, bz),
                "water restored");
            cancel.place = false;
            cancel.spawn = true;
            check(
                "bucket_spawn_cancel",
                !item.empty(world, player, bucket, bx, 181, bz, 1) && world.isAirBlock(bx, 181, bz),
                "entity cancellation restores water");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(cancel);
            player.setCurrentItemOrArmor(0, previous);
        }
        int before = world.getEntitiesWithinAABB(EntityLobster.class, arena())
            .size();
        boolean placed = item.empty(world, player, bucket, bx, 181, bz, 1);
        List<EntityLobster> lobsters = world.getEntitiesWithinAABB(EntityLobster.class, arena());
        check(
            "bucket_release_one",
            placed && lobsters.size() == before + 1
                && world.getBlock(bx, 181, bz)
                    .getMaterial() == net.minecraft.block.material.Material.water,
            "count=" + lobsters.size());
        owned.addAll(lobsters);
        world.setBlock(bx + 1, 181, bz, Blocks.chest);
        check(
            "bucket_does_not_replace_container",
            !item.empty(world, player, bucket, bx + 1, 181, bz, 1) && world.getBlock(bx + 1, 181, bz) == Blocks.chest,
            "chest kept");
    }

    public final class BucketCanceller {

        final int bx, bz;
        boolean place, spawn;

        BucketCanceller(int bx, int bz) {
            this.bx = bx;
            this.bz = bz;
        }

        @SubscribeEvent
        public void place(BlockEvent.PlaceEvent e) {
            if (place && e.world == world && e.x == bx && e.z == bz) e.setCanceled(true);
        }

        @SubscribeEvent
        public void spawn(EntityJoinWorldEvent e) {
            if (spawn && e.world == world
                && e.entity instanceof EntityLobster
                && MathHelper.floor_double(e.entity.posX) == bx
                && MathHelper.floor_double(e.entity.posZ) == bz) e.setCanceled(true);
        }
    }

    private void next(int value) {
        clear();
        stage = value;
        ticks = 0;
        firstHit = -1;
        damageEvents = 0;
        retainedHuntTarget = true;
        if (stage == 1) {
            prepare(false);
            victim = victim(181);
            lobster = add(new EntityLobster(world), .5, 181, -.3);
            RattlesnakeQaCommand.freeze(lobster);
            lobster.entityCollisionReduction = 1;
            lobster.setAttackTarget(victim);
            previousHealth = 100;
        } else if (stage == 2) {
            prepare(true);
            victim = victim(186);
            shark = add(new EntityHammerheadShark(world), .5, 186, 7.5);
            shark.getRNG()
                .setSeed(9001);
            shark.setAttackTarget(victim);
            shark.handleWaterMovement();
            for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<>(shark.tasks.taskEntries))
                if (!entry.action.getClass()
                    .getSimpleName()
                    .equals("CirclePreyGoal")) shark.tasks.removeTask(entry.action);
            for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<>(shark.targetTasks.taskEntries))
                shark.targetTasks.removeTask(entry.action);
            check(
                "water_route",
                shark.getNavigator()
                    .getPathToEntityLiving(victim) != null,
                "3D full-body path");
        } else if (stage == 3) {
            prepare(true);
            for (int dx = -20; dx < 5; dx++) for (int dz = -20; dz <= 20; dz++) for (int y = 181; y <= 193; y++)
                world.setBlock(x + dx, y, z + dz, y <= 184 ? Blocks.stone : Blocks.air, 0, 2);
            shark = add(new EntityHammerheadShark(world), .5, 185, .5);
            shark.rotationYaw = shark.prevRotationYaw = shark.renderYawOffset = shark.rotationYawHead = 90;
            previousYaw = 90;
            maxYawStep = 0;
        } else if (stage == 4) {
            prepare(true);
            lobster = add(new EntityLobster(world), .5, 185, .5);
            RattlesnakeQaCommand.freeze(lobster);
            lobster.handleWaterMovement();
            lobster.getNavigator()
                .tryMoveToXYZ(x + 4.5, 181, z + .5, 1);
        } else if (stage >= 5 && stage <= 8) {
            prepare(true);
            if (stage == 6) {
                // A squid-sized pocket below an open shelf: prey fits, the shark's exact target cell doesn't.
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                    if (dx != 0 || dz != 0) world.setBlock(x + dx, 182, z + dz, Blocks.stone, 0, 2);
            }
            victim = victim(stage == 6 ? 182 : 183);
            shark = add(new EntityHammerheadShark(world), .5, 189, 7.5);
            shark.getRNG()
                .setSeed(9001);
            shark.setAttackTarget(victim);
            for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<>(shark.tasks.taskEntries))
                if (!entry.action.getClass()
                    .getSimpleName()
                    .equals("CirclePreyGoal")) shark.tasks.removeTask(entry.action);
            for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<>(shark.targetTasks.taskEntries))
                shark.targetTasks.removeTask(entry.action);
            previousHealth = 100;
        } else finish();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (stage == 0 || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            if (victim != null && !victim.isDead) {
                double preyY = stage == 1 ? 181 : stage == 6 ? 182 : stage >= 5 ? 183 : 186;
                if (stage == 7) preyY += Math.sin(ticks * .05) * 1.5;
                victim.setPosition(x + .5, preyY, z + .5);
                victim.motionX = victim.motionY = victim.motionZ = 0;
            }
            if (stage >= 5) {
                if (ticks == 10) {
                    // Explicitly isolate approach mechanics; ordinary circling timing remains covered by stage2.
                    java.lang.reflect.Field field = EntityHammerheadShark.class.getDeclaredField("circle");
                    field.setAccessible(true);
                    Object goal = field.get(shark);
                    java.lang.reflect.Field timer = goal.getClass()
                        .getDeclaredField("time");
                    timer.setAccessible(true);
                    timer.setInt(goal, shark.getCirclingLimit());
                }
                if (victim.getHealth() < previousHealth) {
                    damageEvents++;
                    if (firstHit < 0) firstHit = ticks;
                    previousHealth = victim.getHealth();
                }
                if (stage == 8 && firstHit >= 0 && damageEvents < 2)
                    retainedHuntTarget &= shark.getAttackTarget() == victim;
                if (damageEvents >= (stage == 8 ? 2 : 1) || ticks >= (stage == 8 ? 1200 : 300)) {
                    check(
                        "depth_approach_stage_" + stage,
                        damageEvents >= (stage == 8 ? 2 : 1),
                        "ticks=" + ticks
                            + " firstHit="
                            + firstHit
                            + " hits="
                            + damageEvents
                            + " distance="
                            + shark.getDistanceToEntity(victim));
                    if (stage == 8) {
                        check("retains_prey_after_bite", firstHit >= 0 && retainedHuntTarget, "firstHit=" + firstHit);
                        if (damageEvents >= 2)
                            check("full_circle_between_bites", ticks - firstHit >= 720, "gap=" + (ticks - firstHit));
                    }
                    next(stage + 1);
                }
            } else if (stage == 1) {
                if (victim.getHealth() != previousHealth) {
                    damageEvents++;
                    check(
                        "lobster_hit_" + ticks,
                        (ticks == 2 || ticks == 22 || ticks == 42) && previousHealth - victim.getHealth() == 2,
                        "health=" + victim.getHealth() + " blend=" + lobster.attackProgress);
                    previousHealth = victim.getHealth();
                }
                if (ticks == 45) {
                    check(
                        "lobster_three_hits",
                        damageEvents == 3 && victim.getHealth() == 94,
                        "events=" + damageEvents);
                    next(2);
                }
            } else if (stage == 2) {
                if (victim.getHealth() < 100) {
                    check(
                        "circle_then_bite",
                        ticks >= 720 && ticks <= 1150 && victim.getHealth() == 95,
                        "wall=" + ticks + " health=" + victim.getHealth());
                    next(3);
                } else if (ticks >= 1200) {
                    check(
                        "circle_then_bite",
                        false,
                        "timeout circle=" + shark.getCirclingTime()
                            + " limit="
                            + shark.getCirclingLimit()
                            + " distance="
                            + shark.getDistanceToEntity(victim));
                    next(3);
                }
            } else if (stage == 3) {
                double delta = Math.abs(MathHelper.wrapAngleTo180_float(shark.rotationYaw - previousYaw));
                maxYawStep = Math.max(maxYawStep, delta);
                previousYaw = shark.rotationYaw;
                if (shark.isInWater() || ticks == 500) {
                    check(
                        "shore_return_facing_away",
                        shark.isInWater(),
                        "ticks=" + ticks + " pos=" + shark.posX + "," + shark.posY + "," + shark.posZ);
                    check("shore_no_yaw_snap", maxYawStep <= 3.001, "maxYawStep=" + maxYawStep);
                    check("shore_no_explosive_motion", Math.abs(shark.motionY) < 1, "vy=" + shark.motionY);
                    next(4);
                }
            } else if (stage == 4 && ticks == 160) {
                check(
                    "lobster_bottom_walker",
                    lobster.posY >= 181 && lobster.posY < 181.5 && lobster.posX > x + 2,
                    "pos=" + lobster.posX + "," + lobster.posY);
                check(
                    "lobster_water_breath",
                    lobster.getHealth() == 5 && lobster.getAir() == 300,
                    "health=" + lobster.getHealth());
                next(5);
            }
        } catch (Throwable error) {
            fail(error);
        }
    }

    private void clear() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        victim = null;
    }

    private void finish() {
        clear();
        chunks.close();
        stage = 0;
        MobRewind.LOG.info("[AquaticQA] COMPLETE passed={} failed={}", passed, failed);
    }

    private void fail(Throwable error) {
        check("exception", false, error.toString());
        MobRewind.LOG.error("[AquaticQA] exception", error);
        finish();
    }

    private boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    private void check(String name, boolean pass, String details) {
        if (pass) passed++;
        else failed++;
        MobRewind.LOG.info("[AquaticQA] {} {} {}", pass ? "PASS" : "FAIL", name, details);
    }
}

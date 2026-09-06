package org.fentanylsolutions.mobrewind.common.entity;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.gorilla.GorillaBreakableRegistry;
import org.fentanylsolutions.mobrewind.api.gorilla.GorillaFoodRegistry;
import org.fentanylsolutions.mobrewind.api.gorilla.GorillaSpawnHabitatRegistry;
import org.fentanylsolutions.mobrewind.common.event.GorillaLeafDropHandler;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Debug-only headless integration suite for server-observable Gorilla behavior. */
public final class GorillaQaCommand extends CommandBase {

    private final QaChunkLease chunks = new QaChunkLease();

    private static final String PREFIX = "[GorillaQA] ";
    private static final UUID PLAYER_ID = UUID.fromString("205d28e4-57e7-4bd5-884a-1e4495b6e39d");
    private static final int ARENA_OFFSET = 224;
    private static final int STARE_AIM_TICK = 12;

    private enum Stage {
        IDLE,
        STARE,
        BREEDING,
        EATING,
        ATTACK,
        RIDING,
        CARAVAN,
        FORAGE,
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
    private EntityGorilla gorilla;
    private EntityGorilla secondGorilla;
    private EntityGorilla thirdGorilla;
    private EntityItem breedingBanana;
    private EntityPig pig;
    private float targetStartHealth;
    private int firstDamageTick = -1;
    private int damageAnimationTick = -1;
    private int mountTick = -1;
    private int caravanSettlingTicks;
    private int rideStressRemaining, rideSeed;
    private int forageBreakTick = -1;
    private double stareStartDistance;
    private int stareMoveTick = -1;
    private int starePoundTick = -1;
    private boolean previousMobGriefing;

    @Override
    public String getCommandName() {
        return "mobrewind_gorillaqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_gorillaqa <start|rides|status|cleanup>";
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
            rideStressRemaining = 0;
            start(sender);
        } else if ("rides".equalsIgnoreCase(action)) {
            rideStressRemaining = 16;
            rideSeed = 0;
            start(sender);
            beginRiding();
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
        ChunkCoordinates spawn = world.getSpawnPoint();
        originX = spawn.posX + ARENA_OFFSET;
        originY = 180;
        originZ = spawn.posZ + ARENA_OFFSET;
        chunks.around(world, originX, originZ);
        player = new QaPlayer(world, new GameProfile(PLAYER_ID, "GorillaQaPlayer"));
        player.playerNetServerHandler = new net.minecraft.network.NetHandlerPlayServer(
            MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            player) {

            @Override
            public void sendPacket(net.minecraft.network.Packet p) {}
        };
        player.setPosition(originX, originY + 1, originZ);
        world.playerEntities.add(player);
        world.getChunkFromBlockCoords(originX, originZ)
            .addEntity(player);
        passed = 0;
        failed = 0;
        previousMobGriefing = world.getGameRules()
            .getGameRuleBooleanValue("mobGriefing");
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "true");
        cleanupArenaEntities();
        prepareArena();
        log("START arena=(%d,%d,%d)", originX, originY, originZ);
        sender.addChatMessage(new ChatComponentText(PREFIX + "started; watch server log for assertions"));
        runImmediateChecks();
        beginStare();
    }

    private void runImmediateChecks() {
        EntityGorilla normal = new EntityGorilla(world);
        check(
            "base_attributes",
            attribute(normal, SharedMonsterAttributes.maxHealth) == 30
                && attribute(normal, SharedMonsterAttributes.attackDamage) == 7
                && attribute(normal, SharedMonsterAttributes.movementSpeed) == 0.25D
                && attribute(normal, SharedMonsterAttributes.knockbackResistance) == 0.5D
                && attribute(normal, SharedMonsterAttributes.followRange) == 32,
            "health=30 damage=7 speed=.25 knockback=.5 follow=32");

        normal.setSilverback(true);
        normal.onLivingUpdate();
        check(
            "silverback_attributes",
            normal.hasSilverbackAttributesForQa() && attribute(normal, SharedMonsterAttributes.maxHealth) == 50
                && attribute(normal, SharedMonsterAttributes.attackDamage) == 10
                && close(normal.width, 1.35F)
                && close(normal.height, 1.95F),
            String.format(
                Locale.ROOT,
                "attributesApplied=%s health=%.3f damage=%.3f size=%.3fx%.3f",
                normal.hasSilverbackAttributesForQa(),
                attribute(normal, SharedMonsterAttributes.maxHealth),
                attribute(normal, SharedMonsterAttributes.attackDamage),
                normal.width,
                normal.height));

        normal.setSitting(true);
        normal.forcedSit = true;
        normal.setStanding(true);
        NBTTagCompound saved = new NBTTagCompound();
        normal.writeToNBT(saved);
        EntityGorilla loaded = new EntityGorilla(world);
        loaded.readFromNBT(saved);
        check(
            "state_nbt",
            loaded.isSilverback() && loaded.isSitting() && loaded.isStanding() && loaded.forcedSit,
            "silverback/standing/sitting/forced-sit round trip");

        check(
            "name_skins",
            EntityGorilla.isDonkeyKongName("Donkey Kong") && EntityGorilla.isDonkeyKongName("DK")
                && EntityGorilla.isFunkyKongName("Funky Kong"),
            "DK, Donkey Kong, and Funky Kong name rules");
        check(
            "food_registry",
            GorillaFoodRegistry.isTamingFood(new ItemStack(ModItems.BANANA))
                && GorillaFoodRegistry.isBreedingFood(new ItemStack(ModItems.BANANA))
                && GorillaFoodRegistry.isFoodstuff(new ItemStack(Items.apple))
                && GorillaFoodRegistry.isFoodstuff(new ItemStack(Blocks.leaves)),
            "bananas tame/breed; apples and leaves are foodstuffs");
        check(
            "block_registries",
            GorillaBreakableRegistry.isBreakable(Blocks.leaves, 3)
                && GorillaBreakableRegistry.dropsBananas(Blocks.leaves, 3)
                && !GorillaBreakableRegistry.dropsBananas(Blocks.leaves, 0)
                && GorillaSpawnHabitatRegistry.isSubstrate(Blocks.grass, 0),
            "leaves forage, only jungle metadata drops bananas, grass is substrate");
        check(
            "banana_fortune_formula",
            GorillaLeafDropHandler.bananaDropRarity(200, 0) == 200
                && GorillaLeafDropHandler.bananaDropRarity(200, 3) == 140,
            "1/200 base and 1/140 at Fortune III");

        EntityGorilla first = new EntityGorilla(world);
        IEntityLivingData group = first.onSpawnWithEgg(null);
        EntityGorilla follower = new EntityGorilla(world);
        follower.onSpawnWithEgg(group);
        check("spawn_group_follower", !follower.isSilverback(), "later group member is not a silverback");
        check("spawn_cluster", normal.getMaxSpawnedInChunk() == 8, "max cluster size=8");

        testDroppedBananaTaming();
    }

    private void testDroppedBananaTaming() {
        AlwaysTameGorilla tameProbe = new AlwaysTameGorilla(world);
        tameProbe.setPosition(originX, originY + 1, originZ);
        EntityItem banana = new EntityItem(world, originX, originY + 1, originZ, new ItemStack(ModItems.BANANA));
        banana.func_145799_b(player.getCommandSenderName());
        tameProbe.takeFood(banana);
        check(
            "dropped_banana_owner",
            PLAYER_ID.equals(tameProbe.getBananaThrowerForQa()) && tameProbe.getHeldItem() != null,
            "pickup remembers the online thrower UUID");
        for (int tick = 0; tick <= EntityGorilla.EATING_DURATION + 1; ++tick) tameProbe.onLivingUpdate();
        check(
            "dropped_banana_taming",
            tameProbe.isTamed() && PLAYER_ID.toString()
                .equals(tameProbe.func_152113_b()),
            "successful 30% branch assigns the remembered thrower");
    }

    private void beginStare() {
        cleanupArenaEntities();
        stage = Stage.STARE;
        stageTicks = 0;
        stareMoveTick = -1;
        starePoundTick = -1;
        player.setPosition(originX, originY + 1, originZ);
        gorilla = spawnGorilla("GorillaTraceQaStare", originX, originY + 1, originZ + 8);
        gorilla.setSilverback(true);
        aimPlayerAtGorilla();
        player.rotationYaw += 180;
        player.prevRotationYaw = player.rotationYaw;
        stareStartDistance = gorilla.getDistanceToEntity(player);
        check(
            "stare_initial_miss",
            !EntityGorilla.isLookingAt(player, gorilla),
            String.format(
                Locale.ROOT,
                "player initially looks away; distance=%.3f yaw=%.3f pitch=%.3f",
                stareStartDistance,
                player.rotationYaw,
                player.rotationPitch));
        log("STAGE STARE");
    }

    private void tickStare() {
        if (stageTicks >= STARE_AIM_TICK) aimPlayerAtGorilla();
        if (stareMoveTick < 0 && gorilla.getDistanceToEntity(player) < stareStartDistance - 0.25D) {
            stareMoveTick = stageTicks;
        }
        if (starePoundTick < 0 && gorilla.getAnimation() == EntityGorilla.ANIMATION_POUNDCHEST) {
            starePoundTick = stageTicks;
        }
        if (starePoundTick >= 0) {
            check("stare_charge", stareMoveTick > 0, "movement started at tick=" + stareMoveTick);
            check(
                "stare_missed_scan_retry",
                stareMoveTick >= STARE_AIM_TICK && stareMoveTick <= 80,
                "player began looking at tick=" + STARE_AIM_TICK + "; movement started at tick=" + stareMoveTick);
            check("stare_pound", starePoundTick <= 160, "chest pound started at tick=" + starePoundTick);
            check(
                "stare_nonviolent",
                gorilla.getAttackTarget() == null,
                "staring alone did not assign an attack target");
            beginBreeding();
        } else if (stageTicks >= 240) {
            check("stare_charge", false, "no approach after 240 ticks; moveTick=" + stareMoveTick);
            check("stare_missed_scan_retry", false, "failed to reacquire a player who began looking at tick 12");
            check("stare_pound", false, "no chest pound after 240 ticks");
            beginBreeding();
        }
    }

    private void beginBreeding() {
        cleanupArenaEntities();
        stage = Stage.BREEDING;
        stageTicks = 0;
        player.setPosition(originX, originY + 1, originZ);
        player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(ModItems.BANANA));
        gorilla = spawnGorilla("GorillaQaBreedOne", originX - 3, originY + 1, originZ + 3);
        secondGorilla = spawnGorilla("GorillaQaBreedTwo", originX + 3, originY + 1, originZ + 3);
        prepareBreedingAdult(gorilla);
        prepareBreedingAdult(secondGorilla);
        breedingBanana = new EntityItem(world, originX, originY + 1, originZ + 3, new ItemStack(ModItems.BANANA));
        breedingBanana.delayBeforeCanPickup = Integer.MAX_VALUE;
        world.spawnEntityInWorld(breedingBanana);
        log("STAGE BREEDING held=%s dropped=%s", player.getHeldItem(), breedingBanana.getEntityItem());
    }

    private void prepareBreedingAdult(EntityGorilla adult) {
        adult.setTamed(true);
        adult.func_152115_b(PLAYER_ID.toString());
        adult.func_146082_f(player);
    }

    private void tickBreeding() {
        EntityGorilla baby = findBreedingBaby();
        if (baby != null) {
            check(
                "breeding_beats_held_banana",
                player.getHeldItem() != null && player.getHeldItem()
                    .getItem() == ModItems.BANANA,
                "baby spawned at tick=" + stageTicks + " while player continued holding a banana");
            check(
                "breeding_beats_dropped_banana",
                breedingBanana != null && breedingBanana.isEntityAlive()
                    && breedingBanana.getEntityItem() != null
                    && breedingBanana.getEntityItem()
                        .getItem() == ModItems.BANANA,
                "baby spawned at tick=" + stageTicks + " while the dropped banana remained untouched");
            beginEating();
        } else if (stageTicks >= 180) {
            check("breeding_beats_held_banana", false, "no baby after 180 ticks while player held a banana");
            check("breeding_beats_dropped_banana", false, "no baby after 180 ticks beside a dropped banana");
            beginEating();
        }
    }

    @SuppressWarnings("unchecked")
    private EntityGorilla findBreedingBaby() {
        List<EntityGorilla> nearby = world.getEntitiesWithinAABB(
            EntityGorilla.class,
            AxisAlignedBB.getBoundingBox(originX - 10, originY, originZ - 10, originX + 11, originY + 8, originZ + 11));
        return nearby.stream()
            .filter(candidate -> candidate != gorilla && candidate != secondGorilla && candidate.isChild())
            .findFirst()
            .orElse(null);
    }

    private void beginEating() {
        cleanupArenaEntities();
        stage = Stage.EATING;
        stageTicks = 0;
        player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        gorilla = spawnGorilla("GorillaQaEating", originX, originY + 1, originZ);
        gorilla.setHealth(20);
        gorilla.setHeldFoodForQa(new ItemStack(Items.apple));
        log("STAGE EATING");
    }

    private void tickEating() {
        if (stageTicks == 1) {
            check("eat_pose_start", gorilla.isEating() && gorilla.isSitting(), "eating and sitting on first tick");
        }
        if (stageTicks == 100) {
            check(
                "eat_window",
                gorilla.getHeldItem() != null && gorilla.getEatingTimeForQa() == 100,
                "food remains held through tick 100");
        }
        if (stageTicks == 101) {
            check(
                "eat_consume",
                gorilla.getHeldItem() == null && close(gorilla.getHealth(), 24),
                "consumed at tick 101 and healed 4");
        }
        if (stageTicks >= 102) {
            check(
                "eat_pose_release",
                !gorilla.isEating() && !gorilla.isSitting(),
                "released the eating sit after consumption");
            beginAttack();
        }
    }

    private void beginAttack() {
        cleanupArenaEntities();
        stage = Stage.ATTACK;
        stageTicks = 0;
        firstDamageTick = -1;
        damageAnimationTick = -1;
        gorilla = spawnGorilla("GorillaQaAttack", originX, originY + 1, originZ);
        pig = new AttackProbePig(world);
        pig.setPosition(originX + 1, originY + 1, originZ);
        pig.setCustomNameTag("GorillaQaTarget");
        pig.setHealth(20);
        world.spawnEntityInWorld(pig);
        targetStartHealth = pig.getHealth();
        gorilla.setAttackTarget(pig);
        gorilla.attackEntityAsMob(pig);
        log("STAGE ATTACK");
    }

    private void tickAttack() {
        pig.setPosition(originX + 1, originY + 1, originZ);
        pig.motionX = pig.motionY = pig.motionZ = 0;
        if (pig.getHealth() < targetStartHealth && firstDamageTick < 0) {
            firstDamageTick = stageTicks;
            damageAnimationTick = ((AttackProbePig) pig).animationTickAtDamage;
        }
        if (stageTicks >= 15) {
            check(
                "attack_delayed_hit",
                firstDamageTick == 11 && damageAnimationTick == EntityGorilla.ATTACK_HIT_TICK,
                "firstDamageTick=" + firstDamageTick + " animationTick=" + damageAnimationTick);
            check("attack_damage", close(targetStartHealth - pig.getHealth(), 7), "normal adult dealt 7 damage once");
            beginRiding();
        }
    }

    private void beginRiding() {
        cleanupArenaEntities();
        stage = Stage.RIDING;
        stageTicks = 0;
        mountTick = -1;
        gorilla = spawnGorilla("GorillaQaRideAdult", originX, originY + 1, originZ);
        secondGorilla = spawnGorilla("GorillaQaRideBaby", originX + 6, originY + 1, originZ);
        secondGorilla.setGrowingAge(-24_000);
        secondGorilla.setSilverback(false);
        if (rideStressRemaining > 0) {
            gorilla.getRNG()
                .setSeed(rideSeed);
            secondGorilla.getRNG()
                .setSeed(100 + rideSeed++);
            log("RIDE_SEED %d", rideSeed - 1);
        }
        log("STAGE RIDING");
    }

    private void tickRiding() {
        if (stageTicks % 20 == 0) log(
            "RIDE_ENTITY_TICKS wall=%d adult=%d baby=%d",
            stageTicks,
            gorilla.ticksExisted,
            secondGorilla.ticksExisted);
        if (stageTicks % 20 == 0) log(
            "RIDE_SAMPLE tick=%d adult=(%.3f,%.3f,%.3f) baby=(%.3f,%.3f,%.3f) dist=%.3f path=%s sitting=%s motion=(%.3f,%.3f) mounted=%s",
            stageTicks,
            gorilla.posX,
            gorilla.posY,
            gorilla.posZ,
            secondGorilla.posX,
            secondGorilla.posY,
            secondGorilla.posZ,
            secondGorilla.getDistanceToEntity(gorilla),
            !secondGorilla.getNavigator()
                .noPath(),
            secondGorilla.isSitting(),
            secondGorilla.motionX,
            secondGorilla.motionZ,
            secondGorilla.ridingEntity != null);
        if (secondGorilla.ridingEntity == gorilla) {
            if (mountTick < 0) {
                mountTick = stageTicks;
                return;
            }
            double offset = secondGorilla.posY - gorilla.posY;
            check("baby_mounts_parent", mountTick <= 120, "mounted at tick=" + mountTick);
            check("baby_mount_offset", Math.abs(offset - 1.0175D) < 0.12D, "verticalOffset=" + offset);
            afterRiding();
        } else if (stageTicks >= 240) {
            check("baby_mounts_parent", false, "not mounted after 240 ticks");
            afterRiding();
        }
    }

    private void afterRiding() {
        if (rideStressRemaining > 0) {
            if (--rideStressRemaining == 0) finish();
            else beginRiding();
        } else beginCaravan();
    }

    private void beginCaravan() {
        cleanupArenaEntities();
        stage = Stage.CARAVAN;
        stageTicks = 0;
        caravanSettlingTicks = 0;
        gorilla = spawnGorilla("GorillaQaCaravanSilver", originX, originY + 1, originZ);
        gorilla.setSilverback(true);
        gorilla.setSitting(true);
        // Ordinary sitting expires after75ticks. This assertion needs a stationary leader for its whole window.
        gorilla.setTamed(true);
        gorilla.forcedSit = true;
        secondGorilla = spawnGorilla("GorillaQaCaravanTwo", originX + 6, originY + 1, originZ);
        thirdGorilla = null;
        log("STAGE CARAVAN");
    }

    private void tickCaravan() {
        if (thirdGorilla == null) {
            if (secondGorilla.inCaravan() && secondGorilla.getCaravanHead() == gorilla) {
                thirdGorilla = spawnGorilla("GorillaQaCaravanThree", originX + 12, originY + 1, originZ);
                log("CARAVAN_SECOND_JOIN tick=%d", stageTicks);
            } else if (stageTicks >= 120) {
                check("caravan_chain", false, "first follower did not join the silverback within 120 ticks");
                beginForage();
            }
            return;
        }
        ++caravanSettlingTicks;
        if (caravanSettlingTicks % 20 == 0) log(
            "CARAVAN_SAMPLE tick=%d gaps=%.3f/%.3f headMotion=(%.3f,%.3f) middleMotion=(%.3f,%.3f) tailMotion=(%.3f,%.3f)",
            caravanSettlingTicks,
            secondGorilla.getDistanceToEntity(gorilla),
            thirdGorilla.getDistanceToEntity(secondGorilla),
            gorilla.motionX,
            gorilla.motionZ,
            secondGorilla.motionX,
            secondGorilla.motionZ,
            thirdGorilla.motionX,
            thirdGorilla.motionZ);
        if (caravanSettlingTicks >= 240) {
            boolean chain = secondGorilla.inCaravan() && thirdGorilla.inCaravan()
                && secondGorilla.getCaravanHead() == gorilla
                && thirdGorilla.getCaravanHead() == secondGorilla;
            check("caravan_chain", chain, "silverback <- adult <- adult");
            check(
                "caravan_gap",
                isParityCaravanGap(secondGorilla.getDistanceToEntity(gorilla))
                    && isParityCaravanGap(thirdGorilla.getDistanceToEntity(secondGorilla)),
                String.format(
                    Locale.ROOT,
                    "gaps=%.3f/%.3f",
                    secondGorilla.getDistanceToEntity(gorilla),
                    thirdGorilla.getDistanceToEntity(secondGorilla)));
            beginForage();
        }
    }

    private void beginForage() {
        cleanupArenaEntities();
        stage = Stage.FORAGE;
        stageTicks = 0;
        forageBreakTick = -1;
        int leafX = originX + 1;
        world.setBlock(leafX, originY + 1, originZ, Blocks.leaves, 3, 3);
        gorilla = spawnGorilla("GorillaQaForage", originX, originY + 1, originZ);
        gorilla.setSilverback(true);
        // The forage goal is ticked manually below; keep unrelated stroll AI from moving the probe away.
        gorilla.setSitting(true);
        gorilla.forceForageTargetForQa(leafX, originY + 1, originZ);
        log("STAGE FORAGE");
    }

    private void tickForage() {
        if (world.getBlock(originX + 1, originY + 1, originZ) != Blocks.air) {
            gorilla.tickForcedForageForQa();
            if (world.getBlock(originX + 1, originY + 1, originZ) == Blocks.air) forageBreakTick = stageTicks;
        } else if (forageBreakTick < 0) forageBreakTick = stageTicks;
        if (stageTicks >= 24) {
            check(
                "forage_break_timing",
                forageBreakTick == 21,
                "leaf removed after 21 reached-target ticks; actual=" + forageBreakTick);
            check(
                "forage_block_drop",
                countDrops(Item.getItemFromBlock(Blocks.leaves)) >= 1,
                "foraging spawned the block item itself");
            finish();
        }
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world != world
            || stage == Stage.IDLE
            || stage == Stage.COMPLETE) return;
        ++stageTicks;
        switch (stage) {
            case STARE:
                tickStare();
                break;
            case BREEDING:
                tickBreeding();
                break;
            case EATING:
                tickEating();
                break;
            case ATTACK:
                tickAttack();
                break;
            case RIDING:
                tickRiding();
                break;
            case CARAVAN:
                tickCaravan();
                break;
            case FORAGE:
                tickForage();
                break;
            default:
                break;
        }
    }

    private EntityGorilla spawnGorilla(String name, double x, double y, double z) {
        EntityGorilla entity = new EntityGorilla(world);
        entity.setPosition(x, y, z);
        entity.setCustomNameTag(name);
        entity.func_110163_bv();
        entity.setSilverback(false);
        entity.suppressRandomPosesForQa();
        world.spawnEntityInWorld(entity);
        return entity;
    }

    private void aimPlayerAtGorilla() {
        double dx = gorilla.posX - player.posX;
        double dy = gorilla.posY + gorilla.getEyeHeight() - (player.posY + player.getEyeHeight());
        double dz = gorilla.posZ - player.posZ;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        player.rotationYaw = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90;
        player.rotationPitch = (float) -(Math.atan2(dy, horizontal) * 180 / Math.PI);
        player.prevRotationYaw = player.rotationYaw;
        player.prevRotationPitch = player.rotationPitch;
    }

    private int countDrops(Item item) {
        @SuppressWarnings("unchecked")
        List<EntityItem> drops = world.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(originX - 4, originY, originZ - 4, originX + 5, originY + 6, originZ + 5));
        int count = 0;
        for (EntityItem drop : drops) {
            if (drop.getEntityItem() != null && drop.getEntityItem()
                .getItem() == item) count += drop.getEntityItem().stackSize;
        }
        return count;
    }

    private void finish() {
        chunks.close();
        stage = Stage.COMPLETE;
        log("COMPLETE passed=%d failed=%d", passed, failed);
        cleanupArenaEntities();
        removeQaPlayer();
        restoreGameRules();
    }

    private void check(String name, boolean condition, String details) {
        if (condition) {
            ++passed;
            log("PASS %s %s", name, details);
        } else {
            ++failed;
            log("FAIL %s %s", name, details);
        }
    }

    private static double attribute(EntityGorilla entity, net.minecraft.entity.ai.attributes.IAttribute attribute) {
        return entity.getEntityAttribute(attribute)
            .getAttributeValue();
    }

    private static boolean close(double actual, double expected) {
        return Math.abs(actual - expected) < 1.0E-4D;
    }

    private static boolean isParityCaravanGap(double gap) {
        return gap >= 2 && gap <= 2.8D;
    }

    private void prepareArena() {
        for (int x = originX - 18; x <= originX + 18; ++x) {
            for (int z = originZ - 18; z <= originZ + 18; ++z) {
                world.setBlock(x, originY, z, Blocks.grass);
                for (int y = originY + 1; y <= originY + 8; ++y) world.setBlockToAir(x, y, z);
            }
        }
    }

    private void cleanupArenaEntities() {
        if (world == null) return;
        AxisAlignedBB area = AxisAlignedBB
            .getBoundingBox(originX - 24, originY - 4, originZ - 24, originX + 25, originY + 16, originZ + 25);
        @SuppressWarnings("unchecked")
        List<net.minecraft.entity.Entity> entities = world
            .getEntitiesWithinAABB(net.minecraft.entity.Entity.class, area);
        for (net.minecraft.entity.Entity entity : entities) {
            if (entity != player) entity.setDead();
        }
        gorilla = secondGorilla = thirdGorilla = null;
        breedingBanana = null;
        pig = null;
    }

    private void cleanup() {
        chunks.close();
        cleanupArenaEntities();
        removeQaPlayer();
        restoreGameRules();
        stage = Stage.IDLE;
        stageTicks = 0;
    }

    private void removeQaPlayer() {
        if (world != null && player != null) {
            if (player.addedToChunk && world.getChunkProvider()
                .chunkExists(player.chunkCoordX, player.chunkCoordZ)) {
                world.getChunkFromChunkCoords(player.chunkCoordX, player.chunkCoordZ)
                    .removeEntity(player);
            }
            world.playerEntities.remove(player);
            player.setDead();
        }
        player = null;
    }

    private static void log(String format, Object... values) {
        MobRewind.LOG.info(PREFIX + String.format(Locale.ROOT, format, values));
    }

    private void restoreGameRules() {
        if (world != null) world.getGameRules()
            .setOrCreateGameRule("mobGriefing", Boolean.toString(previousMobGriefing));
    }

    private static final class QaPlayer extends FakePlayer {

        QaPlayer(WorldServer world, GameProfile profile) {
            super(world, profile);
        }
    }

    private static final class AttackProbePig extends EntityPig {

        private int animationTickAtDamage = -1;

        AttackProbePig(WorldServer world) {
            super(world);
        }

        @Override
        public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
            if (source.getEntity() instanceof EntityGorilla) {
                animationTickAtDamage = ((EntityGorilla) source.getEntity()).getAnimationTick();
            }
            return super.attackEntityFrom(source, amount);
        }
    }

    private static final class AlwaysTameGorilla extends EntityGorilla {

        AlwaysTameGorilla(WorldServer world) {
            super(world);
        }

        @Override
        protected boolean shouldTameFromBanana() {
            return true;
        }
    }
}

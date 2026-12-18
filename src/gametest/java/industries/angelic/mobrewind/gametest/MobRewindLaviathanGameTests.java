package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityCrimsonMosquito;
import industries.angelic.mobrewind.common.entity.EntityLaviathan;
import industries.angelic.mobrewind.common.entity.EntityLaviathanPart;
import industries.angelic.mobrewind.common.entity.EntityLaviathanSeat;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * The laviathan: it swims in lava and hardens to obsidian in water; magma cream heals it; saddled it seats four and,
 * with its tack too, the front rider steers it; and resting, its smoke lures a crimson mosquito into its beak.
 */
public final class MobRewindLaviathanGameTests {

    private MobRewindLaviathanGameTests() {}

    private static EntityLaviathan laviathan(TestContext t, double x, double z) {
        EntityLaviathan laviathan = t.spawn(EntityLaviathan::new, x, z);
        t.always(
            "its brain runs",
            () -> !t.brain(laviathan)
                .hasFailed());
        return laviathan;
    }

    /** A glass-walled pool three deep. */
    private static void pool(TestContext t, net.minecraft.block.Block liquid) {
        t.fill(-9, 0, -9, 9, 3, 9, Blocks.glass);
        t.fill(-8, 0, -8, 8, 2, 8, liquid);
        t.fill(-8, 3, -8, 8, 3, 8, Blocks.air);
    }

    private static boolean give(TestPlayer player, EntityLaviathan laviathan, ItemStack stack) {
        player.entity()
            .setCurrentItemOrArmor(0, stack);
        return laviathan.interact(player.entity());
    }

    @GameTest(timeout = 200, description = "a laviathan swims in lava unharmed")
    public static void swimsInLava(TestContext t) {
        pool(t, Blocks.lava);
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityLaviathan laviathan = laviathan(t, 0, 0);
        t.sequence()
            .waitUntil("it swims", laviathan::shouldSwim, 20)
            .waitTicks(150)
            .then(() -> {
                t.check(
                    laviathan.isEntityAlive() && laviathan.getHealth() == laviathan.getMaxHealth(),
                    "the lava hurt it");
                t.check(!laviathan.isObsidian(), "lava turned it to obsidian");
            })
            .succeed();
    }

    @GameTest(
        timeout = 700,
        description = "a laviathan swimming round a long lava pool keeps its head within 50 degrees of its body")
    public static void headStaysOnItsBody(TestContext t) {
        t.player("Watcher", 0, -20)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.fill(-7, -1, -15, 7, 5, 15, Blocks.glass);
        t.fill(-6, 0, -14, 6, 5, 14, Blocks.lava);
        EntityLaviathan laviathan = t.spawnAt(EntityLaviathan::new, 0, 2, -6, false);
        // Its body turns 4 degrees a tick; a heading turning faster left it behind, the head and neck swung off it.
        t.always(
            "its head stays within 50 degrees of its body",
            () -> Math.abs(MathHelper.wrapAngleTo180_float(laviathan.rotationYawHead - laviathan.renderYawOffset))
                <= 51);
        t.sequence()
            .waitTicks(600)
            .succeed();
    }

    @GameTest(
        timeout = 700,
        description = "laviathans in a lava lake with banks and pillars keep their heads and necks out of blocks")
    public static void neckStaysOutOfBlocks(TestContext t) {
        t.player("Watcher", 0, -20)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.fill(-15, 0, -15, 15, 0, 15, Blocks.stone);
        t.fill(-12, -3, -12, 12, 0, 12, Blocks.lava);
        t.fill(-12, 0, -12, 12, 0, 12, Blocks.air);
        t.fill(-4, -3, -4, -3, 2, -3, Blocks.stone);
        t.fill(5, -3, 2, 6, 2, 3, Blocks.stone);
        t.fill(-2, -3, 7, -1, 2, 8, Blocks.stone);
        t.fill(-12, 1, 13, 12, 4, 13, Blocks.stone);
        EntityLaviathan[] laviathans = { t.spawnAt(EntityLaviathan::new, -6, 0, 0, false),
            t.spawnAt(EntityLaviathan::new, 6, 0, -6, false) };
        int[] inBlocks = new int[1], ticks = new int[1];
        t.always("counting", () -> {
            for (EntityLaviathan laviathan : laviathans) {
                ticks[0]++;
                for (EntityLaviathanPart part : laviathan.theEntireNeck) if (!t.world()
                    .func_147461_a(part.boundingBox.contract(.05, .05, .05))
                    .isEmpty()) {
                        inBlocks[0]++;
                        break;
                    }
            }
            return true;
        });
        // Its neck reaches seven blocks out; held out regardless, it was in a bank or pillar a quarter of the time.
        t.sequence()
            .waitTicks(600)
            .then(
                () -> t.check(
                    inBlocks[0] <= ticks[0] / 20,
                    "its neck was in blocks " + inBlocks[0] + " of " + ticks[0] + " ticks"))
            .succeed();
    }

    @GameTest(timeout = 450, description = "a laviathan kept in water hardens into obsidian")
    public static void waterHardensIt(TestContext t) {
        pool(t, Blocks.water);
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityLaviathan laviathan = laviathan(t, 0, 0);
        int armor = laviathan.getTotalArmorValue();
        t.sequence()
            .waitUntil("it turns to obsidian", laviathan::isObsidian, 400)
            .then(
                () -> t.check(
                    laviathan.getTotalArmorValue() > armor,
                    "obsidian gave it armor " + laviathan.getTotalArmorValue() + " over " + armor))
            .succeed();
    }

    @GameTest(timeout = 40, description = "magma cream heals a laviathan")
    public static void magmaCreamHeals(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, -5)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityLaviathan laviathan = laviathan(t, 0, 0);
        t.sequence()
            .then(() -> {
                laviathan.setHealth(20);
                t.check(give(feeder, laviathan, new ItemStack(Items.magma_cream)), "it took no magma cream");
                t.check(Math.abs(laviathan.getHealth() - 30) < .01, "it has " + laviathan.getHealth() + " health");
            })
            .succeed();
    }

    public static final class RejectSeat {

        @SubscribeEvent
        public void onSpawn(EntityJoinWorldEvent event) {
            if (event.entity instanceof EntityLaviathanSeat) event.setCanceled(true);
        }
    }

    @GameTest(description = "a cancelled seat spawn leaves the player free to try again")
    public static void cancelledSeat(TestContext t) {
        TestPlayer rider = t.player("Rider", 0, -3);
        EntityLaviathan mob = laviathan(t, 0, 0);
        mob.setBodyGear(true);
        RejectSeat reject = new RejectSeat();
        MinecraftForge.EVENT_BUS.register(reject);
        try {
            give(rider, mob, null);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(reject);
        }
        t.check(rider.entity().ridingEntity == null && !mob.isVehicle(), "riding a cancelled seat");
        give(rider, mob, null);
        t.check(rider.entity().ridingEntity instanceof EntityLaviathanSeat, "could not retry");
        t.check(
            rider.entity().ridingEntity.getDistanceSqToEntity(mob) < 1,
            "seat spawned away from its mount before the first tick");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "control passes to the next rider immediately on dismount")
    public static void handOverControl(TestContext t) {
        TestPlayer a = t.player("One", 0, -3), b = t.player("Two", 1, -3);
        EntityLaviathan mob = laviathan(t, 0, 0);
        mob.setBodyGear(true);
        mob.setHeadGear(true);
        give(a, mob, null);
        give(b, mob, null);
        mob.onUpdate();
        EntityPlayer first = mob.getControllingPlayer();
        t.check(first == a.entity() || first == b.entity(), "neither rider controls the mount");
        EntityPlayer next = first == a.entity() ? b.entity() : a.entity();
        first.mountEntity(null);
        t.check(mob.getControllingPlayer() == next, "departed rider still controls the mount");
        next.mountEntity(null);
        t.check(mob.getControllingPlayer() == null, "empty mount still controlled");
        t.sequence()
            .succeed();
    }

    private static EntityLaviathan onLava(TestContext t, TestPlayer player) {
        EntityLaviathan mob = laviathan(t, 0, 0);
        mob.setBodyGear(true);
        mob.onUpdate();
        t.fill(-5, 0, -5, 5, 0, 5, Blocks.lava);
        t.check(give(player, mob, null) && player.entity().ridingEntity instanceof EntityLaviathanSeat, "no seat");
        player.entity().ridingEntity.updateRiderPosition();
        player.entity().rotationYaw = 0;
        return mob;
    }

    @GameTest(description = "a rider can step off a laviathan onto a bank ahead across lava")
    public static void dismountToBank(TestContext t) {
        TestPlayer player = t.player("Rider", 0, -3);
        EntityLaviathan mob = onLava(t, player);
        t.fill(-4, 0, 2, 4, 0, 4, Blocks.stone);
        player.entity()
            .mountEntity(null);
        t.check(
            player.entity().posZ >= t.z(2) && Math.abs(player.entity().posY - t.y(1)) < .001,
            "missed the bank at height " + t.y(1) + ", dismounted at " + player.entity().posY);
        t.check(!mob.isVehicle(), "still seated");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "a rider steps to the side when a low overhang blocks the bank ahead")
    public static void dismountAroundObstacle(TestContext t) {
        TestPlayer player = t.player("Rider", 0, -3);
        onLava(t, player);
        t.fill(-4, 0, 2, 4, 0, 4, Blocks.stone);
        t.fill(0, 2, 2, 0, 4, 4, Blocks.stone);
        player.entity()
            .mountEntity(null);
        t.check(
            Math.abs(player.entity().posX - t.x(0)) > .5 && Math.abs(player.entity().posY - t.y(1)) < .001,
            "did not sidestep the low ceiling");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "without a bank a dismount starts above the laviathan, clear of lava")
    public static void dismountOverLava(TestContext t) {
        TestPlayer player = t.player("Rider", 0, -3);
        EntityLaviathan mob = onLava(t, player);
        player.entity()
            .mountEntity(null);
        t.check(
            player.entity()
                .getDistanceSq(mob.posX, mob.boundingBox.maxY, mob.posZ) < .001,
            "expected the top at " + mob.boundingBox.maxY + ", dismounted at " + player.entity().posY);
        t.sequence()
            .succeed();
    }

    @GameTest(
        timeout = 300,
        description = "a saddled laviathan seats four, and with its tack the front rider steers it")
    public static void seatsFourAndSteers(TestContext t) {
        TestPlayer[] riders = new TestPlayer[5];
        for (int i = 0; i < 5; i++) riders[i] = t.player("Rider" + i, -6 + i * 3, -6)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        EntityLaviathan laviathan = laviathan(t, 0, 0);
        double[] start = new double[1];
        t.sequence()
            .then(() -> {
                t.check(give(riders[0], laviathan, new ItemStack(ModItems.STRADDLE_SADDLE)), "the saddle didn't take");
                t.check(laviathan.hasBodyGear(), "it has no saddle");
                for (int i = 0; i < 5; i++) give(riders[i], laviathan, null);
                int seated = 0;
                for (int i = 0; i < 4; i++)
                    seated += riders[i].entity().ridingEntity instanceof EntityLaviathanSeat ? 1 : 0;
                t.check(seated == 4, seated + " of the first four sat down");
                for (int i = 0; i < 4; i++) {
                    riders[i].entity().ridingEntity.updateRiderPosition();
                    double seat = laviathan.posY + laviathan.getMountedYOffset();
                    t.check(Math.abs(riders[i].entity().boundingBox.minY - seat + .35) < .001, "wrong rider height");
                }
                t.check(riders[4].entity().ridingEntity == null, "a fifth rider found a seat");
                t.check(laviathan.isVehicle(), "it doesn't know it carries anyone");
            })
            .waitTicks(5)
            .then(() -> {
                t.check(laviathan.getControllingPlayer() == null, "someone steers it without its tack");
                give(riders[4], laviathan, new ItemStack(ModItems.STRADDLE_HELMET));
                t.check(laviathan.hasHeadGear(), "the tack didn't take");
            })
            .waitUntil("a rider steers it", () -> laviathan.getControllingPlayer() != null, 5)
            .then(() -> {
                // Steering east.
                for (int i = 0; i < 4; i++) riders[i].steer(1, -90);
                start[0] = laviathan.posX;
            })
            .waitUntil("it goes where its rider steers", () -> laviathan.posX > start[0] + 3, 200)
            .then(() -> {
                for (int i = 0; i < 4; i++) {
                    riders[i].steer(0, Float.NaN);
                    riders[i].entity()
                        .mountEntity(null);
                }
            })
            .waitTicks(10)
            .then(() -> t.check(!laviathan.isVehicle(), "its seats outlived their riders"))
            .succeed();
    }

    @GameTest(timeout = 400, description = "a resting laviathan's smoke lures a crimson mosquito into its beak")
    public static void luresAMosquito(TestContext t) {
        pool(t, Blocks.lava);
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityLaviathan laviathan = laviathan(t, 0, 0);
        EntityCrimsonMosquito mosquito = t.spawnAt(EntityCrimsonMosquito::new, 6, 4, 6, false);
        t.sequence()
            .waitTicks(5)
            .waitUntil("its smoke draws the mosquito", () -> {
                laviathan.setChillTime(Math.max(laviathan.getChillTime(), 200));
                return mosquito.getLuringLaviathan() == laviathan.getEntityId();
            }, 40)
            .waitUntil("it snaps the mosquito up", () -> {
                if (laviathan.getChillTime() > 0) laviathan.setChillTime(Math.max(laviathan.getChillTime(), 100));
                return !mosquito.isEntityAlive();
            }, 300)
            .succeed();
    }

    @GameTest(timeout = 60, description = "a laviathan drops its saddle and tack when it dies")
    public static void dropsItsGear(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityLaviathan laviathan = laviathan(t, 0, 0);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(t.x(-5), t.y(-1), t.z(-5), t.x(5), t.y(5), t.z(5));
        t.sequence()
            .then(() -> {
                laviathan.setBodyGear(true);
                laviathan.setHeadGear(true);
                laviathan.attackEntityFrom(DamageSource.outOfWorld, 1000);
            })
            .waitTicks(25)
            .then(() -> {
                boolean saddle = false, tack = false;
                for (Object o : t.world()
                    .getEntitiesWithinAABB(EntityItem.class, box)) {
                    ItemStack stack = ((EntityItem) o).getEntityItem();
                    saddle |= stack.getItem() == ModItems.STRADDLE_SADDLE;
                    tack |= stack.getItem() == ModItems.STRADDLE_HELMET;
                }
                t.check(saddle && tack, "saddle " + saddle + ", tack " + tack);
            })
            .succeed();
    }
}

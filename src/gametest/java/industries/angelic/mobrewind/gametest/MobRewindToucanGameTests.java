package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.GameRules;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityToucan;

/**
 * The toucan: it eats fruit given to it or lying about and plants the fruit's sapling nearby, and an enchanted golden
 * apple makes it golden for good.
 */
public final class MobRewindToucanGameTests {

    private MobRewindToucanGameTests() {}

    private static EntityToucan toucan(TestContext t, double x, double z) {
        EntityToucan toucan = t.spawn(EntityToucan::new, x, z);
        t.always(
            "its brain runs",
            () -> !t.brain(toucan)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(toucan)
                .foreignWrites() == 0);
        return toucan;
    }

    private static boolean saplingNear(TestContext t, int meta) {
        for (int x = -10; x <= 10; x++) for (int y = -4; y <= 6; y++) for (int z = -10; z <= 10; z++) {
            int wx = (int) Math.floor(t.x(x)), wy = (int) Math.floor(t.y(y)), wz = (int) Math.floor(t.z(z));
            if (t.world()
                .getBlock(wx, wy, wz) == Blocks.sapling
                && t.world()
                    .getBlockMetadata(wx, wy, wz) == meta)
                return true;
        }
        return false;
    }

    @GameTest(timeout = 1700, description = "a toucan given an apple eats it and plants an oak sapling nearby")
    public static void plantsTheSaplingOfAFruit(TestContext t) {
        GameRules rules = t.world()
            .getGameRules();
        String before = rules.getGameRuleStringValue("mobGriefing");
        rules.setOrCreateGameRule("mobGriefing", "true");
        t.onEnd(() -> rules.setOrCreateGameRule("mobGriefing", before));
        t.fill(-10, -1, -10, 10, -1, 10, Blocks.grass);
        TestPlayer feeder = t.player("Feeder", 0, 2)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityToucan toucan = toucan(t, 0, 0);
        t.sequence()
            .then(() -> {
                feeder.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.apple));
                t.check(toucan.interact(feeder.entity()), "it won't take the apple");
            })
            .waitUntil("it eats the apple", () -> toucan.getHeldItem() == null, 40)
            .then(() -> t.check(toucan.getSaplingBlock() == Blocks.sapling, "it has no sapling in mind"))
            // A search that finds no spot waits 200 to 400 checks, as Alex's Mobs', before the next.
            .waitUntil("it plants an oak sapling", () -> saplingNear(t, 0), 1600)
            .then(() -> t.check(toucan.getSaplingBlock() == null, "it still has the sapling in mind"))
            .succeed();
    }

    @GameTest(timeout = 300, description = "a toucan flies to a banana lying out of reach and eats it")
    public static void eatsFruitLyingAbout(TestContext t) {
        t.player("Watcher", 0, -20)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityToucan toucan = toucan(t, -6, 0);
        EntityItem banana = new EntityItem(
            t.world(),
            t.x(6),
            t.y(0),
            t.z(0),
            new ItemStack(industries.angelic.mobrewind.common.item.ModItems.BANANA));
        t.world()
            .spawnEntityInWorld(banana);
        t.onEnd(banana::setDead);
        t.sequence()
            .waitUntil("it takes the banana", () -> banana.isDead, 250)
            .waitUntil("it means to plant a jungle sapling", () -> toucan.getSaplingBlock() == Blocks.sapling, 30)
            .succeed();
    }

    @GameTest(timeout = 100, description = "an enchanted golden apple makes a toucan golden for good")
    public static void goldenForGood(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, 2)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityToucan toucan = toucan(t, 0, 0);
        t.sequence()
            .then(() -> {
                feeder.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.golden_apple, 1, 1));
                t.check(toucan.interact(feeder.entity()), "it won't take the apple");
            })
            .waitUntil("it eats the apple", () -> toucan.getHeldItem() == null, 40)
            .then(() -> {
                t.check(toucan.isEnchanted() && toucan.isGolden(), "it isn't golden");
                t.check(toucan.getGoldenTime() == -1, "its gold wears off");
            })
            .succeed();
    }

    @GameTest(timeout = 1200, description = "a toucan aloft comes down to land after a while")
    public static void landsAfterAWhileAloft(TestContext t) {
        t.player("Watcher", 0, -20)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityToucan toucan = t.spawnAt(EntityToucan::new, 0, 8, 0, false);
        t.always(
            "its brain runs",
            () -> !t.brain(toucan)
                .hasFailed());
        toucan.setFlying(true);
        t.sequence()
            .waitUntil("it lands", () -> !toucan.isFlying() && toucan.onGround, 1100)
            .succeed();
    }
}

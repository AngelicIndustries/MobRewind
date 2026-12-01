package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.enchantment.StraddleEnchantments;
import industries.angelic.mobrewind.common.entity.EntityBoneSerpent;
import industries.angelic.mobrewind.common.entity.EntityStraddleboard;
import industries.angelic.mobrewind.common.item.ModItems;

/** The bone serpent: off land at once, and a friend on a serpent-friend straddleboard is escorted, never bitten. */
public final class MobRewindSerpentGameTests {

    private MobRewindSerpentGameTests() {}

    /** A lava pool 15 across, flush with the arena floor, {@code depth} deep, its north edge at z = 0. */
    private static void pool(TestContext t, int depth) {
        t.fill(-7, -depth, 0, 7, -1, 14, Blocks.lava);
    }

    private static void watcher(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    @GameTest(
        timeout = 300,
        description = "a serpent lying on the lip of a lava pool, most of it over the lava, gets in")
    public static void escapesTheLip(TestContext t) {
        pool(t, 2);
        watcher(t);
        EntityBoneSerpent serpent = t.spawnAt(EntityBoneSerpent::new, -0.06, 0, -0.29, false);
        t.always(
            "its brain runs",
            () -> !t.brain(serpent)
                .hasFailed());
        t.sequence()
            .waitUntil("it is in the lava", serpent::isInLiquid, 200)
            .succeed();
    }

    @GameTest(
        timeout = 300,
        description = "a serpent on the bank with its middle over the edge lava block, on the lava side of its centre, gets in")
    public static void escapesFromOverTheEdgeBlock(TestContext t) {
        // The lava west of x = 0. Its middle 0.05 short of the edge block's centre, toward the lava, it rests on the
        // bank by 0.05: the way from it through the edge block points back onto the bank.
        t.fill(-8, -2, -4, -1, -1, 4, Blocks.lava);
        watcher(t);
        EntityBoneSerpent serpent = t.spawn(EntityBoneSerpent::new, -1.05, 0);
        t.always(
            "its brain runs",
            () -> !t.brain(serpent)
                .hasFailed());
        t.sequence()
            .waitUntil("it is in the lava", serpent::isInLiquid, 200)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a serpent stranded four blocks inland crawls back into the lava")
    public static void crawlsBackFromInland(TestContext t) {
        pool(t, 2);
        watcher(t);
        EntityBoneSerpent serpent = t.spawn(EntityBoneSerpent::new, 2, -4);
        t.always(
            "its brain runs",
            () -> !t.brain(serpent)
                .hasFailed());
        t.sequence()
            .waitUntil("it is in the lava", serpent::isInLiquid, 300)
            .succeed();
    }

    /** A rider on a serpent-friend board floating on the lava at {@code dx, dz}. */
    private static TestPlayer friend(TestContext t, double dx, double dz) {
        ItemStack stack = new ItemStack(ModItems.STRADDLEBOARD);
        stack.addEnchantment(StraddleEnchantments.SERPENTFRIEND, 1);
        EntityStraddleboard board = new EntityStraddleboard(t.world());
        board.setItemStack(stack);
        board.setLocationAndAngles(t.x(dx), t.y(-0.2), t.z(dz), 0, 0);
        t.world()
            .spawnEntityInWorld(board);
        t.onEnd(board::setDead);
        TestPlayer rider = t.player("Friend", dx, dz)
            .undying()
            .ride(board);
        return rider;
    }

    @GameTest(
        timeout = 700,
        description = "a serpent swims over to a friend's serpent-friend board and stays near it, never taking them as prey")
    public static void escortsAFriend(TestContext t) {
        pool(t, 3);
        TestPlayer rider = friend(t, -5, 2);
        EntityBoneSerpent serpent = t.spawnAt(EntityBoneSerpent::new, 5, -3, 12, false);
        t.always(
            "its brain runs",
            () -> !t.brain(serpent)
                .hasFailed());
        t.always("the friend is never its prey", () -> serpent.getAttackTarget() != rider.entity());
        t.sequence()
            .waitUntil("it is within 8 blocks of the board", () -> horizontal(serpent, rider) < 8, 500)
            .waitTicks(100)
            .then(() -> t.check(horizontal(serpent, rider) < 12, "it left the board: " + horizontal(serpent, rider)))
            .succeed();
    }

    @GameTest(timeout = 300, description = "a friend on a serpent-friend board who hits a serpent isn't hunted for it")
    public static void forgivesAFriend(TestContext t) {
        pool(t, 3);
        TestPlayer rider = friend(t, 0, 4);
        EntityBoneSerpent serpent = t.spawnAt(EntityBoneSerpent::new, 0, -3, 7, false);
        t.sequence()
            .waitTicks(20)
            .then(() -> rider.attack(serpent))
            .waitTicks(100)
            .then(() -> t.check(serpent.getAttackTarget() != rider.entity(), "it hunts the friend who hit it"))
            .succeed();
    }

    private static double horizontal(EntityBoneSerpent serpent, TestPlayer rider) {
        double dx = serpent.posX - rider.entity().posX, dz = serpent.posZ - rider.entity().posZ;
        return Math.sqrt(dx * dx + dz * dz);
    }
}

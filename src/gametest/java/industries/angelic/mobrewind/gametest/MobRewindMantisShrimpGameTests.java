package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.GameRules;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.api.mantisshrimp.MantisShrimpRegistry;
import industries.angelic.mobrewind.common.entity.EntityMantisShrimp;
import industries.angelic.mobrewind.common.item.ModItems;

/** The mantis shrimp: it punches prey, mines what it is shown, fries rice and comes to its food. */
public final class MobRewindMantisShrimpGameTests {

    private MobRewindMantisShrimpGameTests() {}

    /** A sea 3 deep, flush with the floor, west of x = 3. */
    private static void sea(TestContext t) {
        t.fill(-14, -3, -8, 2, -1, 8, Blocks.water);
    }

    private static void watcher(TestContext t) {
        t.player("Watcher", 10, -16)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    private static void runs(TestContext t, EntityMantisShrimp shrimp) {
        t.always(
            "its brain runs",
            () -> !t.brain(shrimp)
                .hasFailed());
    }

    private static void griefing(TestContext t) {
        GameRules rules = t.world()
            .getGameRules();
        String before = rules.getGameRuleStringValue("mobGriefing");
        rules.setOrCreateGameRule("mobGriefing", "true");
        t.onEnd(() -> rules.setOrCreateGameRule("mobGriefing", before));
    }

    @GameTest(timeout = 500, description = "a mantis shrimp finds a squid in the sea and punches it")
    public static void punchesASquid(TestContext t) {
        sea(t);
        watcher(t);
        EntitySquid squid = t.spawnAt(EntitySquid::new, -8, -2, 4, true);
        EntityMantisShrimp shrimp = t.spawnAt(EntityMantisShrimp::new, -4, -3, -4, false);
        runs(t, shrimp);
        t.sequence()
            .waitUntil(
                "the squid is hurt",
                () -> squid.getHealth() < squid.getMaxHealth() || !squid.isEntityAlive(),
                400)
            .succeed();
    }

    @GameTest(
        timeout = 600,
        description = "a mantis shrimp ordered to mine, holding cobblestone, punches out cobblestone by the water")
    public static void minesWhatItHolds(TestContext t) {
        sea(t);
        griefing(t);
        TestPlayer owner = t.player("Owner", 10, -10);
        t.setBlock(-8, -2, 0, Blocks.cobblestone);
        EntityMantisShrimp shrimp = t.spawnAt(EntityMantisShrimp::new, -3, -3, 0, false);
        shrimp.setTamed(true);
        shrimp.func_152115_b(
            owner.entity()
                .getUniqueID()
                .toString());
        shrimp.setCommand(3);
        shrimp.setCurrentItemOrArmor(0, new ItemStack(Blocks.cobblestone));
        runs(t, shrimp);
        t.sequence()
            .waitUntil(
                "the cobblestone is gone",
                () -> t.world()
                    .getBlock((int) Math.floor(t.x(-8)), (int) t.y(-2), (int) Math.floor(t.z(0))) != Blocks.cobblestone,
                500)
            .succeed();
    }

    @GameTest(timeout = 900, description = "a mantis shrimp holding rice goes to a furnace and fries it")
    public static void friesRice(TestContext t) {
        watcher(t);
        // Lighting the furnace is a block change; and rice is what the ore dictionary or a mod says, so wheat is
        // made rice here.
        griefing(t);
        java.util.function.Predicate<ItemStack> wheat = s -> s.getItem() == Items.wheat;
        MantisShrimpRegistry.registerRice(wheat);
        t.onEnd(() -> MantisShrimpRegistry.unregisterRice(wheat));
        t.setBlock(5, 0, 0, Blocks.furnace);
        EntityMantisShrimp shrimp = t.spawn(EntityMantisShrimp::new, -3, 0);
        shrimp.setCurrentItemOrArmor(0, new ItemStack(Items.wheat, 3));
        runs(t, shrimp);
        t.sequence()
            .waitUntil(
                "it holds fried rice",
                () -> shrimp.getHeldItem() != null && shrimp.getHeldItem()
                    .getItem() == ModItems.SHRIMP_FRIED_RICE,
                800)
            .succeed();
    }

    @GameTest(timeout = 300, description = "a mantis shrimp comes to a player holding a tropical fish")
    public static void comesToItsFood(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 6, 0);
        feeder.entity()
            .setCurrentItemOrArmor(0, new ItemStack(Items.fish, 1, 2));
        EntityMantisShrimp shrimp = t.spawn(EntityMantisShrimp::new, -2, 0);
        runs(t, shrimp);
        t.sequence()
            .waitUntil("it is near the player", () -> feeder.distanceTo(shrimp) < 3, 250)
            .succeed();
    }
}

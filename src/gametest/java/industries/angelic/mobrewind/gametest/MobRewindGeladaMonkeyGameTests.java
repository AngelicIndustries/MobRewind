package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.GameRules;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityGeladaMonkey;

/** The gelada monkey: its troop fights back, leaders square off, it clears grass when fed, and monkeys groom. */
public final class MobRewindGeladaMonkeyGameTests {

    private MobRewindGeladaMonkeyGameTests() {}

    private static void runs(TestContext t, EntityGeladaMonkey monkey) {
        t.always(
            "its brain runs",
            () -> !t.brain(monkey)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(monkey)
                .foreignWrites() == 0);
    }

    private static EntityGeladaMonkey monkey(TestContext t, double x, double z, boolean leader) {
        EntityGeladaMonkey monkey = t.spawn(EntityGeladaMonkey::new, x, z);
        monkey.setLeader(leader);
        runs(t, monkey);
        return monkey;
    }

    @GameTest(timeout = 300, description = "a player hits a gelada and its troop comes at them")
    public static void troopFightsBack(TestContext t) {
        TestPlayer player = t.player("Attacker", 0, -3)
            .undying();
        EntityGeladaMonkey struck = monkey(t, 0, 0, false);
        EntityGeladaMonkey other = monkey(t, 3, 2, false);
        monkey(t, -3, 2, false);
        t.sequence()
            .waitTicks(5)
            .then(() -> player.attack(struck))
            .waitUntil("another of the troop goes for the player", () -> other.getAttackTarget() == player.entity(), 60)
            .waitUntil("they hurt the player", player::wasHurt, 200)
            .succeed();
    }

    @GameTest(timeout = 900, description = "two gelada leaders square off unharmed, then give up the fight")
    public static void leadersSquareOff(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityGeladaMonkey a = monkey(t, -2, 0, true), b = monkey(t, 2, 0, true);
        t.always("neither is hurt", () -> a.getHealth() == a.getMaxHealth() && b.getHealth() == b.getMaxHealth());
        t.sequence()
            .waitUntil("they square off", () -> a.getAttackTarget() == b || b.getAttackTarget() == a, 400)
            .waitUntil("they give up", () -> a.getAttackTarget() == null && b.getAttackTarget() == null, 450)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a gelada fed wheat clears the grass about it")
    public static void clearsGrassWhenFed(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, -4);
        GameRules rules = t.world()
            .getGameRules();
        String griefing = rules.getGameRuleStringValue("mobGriefing");
        rules.setOrCreateGameRule("mobGriefing", "true");
        t.onEnd(() -> rules.setOrCreateGameRule("mobGriefing", griefing));
        int[][] tufts = { { 2, 0 }, { -2, 1 }, { 1, 2 }, { -1, -2 } };
        for (int[] tuft : tufts) {
            t.setBlock(tuft[0], 0, tuft[1], Blocks.tallgrass);
            t.world()
                .setBlockMetadataWithNotify(
                    MathHelper.floor_double(t.x(tuft[0])),
                    MathHelper.floor_double(t.y(0)),
                    MathHelper.floor_double(t.z(tuft[1])),
                    1,
                    2);
        }
        EntityGeladaMonkey monkey = monkey(t, 0, 0, false);
        t.sequence()
            .waitTicks(5)
            .then(() -> {
                feeder.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.wheat));
                t.check(monkey.interact(feeder.entity()), "it won't take the wheat");
            })
            .waitUntil("it clears a tuft", () -> {
                for (int[] tuft : tufts) if (t.world()
                    .getBlock(
                        MathHelper.floor_double(t.x(tuft[0])),
                        MathHelper.floor_double(t.y(0)),
                        MathHelper.floor_double(t.z(tuft[1])))
                    != Blocks.tallgrass) return true;
                return false;
            }, 350)
            .succeed();
    }

    @GameTest(timeout = 900, description = "a gelada grooms another")
    public static void groomsAnother(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityGeladaMonkey a = monkey(t, -1, 0, false), b = monkey(t, 1, 0, false);
        // Kept from strolling more than the 15 blocks it looks for a monkey within while its first wait runs out.
        t.turnOff(a, "stroll");
        t.turnOff(b, "stroll");
        t.sequence()
            .waitUntil(
                "one grooms the other",
                () -> a.groomerId == b.getEntityId() || b.groomerId == a.getEntityId(),
                850)
            .succeed();
    }
}

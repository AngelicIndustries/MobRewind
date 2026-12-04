package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntitySilverfish;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntitySkreecher;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * The skreecher: it clings to a low ceiling, follows a player along it and claps, setting monsters nearby on them, and
 * a player killing it gets its soul.
 */
public final class MobRewindSkreecherGameTests {

    private MobRewindSkreecherGameTests() {}

    /** A stone roof three blocks over the floor, a cave of sorts. */
    private static void roof(TestContext t) {
        t.fill(-12, 3, -12, 12, 3, 12, Blocks.stone);
    }

    private static EntitySkreecher skreecher(TestContext t, double x, double z) {
        EntitySkreecher skreecher = t.spawn(EntitySkreecher::new, x, z);
        t.always(
            "its brain runs",
            () -> !t.brain(skreecher)
                .hasFailed());
        return skreecher;
    }

    @GameTest(timeout = 100, description = "a skreecher under a low ceiling clings to it")
    public static void clingsToTheCeiling(TestContext t) {
        roof(t);
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntitySkreecher skreecher = skreecher(t, 0, 0);
        double y = skreecher.posY;
        t.sequence()
            .waitUntil("it clings", skreecher::isClinging, 40)
            .waitUntil("it rises to the ceiling", () -> skreecher.posY > y + .5, 50)
            .succeed();
    }

    @GameTest(timeout = 700, description = "a skreecher wandering on a small ceiling keeps to it")
    public static void keepsToItsCeiling(TestContext t) {
        t.fill(-4, 3, -4, 4, 3, 4, Blocks.stone);
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntitySkreecher skreecher = skreecher(t, 0, 0);
        t.sequence()
            .waitUntil("it clings", skreecher::isClinging, 40)
            .then(() -> t.always("it keeps clinging", skreecher::isClinging))
            .waitTicks(600)
            .succeed();
    }

    @GameTest(
        timeout = 400,
        description = "a skreecher follows a player along the ceiling, claps and sets a silverfish on them")
    public static void clapsAndRaisesTheAlarm(TestContext t) {
        roof(t);
        TestPlayer diver = t.player("Caver", 4, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        diver.undying();
        EntitySkreecher skreecher = skreecher(t, -4, 0);
        EntitySilverfish silverfish = t.spawnVanilla(EntitySilverfish::new, -10, 8);
        t.sequence()
            .waitUntil("it claps", skreecher::isClapping, 300)
            .waitUntil("the silverfish goes for the player", () -> silverfish.getEntityToAttack() == diver.entity(), 60)
            .succeed();
    }

    @GameTest(timeout = 40, description = "a player killing a skreecher gets its soul")
    public static void dropsItsSoul(TestContext t) {
        TestPlayer hunter = t.player("Hunter", 0, -4)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        hunter.undying();
        EntitySkreecher skreecher = skreecher(t, 0, 0);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(t.x(-3), t.y(-1), t.z(-3), t.x(3), t.y(4), t.z(3));
        t.sequence()
            .then(() -> skreecher.attackEntityFrom(DamageSource.causePlayerDamage(hunter.entity()), 10))
            .waitTicks(3)
            .then(() -> {
                boolean soul = false;
                for (Object o : t.world()
                    .getEntitiesWithinAABB(EntityItem.class, box))
                    soul |= ((EntityItem) o).getEntityItem()
                        .getItem() == ModItems.SKREECHER_SOUL;
                t.check(soul, "no skreecher soul dropped");
            })
            .succeed();
    }
}

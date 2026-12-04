package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityFarseer;

/**
 * The farseer: unseen until a player comes near, it climbs out of a portal untouchable, then beams players from afar
 * through their armor and claws them up close; and it comes only near the edge of the world.
 */
public final class MobRewindFarseerGameTests {

    private MobRewindFarseerGameTests() {}

    private static EntityFarseer farseer(TestContext t, double x, double z) {
        EntityFarseer farseer = t.spawnAt(EntityFarseer::new, x, 1, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(farseer)
                .hasFailed());
        return farseer;
    }

    @GameTest(
        timeout = 200,
        description = "a farseer hangs unseen until a player comes within nine blocks, then climbs out of its portal untouchable")
    public static void emergesNearAPlayer(TestContext t) {
        TestPlayer watcher = t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityFarseer farseer = farseer(t, 0, 0);
        t.sequence()
            .waitTicks(40)
            .then(() -> {
                t.check(farseer.isInvisible() && !farseer.hasEmerged(), "it showed itself with no one near");
                watcher.entity()
                    .setPositionAndUpdate(t.x(0), t.y(0), t.z(-5));
            })
            .waitUntil("it climbs out", () -> farseer.getAnimation() == EntityFarseer.ANIMATION_EMERGE, 5)
            .waitTicks(5)
            .then(
                () -> t.check(
                    !farseer.attackEntityFrom(DamageSource.generic, 10),
                    "it was hurt coming through its portal"))
            .waitUntil(
                "it is out",
                () -> farseer.isOut() && !farseer.isInvisible()
                    && farseer.getAnimation() != EntityFarseer.ANIMATION_EMERGE,
                60)
            .then(() -> t.check(farseer.attackEntityFrom(DamageSource.generic, 1), "it can't be hurt once out"))
            .succeed();
    }

    @GameTest(timeout = 400, description = "a farseer beams a player in sight from afar")
    public static void beamsFromAfar(TestContext t) {
        TestPlayer victim = t.player("Victim", 8, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        victim.undying();
        EntityFarseer farseer = farseer(t, 0, 0);
        t.sequence()
            .waitUntil("it is out", farseer::isOut, 80)
            .waitUntil("it beams the player", farseer::hasLaser, 100)
            .waitUntil("the beam hurts the player", victim::wasHurt, 100)
            .succeed();
    }

    @GameTest(timeout = 700, description = "a farseer claws a player up close")
    public static void clawsUpClose(TestContext t) {
        TestPlayer victim = t.player("Victim", 1.5, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        victim.undying();
        EntityFarseer farseer = farseer(t, 0, 0);
        boolean[] struck = new boolean[1];
        t.always("tracking", () -> {
            for (boolean b : farseer.isStriking) struck[0] |= b;
            return true;
        });
        t.sequence()
            .waitUntil("it is out", farseer::isOut, 80)
            // Just over two blocks off it may beam a volley of seven first.
            .waitUntil("its claws hurt the player", () -> struck[0] && victim.wasHurt(), 600)
            .succeed();
    }

    @GameTest(timeout = 20, description = "a farseer's beam goes through diamond armor")
    public static void beamPiercesArmor(TestContext t) {
        TestPlayer victim = t.player("Victim", 4, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        TestPlayer bare = t.player("Bare", -4, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        EntityFarseer farseer = farseer(t, 0, 0);
        t.sequence()
            .then(() -> {
                victim.entity()
                    .setCurrentItemOrArmor(1, new ItemStack(Items.diamond_boots));
                victim.entity()
                    .setCurrentItemOrArmor(2, new ItemStack(Items.diamond_leggings));
                victim.entity()
                    .setCurrentItemOrArmor(3, new ItemStack(Items.diamond_chestplate));
                victim.entity()
                    .setCurrentItemOrArmor(4, new ItemStack(Items.diamond_helmet));
                // Both lose the same, what the difficulty makes of 8.
                float lost = victim.entity()
                    .getHealth(),
                    bareLost = bare.entity()
                        .getHealth();
                victim.entity()
                    .attackEntityFrom(EntityFarseer.beamDamage(farseer), 8);
                bare.entity()
                    .attackEntityFrom(EntityFarseer.beamDamage(farseer), 8);
                lost -= victim.entity()
                    .getHealth();
                bareLost -= bare.entity()
                    .getHealth();
                t.check(
                    lost > 0 && Math.abs(lost - bareLost) < .01,
                    "the armored player lost " + lost + ", the bare one " + bareLost);
            })
            .succeed();
    }

    @GameTest(timeout = 20, description = "farseers come only near the edge of the world")
    public static void spawnsOnlyNearTheEdge(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityFarseer farseer = farseer(t, 0, 0);
        t.sequence()
            .then(() -> {
                t.check(!farseer.getCanSpawnHere(), "it would spawn far from the edge");
                t.check(EntityFarseer.distanceToWorldEdge(29999950, 12) < 100, "the edge is not near the edge");
                t.check(EntityFarseer.distanceToWorldEdge(-40, -29999900) < 100, "the far side is not near the edge");
                t.check(EntityFarseer.distanceToWorldEdge(1000, 1000) > 100, "the middle is near the edge");
            })
            .succeed();
    }
}

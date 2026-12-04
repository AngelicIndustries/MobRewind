package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.init.Blocks;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityCachalotWhale;

/** The cachalot: it breathes, hunts squid by echo, charges what hurts it, sleeps at night and its calf follows. */
public final class MobRewindCachalotGameTests {

    private MobRewindCachalotGameTests() {}

    /**
     * A glass tank 41 across and 12 deep on the floor, open on top; it clears itself after the test, as the arena's
     * own reset reaches 10 blocks up only.
     */
    private static void sea(TestContext t) {
        t.fill(-20, 0, -20, 20, 11, 20, Blocks.glass);
        t.fill(-19, 0, -19, 19, 11, 19, Blocks.water);
        t.onEnd(() -> t.fill(-20, 0, -20, 20, 12, 20, Blocks.air));
        t.player("Watcher", 0, -26)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    private static void runs(TestContext t, EntityCachalotWhale whale) {
        t.always(
            "its brain runs",
            () -> !t.brain(whale)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(whale)
                .foreignWrites() == 0);
    }

    @GameTest(timeout = 400, description = "a cachalot short of air at the bottom surfaces and breathes")
    public static void surfacesToBreathe(TestContext t) {
        sea(t);
        EntityCachalotWhale whale = t.spawnAt(EntityCachalotWhale::new, 0, 1, 0, false);
        whale.setAir(100);
        runs(t, whale);
        t.sequence()
            .waitUntil("it has its air back", () -> whale.getAir() == EntityCachalotWhale.MAX_AIR, 300)
            .succeed();
    }

    @GameTest(timeout = 800, description = "a cachalot finds a squid by its echoes, charges it and seizes or hurts it")
    public static void huntsASquid(TestContext t) {
        sea(t);
        EntitySquid squid = t.spawnAt(EntitySquid::new, 10, 5, 8, true);
        EntityCachalotWhale whale = t.spawnAt(EntityCachalotWhale::new, -10, 5, -8, false);
        runs(t, whale);
        t.sequence()
            .waitUntil(
                "the squid is seized or hurt",
                () -> whale.isGrabbing() || squid.getHealth() < squid.getMaxHealth() || !squid.isEntityAlive(),
                700)
            .succeed();
    }

    @GameTest(timeout = 500, description = "a cachalot hurt by a swimmer charges and hits them")
    public static void chargesWhoHurtsIt(TestContext t) {
        sea(t);
        TestPlayer swimmer = t.player("Swimmer", 8, 0)
            .undying();
        EntityCachalotWhale whale = t.spawnAt(EntityCachalotWhale::new, -10, 5, 0, false);
        runs(t, whale);
        t.sequence()
            .waitTicks(5)
            .then(() -> whale.attackEntityFrom(DamageSource.causePlayerDamage(swimmer.entity()), 1))
            .waitUntil("it hit the swimmer", swimmer::wasHurt, 400)
            .succeed();
    }

    @GameTest(timeout = 300, description = "a cachalot sleeps at night, hanging still in the water")
    public static void sleepsAtNight(TestContext t) {
        sea(t);
        long time = t.world()
            .getWorldTime();
        t.world()
            .setWorldTime(19000);
        t.onEnd(
            () -> t.world()
                .setWorldTime(time));
        EntityCachalotWhale whale = t.spawnAt(EntityCachalotWhale::new, 0, 5, 0, false);
        runs(t, whale);
        t.sequence()
            .waitUntil("it sleeps", whale::isSleeping, 100)
            .waitTicks(60)
            .then(() -> t.check(whale.isSleeping(), "it woke"))
            .succeed();
    }

    @GameTest(timeout = 600, description = "a calf swims back to within 10 blocks of its mother")
    public static void calfFollowsItsMother(TestContext t) {
        sea(t);
        EntityCachalotWhale mother = t.spawnAt(EntityCachalotWhale::new, -12, 5, -12, false);
        EntityCachalotWhale calf = t.spawnAt(EntityCachalotWhale::new, 12, 5, 12, false);
        calf.setGrowingAge(-24000);
        runs(t, calf);
        t.sequence()
            .waitUntil("it is within 10 blocks of its mother", () -> calf.getDistanceToEntity(mother) < 10, 500)
            .succeed();
    }
}

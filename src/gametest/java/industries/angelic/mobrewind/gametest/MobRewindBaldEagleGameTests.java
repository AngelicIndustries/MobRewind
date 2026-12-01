package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityBaldEagle;
import industries.angelic.mobrewind.common.entity.EntityRaccoon;
import industries.angelic.mobrewind.common.item.ModItems;

/** The bald eagle: it hunts and carries off small prey, lands, and perches on, launches from and returns to a glove. */
public final class MobRewindBaldEagleGameTests {

    private MobRewindBaldEagleGameTests() {}

    private static void watcher(TestContext t) {
        t.player("Watcher", 0, -16)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    private static void runs(TestContext t, EntityBaldEagle eagle) {
        t.always(
            "its brain runs",
            () -> !t.brain(eagle)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(eagle)
                .foreignWrites() == 0);
    }

    /** A falconer holding a glove, owning {@code eagle}. */
    private static TestPlayer falconer(TestContext t, EntityBaldEagle eagle, double dx, double dz) {
        TestPlayer owner = t.player("Falconer", dx, dz)
            .undying();
        owner.entity()
            .setCurrentItemOrArmor(0, new ItemStack(ModItems.FALCONRY_GLOVE));
        eagle.setTamed(true);
        eagle.func_152115_b(
            owner.entity()
                .getUniqueID()
                .toString());
        return owner;
    }

    @GameTest(timeout = 600, description = "a bald eagle finds a raccoon by itself and hunts it")
    public static void huntsARaccoon(TestContext t) {
        watcher(t);
        EntityRaccoon raccoon = t.spawn(EntityRaccoon::new, 10, 0);
        EntityBaldEagle eagle = t.spawn(EntityBaldEagle::new, -6, 0);
        runs(t, eagle);
        t.sequence()
            .waitUntil(
                "the raccoon is hurt or carried",
                () -> raccoon.ridingEntity == eagle || raccoon.getHealth() < raccoon.getMaxHealth()
                    || !raccoon.isEntityAlive(),
                500)
            .succeed();
    }

    @GameTest(
        timeout = 500,
        description = "a flying bald eagle sent at a chicken grabs it and flies off with it; on foot it would bite")
    public static void carriesOffAChicken(TestContext t) {
        watcher(t);
        EntityChicken chicken = t.spawnVanilla(EntityChicken::new, 6, 0);
        EntityBaldEagle eagle = t.spawnAt(EntityBaldEagle::new, -6, 4, 0, false);
        eagle.setFlying(true);
        runs(t, eagle);
        t.sequence()
            .then(() -> eagle.setAttackTarget(chicken))
            .waitUntil("it carries the chicken", () -> chicken.ridingEntity == eagle, 400)
            .waitTicks(20)
            .then(() -> t.check(eagle.isFlying(), "it landed with its catch"))
            .succeed();
    }

    @GameTest(
        timeout = 1400,
        description = "a bald eagle flying above the ground lands, at the latest after 500 ticks aloft and a circle")
    public static void lands(TestContext t) {
        watcher(t);
        EntityBaldEagle eagle = t.spawnAt(EntityBaldEagle::new, 0, 6, 0, false);
        eagle.setFlying(true);
        runs(t, eagle);
        t.sequence()
            .waitUntil("it is on the ground", () -> !eagle.isFlying() && eagle.onGround, 1300)
            .succeed();
    }

    @GameTest(
        timeout = 300,
        description = "a bald eagle perched on a walking falconer's glove stays on it, turned by the glove alone")
    public static void staysPerched(TestContext t) {
        EntityBaldEagle eagle = t.spawn(EntityBaldEagle::new, 1, 0);
        TestPlayer owner = falconer(t, eagle, 0, 0);
        runs(t, eagle);
        t.sequence()
            .waitTicks(5)
            .then(() -> t.check(eagle.perch(owner.entity()), "it didn't perch"))
            .then(() -> owner.walkTo(0, 10))
            .waitTicks(150)
            .then(() -> t.check(eagle.isPerched() && eagle.perchOwner() == owner.entity(), "it left the glove"))
            .succeed();
    }

    @GameTest(timeout = 500, description = "a bald eagle launched with nothing to hunt flies back to the glove")
    public static void returnsToTheGlove(TestContext t) {
        EntityBaldEagle eagle = t.spawnAt(EntityBaldEagle::new, 8, 3, 0, false);
        TestPlayer owner = falconer(t, eagle, -4, 0);
        runs(t, eagle);
        t.sequence()
            .then(() -> {
                eagle.setLaunched(true);
                eagle.setFlying(true);
            })
            .waitUntil("it perches on the glove", () -> eagle.perchOwner() == owner.entity(), 400)
            .succeed();
    }
}

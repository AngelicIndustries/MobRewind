package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityKomodoDragon;

/** The komodo dragon: adults jostle, it eats what it finds, and a rider steers it. */
public final class MobRewindKomodoGameTests {

    private MobRewindKomodoGameTests() {}

    private static void watcher(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    @GameTest(timeout = 900, description = "two adult komodo dragons in a pen pair up and jostle")
    public static void adultsJostle(TestContext t) {
        // A pen keeps them within the 16 blocks they look for a partner in: strolling, they could drift further apart.
        t.fill(-6, 0, -6, 6, 1, 6, Blocks.glass);
        t.fill(-5, 0, -5, 5, 1, 5, Blocks.air);
        watcher(t);
        EntityKomodoDragon a = t.spawn(EntityKomodoDragon::new, -2, 0);
        EntityKomodoDragon b = t.spawn(EntityKomodoDragon::new, 2, 0);
        t.always(
            "their brains run",
            () -> !t.brain(a)
                .hasFailed()
                && !t.brain(b)
                    .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(a)
                .foreignWrites() == 0);
        t.sequence()
            .waitUntil("they jostle", () -> a.isJostling() || b.isJostling(), 800)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a hurt komodo dragon eats meat lying on the ground and heals")
    public static void eatsMeat(TestContext t) {
        watcher(t);
        EntityKomodoDragon komodo = t.spawn(EntityKomodoDragon::new, -4, 0);
        komodo.setHealth(10);
        EntityItem meat = new EntityItem(t.world(), t.x(4), t.y(0), t.z(0), new ItemStack(Items.rotten_flesh));
        t.world()
            .spawnEntityInWorld(meat);
        t.onEnd(meat::setDead);
        t.sequence()
            .waitUntil("the meat is eaten", () -> !meat.isEntityAlive() && komodo.getHealth() > 10, 300)
            .succeed();
    }

    @GameTest(timeout = 300, description = "a rider steers a saddled komodo dragon, which hunts nothing meanwhile")
    public static void riderSteers(TestContext t) {
        EntityKomodoDragon komodo = t.spawn(EntityKomodoDragon::new, 0, 0);
        komodo.setSaddled(true);
        TestPlayer rider = t.player("Rider", 0, 0)
            .undying()
            .ride(komodo);
        double startX = komodo.posX, startZ = komodo.posZ;
        t.always(
            "nothing outside the rider turns it",
            () -> t.brain(komodo)
                .foreignWrites() == 0);
        t.sequence()
            .then(() -> rider.steer(1.0F, -90F))
            .waitTicks(100)
            .then(() -> t.check(komodo.riddenByEntity == rider.entity(), "the rider fell off"))
            .then(
                () -> t.check(
                    Math.hypot(komodo.posX - startX, komodo.posZ - startZ) > 3,
                    "it hardly moved under its rider"))
            .then(() -> t.check(komodo.getAttackTarget() == null, "it hunts while ridden"))
            .succeed();
    }
}

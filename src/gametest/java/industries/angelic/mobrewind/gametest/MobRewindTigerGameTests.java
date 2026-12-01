package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityTiger;

/** The tiger: it hunts its prey and eats meat it finds. */
public final class MobRewindTigerGameTests {

    private MobRewindTigerGameTests() {}

    private static void watcher(TestContext t) {
        t.player("Watcher", 0, -16)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    @GameTest(timeout = 500, description = "a tiger hunting a pig runs at it, leaps or paws, and hurts it")
    public static void huntsAPig(TestContext t) {
        watcher(t);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 8, 0);
        EntityTiger tiger = t.spawn(EntityTiger::new, -6, 0);
        t.always(
            "its brain runs",
            () -> !t.brain(tiger)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(tiger)
                .foreignWrites() == 0);
        t.sequence()
            .then(() -> tiger.setAttackTarget(pig))
            .waitUntil("the pig is hurt", () -> pig.getHealth() < pig.getMaxHealth() || !pig.isEntityAlive(), 400)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a tiger eats meat lying on the ground")
    public static void eatsMeat(TestContext t) {
        watcher(t);
        EntityTiger tiger = t.spawn(EntityTiger::new, -4, 0);
        EntityItem beef = new EntityItem(t.world(), t.x(4), t.y(0), t.z(0), new ItemStack(Items.beef));
        t.world()
            .spawnEntityInWorld(beef);
        t.onEnd(beef::setDead);
        t.sequence()
            .waitUntil("the beef is gone", () -> !beef.isEntityAlive(), 300)
            .succeed();
    }
}

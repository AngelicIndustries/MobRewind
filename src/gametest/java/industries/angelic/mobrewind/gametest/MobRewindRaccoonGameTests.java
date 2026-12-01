package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityRaccoon;

/** The raccoon: it washes its food, begs, picks food up and steals from villagers. */
public final class MobRewindRaccoonGameTests {

    private MobRewindRaccoonGameTests() {}

    private static void watcher(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    @GameTest(timeout = 600, description = "a raccoon holding food goes to water beside land, washes it and eats it")
    public static void washesItsFood(TestContext t) {
        t.fill(4, -1, -3, 8, -1, 3, Blocks.water);
        watcher(t);
        EntityRaccoon raccoon = t.spawn(EntityRaccoon::new, -3, 0);
        raccoon.giveFood(new ItemStack(Items.apple), null, 200);
        t.always(
            "its brain runs",
            () -> !t.brain(raccoon)
                .hasFailed());
        t.sequence()
            .waitUntil("it washes", raccoon::isWashing, 300)
            .waitUntil("it has eaten the apple", () -> raccoon.getHeldItem() == null, 200)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a raccoon begs at a player holding food")
    public static void begsForFood(TestContext t) {
        TestPlayer player = t.player("Feeder", 6, 0)
            .gameMode(WorldSettings.GameType.CREATIVE);
        player.entity()
            .setCurrentItemOrArmor(0, new ItemStack(Items.cookie));
        EntityRaccoon raccoon = t.spawn(EntityRaccoon::new, -6, 0);
        t.sequence()
            .waitUntil("it begs", raccoon::isBegging, 300)
            .then(() -> t.check(raccoon.getDistanceSqToEntity(player.entity()) < 16, "it begs from afar"))
            .succeed();
    }

    @GameTest(timeout = 400, description = "a raccoon picks up food lying on the ground")
    public static void picksUpFood(TestContext t) {
        watcher(t);
        EntityRaccoon raccoon = t.spawn(EntityRaccoon::new, -4, 0);
        EntityItem bread = new EntityItem(t.world(), t.x(5), t.y(0), t.z(0), new ItemStack(Items.bread));
        t.world()
            .spawnEntityInWorld(bread);
        t.onEnd(bread::setDead);
        t.sequence()
            .waitUntil("it holds the bread", () -> raccoon.getHeldItem() != null, 300)
            .succeed();
    }

    @GameTest(timeout = 600, description = "a raccoon steals one of a villager's trades and runs off with it")
    public static void stealsFromAVillager(TestContext t) {
        watcher(t);
        EntityVillager villager = t.spawn(world -> new EntityVillager(world, 0), 5, 0);
        villager.getRecipes(null);
        EntityRaccoon raccoon = t.spawn(EntityRaccoon::new, -5, 0);
        t.sequence()
            .waitUntil("it holds something", () -> raccoon.getHeldItem() != null, 500)
            .succeed();
    }
}

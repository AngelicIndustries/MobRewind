package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityCrow;

public final class MobRewindCrowGameTests {

    private MobRewindCrowGameTests() {}

    @GameTest(timeout = 120, description = "a crow waits forty ticks before picking up a creative drop")
    public static void creativeDrop(TestContext t) {
        t.player("Watcher", 0, -10)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityCrow crow = t.spawn(EntityCrow::new, 0, 0);
        t.turnOff(crow, "idle");
        EntityItem seeds = new EntityItem(t.world(), t.x(.4), t.y(.2), t.z(0), new ItemStack(Items.pumpkin_seeds));
        seeds.setAgeToCreativeDespawnTime();
        seeds.motionX = seeds.motionY = seeds.motionZ = 0;
        t.world()
            .spawnEntityInWorld(seeds);
        t.onEnd(seeds::setDead);
        t.sequence()
            .waitUntil("the crow takes the seeds", () -> crow.getHeldItem() != null, 100)
            .then(() -> {
                t.check(seeds.ticksExisted > 40, "took seeds at tick " + seeds.ticksExisted);
                t.check(
                    seeds.isDead && crow.getHeldItem()
                        .getItem() == Items.pumpkin_seeds,
                    "seeds were not transferred");
            })
            .succeed();
    }
}

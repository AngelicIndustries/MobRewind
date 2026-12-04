package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.common.entity.EntityFrilledShark;
import industries.angelic.mobrewind.common.item.ModItems;

/** The frilled shark: it hunts squid and its bite bleeds them, and a water bucket scoops it up. */
public final class MobRewindFrilledSharkGameTests {

    private MobRewindFrilledSharkGameTests() {}

    /** A pool fifteen blocks across and five deep, walled with glass. */
    private static void pool(TestContext t) {
        t.fill(-8, 0, -8, 8, 5, 8, Blocks.glass);
        t.fill(-7, 0, -7, 7, 4, 7, Blocks.water);
        t.fill(-7, 5, -7, 7, 5, 7, Blocks.air);
    }

    private static EntityFrilledShark shark(TestContext t, double x, double y, double z) {
        EntityFrilledShark shark = t.spawnAt(EntityFrilledShark::new, x, y, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(shark)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(shark)
                .foreignWrites() == 0);
        return shark;
    }

    @GameTest(timeout = 700, description = "a frilled shark hunts a squid and its bite bleeds it")
    public static void huntsSquid(TestContext t) {
        pool(t);
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityFrilledShark shark = shark(t, -4, 1, 0);
        EntitySquid squid = t.spawnAt(EntitySquid::new, 4, 2, 0, true);
        t.sequence()
            .waitUntil("it goes for the squid", () -> shark.getAttackTarget() == squid, 400)
            .waitUntil(
                "its bite bleeds the squid",
                () -> squid.isDead || squid.isPotionActive(ModEffects.EXSANGUINATION),
                250)
            .succeed();
    }

    @GameTest(timeout = 100, description = "a water bucket scoops up a frilled shark")
    public static void bucketsUp(TestContext t) {
        pool(t);
        TestPlayer player = t.player("Scooper", 0, -10)
            .gameMode(WorldSettings.GameType.SURVIVAL)
            .undying();
        player.entity()
            .setCurrentItemOrArmor(0, new ItemStack(Items.water_bucket));
        EntityFrilledShark shark = shark(t, 0, 1, 0);
        t.sequence()
            .then(() -> {
                t.check(shark.interact(player.entity()), "the bucket won't take it");
                t.check(shark.isDead, "it is still in the water");
                ItemStack bucket = player.entity()
                    .getHeldItem();
                t.check(bucket != null && bucket.getItem() == ModItems.FRILLED_SHARK_BUCKET, "no frilled shark bucket");
            })
            .succeed();
    }
}

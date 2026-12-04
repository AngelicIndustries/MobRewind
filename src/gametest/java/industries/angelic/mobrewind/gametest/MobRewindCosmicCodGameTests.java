package industries.angelic.mobrewind.gametest;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.api.enderiophage.EnderiophageRegistry;
import industries.angelic.mobrewind.common.entity.EntityCosmicCod;
import industries.angelic.mobrewind.common.item.ItemMobBucket;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * The cosmic cod: it swims through the air without falling, gathers into schools, blinks away with its school when
 * hurt, is hurt by water, goes into an empty bucket and out of it without water, and a capsid makes one of a raw cod.
 */
public final class MobRewindCosmicCodGameTests {

    private MobRewindCosmicCodGameTests() {}

    private static EntityCosmicCod cod(TestContext t, double x, double y, double z) {
        EntityCosmicCod cod = t.spawnAt(EntityCosmicCod::new, x, y, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(cod)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(cod)
                .foreignWrites() == 0);
        return cod;
    }

    @GameTest(timeout = 500, description = "cosmic cod gather into a school")
    public static void gatherIntoSchools(TestContext t) {
        t.player("Watcher", 0, -8)
            .gameMode(WorldSettings.GameType.CREATIVE);
        List<EntityCosmicCod> cods = new ArrayList<>();
        // Lone fish wander about a block every other tick, often scattering past a gather's eight blocks before the
        // first one; held still, the gather itself is what this tests.
        for (int i = 0; i < 5; i++) {
            cods.add(cod(t, i - 2, 5, 0));
            t.turnOff(cods.get(i), "swimIdle");
        }
        t.sequence()
            .waitUntil("they school", () -> {
                int following = 0;
                for (EntityCosmicCod cod : cods) if (cod.hasGroupLeader()) following++;
                return following >= 3;
            }, 450)
            .succeed();
    }

    @GameTest(timeout = 100, description = "a cosmic cod with nowhere to swim hangs in the air")
    public static void hangsInTheAir(TestContext t) {
        t.player("Watcher", 0, -8)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityCosmicCod cod = cod(t, 0, 6, 0);
        t.turnOff(cod, "swimIdle");
        t.turnOff(cod, "followLeader");
        double y = cod.posY;
        t.sequence()
            .waitTicks(60)
            .then(() -> t.check(Math.abs(cod.posY - y) < .5, "it moved " + (cod.posY - y) + " up"))
            .succeed();
    }

    @GameTest(timeout = 300, description = "hurt, a cosmic cod blinks away and takes its school with it")
    public static void blinksAwayWithItsSchool(TestContext t) {
        t.player("Watcher", 0, -8)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityCosmicCod hurt = cod(t, 0, 6, 0), friend = cod(t, 2, 6, 0);
        // Held still, so only a blink moves them three blocks.
        t.turnOff(hurt, "swimIdle");
        t.turnOff(friend, "swimIdle");
        double x = hurt.posX, z = hurt.posZ;
        t.sequence()
            .waitUntil("they blink away", () -> {
                if (hurt.ticksExisted % 20 == 0) {
                    hurt.hurtResistantTime = 0;
                    hurt.attackEntityFrom(DamageSource.generic, .01F);
                }
                return Math.hypot(hurt.posX - x, hurt.posZ - z) > 3;
            }, 250)
            .then(
                () -> t.check(
                    hurt.getDistanceToEntity(friend) < 3,
                    "its school stayed " + hurt.getDistanceToEntity(friend) + " blocks behind"))
            .succeed();
    }

    @GameTest(timeout = 100, description = "water hurts a cosmic cod")
    public static void waterHurts(TestContext t) {
        t.fill(-2, 0, -2, 2, 1, 2, Blocks.glass);
        t.fill(-1, 0, -1, 1, 1, 1, Blocks.water);
        t.player("Watcher", 0, -8)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityCosmicCod cod = t.spawnAt(EntityCosmicCod::new, 0, 0, 0, false);
        float health = cod.getHealth();
        t.sequence()
            .waitUntil("the water hurts it", () -> cod.getHealth() < health || cod.isDead, 60)
            .succeed();
    }

    @GameTest(timeout = 40, description = "an empty bucket scoops up a cosmic cod, which goes back out without water")
    public static void emptyBucketScoops(TestContext t) {
        TestPlayer fisher = t.player("Fisher", 0, -4)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        EntityCosmicCod cod = cod(t, 0, 3, 0);
        t.sequence()
            .then(() -> {
                fisher.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.bucket));
                t.check(cod.interact(fisher.entity()), "it wouldn't go in the bucket");
                ItemStack held = fisher.entity()
                    .getHeldItem();
                t.check(held != null && held.getItem() == ModItems.COSMIC_COD_BUCKET, "the player holds " + held);
                int x = MathHelper.floor_double(t.x(3)), y = MathHelper.floor_double(t.y(0)),
                    z = MathHelper.floor_double(t.z(0));
                t.check(
                    ((ItemMobBucket) ModItems.COSMIC_COD_BUCKET).empty(t.world(), fisher.entity(), held, x, y, z, 1),
                    "the bucket wouldn't empty");
                t.check(
                    t.world()
                        .isAirBlock(x, y, z),
                    "emptying it left " + t.world()
                        .getBlock(x, y, z));
            })
            .succeed();
    }

    @GameTest(timeout = 20, description = "a capsid turns a raw cod into a cosmic cod")
    public static void capsidMakesCosmicCod(TestContext t) {
        t.player("Watcher", 0, -8)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.sequence()
            .then(() -> {
                EnderiophageRegistry.Recipe recipe = EnderiophageRegistry.recipe(new ItemStack(Items.fish));
                t.check(recipe != null, "no capsid recipe takes raw cod");
                t.check(
                    recipe.result()
                        .getItem() == ModItems.COSMIC_COD,
                    "a capsid makes " + recipe.result() + " of raw cod");
            })
            .succeed();
    }
}

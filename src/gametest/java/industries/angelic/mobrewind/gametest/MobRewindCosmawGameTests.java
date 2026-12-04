package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityCosmaw;
import industries.angelic.mobrewind.common.entity.EntityCosmicCod;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * The cosmaw: a wild one snaps up a cosmic cod whole, cosmic cod fed to it tame it, and a tame one catches its falling
 * owner and sets them down on the ground.
 */
public final class MobRewindCosmawGameTests {

    private MobRewindCosmawGameTests() {}

    private static EntityCosmaw cosmaw(TestContext t, double x, double y, double z) {
        EntityCosmaw cosmaw = t.spawnAt(EntityCosmaw::new, x, y, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(cosmaw)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(cosmaw)
                .foreignWrites() == 0);
        return cosmaw;
    }

    @GameTest(timeout = 600, description = "a wild cosmaw snaps up a cosmic cod whole")
    public static void eatsCosmicCod(TestContext t) {
        t.player("Watcher", 0, -10)
            .gameMode(WorldSettings.GameType.CREATIVE);
        cosmaw(t, -4, 4, 0);
        EntityCosmicCod cod = t.spawnAt(EntityCosmicCod::new, 4, 4, 0, false);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(t.x(-12), t.y(-2), t.z(-12), t.x(12), t.y(12), t.z(12));
        t.sequence()
            .waitUntil("the cod is eaten", () -> !cod.isEntityAlive(), 550)
            .waitTicks(5)
            .then(() -> {
                for (Object o : t.world()
                    .getEntitiesWithinAABB(EntityItem.class, box))
                    t.check(
                        ((EntityItem) o).getEntityItem()
                            .getItem() != ModItems.COSMIC_COD,
                        "the eaten cod dropped a cosmic cod");
            })
            .succeed();
    }

    @GameTest(timeout = 800, description = "cosmic cod fed to a cosmaw tame it")
    public static void cosmicCodTames(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, -3)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityCosmaw cosmaw = cosmaw(t, 0, 2, 0);
        t.sequence()
            .waitUntil("it is tamed", () -> {
                if (cosmaw.getHeldItem() == null && !cosmaw.isTamed()) {
                    feeder.entity()
                        .setCurrentItemOrArmor(0, new ItemStack(ModItems.COSMIC_COD));
                    cosmaw.interact(feeder.entity());
                }
                return cosmaw.isTamed();
            }, 750)
            .then(() -> t.check(cosmaw.func_152114_e(feeder.entity()), "it was tamed to someone else"))
            .succeed();
    }

    @GameTest(timeout = 600, description = "a tame cosmaw catches its falling owner and sets them down on the ground")
    public static void catchesFallingOwner(TestContext t) {
        TestPlayer owner = t.player("Owner", 0, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        owner.undying();
        EntityCosmaw cosmaw = cosmaw(t, 6, 3, 0);
        boolean[] caught = new boolean[1];
        t.sequence()
            .then(() -> {
                cosmaw.setTamed(true);
                cosmaw.func_152115_b(
                    owner.entity()
                        .getUniqueID()
                        .toString());
                cosmaw.setCommand(0);
            })
            .waitUntil("it catches its owner", () -> {
                if (owner.entity().ridingEntity == cosmaw) caught[0] = true;
                if (!caught[0]) {
                    // The owner hangs in a fall high over the arena.
                    owner.entity()
                        .setPositionAndUpdate(t.x(0), t.y(9), t.z(0));
                    owner.entity().onGround = false;
                    owner.entity().fallDistance = 10;
                }
                return caught[0];
            }, 300)
            .waitUntil("it sets them down", () -> owner.entity().ridingEntity == null, 250)
            .succeed();
    }
}

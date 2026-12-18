package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityGrizzlyBear;

/** The grizzly bear: it takes salmon it finds and goes for a player who comes too close. */
public final class MobRewindGrizzlyGameTests {

    private MobRewindGrizzlyGameTests() {}

    @GameTest(timeout = 400, description = "a grizzly bear takes salmon lying on the ground")
    public static void takesSalmon(TestContext t) {
        t.player("Watcher", 0, -16)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityGrizzlyBear bear = t.spawn(EntityGrizzlyBear::new, -4, 0);
        EntityItem salmon = new EntityItem(t.world(), t.x(4), t.y(0), t.z(0), new ItemStack(Items.fish, 1, 1));
        t.world()
            .spawnEntityInWorld(salmon);
        t.onEnd(salmon::setDead);
        t.always(
            "its brain runs",
            () -> !t.brain(bear)
                .hasFailed());
        t.sequence()
            .waitUntil("the salmon is taken", () -> !salmon.isEntityAlive(), 300)
            .succeed();
    }

    @GameTest(timeout = 150, description = "a bear starts a swing only inside its short melee reach")
    public static void windUpRange(TestContext t) {
        EntityGrizzlyBear bear = t.spawn(EntityGrizzlyBear::new, 0, 0);
        bear.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .setBaseValue(0);
        t.turnOff(bear, "stroll");
        TestPlayer hiker = t.player("Visitor", 2.6, 0)
            .undying();
        t.sequence()
            .waitUntil("it targets the player", () -> bear.getAttackTarget() == hiker.entity(), 60)
            .waitTicks(35)
            .then(() -> {
                t.check(!hiker.wasHurt(), "hit without closing to melee range");
                hiker.entity()
                    .setPositionAndUpdate(t.x(1.6), t.y(0), t.z(0));
            })
            .waitUntil("it hits after the player steps closer", hiker::wasHurt, 40)
            .succeed();
    }

    @GameTest(timeout = 400, description = "a wild grizzly bear goes for a player within 5 blocks and hurts them")
    public static void attacksAPlayerTooClose(TestContext t) {
        EntityGrizzlyBear bear = t.spawn(EntityGrizzlyBear::new, -2, 0);
        t.turnOff(bear, "stroll");
        TestPlayer player = t.player("Hiker", 2, 0)
            .undying();
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(bear)
                .foreignWrites() == 0);
        t.sequence()
            .waitUntil("the player is hurt", player::wasHurt, 300)
            .succeed();
    }
}

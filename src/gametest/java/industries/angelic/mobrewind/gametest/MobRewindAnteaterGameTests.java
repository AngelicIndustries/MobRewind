package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.GameRules;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.block.TileEntityLeafcutterAnthill;
import industries.angelic.mobrewind.common.entity.EntityAnteater;
import industries.angelic.mobrewind.common.entity.EntityLeafcutterAnt;
import industries.angelic.mobrewind.common.item.ModItems;

/** The anteater: it licks up ants and insects, slashes what hurts it, raids anthills and carries its calf. */
public final class MobRewindAnteaterGameTests {

    private MobRewindAnteaterGameTests() {}

    private static void runs(TestContext t, EntityAnteater anteater) {
        t.always(
            "its brain runs",
            () -> !t.brain(anteater)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(anteater)
                .foreignWrites() == 0);
    }

    private static void watch(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
    }

    @GameTest(timeout = 500, description = "an anteater goes after a leafcutter ant and licks it up")
    public static void licksUpAnts(TestContext t) {
        watch(t);
        EntityAnteater anteater = t.spawn(EntityAnteater::new, 0, 0);
        EntityLeafcutterAnt ant = t.spawn(EntityLeafcutterAnt::new, 4, 0);
        ant.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .setBaseValue(0);
        runs(t, anteater);
        t.sequence()
            .waitUntil("it eats the ant", () -> ant.isDead, 450)
            .succeed();
    }

    @GameTest(timeout = 300, description = "a hurt anteater licks a maggot off the ground, eats it and heals")
    public static void eatsInsectsOffTheGround(TestContext t) {
        watch(t);
        EntityAnteater anteater = t.spawn(EntityAnteater::new, 0, 0);
        runs(t, anteater);
        EntityItem[] maggot = new EntityItem[1];
        t.sequence()
            .waitTicks(5)
            .then(() -> {
                anteater.setHealth(10);
                maggot[0] = new EntityItem(
                    t.world(),
                    anteater.posX + 3,
                    anteater.posY + .5,
                    anteater.posZ,
                    new ItemStack(ModItems.MAGGOT));
                t.world()
                    .spawnEntityInWorld(maggot[0]);
            })
            .waitUntil("it takes the maggot", () -> !maggot[0].isEntityAlive(), 150)
            .waitUntil("it eats it and heals", () -> anteater.getHealth() > 10 && anteater.getHeldItem() == null, 100)
            .succeed();
    }

    @GameTest(timeout = 300, description = "an anteater a player hits rears up and slashes them")
    public static void slashesWhatHurtsIt(TestContext t) {
        TestPlayer player = t.player("Attacker", 0, -2)
            .undying();
        EntityAnteater anteater = t.spawn(EntityAnteater::new, 0, 0);
        runs(t, anteater);
        t.sequence()
            .waitTicks(5)
            .then(() -> player.attack(anteater))
            .waitUntil("it slashes the player", player::wasHurt, 250)
            .succeed();
    }

    @GameTest(timeout = 700, description = "an anteater raids a leafcutter anthill, letting the ants out")
    public static void raidsAnthills(TestContext t) {
        watch(t);
        GameRules rules = t.world()
            .getGameRules();
        String griefing = rules.getGameRuleStringValue("mobGriefing");
        rules.setOrCreateGameRule("mobGriefing", "true");
        t.onEnd(() -> rules.setOrCreateGameRule("mobGriefing", griefing));
        t.setBlock(6, -1, 0, ModBlocks.LEAFCUTTER_ANTHILL);
        t.setBlock(6, -2, 0, ModBlocks.LEAFCUTTER_ANT_CHAMBER);
        int x = MathHelper.floor_double(t.x(6)), y = MathHelper.floor_double(t.y(-1)),
            z = MathHelper.floor_double(t.z(0));
        TileEntityLeafcutterAnthill hill = (TileEntityLeafcutterAnthill) t.world()
            .getTileEntity(x, y, z);
        t.check(hill != null && hill.initializeColony(3), "the anthill has no colony");
        int ants = hill.getAntCount();
        t.check(ants >= 2, "the colony is too small to raid");
        EntityAnteater anteater = t.spawn(EntityAnteater::new, 0, 0);
        runs(t, anteater);
        t.sequence()
            .waitUntil("it lets the ants out", () -> hill.getAntCount() < ants, 650)
            .succeed();
    }

    @GameTest(timeout = 400, description = "an anteater calf climbs onto an adult's back")
    public static void calvesRideOnTheirParents(TestContext t) {
        watch(t);
        EntityAnteater adult = t.spawn(EntityAnteater::new, 0, 0);
        EntityAnteater calf = t.spawn(EntityAnteater::new, 3, 0);
        calf.setGrowingAge(-24000);
        runs(t, adult);
        runs(t, calf);
        t.sequence()
            .waitUntil("the calf rides the adult", () -> calf.ridingEntity == adult, 350)
            .succeed();
    }
}

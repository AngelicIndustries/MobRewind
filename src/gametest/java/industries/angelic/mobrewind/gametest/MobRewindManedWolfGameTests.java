package industries.angelic.mobrewind.gametest;

import net.minecraft.block.BlockJukebox;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.compat.modern.Controls;
import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.block.TileEntityLeafcutterAnthill;
import industries.angelic.mobrewind.common.entity.EntityGazelle;
import industries.angelic.mobrewind.common.entity.EntityManedWolf;

/** The maned wolf: an apple's stench lures animals to it and grows anthill fungus, and it dances to a record. */
public final class MobRewindManedWolfGameTests {

    private MobRewindManedWolfGameTests() {}

    private static void runs(TestContext t, EntityManedWolf wolf) {
        t.always(
            "its brain runs",
            () -> !t.brain(wolf)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(wolf)
                .foreignWrites() == 0);
    }

    private static boolean near(EntityLiving animal, EntityManedWolf wolf, double distance) {
        return animal.getDistanceSqToEntity(wolf) < distance * distance;
    }

    @GameTest(
        timeout = 400,
        description = "a maned wolf takes an apple off the ground, and its stench lures a vanilla cow and a gazelle to it")
    public static void anAppleLuresAnimals(TestContext t) {
        t.player("Watcher", 0, -20)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityManedWolf wolf = t.spawn(EntityManedWolf::new, 0, 0);
        EntityCow cow = t.spawnVanilla(EntityCow::new, 14, 0);
        EntityGazelle gazelle = t.spawn(EntityGazelle::new, -14, 0);
        runs(t, wolf);
        boolean[] lured = new boolean[2];
        t.always("tracking", () -> {
            if (wolf.isShaking()) {
                lured[0] |= near(cow, wolf, 5);
                lured[1] |= near(gazelle, wolf, 5);
            }
            return true;
        });
        t.sequence()
            .waitTicks(5)
            .then(() -> {
                t.check(Controls.of(cow) == null, "the cow has a brain");
                t.check(Controls.of(gazelle) != null, "the gazelle has no modern controls");
                t.check(!near(cow, wolf, 10) && !near(gazelle, wolf, 10), "they start next to it");
                EntityItem apple = new EntityItem(
                    t.world(),
                    wolf.posX + 1.5,
                    wolf.posY + .5,
                    wolf.posZ,
                    new ItemStack(Items.apple));
                t.world()
                    .spawnEntityInWorld(apple);
            })
            .waitUntil("it takes the apple and stinks", wolf::isShaking, 120)
            .waitUntil("the cow and the gazelle come to it", () -> lured[0] && lured[1], 140)
            .succeed();
    }

    @GameTest(timeout = 200, description = "a maned wolf dances while a jukebox by it holds a record, and stops after")
    public static void dancesToARecord(TestContext t) {
        t.player("Watcher", 0, -8)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityManedWolf wolf = t.spawn(EntityManedWolf::new, 0, 0);
        runs(t, wolf);
        t.setBlock(2, 0, 0, Blocks.jukebox);
        int x = MathHelper.floor_double(t.x(2)), y = MathHelper.floor_double(t.y(0)),
            z = MathHelper.floor_double(t.z(0));
        double[] at = new double[2];
        t.sequence()
            .waitTicks(5)
            .then(
                () -> ((BlockJukebox) Blocks.jukebox)
                    .func_149926_b(t.world(), x, y, z, new ItemStack(Items.record_cat)))
            .waitUntil("it dances", wolf::isDancing, 40)
            .waitTicks(10)
            .then(() -> {
                at[0] = wolf.posX;
                at[1] = wolf.posZ;
            })
            .waitTicks(40)
            .then(
                () -> t.check(
                    Math.abs(wolf.posX - at[0]) + Math.abs(wolf.posZ - at[1]) < .05,
                    "it walks off while dancing"))
            .then(() -> ((BlockJukebox) Blocks.jukebox).func_149925_e(t.world(), x, y, z))
            .waitUntil("it stops dancing", () -> !wolf.isDancing(), 10)
            .succeed();
    }

    @GameTest(timeout = 300, description = "a stinking maned wolf goes to a leafcutter anthill and its fungus grows")
    public static void stenchGrowsAnthillFungus(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, -3);
        t.setBlock(8, -1, 0, ModBlocks.LEAFCUTTER_ANTHILL);
        t.setBlock(8, -2, 0, ModBlocks.LEAFCUTTER_ANT_CHAMBER);
        int x = MathHelper.floor_double(t.x(8)), y = MathHelper.floor_double(t.y(-1)),
            z = MathHelper.floor_double(t.z(0));
        TileEntityLeafcutterAnthill hill = (TileEntityLeafcutterAnthill) t.world()
            .getTileEntity(x, y, z);
        t.check(hill != null && hill.initializeColony(1), "the anthill has no colony");
        EntityManedWolf wolf = t.spawn(EntityManedWolf::new, 0, 0);
        runs(t, wolf);
        t.sequence()
            .waitTicks(5)
            .then(() -> {
                feeder.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.apple));
                t.check(wolf.interact(feeder.entity()), "it won't eat the apple");
                t.check(wolf.isShaking(), "the apple doesn't make it stink");
            })
            .waitUntil(
                "the fungus grows",
                () -> t.world()
                    .getBlockMetadata(x, y - 1, z) > 0,
                160)
            .succeed();
    }
}

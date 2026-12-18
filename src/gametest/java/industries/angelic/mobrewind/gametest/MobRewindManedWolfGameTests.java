package industries.angelic.mobrewind.gametest;

import net.minecraft.block.BlockJukebox;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.compat.modern.Controls;
import industries.angelic.behavioral.core.nav.Path;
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

    /** Whether the point lies on the wolf's side of the animal. */
    private static boolean towardWolf(EntityLiving animal, EntityManedWolf wolf, double x, double z) {
        return (x - animal.posX) * (wolf.posX - animal.posX) + (z - animal.posZ) * (wolf.posZ - animal.posZ) > 0;
    }

    /**
     * Its stench sends the animals about toward it, a vanilla cow by its navigator and a gazelle through its brain's
     * controls. Alex's Mobs' lure is a walk to random spots on the wolf's side, so the test looks for those paths
     * rather than for the animals arriving.
     */
    @GameTest(
        timeout = 300,
        description = "a maned wolf takes an apple off the ground, and its stench sends a vanilla cow and a gazelle its way")
    public static void anAppleLuresAnimals(TestContext t) {
        t.player("Watcher", 0, -20)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityManedWolf wolf = t.spawn(EntityManedWolf::new, 0, 0);
        // Keep the wolf in pickup range while the apple waits through its 30-tick delay.
        t.turnOff(wolf, "stroll");
        EntityCow cow = t.spawnVanilla(EntityCow::new, 10, 0);
        EntityGazelle gazelle = t.spawn(EntityGazelle::new, -10, 0);
        // Any path the gazelle takes is the lure's; the cow is held within the lure's 16 blocks, though paths still
        // reach it.
        t.turnOff(gazelle, "wander");
        cow.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .setBaseValue(0);
        runs(t, wolf);
        boolean[] lured = new boolean[2];
        t.always("tracking", () -> {
            if (!wolf.isShaking()) return true;
            PathEntity cowPath = cow.getNavigator()
                .getPath();
            if (cowPath != null && !cowPath.isFinished()) {
                PathPoint end = cowPath.getFinalPathPoint();
                lured[0] |= towardWolf(cow, wolf, end.xCoord + .5, end.zCoord + .5);
            }
            Controls controls = Controls.of(gazelle);
            Path gazellePath = controls == null ? null
                : controls.navigation()
                    .getPath();
            if (gazellePath != null && controls.navigation()
                .isInProgress()) {
                int end = gazellePath.length() - 1;
                lured[1] |= towardWolf(gazelle, wolf, gazellePath.centerX(end), gazellePath.centerZ(end));
            }
            return true;
        });
        t.sequence()
            .waitTicks(5)
            .then(() -> {
                t.check(Controls.of(cow) == null, "the cow has a brain");
                t.check(Controls.of(gazelle) != null, "the gazelle has no modern controls");
                EntityItem apple = new EntityItem(
                    t.world(),
                    wolf.posX + 1.5,
                    wolf.posY + .5,
                    wolf.posZ,
                    new ItemStack(Items.apple));
                apple.motionX = apple.motionY = apple.motionZ = 0;
                t.world()
                    .spawnEntityInWorld(apple);
                t.onEnd(apple::setDead);
            })
            .waitUntil("it takes the apple and stinks", wolf::isShaking, 120)
            .waitUntil("the cow and the gazelle are sent its way", () -> lured[0] && lured[1], 40)
            .succeed();
    }

    @GameTest(timeout = 200, description = "a maned wolf dances while a jukebox by it holds a record, and stops after")
    public static void dancesToARecord(TestContext t) {
        t.player("Watcher", 0, -8)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityManedWolf wolf = t.spawn(EntityManedWolf::new, 0, 0);
        runs(t, wolf);
        // A stroll before its first listen can take it out of earshot. Let it stroll again during the dance.
        t.turnOff(wolf, "stroll");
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
            .then(
                () -> t.brain(wolf)
                    .toggleActivity("stroll"))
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

    @GameTest(timeout = 40, description = "the final tick of the stench grows nearby fungus exactly once")
    public static void lastStenchTick(TestContext t) {
        t.player("Watcher", 0, -10)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.setBlock(2, -1, 0, ModBlocks.LEAFCUTTER_ANTHILL);
        t.setBlock(2, -2, 0, ModBlocks.LEAFCUTTER_ANT_CHAMBER);
        int x = MathHelper.floor_double(t.x(2)), y = MathHelper.floor_double(t.y(-1)),
            z = MathHelper.floor_double(t.z(0));
        TileEntityLeafcutterAnthill hill = (TileEntityLeafcutterAnthill) t.world()
            .getTileEntity(x, y, z);
        t.check(hill != null && hill.initializeColony(1), "the anthill has no colony");
        EntityManedWolf wolf = t.spawn(EntityManedWolf::new, 0, 0);
        t.sequence()
            .then(() -> wolf.setShakingTime(1))
            .waitUntil("the stench ends", () -> !wolf.isShaking(), 5)
            .then(
                () -> t.check(
                    t.world()
                        .getBlockMetadata(x, y - 1, z) == 1,
                    "missed the last growth tick"))
            .waitTicks(21)
            .then(
                () -> t.check(
                    t.world()
                        .getBlockMetadata(x, y - 1, z) == 1,
                    "growth continued after shaking"))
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

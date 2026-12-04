package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.block.BlockReptileEgg;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.block.TileEntityTerrapinEgg;
import industries.angelic.mobrewind.common.entity.EntityTerrapin;
import industries.angelic.mobrewind.common.entity.TerrapinTypes;

/**
 * The terrapin: jumped on it hides in its shell, jumped on again it spins off and bowls over a pig; fed lily pads a
 * pair lays eggs on the shore, and the eggs hatch young that take after their parents.
 */
public final class MobRewindTerrapinGameTests {

    private MobRewindTerrapinGameTests() {}

    private static EntityTerrapin terrapin(TestContext t, double x, double y, double z) {
        EntityTerrapin terrapin = t.spawnAt(EntityTerrapin::new, x, y, z, false);
        terrapin.randomizeLooks();
        t.always(
            "its brain runs",
            () -> !t.brain(terrapin)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(terrapin)
                .foreignWrites() == 0);
        return terrapin;
    }

    @GameTest(timeout = 200, description = "jumped on, a terrapin hides; jumped on again it spins off and hits a pig")
    public static void kickedShellsSpin(TestContext t) {
        TestPlayer jumper = t.player("Jumper", -6, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        jumper.undying();
        EntityTerrapin terrapin = terrapin(t, -6, 0, 0);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 0, 0);
        float health = pig.getHealth();
        boolean[] retreated = new boolean[1];
        double startX = t.x(-6);
        t.sequence()
            .then(() -> { jumper.entity().rotationYaw = jumper.entity().rotationYawHead = 270; })
            .waitUntil("it spins", () -> {
                if (!terrapin.isSpinning()) {
                    // The jumper stays in the air just over its shell.
                    jumper.entity()
                        .setPositionAndUpdate(terrapin.posX, terrapin.posY + .5, terrapin.posZ);
                    jumper.entity().onGround = false;
                    jumper.entity().motionY = 0;
                }
                retreated[0] |= terrapin.hasRetreated();
                return terrapin.isSpinning();
            }, 40)
            .then(() -> {
                t.check(retreated[0], "it never hid in its shell");
                jumper.entity()
                    .setPositionAndUpdate(t.x(-6), t.y(0), t.z(-4));
            })
            .waitUntil("the shell hits the pig", () -> pig.getHealth() < health, 120)
            .then(() -> t.check(terrapin.posX - startX > 3, "the shell slid only " + (terrapin.posX - startX)))
            .succeed();
    }

    @GameTest(timeout = 900, description = "two terrapins fed lily pads mate and one lays eggs on the sand")
    public static void matesAndLaysEggs(TestContext t) {
        t.fill(-7, -1, -7, 7, -1, 7, Blocks.sand);
        t.fill(-3, -1, -3, 3, -1, 3, Blocks.water);
        TestPlayer feeder = t.player("Feeder", 0, -9)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityTerrapin first = terrapin(t, -1, -1, 0), second = terrapin(t, 1, -1, 0);
        t.sequence()
            .then(() -> {
                for (EntityTerrapin terrapin : new EntityTerrapin[] { first, second }) {
                    feeder.entity()
                        .setCurrentItemOrArmor(0, new ItemStack(Blocks.waterlily));
                    t.check(terrapin.interact(feeder.entity()), "it won't take the lily pad");
                }
            })
            .waitUntil("an egg clutch appears", () -> {
                for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) if (t.world()
                    .getBlock(
                        MathHelper.floor_double(t.x(x)),
                        MathHelper.floor_double(t.y(0)),
                        MathHelper.floor_double(t.z(z)))
                    == ModBlocks.TERRAPIN_EGG) return true;
                return false;
            }, 850)
            .succeed();
    }

    @GameTest(timeout = 40, description = "terrapin eggs hatch young that take after their parents")
    public static void youngTakeAfterParents(TestContext t) {
        t.fill(-2, -1, -2, 2, -1, 2, Blocks.sand);
        t.player("Watcher", 0, -6)
            .gameMode(WorldSettings.GameType.CREATIVE);
        int x = MathHelper.floor_double(t.x(0)), y = MathHelper.floor_double(t.y(0)),
            z = MathHelper.floor_double(t.z(0));
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - 3, y - 1, z - 3, x + 4, y + 3, z + 4);
        t.onEnd(
            () -> {
                for (Object o : t.world()
                    .getEntitiesWithinAABB(EntityTerrapin.class, box)) ((EntityTerrapin) o).setDead();
            });
        t.sequence()
            .then(() -> {
                t.world()
                    .setBlock(x, y, z, ModBlocks.TERRAPIN_EGG, BlockReptileEgg.metadata(2, 2), 3);
                TileEntityTerrapinEgg egg = (TileEntityTerrapinEgg) t.world()
                    .getTileEntity(x, y, z);
                EntityTerrapin parent = new EntityTerrapin(t.world());
                parent.setTurtleType(TerrapinTypes.RED_EARED);
                egg.parent1 = egg.parent2 = new TileEntityTerrapinEgg.ParentData(parent);
                for (int i = 0; i < 2000 && t.world()
                    .getBlock(x, y, z) == ModBlocks.TERRAPIN_EGG; i++)
                    ModBlocks.TERRAPIN_EGG.updateTick(t.world(), x, y, z, t.world().rand);
                t.check(
                    t.world()
                        .getBlock(x, y, z) != ModBlocks.TERRAPIN_EGG,
                    "the eggs never hatched");
                int young = 0;
                for (Object o : t.world()
                    .getEntitiesWithinAABB(EntityTerrapin.class, box)) {
                    EntityTerrapin baby = (EntityTerrapin) o;
                    if (!baby.isChild()) continue;
                    young++;
                    TerrapinTypes type = baby.getTurtleType();
                    t.check(
                        type == TerrapinTypes.RED_EARED || type == TerrapinTypes.OVERLAY,
                        "a red-eared pair hatched a " + type);
                }
                t.check(young == 2, young + " young hatched from two eggs");
            })
            .succeed();
    }

    @GameTest(timeout = 40, description = "a bucket keeps a terrapin's looks")
    public static void bucketKeepsLooks(TestContext t) {
        t.player("Watcher", 0, -6)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityTerrapin terrapin = terrapin(t, 0, 0, 0);
        t.sequence()
            .then(() -> {
                terrapin.setTurtleType(TerrapinTypes.OVERLAY);
                terrapin.setShellType(3);
                terrapin.setShellColor(0x123456);
                EntityTerrapin released = new EntityTerrapin(t.world());
                released.loadFromBucket(terrapin.saveToBucket());
                t.check(released.getTurtleType() == TerrapinTypes.OVERLAY, "it came out " + released.getTurtleType());
                t.check(released.getShellType() == 3, "its shell pattern changed");
                t.check(released.getShellColor() == 0x123456, "its shell colour changed");
                t.check(released.isFromBucket(), "it doesn't know it came from a bucket");
            })
            .succeed();
    }
}

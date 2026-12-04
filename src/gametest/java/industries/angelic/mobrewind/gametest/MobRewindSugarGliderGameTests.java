package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntitySugarGlider;

/**
 * The sugar glider: it climbs walls and glides down from them, apples tame it, and tamed it follows its owner in
 * leaps, rides on their head and forages leaves.
 */
public final class MobRewindSugarGliderGameTests {

    private MobRewindSugarGliderGameTests() {}

    private static EntitySugarGlider glider(TestContext t, double x, double y, double z) {
        EntitySugarGlider glider = t.spawnAt(EntitySugarGlider::new, x, y, z, false);
        t.turnOff(glider, "wander");
        t.always(
            "its brain runs",
            () -> !t.brain(glider)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(glider)
                .foreignWrites() == 0);
        return glider;
    }

    private static void tame(TestContext t, EntitySugarGlider glider, TestPlayer owner) {
        owner.entity()
            .setCurrentItemOrArmor(0, new ItemStack(Items.apple, 64));
        for (int i = 0; i < 40 && !glider.isTamed(); i++)
            t.check(glider.interact(owner.entity()), "it won't take an apple");
        t.check(glider.isTamed(), "forty apples didn't tame it");
        owner.entity()
            .setCurrentItemOrArmor(0, null);
    }

    @GameTest(timeout = 1700, description = "a sugar glider climbs a tall wall, clings to it, then glides off")
    public static void climbsThenGlides(TestContext t) {
        t.player("Watcher", 0, -12)
            .gameMode(WorldSettings.GameType.CREATIVE);
        // Trunks all round, as in a forest: it picks its climb by aiming at random spots nearby.
        t.fill(-3, 0, -3, 3, 6, 3, Blocks.log);
        t.fill(-2, 0, -2, 2, 6, 2, Blocks.air);
        EntitySugarGlider glider = glider(t, 0, 0, 0);
        boolean[] seen = new boolean[1], gliding = new boolean[1], across = new boolean[1];
        double[] from = new double[2];
        // Each glide on its own: one from the start of a glide to where it ends.
        t.always("(noting each glide)", () -> {
            if (glider.isGliding() && !gliding[0]) {
                from[0] = glider.posX;
                from[1] = glider.posZ;
            } else if (!glider.isGliding() && gliding[0]) {
                double dx = glider.posX - from[0], dz = glider.posZ - from[1];
                across[0] |= dx * dx + dz * dz > 1.5 * 1.5;
            }
            gliding[0] = glider.isGliding();
            return true;
        });
        t.sequence()
            .waitUntil("it clings to the wall up high", () -> {
                seen[0] |= glider.getAttachmentFacing() != ForgeDirection.DOWN && glider.posY > t.y(2);
                return seen[0];
            }, 1200)
            .waitUntil("a glide carries it across", () -> across[0], 400)
            .succeed();
    }

    @GameTest(timeout = 600, description = "a tamed sugar glider told to follow leaps and glides after its owner")
    public static void followsItsOwnerInLeaps(TestContext t) {
        TestPlayer owner = t.player("Owner", 0, 0)
            .undying();
        EntitySugarGlider glider = glider(t, 0, 0, 2);
        boolean[] glided = new boolean[1];
        t.always("(noting whether it glides)", () -> {
            glided[0] |= glider.isGliding();
            return true;
        });
        t.sequence()
            .waitTicks(3)
            .then(() -> {
                tame(t, glider, owner);
                t.check(glider.interact(owner.entity()), "it won't take an order");
                t.check(glider.shouldFollow(), "it isn't following");
                owner.entity()
                    .setPositionAndUpdate(t.x(0), t.y(0), t.z(-9));
            })
            .waitUntil("it catches up", () -> glider.getDistanceToEntity(owner.entity()) < 3, 500)
            .then(() -> t.check(glided[0], "it walked all the way"))
            .succeed();
    }

    @GameTest(
        timeout = 300,
        description = "a tamed sugar glider rides on its owner's head and hops off when they sneak")
    public static void ridesOnItsOwnersHead(TestContext t) {
        TestPlayer owner = t.player("Owner", 0, 0)
            .undying();
        EntitySugarGlider glider = glider(t, 0, 0, 1);
        t.sequence()
            .waitTicks(3)
            .then(() -> {
                tame(t, glider, owner);
                owner.entity()
                    .setSneaking(true);
                t.check(glider.interact(owner.entity()), "it won't climb on");
                owner.entity()
                    .setSneaking(false);
            })
            .waitUntil("it sits on their head", () -> glider.ridingEntity == owner.entity(), 10)
            .waitTicks(10)
            .then(() -> {
                t.check(
                    Math.abs(glider.posY - owner.entity().boundingBox.maxY - .1) < .05,
                    "it isn't on top of their head: " + (glider.posY - owner.entity().boundingBox.maxY));
                owner.entity().rotationYaw = owner.entity().rotationYawHead = owner.entity().rotationYaw + 90;
            })
            .waitTicks(3)
            .then(
                () -> t.check(
                    Math.abs(glider.rotationYawHead - owner.entity().rotationYawHead) < 1,
                    "it doesn't turn with them"))
            .waitTicks(20)
            .then(
                () -> owner.entity()
                    .setSneaking(true))
            .waitUntil("it hops off", () -> glider.ridingEntity == null, 10)
            .then(
                () -> owner.entity()
                    .setSneaking(false))
            .succeed();
    }

    @GameTest(timeout = 300, description = "a tamed sugar glider on oak leaves forages them and drops what it found")
    public static void foragesLeaves(TestContext t) {
        TestPlayer owner = t.player("Owner", 0, -6)
            .undying();
        t.fill(-2, 0, -2, 2, 0, 2, Blocks.leaves);
        EntitySugarGlider glider = glider(t, 0, 1, 0);
        t.turnOff(glider, "glide");
        t.sequence()
            .waitTicks(3)
            .then(() -> tame(t, glider, owner))
            .waitUntil("it forages", () -> glider.getForagingTime() > 0, 40)
            .waitUntil(
                "it drops what it found",
                () -> !t.world()
                    .getEntitiesWithinAABB(EntityItem.class, glider.boundingBox.expand(3, 3, 3))
                    .isEmpty(),
                200)
            .succeed();
    }
}

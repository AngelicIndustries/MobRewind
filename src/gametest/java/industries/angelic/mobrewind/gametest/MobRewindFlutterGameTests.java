package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityFlutter;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * The flutter: flowers it hasn't tried tame it and one it has it refuses; tame, a flower pot pots it and its owner
 * carries it off and lets it out again; and it spits pollen at what it fights.
 */
public final class MobRewindFlutterGameTests {

    private MobRewindFlutterGameTests() {}

    private static EntityFlutter flutter(TestContext t, double x, double z) {
        EntityFlutter flutter = t.spawnAt(EntityFlutter::new, x, 0, z, false);
        t.always(
            "its brain runs",
            () -> !t.brain(flutter)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(flutter)
                .foreignWrites() == 0);
        return flutter;
    }

    private static boolean give(TestPlayer player, EntityFlutter flutter, ItemStack stack) {
        player.entity()
            .setCurrentItemOrArmor(0, stack);
        return flutter.interact(player.entity());
    }

    private static void tame(TestContext t, TestPlayer owner, EntityFlutter flutter) {
        give(owner, flutter, new ItemStack(Blocks.yellow_flower));
        for (int meta = 0; meta < 9 && !flutter.isTamed(); meta++)
            give(owner, flutter, new ItemStack(Blocks.red_flower, 1, meta));
        t.check(flutter.isTamed(), "ten kinds of flower didn't tame it");
    }

    @GameTest(timeout = 40, description = "flowers it hasn't tried tame a flutter; one it has tried it refuses")
    public static void newFlowersTame(TestContext t) {
        TestPlayer owner = t.player("Owner", 0, -4)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityFlutter flutter = flutter(t, 0, 0);
        t.sequence()
            .then(() -> {
                give(owner, flutter, new ItemStack(Blocks.yellow_flower));
                t.check(flutter.hasEatenFlower(new ItemStack(Blocks.yellow_flower)), "it didn't eat the dandelion");
                give(owner, flutter, new ItemStack(Blocks.yellow_flower));
                t.check(flutter.isShakingHead(), "it took a second dandelion");
                for (int meta = 0; meta < 9 && !flutter.isTamed(); meta++)
                    give(owner, flutter, new ItemStack(Blocks.red_flower, 1, meta));
                t.check(flutter.isTamed(), "ten kinds of flower didn't tame it");
                t.check(flutter.shouldFollow(), "a newly tamed flutter doesn't follow");
            })
            .succeed();
    }

    @GameTest(timeout = 40, description = "a tame flutter goes in a flower pot, is carried off in it and let out again")
    public static void pottedAndCarried(TestContext t) {
        TestPlayer owner = t.player("Owner", 0, -4)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityFlutter flutter = flutter(t, 0, 0);
        t.sequence()
            .then(() -> {
                tame(t, owner, flutter);
                give(owner, flutter, new ItemStack(Items.flower_pot));
                t.check(flutter.isPotted(), "the pot didn't take");
                owner.entity()
                    .setCurrentItemOrArmor(0, null);
                owner.entity()
                    .setSneaking(true);
                t.check(flutter.interact(owner.entity()), "it wouldn't be carried off");
                t.check(flutter.isDead, "it is still out after being carried off");
                ItemStack pot = null;
                for (ItemStack stack : owner.entity().inventory.mainInventory)
                    if (stack != null && stack.getItem() == ModItems.POTTED_FLUTTER) pot = stack;
                t.check(pot != null, "the owner has no potted flutter");
                int x = MathHelper.floor_double(t.x(3)), y = MathHelper.floor_double(t.y(-1)),
                    z = MathHelper.floor_double(t.z(0));
                t.check(
                    pot.getItem()
                        .onItemUse(pot, owner.entity(), t.world(), x, y, z, 1, .5F, 1, .5F),
                    "it wouldn't be let out");
                boolean out = false;
                for (Object o : t.world()
                    .getEntitiesWithinAABB(
                        EntityFlutter.class,
                        AxisAlignedBB.getBoundingBox(x - 1, y, z - 1, x + 2, y + 3, z + 2)))
                    out |= ((EntityFlutter) o).isPotted() && ((EntityFlutter) o).isTamed();
                t.check(out, "no tame potted flutter came out");
            })
            .succeed();
    }

    @GameTest(timeout = 300, description = "a flutter spits pollen at what it fights")
    public static void spitsPollen(TestContext t) {
        t.player("Owner", 0, -8)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityFlutter flutter = flutter(t, -3, 0);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 3, 0);
        float health = pig.getHealth();
        t.sequence()
            .then(() -> flutter.setAttackTarget(pig))
            .waitUntil("the pollen hits the pig", () -> pig.getHealth() < health, 250)
            .succeed();
    }
}

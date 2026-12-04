package industries.angelic.mobrewind.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.block.BlockSkunkSpray;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.entity.EntitySkunk;
import industries.angelic.mobrewind.common.item.ModItems;

/** The skunk: chased long enough it sprays its chaser, and its spray goes into and out of bottles. */
public final class MobRewindSkunkGameTests {

    private MobRewindSkunkGameTests() {}

    @GameTest(timeout = 900, description = "a skunk chased by a player turns and sprays them with nausea")
    public static void spraysItsChaser(TestContext t) {
        TestPlayer chaser = t.player("Chaser", 0, -3)
            .undying();
        EntitySkunk skunk = t.spawn(EntitySkunk::new, 0, 0);
        t.always(
            "its brain runs",
            () -> !t.brain(skunk)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(skunk)
                .foreignWrites() == 0);
        t.always("(the player keeps after it)", () -> {
            if (chaser.distanceTo(skunk) > 2.5) chaser.walkTo(skunk);
            else chaser.stop();
            return true;
        });
        t.sequence()
            .waitUntil("it sprays", () -> skunk.getSprayTime() > 0, 600)
            .waitUntil(
                "the player is nauseous",
                () -> chaser.entity()
                    .isPotionActive(Potion.confusion),
                150)
            .succeed();
    }

    @GameTest(timeout = 100, description = "a glass bottle scoops up skunk spray, and the stink bottle pours it back")
    public static void bottlesItsSpray(TestContext t) {
        TestPlayer player = t.player("Bottler", 0, -2);
        t.sequence()
            .then(() -> {
                int x = (int) Math.floor(t.x(0)), y = (int) t.y(0), z = (int) Math.floor(t.z(0));
                t.check(BlockSkunkSpray.place(t.world(), x, y, z, ForgeDirection.DOWN), "it won't spray the floor");
                player.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.glass_bottle));
                t.check(
                    ModBlocks.SKUNK_SPRAY.onBlockActivated(t.world(), x, y, z, player.entity(), 1, .5F, 0, .5F),
                    "the bottle won't take it");
                t.check(
                    t.world()
                        .isAirBlock(x, y, z),
                    "the spray is still there");
                t.check(player.entity().inventory.hasItem(ModItems.STINK_BOTTLE), "no stink bottle came of it");
                ItemStack bottle = new ItemStack(ModItems.STINK_BOTTLE);
                player.entity()
                    .setCurrentItemOrArmor(0, bottle);
                t.check(
                    bottle.getItem()
                        .onItemUse(bottle, player.entity(), t.world(), x, y - 1, z, 1, .5F, 1, .5F),
                    "the stink bottle won't pour");
                t.check(
                    t.world()
                        .getBlock(x, y, z) == ModBlocks.SKUNK_SPRAY,
                    "it poured nothing");
                t.check(player.entity().inventory.hasItem(Items.glass_bottle), "it didn't give the glass bottle back");
            })
            .succeed();
    }

    @GameTest(timeout = 100, description = "skunk spray on a wall goes with the wall")
    public static void sprayGoesWithItsWall(TestContext t) {
        t.sequence()
            .then(() -> {
                int x = (int) Math.floor(t.x(0)), y = (int) t.y(1), z = (int) Math.floor(t.z(0));
                t.world()
                    .setBlock(x + 1, y, z, Blocks.stone);
                t.check(BlockSkunkSpray.place(t.world(), x, y, z, ForgeDirection.EAST), "it won't spray the wall");
                t.world()
                    .setBlockToAir(x + 1, y, z);
                t.check(
                    t.world()
                        .isAirBlock(x, y, z),
                    "the spray hangs in the air");
            })
            .succeed();
    }
}

package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityUnderminer;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * The underminer: it fades from players in survival nearby, mimes mining the stone that hides an ore, takes ores
 * thrown to it, and its pickaxe keeps what it digs when its holder's pockets are full.
 */
public final class MobRewindUnderminerGameTests {

    private MobRewindUnderminerGameTests() {}

    private static EntityUnderminer underminer(TestContext t, double x, double z) {
        EntityUnderminer underminer = t.spawn(EntityUnderminer::new, x, z);
        underminer.setCurrentItemOrArmor(0, new ItemStack(ModItems.GHOSTLY_PICKAXE));
        t.always(
            "its brain runs",
            () -> !t.brain(underminer)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(underminer)
                .foreignWrites() == 0);
        return underminer;
    }

    @GameTest(timeout = 100, description = "an underminer fades from sight when a player in survival comes near")
    public static void fadesFromPlayersNearby(TestContext t) {
        t.player("Visitor", 0, 4)
            .undying();
        EntityUnderminer underminer = underminer(t, 0, 0);
        t.sequence()
            .waitUntil("it fades away", underminer::isFullyHidden, 40)
            .then(
                () -> t.check(
                    !underminer.attackEntityFrom(net.minecraft.util.DamageSource.generic, 1),
                    "it can be hurt while hidden"))
            .succeed();
    }

    @GameTest(timeout = 600, description = "an underminer floats over and mimes mining the stone that hides an ore")
    public static void minesAtTheStoneHidingAnOre(TestContext t) {
        t.player("Watcher", 0, -20)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.fill(-3, 0, 4, 3, 3, 4, Blocks.stone);
        t.setBlock(0, 1, 5, Blocks.iron_ore);
        t.fill(-3, 0, 6, 3, 3, 6, Blocks.stone);
        EntityUnderminer underminer = underminer(t, 0, 0);
        t.turnOff(underminer, "stroll");
        t.sequence()
            .waitUntil("it mines", underminer::isVisuallyMining, 550)
            .then(() -> {
                ChunkCoordinates at = underminer.getMiningPos();
                t.check(at != null, "it mines nothing");
                t.check(
                    t.world()
                        .getBlock(at.posX, at.posY, at.posZ) == Blocks.stone,
                    "it mines something other than the stone in front of the ore");
                double dx = at.posX + .5 - t.x(0), dz = at.posZ + .5 - t.z(5);
                t.check(dx * dx + dz * dz <= 4.5, "the stone it mines is nowhere near the ore");
            })
            .succeed();
    }

    @GameTest(timeout = 100, description = "an underminer takes an ore thrown to it and stays in sight")
    public static void takesOresThrownToIt(TestContext t) {
        TestPlayer thrower = t.player("Thrower", 0, 3)
            .undying();
        EntityUnderminer underminer = underminer(t, 0, 0);
        EntityItem ore = new EntityItem(t.world(), t.x(0), t.y(0), t.z(0), new ItemStack(Blocks.gold_ore));
        t.sequence()
            .then(
                () -> t.world()
                    .spawnEntityInWorld(ore))
            .waitUntil("it takes the ore", () -> ore.isDead, 40)
            .waitTicks(10)
            .then(
                () -> t.check(
                    !underminer.isHiding(),
                    "it hides from " + thrower.entity()
                        .getCommandSenderName()))
            .succeed();
    }

    @GameTest(timeout = 60, description = "a ghostly pickaxe keeps what it digs when its holder's inventory is full")
    public static void pickaxeKeepsDropsInAFullInventory(TestContext t) {
        TestPlayer miner = t.player("Miner", 0, -2)
            .undying();
        t.sequence()
            .then(() -> {
                net.minecraft.entity.player.InventoryPlayer inventory = miner.entity().inventory;
                ItemStack pickaxe = new ItemStack(ModItems.GHOSTLY_PICKAXE);
                inventory.setInventorySlotContents(0, pickaxe);
                inventory.currentItem = 0;
                for (int i = 1; i < inventory.mainInventory.length; i++)
                    inventory.setInventorySlotContents(i, new ItemStack(Blocks.dirt, 64));
                int x = (int) Math.floor(t.x(0)), y = (int) t.y(0), z = (int) Math.floor(t.z(0));
                t.world()
                    .setBlock(x, y, z, Blocks.cobblestone);
                t.check(miner.entity().theItemInWorldManager.tryHarvestBlock(x, y, z), "it can't dig");
                ItemStack held = inventory.getStackInSlot(0);
                t.check(
                    held != null && held.hasTagCompound()
                        && held.getTagCompound()
                            .getTagList("Items", 10)
                            .tagCount() == 1,
                    "the cobblestone isn't in the pickaxe");
            })
            .succeed();
    }
}

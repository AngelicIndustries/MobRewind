package industries.angelic.mobrewind.gametest;

import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.api.seal.SealRegistry;
import industries.angelic.mobrewind.common.entity.EntityRockyRoller;
import industries.angelic.mobrewind.common.event.AlexsArmorHandler;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * Alex's Mobs' later items: lava bottles, the rock shell chestplate's roll and the shells for it, and the recipes and
 * seal reward that bring the rest in.
 */
public final class MobRewindAlexsItemsGameTests {

    private MobRewindAlexsItemsGameTests() {}

    @GameTest(
        timeout = 20,
        description = "a glass bottle used on a lava source fills with lava and sets its filler alight")
    public static void lavaBottleFills(TestContext t) {
        t.fill(-1, 0, 2, 1, 0, 4, Blocks.lava);
        TestPlayer filler = t.player("Filler", 0, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        filler.undying();
        t.sequence()
            .then(() -> {
                filler.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.glass_bottle, 2));
                // South and down at the lava three blocks off, from the filler's eyes.
                filler.entity().rotationYaw = 0;
                filler.entity().rotationPitch = 20;
                t.check(AlexsArmorHandler.fillLavaBottle(t.world(), filler.entity()), "the bottle didn't fill");
                t.check(filler.entity().inventory.hasItem(ModItems.LAVA_BOTTLE), "the filler has no lava bottle");
                t.check(
                    filler.entity()
                        .isBurning(),
                    "the lava didn't burn the filler");
                t.check(
                    filler.entity()
                        .getCurrentEquippedItem().stackSize == 1,
                    "the glass bottle wasn't used up");
            })
            .succeed();
    }

    @GameTest(
        timeout = 60,
        description = "a sprinting player in a rock shell chestplate rolls into a ball and bowls over a pig")
    public static void rockyChestplateRolls(TestContext t) {
        TestPlayer roller = t.player("Roller", -3, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 1, 0);
        float health = pig.getHealth();
        t.sequence()
            // A roll waits a second after the last, counted from the roller's first tick.
            .waitTicks(25)
            .then(() -> {
                roller.entity()
                    .setCurrentItemOrArmor(3, new ItemStack(ModItems.ROCKY_CHESTPLATE));
                roller.entity().rotationYaw = -90;
                roller.sprint(true);
            })
            .waitUntil("it rolls", () -> AlexsArmorHandler.isRockyRolling(roller.entity()), 5)
            .waitUntil("the roll hurts the pig", () -> pig.getHealth() < health, 40)
            .then(() -> {
                roller.sprint(false);
                roller.sneak(true);
            })
            .waitUntil("sneaking ends the roll", () -> !AlexsArmorHandler.isRockyRolling(roller.entity()), 30)
            .succeed();
    }

    @GameTest(timeout = 300, description = "rocky rollers drop their shells three times in four")
    public static void rockyRollersDropShells(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(t.x(-12), t.y(-1), t.z(-12), t.x(12), t.y(6), t.z(12));
        int[] killed = new int[1];
        t.sequence()
            .then(() -> {
                for (int i = 0; i < 16; i++) {
                    EntityRockyRoller roller = t.spawn(EntityRockyRoller::new, -10 + (i % 4) * 6, -6 + (i / 4) * 4);
                    roller.attackEntityFrom(DamageSource.outOfWorld, 1000);
                    killed[0]++;
                }
            })
            .waitTicks(30)
            .then(() -> {
                int shells = 0;
                for (Object o : t.world()
                    .getEntitiesWithinAABB(EntityItem.class, box)) {
                    ItemStack stack = ((EntityItem) o).getEntityItem();
                    if (stack.getItem() == ModItems.ROCKY_SHELL) shells += stack.stackSize;
                }
                t.check(shells >= 6 && shells <= killed[0], shells + " shells from " + killed[0] + " rocky rollers");
            })
            .succeed();
    }

    @GameTest(timeout = 20, description = "the later items have their recipes, and seals can bring up the Thime disc")
    @SuppressWarnings("unchecked")
    public static void recipesAndRewards(TestContext t) {
        t.sequence()
            .then(() -> {
                boolean sopa = false, chestplate = false, boots = false, tack = false, saddle = false;
                for (IRecipe recipe : (List<IRecipe>) CraftingManager.getInstance()
                    .getRecipeList()) {
                    ItemStack out = recipe.getRecipeOutput();
                    if (out == null) continue;
                    sopa |= out.getItem() == ModItems.SOPA_DE_MACACO;
                    chestplate |= out.getItem() == ModItems.ROCKY_CHESTPLATE;
                    boots |= out.getItem() == ModItems.FLYING_FISH_BOOTS;
                    tack |= out.getItem() == ModItems.STRADDLE_HELMET;
                    saddle |= out.getItem() == ModItems.STRADDLE_SADDLE;
                }
                t.check(
                    sopa && chestplate && boots && tack && saddle,
                    "sopa " + sopa
                        + ", chestplate "
                        + chestplate
                        + ", boots "
                        + boots
                        + ", tack "
                        + tack
                        + ", saddle "
                        + saddle);
                ItemStack disc = SealRegistry.reward("alexsmobs:music_disc_thime");
                t.check(disc != null && disc.getItem() == ModItems.MUSIC_DISC_THIME, "seals don't bring up Thime");
            })
            .succeed();
    }
}

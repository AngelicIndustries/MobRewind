package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityBananaSlug;
import industries.angelic.mobrewind.common.item.ModItems;

/** The banana slug: it climbs walls to its food and drops slime now and then. */
public final class MobRewindBananaSlugGameTests {

    private MobRewindBananaSlugGameTests() {}

    private static void runs(TestContext t, EntityBananaSlug slug) {
        t.always(
            "its brain runs",
            () -> !t.brain(slug)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(slug)
                .foreignWrites() == 0);
    }

    @GameTest(
        timeout = 700,
        description = "a banana slug at the bottom of a pit climbs its wall to a player holding a brown mushroom")
    public static void climbsToItsFood(TestContext t) {
        t.fill(-1, -2, -1, 1, -1, 1, Blocks.air);
        TestPlayer feeder = t.player("Feeder", 4, 0);
        feeder.entity()
            .setCurrentItemOrArmor(0, new ItemStack(Blocks.brown_mushroom));
        EntityBananaSlug slug = t.spawnAt(EntityBananaSlug::new, 0, -2, 0, false);
        runs(t, slug);
        t.sequence()
            .waitUntil("it is out of the pit", () -> slug.posY >= t.y(0) - .1, 600)
            .succeed();
    }

    @GameTest(timeout = 100, description = "a banana slug drops a glob of slime when its time comes")
    public static void dropsSlime(TestContext t) {
        t.player("Watcher", 0, -8)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityBananaSlug slug = t.spawn(EntityBananaSlug::new, 0, 0);
        NBTTagCompound tag = new NBTTagCompound();
        slug.writeEntityToNBT(tag);
        tag.setInteger("SlimeTime", 3);
        slug.readEntityFromNBT(tag);
        t.sequence()
            .waitUntil("it dropped slime", () -> {
                for (Object o : t.world()
                    .getEntitiesWithinAABB(EntityItem.class, slug.boundingBox.expand(2, 2, 2)))
                    if (((EntityItem) o).getEntityItem()
                        .getItem() == ModItems.BANANA_SLUG_SLIME) return true;
                return false;
            }, 60)
            .succeed();
    }
}

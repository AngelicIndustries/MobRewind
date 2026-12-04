package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityCapuchinMonkey;
import industries.angelic.mobrewind.common.item.ModItems;

/** The capuchin monkey: it scratches what it goes for, and tamed it rides on its owner's head. */
public final class MobRewindCapuchinGameTests {

    private MobRewindCapuchinGameTests() {}

    @GameTest(timeout = 400, description = "a capuchin monkey goes for its target and scratches it")
    public static void scratchesItsTarget(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 5, 0);
        EntityCapuchinMonkey monkey = t.spawn(EntityCapuchinMonkey::new, -4, 0);
        t.always(
            "its brain runs",
            () -> !t.brain(monkey)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(monkey)
                .foreignWrites() == 0);
        t.sequence()
            .then(() -> monkey.setAttackTarget(pig))
            .waitUntil("the pig is hurt", () -> pig.getHealth() < pig.getMaxHealth() || !pig.isEntityAlive(), 300)
            .succeed();
    }

    @GameTest(timeout = 300, description = "a tamed capuchin monkey rides on its owner's head, turning with them")
    public static void ridesOnItsOwnersHead(TestContext t) {
        TestPlayer owner = t.player("Owner", 0, 0)
            .undying();
        EntityCapuchinMonkey monkey = t.spawn(EntityCapuchinMonkey::new, 0, 1);
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(monkey)
                .foreignWrites() == 0);
        t.sequence()
            .waitTicks(3)
            .then(() -> {
                owner.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(ModItems.BANANA, 64));
                for (int i = 0; i < 80 && !monkey.isTamed(); i++)
                    t.check(monkey.interact(owner.entity()), "it won't take a banana");
                t.check(monkey.isTamed(), "eighty bananas didn't tame it");
                owner.entity()
                    .setCurrentItemOrArmor(0, null);
                owner.entity()
                    .setSneaking(true);
                t.check(monkey.interact(owner.entity()), "it won't climb on");
                owner.entity()
                    .setSneaking(false);
            })
            .waitUntil("it sits on their head", () -> monkey.ridingEntity == owner.entity(), 10)
            .waitTicks(10)
            .then(() -> {
                t.check(
                    Math.abs(monkey.posY - owner.entity().boundingBox.maxY - .1) < .05,
                    "it isn't on top of their head: " + (monkey.posY - owner.entity().boundingBox.maxY));
                owner.entity().rotationYaw = owner.entity().rotationYawHead = owner.entity().rotationYaw + 90;
            })
            .waitTicks(3)
            .then(
                () -> t.check(
                    Math.abs(monkey.rotationYawHead - owner.entity().rotationYawHead) < 1,
                    "it doesn't turn with them"))
            .succeed();
    }
}

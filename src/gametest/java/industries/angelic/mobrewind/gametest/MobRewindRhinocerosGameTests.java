package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityRhinoceros;

/** The rhinoceros: it charges players who come close, defends a player it trusts, and gores with a potion. */
public final class MobRewindRhinocerosGameTests {

    private MobRewindRhinocerosGameTests() {}

    private static void runs(TestContext t, EntityRhinoceros rhino) {
        t.always(
            "its brain runs",
            () -> !t.brain(rhino)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(rhino)
                .foreignWrites() == 0);
    }

    @GameTest(description = "the rhino flings a moving player along its own heading")
    public static void throwMomentum(TestContext t) {
        EntityRhinoceros rhino = new EntityRhinoceros(t.world());
        rhino.setPosition(t.x(0), t.y(0), t.z(0));
        rhino.motionX = .2;
        EntityPlayerMP victim = t.player("Victim", 0, 2)
            .entity();
        victim.motionX = -.7;
        victim.motionZ = 1.5;
        rhino.setAttackTarget(victim);
        rhino.setAnimation(EntityRhinoceros.ANIMATION_FLING);
        rhino.setAnimationTick(5);
        rhino.onUpdate();
        double yaw = Math.toRadians(rhino.rotationYaw), strength = victim.motionY / .3;
        t.check(strength >= .999 && strength < 1.501, "no fling");
        t.check(
            Math.abs(victim.motionX - rhino.motionX + Math.sin(yaw) * strength) < .001
                && Math.abs(victim.motionZ - rhino.motionZ - Math.cos(yaw) * strength) < .001,
            "fling stacked velocity");
        t.sequence()
            .succeed();
    }

    @GameTest(timeout = 500, description = "a rhinoceros charges and gores a player standing next to it")
    public static void goresAPlayerClose(TestContext t) {
        TestPlayer player = t.player("Victim", 0, 0)
            .undying();
        // Within the 3 blocks it notices players at, centre to centre, and kept from wandering off first.
        EntityRhinoceros rhino = t.spawn(EntityRhinoceros::new, 2.5, 0);
        t.turnOff(rhino, "wander");
        runs(t, rhino);
        t.sequence()
            .waitUntil("it gores the player", player::wasHurt, 450)
            .succeed();
    }

    @GameTest(
        timeout = 500,
        description = "a rhinoceros fed wheat leaves its feeder alone and goes for a zombie that hits them")
    public static void defendsItsFeeder(TestContext t) {
        TestPlayer feeder = t.player("Feeder", 0, 0)
            .undying();
        EntityRhinoceros rhino = t.spawn(EntityRhinoceros::new, 3.5, 0);
        runs(t, rhino);
        EntityZombie[] zombie = new EntityZombie[1];
        t.sequence()
            .then(() -> {
                feeder.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.wheat));
                t.check(rhino.interact(feeder.entity()), "it won't take the wheat");
                t.check(
                    rhino.trusts(
                        feeder.entity()
                            .getUniqueID()),
                    "it doesn't trust its feeder");
            })
            .waitTicks(150)
            .then(() -> {
                t.check(!feeder.wasHurt(), "it gored its feeder");
                zombie[0] = t.spawnVanilla(EntityZombie::new, -3, 0);
                zombie[0].setAttackTarget(feeder.entity());
            })
            .waitUntil("the zombie hits the feeder", feeder::wasHurt, 200)
            .waitUntil(
                "it hurts the zombie",
                () -> zombie[0].getHealth() < zombie[0].getMaxHealth() || !zombie[0].isEntityAlive(),
                140)
            .succeed();
    }

    @GameTest(timeout = 300, description = "a rhinoceros dipped in a potion of poison poisons what it gores")
    public static void goresWithAPotion(TestContext t) {
        TestPlayer dipper = t.player("Dipper", 0, -6)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityRhinoceros rhino = t.spawn(EntityRhinoceros::new, 0, 0);
        EntityVillager villager = t.spawn(EntityVillager::new, 4, 0);
        villager.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .setBaseValue(0);
        runs(t, rhino);
        t.sequence()
            .then(() -> {
                dipper.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.potionitem, 1, 8196));
                t.check(rhino.interact(dipper.entity()), "it won't take the potion");
                t.check(rhino.getHornPotion() == Potion.poison, "its horn has no poison");
                rhino.setAttackTarget(villager);
            })
            .waitUntil("the villager is poisoned", () -> villager.isPotionActive(Potion.poison), 250)
            .succeed();
    }

    @GameTest(description = "wheat stops an incoming fling against the new trusted player")
    public static void feedDuringFling(TestContext t) {
        EntityRhinoceros rhino = t.spawn(EntityRhinoceros::new, 0, 0);
        EntityPlayerMP player = t.player("Feeder", 0, 2)
            .entity();
        rhino.setAttackTarget(player);
        rhino.setAnimation(EntityRhinoceros.ANIMATION_FLING);
        rhino.setAnimationTick(4);
        player.setCurrentItemOrArmor(0, new ItemStack(Items.wheat));
        t.check(rhino.interact(player) && rhino.trusts(player.getUniqueID()), "wheat refused");
        rhino.onUpdate();
        t.check(
            rhino.getAttackTarget() == null && player.hurtTime == 0 && player.motionY == 0,
            "trusted feeder still targeted or flung");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "water washes the horn but an awkward potion stays in the player's hand")
    public static void washHorn(TestContext t) {
        EntityRhinoceros rhino = t.spawn(EntityRhinoceros::new, 0, 0);
        EntityPlayerMP player = t.player("Dipper", 0, 2)
            .entity();
        player.setCurrentItemOrArmor(0, new ItemStack(Items.potionitem, 1, 8196));
        t.check(rhino.interact(player) && rhino.getHornPotion() == Potion.poison, "no poison");
        ItemStack awkward = new ItemStack(Items.potionitem, 1, 16);
        player.setCurrentItemOrArmor(0, awkward);
        t.check(
            !rhino.interact(player) && rhino.getHornPotion() == Potion.poison
                && player.getCurrentEquippedItem() == awkward
                && awkward.stackSize == 1,
            "awkward potion washed the horn");
        player.setCurrentItemOrArmor(0, new ItemStack(Items.potionitem, 1, 0));
        t.check(
            rhino.interact(player) && rhino.getHornPotion() == null && player.inventory.hasItem(Items.glass_bottle),
            "water failed to wash the horn or return the bottle");
        t.sequence()
            .succeed();
    }
}

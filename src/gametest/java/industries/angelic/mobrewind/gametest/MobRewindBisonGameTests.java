package industries.angelic.mobrewind.gametest;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.GameRules;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.common.entity.EntityBison;
import industries.angelic.mobrewind.common.item.ModItems;

/** The bison: it charges players close by, is shorn for fur, wears a snow coat, and bulls butt heads. */
public final class MobRewindBisonGameTests {

    private MobRewindBisonGameTests() {}

    private static EntityBison bison(TestContext t, double x, double z) {
        EntityBison bison = t.spawn(EntityBison::new, x, z);
        t.turnOff(bison, "wander");
        t.always(
            "its brain runs",
            () -> !t.brain(bison)
                .hasFailed());
        t.always(
            "nothing but its motor turns it",
            () -> t.brain(bison)
                .foreignWrites() == 0);
        return bison;
    }

    private static int chargeCooldown(EntityBison bison) {
        NBTTagCompound tag = new NBTTagCompound();
        bison.writeEntityToNBT(tag);
        return tag.getInteger("ChargeCooldown");
    }

    private static void readyToCharge(EntityBison bison) {
        NBTTagCompound tag = new NBTTagCompound();
        bison.writeEntityToNBT(tag);
        tag.setInteger("ChargeCooldown", 0);
        bison.readEntityFromNBT(tag);
    }

    @GameTest(description = "a second gore replaces the previous throw with the bison's momentum")
    public static void throwMomentum(TestContext t) {
        EntityBison bison = new EntityBison(t.world());
        bison.setPosition(t.x(0), t.y(0), t.z(0));
        bison.motionX = .2;
        EntityPlayerMP victim = t.player("Victim", 0, 2)
            .entity();
        // Isolate the launch on a repeat attack frame from vanilla damage knockback.
        victim.attackEntityFrom(DamageSource.generic, 10);
        victim.motionX = -.7;
        victim.motionZ = 1.5;
        bison.setAttackTarget(victim);
        bison.setAnimation(EntityBison.ANIMATION_ATTACK);
        bison.setAnimationTick(10);
        bison.onUpdate();
        double yaw = Math.toRadians(bison.rotationYaw);
        t.check(Math.abs(victim.motionY - .5) < .001, "no regular toss");
        t.check(
            Math.abs(victim.motionX - bison.motionX + Math.sin(yaw) * .6) < .001
                && Math.abs(victim.motionZ - bison.motionZ - Math.cos(yaw) * .6) < .001,
            "gore stacked velocity");
        t.sequence()
            .succeed();
    }

    @GameTest(timeout = 500, description = "a bison gores a player standing next to it")
    public static void goresAPlayerClose(TestContext t) {
        TestPlayer player = t.player("Victim", 0, 0)
            .undying();
        bison(t, 2.5, 0);
        t.sequence()
            .waitUntil("it gores the player", player::wasHurt, 450)
            .succeed();
    }

    @GameTest(timeout = 100, description = "a bison shorn gives two or three furs")
    public static void shornForFur(TestContext t) {
        t.player("Watcher", 0, -8)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityBison bison = bison(t, 0, 0);
        t.sequence()
            .waitTicks(3)
            .then(() -> {
                ItemStack shears = new ItemStack(Items.shears);
                t.check(bison.isShearable(shears, t.world(), 0, 0, 0), "it can't be shorn");
                List<ItemStack> drops = bison.onSheared(shears, t.world(), 0, 0, 0, 0);
                t.check(
                    drops.size() >= 2 && drops.get(0)
                        .getItem() == ModItems.BISON_FUR,
                    "it gives no fur");
                t.check(bison.isSheared() && !bison.isShearable(shears, t.world(), 0, 0, 0), "it isn't shorn");
            })
            .succeed();
    }

    @GameTest(timeout = 100, description = "a snow block gives a bison a snow coat, and a shovel takes it off")
    public static void snowCoat(TestContext t) {
        TestPlayer keeper = t.player("Keeper", 0, -3);
        EntityBison bison = bison(t, 0, 0);
        t.sequence()
            .waitTicks(3)
            .then(() -> {
                keeper.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Blocks.snow));
                t.check(bison.interact(keeper.entity()), "it won't take the snow");
                t.check(bison.isSnowy(), "it has no snow coat");
            })
            .waitTicks(20)
            .then(() -> {
                t.check(bison.isSnowy(), "its snow coat melted without snowfall");
                keeper.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.iron_shovel));
                t.check(bison.interact(keeper.entity()), "the shovel does nothing");
                t.check(!bison.isSnowy(), "its snow coat stays");
            })
            .succeed();
    }

    @GameTest(timeout = 900, description = "two bulls charge and butt heads, then wait before the next")
    public static void bullsButtHeads(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityBison a = bison(t, -5, 0), b = bison(t, 5, 0);
        readyToCharge(a);
        readyToCharge(b);
        t.sequence()
            .waitUntil("they charge", () -> a.isCharging() || b.isCharging(), 600)
            .waitUntil("they butt heads", () -> chargeCooldown(a) > 0 || chargeCooldown(b) > 0, 250)
            .succeed();
    }

    @GameTest(timeout = 100, description = "a grazing bison leaves the grass be unless mobs may grief")
    public static void grazesByTheRule(TestContext t) {
        t.fill(-3, -1, -3, 3, -1, 3, Blocks.grass);
        GameRules rules = t.world()
            .getGameRules();
        String before = rules.getGameRuleStringValue("mobGriefing");
        t.onEnd(() -> rules.setOrCreateGameRule("mobGriefing", before));
        EntityBison bison = bison(t, 0, 0);
        t.sequence()
            .waitTicks(5)
            .then(() -> {
                rules.setOrCreateGameRule("mobGriefing", "false");
                graze(bison);
                t.check(grassUnder(bison), "it ate the grass with griefing off");
                rules.setOrCreateGameRule("mobGriefing", "true");
                graze(bison);
                t.check(!grassUnder(bison), "it left the grass with griefing on");
            })
            .succeed();
    }

    private static void graze(EntityBison bison) {
        bison.setAnimation(EntityBison.ANIMATION_EAT);
        bison.setAnimationTick(30);
        bison.onUpdate();
    }

    private static boolean grassUnder(EntityBison bison) {
        return bison.worldObj.getBlock(
            MathHelper.floor_double(bison.posX),
            MathHelper.floor_double(bison.boundingBox.minY) - 1,
            MathHelper.floor_double(bison.posZ)) == Blocks.grass;
    }
}

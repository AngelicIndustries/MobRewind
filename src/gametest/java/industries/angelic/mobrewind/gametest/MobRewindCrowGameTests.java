package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityCrow;

public final class MobRewindCrowGameTests {

    private MobRewindCrowGameTests() {}

    @GameTest(description = "crow flight advances gait once, and a hit preserves the moving pose through landing")
    public static void flightGait(TestContext t) {
        EntityCrow crow = t.spawnAt(EntityCrow::new, 0, 4, 0, false);
        crow.setFlying(true);
        crow.prevPosX = crow.posX;
        crow.prevPosZ = crow.posZ;
        crow.motionX = .125;
        crow.moveEntityWithHeading(0, 0);
        t.check(Math.abs(crow.limbSwingAmount - .2F) < .001F, "flight gait " + crow.limbSwingAmount);
        t.check(Math.abs(crow.limbSwing - .2F) < .001F, "flight phase " + crow.limbSwing);
        t.check(crow.attackEntityFrom(DamageSource.generic, 1), "damage rejected");
        t.check(Math.abs(crow.limbSwingAmount - .2F) < .001F && crow.hurtTime > 0, "hurt changed the pose");
        crow.setFlying(false);
        crow.setPosition(t.x(0), t.y(0), t.z(0));
        crow.onGround = true;
        crow.motionX = crow.motionY = crow.motionZ = 0;
        crow.moveEntityWithHeading(0, 0);
        t.check(Math.abs(crow.limbSwingAmount - .12F) < .001F, "landing gait " + crow.limbSwingAmount);
        t.sequence()
            .succeed();
    }

    @GameTest(timeout = 120, description = "a crow waits forty ticks before picking up a creative drop")
    public static void creativeDrop(TestContext t) {
        t.player("Watcher", 0, -10)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityCrow crow = t.spawn(EntityCrow::new, 0, 0);
        t.turnOff(crow, "idle");
        EntityItem seeds = new EntityItem(t.world(), t.x(.4), t.y(.2), t.z(0), new ItemStack(Items.pumpkin_seeds));
        seeds.setAgeToCreativeDespawnTime();
        seeds.motionX = seeds.motionY = seeds.motionZ = 0;
        t.world()
            .spawnEntityInWorld(seeds);
        t.onEnd(seeds::setDead);
        t.sequence()
            .waitUntil("the crow takes the seeds", () -> crow.getHeldItem() != null, 100)
            .then(() -> {
                t.check(seeds.ticksExisted > 40, "took seeds at tick " + seeds.ticksExisted);
                t.check(
                    seeds.isDead && crow.getHeldItem()
                        .getItem() == Items.pumpkin_seeds,
                    "seeds were not transferred");
            })
            .succeed();
    }
}

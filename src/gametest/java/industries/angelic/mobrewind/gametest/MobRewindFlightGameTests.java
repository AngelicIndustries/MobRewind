package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityCrow;
import industries.angelic.mobrewind.common.entity.EntitySoulVulture;
import industries.angelic.mobrewind.common.entity.EntityVoidWorm;

public final class MobRewindFlightGameTests {

    private MobRewindFlightGameTests() {}

    @GameTest(description = "a crow keeps its moving pose through damage and eases to rest on landing")
    public static void crow(TestContext t) {
        EntityCrow crow = t.spawnAt(EntityCrow::new, 0, 4, 0, false);
        crow.setFlying(true);
        flightGait(t, crow, () -> crow.setFlying(false));
    }

    @GameTest(description = "a soul vulture keeps its moving pose through damage and eases to rest on landing")
    public static void soulVulture(TestContext t) {
        EntitySoulVulture bird = t.spawnAt(EntitySoulVulture::new, 0, 4, 0, false);
        bird.setFlying(true);
        flightGait(t, bird, () -> bird.setFlying(false));
    }

    @GameTest(description = "a void worm's head follows its movement through damage and eases back when it stops")
    public static void voidWorm(TestContext t) {
        flightGait(t, t.spawnAt(EntityVoidWorm::new, 0, 8, 0, false), null);
    }

    private static void flightGait(TestContext t, EntityLivingBase mob, Runnable land) {
        mob.prevPosX = mob.posX;
        mob.prevPosZ = mob.posZ;
        mob.motionX = .125;
        mob.moveEntityWithHeading(0, 0);
        t.check(Math.abs(mob.limbSwingAmount - .2F) < .001F, "flight gait " + mob.limbSwingAmount);
        t.check(Math.abs(mob.limbSwing - .2F) < .001F, "flight phase " + mob.limbSwing);
        t.check(mob.attackEntityFrom(DamageSource.generic, 1), "damage rejected");
        t.check(Math.abs(mob.limbSwingAmount - .2F) < .001F && mob.hurtTime > 0, "hurt changed the pose");
        if (land != null) {
            land.run();
            mob.setPosition(t.x(0), t.y(0), t.z(0));
            mob.onGround = true;
        }
        mob.prevPosX = mob.posX;
        mob.prevPosZ = mob.posZ;
        mob.motionX = mob.motionY = mob.motionZ = 0;
        mob.moveEntityWithHeading(0, 0);
        t.check(Math.abs(mob.limbSwingAmount - .12F) < .001F, "stationary gait " + mob.limbSwingAmount);
        t.sequence()
            .succeed();
    }
}

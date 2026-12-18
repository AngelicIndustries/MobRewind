package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.player.EntityPlayerMP;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityGuster;

public final class MobRewindGusterGameTests {

    private MobRewindGusterGameTests() {}

    @GameTest(description = "the server authorizes a player orbit without sending stale velocity corrections")
    public static void playerOrbit(TestContext t) {
        EntityPlayerMP player = t.player("Rider", 0, 0)
            .entity();
        EntityGuster guster = new EntityGuster(t.world());
        guster.setPosition(player.posX, player.posY, player.posZ - 1);
        int original = player.getEntityId();
        try {
            // No world ticks while borrowing the first login's ID.
            player.setEntityId(0);
            player.velocityChanged = false;
            t.check(guster.beginLift(player) && guster.hasLiftedEntity(), "player zero was not grabbed");
            guster.onLivingUpdate();
            t.check(!player.velocityChanged, "a stale S12 would overwrite the local player's orbit");
            double x = player.posX + player.motionX - guster.posX;
            double z = player.posZ + player.motionZ - guster.posZ;
            t.check(Math.abs(Math.atan2(x, z) - .25) < .001, "wrong first orbit angle");
            t.check(Math.abs(Math.hypot(x, z) - 1.05) < .001, "wrong first orbit radius");
            t.check(Math.abs(player.motionY - .1) < .001, "wrong lift speed");
            player.velocityChanged = true;
            guster.onLivingUpdate();
            t.check(player.velocityChanged, "the orbit suppressed an unrelated velocity change");
            guster.releaseLift();
            t.check(!guster.hasLiftedEntity() && !guster.beginLift(player), "missing release or cooldown");
        } finally {
            player.setEntityId(original);
        }
        t.sequence()
            .succeed();
    }
}

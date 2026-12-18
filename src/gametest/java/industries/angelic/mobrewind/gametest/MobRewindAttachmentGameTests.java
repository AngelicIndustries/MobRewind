package industries.angelic.mobrewind.gametest;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.mobrewind.common.entity.EntityBaldEagle;
import industries.angelic.mobrewind.common.entity.EntityCrimsonMosquito;
import industries.angelic.mobrewind.common.entity.EntityCrocodile;
import industries.angelic.mobrewind.common.entity.EntityCrow;
import industries.angelic.mobrewind.common.entity.EntityElephant;
import industries.angelic.mobrewind.common.entity.EntityEndergrade;
import industries.angelic.mobrewind.common.entity.EntityEnderiophage;
import industries.angelic.mobrewind.common.entity.EntityGiantSquid;
import industries.angelic.mobrewind.common.entity.EntityGrizzlyBear;
import industries.angelic.mobrewind.common.entity.EntityKomodoDragon;
import industries.angelic.mobrewind.common.entity.EntityPotoo;
import industries.angelic.mobrewind.common.entity.EntityWarpedMosco;
import industries.angelic.mobrewind.common.item.ModItems;

/** Exercise the same attachments with the server and local player's different 1.7 coordinate origins. */
public final class MobRewindAttachmentGameTests {

    private MobRewindAttachmentGameTests() {}

    static void localOrigin(EntityPlayerMP player) {
        double feet = player.boundingBox.minY;
        player.yOffset = 1.62F;
        player.eyeHeight = .12F;
        player.setPosition(player.posX, feet + player.yOffset, player.posZ);
    }

    @GameTest(description = "the player's feet follow the modern saddle height on both sides")
    public static void ridingHeight(TestContext t) {
        EntityPlayerMP player = t.player("Rider", 0, 0)
            .entity();
        EntityGrizzlyBear bear = t.spawn(EntityGrizzlyBear::new, 0, 3);
        Entity[] mounts = { bear, t.spawn(EntityKomodoDragon::new, 3, 0), t.spawn(EntityEndergrade::new, -3, 0),
            t.spawn(EntityElephant::new, 0, -3) };
        for (int side = 0; side < 2; side++) {
            if (side == 1) localOrigin(player);
            for (Entity mount : mounts) {
                player.mountEntity(mount);
                mount.updateRiderPosition();
                double offset = player.boundingBox.minY - mount.posY - mount.getMountedYOffset();
                t.check(
                    Math.abs(offset + .35) < .001,
                    mount.getClass()
                        .getSimpleName() + " rider offset "
                        + offset);
                player.mountEntity(null);
            }
        }
        bear.standProgress = 10;
        bear.renderYawOffset = 0;
        player.mountEntity(bear);
        bear.updateRiderPosition();
        t.check(Math.abs(player.posZ - bear.posZ + .7) < .001, "the rider stayed behind when the bear stood up");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "the falconry glove and shoulders stay at the same height for their owner")
    public static void birds(TestContext t) {
        EntityPlayerMP player = t.player("Falconer", 0, 0)
            .entity();
        player.setCurrentItemOrArmor(0, new ItemStack(ModItems.FALCONRY_GLOVE));
        String owner = player.getUniqueID()
            .toString();
        EntityCrow crow = t.spawn(EntityCrow::new, 1, 0);
        crow.setTamed(true);
        crow.func_152115_b(owner);
        crow.setCommand(1);
        EntityBaldEagle eagle = t.spawn(EntityBaldEagle::new, -1, 0);
        eagle.setTamed(true);
        eagle.func_152115_b(owner);
        EntityPotoo potoo = t.spawn(EntityPotoo::new, 0, 1);
        crow.limbSwingAmount = .4F;
        t.check(crow.attachShoulder(player) && eagle.perch(player), "birds did not board");
        double shoulder = crow.posY, glove = eagle.posY;
        localOrigin(player);
        crow.onLivingUpdate();
        t.check(crow.limbSwingAmount == 0 && crow.prevLimbSwingAmount == 0, "perched crow walks in place");
        eagle.onLivingUpdate();
        t.check(Math.abs(crow.posY - shoulder) < .001, "shoulder moved by " + (crow.posY - shoulder));
        t.check(Math.abs(eagle.posY - glove) < .001, "eagle moved by " + (eagle.posY - glove));
        eagle.releasePerch();
        t.check(potoo.interact(player) && potoo.onGlove(), "potoo did not board");
        t.check(Math.abs(potoo.posY - glove) < .001, "potoo missed the glove");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "a mosquito and phage cling a quarter of the way up to the player's eyes")
    public static void parasites(TestContext t) {
        EntityPlayerMP player = t.player("Host", 0, 0)
            .entity();
        EntityCrimsonMosquito mosquito = t.spawn(EntityCrimsonMosquito::new, 1, 0);
        EntityEnderiophage phage = t.spawn(EntityEnderiophage::new, 0, 0);
        t.check(phage.tryAttach(player), "phage did not attach");
        mosquito.mountEntity(player);
        localOrigin(player);
        phage.onLivingUpdate();
        mosquito.updateRidden();
        double height = player.boundingBox.minY + 1.62 / 4;
        t.check(Math.abs(phage.posY - height) < .001, "phage off by " + (phage.posY - height));
        t.check(Math.abs(mosquito.posY - height) < .001, "mosquito off by " + (mosquito.posY - height));
        t.sequence()
            .succeed();
    }

    @GameTest(description = "the squid reels in a player by their feet")
    public static void squid(TestContext t) {
        t.fill(-6, 0, -6, 6, 7, 6, Blocks.water);
        EntityPlayerMP player = t.player("Diver", 0, 3)
            .entity();
        player.setPosition(t.x(0), t.y(3), t.z(3));
        EntityGiantSquid squid = t.spawnAt(EntityGiantSquid::new, 0, 3, 0, false);
        squid.setAttackTarget(player);
        t.sequence()
            .waitUntil("the squid grabs the diver", squid::isGrabbing, 20)
            .then(() -> {
                localOrigin(player);
                squid.onLivingUpdate();
                t.check(squid.isGrabbing() && squid.getGrabbedEntity() == player, "lost its grip");
                double dy = player.boundingBox.minY + player.motionY - squid.posY;
                t.check(Math.abs(dy) < .001, "squid pull missed by " + dy);
            })
            .succeed();
    }

    @GameTest(description = "a crocodile carries the local player at jaw height")
    public static void crocodile(TestContext t) {
        EntityPlayerMP player = t.player("Prey", 0, 2)
            .entity();
        EntityCrocodile croc = t.spawn(EntityCrocodile::new, 0, 0);
        player.mountEntity(croc);
        localOrigin(player);
        croc.updateRiderPosition();
        t.check(Math.abs(player.boundingBox.minY - croc.posY - .1) < .001, "feet below jaws");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "a warped mosco raises the local player's feet with its proboscis")
    public static void mosco(TestContext t) {
        EntityPlayerMP player = t.player("Prey", 0, 2)
            .entity();
        EntityWarpedMosco mosco = t.spawn(EntityWarpedMosco::new, 0, 0);
        mosco.setAnimation(EntityWarpedMosco.ANIMATION_SUCK);
        mosco.setAnimationTick(20);
        t.check(mosco.grab(player), "grab failed");
        localOrigin(player);
        mosco.updateRiderPosition();
        t.check(player.ridingEntity == mosco, "released during the lift");
        t.check(Math.abs(player.boundingBox.minY - mosco.posY - 1.6) < .001, "wrong lift height");
        t.sequence()
            .succeed();
    }
}

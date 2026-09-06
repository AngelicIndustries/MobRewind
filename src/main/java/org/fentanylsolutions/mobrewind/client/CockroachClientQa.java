package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityCockroach;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Only invoked by the isolated opt-in Cockroach board; no server entity or gameplay mutations. */
public final class CockroachClientQa {

    private EntityCockroach first, second;
    private float oldRecords, oldMaster;
    private int passed, failed;

    public void tick(int tick) {
        Minecraft mc = Minecraft.getMinecraft();
        if (tick == 20) {
            check("maraca_handheld", ModItems.MARACA.isFull3D());
            oldRecords = mc.gameSettings.getSoundLevel(SoundCategory.RECORDS);
            oldMaster = mc.gameSettings.getSoundLevel(SoundCategory.MASTER);
            mc.gameSettings.setSoundLevel(SoundCategory.RECORDS, 1);
            mc.gameSettings.setSoundLevel(SoundCategory.MASTER, 1);
            first = new EntityCockroach(mc.theWorld);
            second = new EntityCockroach(mc.theWorld);
            for (EntityCockroach r : new EntityCockroach[] { first, second }) {
                r.setPosition(mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ);
                r.setMaracas(true);
                r.setDancing(true);
            }
            CockroachMusic.start(first);
            CockroachMusic.start(first);
            CockroachMusic.start(second);
        }
        if (tick == 40) {
            check("one_neighbor_loop", CockroachMusic.activeCount() == 1 && CockroachMusic.playingCount() == 1);
            first.setSilent(true);
        }
        if (tick == 50) {
            check("silent_cleanup", CockroachMusic.activeCount() == 0);
            CockroachMusic.start(second);
        }
        if (tick == 70) {
            check("neighbor_takes_over", CockroachMusic.activeCount() == 1 && CockroachMusic.playingCount() == 1);
            mc.gameSettings.setSoundLevel(SoundCategory.RECORDS, 0);
        }
        if (tick == 80) {
            check("records_mute_cleanup", CockroachMusic.activeCount() == 0);
            mc.gameSettings.setSoundLevel(SoundCategory.RECORDS, 1);
            CockroachMusic.start(second);
        }
        if (tick == 100) {
            check("unmute_restart", CockroachMusic.playingCount() == 1);
            second.setMaracas(false);
        }
        if (tick == 110) {
            check("maraca_removal_cleanup", CockroachMusic.activeCount() == 0);
            second.setMaracas(true);
            second.setDancing(true);
            CockroachMusic.start(second);
        }
        if (tick == 130) {
            check("restart_same_entity", CockroachMusic.playingCount() == 1);
            second.setDead();
        }
        if (tick == 140) {
            check("death_cleanup", CockroachMusic.activeCount() == 0);
            first.setDead();
            mc.gameSettings.setSoundLevel(SoundCategory.RECORDS, oldRecords);
            mc.gameSettings.setSoundLevel(SoundCategory.MASTER, oldMaster);
            MobRewind.LOG.info("[CockroachClientQA] SUMMARY passed={} failed={}", passed, failed);
        }
    }

    private void check(String name, boolean okay) {
        if (okay) passed++;
        else failed++;
        MobRewind.LOG.info(
            "[CockroachClientQA] {} {} active={} playing={}",
            okay ? "PASS" : "FAIL",
            name,
            CockroachMusic.activeCount(),
            CockroachMusic.playingCount());
    }
}

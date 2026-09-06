package org.fentanylsolutions.mobrewind.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.sound.SoundLoadEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.common.entity.EntityCockroach;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Idempotent local music with explicit world/reload/mute cleanup and no mutually-blocked pending entries. */
@SideOnly(Side.CLIENT)
public final class CockroachMusic {

    private static final Map<Integer, Loop> ACTIVE = new HashMap<>();
    private static final Map<net.minecraft.util.ChunkCoordinates, Record> RECORDS = new HashMap<>();
    private static int clientTicks;

    public static int activeCount() {
        return ACTIVE.size();
    }

    public static int playingCount() {
        int count = 0;
        for (Loop loop : ACTIVE.values()) if (Minecraft.getMinecraft()
            .getSoundHandler()
            .isSoundPlaying(loop)) count++;
        return count;
    }

    public static void record(int x, int y, int z, net.minecraft.client.audio.ISound sound) {
        net.minecraft.util.ChunkCoordinates pos = new net.minecraft.util.ChunkCoordinates(x, y, z);
        if (sound == null) {
            RECORDS.remove(pos);
            notifyRecord(pos, false);
        } else {
            RECORDS.put(pos, new Record(sound, Minecraft.getMinecraft().theWorld, clientTicks));
            notifyRecord(pos, true);
        }
    }

    private static void notifyRecord(net.minecraft.util.ChunkCoordinates pos, boolean playing) {
        net.minecraft.world.World world = Minecraft.getMinecraft().theWorld;
        if (world == null) return;
        for (Object o : world.getEntitiesWithinAABB(
            EntityCockroach.class,
            net.minecraft.util.AxisAlignedBB
                .getBoundingBox(pos.posX - 4, pos.posY - 4, pos.posZ - 4, pos.posX + 5, pos.posY + 5, pos.posZ + 5))) {
            EntityCockroach r = (EntityCockroach) o;
            if (r.getDistanceSq(pos.posX + .5, pos.posY + .5, pos.posZ + .5) < 3.46 * 3.46)
                r.setRecordPlayingNearby(pos.posX, pos.posY, pos.posZ, playing);
        }
    }

    private static final class Record {

        final net.minecraft.client.audio.ISound sound;
        final net.minecraft.world.World world;
        final int started;

        Record(net.minecraft.client.audio.ISound sound, net.minecraft.world.World world, int started) {
            this.sound = sound;
            this.world = world;
            this.started = started;
        }
    }

    public static void register() {
        CockroachMusic events = new CockroachMusic();
        FMLCommonHandler.instance()
            .bus()
            .register(events);
        MinecraftForge.EVENT_BUS.register(events);
    }

    public static void start(EntityCockroach roach) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!valid(roach) || mc.gameSettings.getSoundLevel(SoundCategory.RECORDS) <= 0
            || mc.gameSettings.getSoundLevel(SoundCategory.MASTER) <= 0) return;
        Loop existing = ACTIVE.get(roach.getEntityId());
        if (existing != null && existing.roach == roach && !existing.isDonePlaying()) return;
        for (Loop loop : ACTIVE.values())
            if (!loop.isDonePlaying() && valid(loop.roach) && roach.getDistanceSqToEntity(loop.roach) < 16) return;
        Loop loop = new Loop(roach);
        ACTIVE.put(roach.getEntityId(), loop);
        mc.getSoundHandler()
            .playSound(loop);
    }

    private static boolean valid(EntityCockroach r) {
        return r.worldObj == Minecraft.getMinecraft().theWorld && r.isEntityAlive()
            && r.hasMaracas()
            && r.isDancing()
            && !r.isSilent();
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        Iterator<Loop> it = ACTIVE.values()
            .iterator();
        while (it.hasNext()) {
            Loop loop = it.next();
            if (!valid(loop.roach) || loop.isDonePlaying()
                || mc.gameSettings.getSoundLevel(SoundCategory.RECORDS) <= 0
                || mc.gameSettings.getSoundLevel(SoundCategory.MASTER) <= 0
                || loop.age > 20 && !mc.getSoundHandler()
                    .isSoundPlaying(loop)) {
                loop.finish();
                mc.getSoundHandler()
                    .stopSound(loop);
                it.remove();
            }
        }
        if (++clientTicks % 20 == 0) {
            Iterator<Map.Entry<net.minecraft.util.ChunkCoordinates, Record>> records = RECORDS.entrySet()
                .iterator();
            while (records.hasNext()) {
                Map.Entry<net.minecraft.util.ChunkCoordinates, Record> entry = records.next();
                Record record = entry.getValue();
                net.minecraft.util.ChunkCoordinates pos = entry.getKey();
                boolean playing = record.world == mc.theWorld && mc.theWorld != null
                    && mc.theWorld.getBlock(pos.posX, pos.posY, pos.posZ) == net.minecraft.init.Blocks.jukebox
                    && (clientTicks - record.started < 20 || mc.getSoundHandler()
                        .isSoundPlaying(record.sound));
                notifyRecord(pos, playing);
                if (!playing) records.remove();
            }
        }
    }

    @SubscribeEvent
    public void reload(SoundLoadEvent event) {
        for (Loop loop : ACTIVE.values()) loop.finish();
        ACTIVE.clear();
        for (net.minecraft.util.ChunkCoordinates pos : RECORDS.keySet()) notifyRecord(pos, false);
        RECORDS.clear();
    }

    public static final class Loop extends MovingSound {

        final EntityCockroach roach;
        int age;

        Loop(EntityCockroach roach) {
            super(new ResourceLocation("mobrewind:la_cucaracha"));
            this.roach = roach;
            repeat = true;
            update();
        }

        void finish() {
            donePlaying = true;
            repeat = false;
        }

        @Override
        public void update() {
            age++;
            if (!valid(roach)) {
                finish();
                return;
            }
            for (Loop other : ACTIVE.values()) if (other != this && !other.isDonePlaying()
                && other.roach.getEntityId() < roach.getEntityId()
                && valid(other.roach)
                && roach.getDistanceSqToEntity(other.roach) < 16) {
                    finish();
                    return;
                }
            volume = 1;
            field_147663_c = 1;
            xPosF = (float) roach.posX;
            yPosF = (float) roach.posY;
            zPosF = (float) roach.posZ;
        }
    }
}

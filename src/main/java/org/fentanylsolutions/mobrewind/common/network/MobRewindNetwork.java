package org.fentanylsolutions.mobrewind.common.network;

import java.util.Queue;
import java.util.concurrent.ArrayBlockingQueue;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

public final class MobRewindNetwork {

    static final int PROTOCOL_VERSION = 1;
    private static final int MAX_QUEUED_SERVER_TASKS = 256;
    private static final int MAX_SERVER_TASKS_PER_TICK = 64;
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(MobRewind.MODID);
    private static final Queue<Runnable> SERVER_TASKS = new ArrayBlockingQueue<>(MAX_QUEUED_SERVER_TASKS);
    private static boolean initialized;

    public static void init() {
        if (initialized) throw new IllegalStateException("Mob Rewind network is already initialized");
        initialized = true;
        CHANNEL
            .registerMessage(PacketBoneSerpentStruggle.Handler.class, PacketBoneSerpentStruggle.class, 0, Side.SERVER);
        CHANNEL.registerMessage(PacketElephantCharge.Handler.class, PacketElephantCharge.class, 1, Side.SERVER);
        CHANNEL.registerMessage(PacketStraddleboardJump.Handler.class, PacketStraddleboardJump.class, 2, Side.SERVER);
        CHANNEL.registerMessage(PacketFalconry.Handler.class, PacketFalconry.class, 3, Side.SERVER);
        FMLCommonHandler.instance()
            .bus()
            .register(new MobRewindNetwork());
    }

    public static void requestBoneSerpentStruggle() {
        CHANNEL.sendToServer(new PacketBoneSerpentStruggle(PROTOCOL_VERSION));
    }

    public static void requestEagleLaunch() {
        CHANNEL.sendToServer(new PacketFalconry(-1, 0, 0, 0, false));
    }

    public static void requestEagleControl(int id, int epoch, float yaw, float pitch, boolean release) {
        CHANNEL.sendToServer(new PacketFalconry(id, epoch, yaw, pitch, release));
    }

    public static void requestElephantCharge() {
        CHANNEL.sendToServer(new PacketElephantCharge());
    }

    public static void requestStraddleboardJump(boolean pressed) {
        CHANNEL.sendToServer(new PacketStraddleboardJump(pressed));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        for (int index = 0; index < MAX_SERVER_TASKS_PER_TICK; ++index) {
            Runnable task = SERVER_TASKS.poll();
            if (task == null) return;
            task.run();
        }
    }

    public static void enqueueServerTask(Runnable task) {
        if (!SERVER_TASKS.offer(task)) MobRewind.debug("Dropped a mount-input packet: server queue is full");
    }

    private MobRewindNetwork() {}
}

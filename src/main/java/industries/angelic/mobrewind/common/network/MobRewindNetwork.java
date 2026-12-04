package industries.angelic.mobrewind.common.network;

import java.util.Queue;
import java.util.concurrent.ArrayBlockingQueue;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import industries.angelic.mobrewind.MobRewind;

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
        CHANNEL.registerMessage(PacketRainbow.Handler.class, PacketRainbow.class, 4, Side.CLIENT);
        CHANNEL.registerMessage(PacketLasso.Handler.class, PacketLasso.class, 5, Side.CLIENT);
        CHANNEL.registerMessage(PacketTendonWhip.Handler.class, PacketTendonWhip.class, 6, Side.SERVER);
        CHANNEL.registerMessage(PacketTransmutables.Handler.class, PacketTransmutables.class, 7, Side.CLIENT);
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

    /** An entity's rainbow jelly look, to everyone who sees it. */
    public static void sendRainbow(net.minecraft.entity.Entity entity, int type) {
        CHANNEL.sendToAllAround(
            new PacketRainbow(entity.getEntityId(), type),
            new cpw.mods.fml.common.network.NetworkRegistry.TargetPoint(
                entity.dimension,
                entity.posX,
                entity.posY,
                entity.posZ,
                160));
    }

    /** Who holds an entity on a vine lasso, to everyone who sees it. */
    public static void sendLasso(net.minecraft.entity.Entity entity, int ownerId) {
        CHANNEL.sendToAllAround(
            new PacketLasso(entity.getEntityId(), ownerId),
            new cpw.mods.fml.common.network.NetworkRegistry.TargetPoint(
                entity.dimension,
                entity.posX,
                entity.posY,
                entity.posZ,
                160));
    }

    public static void sendLassoTo(net.minecraft.entity.Entity entity, int ownerId,
        net.minecraft.entity.player.EntityPlayerMP player) {
        CHANNEL.sendTo(new PacketLasso(entity.getEntityId(), ownerId), player);
    }

    public static void sendRainbowTo(net.minecraft.entity.Entity entity, int type,
        net.minecraft.entity.player.EntityPlayerMP player) {
        CHANNEL.sendTo(new PacketRainbow(entity.getEntityId(), type), player);
    }

    public static void sendTransmutables(net.minecraft.entity.player.EntityPlayerMP player,
        net.minecraft.item.ItemStack a, net.minecraft.item.ItemStack b, net.minecraft.item.ItemStack c) {
        CHANNEL.sendTo(new PacketTransmutables(a, b, c), player);
    }

    public static void requestTendonWhip() {
        CHANNEL.sendToServer(new PacketTendonWhip());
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

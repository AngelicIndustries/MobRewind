package industries.angelic.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.mobrewind.common.entity.EntityBoneSerpent;
import industries.angelic.mobrewind.common.network.MobRewindNetwork;

public final class BoneSerpentStruggleInput {

    private static final BoneSerpentStruggleInput INSTANCE = new BoneSerpentStruggleInput();
    private boolean held;

    public static void register() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    /**
     * Grabbed, the player would see vanilla's "press sneak to dismount", which a serpent's jaws don't allow; it goes.
     */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        boolean now = minecraft.thePlayer != null && minecraft.thePlayer.ridingEntity instanceof EntityBoneSerpent;
        if (now && !held && minecraft.ingameGUI != null) minecraft.ingameGUI.func_110326_a("", false);
        held = now;
    }

    @SubscribeEvent
    public void onMouseInput(MouseEvent event) {
        if (event.button != 0 || !event.buttonstate) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        if (!minecraft.inGameHasFocus || minecraft.currentScreen != null
            || minecraft.thePlayer == null
            || !(minecraft.thePlayer.ridingEntity instanceof EntityBoneSerpent)) return;

        MobRewindNetwork.requestBoneSerpentStruggle();
        // A click used to struggle should not also mine a block or attack an entity through the serpent's head.
        event.setCanceled(true);
    }

    private BoneSerpentStruggleInput() {}
}

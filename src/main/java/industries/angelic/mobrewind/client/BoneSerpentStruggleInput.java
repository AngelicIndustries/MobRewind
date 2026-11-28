package industries.angelic.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.mobrewind.common.entity.EntityBoneSerpent;
import industries.angelic.mobrewind.common.network.MobRewindNetwork;

public final class BoneSerpentStruggleInput {

    private static final BoneSerpentStruggleInput INSTANCE = new BoneSerpentStruggleInput();

    public static void register() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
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

package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.inventory.GuiDispenser;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerDispenser;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Real C02 interaction, native window packets and shift-clicks, not a locally simulated container. */
public final class KangarooWindowClientQa {

    private boolean connecting;
    private EntityKangaroo roo;
    private int tick, waited, passed, failed;

    public static void register() {
        if (MobRewind.isDebugMode() && "1".equals(System.getenv("MOBREWIND_KANGAROO_WINDOW_QA")))
            FMLCommonHandler.instance()
                .bus()
                .register(new KangarooWindowClientQa());
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!connecting && mc.currentScreen instanceof GuiMainMenu) {
            connecting = true;
            cpw.mods.fml.client.FMLClientHandler.instance()
                .connectToServerAtStartup("127.0.0.1", 4204);
        }
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (!"MobKangarooQa".equals(mc.thePlayer.getCommandSenderName())) {
            mc.shutdown();
            return;
        }
        if (roo == null) {
            for (Object o : mc.theWorld.loadedEntityList)
                if (o instanceof EntityKangaroo && ((EntityKangaroo) o).getCustomNameTag()
                    .equals("KangarooTraceWindow")) roo = (EntityKangaroo) o;
            if (++waited > 1600) {
                check("setup_timeout", false);
                done(mc);
            }
            return;
        }
        tick++;
        mc.thePlayer.rotationYaw = 0;
        mc.thePlayer.rotationPitch = 12;
        if (tick == 30) {
            check(
                "tracked_equipment",
                roo.getHeldItem() != null && roo.getHeldItem()
                    .getItem() == Items.diamond_sword && roo.getEquipmentInSlot(4) != null);
            check(
                "tracked_baby",
                roo.riddenByEntity instanceof EntityKangaroo && ((EntityKangaroo) roo.riddenByEntity).isChild());
            shot(mc, "baby");
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), true);
        }
        if (tick == 35) mc.playerController.interactWithEntitySendPacket(mc.thePlayer, roo);
        if (tick == 40) KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), false);
        if (tick == 55) {
            check(
                "native_window_packet",
                mc.currentScreen instanceof GuiDispenser && mc.thePlayer.openContainer instanceof ContainerDispenser);
            check("baby_ejected_packet", roo.riddenByEntity == null);
            if (!(mc.thePlayer.openContainer instanceof ContainerDispenser)) {
                done(mc);
                return;
            }
            check(
                "pouch_title",
                mc.currentScreen instanceof GuiDispenser
                    && "Kangaroo Pouch".equals(((GuiDispenser) mc.currentScreen).tileDispenser.getInventoryName()));
            check(
                "nine_slots_contents",
                mc.thePlayer.openContainer.inventorySlots.size() == 45
                    && ((Slot) mc.thePlayer.openContainer.inventorySlots.get(3)).getStack().stackSize == 4);
            shot(mc, "open");
            mc.playerController.windowClick(mc.thePlayer.openContainer.windowId, 0, 0, 1, mc.thePlayer);
        }
        if (tick == 80) {
            check(
                "removed_weapon_packet",
                roo.getHeldItem() == null
                    && ((Slot) mc.thePlayer.openContainer.inventorySlots.get(0)).getStack() == null);
            int index = -1;
            for (int i = 9; i < 45; i++) {
                ItemStack s = ((Slot) mc.thePlayer.openContainer.inventorySlots.get(i)).getStack();
                if (s != null && s.getItem() == Items.diamond_sword) index = i;
            }
            check("transferred_to_player", index >= 9);
            if (index >= 0)
                mc.playerController.windowClick(mc.thePlayer.openContainer.windowId, index, 0, 1, mc.thePlayer);
        }
        if (tick == 105) {
            check(
                "restored_weapon_packet",
                roo.getHeldItem() != null && roo.getHeldItem()
                    .getItem() == Items.diamond_sword);
            mc.thePlayer.closeScreen();
        }
        if (tick == 130) {
            check("closed_pouch_watcher", roo.getPouchTick() == 0);
            shot(mc, "closed");
        }
        if (tick >= 180) done(mc);
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[KangarooWindowClientQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void shot(Minecraft mc, String stage) {
        MobRewind.LOG.info(
            "[KangarooWindowClientQA] screenshot {}",
            net.minecraft.util.ScreenShotHelper
                .saveScreenshot(
                    mc.mcDataDir,
                    "mobrewind-kangaroo-window-" + stage + ".png",
                    mc.displayWidth,
                    mc.displayHeight,
                    mc.getFramebuffer())
                .getUnformattedText());
    }

    private void done(Minecraft mc) {
        KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), false);
        MobRewind.LOG.info("[KangarooWindowClientQA] SUMMARY passed={} failed={}", passed, failed);
        mc.shutdown();
    }
}

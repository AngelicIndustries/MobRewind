package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityStraddleboard;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Dedicated test account; console provisions /mobrewind_straddlerqa rider after login. */
public final class StraddleboardClientQa {

    private boolean connecting, interacted;
    private int wait, tick, passed, failed;
    private double startZ, surface, highest;
    private float priorYaw, maxYaw;
    private EntityStraddleboard board;

    public static void register() {
        if (MobRewind.isDebugMode() && "1".equals(System.getenv("MOBREWIND_BOARD_QA"))) FMLCommonHandler.instance()
            .bus()
            .register(new StraddleboardClientQa());
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!connecting && mc.currentScreen instanceof GuiMainMenu) {
            connecting = true;
            cpw.mods.fml.client.FMLClientHandler.instance()
                .connectToServerAtStartup("127.0.0.1", 4204);
        }
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (!"MobBoardQa".equals(mc.thePlayer.getCommandSenderName())) {
            mc.shutdown();
            return;
        }
        if (board == null) {
            for (Object o : mc.theWorld.loadedEntityList)
                if (o instanceof EntityStraddleboard && ((Entity) o).getDistanceSqToEntity(mc.thePlayer) < 36)
                    board = (EntityStraddleboard) o;
            if (++wait > 2400) {
                check("fixture_timeout", false);
                done(mc);
            }
            return;
        }
        mc.thePlayer.rotationYaw = tick >= 90 && tick < 120 ? 45 : 0;
        if (!interacted) {
            interacted = true;
            mc.playerController.interactWithEntitySendPacket(mc.thePlayer, board);
        }
        if (tick == 0 && mc.thePlayer.ridingEntity != board) {
            if (++wait > 2400) {
                check("mount_timeout", false);
                done(mc);
            }
            return;
        }
        tick++;
        maxYaw = Math
            .max(maxYaw, Math.abs(net.minecraft.util.MathHelper.wrapAngleTo180_float(board.rotationYaw - priorYaw)));
        priorYaw = board.rotationYaw;
        if (tick == 1) {
            check("network_mount", mc.thePlayer.ridingEntity == board && board.riddenByEntity == mc.thePlayer);
            check("dye_watcher", board.getColor() == 0xB02E26);
            check(
                "enchantment_watcher",
                org.fentanylsolutions.mobrewind.common.enchantment.StraddleEnchantments.level(
                    org.fentanylsolutions.mobrewind.common.enchantment.StraddleEnchantments.JUMP,
                    board.getItemStack()) == 3);
            mc.gameSettings.thirdPersonView = 1;
            startZ = board.posZ;
            surface = board.posY;
            highest = surface;
        }
        if (tick == 10) set(mc.gameSettings.keyBindForward, true);
        if (tick == 25) set(mc.gameSettings.keyBindForward, false);
        if (tick == 40) {
            check("forward_packet_moves_board", board.posZ - startZ > 5);
            check("standing_client_feet", Math.abs(mc.thePlayer.boundingBox.minY - board.posY - .5) < .15);
            set(mc.gameSettings.keyBindJump, true);
        }
        if (tick == 45) set(mc.gameSettings.keyBindJump, false);
        if (tick >= 45 && tick <= 90) highest = Math.max(highest, board.posY);
        if (tick == 65) {
            check("server_jump_packet", highest > surface + 4);
            screenshot(mc, "jump");
        }
        if (tick == 150) {
            check("landed_back_on_lava", Math.abs(board.posY - surface) < .5);
            check("rider_survives", mc.thePlayer.getHealth() > 0 && mc.thePlayer.ridingEntity == board);
            check("bounded_network_yaw", maxYaw > 0 && maxYaw <= 6.01);
            screenshot(mc, "landed");
            set(mc.gameSettings.keyBindSneak, true);
        }
        if (tick == 155) set(mc.gameSettings.keyBindSneak, false);
        if (tick == 160) {
            check("sneak_dismount_packet", mc.thePlayer.ridingEntity == null);
            done(mc);
        }
        if (tick % 10 == 0) MobRewind.LOG.info(
            "[BoardClientQA] TRACE tick={} pos={},{},{} riderFeet={} pitch={} yaw={} maxYaw={}",
            tick,
            board.posX,
            board.posY,
            board.posZ,
            mc.thePlayer.boundingBox.minY,
            board.rotationPitch,
            board.rotationYaw,
            maxYaw);
        if (tick >= 10 && tick <= 30) MobRewind.LOG.info(
            "[BoardClientQA] INPUT tick={} key={} raw={} entity={} strafe={} gui={}",
            tick,
            mc.gameSettings.keyBindForward.getIsKeyPressed(),
            mc.thePlayer.movementInput.moveForward,
            mc.thePlayer.moveForward,
            mc.thePlayer.moveStrafing,
            mc.currentScreen);
    }

    private static void set(KeyBinding key, boolean down) {
        KeyBinding.setKeyBindState(key.getKeyCode(), down);
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[BoardClientQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void screenshot(Minecraft mc, String phase) {
        MobRewind.LOG.info(
            "[BoardClientQA] screenshot {}",
            net.minecraft.util.ScreenShotHelper
                .saveScreenshot(
                    mc.mcDataDir,
                    "mobrewind-board-qa-" + phase + ".png",
                    mc.displayWidth,
                    mc.displayHeight,
                    mc.getFramebuffer())
                .getUnformattedText());
    }

    private void done(Minecraft mc) {
        set(mc.gameSettings.keyBindForward, false);
        set(mc.gameSettings.keyBindJump, false);
        set(mc.gameSettings.keyBindSneak, false);
        MobRewind.LOG.info("[BoardClientQA] SUMMARY passed={} failed={}", passed, failed);
        mc.shutdown();
    }
}

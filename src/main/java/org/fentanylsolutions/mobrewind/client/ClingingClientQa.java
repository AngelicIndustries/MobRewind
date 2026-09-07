package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.settings.KeyBinding;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.effect.PotionClinging;
import org.fentanylsolutions.mobrewind.config.MobConfig;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Dedicated MobClingQa account; console provisions /mobrewind_dropbearqa client after login. */
public final class ClingingClientQa {

    private boolean connecting, started, sawAttached, originalFlip;
    private int wait, tick, passed, failed, glErrors;
    private double startZ, initialFeet;
    private static int poses, restoreFailures;

    public static void register() {
        if (MobRewind.isDebugMode() && "1".equals(System.getenv("MOBREWIND_CLINGING_QA"))) FMLCommonHandler.instance()
            .bus()
            .register(new ClingingClientQa());
    }

    public static void recordPose(boolean restored) {
        if (MobRewind.isDebugMode()) {
            poses++;
            if (!restored) restoreFailures++;
        }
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
        if (mc.thePlayer == null || mc.theWorld == null) {
            if (started) {
                check("connection_survived", false);
                done(mc);
            }
            return;
        }
        if (!"MobClingQa".equals(mc.thePlayer.getCommandSenderName())) {
            mc.shutdown();
            return;
        }
        if (!started) {
            if (!mc.thePlayer.isPotionActive(ModEffects.CLINGING)) {
                if (++wait > 2400) {
                    check("fixture_timeout", false);
                    done(mc);
                }
                return;
            }
            started = true;
            originalFlip = MobConfig.clingingFlipEffect;
            MobConfig.clingingFlipEffect = false;
            startZ = mc.thePlayer.posZ;
            initialFeet = mc.thePlayer.boundingBox.minY;
            mc.setIngameFocus();
            mc.gameSettings.thirdPersonView = 0;
            MobRewind.LOG.info(
                "[ClingingClientQA] START feet={} eye={} yOffset={}",
                initialFeet,
                mc.thePlayer.getEyeHeight(),
                mc.thePlayer.yOffset);
        }
        tick++;
        mc.thePlayer.rotationYaw = 0;
        mc.thePlayer.rotationPitch = 0;
        sawAttached |= PotionClinging.playerAttached(mc.thePlayer);
        int error;
        while ((error = GL11.glGetError()) != GL11.GL_NO_ERROR) {
            glErrors++;
            MobRewind.LOG.error("[ClingingClientQA] GL_ERROR {}", error);
        }
        if (tick == 30) {
            check(
                "survival_client",
                !mc.playerController.isInCreativeMode() && !mc.thePlayer.capabilities.allowFlying
                    && !mc.thePlayer.capabilities.disableDamage);
            check("network_effect", mc.thePlayer.isPotionActive(ModEffects.CLINGING));
            check("rose_to_ceiling", mc.thePlayer.boundingBox.minY > initialFeet + .8 && !mc.thePlayer.onGround);
            check("actual_contact", mc.thePlayer.isCollidedVertically && PotionClinging.playerAttached(mc.thePlayer));
            check(
                "client_eye_ray",
                Math.abs(mc.thePlayer.getPosition(1).yCoord - mc.thePlayer.boundingBox.minY - .18) < .05);
            screenshot(mc, "first-person");
            set(mc.gameSettings.keyBindForward, true);
        }
        if (tick == 60) {
            mc.gameSettings.thirdPersonView = 1;
        }
        if (tick == 75) {
            check("ceiling_walk_input", mc.thePlayer.posZ - startZ > 2 && PotionClinging.playerAttached(mc.thePlayer));
            screenshot(mc, "inverted-player");
            set(mc.gameSettings.keyBindForward, false);
        }
        if (tick == 85) {
            mc.gameSettings.thirdPersonView = 0;
            MobConfig.clingingFlipEffect = true;
        }
        if (tick == 100) {
            screenshot(mc, "optional-camera-flip");
            check("player_pose_wrapper", poses > 0 && restoreFailures == 0);
        }
        if (tick == 110) MobConfig.clingingFlipEffect = false;
        if (tick == 130) set(mc.gameSettings.keyBindSneak, true);
        if (tick == 170) {
            check("sneak_releases", mc.thePlayer.onGround && !PotionClinging.playerAttached(mc.thePlayer));
            set(mc.gameSettings.keyBindSneak, false);
        }
        if (tick == 190) {
            check(
                "normal_eye_after_release",
                Math.abs(mc.thePlayer.getPosition(1).yCoord - mc.thePlayer.boundingBox.minY - 1.62) < .05);
            mc.gameSettings.thirdPersonView = 1;
        }
        if (tick == 195) screenshot(mc, "released-player");
        if (tick == 205) mc.displayGuiScreen(new net.minecraft.client.gui.inventory.GuiInventory(mc.thePlayer));
        if (tick == 210) screenshot(mc, "potion-inventory");
        if (tick == 215) mc.setIngameFocus();
        if (tick == 265) {
            check("effect_expires", !mc.thePlayer.isPotionActive(ModEffects.CLINGING));
            check(
                "normal_eye_after_expiry",
                Math.abs(mc.thePlayer.getPosition(1).yCoord - mc.thePlayer.boundingBox.minY - 1.62) < .05);
            check("connection_and_health", mc.thePlayer.getHealth() > 0 && sawAttached);
            check("render_gl_state", glErrors == 0 && restoreFailures == 0);
            done(mc);
        }
        if (tick % 10 == 0) MobRewind.LOG.info(
            "[ClingingClientQA] TRACE tick={} pos={},{},{} feet={} eye={} ray={} attached={} ground={} vertical={} velY={} poses={} restoreFailures={}",
            tick,
            mc.thePlayer.posX,
            mc.thePlayer.posY,
            mc.thePlayer.posZ,
            mc.thePlayer.boundingBox.minY,
            mc.thePlayer.getEyeHeight(),
            mc.thePlayer.getPosition(1).yCoord,
            PotionClinging.playerAttached(mc.thePlayer),
            mc.thePlayer.onGround,
            mc.thePlayer.isCollidedVertically,
            mc.thePlayer.motionY,
            poses,
            restoreFailures);
    }

    private static void set(KeyBinding key, boolean down) {
        KeyBinding.setKeyBindState(key.getKeyCode(), down);
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[ClingingClientQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void screenshot(Minecraft mc, String name) {
        MobRewind.LOG.info(
            "[ClingingClientQA] screenshot {}",
            net.minecraft.util.ScreenShotHelper
                .saveScreenshot(
                    mc.mcDataDir,
                    "mobrewind-clinging-qa-" + name + ".png",
                    mc.displayWidth,
                    mc.displayHeight,
                    mc.getFramebuffer())
                .getUnformattedText());
    }

    private void done(Minecraft mc) {
        set(mc.gameSettings.keyBindForward, false);
        set(mc.gameSettings.keyBindSneak, false);
        if (started) MobConfig.clingingFlipEffect = originalFlip;
        MobRewind.LOG.info(
            "[ClingingClientQA] SUMMARY passed={} failed={} poses={} glErrors={}",
            passed,
            failed,
            poses,
            glErrors);
        started = false;
        mc.shutdown();
    }
}

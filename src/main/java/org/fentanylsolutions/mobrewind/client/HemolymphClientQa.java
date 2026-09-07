package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import net.minecraft.util.ScreenShotHelper;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.item.ItemHemolymphBlaster;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Opt-in real packet/input/render regression. Only operates the dedicated MobHemolymphQa account. */
public final class HemolymphClientQa {

    private static final boolean ENABLED = MobRewind.isDebugMode()
        && "1".equals(System.getenv("MOBREWIND_HEMOLYMPH_QA"));
    private static final java.nio.FloatBuffer POSE_BUFFER = org.lwjgl.BufferUtils.createFloatBuffer(16);
    private static float[] earlyPose, latePose;

    private boolean connecting, joined;
    private int ticks, passed, failed, setupWait, creativeReadyTicks;
    private final java.util.Set<Integer> creativeProjectiles = new java.util.HashSet<>();

    public static void register() {
        if (ENABLED) FMLCommonHandler.instance()
            .bus()
            .register(new HemolymphClientQa());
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
        if (!"MobHemolymphQa".equals(mc.thePlayer.getCommandSenderName())) {
            MobRewind.LOG.error("[HemolymphClientQA] Wrong account; refusing fixture");
            mc.shutdown();
            return;
        }
        if (!joined) {
            joined = true;
            mc.gameSettings.viewBobbing = false;
            mc.thePlayer.sendChatMessage("/gamemode 0");
            mc.thePlayer.sendChatMessage("/effect MobHemolymphQa 11 600 4");
            mc.thePlayer.sendChatMessage("/clear MobHemolymphQa");
            mc.thePlayer.sendChatMessage("/give MobHemolymphQa mobrewind:hemolymph_blaster 1");
        }
        // The server's auth mod only allows op by name after this account joins.
        // Wait for provisioning rather than trying to fire an absent stack.
        if (ticks == 39 && mc.thePlayer.getHeldItem() == null) {
            if (++setupWait > 1200) {
                check("setup_timeout", false);
                mc.shutdown();
            }
            return;
        }
        // NEI's delayed login/game-mode synchronization can override the initial command.
        // Assert a survival fixture immediately before each ammo-sensitive phase.
        if ((ticks == 39 || ticks == 139) && mc.thePlayer.capabilities.isCreativeMode) {
            if (setupWait++ % 20 == 0) mc.thePlayer.sendChatMessage("/gamemode 0");
            if (setupWait > 1200) {
                check("survival_setup_timeout", false);
                mc.shutdown();
            }
            return;
        }
        if (ticks == 239 && (!mc.thePlayer.capabilities.isCreativeMode || mc.thePlayer.getHeldItem() == null)) {
            if (setupWait++ % 20 == 0) mc.thePlayer.sendChatMessage(
                mc.thePlayer.capabilities.isCreativeMode ? "/give MobHemolymphQa mobrewind:hemolymph_blaster 1 149"
                    : "/gamemode 1");
            if (setupWait > 1200) {
                check("creative_setup_timeout", false);
                mc.shutdown();
            }
            return;
        }
        // Let the ordinary equip transition settle after asynchronous inventory/teleport updates;
        // its translation must not be confused with a bow-charge animation in the matrix comparison.
        if (ticks == 239 && ++creativeReadyTicks < 20) return;
        ticks++;
        if (ticks == 40) start(mc);
        if (ticks == 45) {
            ItemStack before = mc.thePlayer.getHeldItem();
            if (before == null) {
                check("setup", false);
                mc.shutdown();
                return;
            }
            ItemStack update = before.copy();
            update.setItemDamage(before.getItemDamage() + 1);
            int count = mc.thePlayer.getItemInUseCount();
            mc.getNetHandler()
                .handleSetSlot(new S2FPacketSetSlot(0, 36 + mc.thePlayer.inventory.currentItem, update));
            check(
                "packet_preserves_active_stack",
                before == mc.thePlayer.getHeldItem() && before == mc.thePlayer.getItemInUse());
            check(
                "packet_applies_damage_without_resetting_use_timer",
                before.getItemDamage() == update.getItemDamage() && count == mc.thePlayer.getItemInUseCount());
        }
        if (ticks == 50) shot(mc, "holding");
        if (ticks == 55 || ticks == 83 || ticks == 93 || ticks == 103 || ticks == 155 || ticks == 205) hold(mc, false);
        if (ticks == 58 || ticks == 86 || ticks == 96 || ticks == 106 || ticks == 158 || ticks == 208)
            check("released_" + ticks, !mc.thePlayer.isUsingItem());
        if (ticks == 80 || ticks == 90 || ticks == 100) start(mc);
        if (ticks == 115) {
            mc.thePlayer.sendChatMessage("/clear MobHemolymphQa");
            mc.thePlayer.sendChatMessage("/give MobHemolymphQa mobrewind:hemolymph_blaster 1 145");
            mc.thePlayer.sendChatMessage("/give MobHemolymphQa mobrewind:hemolymph_sac 1");
        }
        if (ticks == 140) start(mc);
        if (ticks == 152) {
            check("exhaustion_stops_use", !mc.thePlayer.isUsingItem());
            check("reload_cooldown", ItemHemolymphBlaster.isReloading(mc.thePlayer));
            check("one_sac_consumed", !mc.thePlayer.inventory.hasItem(ModItems.HEMOLYMPH_SAC));
            check(
                "reloaded_full",
                mc.thePlayer.getHeldItem()
                    .getItemDamage() == 0);
        }
        if (ticks == 175) start(mc);
        if (ticks == 210) {
            // A changed item/name must remain a real replacement, never revive an old use session.
            ItemStack old = mc.thePlayer.getHeldItem(), renamed = old.copy();
            renamed.setStackDisplayName("Different sprayer");
            check("real_replacement_not_merged", BloodSprayerStackSync.reconcile(old, renamed) == renamed);
            check("removed_item_not_merged", BloodSprayerStackSync.reconcile(old, null) == null);
            mc.thePlayer.sendChatMessage("/gamemode 1");
            mc.thePlayer.sendChatMessage("/clear MobHemolymphQa");
            mc.thePlayer.sendChatMessage("/give MobHemolymphQa mobrewind:hemolymph_blaster 1 149");
            mc.thePlayer.sendChatMessage("/tp MobHemolymphQa -149 40 -729");
        }
        if (ticks == 220) {
            mc.thePlayer.capabilities.isFlying = true;
            mc.thePlayer.sendPlayerAbilities();
        }
        if (ticks == 240) {
            check(
                "creative_empty_no_ammo_setup",
                mc.thePlayer.getHeldItem()
                    .getItemDamage() == 149 && !mc.thePlayer.inventory.hasItem(ModItems.HEMOLYMPH_SAC));
            mc.thePlayer.getEntityData()
                .setLong(
                    "MobRewindHemolymphReloadUntil",
                    mc.theWorld.getTotalWorldTime() + ItemHemolymphBlaster.RELOAD_TICKS);
            start(mc);
        }
        if (ticks == 243) check(
            "creative_empty_fires_immediately",
            mc.thePlayer.isUsingItem() && mc.thePlayer.getHeldItem()
                .getItemDamage() == 0);
        if (ticks == 250) shot(mc, "creative-early");
        if (ticks == 450) shot(mc, "creative-late");
        if (ticks >= 240 && ticks <= 470) {
            for (Object object : mc.theWorld.loadedEntityList) {
                if (object instanceof org.fentanylsolutions.mobrewind.common.entity.EntityHemolymph) {
                    net.minecraft.entity.Entity entity = (net.minecraft.entity.Entity) object;
                    if (entity.posY > 12 && entity.getDistanceSqToEntity(mc.thePlayer) < 1024)
                        creativeProjectiles.add(entity.getEntityId());
                }
            }
        }
        if (ticks == 465) {
            check(
                "creative_sustained_no_ammo",
                mc.thePlayer.isUsingItem() && mc.thePlayer.getItemInUseDuration() > 200
                    && mc.thePlayer.getHeldItem()
                        .getItemDamage() == 0
                    && !mc.thePlayer.inventory.hasItem(ModItems.HEMOLYMPH_SAC));
            check("no_first_person_charge_transform", samePose());
            MobRewind.LOG.info(
                "[HemolymphClientQA] Creative server-spawned projectiles received={}",
                creativeProjectiles.size());
            check("creative_server_projectiles_received", creativeProjectiles.size() >= 90);
            check(
                "third_person_aiming_preserved",
                mc.thePlayer.getHeldItem()
                    .getItemUseAction() == net.minecraft.item.EnumAction.bow);
        }
        if (ticks == 470) hold(mc, false);
        if (ticks == 473) check("creative_release", !mc.thePlayer.isUsingItem());
        if (ticks == 480) {
            mc.displayGuiScreen(new Board());
        }
        if (ticks == 515) shot(mc, "models");
        if (ticks == 525) {
            MobRewind.LOG.info("[HemolymphClientQA] COMPLETE passed={} failed={}", passed, failed);
            mc.shutdown();
        }
    }

    /** Sample the actual first-person modelview, not a mock of the renderer's action selection. */
    public static void captureFirstPersonPose() {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!mc.thePlayer.capabilities.isCreativeMode || !mc.thePlayer.isUsingItem()) return;
        int duration = mc.thePlayer.getItemInUseDuration();
        boolean early = earlyPose == null && duration >= 5 && duration <= 10;
        boolean late = latePose == null && duration >= 100;
        if (!early && !late) return;
        POSE_BUFFER.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, POSE_BUFFER);
        float[] matrix = new float[16];
        POSE_BUFFER.get(matrix);
        if (early) earlyPose = matrix;
        if (late) latePose = matrix;
    }

    private static boolean samePose() {
        if (earlyPose == null || latePose == null) return false;
        float delta = 0;
        for (int i = 0; i < 16; i++) delta = Math.max(delta, Math.abs(earlyPose[i] - latePose[i]));
        MobRewind.LOG.info("[HemolymphClientQA] first-person early/late matrix maxDelta={}", delta);
        return delta < .0001F;
    }

    private void check(String name, boolean success) {
        if (success) passed++;
        else failed++;
        MobRewind.LOG.info("[HemolymphClientQA] {} {}", success ? "PASS" : "FAIL", name);
    }

    private static void start(Minecraft mc) {
        hold(mc, true);
        mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, mc.thePlayer.getHeldItem());
    }

    private static void hold(Minecraft mc, boolean held) {
        KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(), held);
    }

    private static void shot(Minecraft mc, String name) {
        MobRewind.LOG.info(
            "[HemolymphClientQA] screenshot {}",
            ScreenShotHelper
                .saveScreenshot(
                    mc.mcDataDir,
                    "mobrewind-hemolymph-" + name + ".png",
                    mc.displayWidth,
                    mc.displayHeight,
                    mc.getFramebuffer())
                .getUnformattedText());
    }

    private final class Board extends GuiScreen {

        private final RenderItem renderer = new RenderItem();
        private boolean checked;

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            drawRect(0, 0, width, height, 0xFF30363D);
            drawCenteredString(
                fontRendererObj,
                "Hemolymph Blaster: full / empty (actual GUI item renderer)",
                width / 2,
                20,
                0xFFFFFF);
            while (GL11.glGetError() != GL11.GL_NO_ERROR) {}
            for (int i = 0; i < 2; i++) {
                GL11.glPushMatrix();
                GL11.glTranslatef(width * (i == 0 ? .25F : .65F), height * .35F, 0);
                GL11.glScalef(5, 5, 5);
                renderer.renderItemAndEffectIntoGUI(
                    fontRendererObj,
                    mc.getTextureManager(),
                    new ItemStack(ModItems.HEMOLYMPH_BLASTER, 1, i == 0 ? 0 : 149),
                    0,
                    0);
                GL11.glPopMatrix();
            }
            int error = GL11.glGetError();
            if (!checked || error != GL11.GL_NO_ERROR) {
                check("gui_models_gl", error == GL11.GL_NO_ERROR);
                checked = true;
            }
        }
    }
}

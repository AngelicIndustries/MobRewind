package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.particle.VoidWormParticles;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.entity.EntityVoidPortal;
import org.fentanylsolutions.mobrewind.common.entity.EntityVoidWorm;
import org.fentanylsolutions.mobrewind.common.entity.EntityVoidWormPart;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public final class VoidWormClientQa {

    private boolean connecting, using, done;
    private int phase = -1, age, wait, passed, failed, renderSamples, glErrors;
    private String capture;

    public static void register() {
        if (!MobRewind.isDebugMode() || !"1".equals(System.getenv("MOBREWIND_WORM_CLIENT_QA"))) return;
        VoidWormClientQa qa = new VoidWormClientQa();
        FMLCommonHandler.instance()
            .bus()
            .register(qa);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(qa);
    }

    @SubscribeEvent
    public void chat(net.minecraftforge.client.event.ClientChatReceivedEvent e) {
        String[] stages = { "READY", "CARVE", "OUT", "BACK", "DONE" };
        for (int i = 0; i < stages.length; i++)
            if (("[WormNetworkQA] " + stages[i]).equals(e.message.getUnformattedText())) {
                phase = i;
                age = 0;
                MobRewind.LOG.info("[WormNetworkClientQA] STAGE {}", stages[i]);
                if (i >= 2) KeyBinding
                    .setKeyBindState(Minecraft.getMinecraft().gameSettings.keyBindUseItem.getKeyCode(), false);
            }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (done || e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!connecting && mc.currentScreen instanceof GuiMainMenu) {
            connecting = true;
            mc.gameSettings.setSoundLevel(SoundCategory.MASTER, 1);
            mc.gameSettings.setSoundLevel(SoundCategory.RECORDS, 1);
            cpw.mods.fml.client.FMLClientHandler.instance()
                .connectToServerAtStartup("127.0.0.1", 4204);
        }
        if (phase < 0) {
            if (connecting && ++wait > 3600) {
                check("ready_timeout", false);
                finish(mc);
            }
            return;
        }
        age++;
        if (mc.thePlayer == null || mc.theWorld == null) {
            if (age > 100) {
                check("world_timeout", false);
                finish(mc);
            }
            return;
        }
        if (!"MobWormQa".equals(mc.thePlayer.getCommandSenderName())) {
            finish(mc);
            return;
        }
        if (phase == 0 && age == 70) {
            int parts = 0, portals = 0;
            EntityVoidWorm head = null;
            for (Object o : mc.theWorld.loadedEntityList) {
                if (o instanceof EntityVoidWorm) head = (EntityVoidWorm) o;
                if (o instanceof EntityVoidWormPart) parts++;
                if (o instanceof EntityVoidPortal) portals++;
            }
            check("tracked_head_and_six_parts", head != null && head.getSegmentCount() == 6 && parts == 6);
            check("tracked_portals", portals >= 3);
            check("one_boss_music_stream", VoidWormMusic.playingCount() == 1);
            String[] sounds = { "entity.void_worm.ambient", "entity.void_worm.hurt", "entity.void_portal.open",
                "entity.void_portal.close", "music_wormboss", "carver.hit" };
            int[] counts = { 3, 2, 1, 1, 1, 4 };
            for (int i = 0; i < sounds.length; i++) {
                net.minecraft.client.audio.SoundEventAccessorComposite pool = mc.getSoundHandler()
                    .getSound(new ResourceLocation("mobrewind:" + sounds[i]));
                check("sound_pool_" + sounds[i], pool != null && pool.func_148721_a() == counts[i]);
            }
            capture = "head-portals-items";
        }
        if (phase == 1) {
            if (age >= 15 && !using
                && mc.thePlayer.getHeldItem() != null
                && mc.thePlayer.getHeldItem()
                    .getItem() == ModItems.DIMENSIONAL_CARVER) {
                using = true;
                mc.thePlayer.rotationYaw = 0;
                mc.thePlayer.rotationPitch = 0;
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(), true);
                mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, mc.thePlayer.getHeldItem());
            }
            if (age == 110) {
                check("real_client_use_count", mc.thePlayer.isUsingItem() && mc.thePlayer.getItemInUseCount() < 150);
                check("source_particles_drawn", VoidWormParticles.debugDraws() > 0);
                capture = "carving";
            }
            if (age == 225) KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(), false);
        }
        if (phase == 2 && age == 50) {
            check("respawn_packet_end_world", mc.thePlayer.dimension == 1 && mc.theWorld.provider.dimensionId == 1);
            check("music_stopped_on_dimension_exit", !VoidWormMusic.active());
            check(
                "inventory_survived_dimension",
                mc.thePlayer.getHeldItem() != null && mc.thePlayer.getHeldItem()
                    .getItemDamage() == 1);
            capture = "end-arrival";
        }
        if (phase == 3 && age == 50) {
            check(
                "respawn_packet_overworld_return",
                mc.thePlayer.dimension == 0 && mc.theWorld.provider.dimensionId == 0);
            check("music_restarted_once", VoidWormMusic.playingCount() == 1);
            capture = "returned";
        }
        if (phase == 4 && age == 90) {
            check("render_loop_no_gl_errors", renderSamples > 100 && glErrors == 0);
            finish(mc);
        }
        if (age > 1200) {
            check("stage_timeout", false);
            finish(mc);
        }
    }

    @SubscribeEvent
    public void render(TickEvent.RenderTickEvent e) {
        if (done || phase < 0 || e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        renderSamples++;
        while (GL11.glGetError() != GL11.GL_NO_ERROR) glErrors++;
        if (capture == null) return;
        if (phase == 0) {
            RenderItem renderer = new RenderItem();
            ItemStack[] items = { new ItemStack(ModItems.MYSTERIOUS_WORM), new ItemStack(ModItems.DIMENSIONAL_CARVER),
                new ItemStack(ModItems.SHATTERED_DIMENSIONAL_CARVER), new ItemStack(ModItems.VOID_WORM_EYE),
                new ItemStack(ModBlocks.VOID_WORM_BEAK), new ItemStack(ModBlocks.VOID_WORM_EFFIGY) };
            for (int i = 0; i < items.length; i++)
                renderer.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), items[i], 10 + i * 24, 20);
            check("six_inventory_renderers_no_gl_errors", GL11.glGetError() == GL11.GL_NO_ERROR);
        }
        net.minecraft.util.ScreenShotHelper.saveScreenshot(
            mc.mcDataDir,
            "mobrewind-worm-client-" + capture + ".png",
            mc.displayWidth,
            mc.displayHeight,
            mc.getFramebuffer());
        capture = null;
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[WormNetworkClientQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void finish(Minecraft mc) {
        done = true;
        KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(), false);
        MobRewind.LOG.info(
            "[WormNetworkClientQA] SUMMARY passed={} failed={} frames={} glErrors={}",
            passed,
            failed,
            renderSamples,
            glErrors);
        mc.shutdown();
    }
}

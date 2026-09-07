package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.entity.EntityTarantulaHawk;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public final class HawkClientQa {

    private boolean connecting, acted, stung, animated, glided;
    private int stage = -1, age, wait, passed, failed, delay;
    private String capture;

    public static void register() {
        if (MobRewind.isDebugMode() && "1".equals(System.getenv("MOBREWIND_HAWK_CLIENT_QA"))) {
            HawkClientQa q = new HawkClientQa();
            FMLCommonHandler.instance()
                .bus()
                .register(q);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(q);
        }
    }

    @SubscribeEvent
    public void chat(net.minecraftforge.client.event.ClientChatReceivedEvent e) {
        String[] labels = { "READY", "GROW", "COMMAND", "STING", "STUNG", "CURED", "GLIDE", "DONE" };
        for (int i = 0; i < labels.length; i++)
            if (("[HawkNetworkQA] " + labels[i]).equals(e.message.getUnformattedText())) {
                stage = i;
                age = 0;
                acted = false;
                MobRewind.LOG.info("[HawkNetworkClientQA] STAGE {}", labels[i]);
            }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!connecting && mc.currentScreen instanceof GuiMainMenu) {
            connecting = true;
            cpw.mods.fml.client.FMLClientHandler.instance()
                .connectToServerAtStartup("127.0.0.1", 4204);
        }
        if (stage < 0) {
            if (connecting && ++wait > 3600) {
                check("ready_timeout", false);
                done(mc);
            }
            return;
        }
        if (mc.theWorld == null || mc.thePlayer == null) {
            check("connection_lost", false);
            done(mc);
            return;
        }
        if (!"MobHawkQa".equals(mc.thePlayer.getCommandSenderName())) {
            mc.shutdown();
            return;
        }
        age++;
        EntityTarantulaHawk adult = null, baby = null;
        EntitySpider spider = null;
        for (Object o : mc.theWorld.loadedEntityList) {
            if (o instanceof EntityTarantulaHawk) {
                EntityTarantulaHawk a = (EntityTarantulaHawk) o;
                if ("HawkNetworkAdult".equals(a.getCustomNameTag())) adult = a;
                if ("HawkNetworkBaby".equals(a.getCustomNameTag())) baby = a;
            }
            if (o instanceof EntitySpider && "HawkNetworkSpider".equals(((EntitySpider) o).getCustomNameTag()))
                spider = (EntitySpider) o;
        }
        if (adult != null) animated |= adult.attackProgress > 0;
        if (spider != null) stung |= spider.isPotionActive(ModEffects.DEBILITATING_STING);
        ItemStack held = mc.thePlayer.getHeldItem();
        if (stage <= 2 && age >= 25 && !acted) {
            EntityTarantulaHawk target = stage == 1 ? baby : adult;
            boolean ready = stage == 0 ? held != null && held.getItem() == Items.spider_eye
                : stage == 1 ? held != null && held.getItem() == Items.fermented_spider_eye : held == null;
            if (target != null && ready) {
                acted = true;
                face(mc, target);
                mc.playerController.interactWithEntitySendPacket(mc.thePlayer, target);
            }
        }
        if (stage == 1 && age == 15) {
            for (String sound : new String[] { "hurt", "wing" }) {
                net.minecraft.client.audio.SoundEventAccessorComposite entry = mc.getSoundHandler()
                    .getSound(new net.minecraft.util.ResourceLocation("mobrewind:entity.tarantula_hawk." + sound));
                check(
                    "loaded_sound_" + sound,
                    entry != null && entry.func_148721_a() == (sound.equals("hurt") ? 2 : 3));
            }
            check("tame_metadata", adult != null && adult.isTamed());
            check("nether_grub_metadata", baby != null && baby.isNether() && baby.isChild());
            face(mc, baby);
            shot("tamed-grub");
        }
        if (stage == 4 && age == 20) {
            check("tracked_npc_sting", stung && spider != null && spider.getAIMoveSpeed() == 0);
            check("sting_animation", animated);
            face(mc, adult);
            shot("stung");
        }
        if (stage == 5 && age == 20) {
            check("tracked_npc_cure", spider != null && !spider.isPotionActive(ModEffects.DEBILITATING_STING));
            shot("cured");
        }
        if (stage == 6) {
            mc.thePlayer.rotationPitch = 0;
            if (age >= 5 && !acted && mc.thePlayer.posY > 200 && mc.thePlayer.getEquipmentInSlot(3) != null) {
                acted = true;
                ganymedes01.etfuturum.EtFuturum.networkWrapper
                    .sendToServer(new ganymedes01.etfuturum.network.StartElytraFlyingMessage());
            }
            glided |= org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry.gliding(mc.thePlayer);
            if (age == 45) {
                mc.gameSettings.thirdPersonView = 1;
                shot("gliding-wings");
            }
        }
        if (stage == 7 && age == 15) {
            check("client_gliding_flag", glided);
            mc.gameSettings.thirdPersonView = 0;
            shot("done");
        }
        if (stage == 7 && age >= 85) {
            done(mc);
            return;
        }
        if (age > 1200) {
            check("stage_timeout_" + stage, false);
            done(mc);
        }
    }

    private void face(Minecraft mc, Entity e) {
        if (e == null) return;
        double dx = e.posX - mc.thePlayer.posX, dz = e.posZ - mc.thePlayer.posZ,
            dy = e.posY + e.height * .5 - mc.thePlayer.posY - mc.thePlayer.getEyeHeight();
        mc.thePlayer.rotationYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        mc.thePlayer.rotationPitch = -(float) Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
    }

    private void shot(String name) {
        capture = name;
        delay = 3;
    }

    @SubscribeEvent
    public void render(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.END || capture == null || --delay > 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        net.minecraft.util.ScreenShotHelper.saveScreenshot(
            mc.mcDataDir,
            "mobrewind-hawk-client-" + capture + ".png",
            mc.displayWidth,
            mc.displayHeight,
            mc.getFramebuffer());
        capture = null;
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[HawkNetworkClientQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void done(Minecraft mc) {
        MobRewind.LOG.info("[HawkNetworkClientQA] SUMMARY passed={} failed={}", passed, failed);
        mc.shutdown();
    }
}

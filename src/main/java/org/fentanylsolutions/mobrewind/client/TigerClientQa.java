package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityTiger;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Actual connected-player interaction, toss, effect tracking and attack packets. */
public final class TigerClientQa {

    private boolean connecting, armed, acted, blessed, fear, hold, animated;
    private int stage = -1, age, wait, passed, failed;
    private String capture;
    private int captureDelay;

    public static void register() {
        if (MobRewind.isDebugMode() && "1".equals(System.getenv("MOBREWIND_TIGER_CLIENT_QA"))) {
            TigerClientQa q = new TigerClientQa();
            FMLCommonHandler.instance()
                .bus()
                .register(q);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(q);
        }
    }

    @SubscribeEvent
    public void chat(net.minecraftforge.client.event.ClientChatReceivedEvent e) {
        String[] names = { "READY", "GROW", "TOSS", "ASSIST", "STRIP", "DONE" };
        for (int i = 0; i < names.length; i++)
            if (("[TigerNetworkQA] " + names[i]).equals(e.message.getUnformattedText())) {
                if (!armed && i != 0) return;
                armed = true;
                stage = i;
                age = 0;
                acted = false;
                MobRewind.LOG.info("[TigerNetworkClientQA] STAGE {}", names[i]);
                if (i == 1) check("adult_food_acknowledged", true);
                if (i == 2) check("baby_growth_acknowledged", true);
                if (i == 4) {
                    check("synchronized_grapple", hold);
                    check("shocked_particle_created", fear);
                    check("synchronized_attack_animation", animated);
                }
            }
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
        if (!armed) {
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
        if (!"MobTigerQa".equals(mc.thePlayer.getCommandSenderName())) {
            mc.shutdown();
            return;
        }
        age++;
        EntityTiger adult = null, baby = null;
        EntityCow cow = null;
        for (Object o : mc.theWorld.loadedEntityList) {
            if (o instanceof EntityTiger) {
                EntityTiger a = (EntityTiger) o;
                if ("TigerNetworkAdult".equals(a.getCustomNameTag())) adult = a;
                if ("TigerNetworkBaby".equals(a.getCustomNameTag())) baby = a;
            }
            if (o instanceof EntityCow && "TigerNetworkCow".equals(((EntityCow) o).getCustomNameTag()))
                cow = (EntityCow) o;
        }
        ItemStack held = mc.thePlayer.getHeldItem();
        blessed |= EntityTiger.blessed(mc.thePlayer);
        if (adult != null) {
            hold |= adult.isHolding();
            animated |= adult.getAnimation() != EntityTiger.NO_ANIMATION;
        }
        if (cow != null && !fear
            && org.fentanylsolutions.mobrewind.client.particle.TigerParticles.getQaLastShockEntity()
                == cow.getEntityId()) {
            fear = true;
            face(mc, cow);
            shot("shock");
        }
        if ((stage == 0 || stage == 1) && age >= 30
            && !acted
            && held != null
            && held.getItem() == ModItems.ACACIA_BLOSSOM) {
            EntityTiger target = stage == 0 ? adult : baby;
            if (target != null) {
                acted = true;
                mc.playerController.interactWithEntitySendPacket(mc.thePlayer, target);
            }
        }
        if (stage == 2 && age >= 30 && !acted && held != null && held.getItem() == net.minecraft.init.Items.porkchop) {
            acted = true;
            mc.thePlayer.dropOneItem(true);
        }
        if (stage == 3) {
            if (age == 15) {
                check("client_blessing", blessed);
                if (baby != null) check("white_baby_metadata", baby.isWhite() && baby.isChild());
                mc.displayGuiScreen(new net.minecraft.client.gui.inventory.GuiInventory(mc.thePlayer));
                shot("blessing-icon");
            }
            if (age == 35) mc.displayGuiScreen(null);
            if (age >= 50 && !acted && cow != null) {
                acted = true;
                face(mc, cow);
                mc.playerController.attackEntity(mc.thePlayer, cow);
                mc.thePlayer.swingItem();
            }
            if (hold && capture == null && age % 30 == 0) {
                face(mc, adult);
                shot("grapple");
            }
        }
        if (stage == 4 && age >= 35 && !acted && adult != null) {
            acted = true;
            face(mc, adult);
            mc.playerController.attackEntity(mc.thePlayer, adult);
            mc.thePlayer.swingItem();
        }
        if (stage == 5 && age == 15) {
            check("client_blessing_removed", !EntityTiger.blessed(mc.thePlayer));
            shot("finished");
        }
        if (stage == 5 && age >= 85) {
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
        captureDelay = 3;
    }

    @SubscribeEvent
    public void render(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.END || capture == null || --captureDelay > 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        net.minecraft.util.ScreenShotHelper.saveScreenshot(
            mc.mcDataDir,
            "mobrewind-tiger-client-" + capture + ".png",
            mc.displayWidth,
            mc.displayHeight,
            mc.getFramebuffer());
        capture = null;
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[TigerNetworkClientQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void done(Minecraft mc) {
        MobRewind.LOG.info("[TigerNetworkClientQA] SUMMARY passed={} failed={}", passed, failed);
        mc.shutdown();
    }
}

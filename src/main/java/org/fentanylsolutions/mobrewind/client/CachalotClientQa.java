package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityCachalotEcho;
import org.fentanylsolutions.mobrewind.common.entity.EntityCachalotPart;
import org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Dedicated connected client: actual picking, hit/use packets, tracked echo motion and side-view captures. */
public final class CachalotClientQa {

    private boolean connecting, head, tail, used, sawEcho;
    private int waited, ticks, nearHead, nearTail, passed, failed, afterUse;
    private EntityCachalotWhale whale;

    public static void register() {
        if (MobRewind.isDebugMode() && "1".equals(System.getenv("MOBREWIND_CACHALOT_CLIENT_QA")))
            FMLCommonHandler.instance()
                .bus()
                .register(new CachalotClientQa());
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
        if (!"MobCachalotQa".equals(mc.thePlayer.getCommandSenderName())) {
            mc.shutdown();
            return;
        }
        if (whale == null) {
            for (Object o : mc.theWorld.loadedEntityList) if (o instanceof EntityCachalotWhale
                && "CachalotNetworkQa".equals(((EntityCachalotWhale) o).getCustomNameTag()))
                whale = (EntityCachalotWhale) o;
            if (++waited > 1600) {
                check("setup_timeout", false);
                done(mc);
            }
            return;
        }
        ticks++;
        if (ticks == 15) {
            check("multipart_spawn", whale.whaleParts.length == 6 && whale.width == 9);
            look(mc, whale.posX, whale.posY + 2, whale.posZ);
            shot(mc, "side");
        }
        if (!head && mc.thePlayer.getDistanceSqToEntity(whale.headPart) < 30) {
            look(mc, whale.headPart.posX, whale.headPart.posY + 1.6, whale.headPart.posZ);
            if (++nearHead == 12) {
                head = true;
                hit(mc, whale.headPart, "head");
            }
        }
        if (!tail && mc.thePlayer.getDistanceSqToEntity(whale.tail3Part) < 30) {
            look(mc, whale.tail3Part.posX, whale.tail3Part.posY + .35, whale.tail3Part.posZ);
            if (++nearTail == 12) {
                tail = true;
                hit(mc, whale.tail3Part, "tail");
                shot(mc, "tail");
            }
        }
        ItemStack held = mc.thePlayer.getHeldItem();
        if (!used && held != null && held.getItem() == ModItems.ENDOLOCATOR) {
            used = true;
            look(mc, whale.posX + 9, 151.5, whale.posZ + 18);
            mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, held);
        }
        if (used) {
            afterUse++;
            for (Object o : mc.theWorld.loadedEntityList) if (o instanceof EntityCachalotEcho) {
                EntityCachalotEcho echo = (EntityCachalotEcho) o;
                if (echo.isPlayerLaunched() && echo.getEchoAge() >= 15
                    && echo.motionX * echo.motionX + echo.motionY * echo.motionY + echo.motionZ * echo.motionZ > .02)
                    sawEcho = true;
            }
            if (afterUse == 12) shot(mc, "echo");
            if (afterUse == 65) {
                check(
                    "tracked_locator_wear",
                    held != null && held.getItem() == ModItems.ENDOLOCATOR && held.getItemDamage() == 1);
                check("tracked_echo_velocity_age", sawEcho);
                check("head_attempt", head);
                check("tail_attempt", tail);
                done(mc);
            }
        }
        if (ticks > 500) {
            check("sequence_timeout", false);
            done(mc);
        }
    }

    private void hit(Minecraft mc, EntityCachalotPart part, String label) {
        mc.entityRenderer.getMouseOver(1);
        MovingObjectPosition hit = mc.objectMouseOver;
        boolean picked = hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY
            && hit.entityHit == part;
        check(label + "_native_mouse_pick", picked);
        if (picked) {
            mc.playerController.attackEntity(mc.thePlayer, part);
            mc.thePlayer.swingItem();
        }
    }

    private static void look(Minecraft mc, double x, double y, double z) {
        double dx = x - mc.thePlayer.posX, dy = y - (mc.thePlayer.posY + mc.thePlayer.getEyeHeight()),
            dz = z - mc.thePlayer.posZ;
        mc.thePlayer.rotationYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        mc.thePlayer.rotationPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
    }

    private void shot(Minecraft mc, String stage) {
        MobRewind.LOG.info(
            "[CachalotNetworkClientQA] screenshot " + net.minecraft.util.ScreenShotHelper
                .saveScreenshot(
                    mc.mcDataDir,
                    "mobrewind-cachalot-client-" + stage + ".png",
                    mc.displayWidth,
                    mc.displayHeight,
                    mc.getFramebuffer())
                .getUnformattedText());
    }

    private void check(String label, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[CachalotNetworkClientQA] " + (ok ? "PASS" : "FAIL") + " " + label);
    }

    private void done(Minecraft mc) {
        MobRewind.LOG.info("[CachalotNetworkClientQA] SUMMARY passed=" + passed + " failed=" + failed);
        mc.shutdown();
    }
}

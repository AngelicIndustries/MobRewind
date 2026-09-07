package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry;
import org.fentanylsolutions.mobrewind.common.block.TileEntityCapsid;
import org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Actual tracked world, normal C02/C08 paths and Elytra state; no client-created counterpart entities. */
public final class EnderiophageClientQa {

    private boolean connecting, hit, inserted, launched, boosted, sawItem, sawFour;
    private int wait, ticks, passed, failed, x, z;
    private EntityEnderiophage target;

    public static void register() {
        if (MobRewind.isDebugMode() && "1".equals(System.getenv("MOBREWIND_PHAGE_CLIENT_QA")))
            FMLCommonHandler.instance()
                .bus()
                .register(new EnderiophageClientQa());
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
        if (!"MobPhageQa".equals(mc.thePlayer.getCommandSenderName())) {
            mc.shutdown();
            return;
        }
        if (target == null) {
            for (Object o : mc.theWorld.loadedEntityList) if (o instanceof EntityEnderiophage
                && "PhageNetworkTarget".equals(((EntityEnderiophage) o).getCustomNameTag()))
                target = (EntityEnderiophage) o;
            if (++wait > 1600) {
                check("setup_timeout", false);
                done(mc);
            }
            return;
        }
        ticks++;
        if (ticks == 1) {
            x = (int) Math.round(target.posX) - 3;
            z = (int) Math.round(target.posZ) - 2;
        }
        int count = 0;
        boolean positions = true;
        for (Object o : mc.theWorld.loadedEntityList) if (o instanceof EntityEnderiophage) {
            EntityEnderiophage p = (EntityEnderiophage) o;
            if (p.getCustomNameTag()
                .startsWith("PhageNetworkAttached") && p.isAttached()) {
                count++;
                EntityLivingBase host = p.getHost();
                if (host == null) positions = false;
                else {
                    double angle = Math.toRadians(host.renderYawOffset + p.passengerIndex() * 90);
                    positions &= Math.abs(p.posX - (host.posX - host.width * Math.sin(angle))) < .1
                        && Math.abs(p.posZ - (host.posZ + host.width * Math.cos(angle))) < .1;
                }
            }
        }
        sawFour |= count == 4 && positions;
        if (!hit && ticks >= 15) {
            hit = true;
            look(mc, target.posX, target.posY + .8, target.posZ);
            mc.entityRenderer.getMouseOver(1);
            MovingObjectPosition picked = mc.objectMouseOver;
            boolean correct = picked != null && picked.entityHit == target;
            check("native_mouse_pick", correct);
            if (correct) mc.playerController.attackEntity(mc.thePlayer, target);
        }
        ItemStack held = mc.thePlayer.getHeldItem();
        if (!inserted && ticks >= 30 && held != null && held.getItem() == net.minecraft.init.Items.diamond) {
            inserted = true;
            look(mc, x + 1.5, 180.5, z + 4.5);
            mc.playerController.onPlayerRightClick(
                mc.thePlayer,
                mc.theWorld,
                held,
                x + 1,
                180,
                z + 4,
                1,
                Vec3.createVectorHelper(x + 1.5, 181, z + 4.5));
        }
        net.minecraft.tileentity.TileEntity tile = mc.theWorld.getTileEntity(x + 1, 180, z + 4);
        if (tile instanceof TileEntityCapsid) {
            ItemStack stored = ((TileEntityCapsid) tile).getStackInSlot(0);
            sawItem |= stored != null && stored.getItem() == net.minecraft.init.Items.diamond && stored.stackSize == 1;
        }
        if (ticks == 70) {
            look(mc, x - 2, 181, z + 1);
            shot(mc, "attachments-capsid");
        }
        if (!launched && held != null && held.getItem() == ModItems.ENDERIOPHAGE_ROCKET && mc.thePlayer.posY < 200) {
            launched = true;
            mc.playerController.onPlayerRightClick(
                mc.thePlayer,
                mc.theWorld,
                held,
                x + 3,
                179,
                z + 4,
                1,
                Vec3.createVectorHelper(x + 3.5, 180, z + 4.5));
        }
        if (launched && !boosted && mc.thePlayer.posY < 200) for (Object o : mc.theWorld.loadedEntityList)
            if (o instanceof org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophageRocket) {
                org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophageRocket r = (org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophageRocket) o;
                if (!r.isBoosting()) look(mc, r.posX, r.posY, r.posZ);
            }
        if (!boosted && held != null
            && held.getItem() == ModItems.ENDERIOPHAGE_ROCKET
            && mc.thePlayer.posY > 200
            && EnderiophageRegistry.gliding(mc.thePlayer)) {
            boosted = true;
            mc.thePlayer.rotationYaw = 0;
            mc.thePlayer.rotationPitch = 0;
            mc.playerController.sendUseItem(mc.thePlayer, mc.theWorld, held);
            shot(mc, "gliding");
        }
        if (ticks >= 310) {
            check("four_host_watchers_and_positions", sawFour);
            check("tile_stack_sync", sawItem);
            check("ground_use_attempt", launched);
            check("gliding_use_attempt", boosted);
            check(
                "rocket_payment_sync",
                held != null && held.getItem() == ModItems.ENDERIOPHAGE_ROCKET && held.stackSize == 1);
            check("dna_rendered", org.fentanylsolutions.mobrewind.client.particle.PhageParticles.debugDraws() > 0);
            done(mc);
        }
    }

    private static void look(Minecraft mc, double x, double y, double z) {
        double dx = x - mc.thePlayer.posX, dy = y - (mc.thePlayer.posY + mc.thePlayer.getEyeHeight()),
            dz = z - mc.thePlayer.posZ;
        mc.thePlayer.rotationYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        mc.thePlayer.rotationPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
    }

    private static void shot(Minecraft mc, String name) {
        net.minecraft.util.ScreenShotHelper.saveScreenshot(
            mc.mcDataDir,
            "mobrewind-phage-client-" + name + ".png",
            mc.displayWidth,
            mc.displayHeight,
            mc.getFramebuffer());
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[PhageNetworkClientQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void done(Minecraft mc) {
        MobRewind.LOG.info("[PhageNetworkClientQA] SUMMARY passed={} failed={}", passed, failed);
        mc.shutdown();
    }
}

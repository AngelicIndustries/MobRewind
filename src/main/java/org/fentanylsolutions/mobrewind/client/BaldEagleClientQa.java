package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.chunk.EmptyChunk;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Real C02 interaction, glove swing packet, camera input, terrain receipt and sneak release. */
public final class BaldEagleClientQa {

    private boolean connecting, armed, clicked, hoodClicked, launched, launchedHood, cameraSeen, remoteTerrain,
        released;
    private int wait, ticks, perched, capPerched, releaseTicks, passed, failed;
    private EntityBaldEagle eagle;
    private boolean witnessSeen;
    private boolean remoteBlocks;
    private int lastRenderLog = -1;
    private int farFirstTick = -1, farLastTick;
    private boolean lookedDown;
    private float ownerYaw, ownerPitch;
    private String capture;
    private int captureDelay;

    public static void register() {
        if (MobRewind.isDebugMode() && "1".equals(System.getenv("MOBREWIND_EAGLE_CLIENT_QA"))) {
            BaldEagleClientQa q = new BaldEagleClientQa();
            FMLCommonHandler.instance()
                .bus()
                .register(q);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(q);
        }
    }

    @SubscribeEvent
    public void ready(net.minecraftforge.client.event.ClientChatReceivedEvent e) {
        if ("[EagleNetworkQA] READY".equals(e.message.getUnformattedText())) {
            armed = true;
            eagle = null;
            wait = 0;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (armed && mc.currentScreen instanceof net.minecraft.client.gui.GuiDisconnected) {
            mc.shutdown();
            return;
        }
        if (!connecting && mc.currentScreen instanceof GuiMainMenu) {
            connecting = true;
            cpw.mods.fml.client.FMLClientHandler.instance()
                .connectToServerAtStartup("127.0.0.1", 4204);
        }
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (mc.currentScreen instanceof net.minecraft.client.gui.GuiGameOver) {
            mc.thePlayer.respawnPlayer();
            mc.displayGuiScreen(null);
            return;
        }
        if (!armed) return;
        if (!"MobEagleQa".equals(mc.thePlayer.getCommandSenderName())) {
            mc.shutdown();
            return;
        }
        if (eagle == null || mc.theWorld.getEntityByID(eagle.getEntityId()) != eagle) {
            eagle = null;
            for (Object o : mc.theWorld.loadedEntityList)
                if (o instanceof EntityBaldEagle && ((EntityBaldEagle) o).getCustomNameTag()
                    .startsWith("EagleNetwork")) eagle = (EntityBaldEagle) o;
        }
        if (eagle == null) {
            if (++wait > 1800) {
                check("setup_or_return_timeout", false);
                done(mc);
            }
            return;
        }
        ticks++;
        if (ticks % 100 == 0 || eagle.isControlled() && !cameraSeen) MobRewind.LOG.info(
            "[EagleNetworkClientQA] SAMPLE tick={} controlled={} owner={} player={} ownerMatch={} camera={} screen={}",
            ticks,
            eagle.isControlled(),
            eagle.func_152113_b(),
            mc.thePlayer.getUniqueID(),
            eagle.isOwner(mc.thePlayer),
            FalconryClient.active(),
            mc.currentScreen);
        ItemStack held = mc.thePlayer.getHeldItem();
        if (!clicked && ticks > 100 && held != null && held.getItem() == ModItems.FALCONRY_GLOVE) {
            clicked = true;
            mc.playerController.interactWithEntitySendPacket(mc.thePlayer, eagle);
        }
        if (!launched && eagle.isPerched()) {
            if (++perched == 20) shot("first-person-perch");
            if (perched == 40) {
                // Put the native 128-block server ray through the cow's body, after rotation has reached the server.
                mc.thePlayer.rotationYaw = 0;
                mc.thePlayer.rotationPitch = 5;
            }
            if (perched == 50) {
                launched = true;
                mc.thePlayer.swingItem();
            }
        }
        if (launched && !hoodClicked
            && held != null
            && held.getItem() == ModItems.FALCONRY_HOOD
            && !eagle.isPerched()) {
            hoodClicked = true;
            mc.playerController.interactWithEntitySendPacket(mc.thePlayer, eagle);
        }
        if (hoodClicked && eagle.hasCap()
            && !launchedHood
            && held != null
            && held.getItem() == ModItems.FALCONRY_GLOVE) {
            if (!eagle.isPerched() && ticks % 10 == 0)
                mc.playerController.interactWithEntitySendPacket(mc.thePlayer, eagle);
            if (eagle.isPerched()) {
                if (++capPerched == 20) shot("first-person-hood");
                if (capPerched == 40) {
                    mc.thePlayer.rotationYaw = 0;
                    mc.thePlayer.rotationPitch = -5;
                }
                if (capPerched == 50) {
                    ownerYaw = mc.thePlayer.rotationYaw;
                    ownerPitch = mc.thePlayer.rotationPitch;
                    launchedHood = true;
                    mc.thePlayer.swingItem();
                }
            }
        }
        if (FalconryClient.active()) {
            if (eagle.getDistanceToEntity(mc.thePlayer) > 80) {
                if (farFirstTick < 0) farFirstTick = eagle.ticksExisted;
                farLastTick = eagle.ticksExisted;
            }
            if (!cameraSeen) {
                cameraSeen = true;
                check(
                    "isolated_camera_and_third_person",
                    mc.renderViewEntity != eagle && mc.renderViewEntity != mc.thePlayer
                        && mc.gameSettings.thirdPersonView == 1);
                // Exercise production mouse steering in both directions, retaining a straight outbound course.
                FalconryClient.mouse(10, 0);
                FalconryClient.mouse(-10, 0);
            }
            if (eagle.getDistanceToEntity(mc.thePlayer) > 100) {
                if (!lookedDown) {
                    lookedDown = true;
                    FalconryClient.mouse(0, -200);
                }
                remoteBlocks |= mc.theWorld
                    .getBlock(MathHelper.floor_double(eagle.posX), 179, MathHelper.floor_double(eagle.posZ))
                    == net.minecraft.init.Blocks.stone;
                for (Object o : mc.theWorld.loadedEntityList) if (o instanceof net.minecraft.entity.EntityLiving
                    && "EagleNetworkWitness".equals(((net.minecraft.entity.EntityLiving) o).getCustomNameTag()))
                    witnessSeen = true;
                remoteTerrain |= !(mc.theWorld.getChunkFromChunkCoords(
                    MathHelper.floor_double(eagle.posX) >> 4,
                    MathHelper.floor_double(eagle.posZ) >> 4) instanceof EmptyChunk);
                if (capture == null && !released) shot("remote-camera");
            }
            if (!released && eagle.getDistanceToEntity(mc.thePlayer) > 120) {
                released = true;
                KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), true);
                check(
                    "camera_input_preserves_owner_facing",
                    mc.thePlayer.rotationYaw == ownerYaw && mc.thePlayer.rotationPitch == ownerPitch);
            }
        }
        if (released && ++releaseTicks == 5) {
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), false);
            check(
                "sneak_restores_owner_camera",
                !FalconryClient.active() && mc.renderViewEntity == mc.thePlayer
                    && mc.gameSettings.thirdPersonView == 0);
        }
        if ("EagleNetworkDone".equals(eagle.getCustomNameTag())) {
            check("unhooded_perch_sync", perched >= 50);
            check("hood_and_second_perch_sync", hoodClicked && capPerched >= 50);
            check("actual_remote_terrain_received", remoteTerrain);
            check("remote_entities_received", witnessSeen);
            check("remote_block_data", remoteBlocks);
            check("remote_interpolation_keeps_ticking", farFirstTick >= 0 && farLastTick - farFirstTick >= 30);
            check(
                "controlled_eagle_drawn",
                org.fentanylsolutions.mobrewind.client.render.RenderBaldEagle.debugControlledDraws > 0);
            check("camera_session_observed", cameraSeen && released);
            check("autonomous_return_and_perch_sync", eagle.isPerched() && !eagle.isControlled());
            done(mc);
        } else if (ticks > 1700) {
            check("scenario_timeout", false);
            done(mc);
        }
    }

    private void shot(String name) {
        capture = name;
        captureDelay = 3;
    }

    @SubscribeEvent
    public void worldRender(net.minecraftforge.client.event.RenderWorldLastEvent e) {
        if (!FalconryClient.active() || ticks % 20 != 0 || lastRenderLog == ticks) return;
        lastRenderLog = ticks;
        Minecraft mc = Minecraft.getMinecraft();
        net.minecraft.entity.EntityLivingBase v = mc.renderViewEntity;
        int stone = 0;
        for (int dx = -16; dx <= 16; dx += 4) for (int dz = -16; dz <= 16; dz += 4) if (mc.theWorld
            .getBlock(MathHelper.floor_double(eagle.posX) + dx, 179, MathHelper.floor_double(eagle.posZ) + dz)
            == net.minecraft.init.Blocks.stone) stone++;
        MobRewind.LOG.info(
            "[EagleFloorQA] tick={} blocks={}/81 entityTick={} lastPos={},{},{} added={} chunk={},{}",
            ticks,
            stone,
            eagle.ticksExisted,
            eagle.lastTickPosX,
            eagle.lastTickPosY,
            eagle.lastTickPosZ,
            eagle.addedToChunk,
            eagle.chunkCoordX,
            eagle.chunkCoordZ);
        org.fentanylsolutions.mobrewind.MobRewind.LOG.info(
            "[EagleCameraRenderQA] tick={} eye={} camera={},{},{} previous={},{},{} eagle={},{},{} renderPos={},{},{} draws={} debug={}",
            ticks,
            v.getEyeHeight(),
            v.posX,
            v.posY,
            v.posZ,
            v.lastTickPosX,
            v.lastTickPosY,
            v.lastTickPosZ,
            eagle.posX,
            eagle.posY,
            eagle.posZ,
            net.minecraft.client.renderer.entity.RenderManager.renderPosX,
            net.minecraft.client.renderer.entity.RenderManager.renderPosY,
            net.minecraft.client.renderer.entity.RenderManager.renderPosZ,
            org.fentanylsolutions.mobrewind.client.render.RenderBaldEagle.debugControlledDraws,
            mc.renderGlobal.getDebugInfoRenders());
    }

    @SubscribeEvent
    public void render(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.END || capture == null || --captureDelay > 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        net.minecraft.util.ScreenShotHelper.saveScreenshot(
            mc.mcDataDir,
            "mobrewind-eagle-client-" + capture + ".png",
            mc.displayWidth,
            mc.displayHeight,
            mc.getFramebuffer());
        capture = null;
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[EagleNetworkClientQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void done(Minecraft mc) {
        MobRewind.LOG.info("[EagleNetworkClientQA] SUMMARY passed={} failed={}", passed, failed);
        mc.shutdown();
    }
}

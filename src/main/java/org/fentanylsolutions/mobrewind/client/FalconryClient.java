package org.fentanylsolutions.mobrewind.client;

import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle;
import org.fentanylsolutions.mobrewind.common.network.MobRewindNetwork;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Isolated camera proxy: mouse input never rewrites the tracked eagle's body yaw or the owner's facing. */
public final class FalconryClient {

    private static EntityBaldEagle eagle;
    private static EntityOtherPlayerMP camera;
    private static EntityLivingBase previousView;
    private static int previousPOV, epoch, ignoredEpoch, ignoredId;
    private static float yaw, pitch;

    public static void register() {
        FalconryClient h = new FalconryClient();
        FMLCommonHandler.instance()
            .bus()
            .register(h);
        MinecraftForge.EVENT_BUS.register(h);
    }

    public static boolean active() {
        return eagle != null;
    }

    public static EntityBaldEagle controlled() {
        return eagle;
    }

    public static boolean mouse(float dx, float dy) {
        if (!active()) return false;
        yaw += dx * .15F;
        pitch = MathHelper.clamp_float(pitch - dy * .15F, -85, 85);
        if (camera != null) {
            camera.rotationYaw = yaw;
            camera.rotationPitch = pitch;
        }
        return true;
    }

    public static void exit(boolean notify) {
        Minecraft mc = Minecraft.getMinecraft();
        if (eagle == null) return;
        if (org.fentanylsolutions.mobrewind.MobRewind.isDebugMode()
            && "1".equals(System.getenv("MOBREWIND_EAGLE_CLIENT_QA")))
            org.fentanylsolutions.mobrewind.MobRewind.LOG.info(
                "[EagleCameraExitQA] notify={} controlled={} alive={} tracked={} screen={} sneak={}",
                notify,
                eagle.isControlled(),
                eagle.isEntityAlive(),
                mc.theWorld != null && mc.theWorld.getEntityByID(eagle.getEntityId()) == eagle,
                mc.currentScreen,
                mc.gameSettings.keyBindSneak.getIsKeyPressed());
        if (notify && mc.thePlayer != null && mc.theWorld == eagle.worldObj)
            MobRewindNetwork.requestEagleControl(eagle.getEntityId(), epoch, yaw, pitch, true);
        ignoredId = eagle.getEntityId();
        ignoredEpoch = epoch;
        if (mc.renderViewEntity == camera)
            mc.renderViewEntity = previousView != null && previousView.worldObj == mc.theWorld && !previousView.isDead
                ? previousView
                : mc.thePlayer;
        mc.gameSettings.thirdPersonView = previousPOV;
        eagle = null;
        camera = null;
        previousView = null;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (eagle != null && (mc.theWorld == null || mc.thePlayer == null
            || eagle.worldObj != mc.theWorld
            || mc.theWorld.getEntityByID(eagle.getEntityId()) != eagle
            || !mc.thePlayer.isEntityAlive()
            || !eagle.isEntityAlive()
            || !eagle.isControlled()
            || eagle.controlEpoch() != epoch
            || !eagle.isOwner(mc.thePlayer)
            || mc.currentScreen != null
            || mc.gameSettings.keyBindSneak.getIsKeyPressed())) {
            exit(true);
            return;
        }
        if (eagle == null) {
            if (mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null) return;
            for (Object o : mc.theWorld.loadedEntityList) if (o instanceof EntityBaldEagle) {
                EntityBaldEagle a = (EntityBaldEagle) o;
                if (a.isControlled() && a.isOwner(mc.thePlayer)
                    && a.isEntityAlive()
                    && (ignoredId != a.getEntityId() || ignoredEpoch != a.controlEpoch())) {
                    eagle = a;
                    epoch = a.controlEpoch();
                    previousView = mc.renderViewEntity;
                    previousPOV = mc.gameSettings.thirdPersonView;
                    yaw = mc.thePlayer.rotationYaw;
                    pitch = mc.thePlayer.rotationPitch;
                    camera = new EntityOtherPlayerMP(mc.theWorld, new GameProfile(UUID.randomUUID(), "FalconryCamera"));
                    camera.yOffset = 0;
                    camera.setPosition(eagle.posX, eagle.posY + eagle.getEyeHeight() - 1.62, eagle.posZ);
                    camera.prevPosX = camera.lastTickPosX = camera.posX;
                    camera.prevPosY = camera.lastTickPosY = camera.posY;
                    camera.prevPosZ = camera.lastTickPosZ = camera.posZ;
                    camera.rotationYaw = camera.prevRotationYaw = yaw;
                    camera.rotationPitch = camera.prevRotationPitch = pitch;
                    mc.renderViewEntity = camera;
                    mc.gameSettings.thirdPersonView = 1;
                    break;
                }
            }
        }
        if (eagle != null) {
            camera.prevPosX = camera.lastTickPosX = camera.posX;
            camera.prevPosY = camera.lastTickPosY = camera.posY;
            camera.prevPosZ = camera.lastTickPosZ = camera.posZ;
            camera.prevRotationYaw = camera.rotationYaw;
            camera.prevRotationPitch = camera.rotationPitch;
            camera.rotationYaw = yaw;
            camera.rotationPitch = pitch;
            camera.setPosition(eagle.posX, eagle.posY + eagle.getEyeHeight() - 1.62, eagle.posZ);
            MobRewindNetwork.requestEagleControl(eagle.getEntityId(), epoch, yaw, pitch, false);
        }
    }

    @SubscribeEvent
    public void overlay(RenderGameOverlayEvent.Post e) {
        if (!active() || e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;
        int distance = (int) eagle.getDistanceToEntity(mc.thePlayer);
        String text = "Falconry: " + distance + " / 150 m  -  Sneak to return";
        mc.fontRenderer.drawStringWithShadow(
            text,
            (e.resolution.getScaledWidth() - mc.fontRenderer.getStringWidth(text)) / 2,
            10,
            distance > 130 ? 0xFF6655 : 0xFFFFFF);
    }
}

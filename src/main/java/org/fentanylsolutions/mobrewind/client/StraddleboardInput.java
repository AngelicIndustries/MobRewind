package org.fentanylsolutions.mobrewind.client;

import net.minecraft.client.Minecraft;

import org.fentanylsolutions.mobrewind.common.entity.EntityStraddleboard;
import org.fentanylsolutions.mobrewind.common.network.MobRewindNetwork;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Follows the configured jump key (including mouse binds), suppressing input while a GUI is open. */
public final class StraddleboardInput extends net.minecraft.client.gui.Gui {

    private EntityStraddleboard mount;
    private boolean down;
    private int heldTicks, clearPowerIn;
    private float displayPower;

    public static void register() {
        StraddleboardInput input = new StraddleboardInput();
        FMLCommonHandler.instance()
            .bus()
            .register(input);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(input);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityStraddleboard current = mc.thePlayer != null && mc.thePlayer.ridingEntity instanceof EntityStraddleboard
            ? (EntityStraddleboard) mc.thePlayer.ridingEntity
            : null;
        if (current != mount) {
            mount = current;
            down = false;
            heldTicks = clearPowerIn = 0;
            displayPower = 0;
        }
        boolean pressed = current != null && mc.currentScreen == null && mc.gameSettings.keyBindJump.getIsKeyPressed();
        if (pressed != down) {
            down = pressed;
            if (pressed) heldTicks = 0;
            else clearPowerIn = 10;
            if (current != null) MobRewindNetwork.requestStraddleboardJump(pressed);
        }
        if (pressed) displayPower = EntityStraddleboard.chargeStrength(heldTicks++) / 100F;
        else if (clearPowerIn > 0 && --clearPowerIn == 0) displayPower = 0;
    }

    @SubscribeEvent
    public void overlay(net.minecraftforge.client.event.RenderGameOverlayEvent.Pre event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || !(mc.thePlayer.ridingEntity instanceof EntityStraddleboard)
            || (event.type != net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType.EXPERIENCE
                && event.type != net.minecraftforge.client.event.RenderGameOverlayEvent.ElementType.JUMPBAR))
            return;
        event.setCanceled(true);
        com.geckolib.renderer.base.GlStateSnapshot state = com.geckolib.renderer.base.GlStateSnapshot.capture();
        try {
            mc.getTextureManager()
                .bindTexture(icons);
            org.lwjgl.opengl.GL11.glColor4f(1, 1, 1, 1);
            org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_BLEND);
            int x = event.resolution.getScaledWidth() / 2 - 91, y = event.resolution.getScaledHeight() - 29;
            drawTexturedModalRect(x, y, 0, 84, 182, 5);
            int filled = (int) (displayPower * 183);
            if (filled > 0) drawTexturedModalRect(x, y, 0, 89, filled, 5);
        } finally {
            state.restore();
        }
    }
}

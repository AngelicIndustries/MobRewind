/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.common.entity.EntityVineLasso;
import industries.angelic.mobrewind.common.event.Lassos;

/**
 * Alex's Mobs' vine lasso, flying as a loop of vine trailing back to its thrower's hand, and once it holds a creature,
 * as a drooping vine from the creature to whoever holds it.
 */
@SideOnly(Side.CLIENT)
public final class RenderVineLasso extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/vine_lasso.png");
    private static final float[] LIGHT = { .6509804F, .7490196F, .38039216F },
        DARK = { .3764706F, .56078434F, .24313726F };

    public static void register() {
        RenderingRegistry.registerEntityRenderingHandler(EntityVineLasso.class, new RenderVineLasso());
        MinecraftForge.EVENT_BUS.register(new Holds());
    }

    private static double lerp(float partial, double from, double to) {
        return from + (to - from) * partial;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + .25, z);
        GL11.glRotatef(entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partial - 180, 0, 1, 0);
        GL11.glRotatef(entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partial, 1, 0, 0);
        GL11.glTranslated(0, -.1, 0);
        GL11.glScalef(.45F, .45F, .45F);
        bindEntityTexture(entity);
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setNormal(0, 1, 0);
        t.addVertexWithUV(-1, 0, -1, 0, 0);
        t.addVertexWithUV(-1, 0, 1, 0, 1);
        t.addVertexWithUV(1, 0, 1, 1, 1);
        t.addVertexWithUV(1, 0, -1, 1, 0);
        t.draw();
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
        Entity thrower = ((EntityVineLasso) entity).thrower();
        if (thrower instanceof EntityLivingBase)
            vine(entity, (EntityLivingBase) thrower, x, y, z, partial, 0, true, -.4F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    /**
     * A vine from just above where an entity is drawn to the holder's hand, a fifth of a block either side of its
     * body and a block below its head.
     */
    static void vine(Entity from, EntityLivingBase holder, double x, double y, double z, float partial, float eye,
        boolean left, float ahead) {
        double ox = lerp(partial, from.prevPosX, from.posX), oy = lerp(partial, from.prevPosY, from.posY),
            oz = lerp(partial, from.prevPosZ, from.posZ);
        float body = from instanceof EntityLivingBase
            ? ((EntityLivingBase) from).prevRenderYawOffset
                + (((EntityLivingBase) from).renderYawOffset - ((EntityLivingBase) from).prevRenderYawOffset) * partial
            : from.rotationYaw;
        double turn = Math.toRadians(body) + Math.PI / 2, side = left ? -.05 : .05;
        double sx = ox + Math.cos(turn) * ahead + Math.sin(turn) * side, sy = oy + eye,
            sz = oz + Math.sin(turn) * ahead - Math.cos(turn) * side;
        double holderYaw = Math
            .toRadians(holder.prevRenderYawOffset + (holder.renderYawOffset - holder.prevRenderYawOffset) * partial);
        double feet = lerp(partial, holder.prevPosY, holder.posY) - holder.yOffset;
        double hand = holder instanceof EntityPlayer ? -.22 : .22;
        double hx = lerp(partial, holder.prevPosX, holder.posX) + hand * Math.cos(holderYaw)
            - .07 * Math.sin(holderYaw);
        double hy = feet + holder.height - 1;
        double hz = lerp(partial, holder.prevPosZ, holder.posZ) + hand * Math.sin(holderYaw)
            + .07 * Math.cos(holderYaw);
        GL11.glPushMatrix();
        GL11.glTranslated(x + sx - ox, y + sy - oy, z + sz - oz);
        int light = from.getBrightnessForRender(partial);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        RopeStrip.draw((float) (hx - sx), (float) (hy - sy), (float) (hz - sz), .1F, LIGHT, DARK);
        GL11.glPopMatrix();
    }

    /** The vine from a lassoed creature to its holder, drawn with the creature. */
    public static final class Holds {

        @SubscribeEvent
        public void onRender(RenderLivingEvent.Post event) {
            EntityLivingBase lassoed = event.entity;
            if (lassoed instanceof EntityPlayer || !Lassos.isLassoed(lassoed)) return;
            Entity holder = Lassos.lassoedTo(lassoed);
            if (!(holder instanceof EntityLivingBase) || holder == lassoed) return;
            float partial = industries.angelic.mobrewind.client.AlexsArmorClient.partialTicks();
            vine(
                lassoed,
                (EntityLivingBase) holder,
                event.x,
                event.y,
                event.z,
                partial,
                lassoed.getEyeHeight(),
                true,
                .1F);
        }
    }
}

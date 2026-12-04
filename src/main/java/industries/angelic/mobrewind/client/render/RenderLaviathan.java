/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelLaviathan;
import industries.angelic.mobrewind.common.entity.EntityLaviathan;

/**
 * Alex's Mobs' laviathan renderer: glowing magma between its plates unless it is obsidian, its saddle and tack when
 * it wears them, and reins from its beak to the hands of the rider steering it. It shakes as Alex's Mobs' does while
 * water or rain cools it.
 */
@SideOnly(Side.CLIENT)
public final class RenderLaviathan extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/laviathan.png"),
        TEXTURE_GLOW = new ResourceLocation("mobrewind:textures/entity/laviathan_glow.png"),
        TEXTURE_OBSIDIAN = new ResourceLocation("mobrewind:textures/entity/laviathan_obsidian.png"),
        TEXTURE_GEAR = new ResourceLocation("mobrewind:textures/entity/laviathan_gear.png"),
        TEXTURE_HELMET = new ResourceLocation("mobrewind:textures/entity/laviathan_helmet.png");
    private boolean eyes;

    public RenderLaviathan() {
        super(new ModelLaviathan(), 4);
        setRenderPassModel(mainModel);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityLaviathan) e).isObsidian() ? TEXTURE_OBSIDIAN : TEXTURE;
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float partial) {
        EntityLaviathan laviathan = (EntityLaviathan) e;
        if (!laviathan.isObsidian() && (laviathan.isWet() || laviathan.isInWater()))
            yaw += (float) (Math.cos(laviathan.ticksExisted * 3.25D) * Math.PI * .4F);
        super.rotateCorpse(e, age, yaw, partial);
    }

    /** The glow, its saddle, then its tack. */
    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        endEyes();
        EntityLaviathan laviathan = (EntityLaviathan) e;
        if (e.isInvisible()) return -1;
        if (pass == 0 && !laviathan.isObsidian()) {
            if (Loader.isModLoaded("angelica")) {
                AngelicaShaderCompat.beginEntityEyesPass();
                eyes = true;
            }
            bindTexture(TEXTURE_GLOW);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glColor4f(1, 1, 1, 1);
            return 1;
        }
        boolean gear = pass == 1 && laviathan.hasBodyGear(), helmet = pass == 2 && laviathan.hasHeadGear();
        if (!gear && !helmet) return -1;
        bindTexture(gear ? TEXTURE_GEAR : TEXTURE_HELMET);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_LIGHTING);
        int light = e.getBrightnessForRender(partial);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        GL11.glColor4f(1, 1, 1, 1);
        return 1;
    }

    private void endEyes() {
        if (eyes) {
            AngelicaShaderCompat.endSpecialRenderPass();
            eyes = false;
        }
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        EntityLaviathan laviathan = (EntityLaviathan) e;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
            EntityPlayer rider = laviathan.getControllingPlayer();
            if (rider != null) {
                renderRein(laviathan, rider, x, y, z, partial, true);
                renderRein(laviathan, rider, x, y, z, partial, false);
            }
        } finally {
            endEyes();
            state.restore();
        }
    }

    private static double lerp(float partial, double from, double to) {
        return from + (to - from) * partial;
    }

    /**
     * A rein from beside its beak, drooping, to one of the steering rider's hands, as Alex's Mobs' leash-like strips
     * in alternating browns.
     */
    private void renderRein(EntityLaviathan laviathan, EntityPlayer rider, double x, double y, double z, float partial,
        boolean left) {
        Entity head = laviathan.headPart;
        double ox = lerp(partial, laviathan.prevPosX, laviathan.posX),
            oy = lerp(partial, laviathan.prevPosY, laviathan.posY),
            oz = lerp(partial, laviathan.prevPosZ, laviathan.posZ);
        float swingAmount = laviathan.prevLimbSwingAmount
            + (laviathan.limbSwingAmount - laviathan.prevLimbSwingAmount) * partial;
        float headYaw = Math.abs(laviathan.getHeadYaw(partial)) / 50;
        float headPitch = 1 - Math
            .abs((laviathan.prevHeadHeight + (laviathan.getHeadHeight() - laviathan.prevHeadHeight) * partial) / 3);
        float yawAdd = (1 - headYaw) * .4F * (1 - swingAmount * .7F) - headPitch * .2F;
        float bob = .8F * MathHelper.cos((laviathan.ticksExisted + partial) * .04F + (float) Math.PI * 3) * .3F;
        double bodyYaw = Math.toRadians(lerp(partial, laviathan.prevRenderYawOffset, laviathan.renderYawOffset))
            + Math.PI / 2;
        double side = left ? -.05F - yawAdd : .05F + yawAdd, up = .45F - headYaw * .2F + bob, ahead = .1F;
        double hx = lerp(partial, head.prevPosX, head.posX) + Math.cos(bodyYaw) * ahead + Math.sin(bodyYaw) * side;
        double hy = lerp(partial, head.prevPosY, head.posY) + up;
        double hz = lerp(partial, head.prevPosZ, head.posZ) + Math.sin(bodyYaw) * ahead - Math.cos(bodyYaw) * side;
        // The rider's hand: beside it, at its waist, turned with its body.
        double riderYaw = Math.toRadians(lerp(partial, rider.prevRenderYawOffset, rider.renderYawOffset));
        double handSide = left ? -.4 : .4, feet = lerp(partial, rider.prevPosY, rider.posY) - rider.yOffset;
        double rx = lerp(partial, rider.prevPosX, rider.posX) + handSide * Math.cos(riderYaw)
            - .07 * Math.sin(riderYaw);
        double ry = feet + rider.height - 1;
        double rz = lerp(partial, rider.prevPosZ, rider.posZ) + handSide * Math.sin(riderYaw)
            + .07 * Math.cos(riderYaw);
        float dx = (float) (rx - hx), dy = (float) (ry - hy), dz = (float) (rz - hz);
        float across = MathHelper.sqrt_float(dx * dx + dz * dz);
        float perp = across > 0 ? .025F / 2 / across : 0, px = dz * perp, pz = dx * perp, width = .05F;
        GL11.glPushMatrix();
        GL11.glTranslated(x + hx - ox, y + hy - oy, z + hz - oz);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        int light = laviathan.getBrightnessForRender(partial);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        Tessellator t = Tessellator.instance;
        for (int pass = 0; pass < 2; pass++) {
            t.startDrawing(GL11.GL_TRIANGLE_STRIP);
            for (int k = 0; k <= 24; k++) {
                int i = pass == 0 ? k : 24 - k;
                boolean dark = i % 2 == (pass == 1 ? 1 : 0);
                if (dark) t.setColorRGBA_F(.22745098F, .15686275F, .13333334F, 1);
                else t.setColorRGBA_F(.38431373F, .3019608F, .20392157F, 1);
                float f = i / 24F;
                float sx = dx * f, sy = dy > 0 ? dy * f * f : dy - dy * (1 - f) * (1 - f), sz = dz * f;
                t.addVertex(sx - px, sy + width, sz + pz);
                t.addVertex(sx + px, sy, sz - pz);
            }
            t.draw();
        }
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }
}

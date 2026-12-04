/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelFarseer;
import industries.angelic.mobrewind.common.entity.EntityFarseer;

/**
 * Alex's Mobs' farseer renderer: the farseer with a red and a blue afterimage lagging about it, its eye alight with
 * static while it beams and its scars while it hurts, the portal it climbs out of, and its beam. Without modern's
 * shaders the static is its texture scrolled over the shapes, as Alex's Mobs' glint texturing scrolls it. Its beam
 * points the way it fires: Alex's Mobs turns it the wrong way about for quarry east and west of it.
 */
@SideOnly(Side.CLIENT)
public final class RenderFarseer extends RenderLiving {

    private static final String DIR = "mobrewind:textures/entity/farseer/";
    private static final ResourceLocation TEXTURE = new ResourceLocation(DIR + "farseer.png"),
        TEXTURE_ANGRY = new ResourceLocation(DIR + "farseer_angry.png"),
        TEXTURE_CLAWS = new ResourceLocation(DIR + "farseer_claws.png"),
        TEXTURE_EYE = new ResourceLocation(DIR + "farseer_eye.png"),
        TEXTURE_SCARS = new ResourceLocation(DIR + "farseer_scars.png"),
        STATIC = new ResourceLocation(DIR + "static.png");
    private static final ResourceLocation[] PORTALS = { new ResourceLocation(DIR + "portal_0.png"),
        new ResourceLocation(DIR + "portal_1.png"), new ResourceLocation(DIR + "portal_2.png"),
        new ResourceLocation(DIR + "portal_3.png") };
    private static final float HALF_SQRT_3 = (float) (Math.sqrt(3) / 2);
    private static final float SCALE = 1 / 16F;
    private static final ModelFarseer EYE_MODEL = new ModelFarseer(.1F), SCARS_MODEL = new ModelFarseer(.05F),
        AFTERIMAGE_MODEL = new ModelFarseer(.05F);

    public RenderFarseer() {
        super(new ModelFarseer(0), .9F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityFarseer) e).isAngry() ? TEXTURE_ANGRY : TEXTURE;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        EntityFarseer farseer = (EntityFarseer) e;
        if (MinecraftForge.EVENT_BUS.post(new RenderLivingEvent.Pre(farseer, this, x, y, z))) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            renderBody(farseer, x, y, z, partial);
            passSpecialRender(farseer, x, y, z);
            if (farseer.getAnimation() == EntityFarseer.ANIMATION_EMERGE) renderPortal(farseer, x, y, z, partial);
            EntityLivingBase target = farseer.getLaserTarget();
            if (target != null && !target.isDead) renderBeam(farseer, target, x, y, z, partial);
        } finally {
            resetTextureMatrix();
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(true);
            GL11.glEnable(GL11.GL_CULL_FACE);
            state.restore();
        }
        MinecraftForge.EVENT_BUS.post(new RenderLivingEvent.Post(farseer, this, x, y, z));
    }

    /** Turns what follows to face the camera, as modern's camera rotation does. */
    private void faceCamera() {
        GL11.glRotatef(-renderManager.playerViewY, 0, 1, 0);
        GL11.glRotatef(renderManager.playerViewX, 1, 0, 0);
        GL11.glRotatef(180, 0, 1, 0);
    }

    private void renderBody(EntityFarseer farseer, double x, double y, double z, float partial) {
        float camera = farseer.getFacingCameraAmount(partial), awayFromCamera = 1 - camera;
        float bodyYaw = farseer.prevRenderYawOffset
            + MathHelper.wrapAngleTo180_float(farseer.renderYawOffset - farseer.prevRenderYawOffset) * partial;
        float headYaw = farseer.prevRotationYawHead
            + MathHelper.wrapAngleTo180_float(farseer.rotationYawHead - farseer.prevRotationYawHead) * partial;
        float netHeadYaw = MathHelper.wrapAngleTo180_float(headYaw - bodyYaw);
        float pitch = farseer.prevRotationPitch + (farseer.rotationPitch - farseer.prevRotationPitch) * partial;
        float age = farseer.ticksExisted + partial;
        float swingAmount = Math
            .min(1, farseer.prevLimbSwingAmount + (farseer.limbSwingAmount - farseer.prevLimbSwingAmount) * partial);
        float swing = farseer.limbSwing - farseer.limbSwingAmount * (1 - partial);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glTranslated(x, y, z);
        if (camera != 0) faceCamera();
        GL11.glRotatef(180 - bodyYaw * awayFromCamera, 0, 1, 0);
        if (farseer.deathTime > 0) {
            // It spins away as it dies rather than toppling.
            float f = Math.min(1, MathHelper.sqrt_float((farseer.deathTime + partial - 1) / 20F * 1.6F));
            GL11.glRotatef(f * 90 * awayFromCamera, 0, 1, 0);
        }
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glScalef(-1, -1, 1);
        GL11.glTranslatef(0, -1.501F, 0);
        ModelFarseer model = (ModelFarseer) mainModel;
        for (ModelFarseer m : new ModelFarseer[] { model, EYE_MODEL, SCARS_MODEL, AFTERIMAGE_MODEL })
            m.setupAnim(farseer, swing, swingAmount, age, netHeadYaw, pitch);
        boolean visible = !farseer.isInvisible();
        boolean ghost = !visible && !farseer.isInvisibleToPlayer(Minecraft.getMinecraft().thePlayer);
        boolean emerging = farseer.getAnimation() == EntityFarseer.ANIMATION_EMERGE;
        float portalLevel = farseer.getFarseerOpacity(partial);
        shadowOpaque = .9F * portalLevel;
        int light = farseer.getBrightnessForRender(partial);
        if (visible || ghost || emerging) renderModels(
            farseer,
            model,
            partial,
            ghost ? .15F : MathHelper.clamp_float(portalLevel, 0, 1),
            emerging || ghost,
            light);
        if (emerging) {
            // Its claws grip the edge of the portal before the rest of it shows.
            setLight(light);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glColor4f(1, 1, 1, 1);
            bindTexture(TEXTURE_CLAWS);
            model.renderPose(SCALE);
        }
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    private void renderModels(EntityFarseer farseer, ModelFarseer model, float partial, float alpha,
        boolean translucent, int light) {
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glAlphaFunc(GL11.GL_GREATER, .003921569F);
        if (farseer.hasLaser()) {
            setLight(240 << 16 | 240);
            GL11.glColor4f(1, 1, 1, 1);
            bindTexture(TEXTURE_EYE);
            EYE_MODEL.renderPose(SCALE);
            staticOver(3, () -> EYE_MODEL.renderPose(SCALE));
        }
        float hurt = Math.max(farseer.hurtTime, farseer.deathTime), afterimageSpeed = .3F;
        if (hurt > 0) {
            afterimageSpeed = Math.min(hurt / 20F, 1) + .3F;
            setLight(light);
            GL11.glColor4f(1, 1, 1, .3F);
            bindTexture(TEXTURE_SCARS);
            SCARS_MODEL.renderPose(SCALE);
            staticOver(3, () -> SCARS_MODEL.renderPose(SCALE));
        }
        setLight(light);
        GL11.glColor4f(1, 1, 1, alpha);
        if (!translucent) GL11.glDisable(GL11.GL_BLEND);
        bindEntityTexture(farseer);
        model.renderPose(SCALE);
        if (farseer.hurtTime > 0 || farseer.deathTime > 0) hurtFlash(model);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        // Red and blue afterimages lag behind and circle it, brighter when it is angry.
        AFTERIMAGE_MODEL.eye.showModel = false;
        Vec3 lag = farseer.getLatencyOffsetVec(10, partial);
        double cx = -.2 * lag.xCoord + .3 * farseer.angryShakeVec.xCoord,
            cy = -.2 * lag.yCoord + .3 * farseer.angryShakeVec.yCoord,
            cz = -.2 * lag.zCoord + .3 * farseer.angryShakeVec.zCoord;
        Vec3 red = farseer.calculateAfterimagePos(partial, false, afterimageSpeed),
            blue = farseer.calculateAfterimagePos(partial, true, afterimageSpeed);
        float grow = (float) MathHelper.clamp_double(Math.sqrt(cx * cx + cy * cy + cz * cz) * .1, 0, 1);
        float angry = farseer.prevAngryProgress + (farseer.angryProgress - farseer.prevAngryProgress) * partial;
        float time = (farseer.ticksExisted + partial) * .2F, faint = alpha * .2F;
        float redAlpha = faint * Math.max((MathHelper.sin(time) + 1) * .3F, angry * .2F),
            blueAlpha = faint * Math.max((MathHelper.cos(time) + 1) * .3F, angry * .2F);
        setLight(240 << 16 | 240);
        GL11.glDepthMask(false);
        GL11.glPushMatrix();
        GL11.glScalef(1 + grow, 1 + grow, 1 + grow);
        GL11.glPushMatrix();
        GL11.glTranslated(cx + red.xCoord, cy + red.yCoord, cz + red.zCoord);
        GL11.glColor4f(1, 0, 0, redAlpha);
        AFTERIMAGE_MODEL.renderPose(SCALE);
        GL11.glPopMatrix();
        GL11.glPushMatrix();
        GL11.glTranslated(cx + blue.xCoord, cy + blue.yCoord, cz + blue.zCoord);
        GL11.glColor4f(0, 0, 1, blueAlpha);
        AFTERIMAGE_MODEL.renderPose(SCALE);
        GL11.glPopMatrix();
        GL11.glPopMatrix();
        GL11.glDepthMask(true);
        AFTERIMAGE_MODEL.eye.showModel = true;
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** Vanilla's red hurt tint, over the farseer alone. */
    private static void hurtFlash(ModelFarseer model) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthFunc(GL11.GL_EQUAL);
        GL11.glColor4f(1, 0, 0, .4F);
        model.renderPose(SCALE);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    /** The portal it climbs out of: a flat frame three blocks tall facing the camera, with static over it. */
    private void renderPortal(EntityFarseer farseer, double x, double y, double z, float partial) {
        int frame = MathHelper.clamp_int(farseer.getPortalFrame(), 0, PORTALS.length - 1);
        float alpha = farseer.getPortalOpacity(partial);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glScalef(3, 3, 3);
        faceCamera();
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glAlphaFunc(GL11.GL_GREATER, .003921569F);
        setLight(240 << 16 | 240);
        GL11.glColor4f(1, 1, 1, alpha);
        bindTexture(PORTALS[frame]);
        portalQuad();
        staticOver(1.1F, RenderFarseer::portalQuad);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
    }

    private static void portalQuad() {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertexWithUV(-.5, -.25, 0, 0, 1);
        t.addVertexWithUV(.5, -.25, 0, 1, 1);
        t.addVertexWithUV(.5, .75, 0, 1, 0);
        t.addVertexWithUV(-.5, .75, 0, 0, 0);
        t.draw();
    }

    /** Its beam: a fan of static from its eye to where it hits, narrowing and reaching further as it charges. */
    private void renderBeam(EntityFarseer farseer, EntityLivingBase target, double x, double y, double z,
        float partial) {
        float progress = (farseer.prevLaserLvl + (farseer.getLaserAttackLvl() - farseer.prevLaserLvl) * partial)
            / EntityFarseer.LASER_ATTACK_DURATION;
        float eye = farseer.getEyeHeight();
        double dx = target.prevPosX + (target.posX - target.prevPosX) * partial
            - (farseer.prevPosX + (farseer.posX - farseer.prevPosX) * partial);
        double dy = target.prevPosY + (target.posY - target.prevPosY) * partial
            + target.getEyeHeight()
            - (farseer.prevPosY + (farseer.posY - farseer.prevPosY) * partial)
            - eye;
        double dz = target.prevPosZ + (target.posZ - target.prevPosZ) * partial
            - (farseer.prevPosZ + (farseer.posZ - farseer.prevPosZ) * partial);
        double across = Math.sqrt(dx * dx + dz * dz);
        float yaw = 90 - (float) Math.toDegrees(Math.atan2(dz, dx));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, across));
        float length = farseer.getLaserDistance() * progress, width = (1.5F - progress) * 2,
            speed = 1 + progress * progress * 5;
        long time = Minecraft.getSystemTime() * 7;
        float u = (time % 30000L) / 30000F;
        float v = (float) Math.floor((time % 3000L) / 3000F * 4) * .25F + (float) Math.sin(time / 30000F) * .05F
            + (time % 20000L) / 20000F * speed;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + eye, z);
        GL11.glRotatef(yaw, 0, 1, 0);
        GL11.glRotatef(pitch, 1, 0, 0);
        GL11.glRotatef(90, 1, 0, 0);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glAlphaFunc(GL11.GL_GREATER, .003921569F);
        GL11.glDepthMask(false);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        setLight(240 << 16 | 240);
        bindTexture(STATIC);
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLES);
        t.setColorRGBA(255, 255, 255, 255);
        t.addVertexWithUV(0, 0, 0, u + .5F, v);
        t.setColorRGBA(255, 255, 255, 0);
        t.addVertexWithUV(-HALF_SQRT_3 * width, length, 0, u, v + 1);
        t.addVertexWithUV(HALF_SQRT_3 * width, length, 0, u + 1, v + 1);
        t.draw();
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
    }

    /**
     * Static over what was just drawn: its texture scrolled down and across the same shapes in steps, as Alex's Mobs'
     * {@code setupStaticTexturing(scale, 12)}, added on, fullbright.
     */
    private void staticOver(float scale, Runnable shapes) {
        long i = Minecraft.getSystemTime() * 12;
        float across = (i % 30000L) / 30000F, step = (float) Math.floor((i % 3000L) / 3000F * 4),
            wobble = (float) Math.sin(i / 30000F) * .05F;
        bindTexture(STATIC);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
        GL11.glDepthFunc(GL11.GL_EQUAL);
        GL11.glDepthMask(false);
        GL11.glColor4f(.5F, .5F, .5F, 1);
        setLight(240 << 16 | 240);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glTranslatef(across, step * .25F + wobble, 0);
        GL11.glScalef(scale * 1.5F, scale * .25F, scale);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        shapes.run();
        resetTextureMatrix();
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthMask(true);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static void resetTextureMatrix() {
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }

    private static void setLight(int light) {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
    }
}

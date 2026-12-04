package industries.angelic.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.mobrewind.common.rainbow.Rainbows;

/**
 * Alex's Mobs' {@code LayerRainbow}: a creature given rainbow jelly is drawn again under its rainbow or flag, added
 * over it and sliding, as an enchantment glint is.
 */
@Mixin(RendererLivingEntity.class)
public abstract class MixinRainbowRender {

    private static final ResourceLocation[] MOBREWIND$GLINTS = new ResourceLocation[Rainbows.TYPES.length];

    static {
        for (int i = 0; i < Rainbows.TYPES.length; i++) MOBREWIND$GLINTS[i] = new ResourceLocation(
            "mobrewind:textures/entity/rainbow_jelly_overlays/glint_" + Rainbows.TYPES[i] + ".png");
    }

    @Shadow
    protected ModelBase mainModel;

    @Inject(method = "renderModel", at = @At("RETURN"), require = 1)
    private void mobrewind$rainbow(EntityLivingBase e, float swing, float amount, float age, float yaw, float pitch,
        float scale, CallbackInfo ci) {
        int type = Rainbows.get(e);
        if (type <= 0 || e.isInvisible()) return;
        int index = Math.min(type, Rainbows.TYPES.length) - 1;
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(MOBREWIND$GLINTS[index]);
        long time = Minecraft.getSystemTime();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_COLOR, GL11.GL_ONE);
        GL11.glDepthFunc(GL11.GL_EQUAL);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        if (index == 6 || index == 5) {
            // Alex's Mobs' setupRainbowTexturing2: Brazil at 5 and 14, Weezer at 7 and 16.
            long i = time * (index == 6 ? 14 : 16);
            GL11.glTranslatef((i % 30000L) / 30000F, (float) Math.sin(i / 30000F), 0);
            float s = index == 6 ? 5 : 7;
            GL11.glScalef(s, s, s);
        } else {
            // setupRainbowTexturing(1.2, 4).
            long i = time * 4;
            GL11.glTranslatef(0, (i % 30000L) / 30000F, 0);
            GL11.glScalef(1.2F, 1.2F, 1.2F);
        }
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        mainModel.render(e, swing, amount, age, yaw, pitch, scale);
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopAttrib();
    }
}

package industries.angelic.mobrewind.mixins.early.minecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.EntityLivingBase;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer {

    @Shadow
    private Minecraft mc;

    @org.spongepowered.asm.mixin.injection.ModifyConstant(
        method = "orientCamera",
        constant = @org.spongepowered.asm.mixin.injection.Constant(floatValue = 1.62F),
        require = 1)
    private float mobrewind$clingingCameraEye(float normal) {
        return industries.angelic.mobrewind.common.effect.PotionClinging.playerAttached(mc.renderViewEntity)
            ? industries.angelic.mobrewind.common.effect.PotionClinging.absolutePlayerEye(mc.renderViewEntity)
            : normal;
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "orientCamera", at = @At("HEAD"), require = 1)
    private void mobrewind$clingingCameraRoll(float partial,
        org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (industries.angelic.mobrewind.config.MobConfig.clingingFlipEffect
            && industries.angelic.mobrewind.common.effect.PotionClinging.playerAttached(mc.renderViewEntity))
            org.lwjgl.opengl.GL11.glRotatef(180, 0, 0, 1);
        mobrewind$earthquakeShake(partial);
    }

    /** Alex's Mobs' earthquake camera: a random jolt, fading over its last half second. */
    private void mobrewind$earthquakeShake(float partial) {
        net.minecraft.potion.Potion quake = industries.angelic.mobrewind.common.effect.ModEffects.EARTHQUAKE;
        if (quake == null || mc.isGamePaused() || !(mc.renderViewEntity instanceof EntityLivingBase)) return;
        net.minecraft.potion.PotionEffect effect = ((EntityLivingBase) mc.renderViewEntity)
            .getActivePotionEffect(quake);
        if (effect == null) return;
        float intensity = (Math.min(10, effect.getDuration()) + partial) * .1F;
        java.util.Random random = mc.renderViewEntity.worldObj.rand;
        org.lwjgl.opengl.GL11.glTranslatef(
            random.nextFloat() * .4F * intensity,
            random.nextFloat() * .2F * intensity,
            random.nextFloat() * .1F * intensity);
    }
}

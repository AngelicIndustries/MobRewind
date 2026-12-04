package industries.angelic.mobrewind.mixins.early.minecraft.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import industries.angelic.mobrewind.common.entity.EntityBoneSerpent;
import industries.angelic.mobrewind.common.entity.EntityBoneSerpentPart;

@Mixin(EntityRenderer.class)
public abstract class MixinEntityRenderer {

    private static final double BONE_SERPENT_MAX_REACH = EntityBoneSerpent.MAX_SEGMENTS * 0.9D + 1;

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

    /**
     * The vanilla chunk query only contributes multipart children after their parent's own box intersects the query.
     * A Bone Serpent's head-sized parent box does not cover its tail, so look for nearby parents using the maximum
     * chain reach and contribute only their transient active hitboxes to vanilla's ordinary ray test.
     */
    @ModifyExpressionValue(
        method = "getMouseOver",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/WorldClient;getEntitiesWithinAABBExcludingEntity(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/AxisAlignedBB;)Ljava/util/List;"),
        require = 1)
    private List<Entity> mobrewind$includeBoneSerpentParts(List<Entity> candidates, float partialTicks) {
        EntityLivingBase viewer = mc.renderViewEntity;
        if (viewer == null || mc.playerController == null) return candidates;

        double reach = mc.playerController.extendedReach() ? 6
            : Math.min(mc.playerController.getBlockReachDistance(), 3);
        Vec3 look = viewer.getLook(partialTicks);
        AxisAlignedBB rayBounds = viewer.boundingBox
            .addCoord(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach)
            .expand(1, 1, 1);
        AxisAlignedBB parentSearch = rayBounds
            .expand(BONE_SERPENT_MAX_REACH, BONE_SERPENT_MAX_REACH, BONE_SERPENT_MAX_REACH);
        for (Object o : mc.theWorld.getEntitiesWithinAABB(
            industries.angelic.mobrewind.common.entity.EntityColossoteus.class,
            rayBounds.expand(
                industries.angelic.mobrewind.common.entity.ColossoteusRig.MAX_REACH,
                industries.angelic.mobrewind.common.entity.ColossoteusRig.MAX_REACH,
                industries.angelic.mobrewind.common.entity.ColossoteusRig.MAX_REACH))) {
            for (industries.angelic.mobrewind.common.entity.EntityColossoteusPart part : ((industries.angelic.mobrewind.common.entity.EntityColossoteus) o)
                .getBodyParts())
                if (part.canBeCollidedWith() && part.boundingBox.intersectsWith(rayBounds)
                    && !candidates.contains(part)) candidates.add(part);
        }
        for (Object o : mc.theWorld.getEntitiesWithinAABB(
            industries.angelic.mobrewind.common.entity.EntityCachalotWhale.class,
            rayBounds.expand(16, 16, 16))) {
            industries.angelic.mobrewind.common.entity.EntityCachalotWhale whale = (industries.angelic.mobrewind.common.entity.EntityCachalotWhale) o;
            if (!whale.isEntityAlive()) continue;
            for (industries.angelic.mobrewind.common.entity.EntityCachalotPart part : whale.whaleParts)
                if (part.boundingBox.intersectsWith(rayBounds) && !candidates.contains(part)) candidates.add(part);
        }

        @SuppressWarnings("unchecked")
        List<EntityBoneSerpent> serpents = mc.theWorld.getEntitiesWithinAABB(EntityBoneSerpent.class, parentSearch);
        for (EntityBoneSerpent serpent : serpents) {
            for (EntityBoneSerpentPart part : serpent.getSegments()) {
                if (part.isActive() && part.boundingBox.intersectsWith(rayBounds) && !candidates.contains(part)) {
                    candidates.add(part);
                }
            }
        }
        for (Object o : mc.theWorld.getEntitiesWithinAABB(
            industries.angelic.mobrewind.common.entity.EntityCaveCentipede.class,
            parentSearch)) {
            for (industries.angelic.mobrewind.common.entity.EntityCaveCentipedePart part : ((industries.angelic.mobrewind.common.entity.EntityCaveCentipede) o)
                .getSegments())
                if (part.isActive() && part.boundingBox.intersectsWith(rayBounds) && !candidates.contains(part))
                    candidates.add(part);
        }
        return candidates;
    }
}

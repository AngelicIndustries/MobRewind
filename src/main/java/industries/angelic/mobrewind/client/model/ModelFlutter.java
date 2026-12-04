/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityFlutter;

/** Alex's Mobs' flutter model. */
public class ModelFlutter extends AdvancedEntityModel<EntityFlutter> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox eyes;
    private final AdvancedModelBox petals;
    private final AdvancedModelBox front_petal;
    private final AdvancedModelBox left_petal;
    private final AdvancedModelBox right_petal;
    private final AdvancedModelBox back_petal;
    private final AdvancedModelBox left_arm;
    private final AdvancedModelBox left_leg;
    private final AdvancedModelBox right_leg;
    private final AdvancedModelBox right_arm;

    public ModelFlutter() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -3.9F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 13)
            .addBox(-3.5F, -3.0F, -3.5F, 7.0F, 5.0F, 7.0F, 0.0F, false);
        body.setTextureOffset(0, 0)
            .addBox(-3.5F, -3.0F, -3.5F, 7.0F, 5.0F, 7.0F, -0.2F, false);
        eyes = new AdvancedModelBox(this, "eyes");
        eyes.setRotationPoint(0.0F, -1.0F, -3.0F);
        body.addChild(eyes);
        eyes.setTextureOffset(23, 30)
            .addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 0.0F, 0.0F, false);
        petals = new AdvancedModelBox(this, "petals");
        petals.setRotationPoint(0.0F, -3.0F, 0.0F);
        body.addChild(petals);
        front_petal = new AdvancedModelBox(this, "front_petal");
        front_petal.setRotationPoint(0.0F, 0.0F, -1.5F);
        petals.addChild(front_petal);
        setRotationAngle(front_petal, 1.1781F, 0.0F, 0.0F);
        front_petal.setTextureOffset(0, 26)
            .addBox(-3.5F, -7.0F, 0.0F, 7.0F, 7.0F, 0.0F, 0.0F, false);
        left_petal = new AdvancedModelBox(this, "left_petal");
        left_petal.setRotationPoint(1.5F, 0.0F, 0.0F);
        petals.addChild(left_petal);
        setRotationAngle(left_petal, 1.1781F, -1.5708F, 0.0F);
        left_petal.setTextureOffset(0, 26)
            .addBox(-3.5F, -7.0F, 0.0F, 7.0F, 7.0F, 0.0F, 0.0F, false);
        right_petal = new AdvancedModelBox(this, "right_petal");
        right_petal.setRotationPoint(-1.5F, 0.0F, 0.0F);
        petals.addChild(right_petal);
        setRotationAngle(right_petal, 1.1781F, 1.5708F, 0.0F);
        right_petal.setTextureOffset(0, 26)
            .addBox(-3.5F, -7.0F, 0.0F, 7.0F, 7.0F, 0.0F, 0.0F, true);
        back_petal = new AdvancedModelBox(this, "back_petal");
        back_petal.setRotationPoint(0.0F, 0.0F, 1.5F);
        petals.addChild(back_petal);
        setRotationAngle(back_petal, 1.1781F, 3.1416F, 0.0F);
        back_petal.setTextureOffset(0, 26)
            .addBox(-3.5F, -7.0F, 0.0F, 7.0F, 7.0F, 0.0F, 0.0F, false);
        left_arm = new AdvancedModelBox(this, "left_arm");
        left_arm.setRotationPoint(3.0F, 1.9F, -3.0F);
        body.addChild(left_arm);
        setRotationAngle(left_arm, 0.0F, -0.7418F, 0.0F);
        left_arm.setTextureOffset(0, 0)
            .addBox(-0.5F, 0.0F, -2.0F, 1.0F, 2.0F, 2.0F, 0.0F, false);
        left_leg = new AdvancedModelBox(this, "left_leg");
        left_leg.setRotationPoint(3.0F, 1.9F, 3.0F);
        body.addChild(left_leg);
        setRotationAngle(left_leg, -3.1416F, -0.7418F, 3.1416F);
        left_leg.setTextureOffset(0, 0)
            .addBox(-0.5F, 0.0F, -2.0F, 1.0F, 2.0F, 2.0F, 0.0F, false);
        right_leg = new AdvancedModelBox(this, "right_leg");
        right_leg.setRotationPoint(-3.0F, 1.9F, 3.0F);
        body.addChild(right_leg);
        setRotationAngle(right_leg, -3.1416F, 0.7418F, -3.1416F);
        right_leg.setTextureOffset(0, 0)
            .addBox(-0.5F, 0.0F, -2.0F, 1.0F, 2.0F, 2.0F, 0.0F, true);
        right_arm = new AdvancedModelBox(this, "right_arm");
        right_arm.setRotationPoint(-3.0F, 1.9F, -3.0F);
        body.addChild(right_arm);
        setRotationAngle(right_arm, 0.0F, 0.7418F, 0.0F);
        right_arm.setTextureOffset(0, 0)
            .addBox(-0.5F, 0.0F, -2.0F, 1.0F, 2.0F, 2.0F, 0.0F, true);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(
            root,
            body,
            eyes,
            petals,
            front_petal,
            left_petal,
            back_petal,
            right_petal,
            left_arm,
            right_arm,
            left_leg,
            right_leg,
            new AdvancedModelBox[0]);
    }

    @Override
    public void setupAnim(EntityFlutter entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float idleSpeed = 0.25F;
        float idleDegree = 0.1F;
        float walkSpeed = 1.6F;
        float walkDegree = 1.2F;
        float partialTicks = ageInTicks - (float) entity.ticksExisted;
        float shootProgress = entity.prevShootProgress
            + (entity.shootProgress - entity.prevShootProgress) * partialTicks;
        float flyProgress = entity.prevFlyProgress + (entity.flyProgress - entity.prevFlyProgress) * partialTicks;
        float sitProgress = entity.prevSitProgress + (entity.sitProgress - entity.prevSitProgress) * partialTicks;
        float groundProgress = (5.0F - flyProgress) * 0.2F;
        float tentacleProgress = (5.0F - limbSwingAmount * 5.0F) * flyProgress * 0.2F;
        float invertTentacle = (entity.prevTentacleProgress
            + (entity.tentacleProgress - entity.prevTentacleProgress) * partialTicks) * flyProgress * 0.2F;
        float flutterPitch = rad(
            entity.prevFlutterPitch + (entity.getFlutterPitch() - entity.prevFlutterPitch) * partialTicks);
        Entity look = net.minecraft.client.Minecraft.getMinecraft().renderViewEntity;
        if (entity.isShakingHead()) {
            eyes.rotationPointX = (float) (eyes.rotationPointX + Math.sin(ageInTicks));
            body.rotateAngleY = (float) (body.rotateAngleY + Math.sin(ageInTicks) * 0.1F);
            eyes.rotationPointY = -0.5F;
        } else if (look != null) {
            // Its eyes follow the camera, as of the last tick.
            double d0 = look.prevPosY + look.getEyeHeight() - (entity.prevPosY + entity.getEyeHeight());
            float f1 = (float) MathHelper.clamp_double(-d0 - 0.5, -2.0, 0.0);
            eyes.rotationPointY = f1;
            double viewYaw = Math.toRadians(entity.prevRotationYawHead),
                viewPitch = Math.toRadians(entity.prevRotationPitch);
            double vx = -Math.sin(viewYaw) * Math.cos(viewPitch), vz = Math.cos(viewYaw) * Math.cos(viewPitch);
            double dx = entity.prevPosX - look.prevPosX, dz = entity.prevPosZ - look.prevPosZ,
                length = Math.sqrt(dx * dx + dz * dz);
            double d1 = length < 1.0E-4 ? 0 : (vx * dz - vz * dx) / length;
            eyes.rotationPointX += MathHelper.sqrt_float((float) Math.abs(d1)) * 1.5F * (float) Math.signum(d1);
        } else {
            eyes.rotationPointY = -1.0F;
        }

        walk(right_arm, walkSpeed, walkDegree * 1.5F, true, 0.0F, 0.3F, limbSwing, limbSwingAmount * groundProgress);
        walk(left_arm, walkSpeed, walkDegree * 1.5F, false, 0.0F, -0.3F, limbSwing, limbSwingAmount * groundProgress);
        walk(right_leg, walkSpeed, walkDegree * 1.5F, false, 0.0F, -0.3F, limbSwing, limbSwingAmount * groundProgress);
        walk(left_leg, walkSpeed, walkDegree * 1.5F, true, 0.0F, 0.3F, limbSwing, limbSwingAmount * groundProgress);
        swing(body, walkSpeed, walkDegree * 0.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount * groundProgress);
        flap(body, walkSpeed, walkDegree * 0.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount * groundProgress);
        bob(body, walkSpeed * 1.5F, walkDegree, false, limbSwing, limbSwingAmount * groundProgress);
        walk(front_petal, idleSpeed, idleDegree, true, 1.0F, 0.1F, ageInTicks, 1.0F);
        walk(back_petal, idleSpeed, idleDegree, true, 1.0F, 0.1F, ageInTicks, 1.0F);
        flap(right_petal, idleSpeed, idleDegree, false, 1.0F, 0.1F, ageInTicks, 1.0F);
        flap(left_petal, idleSpeed, idleDegree, true, 1.0F, 0.1F, ageInTicks, 1.0F);
        progressRotationPrev(front_petal, Math.max(shootProgress, invertTentacle), rad(-45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(back_petal, Math.max(shootProgress, invertTentacle), rad(-45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_petal, Math.max(shootProgress, invertTentacle), 0.0F, 0.0F, rad(45.0), 5.0F);
        progressRotationPrev(left_petal, Math.max(shootProgress, invertTentacle), 0.0F, 0.0F, rad(-45.0), 5.0F);
        progressRotationPrev(front_petal, Math.max(invertTentacle - shootProgress, 0.0F), rad(-45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(back_petal, Math.max(invertTentacle - shootProgress, 0.0F), rad(-45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_petal, Math.max(invertTentacle - shootProgress, 0.0F), 0.0F, 0.0F, rad(45.0), 5.0F);
        progressRotationPrev(left_petal, Math.max(invertTentacle - shootProgress, 0.0F), 0.0F, 0.0F, rad(-45.0), 5.0F);
        progressRotationPrev(front_petal, flyProgress, rad(15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(back_petal, flyProgress, rad(15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_petal, flyProgress, 0.0F, 0.0F, rad(-15.0), 5.0F);
        progressRotationPrev(left_petal, flyProgress, 0.0F, 0.0F, rad(15.0), 5.0F);
        progressPositionPrev(body, tentacleProgress, 0.0F, -3.0F, 0.0F, 5.0F);
        progressRotationPrev(right_leg, tentacleProgress, rad(105.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_leg, tentacleProgress, rad(105.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_arm, tentacleProgress, rad(105.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_arm, tentacleProgress, rad(105.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(front_petal, tentacleProgress, rad(5.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(back_petal, tentacleProgress, rad(5.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_petal, tentacleProgress, rad(5.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_petal, tentacleProgress, rad(5.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(body, sitProgress, 0.0F, 2.0F, 0.0F, 5.0F);
        progressRotationPrev(right_leg, sitProgress, rad(-45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_leg, sitProgress, rad(-45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_arm, sitProgress, rad(-45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_arm, sitProgress, rad(-45.0), 0.0F, 0.0F, 5.0F);
        root.rotateAngleX -= flutterPitch * flyProgress * 0.2F;
        body.rotateAngleY = (float) (body.rotateAngleY
            + Math.toRadians(MathHelper.wrapAngleTo180_float(shootProgress * 360.0F * 0.2F)));
        float petalScale = 1.0F + invertTentacle * 0.05F;
        front_petal.setScale(1.0F, petalScale, 1.0F);
        back_petal.setScale(1.0F, petalScale, 1.0F);
        left_petal.setScale(1.0F, petalScale, 1.0F);
        right_petal.setScale(1.0F, petalScale, 1.0F);
        if (entity.isChild()) {
            ++root.rotationPointY;
            body.setScale(0.5F, 0.5F, 0.5F);
            body.setShouldScaleChildren(true);
        } else {
            body.setScale(1.0F, 1.0F, 1.0F);
        }

    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityFlutter) entity, limbSwing, limbAmount, age, yaw, pitch);
        root.render(scale);
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }

    private static void setRotationAngle(AdvancedModelBox box, float x, float y, float z) {
        box.rotateAngleX = x;
        box.rotateAngleY = y;
        box.rotateAngleZ = z;
    }
}

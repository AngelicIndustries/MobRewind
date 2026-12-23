/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityFlyingFish;

/** Alex's Mobs' flying fish model. */
public class ModelFlyingFish extends AdvancedEntityModel<EntityFlyingFish> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox left_pectoralFin;
    private final AdvancedModelBox right_pectoralFin;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox tail_fin;
    private final AdvancedModelBox left_pelvicFin;
    private final AdvancedModelBox right_pelvicFin;

    public ModelFlyingFish() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -2.0F, -2.0F);
        root.addChild(body);
        body.setTextureOffset(11, 16)
            .addBox(-1.5F, -2.0F, -4.0F, 3.0F, 4.0F, 8.0F, 0.0F, false);
        body.setTextureOffset(10, 6)
            .addBox(-1.5F, -2.0F, -5.0F, 3.0F, 3.0F, 1.0F, 0.0F, false);
        left_pectoralFin = new AdvancedModelBox(this, "left_pectoralFin");
        left_pectoralFin.setRotationPoint(1.5F, 0.0F, -1.0F);
        body.addChild(left_pectoralFin);
        setRotationAngle(left_pectoralFin, -0.7503F, -1.3169F, -0.8498F);
        left_pectoralFin.setTextureOffset(0, 0)
            .addBox(0.0F, 0.0F, -2.0F, 13.0F, 0.0F, 5.0F, 0.0F, false);
        right_pectoralFin = new AdvancedModelBox(this, "right_pectoralFin");
        right_pectoralFin.setRotationPoint(-1.5F, 0.0F, -1.0F);
        body.addChild(right_pectoralFin);
        setRotationAngle(right_pectoralFin, -0.7503F, 1.3169F, 0.8498F);
        right_pectoralFin.setTextureOffset(0, 0)
            .addBox(-13.0F, 0.0F, -2.0F, 13.0F, 0.0F, 5.0F, 0.0F, true);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, -1.0F, 4.0F);
        body.addChild(tail);
        tail.setTextureOffset(26, 6)
            .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 3.0F, 8.0F, 0.0F, false);
        tail.setTextureOffset(0, 0)
            .addBox(0.0F, -2.0F, 2.0F, 0.0F, 1.0F, 2.0F, 0.0F, false);
        tail_fin = new AdvancedModelBox(this, "tail_fin");
        tail_fin.setRotationPoint(0.0F, 1.0F, 6.0F);
        tail.addChild(tail_fin);
        tail_fin.setTextureOffset(0, 6)
            .addBox(0.0F, -5.0F, -1.0F, 0.0F, 8.0F, 9.0F, 0.0F, false);
        left_pelvicFin = new AdvancedModelBox(this, "left_pelvicFin");
        left_pelvicFin.setRotationPoint(1.0F, 2.0F, 1.0F);
        tail.addChild(left_pelvicFin);
        setRotationAngle(left_pelvicFin, 0.0F, 0.0F, -0.5672F);
        left_pelvicFin.setTextureOffset(0, 6)
            .addBox(0.0F, 0.0F, 0.0F, 0.0F, 4.0F, 4.0F, 0.0F, false);
        right_pelvicFin = new AdvancedModelBox(this, "right_pelvicFin");
        right_pelvicFin.setRotationPoint(-1.0F, 2.0F, 1.0F);
        tail.addChild(right_pelvicFin);
        setRotationAngle(right_pelvicFin, 0.0F, 0.0F, 0.5672F);
        right_pelvicFin.setTextureOffset(0, 6)
            .addBox(0.0F, 0.0F, 0.0F, 0.0F, 4.0F, 4.0F, 0.0F, true);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList
            .of(root, body, tail, tail_fin, left_pectoralFin, left_pelvicFin, right_pectoralFin, right_pelvicFin);
    }

    @Override
    public void setupAnim(EntityFlyingFish entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float idleSpeed = 0.2F;
        float idleDegree = 0.3F;
        float swimSpeed = 0.55F;
        float swimDegree = 0.5F;
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float flyProgress = entity.prevFlyProgress + (entity.flyProgress - entity.prevFlyProgress) * partialTick;
        float landProgress = entity.prevOnLandProgress
            + (entity.onLandProgress - entity.prevOnLandProgress) * partialTick;
        float swimProgress = Math.max(0.0F, 5.0F - flyProgress) * 0.2F;
        AdvancedModelBox[] tailBoxes = new AdvancedModelBox[] { body, tail, tail_fin };
        progressRotationPrev(left_pectoralFin, flyProgress, rad(45.0), rad(80.0), rad(45.0), 5.0F);
        progressRotationPrev(right_pectoralFin, flyProgress, rad(45.0), rad(-80.0), rad(-45.0), 5.0F);
        progressRotationPrev(left_pelvicFin, flyProgress, 0.0F, 0.0F, rad(-35.0), 5.0F);
        progressRotationPrev(right_pelvicFin, flyProgress, 0.0F, 0.0F, rad(35.0), 5.0F);
        progressPositionPrev(left_pectoralFin, flyProgress, 0.0F, -1.0F, 1.0F, 5.0F);
        progressPositionPrev(right_pectoralFin, flyProgress, 0.0F, -1.0F, 1.0F, 5.0F);
        progressRotationPrev(body, landProgress, 0.0F, 0.0F, rad(-90.0), 5.0F);
        progressRotation(left_pectoralFin, landProgress, 0.0F, 0.0F, rad(70.0), 5.0F);
        progressRotation(right_pectoralFin, landProgress, 0.0F, 0.0F, rad(-80.0), 5.0F);
        bob(body, idleSpeed, idleDegree, false, ageInTicks, 1.0F);
        chainSwing(tailBoxes, idleSpeed, idleDegree * 0.1F, -2.5, ageInTicks, 1.0F);
        flap(left_pelvicFin, idleSpeed, idleDegree, false, 3.0F, 0.05F, ageInTicks, 1.0F);
        flap(right_pelvicFin, idleSpeed, idleDegree, true, 3.0F, 0.05F, ageInTicks, 1.0F);
        flap(left_pectoralFin, idleSpeed, idleDegree * 0.25F, true, -1.0F, -0.12F, ageInTicks, 1.0F);
        flap(right_pectoralFin, idleSpeed, idleDegree * 0.25F, false, -1.0F, -0.12F, ageInTicks, 1.0F);
        chainSwing(tailBoxes, swimSpeed, swimDegree * 0.9F, -2.0, limbSwing, limbSwingAmount * swimProgress);
        chainSwing(tailBoxes, swimSpeed, swimDegree * 0.3F, -1.0, limbSwing, limbSwingAmount * flyProgress * 0.2F);
        flap(left_pectoralFin, swimSpeed * 2.0F, swimDegree * 0.2F, true, 1.0F, 0.1F, ageInTicks, flyProgress * 0.2F);
        flap(right_pectoralFin, swimSpeed * 2.0F, swimDegree * 0.2F, false, 1.0F, 0.1F, ageInTicks, flyProgress * 0.2F);
        flap(left_pelvicFin, swimSpeed * 2.0F, swimDegree * 0.2F, true, 1.0F, 0.3F, ageInTicks, flyProgress * 0.2F);
        flap(right_pelvicFin, swimSpeed * 2.0F, swimDegree * 0.2F, false, 1.0F, 0.3F, ageInTicks, flyProgress * 0.2F);
        float pitch = entity.prevFishPitch
            + (entity.getFishPitch() - entity.prevFishPitch) * (ageInTicks - entity.ticksExisted);
        body.rotateAngleX += pitch * ((float) Math.PI / 180F);
        if (flyProgress > 0) WingClearance
            .apply(entity, ageInTicks, .8F, left_pectoralFin, right_pectoralFin, left_pelvicFin, right_pelvicFin);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityFlyingFish) entity, limbSwing, limbAmount, age, yaw, pitch);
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

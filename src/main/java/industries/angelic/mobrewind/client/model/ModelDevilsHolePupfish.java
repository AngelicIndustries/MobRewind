/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityDevilsHolePupfish;

/** Alex's Mobs' Devils Hole pupfish model. */
public class ModelDevilsHolePupfish extends AdvancedEntityModel<EntityDevilsHolePupfish> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox bottom_fin;
    private final AdvancedModelBox dorsal_fin;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox left_fin;
    private final AdvancedModelBox right_fin;

    public ModelDevilsHolePupfish() {
        texHeight = 32;
        texWidth = 32;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -2.0F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-1.5F, -2.0F, -5.0F, 3.0F, 4.0F, 9.0F, 0.0F, false);
        bottom_fin = new AdvancedModelBox(this, "bottom_fin");
        bottom_fin.setRotationPoint(0.0F, 2.0F, 1.0F);
        body.addChild(bottom_fin);
        bottom_fin.setTextureOffset(0, 0)
            .addBox(0.0F, 0.0F, 0.0F, 0.0F, 2.0F, 3.0F, 0.0F, false);
        dorsal_fin = new AdvancedModelBox(this, "dorsal_fin");
        dorsal_fin.setRotationPoint(0.0F, -2.0F, 0.0F);
        body.addChild(dorsal_fin);
        dorsal_fin.setTextureOffset(11, 14)
            .addBox(0.0F, -3.0F, -2.0F, 0.0F, 3.0F, 5.0F, 0.0F, false);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, -1.0F, 4.0F);
        body.addChild(tail);
        tail.setTextureOffset(0, 14)
            .addBox(0.0F, -3.0F, 0.0F, 0.0F, 6.0F, 5.0F, 0.0F, false);
        left_fin = new AdvancedModelBox(this, "left_fin");
        left_fin.setRotationPoint(1.5F, 1.0F, -2.0F);
        body.addChild(left_fin);
        setRotationAngle(left_fin, 0.0F, 0.48F, 0.0F);
        left_fin.setTextureOffset(0, 14)
            .addBox(0.0F, -1.0F, 0.0F, 0.0F, 2.0F, 2.0F, 0.0F, false);
        right_fin = new AdvancedModelBox(this, "right_fin");
        right_fin.setRotationPoint(-1.5F, 1.0F, -2.0F);
        body.addChild(right_fin);
        setRotationAngle(right_fin, 0.0F, -0.48F, 0.0F);
        right_fin.setTextureOffset(0, 14)
            .addBox(0.0F, -1.0F, 0.0F, 0.0F, 2.0F, 2.0F, 0.0F, true);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, dorsal_fin, bottom_fin, tail, left_fin, right_fin);
    }

    @Override
    public void setupAnim(EntityDevilsHolePupfish entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float idleSpeed = 0.3F;
        float idleDegree = 0.5F;
        float swimSpeed = 1.0F;
        float swimDegree = 0.5F;
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float landProgress = entity.prevOnLandProgress
            + (entity.onLandProgress - entity.prevOnLandProgress) * partialTick;
        float feedingProgress = entity.prevFeedProgress + (entity.feedProgress - entity.prevFeedProgress) * partialTick;
        progressRotationPrev(dorsal_fin, limbSwingAmount, rad(-20.0), 0.0F, 0.0F, 1.0F);
        progressPositionPrev(dorsal_fin, limbSwingAmount, 0.0F, 0.5F, 0.0F, 1.0F);
        progressRotationPrev(bottom_fin, limbSwingAmount, rad(10.0), 0.0F, 0.0F, 1.0F);
        progressPositionPrev(bottom_fin, limbSwingAmount, 0.0F, -0.5F, -0.5F, 1.0F);
        progressRotationPrev(body, landProgress, 0.0F, 0.0F, rad(90.0), 5.0F);
        bob(body, idleSpeed, idleDegree, false, ageInTicks, 1.0F);
        swing(body, idleSpeed, idleDegree * 0.1F, false, 1.0F, 0.0F, ageInTicks, 1.0F);
        swing(tail, idleSpeed, idleDegree * 0.3F, false, -1.0F, 0.0F, ageInTicks, 1.0F);
        swing(tail, swimSpeed, swimDegree, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        swing(body, swimSpeed, swimDegree * 0.3F, false, 1.0F, 0.0F, limbSwing, limbSwingAmount);
        swing(left_fin, swimSpeed, swimDegree, false, 3.0F, 0.6F, limbSwing, limbSwingAmount);
        swing(right_fin, swimSpeed, swimDegree, true, 3.0F, 0.6F, limbSwing, limbSwingAmount);
        float pitch = entity.prevPupfishPitch + (entity.getPupfishPitch() - entity.prevPupfishPitch) * partialTick;
        body.rotateAngleX += pitch * ((float) Math.PI / 180F);
        body.rotateAngleX = (float) (body.rotateAngleX
            + feedingProgress * Math.cos((ageInTicks * 0.3F)) * 0.2F * Math.PI * 0.1F);
        body.rotationPointZ = (float) (body.rotationPointZ + feedingProgress * Math.abs(Math.sin((ageInTicks * 0.3F))));
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityDevilsHolePupfish) entity, limbSwing, limbAmount, age, yaw, pitch);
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

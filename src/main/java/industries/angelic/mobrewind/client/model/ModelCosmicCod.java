/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityCosmicCod;

/** Alex's Mobs' cosmic cod model. */
public class ModelCosmicCod extends AdvancedEntityModel<EntityCosmicCod> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox left_fin;
    private final AdvancedModelBox right_fin;
    private final AdvancedModelBox mouth;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox tail_tip;

    public ModelCosmicCod() {
        texWidth = 32;
        texHeight = 32;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -2.0F, -2.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-1.0F, -1.0F, -5.0F, 2.0F, 3.0F, 8.0F, 0.0F, false);
        body.setTextureOffset(15, 15)
            .addBox(0.0F, -3.0F, -2.0F, 0.0F, 2.0F, 5.0F, 0.0F, false);
        left_fin = new AdvancedModelBox(this, "left_fin");
        left_fin.setRotationPoint(1.0F, 2.0F, 0.0F);
        body.addChild(left_fin);
        setRotationAngle(left_fin, 0.0F, 0.0F, -0.829F);
        left_fin.setTextureOffset(0, 12)
            .addBox(0.0F, 0.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, false);
        right_fin = new AdvancedModelBox(this, "right_fin");
        right_fin.setRotationPoint(-1.0F, 2.0F, 0.0F);
        body.addChild(right_fin);
        setRotationAngle(right_fin, 0.0F, 0.0F, 0.829F);
        right_fin.setTextureOffset(0, 12)
            .addBox(0.0F, 0.0F, -1.0F, 0.0F, 2.0F, 2.0F, 0.0F, true);
        mouth = new AdvancedModelBox(this, "mouth");
        mouth.setRotationPoint(0.0F, 1.0F, -5.0F);
        body.addChild(mouth);
        mouth.setTextureOffset(0, 0)
            .addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 1.0F, 0.0F, false);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, 0.0F, 3.0F);
        body.addChild(tail);
        tail.setTextureOffset(15, 6)
            .addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 6.0F, 0.0F, false);
        tail_tip = new AdvancedModelBox(this, "tail_tip");
        tail_tip.setRotationPoint(0.0F, 0.0F, 6.0F);
        tail.addChild(tail_tip);
        tail_tip.setTextureOffset(0, 12)
            .addBox(0.0F, -3.0F, -1.0F, 0.0F, 5.0F, 7.0F, 0.0F, false);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, right_fin, left_fin, mouth, tail, tail_tip);
    }

    @Override
    public void setupAnim(EntityCosmicCod entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float idleSpeed = 0.14F;
        float idleDegree = 0.25F;
        float swimSpeed = 0.8F;
        float swimDegree = 0.5F;
        float pitch = rad(
            entity.prevFishPitch
                + (entity.getFishPitch() - entity.prevFishPitch) * (ageInTicks - (float) entity.ticksExisted));
        swing(tail, idleSpeed, idleDegree, true, 1.0F, 0.0F, ageInTicks, 1.0F);
        flap(left_fin, idleSpeed, idleDegree, true, 3.0F, 0.0F, ageInTicks, 1.0F);
        flap(right_fin, idleSpeed, idleDegree, false, 3.0F, 0.0F, ageInTicks, 1.0F);
        bob(body, idleSpeed, idleDegree * 4.0F, false, ageInTicks, 1.0F);
        swing(tail, swimSpeed, swimDegree, true, 2.0F, 0.0F, limbSwing, limbSwingAmount);
        swing(tail_tip, swimSpeed, swimDegree * 0.5F, true, 2.5F, 0.0F, limbSwing, limbSwingAmount);
        flap(left_fin, swimSpeed, swimDegree, true, 1.0F, 0.3F, limbSwing, limbSwingAmount);
        flap(right_fin, swimSpeed, swimDegree, false, 1.0F, 0.3F, limbSwing, limbSwingAmount);
        root.rotateAngleX += pitch;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityCosmicCod) entity, limbSwing, limbAmount, age, yaw, pitch);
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

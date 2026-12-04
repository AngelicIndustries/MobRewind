/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityMurmur;

/** Alex's Mobs' murmur body model. */
public class ModelMurmurBody extends AdvancedEntityModel<EntityMurmur> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox arms;

    public ModelMurmurBody() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -14.0F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-7.0F, -13.0F, -5.0F, 14.0F, 14.0F, 10.0F, 0.0F, false);
        body.setTextureOffset(72, 20)
            .addBox(-7.0F, 1.0F, -5.0F, 14.0F, 13.0F, 10.0F, 0.0F, false);
        arms = new AdvancedModelBox(this, "arms");
        arms.setRotationPoint(0.0F, -8.5F, -1.0F);
        body.addChild(arms);
        arms.rotateAngleX = 0.4363F;
        arms.setTextureOffset(0, 25)
            .addBox(-9.0F, -2.5F, -8.0F, 18.0F, 5.0F, 10.0F, 0.0F, false);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, arms);
    }

    @Override
    public void setupAnim(EntityMurmur entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float walkSpeed = 0.9F;
        float walkDegree = 0.6F;
        float idleSpeed = 0.1F;
        float idleDegree = 0.1F;
        body.rotationPointY = (float) (body.rotationPointY
            - Math.abs(Math.sin((0.9F * limbSwing)) * limbSwingAmount * 4.0));
        walk(arms, walkSpeed * 2.0F, walkDegree * 0.3F, false, -1.0F, 0.15F, limbSwing, limbSwingAmount);
        swing(arms, walkSpeed, walkDegree * 0.3F, false, -3.0F, 0.0F, limbSwing, limbSwingAmount);
        progressRotationPrev(body, limbSwingAmount, rad(15.0), 0.0F, 0.0F, 1.0F);
        progressPositionPrev(body, limbSwingAmount, 0.0F, 2.0F, 4.0F, 1.0F);
        walk(arms, idleSpeed, idleDegree, false, -1.0F, 0.15F, ageInTicks, 1.0F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityMurmur) entity, limbSwing, limbAmount, age, yaw, pitch);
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

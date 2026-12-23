/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.client.model;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

import industries.angelic.mobrewind.common.entity.EntityFly;

public final class ModelFly extends AdvancedEntityModel<EntityFly> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox legs;
    public final AdvancedModelBox leftWing;
    public final AdvancedModelBox rightWing;
    public final AdvancedModelBox mouth;

    public ModelFly() {
        textureWidth = 32;
        textureHeight = 32;

        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0, 24, 0);

        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0, -3, 0);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-2, -2, -3, 4, 4, 6, 0, false);

        legs = new AdvancedModelBox(this, "legs");
        legs.setRotationPoint(0, 2, -2);
        body.addChild(legs);
        legs.setTextureOffset(0, 11)
            .addBox(-1.5F, 0, 0, 3, 1, 5, 0, false);

        leftWing = new AdvancedModelBox(this, "left_wing");
        leftWing.setRotationPoint(1, -2, -1);
        body.addChild(leftWing);
        leftWing.setTextureOffset(12, 11)
            .addBox(0, 0, -1, 4, 0, 3, 0, false);

        rightWing = new AdvancedModelBox(this, "right_wing");
        rightWing.setRotationPoint(-1, -2, -1);
        body.addChild(rightWing);
        rightWing.setTextureOffset(12, 11)
            .addBox(-4, 0, -1, 4, 0, 3, 0, true);

        mouth = new AdvancedModelBox(this, "mouth");
        mouth.setRotationPoint(0, 0, -3);
        body.addChild(mouth);
        mouth.setTextureOffset(15, 16)
            .addBox(0, 0, -1, 0, 4, 2, 0, false);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return Collections.singletonList(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return Arrays.asList(root, body, leftWing, rightWing, legs, mouth);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        if (((EntityFly) entity).isChild()) {
            GL11.glPushMatrix();
            GL11.glScalef(0.65F, 0.65F, 0.65F);
            GL11.glTranslatef(0, 0.95F, 0.125F);
            root.render(scale);
            GL11.glPopMatrix();
        } else root.render(scale);
    }

    @Override
    public void setupAnim(EntityFly fly, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch) {
        resetToDefaultPose();
        float flySpeed = 1.4F;
        float flyDegree = 0.8F;
        float idleSpeed = 1.4F;
        float idleDegree = 0.8F;
        walk(mouth, idleSpeed * 0.2F, idleDegree * 0.1F, false, -1, 0.2F, ageInTicks, 1);
        flap(mouth, idleSpeed * 0.2F, idleDegree * 0.05F, false, -2, 0, ageInTicks, 1);
        boolean resting = fly.onGround
            && fly.motionX * fly.motionX + fly.motionY * fly.motionY + fly.motionZ * fly.motionZ < 1.0E-7D;
        if (resting) {
            leftWing.rotateAngleZ = (float) Math.toRadians(-35);
            rightWing.rotateAngleZ = (float) Math.toRadians(35);
            swing(legs, flySpeed * 0.6F, flyDegree * 0.2F, false, 1, 0, limbSwing, limbSwingAmount);
        } else {
            flap(leftWing, flySpeed * 1.3F, flyDegree, true, 0, 0.2F, ageInTicks, 1);
            flap(rightWing, flySpeed * 1.3F, flyDegree, false, 0, 0.2F, ageInTicks, 1);
            walk(legs, flySpeed * 0.2F, flyDegree * 0.2F, false, 1, 0.2F, ageInTicks, 1);
        }
        if (!resting) WingClearance.apply(fly, ageInTicks, 1, leftWing, rightWing);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scaleFactor, Entity entity) {
        setupAnim((EntityFly) entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
    }
}

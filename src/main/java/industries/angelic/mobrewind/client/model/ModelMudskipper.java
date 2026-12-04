/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityMudskipper;

/** Alex's Mobs' mudskipper model. */
public class ModelMudskipper extends AdvancedEntityModel<EntityMudskipper> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox head;
    private final AdvancedModelBox eyes;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox dorsalFin;
    private final AdvancedModelBox tailFin;
    private final AdvancedModelBox leftFin;
    private final AdvancedModelBox rightFin;

    public ModelMudskipper() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, -2.0F, -5.0F);
        root.addChild(head);
        head.setTextureOffset(0, 15)
            .addBox(-3.5F, -3.0F, -4.0F, 7.0F, 5.0F, 6.0F, 0.0F, false);
        eyes = new AdvancedModelBox(this, "eyes");
        eyes.setRotationPoint(0.0F, -3.0F, -1.5F);
        head.addChild(eyes);
        eyes.setTextureOffset(19, 0)
            .addBox(-2.5F, -2.0F, -1.5F, 5.0F, 2.0F, 3.0F, 0.0F, false);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, 0.0F, 3.0F);
        head.addChild(tail);
        tail.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 10.0F, 0.0F, false);
        tail.setTextureOffset(23, 9)
            .addBox(0.0F, -4.0F, 4.0F, 0.0F, 2.0F, 6.0F, 0.0F, false);
        dorsalFin = new AdvancedModelBox(this, "dorsalFin");
        dorsalFin.setRotationPoint(0.0F, -2.0F, -2.0F);
        tail.addChild(dorsalFin);
        dorsalFin.setTextureOffset(0, 27)
            .addBox(0.0F, -5.0F, -1.0F, 0.0F, 5.0F, 7.0F, 0.0F, false);
        tailFin = new AdvancedModelBox(this, "tailFin");
        tailFin.setRotationPoint(0.0F, 0.0F, 9.0F);
        tail.addChild(tailFin);
        tailFin.setTextureOffset(20, 20)
            .addBox(0.0F, -3.0F, -1.0F, 0.0F, 6.0F, 7.0F, 0.0F, false);
        leftFin = new AdvancedModelBox(this, "leftFin");
        leftFin.setRotationPoint(2.0F, 2.0F, -1.0F);
        tail.addChild(leftFin);
        leftFin.setTextureOffset(28, 18)
            .addBox(0.0F, 0.0F, 0.0F, 3.0F, 0.0F, 3.0F, 0.0F, false);
        rightFin = new AdvancedModelBox(this, "rightFin");
        rightFin.setRotationPoint(-2.0F, 2.0F, -1.0F);
        tail.addChild(rightFin);
        rightFin.setTextureOffset(28, 18)
            .addBox(-3.0F, 0.0F, 0.0F, 3.0F, 0.0F, 3.0F, 0.0F, true);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, head, eyes, tail, dorsalFin, tailFin, leftFin, rightFin);
    }

    @Override
    public void setupAnim(EntityMudskipper entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float blinkAmount = Math.max(0.0F, ((float) Math.sin((ageInTicks * 0.1F)) - 0.5F) * 2.0F);
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float displayProgress = entity.prevDisplayProgress
            + (entity.displayProgress - entity.prevDisplayProgress) * partialTick;
        float swimProgress = entity.prevSwimProgress + (entity.swimProgress - entity.prevSwimProgress) * partialTick;
        float sitProgress = entity.prevSitProgress + (entity.sitProgress - entity.prevSitProgress) * partialTick;
        float walkSpeed = 1.0F;
        float walkDegree = 0.7F;
        float swimSpeed = 0.4F;
        float swimDegree = 0.5F;
        float displaySpeed = 0.3F;
        float displayDegree = 0.4F;
        progressPositionPrev(
            head,
            entity.prevMudProgress + (entity.mudProgress - entity.prevMudProgress) * partialTick,
            0.0F,
            -2.0F,
            0.0F,
            1.0F);
        progressPositionPrev(eyes, blinkAmount, 0.0F, 1.5F, 0.0F, 1.0F);
        progressPositionPrev(dorsalFin, 5.0F - displayProgress, 0.0F, 2.0F, 0.0F, 5.0F);
        progressRotationPrev(head, displayProgress, rad(-10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, displayProgress, rad(20.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(dorsalFin, displayProgress, rad(-10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightFin, displayProgress, rad(-10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftFin, displayProgress, rad(-10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tailFin, displayProgress, rad(10.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(head, displayProgress, 0.0F, -0.5F, 0.0F, 5.0F);
        progressPositionPrev(rightFin, displayProgress, 0.0F, -0.5F, 0.0F, 5.0F);
        progressPositionPrev(leftFin, displayProgress, 0.0F, -0.5F, 0.0F, 5.0F);
        progressRotationPrev(head, sitProgress, 0.0F, rad(-10.0), 0.0F, 5.0F);
        progressRotationPrev(tail, sitProgress, 0.0F, rad(30.0), 0.0F, 5.0F);
        progressRotationPrev(tailFin, sitProgress, 0.0F, rad(10.0), 0.0F, 5.0F);
        progressRotationPrev(leftFin, sitProgress, 0.0F, rad(-20.0), 0.0F, 5.0F);
        progressRotationPrev(rightFin, sitProgress, 0.0F, rad(-20.0), 0.0F, 5.0F);
        progressPositionPrev(rightFin, sitProgress, 0.5F, 0.0F, 0.0F, 5.0F);
        progressPositionPrev(leftFin, sitProgress, 0.0F, 0.0F, 1.0F, 5.0F);
        float walkSwingAmount = limbSwingAmount * (1.0F - 0.2F * swimProgress);
        float swimSwingAmount = limbSwingAmount * 0.2F * swimProgress;
        swing(head, swimSpeed, 0.4F * swimDegree, true, 1.0F, 0.0F, limbSwing, swimSwingAmount);
        swing(tail, swimSpeed, swimDegree, false, 0.0F, 0.0F, limbSwing, swimSwingAmount);
        swing(tailFin, swimSpeed, swimDegree, false, -1.0F, 0.0F, limbSwing, swimSwingAmount);
        flap(rightFin, swimSpeed, swimDegree, false, 2.0F, 0.1F, limbSwing, swimSwingAmount);
        flap(leftFin, swimSpeed, swimDegree, true, 2.0F, 0.1F, limbSwing, swimSwingAmount);
        bob(head, swimSpeed, swimDegree, false, limbSwing, swimSwingAmount);
        swing(head, displaySpeed, displayDegree * 0.3F, false, 0.0F, 0.0F, ageInTicks, displayProgress * 0.2F);
        swing(tail, displaySpeed, displayDegree, true, 0.0F, 0.0F, ageInTicks, displayProgress * 0.2F);
        swing(tailFin, displaySpeed, displayDegree, true, 0.0F, 0.0F, ageInTicks, displayProgress * 0.2F);
        flap(dorsalFin, displaySpeed, displayDegree, true, 0.0F, 0.0F, ageInTicks, displayProgress * 0.2F);
        float f1 = walkDegree * 0.15F;
        float headUp = 1.6F * Math.min(
            0.0F,
            (float) (Math.sin((limbSwing * walkSpeed)) * walkSwingAmount * f1 * 9.0 - (walkSwingAmount * f1) * 9.0));
        head.rotationPointY += headUp;
        head.rotationPointZ += (float) (Math.sin((limbSwing * walkSpeed - 1.5F)) * walkSwingAmount * f1 * 9.0
            - (walkSwingAmount * f1) * 9.0);
        rightFin.rotationPointY += headUp;
        leftFin.rotationPointY += headUp;
        walk(tail, walkSpeed, walkDegree * 0.5F, true, 1.0F, 0.04F, limbSwing, walkSwingAmount);
        walk(tailFin, walkSpeed, walkDegree * 0.65F, false, 2.0F, -0.04F, limbSwing, walkSwingAmount);
        walk(head, walkSpeed, walkDegree * 0.5F, false, 0.0F, 0.04F, limbSwing, walkSwingAmount);
        flap(rightFin, walkSpeed, walkDegree, true, 3.0F, -0.3F, limbSwing, walkSwingAmount);
        flap(leftFin, walkSpeed, walkDegree, false, 3.0F, -0.3F, limbSwing, walkSwingAmount);
        swing(rightFin, walkSpeed, walkDegree, false, 2.0F, -0.3F, limbSwing, walkSwingAmount);
        swing(leftFin, walkSpeed, walkDegree, true, 2.0F, -0.3F, limbSwing, walkSwingAmount);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityMudskipper) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                float f = 1.45F;
                head.setScale(f, f, f);
                head.setShouldScaleChildren(true);
                GL11.glScalef(0.5F, 0.5F, 0.5F);
                GL11.glTranslatef(0.0F, 1.4F, 0.0F);
            }
            root.render(scale);
        } finally {
            GL11.glPopMatrix();
            if (isChild) {
                head.setScale(1.0F, 1.0F, 1.0F);
            }
        }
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

/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityPotoo;

/** Alex's Mobs' potoo model. */
public class ModelPotoo extends AdvancedEntityModel<EntityPotoo> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox left_wing;
    private final AdvancedModelBox right_wing;
    private final AdvancedModelBox left_foot;
    private final AdvancedModelBox right_foot;
    private final AdvancedModelBox head;
    private final AdvancedModelBox left_eye;
    private final AdvancedModelBox left_pupil;
    private final AdvancedModelBox right_eye;
    private final AdvancedModelBox right_pupil;

    public ModelPotoo() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -5.0F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-3.5F, -4.0F, -3.0F, 7.0F, 8.0F, 6.0F, 0.0F, false);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, 4.0F, 2.0F);
        body.addChild(tail);
        tail.setTextureOffset(0, 26)
            .addBox(-2.5F, 0.0F, -1.0F, 5.0F, 8.0F, 2.0F, 0.0F, false);
        left_wing = new AdvancedModelBox(this, "left_wing");
        left_wing.setRotationPoint(3.5F, -2.0F, 0.0F);
        body.addChild(left_wing);
        left_wing.setTextureOffset(22, 21)
            .addBox(0.0F, -1.0F, -2.0F, 1.0F, 8.0F, 5.0F, 0.0F, false);
        right_wing = new AdvancedModelBox(this, "right_wing");
        right_wing.setRotationPoint(-3.5F, -2.0F, 0.0F);
        body.addChild(right_wing);
        right_wing.setTextureOffset(22, 21)
            .addBox(-1.0F, -1.0F, -2.0F, 1.0F, 8.0F, 5.0F, 0.0F, true);
        left_foot = new AdvancedModelBox(this, "left_foot");
        left_foot.setRotationPoint(2.5F, 3.9F, -2.0F);
        body.addChild(left_foot);
        left_foot.setTextureOffset(21, 0)
            .addBox(-1.5F, 0.0F, -2.0F, 3.0F, 2.0F, 3.0F, 0.0F, false);
        right_foot = new AdvancedModelBox(this, "right_foot");
        right_foot.setRotationPoint(-2.5F, 3.9F, -2.0F);
        body.addChild(right_foot);
        right_foot.setTextureOffset(21, 0)
            .addBox(-1.5F, 0.0F, -2.0F, 3.0F, 2.0F, 3.0F, 0.0F, true);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, -4.0F, 3.0F);
        body.addChild(head);
        head.setTextureOffset(0, 15)
            .addBox(-3.5F, -4.0F, -6.0F, 7.0F, 4.0F, 6.0F, 0.0F, false);
        head.setTextureOffset(21, 9)
            .addBox(-3.5F, -0.7F, -6.0F, 7.0F, 0.0F, 6.0F, 0.0F, false);
        head.setTextureOffset(0, 0)
            .addBox(-0.5F, -1.0F, -7.0F, 1.0F, 2.0F, 1.0F, 0.0F, false);
        left_eye = new AdvancedModelBox(this, "left_eye");
        left_eye.setRotationPoint(4.0F, -2.4F, -4.4F);
        head.addChild(left_eye);
        left_eye.setTextureOffset(30, 16)
            .addBox(-1.0F, -1.5F, -1.5F, 2.0F, 3.0F, 3.0F, 0.0F, false);
        left_pupil = new AdvancedModelBox(this, "left_pupil");
        left_pupil.setRotationPoint(0.1F, 0.0F, 0.0F);
        left_eye.addChild(left_pupil);
        left_pupil.setTextureOffset(21, 16)
            .addBox(-1.08F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, 0.0F, false);
        right_eye = new AdvancedModelBox(this, "right_eye");
        right_eye.setRotationPoint(-4.0F, -2.4F, -4.4F);
        head.addChild(right_eye);
        right_eye.setTextureOffset(30, 16)
            .addBox(-1.0F, -1.5F, -1.5F, 2.0F, 3.0F, 3.0F, 0.0F, true);
        right_pupil = new AdvancedModelBox(this, "right_pupil");
        right_pupil.setRotationPoint(-0.1F, 0.0F, 0.0F);
        right_eye.addChild(right_pupil);
        right_pupil.setTextureOffset(21, 16)
            .addBox(-0.92F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, 0.0F, true);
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
            tail,
            left_wing,
            right_wing,
            head,
            left_foot,
            left_pupil,
            left_eye,
            right_foot,
            right_pupil,
            right_eye,
            new AdvancedModelBox[0]);
    }

    @Override
    public void setupAnim(EntityPotoo entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float flyProgress = entity.prevFlyProgress + (entity.flyProgress - entity.prevFlyProgress) * partialTick;
        float perchProgress = entity.prevPerchProgress
            + (entity.perchProgress - entity.prevPerchProgress) * partialTick;
        float mouthProgress = entity.prevMouthProgress
            + (entity.mouthProgress - entity.prevMouthProgress) * partialTick;
        float flapSpeed = 0.8F;
        float flapDegree = 0.2F;
        float walkSpeed = 1.6F;
        float walkDegree = 0.8F;
        float eyeScale = MathHelper.clamp_float((15.0F - entity.getEyeScale(10, partialTick)) / 15.0F, 0.0F, 1.0F);
        left_pupil.setScale(0.5F, 1.0F + eyeScale * 2.1F, 1.0F + eyeScale * 2.1F);
        left_pupil.rotationPointX += 0.5F;
        right_pupil.setScale(0.5F, 1.0F + eyeScale * 2.1F, 1.0F + eyeScale * 2.1F);
        right_pupil.rotationPointX -= 0.5F;
        if (entity.isSleeping()) {
            right_eye.showModel = false;
            right_pupil.showModel = false;
            left_eye.showModel = false;
            left_pupil.showModel = false;
        } else {
            right_eye.showModel = true;
            right_pupil.showModel = true;
            left_eye.showModel = true;
            left_pupil.showModel = true;
        }

        float walkAmount = (5.0F - flyProgress) * 0.2F;
        float walkSwingAmount = limbSwingAmount * walkAmount;
        progressRotationPrev(body, Math.min(walkSwingAmount, 0.5F), rad(20.0), 0.0F, 0.0F, 0.5F);
        progressRotationPrev(left_foot, Math.min(walkSwingAmount, 0.5F), rad(-20.0), 0.0F, 0.0F, 0.5F);
        progressRotationPrev(right_foot, Math.min(walkSwingAmount, 0.5F), rad(-20.0), 0.0F, 0.0F, 0.5F);
        progressRotationPrev(tail, 5.0F - perchProgress, rad(85.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(body, flyProgress * limbSwingAmount, rad(80.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_wing, flyProgress, rad(-90.0), rad(90.0), 0.0F, 5.0F);
        progressRotationPrev(left_wing, flyProgress, rad(-90.0), rad(-90.0), 0.0F, 5.0F);
        progressRotationPrev(tail, flyProgress, rad(-60.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(head, mouthProgress, rad(-70.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(head, mouthProgress, 0.0F, 0.5F, -0.5F, 5.0F);
        flap(body, walkSpeed, walkDegree * 0.2F, true, 0.0F, 0.0F, limbSwing, walkSwingAmount);
        if (flyProgress > 0.0F) {
            bob(body, flapSpeed * 0.5F, flapDegree * 4.0F, true, ageInTicks, 1.0F);
            swing(right_wing, flapSpeed, flapDegree * 5.0F, true, 0.0F, 0.0F, ageInTicks, 1.0F);
            swing(left_wing, flapSpeed, flapDegree * 5.0F, false, 0.0F, 0.0F, ageInTicks, 1.0F);
        }

        left_foot.rotationPointZ += 2.0F
            * (float) (Math.sin((limbSwing * walkSpeed) - 2.5) * walkSwingAmount * walkDegree
                - (walkSwingAmount * walkDegree));
        right_foot.rotationPointZ += 2.0F
            * (float) (Math.sin(-((limbSwing * walkSpeed)) + 2.5) * walkSwingAmount * walkDegree
                - (walkSwingAmount * walkDegree));
        left_foot.rotationPointY += (float) (Math.sin((limbSwing * walkSpeed) - 2.5) * walkSwingAmount * walkDegree
            - (walkSwingAmount * walkDegree));
        right_foot.rotationPointY += (float) (Math.sin(-((limbSwing * walkSpeed)) + 2.5) * walkSwingAmount * walkDegree
            - (walkSwingAmount * walkDegree));
        if (flyProgress > 0) WingClearance.apply(entity, ageInTicks, 1, left_wing, right_wing);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityPotoo) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                float f = 1.25F;
                right_eye.setScale(f, f, f);
                left_eye.setScale(f, f, f);
                right_eye.setShouldScaleChildren(true);
                left_eye.setShouldScaleChildren(true);
                GL11.glScalef(0.5F, 0.5F, 0.5F);
                GL11.glTranslatef(0.0F, 1.5F, 0.125F);
            }
            root.render(scale);
        } finally {
            GL11.glPopMatrix();
            if (isChild) {
                right_eye.setScale(1.0F, 1.0F, 1.0F);
                left_eye.setScale(1.0F, 1.0F, 1.0F);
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

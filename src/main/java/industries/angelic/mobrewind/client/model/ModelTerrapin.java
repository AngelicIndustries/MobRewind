/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityTerrapin;

/** Alex's Mobs' terrapin model. */
public class ModelTerrapin extends AdvancedEntityModel<EntityTerrapin> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox head;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox shell;
    private final AdvancedModelBox left_arm;
    private final AdvancedModelBox left_hand;
    private final AdvancedModelBox right_arm;
    private final AdvancedModelBox right_hand;
    private final AdvancedModelBox left_leg;
    private final AdvancedModelBox left_foot;
    private final AdvancedModelBox right_leg;
    private final AdvancedModelBox right_foot;

    public ModelTerrapin() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setPos(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setPos(0.0F, -2.0F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 14)
            .addBox(-3.5F, -1.0F, -4.0F, 7.0F, 2.0F, 8.0F, 0.0F, false);
        head = new AdvancedModelBox(this, "head");
        head.setPos(0.0F, -1.3F, -5.0F);
        body.addChild(head);
        head.setTextureOffset(0, 25)
            .addBox(-1.5F, -1.5F, -4.0F, 3.0F, 3.0F, 5.0F, 0.0F, false);
        tail = new AdvancedModelBox(this, "tail");
        tail.setPos(0.0F, 0.5F, 4.0F);
        body.addChild(tail);
        tail.setTextureOffset(28, 26)
            .addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F, 0.0F, false);
        shell = new AdvancedModelBox(this, "shell");
        shell.setPos(0.0F, 0.0F, 0.0F);
        body.addChild(shell);
        shell.setTextureOffset(0, 0)
            .addBox(-4.5F, -3.0F, -5.0F, 9.0F, 3.0F, 10.0F, 0.0F, false);
        left_arm = new AdvancedModelBox(this, "left_arm");
        left_arm.setPos(4.0F, 0.0F, -3.6F);
        body.addChild(left_arm);
        left_arm.setTextureOffset(0, 0)
            .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 3.0F, 2.0F, 0.0F, false);
        left_hand = new AdvancedModelBox(this, "left_hand");
        left_hand.setPos(0.0F, 2.0F, -1.0F);
        left_arm.addChild(left_hand);
        left_hand.setTextureOffset(28, 22)
            .addBox(-1.0F, -0.01F, -2.0F, 3.0F, 0.0F, 3.0F, 0.0F, false);
        right_arm = new AdvancedModelBox(this, "right_arm");
        right_arm.setPos(-4.0F, 0.0F, -3.6F);
        body.addChild(right_arm);
        right_arm.setTextureOffset(0, 0)
            .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 3.0F, 2.0F, 0.0F, true);
        right_hand = new AdvancedModelBox(this, "right_hand");
        right_hand.setPos(0.0F, 2.0F, -1.0F);
        right_arm.addChild(right_hand);
        right_hand.setTextureOffset(28, 22)
            .addBox(-2.0F, 0.0F, -2.0F, 3.0F, 0.0F, 3.0F, 0.0F, true);
        left_leg = new AdvancedModelBox(this, "left_leg");
        left_leg.setPos(4.0F, 0.0F, 4.4F);
        body.addChild(left_leg);
        left_leg.setTextureOffset(17, 25)
            .addBox(-1.0F, -1.0F, -2.0F, 2.0F, 3.0F, 3.0F, 0.0F, false);
        left_foot = new AdvancedModelBox(this, "left_foot");
        left_foot.setPos(0.0F, 2.0F, 0.0F);
        left_leg.addChild(left_foot);
        left_foot.setTextureOffset(23, 14)
            .addBox(-1.0F, -0.01F, -5.0F, 3.0F, 0.0F, 5.0F, 0.0F, false);
        right_leg = new AdvancedModelBox(this, "right_leg");
        right_leg.setPos(-4.0F, 0.0F, 4.4F);
        body.addChild(right_leg);
        right_leg.setTextureOffset(17, 25)
            .addBox(-1.0F, -1.0F, -2.0F, 2.0F, 3.0F, 3.0F, 0.0F, true);
        right_foot = new AdvancedModelBox(this, "right_foot");
        right_foot.setPos(0.0F, 2.0F, 0.0F);
        right_leg.addChild(right_foot);
        right_foot.setTextureOffset(23, 14)
            .addBox(-2.0F, 0.0F, -4.0F, 3.0F, 0.0F, 5.0F, 0.0F, true);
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
            shell,
            head,
            tail,
            left_arm,
            left_foot,
            left_leg,
            left_hand,
            right_arm,
            right_foot,
            right_leg,
            new AdvancedModelBox[] { right_hand });
    }

    @Override
    public void setupAnim(EntityTerrapin entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float walkSpeed = 0.3F;
        float walkDegree = 0.7F;
        float swimSpeed = 0.5F;
        float swimDegree = 0.8F;
        float idleSpeed = 0.15F;
        float idleDegree = 0.7F;
        float spinProgress = entity.prevSpinProgress + (entity.spinProgress - entity.prevSpinProgress) * partialTick;
        float retreatProgress = Math.max(
            spinProgress,
            entity.prevRetreatProgress + (entity.retreatProgress - entity.prevRetreatProgress) * partialTick);
        float swimProgress = (entity.prevSwimProgress + (entity.swimProgress - entity.prevSwimProgress) * partialTick)
            * (5.0F - retreatProgress)
            * 0.2F;
        float standUnderwaterProgress = Math
            .max(0.0F, (1.0F - Math.min(limbSwingAmount * 3.0F, 1.0F)) * swimProgress - retreatProgress);
        float spinDegree = 0.6F;
        progressRotationPrev(left_arm, swimProgress, rad(-20.0), 0.0F, rad(-70.0), 5.0F);
        progressRotationPrev(left_hand, swimProgress, 0.0F, 0.0F, rad(70.0), 5.0F);
        progressRotationPrev(right_arm, swimProgress, rad(-20.0), 0.0F, rad(70.0), 5.0F);
        progressRotationPrev(right_hand, swimProgress, 0.0F, 0.0F, rad(-70.0), 5.0F);
        progressRotationPrev(left_leg, swimProgress, rad(30.0), 0.0F, rad(-70.0), 5.0F);
        progressRotationPrev(left_foot, swimProgress, 0.0F, 0.0F, rad(70.0), 5.0F);
        progressRotationPrev(right_leg, swimProgress, rad(30.0), 0.0F, rad(70.0), 5.0F);
        progressRotationPrev(right_foot, swimProgress, 0.0F, 0.0F, rad(-70.0), 5.0F);
        progressRotationPrev(body, standUnderwaterProgress, rad(-30.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(head, standUnderwaterProgress, rad(30.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, standUnderwaterProgress, rad(30.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(body, standUnderwaterProgress, 0.0F, -1.0F, 0.0F, 5.0F);
        progressPositionPrev(tail, swimProgress, 0.0F, -0.5F, 1.0F, 5.0F);
        progressRotationPrev(left_arm, retreatProgress, 0.0F, 0.0F, rad(-90.0), 5.0F);
        progressRotationPrev(right_arm, retreatProgress, 0.0F, 0.0F, rad(90.0), 5.0F);
        progressRotationPrev(left_leg, retreatProgress, 0.0F, 0.0F, rad(-90.0), 5.0F);
        progressRotationPrev(right_leg, retreatProgress, 0.0F, 0.0F, rad(90.0), 5.0F);
        progressPositionPrev(body, retreatProgress, 0.0F, 1.0F, 0.0F, 5.0F);
        progressPositionPrev(head, retreatProgress, 0.0F, 1.0F, 3.0F, 5.0F);
        progressPositionPrev(tail, retreatProgress, 0.0F, -0.1F, -4.0F, 5.0F);
        progressPositionPrev(left_arm, retreatProgress, -3.0F, -0.1F, 3.0F, 5.0F);
        progressPositionPrev(right_arm, retreatProgress, 3.0F, -0.1F, 3.0F, 5.0F);
        progressPositionPrev(left_leg, retreatProgress, -3.0F, -0.1F, -2.0F, 5.0F);
        progressPositionPrev(right_leg, retreatProgress, 3.0F, -0.1F, -2.0F, 5.0F);
        swing(tail, idleSpeed, idleDegree, true, -2.0F, 0.0F, ageInTicks, 1.0F);
        if (!entity.hasRetreated() && !entity.isSpinning()) {
            ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1.3F, head);
        }

        if (entity.isSpinning()) {
            float timeSpinning = (float) entity.spinCounter + partialTick;
            body.rotateAngleY = timeSpinning * 0.2F * spinProgress * spinDegree;
            entity.clientSpin = body.rotateAngleY;
            bob(body, spinDegree, 1.0F, true, timeSpinning, 0.2F * spinProgress);
        } else {
            float rollDeg = (float) MathHelper.wrapAngleTo180_double(Math.toDegrees(entity.clientSpin));
            body.rotateAngleY = spinProgress * 0.2F * rad(rollDeg);
            if (swimProgress <= 0.0F) {
                flap(body, walkSpeed, walkDegree * 0.5F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
                swing(body, walkSpeed, walkDegree * 0.5F, false, 1.0F, 0.0F, limbSwing, limbSwingAmount);
                flap(head, walkSpeed, walkDegree * -0.5F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
                swing(head, walkSpeed, walkDegree * -0.5F, false, 1.0F, 0.0F, limbSwing, limbSwingAmount);
                flap(tail, walkSpeed, walkDegree * -0.5F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
                swing(tail, walkSpeed, walkDegree * 0.5F, false, 2.0F, 0.0F, limbSwing, limbSwingAmount);
                walk(left_arm, walkSpeed, walkDegree, false, -2.5F, -0.1F, limbSwing, limbSwingAmount);
                walk(right_arm, walkSpeed, walkDegree, true, -2.5F, 0.1F, limbSwing, limbSwingAmount);
                walk(right_leg, walkSpeed, walkDegree, false, -2.5F, 0.1F, limbSwing, limbSwingAmount);
                walk(left_leg, walkSpeed, walkDegree, true, -2.5F, -0.1F, limbSwing, limbSwingAmount);
                left_hand.rotateAngleX -= left_arm.rotateAngleX + body.rotateAngleX;
                left_hand.rotateAngleZ -= body.rotateAngleZ;
                right_hand.rotateAngleX -= right_arm.rotateAngleX + body.rotateAngleX;
                right_hand.rotateAngleZ -= body.rotateAngleZ;
                left_foot.rotateAngleX -= left_leg.rotateAngleX + body.rotateAngleX;
                left_foot.rotateAngleZ -= body.rotateAngleZ;
                right_foot.rotateAngleX -= right_leg.rotateAngleX + body.rotateAngleX;
                right_foot.rotateAngleZ -= body.rotateAngleZ;
                left_arm.rotationPointY += 1.5F
                    * (float) (Math.sin((limbSwing * walkSpeed) - 2.5) * limbSwingAmount * walkDegree
                        - (limbSwingAmount * walkDegree));
                right_arm.rotationPointY += 1.5F
                    * (float) (Math.sin(-((limbSwing * walkSpeed)) + 2.5) * limbSwingAmount * walkDegree
                        - (limbSwingAmount * walkDegree));
                left_leg.rotationPointY += 1.5F
                    * (float) (Math.sin((limbSwing * walkSpeed) - 2.5) * limbSwingAmount * walkDegree
                        - (limbSwingAmount * walkDegree));
                right_leg.rotationPointY += 1.5F
                    * (float) (Math.sin(-((limbSwing * walkSpeed)) + 2.5) * limbSwingAmount * walkDegree
                        - (limbSwingAmount * walkDegree));
            } else {
                flap(tail, walkSpeed, walkDegree * -0.5F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
                flap(body, swimSpeed, swimDegree * 0.2F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
                flap(head, swimSpeed, swimDegree * 0.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
                flap(left_arm, swimSpeed, swimDegree * 0.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
                flap(right_arm, swimSpeed, swimDegree * 0.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
                flap(left_leg, swimSpeed, swimDegree * 0.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
                flap(right_leg, swimSpeed, swimDegree * 0.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
                flap(tail, swimSpeed, swimDegree * -0.2F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
                walk(left_arm, swimSpeed, swimDegree, false, 3.0F, 0.3F, limbSwing, limbSwingAmount);
                walk(right_arm, swimSpeed, swimDegree, false, 3.0F, 0.3F, limbSwing, limbSwingAmount);
                walk(left_leg, swimSpeed, swimDegree, false, 2.0F, 0.3F, limbSwing, limbSwingAmount);
                walk(right_leg, swimSpeed, swimDegree, false, 2.0F, 0.3F, limbSwing, limbSwingAmount);
            }
        }

    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityTerrapin) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                float f = 1.35F;
                head.setScale(f, f, f);
                head.setShouldScaleChildren(true);
                GL11.glScalef(0.5F, 0.5F, 0.5F);
                GL11.glTranslatef(0.0F, 1.5F, 0.0F);
            }
            root.render(scale);
        } finally {
            GL11.glPopMatrix();
            if (isChild) {
                head.setScale(0.9F, 0.9F, 0.9F);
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

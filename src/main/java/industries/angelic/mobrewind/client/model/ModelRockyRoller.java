/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityRockyRoller;

/** Alex's Mobs' rocky roller model: it walks on stubby legs and rolls up into a ball. */
public class ModelRockyRoller extends AdvancedEntityModel<EntityRockyRoller> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox HSpikes_r1;
    private final AdvancedModelBox HSpikes_r2;
    private final AdvancedModelBox VSpikes_r1;
    private final AdvancedModelBox VSpikes_r2;
    private final AdvancedModelBox VSpikes_r3;
    private final AdvancedModelBox VSpikes_r4;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox head;
    private final AdvancedModelBox left_arm;
    private final AdvancedModelBox right_arm;
    private final AdvancedModelBox left_leg;
    private final AdvancedModelBox right_leg;

    public ModelRockyRoller() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -16.0F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 29)
            .addBox(-9.0F, -8.0F, -10.0F, 18.0F, 16.0F, 20.0F, 0.0F, false);
        body.setTextureOffset(64, 85)
            .addBox(0.0F, 1.0F, -13.0F, 15.0F, 0.0F, 28.0F, 0.0F, false);
        body.setTextureOffset(64, 85)
            .addBox(-15.0F, 1.0F, -13.0F, 15.0F, 0.0F, 28.0F, 0.0F, true);
        HSpikes_r1 = new AdvancedModelBox(this, "HSpikes_r1");
        HSpikes_r1.setRotationPoint(-0.5F, -4.0F, 1.0F);
        body.addChild(HSpikes_r1);
        setRotationAngle(HSpikes_r1, 0.0F, 0.0F, 0.0873F);
        HSpikes_r1.setTextureOffset(0, 0)
            .addBox(-14.5F, 0.0F, -14.0F, 15.0F, 0.0F, 28.0F, 0.0F, true);
        HSpikes_r2 = new AdvancedModelBox(this, "HSpikes_r2");
        HSpikes_r2.setRotationPoint(0.5F, -4.0F, 1.0F);
        body.addChild(HSpikes_r2);
        setRotationAngle(HSpikes_r2, 0.0F, 0.0F, -0.0873F);
        HSpikes_r2.setTextureOffset(0, 0)
            .addBox(-0.5F, 0.0F, -14.0F, 15.0F, 0.0F, 28.0F, 0.0F, false);
        VSpikes_r1 = new AdvancedModelBox(this, "VSpikes_r1");
        VSpikes_r1.setRotationPoint(-6.0F, 4.0F, 1.0F);
        body.addChild(VSpikes_r1);
        setRotationAngle(VSpikes_r1, 0.0F, 0.0F, -0.1745F);
        VSpikes_r1.setTextureOffset(1, 69)
            .addBox(0.0F, -18.0F, -14.0F, 0.0F, 18.0F, 28.0F, 0.0F, false);
        VSpikes_r2 = new AdvancedModelBox(this, "VSpikes_r2");
        VSpikes_r2.setRotationPoint(6.0F, 4.0F, 1.0F);
        body.addChild(VSpikes_r2);
        setRotationAngle(VSpikes_r2, 0.0F, 0.0F, 0.1745F);
        VSpikes_r2.setTextureOffset(1, 69)
            .addBox(0.0F, -18.0F, -14.0F, 0.0F, 18.0F, 28.0F, 0.0F, true);
        VSpikes_r3 = new AdvancedModelBox(this, "VSpikes_r3");
        VSpikes_r3.setRotationPoint(-2.0F, 2.0F, 1.0F);
        body.addChild(VSpikes_r3);
        setRotationAngle(VSpikes_r3, 0.0F, 0.0F, -0.0436F);
        VSpikes_r3.setTextureOffset(49, 38)
            .addBox(0.0F, -16.0F, -14.0F, 0.0F, 18.0F, 28.0F, 0.0F, true);
        VSpikes_r4 = new AdvancedModelBox(this, "VSpikes_r4");
        VSpikes_r4.setRotationPoint(2.0F, 2.0F, 1.0F);
        body.addChild(VSpikes_r4);
        setRotationAngle(VSpikes_r4, 0.0F, 0.0F, 0.0436F);
        VSpikes_r4.setTextureOffset(49, 38)
            .addBox(0.0F, -16.0F, -14.0F, 0.0F, 18.0F, 28.0F, 0.0F, false);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, 7.0F, 10.0F);
        body.addChild(tail);
        setRotationAngle(tail, -0.6109F, 0.0F, 0.0F);
        tail.setTextureOffset(59, 0)
            .addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 12.0F, 0.0F, false);
        tail.setTextureOffset(19, 8)
            .addBox(0.0F, -4.0F, 8.0F, 0.0F, 2.0F, 4.0F, 0.0F, false);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, 6.0F, -10.6F);
        body.addChild(head);
        setRotationAngle(head, 0.2618F, 0.0F, 0.0F);
        head.setTextureOffset(0, 0)
            .addBox(-3.0F, -3.0F, -4.0F, 6.0F, 6.0F, 5.0F, 0.0F, false);
        head.setTextureOffset(21, 15)
            .addBox(0.0F, -5.0F, -4.0F, 0.0F, 2.0F, 3.0F, 0.0F, false);
        left_arm = new AdvancedModelBox(this, "left_arm");
        left_arm.setRotationPoint(4.0F, 8.0F, -7.0F);
        body.addChild(left_arm);
        left_arm.setTextureOffset(0, 29)
            .addBox(-1.0F, 0.0F, -1.0F, 3.0F, 5.0F, 3.0F, 0.0F, false);
        left_arm.setTextureOffset(18, 0)
            .addBox(0.0F, 3.0F, 2.0F, 2.0F, 2.0F, 2.0F, 0.0F, false);
        right_arm = new AdvancedModelBox(this, "right_arm");
        right_arm.setRotationPoint(-4.0F, 8.0F, -7.0F);
        body.addChild(right_arm);
        right_arm.setTextureOffset(0, 29)
            .addBox(-2.0F, 0.0F, -1.0F, 3.0F, 5.0F, 3.0F, 0.0F, true);
        right_arm.setTextureOffset(18, 0)
            .addBox(-2.0F, 3.0F, 2.0F, 2.0F, 2.0F, 2.0F, 0.0F, true);
        left_leg = new AdvancedModelBox(this, "left_leg");
        left_leg.setRotationPoint(6.0F, 9.0F, 6.0F);
        body.addChild(left_leg);
        left_leg.setTextureOffset(0, 12)
            .addBox(-3.0F, -1.0F, -3.0F, 5.0F, 8.0F, 5.0F, 0.0F, false);
        right_leg = new AdvancedModelBox(this, "right_leg");
        right_leg.setRotationPoint(-6.0F, 9.0F, 6.0F);
        body.addChild(right_leg);
        right_leg.setTextureOffset(0, 12)
            .addBox(-2.0F, -1.0F, -3.0F, 5.0F, 8.0F, 5.0F, 0.0F, true);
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
            HSpikes_r1,
            HSpikes_r2,
            head,
            VSpikes_r1,
            VSpikes_r2,
            VSpikes_r3,
            VSpikes_r4,
            tail,
            left_arm,
            right_arm,
            left_leg,
            right_leg);
    }

    @Override
    public void setupAnim(EntityRockyRoller entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float rollProgress = entity.prevRollProgress + (entity.rollProgress - entity.prevRollProgress) * partialTick;
        float walkProgress = 5.0F - rollProgress;
        float walkSpeed = 1.2F;
        float walkDegree = 0.8F;
        float idleSpeed = 0.15F;
        float idleDegree = 0.3F;
        float rollDegree = 0.2F;
        float timeRolling = (float) entity.rollCounter + partialTick;
        progressPositionPrev(body, rollProgress, 0.0F, 6.0F, 0.0F, 5.0F);
        progressRotationPrev(left_arm, walkProgress * limbSwingAmount, rad(30.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_arm, walkProgress * limbSwingAmount, rad(30.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, walkProgress * limbSwingAmount, rad(30.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(tail, walkProgress * limbSwingAmount, 0.0F, -1.0F, -1.0F, 5.0F);
        if (entity.isRolling()) {
            body.rotateAngleX = timeRolling * 0.2F * rollProgress * rollDegree;
            entity.clientRoll = body.rotateAngleX;
            bob(body, rollDegree, 10.0F, true, timeRolling, 0.2F * rollProgress);
        } else {
            float rollDeg = (float) MathHelper.wrapAngleTo180_double(Math.toDegrees(entity.clientRoll));
            body.rotateAngleX = rollProgress * 0.2F * rad(rollDeg);
        }

        swing(tail, idleSpeed, idleDegree, false, 1.0F, 0.0F, ageInTicks, 1.0F);
        bob(head, idleSpeed * 0.5F, idleDegree * 1.5F, false, ageInTicks, 1.0F);
        bob(left_arm, idleSpeed * 0.25F, idleDegree * 2.0F, true, ageInTicks, 1.0F);
        bob(right_arm, idleSpeed * 0.25F, idleDegree * 2.0F, true, ageInTicks, 1.0F);
        walk(right_arm, idleSpeed, idleDegree, true, 1.0F, 0.1F, ageInTicks, 1.0F);
        walk(left_arm, idleSpeed, idleDegree, false, 1.0F, -0.1F, ageInTicks, 1.0F);
        walk(right_leg, walkSpeed, walkDegree * 1.25F, false, 0.0F, 0.2F, limbSwing, limbSwingAmount);
        walk(left_leg, walkSpeed, walkDegree * 1.25F, true, 0.0F, 0.2F, limbSwing, limbSwingAmount);
        bob(right_leg, walkSpeed, walkDegree * 3.0F, false, limbSwing, limbSwingAmount);
        bob(left_leg, -walkSpeed, walkDegree * 3.0F, false, limbSwing, limbSwingAmount);
        bob(body, walkSpeed * 0.8F, walkDegree, true, limbSwing, limbSwingAmount * walkProgress * 0.2F);
        walk(tail, walkSpeed, walkDegree * 0.35F, false, 3.0F, 0.0F, limbSwing, limbSwingAmount);
        head.rotateAngleY += ModelLookAngles.yaw(netHeadYaw) / (180F / (float) Math.PI);
        head.rotateAngleX += headPitch / (180F / (float) Math.PI) * 0.5F;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityRockyRoller) entity, limbSwing, limbAmount, age, yaw, pitch);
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

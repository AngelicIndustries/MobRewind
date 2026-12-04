/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;
import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntitySkelewag;

/** Alex's Mobs' skelewag model. */
public class ModelSkelewag extends AdvancedEntityModel<EntitySkelewag> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox head;
    private final AdvancedModelBox flag;
    private final AdvancedModelBox left_fin;
    private final AdvancedModelBox right_fin;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox tail_fin;
    private final ModelAnimator animator;

    public ModelSkelewag() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -9.0F, -3.0F);
        root.addChild(body);
        body.setTextureOffset(17, 11)
            .addBox(-1.0F, -1.0F, -16.0F, 2.0F, 2.0F, 20.0F, 0.0F, false);
        body.setTextureOffset(50, 66)
            .addBox(-0.5F, -16.0F, -15.0F, 1.0F, 15.0F, 2.0F, 0.0F, false);
        body.setTextureOffset(23, 34)
            .addBox(-0.5F, -12.0F, -11.0F, 1.0F, 11.0F, 2.0F, 0.0F, false);
        body.setTextureOffset(19, 6)
            .addBox(-0.5F, -9.0F, -7.0F, 1.0F, 8.0F, 2.0F, 0.0F, false);
        body.setTextureOffset(26, 6)
            .addBox(-0.5F, -7.0F, -3.0F, 1.0F, 6.0F, 2.0F, 0.0F, false);
        body.setTextureOffset(0, 0)
            .addBox(0.0F, -4.0F, 1.0F, 0.0F, 3.0F, 2.0F, 0.0F, false);
        body.setTextureOffset(45, 34)
            .addBox(-2.0F, 1.0F, -12.0F, 4.0F, 6.0F, 10.0F, 0.0F, false);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(-0.5F, 0.0F, -17.0F);
        body.addChild(head);
        head.setTextureOffset(23, 54)
            .addBox(-2.0F, -1.0F, -7.0F, 5.0F, 7.0F, 8.0F, 0.0F, false);
        head.setTextureOffset(50, 51)
            .addBox(-0.5F, -1.0F, -19.0F, 2.0F, 2.0F, 12.0F, 0.0F, false);
        head.setTextureOffset(42, 17)
            .addBox(0.0F, -1.0F, -31.0F, 1.0F, 1.0F, 12.0F, 0.0F, false);
        flag = new AdvancedModelBox(this, "flag");
        flag.setRotationPoint(0.5F, -10.0F, -15.0F);
        body.addChild(flag);
        setRotationAngle(flag, 0.0F, 0.1309F, 0.0F);
        flag.setTextureOffset(0, 0)
            .addBox(0.0F, -5.0F, 0.0F, 0.0F, 12.0F, 18.0F, 0.0F, false);
        left_fin = new AdvancedModelBox(this, "left_fin");
        left_fin.setRotationPoint(2.0F, 7.0F, -10.0F);
        body.addChild(left_fin);
        setRotationAngle(left_fin, 0.0F, 0.0F, 0.7854F);
        left_fin.setTextureOffset(19, 0)
            .addBox(0.0F, 0.0F, -2.0F, 10.0F, 1.0F, 4.0F, 0.0F, false);
        right_fin = new AdvancedModelBox(this, "right_fin");
        right_fin.setRotationPoint(-2.0F, 7.0F, -10.0F);
        body.addChild(right_fin);
        setRotationAngle(right_fin, 0.0F, 0.0F, -0.7854F);
        right_fin.setTextureOffset(19, 0)
            .addBox(-10.0F, 0.0F, -2.0F, 10.0F, 1.0F, 4.0F, 0.0F, true);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, 0.0F, 5.0F);
        body.addChild(tail);
        tail.setTextureOffset(23, 34)
            .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 17.0F, 0.0F, false);
        tail.setTextureOffset(9, 0)
            .addBox(0.0F, -3.0F, 0.0F, 0.0F, 2.0F, 2.0F, 0.0F, false);
        tail.setTextureOffset(57, 17)
            .addBox(0.0F, -2.0F, 4.0F, 0.0F, 1.0F, 10.0F, 0.0F, false);
        tail.setTextureOffset(42, 0)
            .addBox(-2.0F, 1.0F, 2.0F, 4.0F, 5.0F, 11.0F, 0.0F, false);
        tail.setTextureOffset(0, 0)
            .addBox(0.0F, 4.0F, 5.0F, 0.0F, 6.0F, 8.0F, 0.0F, false);
        tail_fin = new AdvancedModelBox(this, "tail_fin");
        tail_fin.setRotationPoint(0.0F, 0.0F, 15.0F);
        tail.addChild(tail_fin);
        tail_fin.setTextureOffset(0, 31)
            .addBox(0.0F, -12.0F, 0.0F, 0.0F, 25.0F, 11.0F, 0.0F, false);
        updateDefaultPose();
        animator = ModelAnimator.create();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, tail, tail_fin, head, left_fin, right_fin, flag);
    }

    @Override
    public void setupAnim(EntitySkelewag entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        animate(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float idleSpeed = 0.2F;
        float idleDegree = 0.3F;
        float swimSpeed = 0.55F;
        float swimDegree = 0.5F;
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float landProgress = entity.prevOnLandProgress
            + (entity.onLandProgress - entity.prevOnLandProgress) * partialTick;
        float fallApartProgress = entity.deathTime > 0 ? ((float) entity.deathTime + partialTick) / 20.0F : 0.0F;
        progressRotationPrev(body, landProgress, 0.0F, 0.0F, rad(-90.0), 5.0F);
        progressPositionPrev(body, landProgress, 0.0F, 3.0F, 6.0F, 5.0F);
        progressPositionPrev(tail, fallApartProgress, 0.0F, 0.0F, 4.0F, 1.0F);
        progressPositionPrev(tail_fin, fallApartProgress, 0.0F, 0.0F, 4.0F, 1.0F);
        progressPositionPrev(right_fin, fallApartProgress, 0.0F, 1.0F, 2.0F, 1.0F);
        progressPositionPrev(left_fin, fallApartProgress, 0.0F, 1.0F, 2.0F, 1.0F);
        progressPositionPrev(head, fallApartProgress, 0.0F, 0.0F, -1.0F, 1.0F);
        progressRotationPrev(right_fin, fallApartProgress, 0.0F, rad(25.0), 0.0F, 1.0F);
        progressRotationPrev(left_fin, fallApartProgress, 0.0F, rad(-25.0), 0.0F, 1.0F);
        AdvancedModelBox[] tailBoxes = new AdvancedModelBox[] { body, tail, tail_fin };
        chainSwing(tailBoxes, idleSpeed, idleDegree * 0.1F, 3.0, ageInTicks, 1.0F);
        bob(body, idleSpeed, idleDegree, false, ageInTicks, 1.0F);
        bob(left_fin, idleSpeed, idleDegree, false, ageInTicks, 1.0F);
        bob(right_fin, idleSpeed, idleDegree, false, ageInTicks, 1.0F);
        swing(flag, idleSpeed, idleDegree * 0.2F, false, 3.0F, 0.05F, ageInTicks, 1.0F);
        chainSwing(tailBoxes, swimSpeed, swimDegree, -2.0, limbSwing, limbSwingAmount);
        swing(head, swimSpeed, swimDegree, true, -0.5F, 0.0F, limbSwing, limbSwingAmount);
        flap(left_fin, swimSpeed, swimDegree, true, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        flap(right_fin, swimSpeed, swimDegree, false, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        bob(left_fin, swimSpeed, -1.5F * swimDegree, false, limbSwing, limbSwingAmount);
        bob(right_fin, swimSpeed, -1.5F * swimDegree, false, limbSwing, limbSwingAmount);
        swing(flag, swimSpeed, swimDegree * 0.6F, false, 2.0F, 0.3F, limbSwing, limbSwingAmount);
        float swimPitch = entity.prevSwimPitch + (entity.getSwimPitch() - entity.prevSwimPitch) * partialTick;
        body.rotateAngleX += swimPitch * ((float) Math.PI / 180F);
        head.rotateAngleX -= swimPitch * 0.5F * ((float) Math.PI / 180F);
    }

    private void animate(IAnimatedEntity entity, float f, float f1, float f2, float f3, float f4) {
        resetToDefaultPose();
        animator.update(entity);
        animator.setAnimation(EntitySkelewag.ANIMATION_STAB);
        animator.startKeyframe(3);
        animator.move(body, 0.0F, 0.0F, 10.0F);
        animator.move(head, 1.0F, 0.0F, -1.0F);
        animator.rotate(body, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(head, rad(10.0), rad(-5.0), 0.0F);
        animator.endKeyframe();
        animator.setStaticKeyframe(2);
        animator.startKeyframe(2);
        animator.move(body, 0.0F, 0.0F, -10.0F);
        animator.rotate(body, 0.0F, 0.0F, rad(-10.0));
        animator.endKeyframe();
        animator.resetKeyframe(3);
        animator.setAnimation(EntitySkelewag.ANIMATION_SLASH);
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 0.0F, 5.0F);
        animator.rotate(body, 0.0F, rad(-40.0), 0.0F);
        animator.rotate(tail, 0.0F, rad(20.0), 0.0F);
        animator.rotate(head, rad(10.0), rad(-10.0), rad(-10.0));
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 0.0F, 5.0F);
        animator.rotate(body, 0.0F, rad(40.0), 0.0F);
        animator.rotate(tail, 0.0F, rad(-20.0), 0.0F);
        animator.rotate(head, rad(-10.0), rad(10.0), rad(10.0));
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 0.0F, 5.0F);
        animator.rotate(body, 0.0F, rad(-40.0), 0.0F);
        animator.rotate(tail, 0.0F, rad(20.0), 0.0F);
        animator.rotate(head, rad(-10.0), rad(-10.0), rad(-10.0));
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 0.0F, 5.0F);
        animator.rotate(body, 0.0F, rad(40.0), 0.0F);
        animator.rotate(tail, 0.0F, rad(-20.0), 0.0F);
        animator.rotate(head, rad(10.0), rad(10.0), rad(10.0));
        animator.endKeyframe();
        animator.resetKeyframe(5);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntitySkelewag) entity, limbSwing, limbAmount, age, yaw, pitch);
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

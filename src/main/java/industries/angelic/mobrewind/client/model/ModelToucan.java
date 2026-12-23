/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityToucan;

/** Alex's Mobs' toucan model. */
public class ModelToucan extends AdvancedEntityModel<EntityToucan> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox tail;
    public final AdvancedModelBox left_wing;
    public final AdvancedModelBox left_wingtip;
    public final AdvancedModelBox right_wing;
    public final AdvancedModelBox right_wingtip;
    public final AdvancedModelBox left_leg;
    public final AdvancedModelBox right_leg;
    public final AdvancedModelBox head;
    public final AdvancedModelBox beak;

    public ModelToucan() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -4.3F, 0.6F);
        root.addChild(body);
        setRotationAngle(body, -0.3491F, 0.0F, 0.0F);
        body.setTextureOffset(0, 0)
            .addBox(-2.0F, -3.0F, -5.0F, 4.0F, 4.0F, 7.0F, 0.0F, false);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, -2.0F, 2.0F);
        body.addChild(tail);
        setRotationAngle(tail, 0.3927F, 0.0F, 0.0F);
        tail.setTextureOffset(18, 7)
            .addBox(-1.5F, -1.0F, 0.0F, 3.0F, 2.0F, 5.0F, 0.0F, false);
        left_wing = new AdvancedModelBox(this, "left_wing");
        left_wing.setRotationPoint(2.0F, -2.0F, -3.0F);
        body.addChild(left_wing);
        setRotationAngle(left_wing, 0.1309F, 0.0F, 0.0F);
        left_wing.setTextureOffset(11, 16)
            .addBox(0.0F, -1.0F, -1.0F, 1.0F, 4.0F, 6.0F, 0.0F, false);
        left_wingtip = new AdvancedModelBox(this, "left_wingtip");
        left_wingtip.setRotationPoint(0.3F, 0.1F, 3.0F);
        left_wing.addChild(left_wingtip);
        left_wingtip.setTextureOffset(20, 21)
            .addBox(0.0F, -1.0F, -1.0F, 0.0F, 3.0F, 6.0F, 0.0F, false);
        right_wing = new AdvancedModelBox(this, "right_wing");
        right_wing.setRotationPoint(-2.0F, -2.0F, -3.0F);
        body.addChild(right_wing);
        setRotationAngle(right_wing, 0.1309F, 0.0F, 0.0F);
        right_wing.setTextureOffset(11, 16)
            .addBox(-1.0F, -1.0F, -1.0F, 1.0F, 4.0F, 6.0F, 0.0F, true);
        right_wingtip = new AdvancedModelBox(this, "right_wingtip");
        right_wingtip.setRotationPoint(-0.3F, 0.1F, 3.0F);
        right_wing.addChild(right_wingtip);
        right_wingtip.setTextureOffset(20, 21)
            .addBox(0.0F, -1.0F, -1.0F, 0.0F, 3.0F, 6.0F, 0.0F, true);
        left_leg = new AdvancedModelBox(this, "left_leg");
        left_leg.setRotationPoint(1.5F, 1.0F, 1.0F);
        body.addChild(left_leg);
        setRotationAngle(left_leg, 0.3491F, 0.0F, 0.0F);
        left_leg.setTextureOffset(0, 0)
            .addBox(-0.5F, 0.0F, -2.0F, 1.0F, 3.0F, 2.0F, 0.0F, false);
        right_leg = new AdvancedModelBox(this, "right_leg");
        right_leg.setRotationPoint(-1.5F, 1.0F, 1.0F);
        body.addChild(right_leg);
        setRotationAngle(right_leg, 0.3491F, 0.0F, 0.0F);
        right_leg.setTextureOffset(0, 0)
            .addBox(-0.5F, 0.0F, -2.0F, 1.0F, 3.0F, 2.0F, 0.0F, true);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, -2.0F, -4.0F);
        body.addChild(head);
        setRotationAngle(head, 0.48F, 0.0F, 0.0F);
        head.setTextureOffset(0, 24)
            .addBox(-1.5F, -4.0F, -2.0F, 3.0F, 5.0F, 3.0F, 0.0F, false);
        beak = new AdvancedModelBox(this, "beak");
        beak.setRotationPoint(0.0F, -4.0F, -1.8F);
        head.addChild(beak);
        beak.setTextureOffset(0, 12)
            .addBox(-1.0F, 0.0F, -6.0F, 2.0F, 3.0F, 6.0F, 0.0F, false);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList
            .of(root, body, tail, left_wing, left_wingtip, right_wing, right_wingtip, right_leg, left_leg, head, beak);
    }

    @Override
    public void setupAnim(EntityToucan entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float flapSpeed = 1.0F;
        float flapDegree = 0.2F;
        float walkSpeed = 1.2F;
        float walkDegree = 0.78F;
        float idleSpeed = 0.1F;
        float idleDegree = 0.1F;
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float flyProgress = entity.prevFlyProgress + (entity.flyProgress - entity.prevFlyProgress) * partialTick;
        float runProgress = Math.max(0.0F, limbSwingAmount * 5.0F - flyProgress);
        float biteProgress = entity.prevPeckProgress + (entity.peckProgress - entity.prevPeckProgress) * partialTick;
        progressRotationPrev(head, biteProgress, rad(90.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(body, biteProgress, rad(-15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_leg, biteProgress, rad(15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_leg, biteProgress, rad(15.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(head, biteProgress, 0.0F, 1.0F, -2.0F, 5.0F);
        progressPositionPrev(left_leg, biteProgress, 0.0F, -0.15F, 0.0F, 5.0F);
        progressPositionPrev(right_leg, biteProgress, 0.0F, -0.15F, 0.0F, 5.0F);
        progressRotationPrev(head, runProgress, rad(-20.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(body, runProgress, rad(15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_leg, runProgress, rad(-15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_leg, runProgress, rad(-15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(body, flyProgress, rad(20.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(head, flyProgress, rad(-15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_leg, flyProgress, rad(55.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, flyProgress, rad(-15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_leg, flyProgress, rad(55.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_wing, flyProgress, rad(-90.0), 0.0F, rad(90.0), 5.0F);
        progressRotationPrev(left_wing, flyProgress, rad(-90.0), 0.0F, rad(-90.0), 5.0F);
        progressPositionPrev(right_wing, flyProgress, 0.0F, 0.0F, 2.0F, 5.0F);
        progressPositionPrev(left_wing, flyProgress, 0.0F, 0.0F, 2.0F, 5.0F);
        progressPositionPrev(right_wingtip, flyProgress, 0.0F, 0.0F, 2.0F, 5.0F);
        progressPositionPrev(left_wingtip, flyProgress, 0.0F, 0.0F, 2.0F, 5.0F);
        progressRotationPrev(left_wingtip, flyProgress, rad(10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_wingtip, flyProgress, rad(10.0), 0.0F, 0.0F, 5.0F);
        if (flyProgress > 0.0F) {
            flap(right_wing, flapSpeed, flapDegree * 5.0F, true, 0.0F, 0.0F, ageInTicks, 1.0F);
            flap(left_wing, flapSpeed, flapDegree * 5.0F, false, 0.0F, 0.0F, ageInTicks, 1.0F);
            swing(right_wingtip, flapSpeed, flapDegree * 0.5F, false, 0.0F, 0.0F, ageInTicks, 1.0F);
            swing(left_wingtip, flapSpeed, flapDegree * 0.5F, true, 0.0F, 0.0F, ageInTicks, 1.0F);
            bob(body, flapSpeed * 0.5F, flapDegree * 12.0F, true, ageInTicks, 1.0F);
            walk(head, flapSpeed, flapDegree * 0.2F, true, 2.0F, -0.1F, ageInTicks, 1.0F);
        } else {
            walk(head, idleSpeed * 0.7F, idleDegree, false, 1.0F, 0.05F, ageInTicks, 1.0F);
            walk(tail, idleSpeed * 0.7F, idleDegree, false, -1.0F, 0.05F, ageInTicks, 1.0F);
            bob(body, walkSpeed * 1.0F, walkDegree * 1.3F, true, limbSwing, limbSwingAmount);
            walk(right_leg, walkSpeed, walkDegree * 1.85F, false, 0.0F, 0.2F, limbSwing, limbSwingAmount);
            walk(left_leg, walkSpeed, walkDegree * 1.85F, true, 0.0F, 0.2F, limbSwing, limbSwingAmount);
            walk(head, walkSpeed, walkDegree * 0.4F, false, 2.0F, -0.01F, limbSwing, limbSwingAmount);
            swing(tail, walkSpeed, walkDegree * 0.5F, false, 1.0F, 0.0F, limbSwing, limbSwingAmount);
        }

        ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1.0F, head);
        if (flyProgress > 0) WingClearance.apply(entity, ageInTicks, .9F, left_wing, right_wing);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityToucan) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                float f = 1.24F;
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

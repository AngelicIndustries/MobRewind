/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntitySeagull;

/** Alex's Mobs' seagull model. */
public class ModelSeagull extends AdvancedEntityModel<EntitySeagull> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox tail;
    public final AdvancedModelBox head;
    public final AdvancedModelBox beak;
    public final AdvancedModelBox left_wing;
    public final AdvancedModelBox left_wingtip;
    public final AdvancedModelBox left_wingtip_r1;
    public final AdvancedModelBox right_wing;
    public final AdvancedModelBox right_wingtip;
    public final AdvancedModelBox right_wingtip_r1;
    public final AdvancedModelBox left_leg;
    public final AdvancedModelBox right_leg;

    public ModelSeagull() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setPos(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setPos(0.0F, -6.6F, -0.5F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.5F, -4.5F, 4.0F, 5.0F, 9.0F, 0.0F, false);
        tail = new AdvancedModelBox(this, "tail");
        tail.setPos(0.0F, -1.5F, 4.5F);
        body.addChild(tail);
        setRotationAngle(tail, -0.3927F, 0.0F, 0.0F);
        tail.setTextureOffset(18, 0)
            .addBox(-1.5F, 0.0F, 0.0F, 3.0F, 2.0F, 5.0F, 0.0F, false);
        head = new AdvancedModelBox(this, "head");
        head.setPos(0.0F, -0.5F, -4.0F);
        body.addChild(head);
        head.setTextureOffset(16, 26)
            .addBox(-1.5F, -6.0F, -1.5F, 3.0F, 8.0F, 3.0F, 0.0F, false);
        beak = new AdvancedModelBox(this, "beak");
        beak.setPos(0.0F, -4.0F, -1.5F);
        head.addChild(beak);
        beak.setTextureOffset(11, 15)
            .addBox(-1.0F, -1.0F, -4.0F, 2.0F, 2.0F, 4.0F, 0.0F, false);
        left_wing = new AdvancedModelBox(this, "left_wing");
        left_wing.setPos(2.0F, -1.5F, -2.5F);
        body.addChild(left_wing);
        left_wing.setTextureOffset(0, 15)
            .addBox(0.0F, -1.0F, -1.0F, 1.0F, 4.0F, 8.0F, 0.0F, false);
        left_wingtip = new AdvancedModelBox(this, "left_wingtip");
        left_wingtip.setPos(1.5F, 0.0F, 8.0F);
        left_wing.addChild(left_wingtip);
        left_wingtip_r1 = new AdvancedModelBox(this, "left_wingtip_r1");
        left_wingtip_r1.setPos(-1.0F, 1.0F, -3.0F);
        left_wingtip.addChild(left_wingtip_r1);
        setRotationAngle(left_wingtip_r1, 0.2182F, 0.0F, 0.0F);
        left_wingtip_r1.setTextureOffset(19, 15)
            .addBox(0.0F, -1.5F, 0.0F, 0.0F, 3.0F, 7.0F, 0.0F, false);
        right_wing = new AdvancedModelBox(this, "right_wing");
        right_wing.setPos(-2.0F, -1.5F, -2.5F);
        body.addChild(right_wing);
        right_wing.setTextureOffset(0, 15)
            .addBox(-1.0F, -1.0F, -1.0F, 1.0F, 4.0F, 8.0F, 0.0F, true);
        right_wingtip = new AdvancedModelBox(this, "right_wingtip");
        right_wingtip.setPos(-1.5F, 0.0F, 8.0F);
        right_wing.addChild(right_wingtip);
        right_wingtip_r1 = new AdvancedModelBox(this, "right_wingtip_r1");
        right_wingtip_r1.setPos(1.0F, 1.0F, -3.0F);
        right_wingtip.addChild(right_wingtip_r1);
        setRotationAngle(right_wingtip_r1, 0.2182F, 0.0F, 0.0F);
        right_wingtip_r1.setTextureOffset(19, 15)
            .addBox(0.0F, -1.5F, 0.0F, 0.0F, 3.0F, 7.0F, 0.0F, true);
        left_leg = new AdvancedModelBox(this, "left_leg");
        left_leg.setPos(1.0F, 2.5F, 2.0F);
        body.addChild(left_leg);
        left_leg.setTextureOffset(27, 8)
            .addBox(-1.0F, 0.0F, -3.0F, 3.0F, 4.0F, 3.0F, 0.0F, false);
        right_leg = new AdvancedModelBox(this, "right_leg");
        right_leg.setPos(-1.0F, 2.5F, 2.0F);
        body.addChild(right_leg);
        right_leg.setTextureOffset(27, 8)
            .addBox(-2.0F, 0.0F, -3.0F, 3.0F, 4.0F, 3.0F, 0.0F, true);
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
            left_wingtip,
            left_wingtip_r1,
            right_wing,
            right_wingtip,
            right_wingtip_r1,
            right_leg,
            left_leg,
            head,
            new AdvancedModelBox[] { beak });
    }

    @Override
    public void setupAnim(EntitySeagull entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float flapSpeed = 0.6F;
        float flapDegree = 0.2F;
        float walkSpeed = 0.8F;
        float walkDegree = 0.6F;
        float idleSpeed = 0.1F;
        float idleDegree = 0.1F;
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float flyProgress = entity.prevFlyProgress + (entity.flyProgress - entity.prevFlyProgress) * partialTick;
        float groundProgress = 5.0F - flyProgress;
        float flapAmount = (entity.prevFlapAmount + (entity.flapAmount - entity.prevFlapAmount) * partialTick)
            * flyProgress
            * 0.2F;
        float biteProgress = entity.prevAttackProgress
            + (entity.attackProgress - entity.prevAttackProgress) * partialTick;
        float sitProgress = entity.prevSitProgress + (entity.sitProgress - entity.prevSitProgress) * partialTick;
        progressPositionPrev(body, sitProgress, 0.0F, 4.0F, 0.0F, 5.0F);
        progressPositionPrev(right_leg, sitProgress, 0.0F, -4.0F, 0.0F, 5.0F);
        progressPositionPrev(left_leg, sitProgress, 0.0F, -4.0F, 0.0F, 5.0F);
        progressRotationPrev(head, biteProgress, rad(60.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(head, flyProgress, 0.0F, 1.0F, -1.0F, 5.0F);
        progressRotationPrev(left_leg, flyProgress, rad(85.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_leg, flyProgress, rad(85.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_wing, flyProgress, rad(-90.0), 0.0F, rad(90.0), 5.0F);
        progressRotationPrev(left_wing, flyProgress, rad(-90.0), 0.0F, rad(-90.0), 5.0F);
        progressPositionPrev(right_wing, flyProgress, -1.0F, 0.0F, 2.0F, 5.0F);
        progressPositionPrev(left_wing, flyProgress, 1.0F, 0.0F, 2.0F, 5.0F);
        progressPositionPrev(right_wingtip, flyProgress, 0.0F, 0.0F, 2.0F, 5.0F);
        progressPositionPrev(left_wingtip, flyProgress, 0.0F, 0.0F, 2.0F, 5.0F);
        progressRotationPrev(left_wingtip, flyProgress, rad(-10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_wingtip, flyProgress, rad(-10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, flyProgress, rad(20.0), 0.0F, 0.0F, 5.0F);
        if (flyProgress > 0.0F) {
            flap(left_wing, flapSpeed, flapDegree * 5.0F, true, 0.0F, 0.0F, ageInTicks, flapAmount);
            flap(right_wing, flapSpeed, flapDegree * 5.0F, false, 0.0F, 0.0F, ageInTicks, flapAmount);
            bob(body, flapSpeed * 0.5F, flapDegree * 10.0F, true, ageInTicks, flapAmount);
            walk(head, flapSpeed, flapDegree * 0.4F, true, 2.0F, -0.1F, ageInTicks, 1.0F);
            walk(tail, flapSpeed, flapDegree * 0.6F, true, 3.0F, 0.1F, ageInTicks, 1.0F);
            walk(right_leg, flapSpeed, flapDegree * 0.5F, false, 0.0F, -0.2F, ageInTicks, 1.0F);
            walk(left_leg, flapSpeed, flapDegree * 0.5F, true, 0.0F, 0.2F, ageInTicks, 1.0F);
        } else {
            bob(body, walkSpeed * 1.0F, walkDegree * 1.3F, true, limbSwing, limbSwingAmount);
            walk(right_leg, walkSpeed, walkDegree * 1.85F, false, 0.0F, 0.2F, limbSwing, limbSwingAmount);
            walk(left_leg, walkSpeed, walkDegree * 1.85F, true, 0.0F, 0.2F, limbSwing, limbSwingAmount);
            walk(head, walkSpeed, walkDegree * 0.4F, false, 2.0F, -0.01F, limbSwing, limbSwingAmount);
            flap(tail, walkSpeed, walkDegree * 0.5F, false, 1.0F, 0.0F, limbSwing, limbSwingAmount);
        }

        swing(tail, idleSpeed, idleDegree, false, 1.0F, 0.0F, ageInTicks, 1.0F);
        bob(head, idleSpeed * 0.5F, idleDegree * 1.5F, true, ageInTicks, 1.0F);
        head.rotateAngleY = (float) (head.rotateAngleY
            + Math.toRadians(entity.getFlightLookYaw()) * flyProgress * 0.2F);
        head.rotateAngleY += netHeadYaw / (180F / (float) Math.PI) * groundProgress * 0.2F;
        head.rotateAngleX += headPitch / (180F / (float) Math.PI) * groundProgress * 0.2F;
        if (flyProgress > 0) WingClearance.apply(entity, ageInTicks, 1, left_wing, right_wing);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntitySeagull) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                float f = 1.45F;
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

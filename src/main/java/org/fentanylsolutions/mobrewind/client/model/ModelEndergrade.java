/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.entity.Entity;

import org.fentanylsolutions.mobrewind.common.entity.EntityEndergrade;
import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

public class ModelEndergrade extends AdvancedEntityModel<EntityEndergrade> {

    private float partialTick;
    private final AdvancedModelBox root;
    private final AdvancedModelBox bodymain;
    private final AdvancedModelBox legbackL;
    private final AdvancedModelBox legbackR;
    private final AdvancedModelBox legmidL;
    private final AdvancedModelBox legmidR;
    private final AdvancedModelBox bodyfront;
    private final AdvancedModelBox head;
    private final AdvancedModelBox mouth;
    private final AdvancedModelBox legfrontL;
    private final AdvancedModelBox legfrontR;
    private final AdvancedModelBox tail;

    public ModelEndergrade() {
        texWidth = 64;
        texHeight = 64;

        root = new AdvancedModelBox(this, "root");
        root.setPos(0.0F, 24.0F, 0.0F);

        bodymain = new AdvancedModelBox(this, "bodymain");
        bodymain.setPos(0.0F, -9.0F, -1.0F);
        root.addChild(bodymain);
        bodymain.setTextureOffset(0, 0)
            .addBox(-4.5F, -3.5F, 0.0F, 9.0F, 9.0F, 10.0F, 0.0F, false);

        legbackL = new AdvancedModelBox(this, "legbackL");
        legbackL.setPos(3.5F, 3.5F, 7.0F);
        bodymain.addChild(legbackL);
        legbackL.setTextureOffset(11, 45)
            .addBox(-1.5F, -1.5F, -2.0F, 3.0F, 7.0F, 4.0F, 0.0F, false);

        legbackR = new AdvancedModelBox(this, "legbackR");
        legbackR.setPos(-3.5F, 3.5F, 7.0F);
        bodymain.addChild(legbackR);
        legbackR.setTextureOffset(11, 45)
            .addBox(-1.5F, -1.5F, -2.0F, 3.0F, 7.0F, 4.0F, 0.0F, true);

        legmidL = new AdvancedModelBox(this, "legmidL");
        legmidL.setPos(3.5F, 3.5F, 1.0F);
        bodymain.addChild(legmidL);
        legmidL.setTextureOffset(39, 0)
            .addBox(-1.5F, -1.5F, -2.0F, 3.0F, 7.0F, 4.0F, 0.0F, false);

        legmidR = new AdvancedModelBox(this, "legmidR");
        legmidR.setPos(-3.5F, 3.5F, 1.0F);
        bodymain.addChild(legmidR);
        legmidR.setTextureOffset(39, 0)
            .addBox(-1.5F, -1.5F, -2.0F, 3.0F, 7.0F, 4.0F, 0.0F, true);

        bodyfront = new AdvancedModelBox(this, "bodyfront");
        bodyfront.setPos(0.0F, 0.5F, 0.0F);
        bodymain.addChild(bodyfront);
        bodyfront.setTextureOffset(25, 29)
            .addBox(-4.0F, -3.5F, -8.0F, 8.0F, 8.0F, 8.0F, 0.0F, false);

        head = new AdvancedModelBox(this, "head");
        head.setPos(0.0F, -0.5F, -8.0F);
        bodyfront.addChild(head);
        head.setTextureOffset(35, 16)
            .addBox(-3.0F, -2.0F, -4.0F, 6.0F, 6.0F, 4.0F, 0.0F, false);

        mouth = new AdvancedModelBox(this, "mouth");
        mouth.setPos(0.0F, 1.5F, -4.5F);
        head.addChild(mouth);
        mouth.setTextureOffset(26, 46)
            .addBox(-1.5F, -1.5F, -2.5F, 3.0F, 3.0F, 3.0F, 0.0F, false);

        legfrontL = new AdvancedModelBox(this, "legfrontL");
        legfrontL.setPos(3.5F, 3.0F, -5.0F);
        bodyfront.addChild(legfrontL);
        legfrontL.setTextureOffset(0, 37)
            .addBox(-1.5F, -1.5F, -2.0F, 3.0F, 7.0F, 4.0F, 0.0F, false);

        legfrontR = new AdvancedModelBox(this, "legfrontR");
        legfrontR.setPos(-3.5F, 3.0F, -5.0F);
        bodyfront.addChild(legfrontR);
        legfrontR.setTextureOffset(0, 37)
            .addBox(-1.5F, -1.5F, -2.0F, 3.0F, 7.0F, 4.0F, 0.0F, true);

        tail = new AdvancedModelBox(this, "tail");
        tail.setPos(0.5F, -1.0F, 9.9F);
        bodymain.addChild(tail);
        setRotationAngle(tail, -0.1745F, 0.0F, 0.0F);
        tail.setTextureOffset(0, 20)
            .addBox(-4.0F, -1.5F, -2.4F, 7.0F, 7.0F, 9.0F, 0.0F, false);
        this.updateDefaultPose();
    }

    @Override
    public void prepareMobModel(EntityEndergrade entity, float limb, float amount, float partial) {
        partialTick = partial;
    }

    @Override
    public void render(Entity entity, float limb, float amount, float age, float yaw, float pitch, float scale) {
        setRotationAngles(limb, amount, age, yaw, pitch, scale, entity);
        GL11.glPushMatrix();
        try {
            if (((EntityEndergrade) entity).isChild()) {
                head.setScale(1.75F, 1.75F, 1.75F);
                head.setShouldScaleChildren(true);
                GL11.glScalef(.35F, .35F, .35F);
                GL11.glTranslatef(0, 2.75F, .125F);
            }
            root.render(scale);
        } finally {
            head.setScale(1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    @Override
    public void setRotationAngles(float limb, float amount, float age, float yaw, float pitch, float scale,
        Entity entity) {
        setupAnim((EntityEndergrade) entity, limb, amount, age, yaw, pitch);
    }

    @Override
    public void setupAnim(EntityEndergrade entityIn, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        this.resetToDefaultPose();
        AdvancedModelBox[] bodyParts = new AdvancedModelBox[] { bodyfront, bodymain, tail };
        AdvancedModelBox[] legPartsRight = new AdvancedModelBox[] { legfrontR, legmidR, legbackR };
        AdvancedModelBox[] legPartsLeft = new AdvancedModelBox[] { legfrontL, legmidL, legbackL };
        float walkSpeed = 1.7F;
        float walkDegree = 0.7F;
        float birdPitch = entityIn.prevTartigradePitch
            + (entityIn.tartigradePitch - entityIn.prevTartigradePitch) * partialTick;
        float biteProgress = entityIn.prevBiteProgress
            + (entityIn.biteProgress - entityIn.prevBiteProgress) * partialTick;
        this.mouth.setScale(1, 1, 1 + biteProgress * 0.4F);
        this.bodymain.rotateAngleX += birdPitch * ((float) Math.PI / 180F);
        this.mouth.rotationPointZ = -3 - biteProgress * 0.2F;
        this.chainWave(bodyParts, walkSpeed, walkDegree * 0.3F, -1, limbSwing, limbSwingAmount);
        this.chainWave(legPartsRight, walkSpeed, walkDegree, -1, limbSwing, limbSwingAmount);
        this.chainWave(legPartsLeft, walkSpeed, walkDegree, -1, limbSwing, limbSwingAmount);
        this.chainFlap(legPartsRight, walkSpeed, walkDegree, 3, limbSwing, limbSwingAmount);
        this.chainFlap(legPartsLeft, walkSpeed, -walkDegree, 3, limbSwing, limbSwingAmount);
        this.swing(tail, walkSpeed, walkDegree * 0.5F, false, 0f, 0f, limbSwing, limbSwingAmount);
        entityIn.traceModelPitch(birdPitch, bodymain.rotateAngleX, partialTick);
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(
            root,
            bodymain,
            legbackL,
            legbackR,
            legfrontL,
            legfrontR,
            legmidL,
            legmidR,
            bodyfront,
            head,
            mouth,
            tail);
    }

    public void setRotationAngle(AdvancedModelBox advancedModelBox, float x, float y, float z) {
        advancedModelBox.rotateAngleX = x;
        advancedModelBox.rotateAngleY = y;
        advancedModelBox.rotateAngleZ = z;
    }
}

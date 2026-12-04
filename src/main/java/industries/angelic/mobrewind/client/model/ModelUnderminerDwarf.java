/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

/**
 * Alex's Mobs' underminer dwarf: a stout bearded ghost in a mining helmet. It walks, looks about and swings its
 * pickaxe as a humanoid does; Alex's Mobs runs modern's humanoid poses on it, of which these are the ones it uses.
 */
public class ModelUnderminerDwarf extends AdvancedEntityModel<Entity> {

    private final AdvancedModelBox body;
    private final AdvancedModelBox head;
    private final AdvancedModelBox helmet;
    private final AdvancedModelBox beard;
    private final AdvancedModelBox leftArm;
    public final AdvancedModelBox rightArm;
    private final AdvancedModelBox leftLeg;
    private final AdvancedModelBox rightLeg;
    /** Whether it holds something in its right hand, which it then carries forward a little. */
    public boolean holding;

    public ModelUnderminerDwarf() {
        texWidth = 128;
        texHeight = 128;
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0, 12, 0);
        body.setTextureOffset(0, 36)
            .addBox(-5, -10, -3, 10, 11, 6, 0, false);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0, -10.02F, 0);
        body.addChild(head);
        head.setTextureOffset(30, 24)
            .addBox(-5, -8, -5, 10, 8, 9, 0, false);
        head.setTextureOffset(0, 15)
            .addBox(-5, -8, -5, 10, 8, 9, .1F, false);
        helmet = new AdvancedModelBox(this, "helmet");
        helmet.setRotationPoint(0, 0, 0);
        head.addChild(helmet);
        helmet.setTextureOffset(0, 0)
            .addBox(-6, -10, -5.5F, 12, 4, 10, .1F, false);
        beard = new AdvancedModelBox(this, "beard");
        beard.setRotationPoint(0, .1F, -4.1F);
        head.addChild(beard);
        beard.setTextureOffset(0, 54)
            .addBox(-5, 0, -1, 10, 9, 2, 0, false);
        leftArm = new AdvancedModelBox(this, "leftArm");
        leftArm.setRotationPoint(7, -9, 0);
        body.addChild(leftArm);
        leftArm.setTextureOffset(45, 0)
            .addBox(-2, -1, -2.5F, 4, 13, 5, 0, false);
        rightArm = new AdvancedModelBox(this, "rightArm");
        rightArm.setRotationPoint(-7, -9, 0);
        body.addChild(rightArm);
        rightArm.setTextureOffset(45, 0)
            .addBox(-2, -1, -2.5F, 4, 13, 5, 0, true);
        leftLeg = new AdvancedModelBox(this, "leftLeg");
        leftLeg.setRotationPoint(2, 2, 0);
        body.addChild(leftLeg);
        leftLeg.setTextureOffset(33, 42)
            .addBox(-2, -1, -3, 5, 11, 6, 0, false);
        rightLeg = new AdvancedModelBox(this, "rightLeg");
        rightLeg.setRotationPoint(-2, 2, 0);
        body.addChild(rightLeg);
        rightLeg.setTextureOffset(33, 42)
            .addBox(-3, -1, -3, 5, 11, 6, 0, true);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(body);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(body, head, beard, helmet, rightLeg, leftLeg, rightArm, leftArm);
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch) {
        resetToDefaultPose();
        head.rotateAngleY = ModelLookAngles.yaw(netHeadYaw) * ((float) Math.PI / 180F);
        head.rotateAngleX = headPitch * ((float) Math.PI / 180F);
        rightArm.rotateAngleX = MathHelper.cos(limbSwing * .6662F + (float) Math.PI) * limbSwingAmount;
        leftArm.rotateAngleX = MathHelper.cos(limbSwing * .6662F) * limbSwingAmount;
        rightLeg.rotateAngleX = MathHelper.cos(limbSwing * .6662F) * 1.4F * limbSwingAmount;
        leftLeg.rotateAngleX = MathHelper.cos(limbSwing * .6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
        if (holding) rightArm.rotateAngleX = rightArm.rotateAngleX * .5F - (float) Math.PI / 10F;
        // Modern's attack swing: the body twists and the arm comes down over the shoulder.
        float swing = onGround;
        if (swing > 0) {
            body.rotateAngleY = MathHelper.sin(MathHelper.sqrt_float(swing) * (float) Math.PI * 2) * .2F;
            float eased = 1 - swing;
            eased *= eased;
            eased *= eased;
            eased = 1 - eased;
            float down = MathHelper.sin(eased * (float) Math.PI),
                lift = MathHelper.sin(swing * (float) Math.PI) * -(head.rotateAngleX - .7F) * .75F;
            rightArm.rotateAngleX -= down * 1.2F + lift;
            rightArm.rotateAngleZ += MathHelper.sin(swing * (float) Math.PI) * -.4F;
        }
        rightArm.rotateAngleZ += MathHelper.cos(ageInTicks * .09F) * .05F + .05F;
        leftArm.rotateAngleZ -= MathHelper.cos(ageInTicks * .09F) * .05F + .05F;
        rightArm.rotateAngleX += MathHelper.sin(ageInTicks * .067F) * .05F;
        leftArm.rotateAngleX -= MathHelper.sin(ageInTicks * .067F) * .05F;
    }
}

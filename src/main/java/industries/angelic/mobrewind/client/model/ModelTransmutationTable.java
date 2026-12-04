/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

/**
 * Alex's Mobs' transmutation table: an obsidian base under a spinning nether star and a pulsing portal, held up by two
 * farseer arms that sway.
 */
public class ModelTransmutationTable extends AdvancedEntityModel<Entity> {

    private final AdvancedModelBox base;
    private final AdvancedModelBox star;
    private final AdvancedModelBox portal;
    private final AdvancedModelBox leftArm;
    private final AdvancedModelBox leftElbow;
    private final AdvancedModelBox leftHand;
    private final AdvancedModelBox rightArm;
    private final AdvancedModelBox rightElbow;
    private final AdvancedModelBox rightHand;

    /** {@code scale} grows every box, for an overlay drawn just over the table. */
    public ModelTransmutationTable(float scale) {
        texWidth = 64;
        texHeight = 64;
        base = new AdvancedModelBox(this, "base");
        base.setRotationPoint(0.0F, 24.0F, 0.0F);
        base.setTextureOffset(0, 0)
            .addBox(-7.0F, -5.0F, -7.0F, 14.0F, 5.0F, 14.0F, scale, false);
        star = new AdvancedModelBox(this, "star");
        star.setRotationPoint(0.0F, -12.5F, 0.0F);
        base.addChild(star);
        star.setTextureOffset(0, 20)
            .addBox(-2.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F, scale, false);
        portal = new AdvancedModelBox(this, "portal");
        portal.setRotationPoint(0.0F, -12.5F, 0.0F);
        base.addChild(portal);
        portal.setTextureOffset(21, 20)
            .addBox(-4.1F, -4.5F, 0.0F, 9.0F, 9.0F, 0.0F, scale, false);
        leftArm = new AdvancedModelBox(this, "leftArm");
        leftArm.setRotationPoint(6.6F, -3.3F, 0.0F);
        base.addChild(leftArm);
        setRotationAngle(leftArm, 0.0F, 0.0F, 0.3054F);
        leftArm.setTextureOffset(13, 39)
            .addBox(-1.0F, -6.0F, -1.0F, 2.0F, 7.0F, 2.0F, scale, false);
        leftElbow = new AdvancedModelBox(this, "leftElbow");
        leftElbow.setRotationPoint(-1.0F, -6.0F, 0.0F);
        leftArm.addChild(leftElbow);
        setRotationAngle(leftElbow, 0.0F, 0.0F, 0.4363F);
        leftElbow.setTextureOffset(0, 36)
            .addBox(-3.0F, -2.0F, -1.0F, 5.0F, 2.0F, 2.0F, scale - 0.1F, false);
        leftHand = new AdvancedModelBox(this, "leftHand");
        leftHand.setRotationPoint(-3.8F, -0.8F, 0.0F);
        leftElbow.addChild(leftHand);
        setRotationAngle(leftHand, 0.0F, 0.0F, -0.7418F);
        leftHand.setTextureOffset(31, 39)
            .addBox(-1.0F, -3.0F, -1.0F, 2.0F, 6.0F, 2.0F, scale, false);
        leftHand.setTextureOffset(32, 30)
            .addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 6.0F, scale, false);
        rightArm = new AdvancedModelBox(this, "rightArm");
        rightArm.setRotationPoint(-6.6F, -3.3F, 0.0F);
        base.addChild(rightArm);
        setRotationAngle(rightArm, 0.0F, 0.0F, -0.3054F);
        rightArm.setTextureOffset(13, 39)
            .addBox(-1.0F, -6.0F, -1.0F, 2.0F, 7.0F, 2.0F, scale, true);
        rightElbow = new AdvancedModelBox(this, "rightElbow");
        rightElbow.setRotationPoint(1.0F, -6.0F, 0.0F);
        rightArm.addChild(rightElbow);
        setRotationAngle(rightElbow, 0.0F, 0.0F, -0.4363F);
        rightElbow.setTextureOffset(0, 36)
            .addBox(-2.0F, -2.0F, -1.0F, 5.0F, 2.0F, 2.0F, scale - 0.1F, true);
        rightHand = new AdvancedModelBox(this, "rightHand");
        rightHand.setRotationPoint(3.8F, -0.8F, 0.0F);
        rightElbow.addChild(rightHand);
        setRotationAngle(rightHand, 0.0F, 0.0F, 0.7418F);
        rightHand.setTextureOffset(31, 39)
            .addBox(-1.0F, -3.0F, -1.0F, 2.0F, 6.0F, 2.0F, scale, true);
        rightHand.setTextureOffset(32, 30)
            .addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 6.0F, scale, true);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(base);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(base, star, portal, leftArm, rightArm, leftElbow, rightElbow, leftHand, rightHand);
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch) {
        resetToDefaultPose();
    }

    /** Its arms sway, its star spins and bobs, and its portal pulses, {@code age} ticks in. */
    public void animate(float age) {
        resetToDefaultPose();
        flap(leftArm, 0.5F, 0.2F, false, 0.0F, 0.1F, age, 1.0F);
        flap(rightArm, 0.5F, -0.2F, false, 0.0F, -0.1F, age, 1.0F);
        flap(leftElbow, 0.5F, 0.1F, true, 1.0F, 0.0F, age, 1.0F);
        flap(rightElbow, 0.5F, -0.1F, true, 1.0F, 0.0F, age, 1.0F);
        flap(leftHand, 0.5F, 0.1F, true, -1.0F, 0.0F, age, 1.0F);
        flap(rightHand, 0.5F, -0.1F, true, -1.0F, 0.0F, age, 1.0F);
        flap(portal, 0.5F, -0.1F, true, -3.0F, 0.0F, age, 1.0F);
        bob(star, 0.25F, 1.0F, false, age, 1.0F);
        bob(portal, 0.25F, 1.0F, false, age, 1.0F);
        portal.setScale(
            0.35F * (float) Math.sin(age * 0.5F + 1.0F) + 1.35F,
            0.1F * (float) Math.cos(age * 0.5F + 1.0F) + 1.1F,
            1.0F);
        star.rotateAngleY = age * 0.1F;
    }

    public void renderPose(float scale) {
        base.render(scale);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        base.render(scale);
    }

    private static void setRotationAngle(AdvancedModelBox box, float x, float y, float z) {
        box.rotateAngleX = x;
        box.rotateAngleY = y;
        box.rotateAngleZ = z;
    }
}

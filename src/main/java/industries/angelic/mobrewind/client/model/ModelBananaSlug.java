/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityBananaSlug;

/** Alex's Mobs' banana slug model: it stretches as it crawls and its slime sheet trails behind it. */
public class ModelBananaSlug extends AdvancedEntityModel<EntityBananaSlug> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox goo;
    private final AdvancedModelBox leftAntenna;
    private final AdvancedModelBox rightAntenna;
    private final AdvancedModelBox tail;

    public ModelBananaSlug() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -2.0F, -2.0F);
        root.addChild(body);
        body.setTextureOffset(18, 23)
            .addBox(-2.5F, -2.0F, -4.0F, 5.0F, 4.0F, 7.0F, 0.0F, false);
        goo = new AdvancedModelBox(this, "goo");
        goo.setRotationPoint(0.0F, 2.0F, 0.0F);
        body.addChild(goo);
        goo.setTextureOffset(0, 0)
            .addBox(-2.5F, -0.001F, 0.0F, 5.0F, 0.0F, 17.0F, 0.0F, false);
        leftAntenna = new AdvancedModelBox(this, "leftAntenna");
        leftAntenna.setRotationPoint(2.0F, -1.0F, -4.0F);
        body.addChild(leftAntenna);
        setRotationAngle(leftAntenna, 0.0F, 0.0F, -0.0873F);
        leftAntenna.setTextureOffset(0, 0)
            .addBox(0.0F, -1.0F, -5.0F, 0.0F, 3.0F, 5.0F, 0.0F, false);
        rightAntenna = new AdvancedModelBox(this, "rightAntenna");
        rightAntenna.setRotationPoint(-2.0F, -1.0F, -4.0F);
        body.addChild(rightAntenna);
        setRotationAngle(rightAntenna, 0.0F, 0.0F, 0.0873F);
        rightAntenna.setTextureOffset(0, 0)
            .addBox(0.0F, -1.0F, -5.0F, 0.0F, 3.0F, 5.0F, 0.0F, true);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, 0.0F, 3.0F);
        body.addChild(tail);
        tail.setTextureOffset(0, 18)
            .addBox(-2.0F, -1.0F, 0.0F, 4.0F, 3.0F, 8.0F, 0.0F, false);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public void setupAnim(EntityBananaSlug entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float idleSpeed = 0.25F;
        float idleDegree = 0.25F;
        float walkSpeed = 1.0F;
        float walkDegree = 0.2F;
        float partialTick = ageInTicks - entity.ticksExisted;
        swing(leftAntenna, idleSpeed, idleDegree * 0.2F, true, 1.0F, 0.1F, ageInTicks, 1.0F);
        swing(rightAntenna, idleSpeed, idleDegree * 0.2F, false, 1.0F, 0.1F, ageInTicks, 1.0F);
        walk(leftAntenna, idleSpeed, idleDegree * 0.5F, true, 3.0F, 0.1F, ageInTicks, 1.0F);
        walk(rightAntenna, idleSpeed, idleDegree * 0.5F, true, 3.0F, 0.1F, ageInTicks, 1.0F);
        swing(tail, walkSpeed, walkDegree, true, 3.0F, 0.0F, limbSwing, limbSwingAmount);
        float antennaBack = -0.5F + (float) Math.sin(ageInTicks * idleSpeed + 3.0D) * 0.2F;
        leftAntenna.rotationPointZ -= antennaBack;
        rightAntenna.rotationPointZ -= antennaBack;
        float stretch1 = (float) (Math.sin(limbSwing * -walkSpeed) * limbSwingAmount) + limbSwingAmount;
        float stretch2 = (float) (Math.sin(limbSwing * -walkSpeed + 1.0F) * limbSwingAmount) + limbSwingAmount;
        body.setScale(1.0F, 1.0F - stretch1 * 0.025F, 1.0F + stretch1 * 0.25F);
        tail.setScale(1.0F, 1.0F - stretch2 * 0.05F, 1.0F + stretch2 * 0.5F);
        body.setShouldScaleChildren(false);
        body.rotationPointZ -= stretch1 * 2.0F;
        leftAntenna.rotationPointZ -= stretch1 * 1.0F;
        rightAntenna.rotationPointZ -= stretch1 * 1.0F;
        leftAntenna.rotateAngleY += ModelLookAngles.yaw(netHeadYaw) * 0.6F * ((float) Math.PI / 180F);
        leftAntenna.rotateAngleX += headPitch * 0.3F * ((float) Math.PI / 180F);
        rightAntenna.rotateAngleY += ModelLookAngles.yaw(netHeadYaw) * 0.6F * ((float) Math.PI / 180F);
        rightAntenna.rotateAngleX += headPitch * 0.3F * ((float) Math.PI / 180F);
        float yaw = entity.prevRenderYawOffset + (entity.renderYawOffset - entity.prevRenderYawOffset) * partialTick;
        float slimeYaw = MathHelper.wrapAngleTo180_float(
            entity.prevTrailYaw + (entity.trailYaw - entity.prevTrailYaw) * partialTick - yaw) * 0.65F;
        goo.rotationPointX = MathHelper.sin(limbSwing * -walkSpeed - 1.0F) * limbSwingAmount;
        goo.rotateAngleY += (float) Math.toRadians(slimeYaw);
        tail.rotateAngleY += (float) Math.toRadians(slimeYaw * 0.8F);
        goo.setScale(1.0F, 0.0F, 1.0F + limbSwingAmount);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityBananaSlug) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                GL11.glScalef(0.65F, 0.65F, 0.65F);
                GL11.glTranslatef(0.0F, 0.8F, 0.125F);
            }
            root.render(scale);
        } finally {
            GL11.glPopMatrix();
        }
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, goo, tail, leftAntenna, rightAntenna);
    }

    private static void setRotationAngle(AdvancedModelBox box, float x, float y, float z) {
        box.rotateAngleX = x;
        box.rotateAngleY = y;
        box.rotateAngleZ = z;
    }
}

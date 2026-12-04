/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityFart;

/** Alex's Mobs' stink ray cloud: a puff that swells and trails as it drifts. */
public class ModelFart extends AdvancedEntityModel<EntityFart> {

    private final AdvancedModelBox main;
    private final AdvancedModelBox cube_r1;
    private final AdvancedModelBox cube_r2;

    public ModelFart() {
        texWidth = 64;
        texHeight = 64;
        main = new AdvancedModelBox(this);
        main.setRotationPoint(0.0F, 0.0F, 0.0F);
        main.setTextureOffset(0, 0)
            .addBox(-4.0F, -4.0F, -5.0F, 8.0F, 8.0F, 11.0F, 0.0F, false);
        cube_r1 = new AdvancedModelBox(this);
        cube_r1.setRotationPoint(0.0F, 0.0F, 0.5F);
        main.addChild(cube_r1);
        setRotationAngle(cube_r1, 0.0F, 0.0F, -0.7854F);
        cube_r1.setTextureOffset(0, 20)
            .addBox(0.0F, -4.0F, -2.5F, 0.0F, 8.0F, 11.0F, 0.0F, true);
        cube_r2 = new AdvancedModelBox(this);
        cube_r2.setRotationPoint(0.0F, 0.0F, 0.5F);
        main.addChild(cube_r2);
        setRotationAngle(cube_r2, 0.0F, 0.0F, 0.7854F);
        cube_r2.setTextureOffset(0, 20)
            .addBox(0.0F, -4.0F, -2.5F, 0.0F, 8.0F, 11.0F, 0.0F, false);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(main);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(main, cube_r1, cube_r2);
    }

    @Override
    public void setupAnim(EntityFart entity, float limbSwing, float limbSwingAmount, float partialTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float f = Math.min((float) entity.ticksExisted + partialTicks, 30.0F) / 30.0F;
        float expand = 1.5F * f;
        main.setScale(expand * 2.0F + 1.0F, expand * 2.0F + 1.0F, 1.0F);
        cube_r1.setScale(1.0F, 1.0F, expand * 1.5F + 1.0F);
        cube_r2.setScale(1.0F, 1.0F, expand * 1.5F + 1.0F);
        cube_r1.rotationPointZ += expand * 3.0F;
        cube_r2.rotationPointZ += expand * 3.0F;
    }

    public void renderPose(float scale) {
        main.render(scale);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityFart) entity, limbSwing, limbAmount, age, yaw, pitch);
        main.render(scale);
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

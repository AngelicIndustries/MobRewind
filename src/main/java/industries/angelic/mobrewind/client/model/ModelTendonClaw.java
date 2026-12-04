/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityTendonSegment;

/** Alex's Mobs' tendon whip claw: three hooks at a tendon's tip, open as it flies and closing as it strikes. */
public class ModelTendonClaw extends AdvancedEntityModel<EntityTendonSegment> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox claw1;
    private final AdvancedModelBox claw2;
    private final AdvancedModelBox claw3;

    public ModelTendonClaw() {
        texWidth = 16;
        texHeight = 16;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 12.0F, 0.0F);
        claw1 = new AdvancedModelBox(this, "claw1");
        claw1.setRotationPoint(0.0F, 0.0F, 0.7F);
        root.addChild(claw1);
        setRotationAngle(claw1, 0.2618F, 0.0F, 0.0F);
        claw1.setTextureOffset(0, 0)
            .addBox(-1.5F, -8.0F, -2.0F, 3.0F, 8.0F, 2.0F, 0.0F, false);
        claw2 = new AdvancedModelBox(this, "claw2");
        claw2.setRotationPoint(0.5F, 0.0F, 1.0F);
        root.addChild(claw2);
        setRotationAngle(claw2, 0.2618F, 0.0F, 2.1817F);
        claw2.setTextureOffset(0, 0)
            .addBox(-1.5F, -8.0F, -2.0F, 3.0F, 8.0F, 2.0F, 0.0F, false);
        claw3 = new AdvancedModelBox(this, "claw3");
        claw3.setRotationPoint(-0.5F, 0.0F, 1.0F);
        root.addChild(claw3);
        setRotationAngle(claw3, 0.2618F, 0.0F, -2.1817F);
        claw3.setTextureOffset(0, 0)
            .addBox(-1.5F, -8.0F, -2.0F, 3.0F, 8.0F, 2.0F, 0.0F, true);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, claw1, claw2, claw3);
    }

    @Override
    public void setupAnim(EntityTendonSegment entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
    }

    /** Turned by {@code rotX} and {@code rotY} degrees, its hooks {@code open} from 0 to 1. */
    public void setAttributes(float rotX, float rotY, float open) {
        resetToDefaultPose();
        root.rotateAngleX = rad(rotX);
        root.rotateAngleY = rad(rotY);
        progressRotationPrev(claw1, open, rad(45), 0, 0, 1);
        progressRotationPrev(claw2, open, rad(45), 0, 0, 1);
        progressRotationPrev(claw3, open, rad(45), 0, 0, 1);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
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

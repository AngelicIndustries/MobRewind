/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

/** Alex's Mobs' murmur neck segment, stretched and turned to span two points. */
public class ModelMurmurNeck extends AdvancedEntityModel<EntityLivingBase> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox neckPivot;
    private final AdvancedModelBox neck;

    public ModelMurmurNeck() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 12.0F, 0.0F);
        neckPivot = new AdvancedModelBox(this, "neckPivot");
        neckPivot.setRotationPoint(0.0F, 0.0F, 0.0F);
        root.addChild(neckPivot);
        neck = new AdvancedModelBox(this, "neck");
        neck.setRotationPoint(0.0F, 0.0F, 0.0F);
        neck.setTextureOffset(0, 60)
            .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 16.0F, 4.0F, 0.0F, false);
        neckPivot.addChild(neck);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, neckPivot, neck);
    }

    @Override
    public void setupAnim(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {}

    /** Stretches the segment to {@code length} blocks, pitched and turned by {@code rotX} and {@code rotY} degrees. */
    public void setAttributes(float length, float rotX, float rotY, float additionalYaw) {
        setAttributes(length, rotX, rotY, additionalYaw, 1);
    }

    /** As {@link #setAttributes(float, float, float, float)}, {@code width} as thick: Alex's Mobs' tendons are 0.75. */
    public void setAttributes(float length, float rotX, float rotY, float additionalYaw, float width) {
        resetToDefaultPose();
        neck.setScale(width, length, width);
        neckPivot.rotateAngleX = rad(rotX);
        neckPivot.rotateAngleY = rad(rotY);
        neck.rotateAngleY = rad(-additionalYaw);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        root.render(scale);
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }
}

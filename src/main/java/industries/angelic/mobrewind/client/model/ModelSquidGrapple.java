/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntitySquidGrapple;

/** Alex's Mobs' squid grapple tentacle tip, off the giant squid's texture. */
public class ModelSquidGrapple extends AdvancedEntityModel<EntitySquidGrapple> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox tentacle;

    public ModelSquidGrapple() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this);
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        tentacle = new AdvancedModelBox(this);
        tentacle.setRotationPoint(0.0F, -1.7F, 0.0F);
        root.addChild(tentacle);
        setRotationAngle(tentacle, -1.5708F, 0.0F, 0.0F);
        tentacle.setTextureOffset(54, 60)
            .addBox(-3.0F, -7.0F, -1.3F, 6.0F, 14.0F, 3.0F, 0.0F, false);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, tentacle);
    }

    @Override
    public void setupAnim(EntitySquidGrapple entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
    }

    public void renderPose(float scale) {
        root.render(scale);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntitySquidGrapple) entity, limbSwing, limbAmount, age, yaw, pitch);
        root.render(scale);
    }

    private static void setRotationAngle(AdvancedModelBox box, float x, float y, float z) {
        box.rotateAngleX = x;
        box.rotateAngleY = y;
        box.rotateAngleZ = z;
    }
}

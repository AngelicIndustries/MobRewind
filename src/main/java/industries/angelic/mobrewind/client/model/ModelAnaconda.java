/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityAnaconda;
import industries.angelic.mobrewind.common.entity.EntityAnacondaPart;

/** Alex's Mobs' anaconda model, one per segment shape: the head opens its jaws wide as it coils. */
public class ModelAnaconda extends AdvancedEntityModel<Entity> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox part;
    private AdvancedModelBox jaw;

    public ModelAnaconda(EntityAnacondaPart.Type type) {
        texWidth = 128;
        texHeight = 128;
        part = new AdvancedModelBox(this, "part");
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0, 21, 0);
        switch (type) {
            case HEAD:
                part.setRotationPoint(0, 0, 0);
                part.setTextureOffset(62, 32)
                    .addBox(-3.5F, -3, -9, 7, 3, 10, 0, false);
                part.setTextureOffset(67, 0)
                    .addBox(-3.5F, -1, -9, 7, 0, 10, 0, false);
                jaw = new AdvancedModelBox(this, "jaw");
                jaw.setRotationPoint(0, 0, 0);
                jaw.setTextureOffset(52, 55)
                    .addBox(-3.5F, -1, -9, 7, 4, 10, 0, false);
                jaw.setTextureOffset(66, 11)
                    .addBox(-3.5F, 0, -9, 7, 0, 10, 0, false);
                part.addChild(jaw);
                break;
            case NECK:
                part.setRotationPoint(0, 0, 0);
                part.setTextureOffset(33, 32)
                    .addBox(-3, -3, -8, 6, 6, 16, 0, false);
                break;
            case BODY:
                part.setRotationPoint(0, 0, -8);
                part.setTextureOffset(33, 8)
                    .addBox(-4, -4, 0, 8, 7, 16, 0, false);
                break;
            case TAIL:
                part.setRotationPoint(0, 0, -7);
                part.setTextureOffset(29, 55)
                    .addBox(-1.5F, -2, 0, 3, 4, 16, 0, false);
                break;
        }
        root.addChild(part);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return jaw == null ? ImmutableList.of(root, part) : ImmutableList.of(root, part, jaw);
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch) {
        resetToDefaultPose();
        float partialTick = ageInTicks - entity.ticksExisted;
        if (jaw != null && entity instanceof EntityAnaconda) {
            EntityAnaconda anaconda = (EntityAnaconda) entity;
            float strangle = anaconda.prevStrangleProgress
                + (anaconda.strangleProgress - anaconda.prevStrangleProgress) * partialTick;
            progressPositionPrev(part, strangle, 0, 4, 0, 5);
            progressPositionPrev(jaw, strangle, 0, 0, 1, 5);
            progressRotationPrev(part, strangle, (float) Math.toRadians(10), 0, 0, 5);
            progressRotationPrev(jaw, strangle, (float) Math.toRadians(160), 0, 0, 5);
            part.rotateAngleY += ModelLookAngles.yaw(netHeadYaw) / (180F / (float) Math.PI);
            part.rotateAngleX += Math.min(0, headPitch / (180F / (float) Math.PI));
            part.rotationPointX += MathHelper.sin(limbSwing) * 2 * limbSwingAmount;
            walk(part, .7F, .2F, false, 1, .05F, ageInTicks, strangle * .2F);
            walk(jaw, .7F, .4F, true, 1, -.05F, ageInTicks, strangle * .2F);
        } else if (entity instanceof EntityAnacondaPart) {
            EntityAnacondaPart segment = (EntityAnacondaPart) entity;
            // Every other segment a hair bigger, against z-fighting where they overlap.
            float f = segment.getBodyIndex() % 2 == 1 ? 1 : 1.01F, swell = segment.getParent()
                .swell(segment.getBodyIndex(), partialTick) * .75F;
            part.setScale(f + swell, f + swell, f);
        }
    }
}

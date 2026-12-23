/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.client.model;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

import industries.angelic.mobrewind.common.entity.EntityCrimsonMosquito;

public final class ModelCrimsonMosquito extends AdvancedEntityModel<EntityCrimsonMosquito> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox wingL;
    public final AdvancedModelBox wingR;
    public final AdvancedModelBox legsL;
    public final AdvancedModelBox legL1;
    public final AdvancedModelBox legL2;
    public final AdvancedModelBox legL3;
    public final AdvancedModelBox legsR;
    public final AdvancedModelBox legR1;
    public final AdvancedModelBox legR2;
    public final AdvancedModelBox legR3;
    public final AdvancedModelBox tail;
    public final AdvancedModelBox head;
    public final AdvancedModelBox antennaL;
    public final AdvancedModelBox antennaR;
    public final AdvancedModelBox mouth;

    private float partialTick;

    public ModelCrimsonMosquito() {
        texWidth = 128;
        texHeight = 128;

        root = box("root", null, 0, 24, 0);
        body = box("body", root, 0, -9.5F, -0.25F);
        body.setTextureOffset(31, 65)
            .addBox(-3, -3.5F, -3.75F, 6, 6, 6, 0, false);

        wingL = box("wingL", body, 2.7F, -3.2F, -0.75F);
        wingL.setTextureOffset(37, 59)
            .addBox(0, 0, -1, 18, 0, 5, 0, false);
        wingR = box("wingR", body, -2.7F, -3.2F, -0.75F);
        wingR.setTextureOffset(37, 53)
            .addBox(-18, 0, -1, 18, 0, 5, 0, false);

        legsL = box("legsL", body, 3, 2.5F, -2.75F);
        legL1 = box("legL1", legsL, 0, 0, 0);
        setRotationAngle(legL1, 0, 0.5236F, 0);
        legL1.setTextureOffset(0, 51)
            .addBox(0, -8, 0, 18, 15, 0, 0, false);
        legL2 = box("legL2", legsL, 0, 0, 0.4F);
        legL2.setTextureOffset(37, 16)
            .addBox(0, -8, 0, 18, 15, 0, 0, false);
        legL3 = box("legL3", legsL, 0, 0, 0.9F);
        setRotationAngle(legL3, 0, -0.8727F, 0);
        legL3.setTextureOffset(37, 0)
            .addBox(0, -8, 0, 18, 15, 0, 0, false);

        legsR = box("legsR", body, -3, 2.5F, -2.75F);
        legR1 = box("legR1", legsR, 0, 0, 0);
        setRotationAngle(legR1, 0, -0.5236F, 0);
        legR1.setTextureOffset(37, 37)
            .addBox(-18, -8, 0, 18, 15, 0, 0, false);
        legR2 = box("legR2", legsR, 0, 0, 0.4F);
        legR2.setTextureOffset(0, 35)
            .addBox(-18, -8, 0, 18, 15, 0, 0, false);
        legR3 = box("legR3", legsR, 0, 0, 0.9F);
        setRotationAngle(legR3, 0, 0.8727F, 0);
        legR3.setTextureOffset(0, 19)
            .addBox(-18, -8, 0, 18, 15, 0, 0, false);

        tail = box("tail", body, 0, -1.5F, 2.25F);
        tail.setTextureOffset(48, 83)
            .addBox(-2, -1.4F, 0, 4, 4, 16, 0, false);
        head = box("head", body, 0, 0.5F, -3.75F);
        head.setTextureOffset(56, 65)
            .addBox(-2, -2, -4, 4, 4, 4, 0, false);
        antennaL = box("antennaL", head, 1, -0.1F, -4);
        setRotationAngle(antennaL, 1.2217F, -0.48F, 0.0436F);
        antennaL.setTextureOffset(5, 0)
            .addBox(0, -8, 0, 0, 8, 2, 0, false);
        antennaR = box("antennaR", head, -1, -0.1F, -4);
        setRotationAngle(antennaR, 1.2217F, 0.48F, -0.0436F);
        antennaR.setTextureOffset(0, 0)
            .addBox(0, -8, 0, 0, 8, 2, 0, false);
        mouth = box("mouth", head, 0, 2, -3.5F);
        setRotationAngle(mouth, -1.0036F, 0, 0);
        mouth.setTextureOffset(23, 0)
            .addBox(-0.5F, 0, -1, 1, 8, 1, 0, false);
        updateDefaultPose();
    }

    private AdvancedModelBox box(String name, AdvancedModelBox parent, float x, float y, float z) {
        AdvancedModelBox result = new AdvancedModelBox(this, name);
        result.setPos(x, y, z);
        if (parent != null) parent.addChild(result);
        return result;
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return Collections.singletonList(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return Arrays.asList(
            root,
            body,
            wingL,
            wingR,
            legsL,
            legL1,
            legL2,
            legL3,
            legsR,
            legR1,
            legR2,
            legR3,
            tail,
            head,
            antennaL,
            antennaR,
            mouth);
    }

    @Override
    public void prepareMobModel(EntityCrimsonMosquito mosquito, float limbSwing, float limbSwingAmount,
        float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        root.render(scale);
    }

    @Override
    public void setupAnim(EntityCrimsonMosquito mosquito, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float flySpeed = 0.5F;
        float flyDegree = 0.5F;
        float flying = mosquito.prevFlyProgress + (mosquito.flyProgress - mosquito.prevFlyProgress) * partialTick;
        float shooting = mosquito.prevShootProgress
            + (mosquito.shootProgress - mosquito.prevShootProgress) * partialTick;

        walk(antennaR, flySpeed, flyDegree * 0.15F, false, 0, 0.1F, ageInTicks, 1);
        walk(antennaL, flySpeed, flyDegree * 0.15F, false, 0, 0.1F, ageInTicks, 1);
        progressRotationPrev(head, shooting, rad(-10), 0, 0, 5);
        progressRotationPrev(mouth, shooting, rad(-20), 0, 0, 5);

        if (mosquito.ridingEntity != null) {
            progressRotationPrev(body, 5, rad(-90), rad(180), 0, 5);
            progressRotationPrev(head, 5, rad(40), 0, 0, 5);
            progressRotationPrev(mouth, 5, rad(10), 0, 0, 5);
            progressRotationPrev(legR1, 5, 0, 0, rad(-50), 5);
            progressRotationPrev(legR2, 5, 0, 0, rad(-50), 5);
            progressRotationPrev(legR3, 5, 0, 0, rad(-50), 5);
            progressRotationPrev(legL1, 5, 0, 0, rad(50), 5);
            progressRotationPrev(legL2, 5, 0, 0, rad(50), 5);
            progressRotationPrev(legL3, 5, 0, 0, rad(50), 5);
            mouth.setScale(1, (float) (0.85F + Math.sin(ageInTicks) * 0.15F), 1);
        } else mouth.setScale(1, 1, 1);

        if (shooting > 0) mouth.setScale(1 + shooting * 0.1F, 1 - shooting * 0.1F, 1 + shooting * 0.1F);

        boolean flapping = flying > 0 || mosquito.randomWingFlapTick > 0;
        if (flapping) {
            flap(wingL, flySpeed * 3.3F, flyDegree, true, 0, 0.2F, ageInTicks, 1);
            flap(wingR, flySpeed * 3.3F, flyDegree, false, 0, 0.2F, ageInTicks, 1);
        } else {
            wingR.rotateAngleX = rad(30);
            wingR.rotateAngleY = rad(70);
            wingL.rotateAngleX = rad(30);
            wingL.rotateAngleY = rad(-70);
        }

        if (flying > 0) {
            progressPositionPrev(body, flying, 0, -10, 0, 5);
            progressRotationPrev(legL1, flying, 0, rad(-30), rad(60), 5);
            progressRotationPrev(legR1, flying, 0, rad(30), rad(-60), 5);
            progressRotationPrev(legL2, flying, 0, rad(-20), rad(60), 5);
            progressRotationPrev(legR2, flying, 0, rad(20), rad(-60), 5);
            progressRotationPrev(legL3, flying, 0, rad(-5), rad(60), 5);
            progressRotationPrev(legR3, flying, 0, rad(5), rad(-60), 5);
            bob(body, flySpeed * 0.5F, flyDegree * 5, false, ageInTicks, 1);
            flap(legL1, flySpeed, flyDegree * 0.5F, true, 1, 0.1F, ageInTicks, 1);
            flap(legR1, flySpeed, flyDegree * 0.5F, false, 1, 0.1F, ageInTicks, 1);
            flap(legL2, flySpeed, flyDegree * 0.5F, true, 2, 0.1F, ageInTicks, 1);
            flap(legR2, flySpeed, flyDegree * 0.5F, false, 2, 0.1F, ageInTicks, 1);
            flap(legL3, flySpeed, flyDegree * 0.5F, true, 2, 0.1F, ageInTicks, 1);
            flap(legR3, flySpeed, flyDegree * 0.5F, false, 2, 0.1F, ageInTicks, 1);
            walk(tail, flySpeed, flyDegree * 0.15F, false, 0, -0.1F, ageInTicks, 1);
        }

        float bloat = 1 + mosquito.getBloodLevel() * 0.1F;
        tail.rotateAngleX -= mosquito.getBloodLevel() * 0.05F;
        tail.setScale(bloat, bloat, bloat);
        if (flying > 0) WingClearance.apply(mosquito, ageInTicks, mosquito.getMosquitoScale() * 1.2F, wingL, wingR);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scaleFactor, Entity entity) {
        setupAnim((EntityCrimsonMosquito) entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
    }

    private static float rad(float degrees) {
        return degrees * (float) Math.PI / 180;
    }

    private static void setRotationAngle(AdvancedModelBox box, float x, float y, float z) {
        box.rotateAngleX = x;
        box.rotateAngleY = y;
        box.rotateAngleZ = z;
    }
}

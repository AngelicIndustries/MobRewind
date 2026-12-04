/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityFlutter;

/** Alex's Mobs' flutter potted model. */
public class ModelFlutterPotted extends AdvancedEntityModel<EntityFlutter> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox pot;
    private final AdvancedModelBox left_foot;
    private final AdvancedModelBox right_foot;
    private final AdvancedModelBox body;
    private final AdvancedModelBox eyes;
    private final AdvancedModelBox petals;
    private final AdvancedModelBox front_petal;
    private final AdvancedModelBox left_petal;
    private final AdvancedModelBox right_petal;
    private final AdvancedModelBox back_petal;

    public ModelFlutterPotted() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 23.0F, 0.0F);
        pot = new AdvancedModelBox(this, "pot");
        pot.setRotationPoint(0.0F, 0.0F, 0.0F);
        root.addChild(pot);
        pot.setTextureOffset(24, 43)
            .addBox(-3.0F, -6.0F, -3.0F, 6.0F, 6.0F, 6.0F, 0.0F, false);
        pot.setTextureOffset(3, 42)
            .addBox(-3.0F, -5.8F, -3.0F, 6.0F, 0.0F, 6.0F, 0.0F, false);
        left_foot = new AdvancedModelBox(this, "left_foot");
        left_foot.setRotationPoint(1.6F, 0.0F, 0.8F);
        pot.addChild(left_foot);
        left_foot.setTextureOffset(1, 50)
            .addBox(-1.0F, 0.0F, -2.0F, 2.0F, 1.0F, 2.0F, 0.0F, false);
        right_foot = new AdvancedModelBox(this, "right_foot");
        right_foot.setRotationPoint(-1.6F, 0.0F, 0.8F);
        pot.addChild(right_foot);
        right_foot.setTextureOffset(1, 50)
            .addBox(-1.0F, 0.0F, -2.0F, 2.0F, 1.0F, 2.0F, 0.0F, true);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -7.9F, 0.0F);
        pot.addChild(body);
        body.setTextureOffset(0, 13)
            .addBox(-3.5F, -3.0F, -3.5F, 7.0F, 5.0F, 7.0F, 0.0F, false);
        body.setTextureOffset(0, 0)
            .addBox(-3.5F, -3.0F, -3.5F, 7.0F, 5.0F, 7.0F, -0.2F, false);
        eyes = new AdvancedModelBox(this, "eyes");
        eyes.setRotationPoint(0.0F, -1.0F, -3.0F);
        body.addChild(eyes);
        eyes.setTextureOffset(23, 30)
            .addBox(-1.5F, -0.5F, 0.0F, 3.0F, 1.0F, 0.0F, 0.0F, false);
        petals = new AdvancedModelBox(this, "petals");
        petals.setRotationPoint(0.0F, -3.0F, 0.0F);
        body.addChild(petals);
        front_petal = new AdvancedModelBox(this, "front_petal");
        front_petal.setRotationPoint(0.0F, 0.0F, -1.5F);
        petals.addChild(front_petal);
        setRotationAngle(front_petal, 1.1781F, 0.0F, 0.0F);
        front_petal.setTextureOffset(0, 26)
            .addBox(-3.5F, -7.0F, 0.0F, 7.0F, 7.0F, 0.0F, 0.0F, false);
        left_petal = new AdvancedModelBox(this, "left_petal");
        left_petal.setRotationPoint(1.5F, 0.0F, 0.0F);
        petals.addChild(left_petal);
        setRotationAngle(left_petal, 1.1781F, -1.5708F, 0.0F);
        left_petal.setTextureOffset(0, 26)
            .addBox(-3.5F, -7.0F, 0.0F, 7.0F, 7.0F, 0.0F, 0.0F, false);
        right_petal = new AdvancedModelBox(this, "right_petal");
        right_petal.setRotationPoint(-1.5F, 0.0F, 0.0F);
        petals.addChild(right_petal);
        setRotationAngle(right_petal, 1.1781F, 1.5708F, 0.0F);
        right_petal.setTextureOffset(0, 26)
            .addBox(-3.5F, -7.0F, 0.0F, 7.0F, 7.0F, 0.0F, 0.0F, true);
        back_petal = new AdvancedModelBox(this, "back_petal");
        back_petal.setRotationPoint(0.0F, 0.0F, 1.5F);
        petals.addChild(back_petal);
        setRotationAngle(back_petal, 1.1781F, 3.1416F, 0.0F);
        back_petal.setTextureOffset(0, 26)
            .addBox(-3.5F, -7.0F, 0.0F, 7.0F, 7.0F, 0.0F, 0.0F, false);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList
            .of(root, body, eyes, petals, front_petal, left_petal, back_petal, right_petal, pot, left_foot, right_foot);
    }

    @Override
    public void setupAnim(EntityFlutter entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        resetToDefaultPose();
        float idleSpeed = 0.25F;
        float idleDegree = 0.1F;
        float walkSpeed = 1.6F;
        float walkDegree = 1.2F;
        float partialTicks = ageInTicks - (float) entity.ticksExisted;
        float shootProgress = entity.prevShootProgress
            + (entity.shootProgress - entity.prevShootProgress) * partialTicks;
        float flyProgress = entity.prevFlyProgress + (entity.flyProgress - entity.prevFlyProgress) * partialTicks;
        float sitProgress = entity.prevSitProgress + (entity.sitProgress - entity.prevSitProgress) * partialTicks;
        float groundProgress = (5.0F - flyProgress) * 0.2F;
        float tentacleProgress = (5.0F - limbSwingAmount * 5.0F) * flyProgress * 0.2F;
        float invertTentacle = (entity.prevTentacleProgress
            + (entity.tentacleProgress - entity.prevTentacleProgress) * partialTicks) * flyProgress * 0.2F;
        float flutterPitch = rad(
            entity.prevFlutterPitch + (entity.getFlutterPitch() - entity.prevFlutterPitch) * partialTicks);
        Entity look = net.minecraft.client.Minecraft.getMinecraft().renderViewEntity;
        if (entity.isShakingHead()) {
            eyes.rotationPointX = (float) (eyes.rotationPointX + Math.sin(ageInTicks));
            body.rotateAngleY = (float) (body.rotateAngleY + Math.sin(ageInTicks) * 0.1F);
            eyes.rotationPointY = -0.5F;
        } else if (look != null) {
            // Its eyes follow the camera, as of the last tick.
            double d0 = look.prevPosY + look.getEyeHeight() - (entity.prevPosY + entity.getEyeHeight());
            float f1 = (float) MathHelper.clamp_double(-d0 - 0.5, -2.0, 0.0);
            eyes.rotationPointY = f1;
            double viewYaw = Math.toRadians(entity.prevRotationYawHead),
                viewPitch = Math.toRadians(entity.prevRotationPitch);
            double vx = -Math.sin(viewYaw) * Math.cos(viewPitch), vz = Math.cos(viewYaw) * Math.cos(viewPitch);
            double dx = entity.prevPosX - look.prevPosX, dz = entity.prevPosZ - look.prevPosZ,
                length = Math.sqrt(dx * dx + dz * dz);
            double d1 = length < 1.0E-4 ? 0 : (vx * dz - vz * dx) / length;
            eyes.rotationPointX += MathHelper.sqrt_float((float) Math.abs(d1)) * 1.5F * (float) Math.signum(d1);
        } else {
            eyes.rotationPointY = -1.0F;
        }

        walk(left_foot, walkSpeed, walkDegree, false, 1.0F, -0.1F, limbSwing, limbSwingAmount * groundProgress);
        walk(right_foot, walkSpeed, walkDegree, false, 1.0F, -0.1F, limbSwing, limbSwingAmount * groundProgress);
        walk(root, walkSpeed, walkDegree * 0.2F, false, 1.0F, 0.1F, limbSwing, limbSwingAmount * groundProgress);
        flap(root, walkSpeed * 0.5F, walkDegree * 0.2F, false, 2.0F, 0.0F, limbSwing, limbSwingAmount * groundProgress);
        bob(root, walkSpeed * 0.5F, walkDegree * 6.0F, true, limbSwing, limbSwingAmount * groundProgress);
        walk(front_petal, idleSpeed, idleDegree, true, 1.0F, 0.1F, ageInTicks, 1.0F);
        walk(back_petal, idleSpeed, idleDegree, true, 1.0F, 0.1F, ageInTicks, 1.0F);
        flap(right_petal, idleSpeed, idleDegree, false, 1.0F, 0.1F, ageInTicks, 1.0F);
        flap(left_petal, idleSpeed, idleDegree, true, 1.0F, 0.1F, ageInTicks, 1.0F);
        flap(body, 0.4F, 0.2F, false, 2.0F, 0.0F, limbSwing, limbSwingAmount * flyProgress * 0.2F);
        flap(pot, 0.4F, 0.2F, true, 2.0F, 0.0F, limbSwing, limbSwingAmount * flyProgress * 0.2F);
        progressRotationPrev(front_petal, Math.max(shootProgress, invertTentacle), rad(-45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(back_petal, Math.max(shootProgress, invertTentacle), rad(-45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_petal, Math.max(shootProgress, invertTentacle), 0.0F, 0.0F, rad(45.0), 5.0F);
        progressRotationPrev(left_petal, Math.max(shootProgress, invertTentacle), 0.0F, 0.0F, rad(-45.0), 5.0F);
        progressRotationPrev(front_petal, Math.max(invertTentacle - shootProgress, 0.0F), rad(-45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(back_petal, Math.max(invertTentacle - shootProgress, 0.0F), rad(-45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_petal, Math.max(invertTentacle - shootProgress, 0.0F), 0.0F, 0.0F, rad(45.0), 5.0F);
        progressRotationPrev(left_petal, Math.max(invertTentacle - shootProgress, 0.0F), 0.0F, 0.0F, rad(-45.0), 5.0F);
        progressRotationPrev(front_petal, flyProgress, rad(15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(back_petal, flyProgress, rad(15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_petal, flyProgress, 0.0F, 0.0F, rad(-15.0), 5.0F);
        progressRotationPrev(left_petal, flyProgress, 0.0F, 0.0F, rad(15.0), 5.0F);
        progressPositionPrev(root, tentacleProgress, 0.0F, -3.0F, 0.0F, 5.0F);
        progressRotationPrev(front_petal, tentacleProgress, rad(5.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(back_petal, tentacleProgress, rad(5.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_petal, tentacleProgress, rad(5.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_petal, tentacleProgress, rad(5.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(root, sitProgress, 0.0F, 1.0F, 0.0F, 5.0F);
        progressPositionPrev(left_foot, Math.max(flyProgress, sitProgress), 0.0F, -1.0F, 0.0F, 5.0F);
        progressPositionPrev(right_foot, Math.max(flyProgress, sitProgress), 0.0F, -1.0F, 0.0F, 5.0F);
        root.rotateAngleX -= flutterPitch * flyProgress * 0.1F;
        body.rotateAngleY = (float) (body.rotateAngleY
            + Math.toRadians(MathHelper.wrapAngleTo180_float(shootProgress * 360.0F * 0.2F)));
        float petalScale = 1.0F + invertTentacle * 0.05F;
        front_petal.setScale(1.0F, petalScale, 1.0F);
        back_petal.setScale(1.0F, petalScale, 1.0F);
        left_petal.setScale(1.0F, petalScale, 1.0F);
        right_petal.setScale(1.0F, petalScale, 1.0F);
        if (entity.isChild()) {
            pot.setScale(1.0F, 1.0F, 1.0F);
            ++body.rotationPointY;
            pot.rotationPointY += 0.5F;
            body.setShouldScaleChildren(true);
            body.setScale(0.5F, 0.5F, 0.5F);
            left_foot.setScale(0.5F, 0.5F, 0.5F);
            right_foot.setScale(0.5F, 0.5F, 0.5F);
        } else {
            pot.setScale(1.0F, 1.0F, 1.0F);
            body.setScale(1.0F, 1.0F, 1.0F);
            left_foot.setScale(1.0F, 1.0F, 1.0F);
            right_foot.setScale(1.0F, 1.0F, 1.0F);
        }

    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityFlutter) entity, limbSwing, limbAmount, age, yaw, pitch);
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

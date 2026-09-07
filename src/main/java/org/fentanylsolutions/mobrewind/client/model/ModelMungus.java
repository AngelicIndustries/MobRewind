/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.mobrewind.common.entity.EntityMungus;
import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

public class ModelMungus extends AdvancedEntityModel<EntityMungus> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox hair;
    public final AdvancedModelBox eye;
    public final AdvancedModelBox leg_left;
    public final AdvancedModelBox leg_right;
    public final AdvancedModelBox nose;
    public final AdvancedModelBox sack;

    public ModelMungus(float f) {
        texWidth = 64;
        texHeight = 64;

        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);

        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -7.0F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-6.0F, -16.0F, -4.0F, 12.0F, 16.0F, 8.0F, f, false);

        hair = new AdvancedModelBox(this, "hair");
        hair.setRotationPoint(0.0F, -16.0F, 0.0F);
        body.addChild(hair);
        hair.setTextureOffset(33, 0)
            .addBox(-5.0F, -5.0F, 0.0F, 10.0F, 5.0F, 0.0F, f, false);

        eye = new AdvancedModelBox(this, "eye");
        eye.setRotationPoint(0.0F, -11.0F, -4.1F);
        body.addChild(eye);
        eye.setTextureOffset(0, 0)
            .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 1.0F, f, false);

        leg_left = new AdvancedModelBox(this, "leg_left");
        leg_left.setRotationPoint(3.0F, 0.0F, 0.0F);
        body.addChild(leg_left);
        leg_left.setTextureOffset(0, 39)
            .addBox(-2.0F, 0.0F, -3.0F, 5.0F, 7.0F, 6.0F, f, false);

        leg_right = new AdvancedModelBox(this, "leg_right");
        leg_right.setRotationPoint(-3.0F, 0.0F, 0.0F);
        body.addChild(leg_right);
        leg_right.setTextureOffset(0, 25)
            .addBox(-3.0F, 0.0F, -3.0F, 5.0F, 7.0F, 6.0F, f, false);

        nose = new AdvancedModelBox(this, "nose");
        nose.setRotationPoint(0.0F, -9.0F, -4.0F);
        body.addChild(nose);
        nose.setTextureOffset(35, 43)
            .addBox(-1.0F, 0.0F, -2.0F, 2.0F, 5.0F, 2.0F, f, false);

        sack = new AdvancedModelBox(this, "sack");
        sack.setRotationPoint(0.0F, -7.0F, 4.0F);
        body.addChild(sack);
        sack.setTextureOffset(23, 25)
            .addBox(-4.0F, -8.0F, 0.0F, 8.0F, 10.0F, 3.0F, f, false);
        this.updateDefaultPose();
    }

    @Override
    public void setupAnim(EntityMungus e, float limb, float amount, float age, float yaw, float pitch) {
        resetToDefaultPose();
        float swell = MathHelper
            .clamp_float(e.prevSwellProgress + (e.swellProgress - e.prevSwellProgress) * (age - e.ticksExisted), 0, 10);
        float bob = swell * .22F + .95F + (MathHelper.cos(age * (.1F + swell * .2F)) + 1) * (.05F + swell * .02F);
        sack.setScale(bob, bob, bob + swell * .2F);
        sack.rotationPointZ += swell * .02F;
        ChunkCoordinates target = e.getBeamTarget();
        Entity camera = Minecraft.getMinecraft().renderViewEntity;
        if (target != null || camera != null) {
            double tx = target == null ? camera.posX : target.posX + .5,
                ty = target == null ? camera.posY + camera.getEyeHeight() : target.posY + .5,
                tz = target == null ? camera.posZ : target.posZ + .5;
            eye.rotationPointY = ty > e.posY + e.getEyeHeight() ? -11 : -10;
            double dx = e.posX - tx, dz = e.posZ - tz, len = Math.sqrt(dx * dx + dz * dz);
            if (len > 1E-6) {
                Vec3 look = e.getLook(0);
                double dot = look.xCoord * dz / len - look.zCoord * dx / len;
                eye.rotationPointX += (float) (Math.sqrt(Math.abs(dot)) * 2 * Math.signum(dot));
            }
        }
        walk(hair, .1F, .1F, false, 1, -.1F, age, 1);
        flap(nose, .1F, .1F, false, 0, 0, age, 1);
        progressRotationPrev(hair, amount, (float) Math.toRadians(-23), 0, 0, 1);
        walk(leg_right, .7F, .66F, true, 1, 0, limb, amount);
        bob(leg_right, .7F, .6F, false, limb, amount);
        walk(leg_left, .7F, .66F, false, 1, 0, limb, amount);
        bob(leg_left, .7F, .6F, false, limb, amount);
        flap(body, .7F, .24F, false, .5F, 0, limb, amount);
        flap(nose, .7F, .12F, false, 1, 0, limb, amount);
        bob(body, .7F, 1.8F, true, limb, amount);
    }

    @Override
    public void render(Entity e, float limb, float amount, float age, float yaw, float pitch, float scale) {
        setupAnim((EntityMungus) e, limb, amount, age, yaw, pitch);
        boolean baby = ((EntityMungus) e).isChild();
        eye.setScale(baby ? 1.5F : 1, baby ? 1.5F : 1, baby ? 1.5F : 1);
        nose.setScale(baby ? 1.5F : 1, baby ? 1.5F : 1, baby ? 1.5F : 1);
        GL11.glPushMatrix();
        try {
            if (baby) {
                GL11.glScalef(.5F, .5F, .5F);
                GL11.glTranslatef(0, 1.5F, .125F);
            }
            root.render(scale);
        } finally {
            eye.setScale(1, 1, 1);
            nose.setScale(1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, hair, eye, leg_left, leg_right, sack, nose);
    }

    public void renderShoes() {
        leg_left.setScale(1.3F, 1.3F, 1.3F);
        leg_right.setScale(1.3F, 1.3F, 1.3F);
    }

    public void postRenderShoes() {
        leg_left.setScale(1, 1, 1);
        leg_right.setScale(1, 1, 1);
    }
}

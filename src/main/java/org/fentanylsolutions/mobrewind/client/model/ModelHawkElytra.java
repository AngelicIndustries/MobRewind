/*
 * Derived from Alex's Mobs ModelAMElytra. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier:
 * LGPL-3.0-only
 */
package org.fentanylsolutions.mobrewind.client.model;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import org.lwjgl.opengl.GL11;

public final class ModelHawkElytra extends ModelBiped {

    private static ModelHawkElytra instance;
    private final ModelRenderer left, right;
    private final Map<Entity, float[]> poses = new WeakHashMap<>();

    public ModelHawkElytra() {
        super(0, 0, 64, 64);
        left = new ModelRenderer(this, 32, 32);
        left.addBox(-10, 0, 0, 10, 20, 2, 1);
        right = new ModelRenderer(this, 32, 32);
        right.mirror = true;
        right.addBox(0, 0, 0, 10, 20, 2, 1);
    }

    public static ModelHawkElytra forEntity(EntityLivingBase e) {
        if (instance == null) instance = new ModelHawkElytra();
        instance.isChild = e.isChild();
        instance.isSneak = e.isSneaking();
        instance.isRiding = e.isRiding();
        instance.heldItemLeft = instance.heldItemRight = 0;
        instance.aimedBow = false;
        return instance;
    }

    public void setRotationAngles(float swing, float amount, float age, float yaw, float pitch, float scale, Entity e) {
        super.setRotationAngles(swing, amount, age, yaw, pitch, scale, e);
        float x = .2617994F, z = -.2617994F, y = 0, py = 0;
        if (e instanceof EntityLivingBase
            && org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry.gliding((EntityLivingBase) e)) {
            double length = Math.sqrt(e.motionX * e.motionX + e.motionY * e.motionY + e.motionZ * e.motionZ);
            float f = e.motionY < 0 && length > 1E-6 ? 1 - (float) Math.pow(-e.motionY / length, 1.5) : 1;
            x = f * .34906584F + (1 - f) * x;
            z = f * -(float) Math.PI / 2 + (1 - f) * z;
        } else if (e.isSneaking()) {
            x = .6981317F;
            z = -(float) Math.PI / 4;
            py = -1;
            y = .08726646F;
        }
        if (e instanceof AbstractClientPlayer) {
            float[] p = poses.get(e);
            if (p == null) {
                p = new float[] { 0, 0, 0, Float.NaN };
                poses.put(e, p);
            }
            // Armor glint re-renders the same frame; it must not advance animation a second time.
            if (p[3] != age) {
                p[0] += (x - p[0]) * .1F;
                p[1] += (y - p[1]) * .1F;
                p[2] += (z - p[2]) * .1F;
                p[3] = age;
            }
            x = p[0];
            y = p[1];
            z = p[2];
        }
        left.setRotationPoint(5, py, 0);
        right.setRotationPoint(-5, py, 0);
        left.rotateAngleX = right.rotateAngleX = x;
        left.rotateAngleY = y;
        right.rotateAngleY = -y;
        left.rotateAngleZ = z;
        right.rotateAngleZ = -z;
    }

    public void render(Entity e, float swing, float amount, float age, float yaw, float pitch, float scale) {
        setRotationAngles(swing, amount, age, yaw, pitch, scale, e);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                GL11.glScalef(.5F, .5F, .5F);
                GL11.glTranslatef(0, 24 * scale, 0);
            }
            bipedBody.postRender(scale);
            left.render(scale);
            right.render(scale);
        } finally {
            GL11.glPopMatrix();
        }
    }
}

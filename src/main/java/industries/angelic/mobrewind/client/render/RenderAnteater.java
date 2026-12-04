/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelAnteater;
import industries.angelic.mobrewind.client.model.ModelLeafcutterAnt;
import industries.angelic.mobrewind.common.entity.EntityAnteater;

/**
 * Alex's Mobs' anteater renderer: the lighter coat for Peter, what it holds or an ant struggling on the tip of its
 * tongue, and its calf riding on its back, drawn as part of it.
 */
@SideOnly(Side.CLIENT)
public final class RenderAnteater extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("anteater"), PETER = texture("anteater_peter"),
        ANT = new ResourceLocation("mobrewind:textures/entity/leafcutter/leafcutter_ant.png");
    private final ModelAnteater model;
    private final ModelLeafcutterAnt ant = new ModelLeafcutterAnt();

    public RenderAnteater() {
        this(new ModelAnteater());
    }

    private RenderAnteater(ModelAnteater model) {
        super(model, .45F);
        this.model = model;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/anteater/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityAnteater) e).isPeter() ? PETER : TEXTURE;
    }

    /** A calf on its parent's back is drawn with the parent. */
    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        if (e.isChild() && e.ridingEntity instanceof EntityAnteater && !carrying) return;
        super.doRender(e, x, y, z, yaw, partial);
    }

    private boolean carrying;

    @Override
    protected void renderEquippedItems(EntityLivingBase e, float partial) {
        EntityAnteater anteater = (EntityAnteater) e;
        tongue(anteater, partial);
        if (!anteater.isChild() && anteater.riddenByEntity instanceof EntityAnteater) {
            EntityAnteater calf = (EntityAnteater) anteater.riddenByEntity;
            GL11.glPushMatrix();
            try {
                model.body.parentedPostRender(1 / 16F);
                GL11.glTranslatef(0, -.12F, .1F);
                GL11.glRotatef(180, 0, 0, 1);
                GL11.glRotatef(
                    calf.prevRotationYaw + (calf.rotationYaw - calf.prevRotationYaw) * partial + 180,
                    0,
                    1,
                    0);
                carrying = true;
                doRender(calf, 0, 0, 0, 0, partial);
            } finally {
                carrying = false;
                GL11.glPopMatrix();
                bindEntityTexture(anteater);
            }
        }
    }

    /** What it holds, or an ant, on the tip of its tongue, grown with how far the tongue is out. */
    private void tongue(EntityAnteater anteater, float partial) {
        ItemStack held = anteater.getHeldItem();
        if (held == null && !anteater.hasAntOnTongue()) return;
        float age = anteater.ticksExisted + partial;
        float out = (float) -Math.min(Math.sin(age * .15F), 0)
            * (anteater.prevTongueProgress + (anteater.tongueProgress - anteater.prevTongueProgress) * partial)
            * .2F;
        if (out <= 0) return;
        GL11.glPushMatrix();
        try {
            if (anteater.isChild()) {
                GL11.glScalef(.35F, .35F, .35F);
                GL11.glTranslatef(0, 2.8F, 0);
            }
            model.tongue2.parentedPostRender(1 / 16F);
            if (anteater.isChild()) GL11.glTranslatef(0, .2F, -.22F);
            GL11.glTranslatef(0, 0, -.35F);
            float scale = .2F * out * 5;
            GL11.glScalef(scale, scale, scale);
            if (anteater.hasAntOnTongue()) {
                GL11.glTranslatef(0, -1.35F, -.01F);
                bindTexture(ANT);
                ant.animateStruggling(age);
                ant.root.render(1 / 16F);
                bindEntityTexture(anteater);
            } else {
                GL11.glRotatef(90, 1, 0, 0);
                renderManager.itemRenderer.renderItem(anteater, held, 0);
            }
        } finally {
            GL11.glPopMatrix();
        }
    }
}

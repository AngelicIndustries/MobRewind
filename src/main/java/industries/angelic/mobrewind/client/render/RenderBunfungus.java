/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelBunfungus;
import industries.angelic.mobrewind.common.entity.EntityBunfungus;

/** Alex's Mobs' bunfungus renderer: eyes shut asleep, growing in from a rabbit, a carrot in its paw. */
@SideOnly(Side.CLIENT)
public final class RenderBunfungus extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("bunfungus"), SLEEPING = texture("bunfungus_sleeping");
    private final ModelBunfungus model;

    public RenderBunfungus() {
        this(new ModelBunfungus());
    }

    private RenderBunfungus(ModelBunfungus model) {
        super(model, .6F);
        this.model = model;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/bunfungus/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityBunfungus) e).isSleeping() ? SLEEPING : TEXTURE;
    }

    /** From a rabbit's size to its own as it turns. */
    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        EntityBunfungus b = (EntityBunfungus) e;
        float turning = b.prevTransformTime + (b.transformsIn() - b.prevTransformTime) * partial;
        float scale = (EntityBunfungus.MAX_TRANSFORM_TIME - turning) / EntityBunfungus.MAX_TRANSFORM_TIME * .7F + .3F;
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase e, float partial) {
        ItemStack held = e.getHeldItem();
        if (held == null) return;
        GL11.glPushMatrix();
        try {
            model.right_arm.parentedPostRender(1 / 16F);
            GL11.glTranslatef(.3F, .45F, -.15F);
            GL11.glRotatef(90, 0, 1, 0);
            GL11.glRotatef(-90, 1, 0, 0);
            GL11.glScalef(.6F, .6F, .6F);
            GL11.glTranslatef(-.5F, -.5F, 1 / 32F);
            renderManager.itemRenderer.renderItem(e, held, 0);
        } finally {
            GL11.glPopMatrix();
        }
    }
}

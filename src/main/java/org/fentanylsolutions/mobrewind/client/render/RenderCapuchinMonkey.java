/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelAncientDart;
import org.fentanylsolutions.mobrewind.client.model.ModelCapuchinMonkey;
import org.fentanylsolutions.mobrewind.common.entity.EntityCapuchinMonkey;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderCapuchinMonkey extends RenderLiving {

    private static final ResourceLocation[] TEXTURES = {
        new ResourceLocation("mobrewind:textures/entity/capuchin_monkey_0.png"),
        new ResourceLocation("mobrewind:textures/entity/capuchin_monkey_1.png"),
        new ResourceLocation("mobrewind:textures/entity/capuchin_monkey_2.png"),
        new ResourceLocation("mobrewind:textures/entity/capuchin_monkey_3.png") };
    private static final ResourceLocation DART = new ResourceLocation("mobrewind:textures/entity/ancient_dart.png");
    private final ModelCapuchinMonkey model;
    private final ModelAncientDart dartModel = new ModelAncientDart();

    public RenderCapuchinMonkey() {
        super(new ModelCapuchinMonkey(), .25F);
        model = (ModelCapuchinMonkey) mainModel;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURES[((EntityCapuchinMonkey) e).getVariant()];
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.8F, .8F, .8F);
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase e, float partial) {
        EntityCapuchinMonkey monkey = (EntityCapuchinMonkey) e;
        if (e.isInvisible() || !monkey.hasDart()
            && (monkey.getAnimation() != EntityCapuchinMonkey.ANIMATION_THROW || monkey.getAnimationTick() > 5)) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            // Use the actual baby model transform; upstream's .35 held-item layer disagrees with its .5 body.
            if (monkey.isChild()) {
                GL11.glScalef(.5F, .5F, .5F);
                GL11.glTranslatef(0, 1.5F, .125F);
            }
            model.arm_right.parentedPostRender(1 / 16F);
            if (monkey.hasDart()) {
                float angle = 0;
                if (monkey.getAnimation() == EntityCapuchinMonkey.ANIMATION_THROW)
                    angle = monkey.getAnimationTick() < 6 ? Math.min(3, monkey.getAnimationTick() + partial) * 60
                        : (12 - monkey.getAnimationTick() - partial) * 30;
                GL11.glTranslatef(0, .5F, 0);
                GL11.glScalef(1.2F, 1.2F, 1.2F);
                GL11.glRotatef(angle, 1, 0, 0);
                bindTexture(DART);
                dartModel.render(monkey, 0, 0, 0, 0, 0, 1 / 16F);
            } else {
                GL11.glTranslatef(.125F, .5F, .1F);
                GL11.glRotatef(-2.5F, 0, 1, 0);
                GL11.glRotatef(-90, 1, 0, 0);
                GL11.glScalef(.5F, .5F, .5F);
                renderManager.itemRenderer.renderItem(monkey, new ItemStack(Blocks.cobblestone), 0);
            }
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }
}

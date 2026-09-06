/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelKomodoDragon;
import org.fentanylsolutions.mobrewind.common.entity.EntityKomodoDragon;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderKomodoDragon extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/komodo_dragon.png"),
        SADDLE = new ResourceLocation("mobrewind:textures/entity/komodo_dragon_saddle.png"),
        MAID = new ResourceLocation("mobrewind:textures/entity/komodo_dragon_maid.png");
    private final ModelKomodoDragon saddle = new ModelKomodoDragon(.5F), maid = new ModelKomodoDragon(.3F);

    public RenderKomodoDragon() {
        super(new ModelKomodoDragon(0), .6F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float partial) {
        EntityKomodoDragon dragon = (EntityKomodoDragon) entity;
        if (entity.isInvisible() || pass > 1 || pass == 0 && !dragon.isMaid() || pass == 1 && !dragon.isSaddled())
            return -1;
        ModelKomodoDragon model = pass == 0 ? maid : saddle;
        setRenderPassModel(model);
        model.prepareMobModel(dragon, 0, 0, partial);
        bindTexture(pass == 0 ? MAID : SADDLE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, 1);
        return 1;
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }
}

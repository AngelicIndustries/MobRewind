/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelGiantSquid;
import industries.angelic.mobrewind.common.entity.EntityGiantSquid;

/**
 * Alex's Mobs' giant squid renderer: its body faces back from where it swims, it never tips over when it dies, and
 * shallow water fades it toward its pale, depressurized skin.
 */
@SideOnly(Side.CLIENT)
public final class RenderGiantSquid extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/giant_squid.png"),
        BLUE = new ResourceLocation("mobrewind:textures/entity/giant_squid_blue.png"),
        DEPRESSURIZED = new ResourceLocation("mobrewind:textures/entity/giant_squid_depressurized.png");

    public RenderGiantSquid() {
        super(new ModelGiantSquid(), 1.0F);
        setRenderPassModel(mainModel);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityGiantSquid) e).isBlue() ? BLUE : TEXTURE;
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float bodyYaw, float partial) {
        EntityGiantSquid squid = (EntityGiantSquid) e;
        float yaw = squid.prevRotationYaw + (squid.rotationYaw - squid.prevRotationYaw) * partial + 180;
        GL11.glRotatef(180 - yaw, 0, 1, 0);
    }

    /** The depressurized skin over the rest, as opaque as the water above it is shallow. */
    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        if (pass != 0) return -1;
        EntityGiantSquid squid = (EntityGiantSquid) e;
        float alpha = squid.prevDepressurization + (squid.getDepressurization() - squid.prevDepressurization) * partial;
        if (alpha <= 0) return -1;
        bindTexture(DEPRESSURIZED);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glAlphaFunc(GL11.GL_GREATER, .003921569F);
        GL11.glColor4f(1, 1, 1, alpha);
        return 1;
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

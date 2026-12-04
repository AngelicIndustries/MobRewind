/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelTerrapin;
import industries.angelic.mobrewind.common.entity.EntityTerrapin;
import industries.angelic.mobrewind.common.entity.TerrapinTypes;

/**
 * Alex's Mobs' terrapin renderer: its species' skin, or for the patterned kind its base, shell pattern and skin pattern
 * each tinted its own colour; a Koopa looks the part, and a spinning shell doesn't turn with its heading.
 */
@SideOnly(Side.CLIENT)
public final class RenderTerrapin extends RenderLiving {

    private static final ResourceLocation[] TYPES = new ResourceLocation[TerrapinTypes.values().length],
        SHELLS = new ResourceLocation[6], SKINS = new ResourceLocation[4];
    static {
        for (TerrapinTypes type : TerrapinTypes.values()) TYPES[type.ordinal()] = texture(type.texture);
        for (int i = 0; i < SHELLS.length; i++) SHELLS[i] = texture("overlay/terrapin_shell_pattern_" + i);
        for (int i = 0; i < SKINS.length; i++) SKINS[i] = texture("overlay/terrapin_skin_pattern_" + i);
    }

    public RenderTerrapin() {
        super(new ModelTerrapin(), .3F);
        setRenderPassModel(mainModel);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/terrapin/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityTerrapin terrapin = (EntityTerrapin) e;
        return TYPES[(terrapin.isKoopa() ? TerrapinTypes.KOOPA : terrapin.getTurtleType()).ordinal()];
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float partial) {
        if (!((EntityTerrapin) e).isSpinning()) GL11.glRotatef(180 - yaw, 0, 1, 0);
        if (e.deathTime > 0) {
            float f = MathHelper.sqrt_float((e.deathTime + partial - 1) / 20F * 1.6F);
            GL11.glRotatef(Math.min(f, 1) * getDeathMaxRotation(e), 0, 0, 1);
        }
    }

    /** The patterned kind's three tinted layers. */
    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        EntityTerrapin terrapin = (EntityTerrapin) e;
        if (pass > 2 || terrapin.getTurtleType() != TerrapinTypes.OVERLAY || terrapin.isKoopa()) return -1;
        int color;
        if (pass == 0) {
            bindTexture(TYPES[TerrapinTypes.OVERLAY.ordinal()]);
            color = terrapin.getTurtleColor();
        } else if (pass == 1) {
            bindTexture(SHELLS[Math.abs(terrapin.getShellType()) % SHELLS.length]);
            color = terrapin.getShellColor();
        } else {
            bindTexture(SKINS[Math.abs(terrapin.getSkinType()) % SKINS.length]);
            color = terrapin.getSkinColor();
        }
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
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

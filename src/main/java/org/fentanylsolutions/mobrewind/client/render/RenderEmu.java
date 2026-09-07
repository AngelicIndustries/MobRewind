package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelEmu;
import org.fentanylsolutions.mobrewind.common.entity.EntityEmu;
import org.lwjgl.opengl.GL11;

public final class RenderEmu extends RenderLiving {

    private static final ResourceLocation NORMAL = texture("emu"), BLUE = texture("emu_blue"),
        BLONDE = texture("emu_blonde"), BABY = texture("emu_baby"), BABY_BLONDE = texture("emu_baby_blonde");

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/" + name + ".png");
    }

    public RenderEmu() {
        super(new ModelEmu(), .45F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        EntityEmu e = (EntityEmu) entity;
        return e.getVariant() == 2 ? (e.isChild() ? BABY_BLONDE : BLONDE)
            : e.isChild() ? BABY : e.getVariant() == 1 ? BLUE : NORMAL;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.85F, .85F, .85F);
    }
}

/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelBison;
import industries.angelic.mobrewind.client.model.ModelBisonBaby;
import industries.angelic.mobrewind.common.entity.EntityBison;

/** Alex's Mobs' bison renderer: its calf model for calves, its shorn coat, and snow over it when snowy. */
@SideOnly(Side.CLIENT)
public final class RenderBison extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("bison"), SHEARED = texture("bison_sheared"),
        SNOWY = texture("bison_snowy"), BABY = texture("bison_baby"), BABY_SNOWY = texture("bison_baby_snowy");
    private final ModelBison adult = new ModelBison();
    private final ModelBisonBaby calf = new ModelBisonBaby();

    public RenderBison() {
        super(new ModelBison(), .8F);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/bison/" + name + ".png");
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        mainModel = renderPassModel = e.isChild() ? calf : adult;
        super.doRender(e, x, y, z, yaw, partial);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityBison bison = (EntityBison) e;
        return bison.isChild() ? BABY : bison.isSheared() ? SHEARED : TEXTURE;
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        if (pass != 0 || !((EntityBison) e).isSnowy()) return -1;
        bindTexture(e.isChild() ? BABY_SNOWY : SNOWY);
        return 1;
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase e, int pass, float partial) {
        return -1;
    }
}

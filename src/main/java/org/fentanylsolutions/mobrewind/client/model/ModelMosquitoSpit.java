package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Legacy model matching the seven two-pixel cubes used by Minecraft's modern Llama Spit model. */
public final class ModelMosquitoSpit extends ModelBase {

    private final ModelRenderer main;

    public ModelMosquitoSpit() {
        textureWidth = 64;
        textureHeight = 32;
        main = new ModelRenderer(this, 0, 0);
        main.addBox(-4, 0, 0, 2, 2, 2);
        main.addBox(0, -4, 0, 2, 2, 2);
        main.addBox(0, 0, -4, 2, 2, 2);
        main.addBox(0, 0, 0, 2, 2, 2);
        main.addBox(2, 0, 0, 2, 2, 2);
        main.addBox(0, 2, 0, 2, 2, 2);
        main.addBox(0, 0, 2, 2, 2, 2);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        main.render(scale);
    }
}

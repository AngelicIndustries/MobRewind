/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Alex's Mobs' pollen ball: a two-pixel cube. */
public final class ModelPollenBall extends ModelBase {

    private final ModelRenderer root;

    public ModelPollenBall() {
        textureWidth = 8;
        textureHeight = 8;
        root = new ModelRenderer(this, 0, 0);
        root.addBox(-1, -1, -1, 2, 2, 2);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        root.render(scale);
    }
}

/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelRockyRoller;
import industries.angelic.mobrewind.common.entity.EntityRockyRoller;

/** Alex's Mobs' rocky roller renderer: its eyes lit when angry, its shell alone while it rolls. */
@SideOnly(Side.CLIENT)
public final class RenderRockyRoller extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("rocky_roller"), ANGRY = texture("rocky_roller_angry"),
        ROLLING = texture("rocky_roller_rolling");

    public RenderRockyRoller() {
        super(new ModelRockyRoller(), .7F);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/rocky_roller/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityRockyRoller roller = (EntityRockyRoller) e;
        return roller.isRolling() ? ROLLING : roller.isAngry() ? ANGRY : TEXTURE;
    }
}

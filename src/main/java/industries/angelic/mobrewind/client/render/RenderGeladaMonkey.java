/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelGeladaMonkey;
import industries.angelic.mobrewind.common.entity.EntityGeladaMonkey;

/** Alex's Mobs' gelada monkey renderer: leaders bigger and maned, both red-chested when fighting. */
@SideOnly(Side.CLIENT)
public final class RenderGeladaMonkey extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("gelada_monkey"), ANGRY = texture("gelada_monkey_angry"),
        LEADER = texture("gelada_monkey_leader"), LEADER_ANGRY = texture("gelada_monkey_leader_angry");

    public RenderGeladaMonkey() {
        super(new ModelGeladaMonkey(), .45F);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/gelada_monkey/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityGeladaMonkey monkey = (EntityGeladaMonkey) e;
        return monkey.isLeader() ? monkey.isAggro() ? LEADER_ANGRY : LEADER : monkey.isAggro() ? ANGRY : TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        float scale = ((EntityGeladaMonkey) e).getGeladaScale();
        GL11.glScalef(scale, scale, scale);
    }
}

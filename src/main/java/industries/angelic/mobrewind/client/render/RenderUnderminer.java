/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.TextureStitchEvent;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelUnderminerDwarf;
import industries.angelic.mobrewind.common.entity.EntityUnderminer;

/**
 * Alex's Mobs' underminer renderer: a see-through ghost, the dwarf or one of two plain miners, fading out as it
 * hides, pickaxe in hand, with ghostly cracks on the block it mimes mining.
 */
@SideOnly(Side.CLIENT)
public final class RenderUnderminer extends RenderLiving {

    private static final ResourceLocation DWARF = texture("underminer_dwarf"), MINER_0 = texture("underminer_0"),
        MINER_1 = texture("underminer_1");
    private static final IIcon[] CRACKS = new IIcon[10];
    private final ModelUnderminerDwarf dwarf;
    private final ModelBiped miner = new ModelBiped(0, 0, 64, 64);
    private float alpha = 1;

    public RenderUnderminer() {
        super(new ModelUnderminerDwarf(), .4F);
        dwarf = (ModelUnderminerDwarf) mainModel;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/" + name + ".png");
    }

    /** The ghostly crack textures, in the block atlas as vanilla's own are. */
    public static final class Cracks {

        @SubscribeEvent
        public void stitch(TextureStitchEvent.Pre event) {
            if (event.map.getTextureType() == 0) for (int i = 0; i < CRACKS.length; i++)
                CRACKS[i] = event.map.registerIcon("mobrewind:ghostly_pickaxe/destroy_stage_" + i);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityUnderminer underminer = (EntityUnderminer) e;
        return underminer.isDwarf() ? DWARF : underminer.getVariant() == 0 ? MINER_0 : MINER_1;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.925F, .925F, .925F);
    }

    @Override
    protected float getDeathMaxRotation(EntityLivingBase e) {
        return 0;
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partial) {
        EntityUnderminer underminer = (EntityUnderminer) entity;
        mainModel = underminer.isDwarf() ? dwarf : miner;
        boolean holding = entity.getHeldItem() != null;
        dwarf.holding = holding;
        miner.heldItemRight = holding ? 1 : 0;
        float hide = (underminer.prevHidingProgress
            + (underminer.hidingProgress - underminer.prevHidingProgress) * partial) * .1F;
        alpha = MathHelper.clamp_float((1 - hide) * .6F, 0, 1);
        shadowOpaque = .9F * alpha;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            if (!underminer.isFullyHidden()) super.doRender(entity, x, y, z, yaw, partial);
            state.restore();
            ChunkCoordinates mining = underminer.getMiningPos();
            if (mining != null) renderCracks(underminer, mining);
        } finally {
            state.restore();
        }
    }

    /** Translucent, the more so as it hides, as Alex's Mobs' ghost render type is. */
    @Override
    protected void renderModel(EntityLivingBase e, float swing, float amount, float age, float yaw, float pitch,
        float scale) {
        bindEntityTexture(e);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glAlphaFunc(GL11.GL_GREATER, .003921569F);
        GL11.glDepthMask(false);
        GL11.glColor4f(1, 1, 1, alpha);
        mainModel.render(e, swing, amount, age, yaw, pitch, scale);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glDepthMask(true);
        GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
        GL11.glDisable(GL11.GL_BLEND);
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase e, float partial) {
        ItemStack held = e.getHeldItem();
        if (held == null || ((EntityUnderminer) e).isFullyHidden()) return;
        GL11.glPushMatrix();
        try {
            if (mainModel == dwarf) {
                dwarf.rightArm.parentedPostRender(.0625F);
                GL11.glTranslatef(-.05F, .5F, .05F);
            } else {
                miner.bipedRightArm.postRender(.0625F);
                GL11.glTranslatef(-.0625F, .4375F, .0625F);
            }
            // RenderBiped's hold for a tool.
            float size = .625F;
            GL11.glScalef(size, -size, size);
            GL11.glRotatef(-100, 1, 0, 0);
            GL11.glRotatef(45, 0, 1, 0);
            renderManager.itemRenderer.renderItem(e, held, 0);
        } finally {
            GL11.glPopMatrix();
        }
    }

    /** Vanilla's block-breaking overlay, in the ghostly pickaxe's cracks, on the block it mimes mining. */
    private void renderCracks(EntityUnderminer underminer, ChunkCoordinates pos) {
        Block block = underminer.worldObj.getBlock(pos.posX, pos.posY, pos.posZ);
        int stage = Math.round((CRACKS.length - 1) * MathHelper.clamp_float(underminer.getMiningProgress(), 0, 1));
        if (CRACKS[stage] == null || block.getMaterial() == net.minecraft.block.material.Material.air) return;
        Minecraft.getMinecraft().renderEngine.bindTexture(TextureMap.locationBlocksTexture);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_DST_COLOR, GL11.GL_SRC_COLOR, 1, 0);
        GL11.glColor4f(1, 1, 1, .5F);
        GL11.glPolygonOffset(-3, -3);
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        Tessellator tessellator = Tessellator.instance;
        RenderBlocks blocks = new RenderBlocks(underminer.worldObj);
        tessellator.startDrawingQuads();
        tessellator.setTranslation(-RenderManager.renderPosX, -RenderManager.renderPosY, -RenderManager.renderPosZ);
        tessellator.disableColor();
        blocks.renderBlockUsingTexture(block, pos.posX, pos.posY, pos.posZ, CRACKS[stage]);
        tessellator.draw();
        tessellator.setTranslation(0, 0, 0);
        GL11.glPolygonOffset(0, 0);
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1, 1, 1, 1);
    }
}

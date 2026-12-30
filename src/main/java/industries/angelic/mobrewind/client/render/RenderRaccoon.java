/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.EnumSkyBlock;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelRaccoon;
import industries.angelic.mobrewind.common.entity.EntityRaccoon;

@SideOnly(Side.CLIENT)
public final class RenderRaccoon extends RenderLiving {

    private static final ResourceLocation NORMAL = texture("raccoon"), RIGBY = texture("raccoon_rigby"),
        EYES = texture("raccoon_eyes"), BANDANA = texture("raccoon_bandana");
    private final ModelRaccoon model;

    public RenderRaccoon() {
        super(new ModelRaccoon(), .4F);
        model = (ModelRaccoon) mainModel;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ((EntityRaccoon) entity).isRigby() ? RIGBY : NORMAL;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partial) {
        GL11.glScalef(.75F, .75F, .75F);
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partial) {
        EntityRaccoon raccoon = (EntityRaccoon) entity;
        if (raccoon.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
        try {
            if (glowing(raccoon)) {
                bindTexture(EYES);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glDepthMask(false);
                GL11.glColor4f(1, 1, 1, 1);
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
                AngelicaShaderCompat.emissive(() -> pose(raccoon));
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
                state.restore();
            }
            ItemStack item = raccoon.getHeldItem();
            if (item != null) {
                GL11.glPushMatrix();
                try {
                    if (raccoon.isChild()) {
                        GL11.glScalef(.5F, .5F, .5F);
                        GL11.glTranslatef(0, 1.5F, 0);
                    }
                    boolean hand = raccoon.begProgress > 0 || raccoon.standProgress > 0 || raccoon.washProgress > 0;
                    if (hand) {
                        model.arm_right.parentedPostRender(1 / 16F);
                        GL11.glTranslatef(.2F, .4F, 0);
                        GL11.glRotatef(
                            18 * (raccoon.prevWashProgress
                                + (raccoon.washProgress - raccoon.prevWashProgress) * partial),
                            1,
                            0,
                            0);
                    } else {
                        model.head.parentedPostRender(1 / 16F);
                        GL11.glTranslatef(0, .1F, -.35F);
                    }
                    GL11.glRotatef(-2.5F, 0, 1, 0);
                    GL11.glRotatef(-90, 1, 0, 0);
                    groundItem(raccoon, item);
                } finally {
                    GL11.glPopMatrix();
                    state.restore();
                }
            }
            int color = raccoon.getCarpetColor();
            if (color >= 0) {
                float[] rgb = EntitySheep.fleeceColorTable[color];
                bindTexture(BANDANA);
                GL11.glColor4f(rgb[0], rgb[1], rgb[2], 1);
                GL11.glDisable(GL11.GL_CULL_FACE);
                pose(raccoon);
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            state.restore();
        }
    }

    private void groundItem(EntityRaccoon entity, ItemStack stack) {
        GL11.glTranslatef(0, .125F, 0);
        GL11.glScalef(.5F, .5F, .5F);
        boolean custom = net.minecraftforge.client.MinecraftForgeClient
            .getItemRenderer(stack, net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED) != null;
        boolean block = stack.getItem() instanceof net.minecraft.item.ItemBlock
            && net.minecraft.client.renderer.RenderBlocks.renderItemIn3d(
                net.minecraft.block.Block.getBlockFromItem(stack.getItem())
                    .getRenderType());
        if (!custom && !block) {
            // Cancel only the ordinary legacy icon path's fixed equipped transform. Keep its tint/glint handling.
            GL11.glTranslatef(.4375F, -.4375F, .03125F);
            GL11.glRotatef(25, 0, 0, 1);
            GL11.glRotatef(-50, 0, 1, 0);
            GL11.glScalef(2 / 3F, 2 / 3F, 2 / 3F);
            GL11.glTranslatef(0, .3F, 0);
        } else if (block && !custom) GL11.glScalef(.5F, .5F, .5F);
        for (int pass = 0; pass < stack.getItem()
            .getRenderPasses(stack.getItemDamage()); pass++) {
            int color = stack.getItem()
                .getColorFromItemStack(stack, pass);
            GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
            renderManager.itemRenderer.renderItem(entity, stack, pass);
        }
    }

    private void pose(EntityRaccoon entity) {
        GL11.glPushMatrix();
        try {
            if (entity.isChild()) {
                model.head.setScale(1.65F, 1.65F, 1.65F);
                model.head.setShouldScaleChildren(true);
                GL11.glScalef(.5F, .5F, .5F);
                GL11.glTranslatef(0, 1.5F, 0);
            }
            model.root.render(1 / 16F);
        } finally {
            model.head.setScale(1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    private boolean glowing(EntityRaccoon entity) {
        if (entity.isRigby()) return false;
        int x = MathHelper.floor_double(entity.posX), y = MathHelper.floor_double(entity.posY),
            z = MathHelper.floor_double(entity.posZ);
        if (!entity.worldObj.getBlock(x, y, z)
            .isOpaqueCube()) y++;
        int block = entity.worldObj.getSavedLightValue(EnumSkyBlock.Block, x, y, z);
        long time = entity.worldObj.getWorldTime() % 24000;
        return (time >= 13000 && time <= 22000 ? block
            : Math.max(block, entity.worldObj.getSavedLightValue(EnumSkyBlock.Sky, x, y, z))) < 7;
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

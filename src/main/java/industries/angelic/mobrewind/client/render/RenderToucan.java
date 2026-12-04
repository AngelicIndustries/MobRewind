/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import industries.angelic.mobrewind.client.model.ModelToucan;
import industries.angelic.mobrewind.common.entity.EntityToucan;

/**
 * Alex's Mobs' toucan renderer: one of four plumages, gold when golden, Sam's for one named so, an enchanted shimmer
 * and the fruit it holds in its beak.
 */
public final class RenderToucan extends RenderLiving {

    private static final ResourceLocation[] VARIANTS = { texture("toucan_0"), texture("toucan_1"), texture("toucan_2"),
        texture("toucan_3") };
    private static final ResourceLocation GOLDEN = texture("toucan_gold"), SAM = texture("toucan_sam");

    public RenderToucan() {
        this(new ModelToucan());
    }

    private RenderToucan(ModelToucan model) {
        super(model, .2F);
        setRenderPassModel(model);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/toucan/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityToucan toucan = (EntityToucan) e;
        return toucan.isSam() ? SAM : toucan.isGolden() ? GOLDEN : VARIANTS[toucan.getVariant() & 3];
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.9F, .9F, .9F);
    }

    /** An enchanted toucan shimmers like an enchanted item, by vanilla's armor glint pass. */
    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        if (pass != 0 || !((EntityToucan) e).isEnchanted()) return -1;
        bindTexture(GOLDEN);
        return 15;
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase e, int pass, float partial) {
        return -1;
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

    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partial) {
        EntityToucan bird = (EntityToucan) entity;
        ItemStack stack = bird.getHeldItem();
        if (stack == null || bird.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            if (bird.isChild()) {
                GL11.glScalef(.5F, .5F, .5F);
                GL11.glTranslatef(0, 1.5F, 0);
            }
            ModelToucan model = (ModelToucan) mainModel;
            model.root.postRender(1 / 16F);
            model.body.postRender(1 / 16F);
            model.head.postRender(1 / 16F);
            GL11.glTranslatef(-.07F, -.1F, -.25F);
            GL11.glRotatef(-45, 0, 1, 0);
            GL11.glRotatef(-90, 1, 0, 0);
            GL11.glScalef(.5F, .5F, .5F);
            boolean custom = net.minecraftforge.client.MinecraftForgeClient
                .getItemRenderer(stack, net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED) != null;
            boolean block = stack.getItem() instanceof net.minecraft.item.ItemBlock
                && net.minecraft.client.renderer.RenderBlocks.renderItemIn3d(
                    net.minecraft.block.Block.getBlockFromItem(stack.getItem())
                        .getRenderType());
            if (!custom && !block) {
                // Same verified GROUND bridge as Raccoon: undo only the legacy icon's equipped transform.
                GL11.glTranslatef(.4375F, -.4375F, .03125F);
                GL11.glRotatef(25, 0, 0, 1);
                GL11.glRotatef(-50, 0, 1, 0);
                GL11.glScalef(2 / 3F, 2 / 3F, 2 / 3F);
                GL11.glTranslatef(0, .3F, 0);
            } else if (block && !custom) GL11.glScalef(.5F, .5F, .5F);
            int passes = stack.getItem()
                .requiresMultipleRenderPasses()
                    ? stack.getItem()
                        .getRenderPasses(stack.getItemDamage())
                    : 1;
            for (int pass = 0; pass < passes; pass++) {
                int color = stack.getItem()
                    .getColorFromItemStack(stack, pass);
                GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
                renderManager.itemRenderer.renderItem(bird, stack, pass);
            }
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}

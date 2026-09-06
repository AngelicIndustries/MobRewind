/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.ForgeHooksClient;

import org.fentanylsolutions.mobrewind.api.mimicube.MimicubeRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelMimicube;
import org.fentanylsolutions.mobrewind.common.entity.EntityMimicube;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderMimicube extends RenderLiving {

    private static final ResourceLocation BASE = new ResourceLocation("mobrewind:textures/entity/mimicube.png");
    private static final ResourceLocation OUTER = new ResourceLocation("mobrewind:textures/entity/mimicube_outer.png");
    private static final ResourceLocation GLINT = new ResourceLocation("textures/misc/enchanted_item_glint.png");
    private final ModelMimicube model;
    private final ModelBiped helmetModel = new ModelBiped(1);

    public RenderMimicube() {
        super(new ModelMimicube(), .5F);
        model = (ModelMimicube) mainModel;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return BASE;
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
    protected void renderEquippedItems(EntityLivingBase e, float partial) {
        if (e.isInvisible()) return;
        EntityMimicube cube = (EntityMimicube) e;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            helmet(cube, partial);
            held(cube, cube.getHeldItem(), false, partial);
            held(cube, cube.getOffhandItem(), true, partial);
            // The shell is the final layer, so equipment remains visibly suspended inside it.
            bindTexture(OUTER);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glDepthMask(true);
            model.root.render(1 / 16F);
        } finally {
            state.restore();
        }
    }

    private void held(EntityMimicube cube, ItemStack stack, boolean left, float partial) {
        if (stack == null || stack.stackSize <= 0) return;
        GL11.glPushMatrix();
        try {
            model.innerbody.parentedPostRender(1 / 16F);
            float swap = left ? lerp(cube.prevLeftSwapProgress, cube.leftSwapProgress, partial)
                : lerp(cube.prevRightSwapProgress, cube.rightSwapProgress, partial);
            swap *= .2F;
            float age = cube.ticksExisted + partial;
            double bob = (left ? Math.sin(age * .1) : Math.cos(age * .1)) * .1 + .1;
            GL11.glTranslated(left ? .45 : -.5, .1 - bob, -.1);
            float scale = .9F * (1 - swap);
            if (scale <= 0) return;
            GL11.glScalef(scale, scale, scale);
            GL11.glRotatef(180, 1, 0, 0);
            GL11.glRotatef(180, 0, 1, 0);
            if (MimicubeRegistry.isShield(stack)) {
                GL11.glTranslatef(left ? -.2F : -.1F, 0, -.4F);
                GL11.glRotatef(90, 0, 1, 0);
            }
            GL11.glRotatef(left ? 10 : -10, 0, 0, 1);
            GL11.glRotatef(
                360 * swap - (left ? 0 : 40 * lerp(cube.prevAttackProgress, cube.attackProgress, partial)),
                1,
                0,
                0);
            // 1.7 icons are anchored at their corner; center the source's floating hand display.
            GL11.glTranslatef(-.25F, -.25F, 0);
            GL11.glScalef(.5F, .5F, .5F);
            for (int pass = 0; pass < stack.getItem()
                .getRenderPasses(stack.getItemDamage()); pass++) {
                int color = stack.getItem()
                    .getColorFromItemStack(stack, pass);
                float tint = 1 - swap;
                GL11.glColor4f(
                    (color >> 16 & 255) / 255F * tint,
                    (color >> 8 & 255) / 255F * tint,
                    (color & 255) / 255F * tint,
                    1);
                renderManager.itemRenderer.renderItem(cube, stack, pass);
            }
            GL11.glColor4f(1, 1, 1, 1);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void helmet(EntityMimicube cube, float partial) {
        ItemStack stack = cube.getEquipmentInSlot(4);
        if (stack == null || !(stack.getItem() instanceof ItemArmor) || ((ItemArmor) stack.getItem()).armorType != 0)
            return;
        ItemArmor item = (ItemArmor) stack.getItem();
        ModelBiped armor = ForgeHooksClient.getArmorModel(cube, stack, 0, helmetModel);
        if (armor == null) armor = helmetModel;
        ModelRenderer[] parts = { armor.bipedHead, armor.bipedHeadwear, armor.bipedBody, armor.bipedLeftArm,
            armor.bipedRightArm, armor.bipedLeftLeg, armor.bipedRightLeg };
        boolean[] visibility = new boolean[parts.length];
        for (int i = 0; i < parts.length; i++) {
            visibility[i] = parts[i].showModel;
            parts[i].showModel = i < 2;
        }
        GL11.glPushMatrix();
        try {
            float swap = lerp(cube.prevHelmetSwapProgress, cube.helmetSwapProgress, partial) * .2F;
            model.innerbody.parentedPostRender(1 / 16F);
            GL11.glTranslatef(0, armor == helmetModel ? -.75F : .25F, 0);
            float scale = 1 + .3F * (1 - swap);
            GL11.glScalef(scale, scale, scale);
            GL11.glRotatef(360 * swap, 0, 1, 0);
            bindTexture(RenderBiped.getArmorResource(cube, stack, 0, null));
            int color = item.getColor(stack);
            float tint = 1 - swap;
            GL11.glColor4f(
                (color >> 16 & 255) / 255F * tint,
                (color >> 8 & 255) / 255F * tint,
                (color & 255) / 255F * tint,
                1);
            armor.render(cube, 0, 0, cube.ticksExisted + partial, 0, 0, 1 / 16F);
            if (color != -1) {
                bindTexture(RenderBiped.getArmorResource(cube, stack, 0, "overlay"));
                GL11.glColor4f(tint, tint, tint, 1);
                armor.render(cube, 0, 0, cube.ticksExisted + partial, 0, 0, 1 / 16F);
            }
            if (stack.isItemEnchanted()) {
                bindTexture(GLINT);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glDepthFunc(GL11.GL_EQUAL);
                GL11.glDepthMask(false);
                GL11.glBlendFunc(GL11.GL_SRC_COLOR, GL11.GL_ONE);
                GL11.glColor4f(.38F, .19F, .608F, 1);
                for (int pass = 0; pass < 2; pass++) {
                    GL11.glMatrixMode(GL11.GL_TEXTURE);
                    GL11.glPushMatrix();
                    GL11.glLoadIdentity();
                    GL11.glScalef(1 / 3F, 1 / 3F, 1 / 3F);
                    GL11.glRotatef(30 - pass * 60, 0, 0, 1);
                    GL11.glTranslatef(0, (cube.ticksExisted + partial) * (.001F + pass * .003F) * 20, 0);
                    GL11.glMatrixMode(GL11.GL_MODELVIEW);
                    try {
                        armor.render(cube, 0, 0, cube.ticksExisted + partial, 0, 0, 1 / 16F);
                    } finally {
                        GL11.glMatrixMode(GL11.GL_TEXTURE);
                        GL11.glPopMatrix();
                        GL11.glMatrixMode(GL11.GL_MODELVIEW);
                    }
                }
                GL11.glDepthFunc(GL11.GL_LEQUAL);
                GL11.glDepthMask(true);
                GL11.glEnable(GL11.GL_LIGHTING);
                GL11.glDisable(GL11.GL_BLEND);
            }
            GL11.glColor4f(1, 1, 1, 1);
        } finally {
            GL11.glPopMatrix();
            for (int i = 0; i < parts.length; i++) parts[i].showModel = visibility[i];
        }
    }

    private static float lerp(float before, float now, float partial) {
        return before + (now - before) * partial;
    }
}

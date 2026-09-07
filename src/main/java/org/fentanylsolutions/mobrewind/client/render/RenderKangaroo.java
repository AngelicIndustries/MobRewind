/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.ForgeHooksClient;

import org.fentanylsolutions.mobrewind.client.model.ModelKangaroo;
import org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;

/** Source layers with instance-local pouch rendering and restored provider model/GL state. */
public final class RenderKangaroo extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/kangaroo.png"),
        GLINT = new ResourceLocation("minecraft:textures/misc/enchanted_item_glint.png");
    private final ModelKangaroo model;
    private final ModelBiped defaultArmor = new ModelBiped(1);
    private final boolean pouchRender;
    private RenderKangaroo babyRenderer;

    public RenderKangaroo() {
        this(false);
    }

    private RenderKangaroo(boolean pouch) {
        this(new ModelKangaroo(), pouch);
    }

    private RenderKangaroo(ModelKangaroo model, boolean pouch) {
        super(model, pouch ? 0 : .5F);
        this.model = model;
        pouchRender = pouch;
        model.renderOnlyHead = pouch;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        if (!pouchRender && e.isChild() && e.ridingEntity instanceof EntityKangaroo) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }

    @Override
    protected void passSpecialRender(EntityLivingBase e, double x, double y, double z) {
        if (!pouchRender) super.passSpecialRender(e, x, y, z);
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partial) {
        EntityKangaroo p = (EntityKangaroo) entity;
        if (pouchRender) return;
        if (p.isRoger()) halo(p, partial);
        if (!p.isChild()) {
            armor(p, p.getEquipmentInSlot(4), true, partial);
            armor(p, p.getEquipmentInSlot(3), false, partial);
        }
        ItemStack held = p.getHeldItem();
        if (held != null) {
            GL11.glPushMatrix();
            try {
                if (p.isChild()) {
                    GL11.glScalef(.5F, .5F, .5F);
                    GL11.glTranslatef(0, 1.5F, 0);
                }
                (p.isLeftHanded() ? model.arm_left : model.arm_right).parentedPostRender(1 / 16F);
                GL11.glTranslatef(0, .75F, -.125F);
                GL11.glRotatef(-110, 1, 0, 0);
                GL11.glRotatef(180, 0, 1, 0);
                GL11.glScalef(.8F, .8F, .8F);
                heldTransform(held, p.isLeftHanded());
                item(p, held);
            } finally {
                GL11.glPopMatrix();
            }
        }
        if (!p.isChild() && p.riddenByEntity instanceof EntityKangaroo
            && ((EntityKangaroo) p.riddenByEntity).isChild()) {
            EntityKangaroo baby = (EntityKangaroo) p.riddenByEntity;
            if (babyRenderer == null) {
                babyRenderer = new RenderKangaroo(true);
                babyRenderer.setRenderManager(renderManager);
            }
            GL11.glPushMatrix();
            try {
                model.body.parentedPostRender(1 / 16F);
                GL11.glTranslatef(0, 1.12F, -.3F);
                GL11.glRotatef(180, 0, 0, 1);
                GL11.glRotatef(
                    baby.prevRotationYaw + (baby.rotationYaw - baby.prevRotationYaw) * partial + 180,
                    0,
                    1,
                    0);
                babyRenderer.doRender(baby, 0, 0, 0, 0, partial);
            } finally {
                GL11.glPopMatrix();
            }
        }
    }

    private static void heldTransform(ItemStack stack, boolean left) {
        // Retain mod-provided renderers and block models; vanilla icons need modern display transforms.
        if (stack.getItem() instanceof net.minecraft.item.ItemBlock || net.minecraftforge.client.MinecraftForgeClient
            .getItemRenderer(stack, net.minecraftforge.client.IItemRenderer.ItemRenderType.EQUIPPED) != null) return;
        boolean tool = stack.getItem() instanceof net.minecraft.item.ItemSword
            || stack.getItem() instanceof net.minecraft.item.ItemTool;
        GL11.glTranslatef(0, tool ? .25F : .1875F, tool ? .03125F : .0625F);
        if (tool) {
            GL11.glRotatef(left ? 90 : -90, 0, 1, 0);
            GL11.glRotatef(left ? -55 : 55, 0, 0, 1);
        }
        float scale = tool ? .85F : .55F;
        GL11.glScalef(scale, scale, scale);
        GL11.glTranslatef(-.5F, -.5F, 1 / 32F);
        // Undo ItemRenderer's legacy corner anchor / Z335 / Y50 / 1.5 scale / Y-.3 preamble.
        GL11.glTranslatef(.9375F, .0625F, 0);
        GL11.glRotatef(-335, 0, 0, 1);
        GL11.glRotatef(-50, 0, 1, 0);
        GL11.glScalef(1 / 1.5F, 1 / 1.5F, 1 / 1.5F);
        GL11.glTranslatef(0, .3F, 0);
    }

    private void item(EntityKangaroo p, ItemStack s) {
        for (int pass = 0; pass < s.getItem()
            .getRenderPasses(s.getItemDamage()); pass++) {
            int c = s.getItem()
                .getColorFromItemStack(s, pass);
            color(c);
            renderManager.itemRenderer.renderItem(p, s, pass);
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void halo(EntityKangaroo p, float partial) {
        GL11.glPushMatrix();
        try {
            model.head.parentedPostRender(1 / 16F);
            float bob = .1F * (float) Math.sin((p.ticksExisted + partial) * .1F) + (p.isChild() ? .2F : 0);
            GL11.glTranslatef(0, -.75F - bob, -.2F);
            GL11.glRotatef(90, 1, 0, 0);
            GL11.glScalef(.65F, .65F, .65F);
            GL11.glTranslatef(-.5F, -.25F, 1 / 32F);
            ItemStack halo = new ItemStack(ModItems.HALO);
            IIcon icon = p.getItemIcon(halo, 0);
            if (icon == null) return;
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(
                    Minecraft.getMinecraft()
                        .getTextureManager()
                        .getResourceLocation(halo.getItemSpriteNumber()));
            GL11.glColor4f(1, 1, 1, 1);
            ItemRenderer.renderItemIn2D(
                Tessellator.instance,
                icon.getMaxU(),
                icon.getMinV(),
                icon.getMinU(),
                icon.getMaxV(),
                icon.getIconWidth(),
                icon.getIconHeight(),
                1 / 16F);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void armor(EntityKangaroo p, ItemStack stack, boolean helmet, float partial) {
        if (stack == null) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            (helmet ? model.head : model.chest).parentedPostRender(1 / 16F);
            if (!(stack.getItem() instanceof ItemArmor)) {
                if (helmet) {
                    GL11.glTranslatef(0, -.2F, -.1F);
                    GL11.glRotatef(180, 1, 0, 0);
                    GL11.glRotatef(180, 0, 1, 0);
                    item(p, stack);
                }
                return;
            }
            if (helmet) {
                GL11.glTranslatef(0, .015F + (stack.getItem() == ModItems.FEDORA ? .05F : 0), -.05F);
                GL11.glScalef(.7F, .7F, .7F);
            } else GL11.glTranslatef(0, .25F, 0);
            ModelBiped a = ForgeHooksClient.getArmorModel(p, stack, helmet ? 0 : 1, defaultArmor);
            if (a == null) a = defaultArmor;
            ModelRenderer[] parts = { a.bipedHead, a.bipedHeadwear, a.bipedBody, a.bipedLeftArm, a.bipedRightArm,
                a.bipedLeftLeg, a.bipedRightLeg };
            float[][] poses = new float[parts.length][6];
            boolean[] visible = new boolean[parts.length];
            for (int i = 0; i < parts.length; i++) {
                ModelRenderer b = parts[i];
                visible[i] = b.showModel;
                poses[i] = new float[] { b.rotationPointX, b.rotationPointY, b.rotationPointZ, b.rotateAngleX,
                    b.rotateAngleY, b.rotateAngleZ };
                b.showModel = helmet ? i < 2 : i >= 2 && i < 5;
            }
            try {
                if (helmet) for (int i = 0; i < 2; i++) {
                    parts[i].setRotationPoint(0, 0, 0);
                    parts[i].rotateAngleX = parts[i].rotateAngleY = parts[i].rotateAngleZ = 0;
                }
                else {
                    a.bipedBody.setRotationPoint(0, .25F, -7.6F);
                    a.bipedBody.rotateAngleX = (float) Math.PI / 2;
                    a.bipedBody.rotateAngleY = a.bipedBody.rotateAngleZ = 0;
                    float sit = p.prevSitProgress + (p.sitProgress - p.prevSitProgress) * partial;
                    arm(a.bipedLeftArm, model.arm_left, sit);
                    arm(a.bipedRightArm, model.arm_right, sit);
                }
                bindTexture(RenderBiped.getArmorResource(p, stack, helmet ? 0 : 1, null));
                int tint = ((ItemArmor) stack.getItem()).getColor(stack);
                color(tint);
                armorParts(a, helmet);
                if (tint != -1) {
                    bindTexture(RenderBiped.getArmorResource(p, stack, helmet ? 0 : 1, "overlay"));
                    GL11.glColor4f(1, 1, 1, 1);
                    armorParts(a, helmet);
                }
                if (stack.isItemEnchanted()) glint(p, a, helmet, partial);
            } finally {
                for (int i = 0; i < parts.length; i++) {
                    ModelRenderer b = parts[i];
                    float[] old = poses[i];
                    b.showModel = visible[i];
                    b.setRotationPoint(old[0], old[1], old[2]);
                    b.rotateAngleX = old[3];
                    b.rotateAngleY = old[4];
                    b.rotateAngleZ = old[5];
                }
            }
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    private static void arm(ModelRenderer target, AdvancedModelBox from, float sit) {
        target.setRotationPoint(from.rotationPointX, from.rotationPointY - 4 + sit * .25F, from.rotationPointZ - .5F);
        target.rotateAngleX = from.rotateAngleX;
        target.rotateAngleY = from.rotateAngleY;
        target.rotateAngleZ = from.rotateAngleZ;
    }

    private static void armorParts(ModelBiped a, boolean helmet) {
        if (helmet) {
            a.bipedHead.render(1 / 16F);
            a.bipedHeadwear.render(1 / 16F);
        } else {
            a.bipedLeftArm.render(1 / 16F);
            a.bipedRightArm.render(1 / 16F);
            GL11.glPushMatrix();
            try {
                GL11.glScalef(1.1F, 1.65F, 1.1F);
                a.bipedBody.render(1 / 16F);
            } finally {
                GL11.glPopMatrix();
            }
        }
    }

    private void glint(EntityKangaroo p, ModelBiped a, boolean helmet, float partial) {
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
            try {
                GL11.glLoadIdentity();
                GL11.glScalef(1 / 3F, 1 / 3F, 1 / 3F);
                GL11.glRotatef(30 - pass * 60, 0, 0, 1);
                GL11.glTranslatef(0, (p.ticksExisted + partial) * (.001F + pass * .003F) * 20, 0);
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
                armorParts(a, helmet);
            } finally {
                GL11.glMatrixMode(GL11.GL_TEXTURE);
                GL11.glPopMatrix();
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
            }
        }
    }

    private static void color(int c) {
        GL11.glColor4f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 1);
    }
}

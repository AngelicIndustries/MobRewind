/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Source ceiling-sensing acceleration; ordinary gravity and sneaking release remain active. */
public final class PotionClinging extends Potion {

    PotionClinging(int id) {
        super(id, false, 0xBD4B4B);
        setPotionName("potion.clinging");
    }

    public static boolean isUpsideDown(EntityLivingBase e) {
        if (e == null || e.worldObj == null || e.onGround) return false;
        int x = MathHelper.floor_double(e.posX), y = MathHelper.floor_double(e.boundingBox.maxY + 1.51F),
            z = MathHelper.floor_double(e.posZ);
        return e.isCollidedVertically || e.worldObj.blockExists(x, y, z) && e.worldObj.getBlock(x, y, z)
            .isSideSolid(e.worldObj, x, y, z, ForgeDirection.DOWN) || ceilingContact(e);
    }

    /**
     * Player movement packets can erase the server collision flag while still touching a thin roof.
     * Test actual geometry rather than inventing an upward move or changing the player's physical box.
     */
    private static boolean ceilingContact(EntityLivingBase e) {
        net.minecraft.util.AxisAlignedBB b = e.boundingBox;
        int y = MathHelper.floor_double(b.maxY);
        if (!e.worldObj.checkChunksExist(
            MathHelper.floor_double(b.minX),
            y,
            MathHelper.floor_double(b.minZ),
            MathHelper.floor_double(b.maxX),
            y,
            MathHelper.floor_double(b.maxZ))) return false;
        return !e.worldObj.getCollidingBoundingBoxes(
            e,
            net.minecraft.util.AxisAlignedBB
                .getBoundingBox(b.minX + .0001, b.maxY, b.minZ + .0001, b.maxX - .0001, b.maxY + .002, b.maxZ - .0001))
            .isEmpty();
    }

    public static boolean active(EntityLivingBase e) {
        return ModEffects.CLINGING != null && e.isPotionActive(ModEffects.CLINGING) && isUpsideDown(e);
    }

    public static boolean playerAttached(EntityLivingBase e) {
        return e instanceof net.minecraft.entity.player.EntityPlayer && e.ridingEntity == null
            && e.isEntityAlive()
            && active(e);
    }

    public static float absolutePlayerEye(EntityLivingBase e) {
        return Math.max(.05F, e.height - 1.62F);
    }

    public static float playerEye(net.minecraft.entity.player.EntityPlayer p, float normal) {
        if (!playerAttached(p)) return normal;
        // Local client posY already contains1.62 and Forge getPosition adds eye-defaultEye.
        // Remote players and server players are feet-based; never change posY/yOffset to move the camera.
        return p.worldObj.isRemote && p.yOffset > 1 ? normal + absolutePlayerEye(p) - 1.62F : absolutePlayerEye(p);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return duration > 0;
    }

    @Override
    public void performEffect(EntityLivingBase e, int amplifier) {
        if (!isUpsideDown(e)) return;
        e.fallDistance = 0;
        if (!e.isSneaking()) {
            if (!e.isCollidedHorizontally) e.motionY += .3F;
            e.motionX *= .998F;
            e.motionZ *= .998F;
        }
    }

    @Override
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        mc.getTextureManager()
            .bindTexture(new ResourceLocation("mobrewind:textures/mob_effect/clinging.png"));
        GL11.glColor4f(1, 1, 1, 1);
        Gui.func_146110_a(x + 6, y + 7, 0, 0, 18, 18, 18, 18);
    }
}

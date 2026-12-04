/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelRockyChestplateRolling;
import industries.angelic.mobrewind.common.event.AlexsArmorHandler;
import industries.angelic.mobrewind.common.item.ModItems;

/**
 * The client side of Alex's Mobs' later armor: the rock shell chestplate drawn as a rolling ball in place of its
 * wearer, and the flying fish boots, which launch their wearer out of the water when it jumps at the surface and let
 * it glide down after. Players move themselves, so the boots work where the jump key is.
 */
@SideOnly(Side.CLIENT)
public final class AlexsArmorClient {

    private static final ResourceLocation ROCKY = new ResourceLocation("mobrewind:textures/armor/rocky_chestplate.png");
    private static final String BOOST = "MobRewindFlyingFishBoost";
    private static final ModelRockyChestplateRolling BALL = new ModelRockyChestplateRolling();

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new AlexsArmorClient());
    }

    private AlexsArmorClient() {}

    private static java.lang.reflect.Field timer;

    /** Minecraft's private timer's partial tick, which 1.7.10's render events don't carry. */
    private static float partialTicks() {
        try {
            if (timer == null)
                timer = cpw.mods.fml.relauncher.ReflectionHelper.findField(Minecraft.class, "timer", "field_71428_T");
            return ((net.minecraft.util.Timer) timer.get(Minecraft.getMinecraft())).renderPartialTicks;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 1;
        }
    }

    @SubscribeEvent
    public void onRender(RenderLivingEvent.Pre event) {
        EntityLivingBase entity = event.entity;
        if (!AlexsArmorHandler.isRockyRolling(entity)) return;
        event.setCanceled(true);
        float partial = partialTicks();
        float yaw = entity.prevRenderYawOffset + (entity.renderYawOffset - entity.prevRenderYawOffset) * partial;
        float roll = entity.prevDistanceWalkedModified
            + (entity.distanceWalkedModified - entity.prevDistanceWalkedModified) * partial;
        GL11.glPushMatrix();
        GL11.glTranslated(event.x, event.y + entity.height * .5, event.z);
        GL11.glRotatef(180 + yaw, 0, 1, 0);
        GL11.glRotatef(180, 0, 0, 1);
        GL11.glRotatef(100 * roll, 1, 0, 0);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        Minecraft.getMinecraft().renderEngine.bindTexture(ROCKY);
        BALL.render(entity, 0, 0, entity.ticksExisted + partial, 0, 0, 1 / 16F);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingUpdateEvent event) {
        if (!(event.entityLiving instanceof EntityPlayerSP)) return;
        EntityPlayerSP player = (EntityPlayerSP) event.entityLiving;
        ItemStack boots = player.getEquipmentInSlot(1);
        if (boots == null || boots.getItem() != ModItems.FLYING_FISH_BOOTS) return;
        NBTTagCompound data = player.getEntityData();
        int boost = data.getInteger(BOOST);
        if (boost <= 15 && player.isInWater()
            && !player.onGround
            && waterAbove(player) < .4
            && player.movementInput.jump
            && !player.capabilities.isFlying) {
            boost = 35;
            float pitch = (float) Math.toRadians(player.rotationPitch),
                yaw = (float) Math.toRadians(player.rotationYawHead);
            float push = .5F + player.getRNG()
                .nextFloat() * 1.2F;
            player.motionX += -MathHelper.sin(yaw) * MathHelper.cos(pitch) * push;
            player.motionZ += MathHelper.cos(yaw) * MathHelper.cos(pitch) * push;
            player.motionY = .3 + player.getRNG()
                .nextFloat() * .3;
            player.rotationYaw = player.rotationYawHead;
        }
        if (boost > 0) {
            // Gliding: it falls a quarter slower each tick out of the water.
            if (!player.isInWater() && !player.onGround && player.motionY < 0) player.motionY *= .75;
            boost--;
        }
        data.setInteger(BOOST, boost);
    }

    /** How deep the water over its feet is. */
    private static double waterAbove(EntityLivingBase entity) {
        int x = MathHelper.floor_double(entity.posX), z = MathHelper.floor_double(entity.posZ);
        int y = MathHelper.floor_double(entity.boundingBox.minY);
        double top = entity.boundingBox.minY;
        while (entity.worldObj.getBlock(x, y, z)
            .getMaterial() == Material.water) {
            int meta = entity.worldObj.getBlockMetadata(x, y, z);
            top = y + 1 - (meta >= 8 ? 0 : (meta + 1) / 9F);
            y++;
        }
        return top - entity.boundingBox.minY;
    }
}

/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.api.straddler.StraddlerEvent;
import org.fentanylsolutions.mobrewind.common.entity.EntityStraddleboard;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Dyed two-layer source sprite. Placement snapshots one board, commits consumption only after accepted spawn. */
public final class ItemStraddleboard extends Item {

    private static final ThreadLocal<Boolean> PLACING = new ThreadLocal<>();
    @SideOnly(Side.CLIENT)
    private net.minecraft.util.IIcon overlay;

    public ItemStraddleboard() {
        setMaxStackSize(1);
        // Source declares 220 durability but never wears it. In 1.7 even a non-damageable Item with a positive
        // maxDamage accepts Unbreaking through ItemStack; keep the board genuinely non-damageable instead.
        setMaxDamage(0);
        setUnlocalizedName("straddleboard");
        setTextureName("mobrewind:straddleboard");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabTransport);
    }

    @Override
    public int getItemEnchantability() {
        return 1;
    }

    @Override
    public boolean isDamageable() {
        return false;
    }

    @Override
    public boolean isItemTool(ItemStack stack) {
        return true;
    }

    @Override
    public boolean onEntityItemUpdate(EntityItem item) {
        ((AccessorEntity) (Object) item).mobrewind$setImmuneToFire(true);
        return false;
    }

    public static boolean hasColor(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound()
            .getCompoundTag("display")
            .hasKey("color");
    }

    public static int color(ItemStack s) {
        return hasColor(s) ? s.getTagCompound()
            .getCompoundTag("display")
            .getInteger("color") & 0xFFFFFF : 0xADC3D7;
    }

    public static void setColor(ItemStack s, int color) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        NBTTagCompound display = s.getTagCompound()
            .getCompoundTag("display");
        display.setInteger("color", color & 0xFFFFFF);
        s.getTagCompound()
            .setTag("display", display);
    }

    @Override
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(net.minecraft.client.renderer.texture.IIconRegister icons) {
        super.registerIcons(icons);
        overlay = icons.registerIcon("mobrewind:straddleboard_overlay");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public net.minecraft.util.IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass == 0 ? itemIcon : overlay;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        return pass == 0 ? 0xFFFFFF : color(s);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote || Boolean.TRUE.equals(PLACING.get()) || stack.stackSize != 1) return stack;
        MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, true);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
            || !world.canMineBlock(player, hit.blockX, hit.blockY, hit.blockZ)
            || !player.canPlayerEdit(hit.blockX, hit.blockY, hit.blockZ, hit.sideHit, stack)) return stack;
        net.minecraft.util.Vec3 look = player.getLookVec();
        net.minecraft.util.Vec3 eye = net.minecraft.util.Vec3
            .createVectorHelper(player.posX, player.boundingBox.minY + player.getEyeHeight(), player.posZ);
        for (Object value : world.getEntitiesWithinAABBExcludingEntity(
            player,
            player.boundingBox.addCoord(look.xCoord * 5, look.yCoord * 5, look.zCoord * 5)
                .expand(1, 1, 1))) {
            net.minecraft.entity.Entity e = (net.minecraft.entity.Entity) value;
            double margin = e.getCollisionBorderSize();
            if (e.canBeCollidedWith() && e.boundingBox.expand(margin, margin, margin)
                .isVecInside(eye)) return stack;
        }
        place(world, player, stack, hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
        return stack;
    }

    public boolean place(World world, EntityPlayer player, ItemStack stack, double x, double y, double z) {
        if (world.isRemote || Boolean.TRUE.equals(PLACING.get())
            || player.getHeldItem() != stack
            || stack.stackSize != 1
            || !player.isEntityAlive()
            || !Double.isFinite(x + y + z)
            || player.getDistanceSq(x, y, z) > 64) return false;
        int bx = net.minecraft.util.MathHelper.floor_double(x), by = net.minecraft.util.MathHelper.floor_double(y),
            bz = net.minecraft.util.MathHelper.floor_double(z);
        if (player.worldObj != world || !world.blockExists(bx, by, bz)
            || !world.canMineBlock(player, bx, by, bz)
            || !player.canPlayerEdit(bx, by, bz, 1, stack)) return false;
        PLACING.set(true);
        try {
            ItemStack original = stack.copy();
            EntityStraddleboard board = new EntityStraddleboard(world);
            board.setPosition(x, y, z);
            board.rotationYaw = board.prevRotationYaw = player.rotationYaw;
            board.setItemStack(stack);
            board.setColor(color(stack));
            board.setDefaultColor(!hasColor(stack));
            if (MinecraftForge.EVENT_BUS.post(new StraddlerEvent(StraddlerEvent.Kind.BOARD_PLACE, board, player))
                || !world.getCollidingBoundingBoxes(board, board.boundingBox.contract(.1, .01, .1))
                    .isEmpty()
                || player.getHeldItem() != stack
                || !ItemStack.areItemStacksEqual(stack, original)
                || !world.spawnEntityInWorld(board)) return false;
            if (player.getHeldItem() != stack || !ItemStack.areItemStacksEqual(stack, original)
                || !player.isEntityAlive()
                || player.worldObj != world
                || board.isDead) {
                board.setDead();
                return false;
            }
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
            return true;
        } finally {
            PLACING.remove();
        }
    }
}

/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import java.util.List;
import java.util.Random;

import net.minecraft.block.BlockFalling;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.MobRewind;

/**
 * Alex's Mobs' sand circle: sand, or red sand at metadata 1, with a circle drawn in it, which falls as sand does and
 * breaks back into it. Standing on one keeps the sea bear off. On April Fools a stick draws one in sand.
 */
public final class BlockSandCircle extends BlockFalling {

    private IIcon[] tops, sides;

    public BlockSandCircle() {
        setBlockName("sand_circle");
        setHardness(.5F);
        setStepSound(soundTypeSand);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return Item.getItemFromBlock(Blocks.sand);
    }

    @Override
    public int damageDropped(int meta) {
        return meta & 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        tops = new IIcon[] { register.registerIcon("mobrewind:sand_circle"),
            register.registerIcon("mobrewind:red_sand_circle") };
        sides = new IIcon[] { register.registerIcon("sand"), register.registerIcon("red_sand") };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return (side == 1 ? tops : sides)[meta & 1];
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, 0));
        list.add(new ItemStack(item, 1, 1));
    }

    /** On April Fools a stick used on sand draws a circle in it. */
    public static final class Drawing {

        public static void register() {
            MinecraftForge.EVENT_BUS.register(new Drawing());
        }

        @SubscribeEvent
        public void use(PlayerInteractEvent event) {
            if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || !MobRewind.isAprilFools()) return;
            ItemStack held = event.entityPlayer.getHeldItem();
            World world = event.world;
            if (held == null || held.getItem() != Items.stick
                || world.getBlock(event.x, event.y, event.z) != Blocks.sand) return;
            event.setCanceled(true);
            if (world.isRemote) return;
            world.setBlock(
                event.x,
                event.y,
                event.z,
                ModBlocks.SAND_CIRCLE,
                world.getBlockMetadata(event.x, event.y, event.z) & 1,
                3);
            world.playSoundEffect(event.x + .5, event.y + .5, event.z + .5, "dig.sand", 1, 1);
        }
    }
}

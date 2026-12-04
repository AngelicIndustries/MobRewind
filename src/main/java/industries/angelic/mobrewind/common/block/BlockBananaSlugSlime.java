/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Alex's Mobs' banana slug slime block: a sticky, see-through block that slows what wades in it and halves its
 * jumps, and that soaks up the liquid around it as it is placed or disturbed, up to 64 blocks within six, setting it as
 * crystallized mucus.
 */
public final class BlockBananaSlugSlime extends Block {

    private static final int MAX_DRAINED = 64, MAX_SPREAD = 6;
    @SideOnly(Side.CLIENT)
    private IIcon top;

    public BlockBananaSlugSlime() {
        super(Material.clay);
        setBlockName("banana_slug_slime_block");
        setBlockTextureName("mobrewind:banana_slug_slime_block");
        setStepSound(soundTypeCloth);
        setCreativeTab(CreativeTabs.tabDecorations);
        slipperiness = .8F;
        setLightOpacity(1);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        blockIcon = register.registerIcon(getTextureName());
        top = register.registerIcon(getTextureName() + "_top");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 1 ? top : blockIcon;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return world.getBlock(x, y, z) != this && super.shouldSideBeRendered(world, x, y, z, side);
    }

    /** A sixteenth smaller than the block on every side but its foot, so what touches it sinks into it. */
    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        double inset = 1 / 16D;
        return AxisAlignedBB.getBoundingBox(x + inset, y, z + inset, x + 1 - inset, y + 1 - inset, z + 1 - inset);
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        entity.motionX *= .8;
        entity.motionY *= .8;
        entity.motionZ *= .8;
    }

    /** It holds on to what jumps off it: half the jump, as modern's slime block's jump factor. */
    @SubscribeEvent
    public void onJump(LivingJumpEvent event) {
        Entity entity = event.entityLiving;
        int x = net.minecraft.util.MathHelper.floor_double(entity.posX),
            y = net.minecraft.util.MathHelper.floor_double(entity.boundingBox.minY - .1),
            z = net.minecraft.util.MathHelper.floor_double(entity.posZ);
        if (entity.worldObj.getBlock(x, y, z) == this) entity.motionY *= .5;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        absorb(world, x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        absorb(world, x, y, z);
    }

    private void absorb(World world, int x, int y, int z) {
        if (world.isRemote || !soak(world, x, y, z)) return;
        world.playSoundEffect(x + .5, y + .5, z + .5, "mobrewind:block.banana_slug_slime.expand", 1, 1);
    }

    /** Alex's Mobs' {@code removeWaterBreadthFirstSearch}: liquid out from it turns to crystallized mucus. */
    private static boolean soak(World world, int x, int y, int z) {
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[] { x, y, z, 0 });
        int drained = 0;
        Material liquid = null;
        while (!queue.isEmpty() && drained <= MAX_DRAINED) {
            int[] at = queue.poll();
            for (int[] d : new int[][] { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 },
                { 0, 0, -1 } }) {
                int nx = at[0] + d[0], ny = at[1] + d[1], nz = at[2] + d[2];
                Material material = world.getBlock(nx, ny, nz)
                    .getMaterial();
                if (!material.isLiquid() || liquid != null && material != liquid) continue;
                liquid = material;
                world.setBlock(nx, ny, nz, ModBlocks.CRYSTALIZED_BANANA_SLUG_MUCUS, 7, 3);
                drained++;
                if (at[3] < MAX_SPREAD) queue.add(new int[] { nx, ny, nz, at[3] + 1 });
            }
        }
        return drained > 0;
    }
}

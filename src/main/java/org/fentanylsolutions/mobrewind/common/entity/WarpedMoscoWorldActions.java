package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.api.warpedmosco.WarpedMoscoEvent;
import org.fentanylsolutions.mobrewind.api.warpedmosco.WarpedMoscoRegistry;

/** Small collision-only sweep, exact breakable identities, no tile entities and transactional drops. */
public final class WarpedMoscoWorldActions {

    private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<>();

    public static boolean breakObstacles(EntityWarpedMosco mob) {
        if (!(mob.worldObj instanceof WorldServer) || mob.isNoAI()) return false;
        AxisAlignedBB box = mob.boundingBox.expand(.2, .2, .2);
        boolean broken = false;
        for (int x = MathHelper.floor_double(box.minX); x <= MathHelper.floor_double(box.maxX); x++)
            for (int y = MathHelper.floor_double(box.minY); y <= MathHelper.floor_double(box.maxY); y++)
                for (int z = MathHelper.floor_double(box.minZ); z <= MathHelper.floor_double(box.maxZ); z++)
                    broken |= breakBlock(mob, x, y, z);
        return broken;
    }

    private static boolean fresh(EntityWarpedMosco mob, int x, int y, int z, Block b, int meta) {
        return mob.isEntityAlive() && !mob.isNoAI()
            && mob.worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing")
            && mob.boundingBox.expand(.2, .2, .2)
                .intersectsWith(AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1))
            && mob.worldObj.blockExists(x, y, z)
            && mob.worldObj.getBlock(x, y, z) == b
            && mob.worldObj.getBlockMetadata(x, y, z) == meta
            && mob.worldObj.getTileEntity(x, y, z) == null;
    }

    public static boolean breakBlock(EntityWarpedMosco mob, int x, int y, int z) {
        if (Boolean.TRUE.equals(ACTIVE.get()) || !(mob.worldObj instanceof WorldServer)
            || !mob.worldObj.blockExists(x, y, z)) return false;
        WorldServer world = (WorldServer) mob.worldObj;
        Block b = world.getBlock(x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        if (!WarpedMoscoRegistry.breakable(b, meta) || !fresh(mob, x, y, z, b, meta)
            || b.getBlockHardness(world, x, y, z) < 0
            || !b.canEntityDestroy(world, x, y, z, mob)) return false;
        ACTIVE.set(true);
        List<EntityItem> staged = new ArrayList<>();
        boolean committed = false;
        try {
            if (MinecraftForge.EVENT_BUS.post(new WarpedMoscoEvent(WarpedMoscoEvent.Kind.BREAK, mob, null, x, y, z))
                || MinecraftForge.EVENT_BUS
                    .post(new BlockEvent.BreakEvent(x, y, z, world, b, meta, FakePlayerFactory.getMinecraft(world)))
                || !fresh(mob, x, y, z, b, meta)) return false;
            ArrayList<ItemStack> drops = b.getDrops(world, x, y, z, meta, 0);
            float chance = ForgeEventFactory.fireBlockHarvesting(
                drops,
                world,
                b,
                x,
                y,
                z,
                meta,
                0,
                1,
                false,
                FakePlayerFactory.getMinecraft(world));
            if (!fresh(mob, x, y, z, b, meta)) return false;
            for (ItemStack s : drops) if (s != null && s.stackSize > 0
                && mob.getRNG()
                    .nextFloat() <= chance) {
                        EntityItem item = new EntityItem(world, x + .5, y + .5, z + .5, s.copy());
                        item.delayBeforeCanPickup = 10;
                        if (!world.spawnEntityInWorld(item)) return false;
                        staged.add(item);
                    }
            if (!fresh(mob, x, y, z, b, meta) || !world.setBlockToAir(x, y, z)) return false;
            committed = true;
            world.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(b) + (meta << 12));
            return true;
        } finally {
            if (!committed) for (EntityItem e : staged) e.setDead();
            ACTIVE.remove();
        }
    }

    public static boolean convert(EntityCrimsonMosquito old) {
        if (Boolean.TRUE.equals(ACTIVE.get()) || !(old.worldObj instanceof WorldServer)
            || !old.isEntityAlive()
            || !old.isSick()) return false;
        ACTIVE.set(true);
        try {
            EntityWarpedMosco mosco = new EntityWarpedMosco(old.worldObj);
            mosco.setLocationAndAngles(old.posX, old.posY, old.posZ, old.rotationYaw, old.rotationPitch);
            if (old.hasCustomNameTag()) mosco.setCustomNameTag(old.getCustomNameTag());
            if (old.isNoDespawnRequired()) mosco.func_110163_bv();
            if (MinecraftForge.EVENT_BUS.post(new WarpedMoscoEvent(WarpedMoscoEvent.Kind.CONVERT, mosco, old, 0, 0, 0))
                || !old.isEntityAlive()
                || !old.isSick()) return false;
            // Do not destroy the old entity or suffocate a newly enlarged monster in a blocked volume.
            if (!old.worldObj.getCollidingBoundingBoxes(mosco, mosco.boundingBox)
                .isEmpty()) return false;
            if (!old.worldObj.spawnEntityInWorld(mosco)) return false;
            if (!old.isEntityAlive() || !old.isSick()
                || old.worldObj != mosco.worldObj
                || old.getDistanceSqToEntity(mosco) > .01) {
                mosco.setDead();
                return false;
            }
            old.worldObj.setEntityState(old, (byte) 79);
            old.mountEntity(null);
            old.setDead();
            mosco.trace("CONVERT", "mosquito=" + old.getEntityId());
            return true;
        } finally {
            ACTIVE.remove();
        }
    }

    private WarpedMoscoWorldActions() {}
}

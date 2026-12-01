/* Derived from Alex's Mobs and its RemoveBlockGoal contract. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.api.raccoon.RaccoonRegistry;
import industries.angelic.mobrewind.common.entity.EntityRaccoon;
import industries.angelic.mobrewind.config.MobConfig;

/**
 * Alex's Mobs' {@code TameableAIDestroyTurtleEggs}: wild, it goes for turtle eggs within 24 blocks every 40 to 80
 * seconds, tramples them for three seconds and breaks them. Dormant unless an addon supplies an actual turtle-egg
 * block; no surrogate blocks are raided.
 */
public final class RaccoonTurtleEggGoal extends ModernGoal<EntityRaccoon> {

    private ChunkCoordinates target;
    private int cooldown = 1600, reached, elapsed;

    public RaccoonTurtleEggGoal(String path, NavProfile nav) {
        super(path, nav);
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    private boolean allowed() {
        return RaccoonRegistry.hasTurtleEggProvider() && MobConfig.raccoonsRaidTurtleEggs
            && !mob.isTamed()
            && mob.free()
            && !mob.isInLove()
            && mob.getAttackTarget() == null
            && mob.worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing");
    }

    private boolean valid(int x, int y, int z) {
        return mob.worldObj.blockExists(x, y, z) && RaccoonRegistry.turtleEggs(mob.worldObj, x, y, z) != null
            && mob.worldObj.isAirBlock(x, y + 1, z)
            && mob.worldObj.isAirBlock(x, y + 2, z)
            && mob.worldObj.getBlock(x, y, z)
                .canEntityDestroy(mob.worldObj, x, y, z, mob);
    }

    @Override
    public boolean canUse() {
        if (!allowed()) return false;
        if (cooldown > 0) {
            cooldown = Math.max(0, cooldown - 2);
            return false;
        }
        cooldown = 800 + mob.getRNG()
            .nextInt(800);
        target = null;
        int x = MathHelper.floor_double(mob.posX), y = MathHelper.floor_double(mob.posY),
            z = MathHelper.floor_double(mob.posZ);
        double best = 24 * 24;
        for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) for (int dy = -3; dy <= 3; dy++) {
            double distance = dx * dx + dz * dz + dy * dy;
            if (distance < best && valid(x + dx, y + dy, z + dz)) {
                target = new ChunkCoordinates(x + dx, y + dy, z + dz);
                best = distance;
            }
        }
        return target != null;
    }

    @Override
    public void start() {
        reached = elapsed = 0;
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && allowed() && elapsed < 1200 && valid(target.posX, target.posY, target.posZ);
    }

    @Override
    public void tick() {
        elapsed += 2;
        if (target == null) return;
        if (mob.getDistanceSq(target.posX + .5, target.posY + 1, target.posZ + .5) > 1.14 * 1.14) {
            if (navigation().isDone()) navigation().moveTo(target.posX + .5, target.posY + 1, target.posZ + .5, 1.0D);
            return;
        }
        RaccoonRegistry.TurtleEggProvider provider = RaccoonRegistry
            .turtleEggs(mob.worldObj, target.posX, target.posY, target.posZ);
        if (provider == null) return;
        navigation().stop();
        // Modern's RemoveBlockGoal bobs it up and down on the eggs.
        moveControl().launch(mob.motionX, reached / 2 % 2 == 0 ? -.3 : .3, mob.motionZ);
        if (reached > 0 && mob.worldObj instanceof WorldServer) ((WorldServer) mob.worldObj).func_147487_a(
            "iconcrack_" + Item.getIdFromItem(Items.egg),
            target.posX + .5,
            target.posY + .7,
            target.posZ + .5,
            3,
            .04,
            .04,
            .04,
            .15);
        if (reached % 6 == 0 && provider.progressSound() != null) mob.playSound(
            provider.progressSound(),
            .5F,
            .9F + mob.getRNG()
                .nextFloat() * .2F);
        reached += 2;
        if (reached > 60) {
            Block block = mob.worldObj.getBlock(target.posX, target.posY, target.posZ);
            int meta = mob.worldObj.getBlockMetadata(target.posX, target.posY, target.posZ);
            BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(
                target.posX,
                target.posY,
                target.posZ,
                mob.worldObj,
                block,
                meta,
                FakePlayerFactory.getMinecraft((WorldServer) mob.worldObj));
            if (!MinecraftForge.EVENT_BUS.post(event) && valid(target.posX, target.posY, target.posZ)
                && mob.worldObj.getBlock(target.posX, target.posY, target.posZ) == block
                && mob.worldObj.getBlockMetadata(target.posX, target.posY, target.posZ) == meta) {
                mob.worldObj.setBlockToAir(target.posX, target.posY, target.posZ);
                ((WorldServer) mob.worldObj)
                    .func_147487_a("explode", target.posX + .5, target.posY, target.posZ + .5, 20, .02, .02, .02, .15);
                if (provider.breakSound() != null) mob.playSound(
                    provider.breakSound(),
                    .7F,
                    .9F + mob.getRNG()
                        .nextFloat() * .2F);
            }
            target = null;
        }
    }

    @Override
    public void stop() {
        target = null;
        mob.fallDistance = 1;
        navigation().stop();
    }
}

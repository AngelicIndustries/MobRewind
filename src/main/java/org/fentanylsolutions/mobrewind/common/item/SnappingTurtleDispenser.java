package org.fentanylsolutions.mobrewind.common.item;

import java.util.List;

import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumFacing;

import org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle;

/** Wrap rather than replace the installed shears behavior for every other target. */
public final class SnappingTurtleDispenser implements IBehaviorDispenseItem {

    private final IBehaviorDispenseItem previous;

    private SnappingTurtleDispenser(IBehaviorDispenseItem previous) {
        this.previous = previous;
    }

    public static void register() {
        IBehaviorDispenseItem old = (IBehaviorDispenseItem) BlockDispenser.dispenseBehaviorRegistry
            .getObject(Items.shears);
        if (!(old instanceof SnappingTurtleDispenser))
            BlockDispenser.dispenseBehaviorRegistry.putObject(Items.shears, new SnappingTurtleDispenser(old));
    }

    @Override
    public ItemStack dispense(IBlockSource source, ItemStack stack) {
        EnumFacing face = BlockDispenser.func_149937_b(source.getBlockMetadata());
        int x = source.getXInt() + face.getFrontOffsetX(), y = source.getYInt() + face.getFrontOffsetY(),
            z = source.getZInt() + face.getFrontOffsetZ();
        @SuppressWarnings("unchecked")
        List<EntityAlligatorSnappingTurtle> turtles = source.getWorld()
            .getEntitiesWithinAABB(
                EntityAlligatorSnappingTurtle.class,
                AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1));
        for (EntityAlligatorSnappingTurtle t : turtles) if (t.isEntityAlive() && t.getMoss() > 0) {
            boolean success = t.shearProtected(null, null);
            if (success && stack.attemptDamageItem(1, source.getWorld().rand)) {
                stack.stackSize--;
                stack.setItemDamage(0);
            }
            source.getWorld()
                .playAuxSFX(success ? 1000 : 1001, source.getXInt(), source.getYInt(), source.getZInt(), 0);
            return stack;
        }
        return previous == null ? stack : previous.dispense(source, stack);
    }
}

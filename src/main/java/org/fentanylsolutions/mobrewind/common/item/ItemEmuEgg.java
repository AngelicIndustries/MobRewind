package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.BehaviorProjectileDispense;
import net.minecraft.dispenser.IPosition;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.api.emu.EmuActionEvent;
import org.fentanylsolutions.mobrewind.common.entity.EntityEmuEgg;

public final class ItemEmuEgg extends Item {

    private static final ThreadLocal<Boolean> THROWING = ThreadLocal.withInitial(() -> false);

    public ItemEmuEgg() {
        setUnlocalizedName("emu_egg");
        setTextureName("mobrewind:emu_egg");
        setMaxStackSize(8);
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMisc);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (w.isRemote || THROWING.get()
            || stack == null
            || stack.stackSize <= 0
            || p.getCurrentEquippedItem() != stack) return stack;
        THROWING.set(true);
        ItemStack snapshot = stack.copy();
        int slot = p.inventory.currentItem;
        EntityEmuEgg egg = new EntityEmuEgg(w, p);
        try {
            if (MinecraftForge.EVENT_BUS.post(new EmuActionEvent(EmuActionEvent.Kind.THROW, p, egg))
                || p.inventory.currentItem != slot
                || p.getCurrentEquippedItem() != stack
                || !ItemStack.areItemStacksEqual(stack, snapshot)
                || p.isDead) return stack;
            if (w.spawnEntityInWorld(egg)) {
                if (p.inventory.currentItem != slot || p.getCurrentEquippedItem() != stack
                    || !ItemStack.areItemStacksEqual(stack, snapshot)) {
                    egg.setDead();
                    return stack;
                }
                if (!p.capabilities.isCreativeMode) --stack.stackSize;
                w.playSoundAtEntity(p, "random.bow", .5F, .4F / (itemRand.nextFloat() * .4F + .8F));
            }
        } finally {
            THROWING.set(false);
        }
        return stack;
    }

    public void registerDispenser() {
        BlockDispenser.dispenseBehaviorRegistry.putObject(this, new BehaviorProjectileDispense() {

            @Override
            public ItemStack dispenseStack(net.minecraft.dispenser.IBlockSource source, ItemStack stack) {
                if (source.getWorld().isRemote || THROWING.get() || stack == null || stack.stackSize <= 0) return stack;
                if (!(source.getBlockTileEntity() instanceof net.minecraft.inventory.IInventory)) return stack;
                net.minecraft.inventory.IInventory inventory = (net.minecraft.inventory.IInventory) source
                    .getBlockTileEntity();
                int slot = -1;
                for (int i = 0; i < inventory.getSizeInventory(); i++) if (inventory.getStackInSlot(i) == stack) {
                    slot = i;
                    break;
                }
                if (slot < 0) return stack;
                THROWING.set(true);
                ItemStack snapshot = stack.copy();
                try {
                    IPosition point = BlockDispenser.func_149939_a(source);
                    net.minecraft.util.EnumFacing facing = BlockDispenser.func_149937_b(source.getBlockMetadata());
                    EntityEmuEgg egg = (EntityEmuEgg) getProjectileEntity(source.getWorld(), point);
                    egg.setThrowableHeading(
                        facing.getFrontOffsetX(),
                        facing.getFrontOffsetY() + .1F,
                        facing.getFrontOffsetZ(),
                        1.1F,
                        6);
                    boolean canceled = MinecraftForge.EVENT_BUS
                        .post(new EmuActionEvent(EmuActionEvent.Kind.THROW, egg, egg));
                    if (source.getBlockTileEntity() != inventory || inventory.getStackInSlot(slot) != stack)
                        return retained(inventory, slot);
                    if (canceled || !ItemStack.areItemStacksEqual(stack, snapshot)) return stack;
                    if (source.getWorld()
                        .spawnEntityInWorld(egg)) {
                        if (source.getBlockTileEntity() != inventory || inventory.getStackInSlot(slot) != stack) {
                            egg.setDead();
                            return retained(inventory, slot);
                        }
                        if (!ItemStack.areItemStacksEqual(stack, snapshot)) {
                            egg.setDead();
                            return stack;
                        }
                        stack.splitStack(1);
                    }
                } finally {
                    THROWING.set(false);
                }
                return stack;
            }

            @Override
            protected IProjectile getProjectileEntity(World w, IPosition position) {
                EntityEmuEgg egg = new EntityEmuEgg(w);
                egg.setPosition(position.getX(), position.getY(), position.getZ());
                return egg;
            }

            private ItemStack retained(net.minecraft.inventory.IInventory inventory, int slot) {
                ItemStack current = inventory.getStackInSlot(slot);
                // BlockDispenser reads stackSize before writing its result back: preserve replacements and empty slots.
                return current != null ? current : new ItemStack(ItemEmuEgg.this, 0);
            }
        });
    }
}

package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.mobrewind.api.cachalot.CachalotActionEvent.Kind;

/** Exact boat adapters. No arbitrary vehicle removal and no duplicate superclass boat drop. */
public final class CachalotBoatDestruction {

    private static final List<Adapter<?>> BOATS = new CopyOnWriteArrayList<>();
    private static final List<Function<Entity, Entity>> SEATS = new CopyOnWriteArrayList<>();
    static {
        register(
            EntityBoat.class,
            b -> new ItemStack(Blocks.planks),
            b -> { if (b.riddenByEntity != null) b.riddenByEntity.mountEntity(null); });
    }

    public static <T extends Entity> void register(Class<T> type, Function<T, ItemStack> plank, Consumer<T> dismount) {
        BOATS.add(new Adapter<>(type, plank, dismount));
    }

    public static <T extends Entity> void registerSeat(Class<T> type, Function<T, Entity> parent) {
        SEATS.add(e -> e != null && e.getClass() == type ? parent.apply(type.cast(e)) : null);
    }

    private static Entity vehicle(Entity seat) {
        for (Function<Entity, Entity> resolver : SEATS) {
            Entity parent = resolver.apply(seat);
            if (parent != null) return parent;
        }
        return seat;
    }

    public static boolean breakBoat(EntityCachalotWhale whale, EntityLivingBase target, List<ItemStack> outbox) {
        Entity boat = vehicle(target.ridingEntity);
        if (boat == null || boat.isDead || boat.worldObj != whale.worldObj) return false;
        for (Adapter<?> adapter : BOATS)
            if (adapter.type == boat.getClass()) return adapter.breakBoat(whale, target, boat, outbox);
        return false;
    }

    private static final class Adapter<T extends Entity> {

        final Class<T> type;
        final Function<T, ItemStack> plank;
        final Consumer<T> dismount;

        Adapter(Class<T> type, Function<T, ItemStack> plank, Consumer<T> dismount) {
            this.type = type;
            this.plank = plank;
            this.dismount = dismount;
        }

        boolean breakBoat(EntityCachalotWhale whale, EntityLivingBase target, Entity entity, List<ItemStack> outbox) {
            T boat = type.cast(entity);
            NBTTagCompound before = new NBTTagCompound();
            boat.writeToNBT(before);
            ItemStack wood = plank.apply(boat);
            if (wood == null || wood.getItem() == null) return false;
            wood = wood.copy();
            wood.stackSize = 3;
            if (!whale.permit(Kind.BREAK_BOAT, boat) || whale.isNoAI()
                || !whale.isEntityAlive()
                || vehicle(target.ridingEntity) != boat
                || target.worldObj != whale.worldObj
                || boat.worldObj != whale.worldObj
                || boat.isDead) return false;
            NBTTagCompound after = new NBTTagCompound();
            boat.writeToNBT(after);
            if (!before.equals(after)) return false;
            List<ItemStack> drops = new ArrayList<>();
            drops.add(wood);
            drops.add(new ItemStack(Items.stick, 2));
            if (boat instanceof IInventory) {
                IInventory inventory = (IInventory) boat;
                for (int i = 0; i < inventory.getSizeInventory(); i++) {
                    ItemStack s = inventory.getStackInSlot(i);
                    if (s != null) drops.add(s.copy());
                }
                drops.add(new ItemStack(Blocks.chest));
                for (int i = 0; i < inventory.getSizeInventory(); i++) inventory.setInventorySlotContents(i, null);
            }
            dismount.accept(boat);
            boat.setDead();
            outbox.addAll(drops);
            return true;
        }
    }

    private CachalotBoatDestruction() {}
}

/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.transmutation;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * Alex's Mobs' transmutation memory for one player at one table: every item they transmute away gains weight and every
 * item they get loses some, so what they give up tends to come back as a choice.
 */
public final class TransmutationData {

    private static final double ADD_STEP = 3, REMOVE_STEP = 4;

    private final List<ItemStack> items = new ArrayList<>();
    private final List<Double> weights = new ArrayList<>();

    public void onTransmuteItem(ItemStack from, ItemStack to) {
        double fromWeight = getWeight(from), toWeight = getWeight(to);
        putWeight(from, fromWeight + Math.log(Math.pow(from.stackSize, ADD_STEP)));
        putWeight(to, toWeight - Math.log(Math.pow(to.stackSize, REMOVE_STEP)));
    }

    private int indexOf(ItemStack stack) {
        for (int i = 0; i < items.size(); i++) {
            ItemStack item = items.get(i);
            if (item.getItem() == stack.getItem() && item.getItemDamage() == stack.getItemDamage()
                && ItemStack.areItemStackTagsEqual(item, stack)) return i;
        }
        return -1;
    }

    public double getWeight(ItemStack stack) {
        int i = indexOf(stack);
        return i < 0 ? 0 : weights.get(i);
    }

    public void putWeight(ItemStack stack, double weight) {
        int i = indexOf(stack);
        if (i < 0) {
            ItemStack key = stack.copy();
            key.stackSize = 1;
            items.add(key);
            weights.add(Math.max(weight, 0));
        } else weights.set(i, Math.max(weight, 0));
    }

    /** One remembered item, the heavier the likelier, or null with nothing remembered. */
    public ItemStack getRandomItem(Random random) {
        ItemStack result = null;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < items.size(); i++) {
            double weight = weights.get(i);
            if (weight <= 0) continue;
            double value = -Math.log(random.nextDouble()) / weight;
            if (value < best) {
                best = value;
                result = items.get(i)
                    .copy();
            }
        }
        return result;
    }

    public double getTotalWeight() {
        double total = 0;
        for (double weight : weights) total += weight;
        return total;
    }

    public NBTTagCompound saveAsNBT() {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < items.size(); i++) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setTag(
                "Item",
                items.get(i)
                    .writeToNBT(new NBTTagCompound()));
            tag.setDouble("Weight", weights.get(i));
            list.appendTag(tag);
        }
        NBTTagCompound compound = new NBTTagCompound();
        compound.setTag("TransmutationData", list);
        return compound;
    }

    public static TransmutationData fromNBT(NBTTagCompound compound) {
        TransmutationData data = new TransmutationData();
        NBTTagList list = compound.getTagList("TransmutationData", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            ItemStack item = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Item"));
            if (item != null) data.putWeight(item, tag.getDouble("Weight"));
        }
        return data;
    }
}

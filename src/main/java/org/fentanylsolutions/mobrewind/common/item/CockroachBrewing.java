package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.ForgeEventFactory;

import org.fentanylsolutions.mobrewind.common.effect.ModEffects;

/** Native custom-effect potions; preserve NBT through lengthening and splash conversion. */
public final class CockroachBrewing {

    public static ItemStack potion(int duration, boolean splash) {
        ItemStack s = new ItemStack(Items.potionitem, 1, 8192 | (splash ? 16384 : 0));
        s.setTagCompound(new NBTTagCompound());
        putEffect(s, duration);
        s.setStackDisplayName(net.minecraft.util.StatCollector.translateToLocal("item.bug_pheromones_potion.name"));
        return s;
    }

    private static void putEffect(ItemStack s, int duration) {
        NBTTagList list = new NBTTagList();
        list.appendTag(
            new PotionEffect(ModEffects.BUG_PHEROMONES.id, duration, 0)
                .writeCustomPotionEffectToNBT(new NBTTagCompound()));
        s.getTagCompound()
            .setTag("CustomPotionEffects", list);
    }

    public static int duration(ItemStack s) {
        if (s == null || s.stackSize <= 0
            || s.getItem() != Items.potionitem
            || !s.hasTagCompound()
            || ModEffects.BUG_PHEROMONES == null) return 0;
        NBTTagList list = s.getTagCompound()
            .getTagList("CustomPotionEffects", 10);
        if (list.tagCount() != 1) return 0;
        PotionEffect e = PotionEffect.readCustomPotionEffectFromNBT(list.getCompoundTagAt(0));
        return e != null && e.getPotionID() == ModEffects.BUG_PHEROMONES.id && e.getAmplifier() == 0 ? e.getDuration()
            : 0;
    }

    public static ItemStack result(ItemStack bottle, ItemStack reagent) {
        if (bottle == null || reagent == null || bottle.stackSize <= 0 || reagent.stackSize <= 0) return null;
        Item ingredient = reagent.getItem();
        int duration = duration(bottle);
        boolean splash = (bottle.getItemDamage() & 16384) != 0;
        if (ingredient == ModItems.COCKROACH_WING && bottle.getItem() == Items.potionitem
            && (bottle.getItemDamage() & ~16384) == 16
            && (!bottle.hasTagCompound() || !bottle.getTagCompound()
                .hasKey("CustomPotionEffects")))
            return potion(3600, splash);
        if (duration <= 0) return null;
        ItemStack output = bottle.copy();
        if (ingredient == Items.redstone && duration == 3600) {
            putEffect(output, 9600);
            return output;
        }
        if (ingredient == Items.gunpowder && !splash) {
            output.setItemDamage(output.getItemDamage() | 16384);
            return output;
        }
        return null;
    }

    public static boolean handles(ItemStack[] slots) {
        if (slots == null || slots.length < 4) return false;
        if (slots[3] != null && slots[3].getItem() == ModItems.COCKROACH_WING) return true;
        for (int i = 0; i < 3; i++) if (duration(slots[i]) > 0) return true;
        return false;
    }

    public static boolean canBrew(ItemStack[] slots) {
        if (slots == null || slots.length < 4) return false;
        for (int i = 0; i < 3; i++) if (result(slots[i], slots[3]) != null) return true;
        return false;
    }

    public static boolean brew(ItemStack[] slots) {
        if (!canBrew(slots) || ForgeEventFactory.onPotionAttemptBreaw(slots) || !canBrew(slots)) return false;
        for (int i = 0; i < 3; i++) {
            ItemStack output = result(slots[i], slots[3]);
            if (output != null) slots[i] = output;
        }
        if (--slots[3].stackSize <= 0) slots[3] = null;
        ForgeEventFactory.onPotionBrewed(slots);
        return true;
    }

    private CockroachBrewing() {}
}

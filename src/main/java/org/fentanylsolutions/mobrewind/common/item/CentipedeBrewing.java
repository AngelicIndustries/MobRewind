package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.ForgeEventFactory;

import org.fentanylsolutions.mobrewind.common.effect.ModEffects;

/** Exact AM ingredients and effect durations, encoded as ordinary vanilla drinkable custom-effect potions. */
public final class CentipedeBrewing {

    public static boolean isBase(ItemStack stack) {
        return stack != null && stack.stackSize > 0
            && (stack.getItem() == ModItems.POISON_BOTTLE || stack.getItem() == ModItems.KOMODO_SPIT_BOTTLE);
    }

    public static ItemStack potion(int duration) {
        ItemStack stack = new ItemStack(Items.potionitem, 1, 8192);
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagList effects = new NBTTagList();
        effects.appendTag(
            new PotionEffect(ModEffects.POISON_RESISTANCE.id, duration, 0)
                .writeCustomPotionEffectToNBT(new NBTTagCompound()));
        tag.setTag("CustomPotionEffects", effects);
        stack.setTagCompound(tag);
        stack.setStackDisplayName(
            net.minecraft.util.StatCollector.translateToLocal("item.poison_resistance_potion.name"));
        return stack;
    }

    public static int duration(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0
            || stack.getItem() != Items.potionitem
            || stack.getItemDamage() != 8192
            || !stack.hasTagCompound()) return 0;
        NBTTagList list = stack.getTagCompound()
            .getTagList("CustomPotionEffects", 10);
        if (list.tagCount() != 1) return 0;
        PotionEffect effect = PotionEffect.readCustomPotionEffectFromNBT(list.getCompoundTagAt(0));
        return effect != null && ModEffects.POISON_RESISTANCE != null
            && effect.getPotionID() == ModEffects.POISON_RESISTANCE.id
            && effect.getAmplifier() == 0 ? effect.getDuration() : 0;
    }

    private static boolean ingredient(ItemStack[] slots, net.minecraft.item.Item item) {
        return slots != null && slots.length >= 4
            && slots[3] != null
            && slots[3].stackSize > 0
            && slots[3].getItem() == item;
    }

    public static boolean handles(ItemStack[] slots) {
        if (ingredient(slots, ModItems.CENTIPEDE_LEG) || ingredient(slots, ModItems.KOMODO_SPIT)) return true;
        if (slots == null || slots.length < 4) return false;
        for (int i = 0; i < 3; i++) if (isBase(slots[i]) || duration(slots[i]) > 0) return true;
        return false;
    }

    public static boolean canBrew(ItemStack[] slots) {
        if (slots == null || slots.length < 4) return false;
        for (int i = 0; i < 3; i++) if (ingredient(slots, ModItems.CENTIPEDE_LEG) && isBase(slots[i])
            || ingredient(slots, ModItems.KOMODO_SPIT) && duration(slots[i]) == 3600) return true;
        return false;
    }

    public static boolean brew(ItemStack[] slots) {
        if (!canBrew(slots) || ForgeEventFactory.onPotionAttemptBreaw(slots) || !canBrew(slots)) return false;
        for (int i = 0; i < 3; i++) {
            if (ingredient(slots, ModItems.CENTIPEDE_LEG) && isBase(slots[i])) slots[i] = potion(3600);
            else if (ingredient(slots, ModItems.KOMODO_SPIT) && duration(slots[i]) == 3600) slots[i] = potion(9600);
        }
        if (--slots[3].stackSize <= 0) slots[3] = null;
        ForgeEventFactory.onPotionBrewed(slots);
        return true;
    }

    private CentipedeBrewing() {}
}

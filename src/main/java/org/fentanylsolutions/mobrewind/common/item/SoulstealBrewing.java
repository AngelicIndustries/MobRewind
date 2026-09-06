package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.ForgeEventFactory;

import org.fentanylsolutions.mobrewind.common.effect.ModEffects;

/** Source heart/awkward, long and strong recipes on native and EFR brewing stands. */
public final class SoulstealBrewing {

    public static ItemStack potion(int duration, int amp, boolean splash) {
        ItemStack s = new ItemStack(Items.potionitem, 1, 8192 | (splash ? 16384 : 0));
        s.setTagCompound(new NBTTagCompound());
        putEffect(s, duration, amp);
        s.setStackDisplayName(net.minecraft.util.StatCollector.translateToLocal("item.soulsteal_potion.name"));
        return s;
    }

    private static void putEffect(ItemStack s, int duration, int amp) {
        NBTTagList list = new NBTTagList();
        list.appendTag(
            new PotionEffect(ModEffects.SOULSTEAL.id, duration, amp)
                .writeCustomPotionEffectToNBT(new NBTTagCompound()));
        s.getTagCompound()
            .setTag("CustomPotionEffects", list);
    }

    public static PotionEffect effect(ItemStack s) {
        if (s == null || s.stackSize <= 0
            || s.getItem() != Items.potionitem
            || !s.hasTagCompound()
            || ModEffects.SOULSTEAL == null) return null;
        NBTTagList list = s.getTagCompound()
            .getTagList("CustomPotionEffects", 10);
        if (list.tagCount() != 1) return null;
        PotionEffect e = PotionEffect.readCustomPotionEffectFromNBT(list.getCompoundTagAt(0));
        return e != null && e.getPotionID() == ModEffects.SOULSTEAL.id ? e : null;
    }

    public static ItemStack result(ItemStack bottle, ItemStack reagent) {
        if (bottle == null || reagent == null || bottle.stackSize <= 0 || reagent.stackSize <= 0) return null;
        boolean splash = (bottle.getItemDamage() & 16384) != 0;
        if (reagent.getItem() == ModItems.SOUL_HEART && bottle.getItem() == Items.potionitem
            && (bottle.getItemDamage() & ~16384) == 16
            && (!bottle.hasTagCompound() || !bottle.getTagCompound()
                .hasKey("CustomPotionEffects")))
            return potion(3600, 0, splash);
        PotionEffect e = effect(bottle);
        if (e == null) return null;
        ItemStack out = bottle.copy();
        if (e.getAmplifier() == 0 && e.getDuration() == 3600) {
            if (reagent.getItem() == Items.redstone) {
                putEffect(out, 9600, 0);
                return out;
            }
            if (reagent.getItem() == Items.glowstone_dust) {
                putEffect(out, 1800, 1);
                return out;
            }
        }
        if (reagent.getItem() == Items.gunpowder && !splash) {
            out.setItemDamage(out.getItemDamage() | 16384);
            return out;
        }
        return null;
    }

    public static boolean handles(ItemStack[] s) {
        if (s == null || s.length < 4) return false;
        if (s[3] != null && s[3].getItem() == ModItems.SOUL_HEART) return true;
        for (int i = 0; i < 3; i++) if (effect(s[i]) != null) return true;
        return false;
    }

    public static boolean canBrew(ItemStack[] s) {
        if (s == null || s.length < 4) return false;
        for (int i = 0; i < 3; i++) if (result(s[i], s[3]) != null) return true;
        return false;
    }

    public static boolean brew(ItemStack[] s) {
        if (!canBrew(s) || ForgeEventFactory.onPotionAttemptBreaw(s) || !canBrew(s)) return false;
        for (int i = 0; i < 3; i++) {
            ItemStack out = result(s[i], s[3]);
            if (out != null) s[i] = out;
        }
        if (--s[3].stackSize <= 0) s[3] = null;
        ForgeEventFactory.onPotionBrewed(s);
        return true;
    }

    private SoulstealBrewing() {}
}

package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.ForgeEventFactory;

import org.fentanylsolutions.mobrewind.common.effect.ModEffects;

/** Source claw/awkward and long recipes on native and EFR brewing stands. */
public final class ClingingBrewing {

    private static final ThreadLocal<Boolean> ACTING = new ThreadLocal<>();

    public static ItemStack potion(int duration, int amp, boolean splash) {
        ItemStack s = new ItemStack(Items.potionitem, 1, 8192 | (splash ? 16384 : 0));
        s.setTagCompound(new NBTTagCompound());
        putEffect(s, duration, amp);
        s.setStackDisplayName(net.minecraft.util.StatCollector.translateToLocal("item.clinging_potion.name"));
        return s;
    }

    private static void putEffect(ItemStack s, int duration, int amp) {
        NBTTagList list = new NBTTagList();
        list.appendTag(
            new PotionEffect(ModEffects.CLINGING.id, duration, amp).writeCustomPotionEffectToNBT(new NBTTagCompound()));
        s.getTagCompound()
            .setTag("CustomPotionEffects", list);
    }

    public static PotionEffect effect(ItemStack s) {
        if (s == null || s.stackSize <= 0
            || s.getItem() != Items.potionitem
            || !s.hasTagCompound()
            || ModEffects.CLINGING == null) return null;
        NBTTagList list = s.getTagCompound()
            .getTagList("CustomPotionEffects", 10);
        if (list.tagCount() != 1) return null;
        PotionEffect e = PotionEffect.readCustomPotionEffectFromNBT(list.getCompoundTagAt(0));
        return e != null && e.getPotionID() == ModEffects.CLINGING.id ? e : null;
    }

    public static ItemStack result(ItemStack bottle, ItemStack reagent) {
        if (bottle == null || reagent == null || bottle.stackSize <= 0 || reagent.stackSize <= 0) return null;
        boolean splash = (bottle.getItemDamage() & 16384) != 0;
        if (reagent.getItem() == ModItems.DROPBEAR_CLAW && bottle.getItem() == Items.potionitem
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
        }
        if (reagent.getItem() == Items.gunpowder && !splash) {
            out.setItemDamage(out.getItemDamage() | 16384);
            return out;
        }
        return null;
    }

    public static boolean handles(ItemStack[] s) {
        if (s == null || s.length < 4) return false;
        if (s[3] != null && s[3].getItem() == ModItems.DROPBEAR_CLAW) return true;
        for (int i = 0; i < 3; i++) if (effect(s[i]) != null) return true;
        return false;
    }

    public static boolean canBrew(ItemStack[] s) {
        if (s == null || s.length < 4) return false;
        for (int i = 0; i < 3; i++) if (batchResult(s[i], s[3]) != null) return true;
        return false;
    }

    public static boolean brew(ItemStack[] s) {
        return brew(s, () -> true, () -> {});
    }

    /** Four-slot Forge event view, real inventory commit before Post, and one source of fuel/item consumption. */
    public static boolean brew(ItemStack[] actual, java.util.function.BooleanSupplier permitted, Runnable committed) {
        if (Boolean.TRUE.equals(ACTING.get()) || !permitted.getAsBoolean() || !canBrew(actual)) return false;
        ItemStack[] refs = java.util.Arrays.copyOf(actual, 4), view = refs.clone(), before = new ItemStack[4];
        for (int i = 0; i < 4; i++) before[i] = refs[i] == null ? null : refs[i].copy();
        ACTING.set(true);
        try {
            boolean canceled = ForgeEventFactory.onPotionAttemptBreaw(view);
            for (int i = 0; i < 4; i++) if (actual[i] != refs[i]) return false;
            // A canceled Pre event is allowed to replace its slots. Respect that without brewing on stale input.
            System.arraycopy(view, 0, actual, 0, 4);
            if (canceled || !permitted.getAsBoolean()) return false;
            for (int i = 0; i < 4; i++)
                if (view[i] != refs[i] || !ItemStack.areItemStacksEqual(before[i], view[i])) return false;
            if (!canBrew(view)) return false;
            for (int i = 0; i < 3; i++) {
                ItemStack out = batchResult(view[i], view[3]);
                if (out != null) view[i] = out;
            }
            if (view[3].getItem()
                .hasContainerItem(view[3]))
                view[3] = view[3].getItem()
                    .getContainerItem(view[3]);
            else if (--view[3].stackSize <= 0) view[3] = null;
            System.arraycopy(view, 0, actual, 0, 4);
            committed.run();
            ItemStack[] written = view.clone();
            ForgeEventFactory.onPotionBrewed(view);
            for (int i = 0; i < 4; i++) if (actual[i] == written[i]) actual[i] = view[i];
            return true;
        } finally {
            ACTING.remove();
        }
    }

    /** A Clinging bottle must not prevent the same reagent from brewing its neighbours. */
    private static ItemStack batchResult(ItemStack bottle, ItemStack reagent) {
        if (bottle == null || bottle.stackSize < 1 || reagent == null || reagent.stackSize < 1) return null;
        ItemStack own = result(bottle, reagent);
        if (own != null) return own;
        own = SoulstealBrewing.result(bottle, reagent);
        if (own != null) return own;
        own = CockroachBrewing.result(bottle, reagent);
        if (own != null) return own;
        if (reagent.getItem() == ModItems.CENTIPEDE_LEG && CentipedeBrewing.isBase(bottle))
            return CentipedeBrewing.potion(3600);
        if (reagent.getItem() == ModItems.KOMODO_SPIT && CentipedeBrewing.duration(bottle) == 3600)
            return CentipedeBrewing.potion(9600);
        if (reagent.getItem() == ModItems.RATTLESNAKE_RATTLE && RattlesnakeBrewing.isOrdinaryPoison(bottle))
            return new ItemStack(ModItems.POISON_BOTTLE);
        if (reagent.getItem() == ModItems.GAZELLE_HORN && GazelleHornBrewing.isStrongSwiftness(bottle))
            return GazelleHornBrewing.createSpeedIII();
        if (bottle.getItem() != Items.potionitem) return null;
        if (bottle.hasTagCompound() && bottle.getTagCompound()
            .hasKey("CustomPotionEffects")) {
            if (bottle.getTagCompound()
                .getBoolean("MobRewindGazelleSpeedIII") && reagent.getItem() == Items.gunpowder
                && (bottle.getItemDamage() & 16384) == 0) {
                own = bottle.copy();
                own.setItemDamage(own.getItemDamage() | 16384);
                return own;
            }
            return null;
        }
        String ingredient = reagent.getItem()
            .getPotionEffect(reagent);
        if (ingredient == null || !reagent.getItem()
            .isPotionIngredient(reagent)) return null;
        int original = bottle.getItemDamage(),
            brewed = net.minecraft.potion.PotionHelper.applyIngredient(original, ingredient);
        java.util.List<?> oldEffects = Items.potionitem.getEffects(original),
            newEffects = Items.potionitem.getEffects(brewed);
        boolean splash = (original & 16384) == 0 && (brewed & 16384) != 0;
        boolean changes = (original <= 0 || oldEffects != newEffects)
            && (oldEffects == null || !oldEffects.equals(newEffects) && newEffects != null)
            && original != brewed;
        if (!splash && !changes) return null;
        own = bottle.copy();
        own.setItemDamage(brewed);
        return own;
    }

    private ClingingBrewing() {}
}

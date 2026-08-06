package org.fentanylsolutions.mobrewind.common.item;

import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionHelper;
import net.minecraftforge.event.ForgeEventFactory;

/** Exact legacy brewing implementation for Strong Swiftness plus a Gazelle Horn. */
public final class GazelleHornBrewing {

    static final int STRONG_SWIFTNESS_DAMAGE = 8226;
    static final int SWIFTNESS_DAMAGE = 8194;
    static final int SPEED_III_DURATION = 2200;

    public static boolean canBrew(ItemStack[] stacks) {
        if (!hasHorn(stacks)) return false;
        for (int slot = 0; slot < 3 && slot < stacks.length; ++slot) {
            if (isStrongSwiftness(stacks[slot])) return true;
        }
        return false;
    }

    public static boolean brew(ItemStack[] stacks) {
        if (!canBrew(stacks) || ForgeEventFactory.onPotionAttemptBreaw(stacks) || !canBrew(stacks)) return false;
        for (int slot = 0; slot < 3 && slot < stacks.length; ++slot) {
            if (isStrongSwiftness(stacks[slot])) stacks[slot] = createSpeedIII();
        }

        consumeIngredient(stacks);
        ForgeEventFactory.onPotionBrewed(stacks);
        return true;
    }

    static boolean isStrongSwiftness(ItemStack stack) {
        if (stack == null || stack.getItem() != Items.potionitem || !isStrongSwiftnessDamage(stack.getItemDamage())) {
            return false;
        }
        return !stack.hasTagCompound();
    }

    static boolean isStrongSwiftnessDamage(int damage) {
        return !ItemPotion.isSplash(damage) && damage == STRONG_SWIFTNESS_DAMAGE;
    }

    static ItemStack createSpeedIII() {
        ItemStack result = new ItemStack(Items.potionitem, 1, SWIFTNESS_DAMAGE);
        result.setTagCompound(createSpeedIIITag());
        return result;
    }

    static NBTTagCompound createSpeedIIITag() {
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagList effects = new NBTTagList();
        NBTTagCompound speed = new NBTTagCompound();
        new PotionEffect(Potion.moveSpeed.id, SPEED_III_DURATION, 2).writeCustomPotionEffectToNBT(speed);
        effects.appendTag(speed);
        tag.setTag("CustomPotionEffects", effects);
        tag.setBoolean("MobRewindGazelleSpeedIII", true);
        return tag;
    }

    public static boolean shouldProtectSpeedIII(ItemStack[] stacks) {
        if (!containsSpeedIII(stacks) || stacks.length <= 3 || stacks[3] == null) return false;
        Item item = stacks[3].getItem();
        return item == Items.gunpowder || item == Items.redstone
            || item == Items.glowstone_dust
            || item == Items.sugar
            || item == Items.ghast_tear
            || item == Items.spider_eye
            || item == Items.fermented_spider_eye
            || item == Items.speckled_melon
            || item == Items.blaze_powder
            || item == Items.magma_cream
            || item == Items.golden_carrot
            || item == Items.nether_wart
            || item == Items.fish;
    }

    public static boolean containsSpeedIII(ItemStack[] stacks) {
        if (stacks == null) return false;
        for (int slot = 0; slot < 3 && slot < stacks.length; ++slot) {
            if (isSpeedIII(stacks[slot])) return true;
        }
        return false;
    }

    public static boolean canBrewVanillaIgnoringSpeedIII(ItemStack[] stacks) {
        if (stacks == null || stacks.length <= 3 || stacks[3] == null || stacks[3].stackSize <= 0) return false;
        ItemStack ingredient = stacks[3];
        if (!ingredient.getItem()
            .isPotionIngredient(ingredient)) return false;
        for (int slot = 0; slot < 3 && slot < stacks.length; ++slot) {
            ItemStack bottle = stacks[slot];
            if (bottle == null || !(bottle.getItem() instanceof ItemPotion)) continue;
            if (isSpeedIII(bottle) && ingredient.getItem() != Items.gunpowder) continue;
            int original = bottle.getItemDamage();
            int brewed = PotionHelper.applyIngredient(
                original,
                ingredient.getItem()
                    .getPotionEffect(ingredient));
            if (isValidPotionChange(original, brewed)) return true;
        }
        return false;
    }

    public static boolean brewVanillaIgnoringSpeedIII(ItemStack[] stacks) {
        if (!canBrewVanillaIgnoringSpeedIII(stacks) || ForgeEventFactory.onPotionAttemptBreaw(stacks)
            || !canBrewVanillaIgnoringSpeedIII(stacks)) return false;
        ItemStack ingredient = stacks[3];
        for (int slot = 0; slot < 3 && slot < stacks.length; ++slot) {
            ItemStack bottle = stacks[slot];
            if (bottle == null || !(bottle.getItem() instanceof ItemPotion)) continue;
            if (isSpeedIII(bottle) && ingredient.getItem() != Items.gunpowder) continue;
            int original = bottle.getItemDamage();
            int brewed = PotionHelper.applyIngredient(
                original,
                ingredient.getItem()
                    .getPotionEffect(ingredient));
            if (isValidPotionChange(original, brewed)) bottle.setItemDamage(brewed);
        }
        consumeIngredient(stacks);
        ForgeEventFactory.onPotionBrewed(stacks);
        return true;
    }

    private static boolean isSpeedIII(ItemStack stack) {
        return stack != null && stack.getItem() == Items.potionitem
            && stack.getTagCompound() != null
            && stack.getTagCompound()
                .getBoolean("MobRewindGazelleSpeedIII");
    }

    @SuppressWarnings("unchecked")
    private static boolean isValidPotionChange(int original, int brewed) {
        if (!ItemPotion.isSplash(original) && ItemPotion.isSplash(brewed)) return true;
        List<PotionEffect> originalEffects = Items.potionitem.getEffects(original);
        List<PotionEffect> brewedEffects = Items.potionitem.getEffects(brewed);
        return (original <= 0 || originalEffects != brewedEffects)
            && (originalEffects == null || !originalEffects.equals(brewedEffects) && brewedEffects != null)
            && original != brewed;
    }

    private static void consumeIngredient(ItemStack[] stacks) {
        if (stacks == null || stacks.length <= 3 || stacks[3] == null || stacks[3].stackSize <= 0) return;
        ItemStack ingredient = stacks[3];
        Item item = ingredient.getItem();
        if (item.hasContainerItem(ingredient)) {
            stacks[3] = item.getContainerItem(ingredient);
        } else if (--ingredient.stackSize <= 0) {
            stacks[3] = null;
        }
    }

    private static boolean hasHorn(ItemStack[] stacks) {
        return stacks != null && stacks.length > 3
            && stacks[3] != null
            && stacks[3].stackSize > 0
            && stacks[3].getItem() == ModItems.GAZELLE_HORN;
    }

    private GazelleHornBrewing() {}
}

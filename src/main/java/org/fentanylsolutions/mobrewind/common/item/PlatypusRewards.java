/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.item;

import java.util.Random;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/** Pinned barter tables: one weighted entry per payout, not per dig tick. All providers are present. */
public final class PlatypusRewards {

    public static ItemStack select(Random random, boolean charged) {
        return at(random.nextInt(charged ? 31 : 27), charged, random);
    }

    public static ItemStack at(int ticket, boolean charged, Random random) {
        if (ticket < 0 || ticket >= (charged ? 31 : 27)) throw new IllegalArgumentException("reward ticket");
        if (ticket < 20) return new ItemStack(Items.clay_ball, charged ? 1 + random.nextInt(2) : 1);
        return new ItemStack(ticket < 30 || !charged ? ModItems.MAGGOT : ModItems.FEDORA);
    }

    public static int divisor(int maximum) {
        return 100 / Math.max(2, Math.min(6, maximum));
    }

    private PlatypusRewards() {}
}

package org.fentanylsolutions.mobrewind.common.enchantment;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.common.item.ItemStraddleboard;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

/** Allocate only previously unassigned slots, then persist them so existing enchanted stacks never migrate. */
public final class StraddleEnchantments {

    public static Enchantment JUMP, LAVAWAX, SERPENTFRIEND, RETURN;

    public static void register() {
        int[] ids = { MobConfig.straddleJumpEnchantmentId, MobConfig.lavawaxEnchantmentId,
            MobConfig.serpentfriendEnchantmentId, MobConfig.boardReturnEnchantmentId };
        Set<Integer> reserved = new HashSet<>();
        for (int id : ids)
            if (id >= 0 && (id >= Enchantment.enchantmentsList.length || Enchantment.enchantmentsList[id] != null
                || !reserved.add(id)))
                throw new IllegalStateException(
                    "Mob Rewind Straddleboard enchantment ID collision at " + id
                        + "; preserve saved-world IDs and resolve the conflicting mod config");
        boolean changed = false;
        for (int i = 0; i < ids.length; i++) if (ids[i] < 0) {
            for (int candidate = Math.min(255, Enchantment.enchantmentsList.length - 1); candidate >= 64; candidate--)
                if (Enchantment.enchantmentsList[candidate] == null && reserved.add(candidate)) {
                    ids[i] = candidate;
                    break;
                }
            if (ids[i] < 0) throw new IllegalStateException("No free legacy enchantment slots for Straddleboard");
            changed = true;
        }
        MobConfig.straddleJumpEnchantmentId = ids[0];
        MobConfig.lavawaxEnchantmentId = ids[1];
        MobConfig.serpentfriendEnchantmentId = ids[2];
        MobConfig.boardReturnEnchantmentId = ids[3];
        if (changed) ConfigurationManager.save(MobConfig.class);
        JUMP = new BoardEnchantment(ids[0], 10, "straddle_jump", true);
        LAVAWAX = new BoardEnchantment(ids[1], 5, "lavawax", false);
        SERPENTFRIEND = new BoardEnchantment(ids[2], 2, "serpentfriend", false);
        RETURN = new BoardEnchantment(ids[3], 5, "board_return", false);
        if (MobConfig.straddleboardEnchants)
            for (Enchantment e : new Enchantment[] { JUMP, LAVAWAX, SERPENTFRIEND, RETURN })
                Enchantment.addToBookList(e);
    }

    public static int level(Enchantment e, ItemStack s) {
        return e == null || s == null ? 0
            : Math.max(0, Math.min(e.getMaxLevel(), EnchantmentHelper.getEnchantmentLevel(e.effectId, s)));
    }

    private static final class BoardEnchantment extends Enchantment {

        private final boolean jump;

        BoardEnchantment(int id, int weight, String name, boolean jump) {
            super(id, weight, EnumEnchantmentType.all);
            this.jump = jump;
            setName("mobrewind." + name);
        }

        @Override
        public int getMaxLevel() {
            return jump ? 3 : 1;
        }

        @Override
        public int getMinEnchantability(int level) {
            return jump ? 4 + (level - 1) * 5 : 6 + (level + 1) * 6;
        }

        @Override
        public int getMaxEnchantability(int level) {
            return jump ? 6 + (level + 1) * 6 + 10 : 1 + level * 10 + 10;
        }

        @Override
        public boolean canApply(ItemStack stack) {
            return stack != null && stack.getItem() instanceof ItemStraddleboard;
        }

        @Override
        public boolean canApplyAtEnchantingTable(ItemStack stack) {
            return MobConfig.straddleboardEnchants && canApply(stack);
        }

        @Override
        public boolean isAllowedOnBooks() {
            return MobConfig.straddleboardEnchants;
        }
    }

    private StraddleEnchantments() {}
}

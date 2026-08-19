package org.fentanylsolutions.mobrewind.common.event;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.api.gorilla.GorillaBreakableRegistry;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Adds the modern jungle-leaf banana drop without replacing the block's normal drops. */
public final class GorillaLeafDropHandler {

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new GorillaLeafDropHandler());
    }

    @SubscribeEvent
    public void onHarvestDrops(BlockEvent.HarvestDropsEvent event) {
        if (!MobConfig.bananasDropFromLeaves
            || !GorillaBreakableRegistry.dropsBananas(event.block, event.blockMetadata)) return;

        ItemStack tool = event.harvester == null ? null : event.harvester.getCurrentEquippedItem();
        if (event.isSilkTouching || tool != null && tool.getItem() instanceof ItemShears) return;

        int rarity = bananaDropRarity(MobConfig.bananaDropChance, event.fortuneLevel);
        if (rarity < 1 || event.world.rand.nextInt(rarity) == 0) event.drops.add(new ItemStack(ModItems.BANANA));
    }

    public static int bananaDropRarity(int baseChance, int fortuneLevel) {
        int step = (int) Math.floor(baseChance * 0.1F);
        return baseChance - Math.max(0, fortuneLevel) * step;
    }

    public static boolean toolSuppressesBananaDrop(ItemStack tool) {
        return tool != null && (tool.getItem() instanceof ItemShears
            || EnchantmentHelper.getEnchantmentLevel(Enchantment.silkTouch.effectId, tool) > 0);
    }

    private GorillaLeafDropHandler() {}
}

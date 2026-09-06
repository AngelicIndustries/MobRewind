package org.fentanylsolutions.mobrewind.common.integration;

import org.fentanylsolutions.mobrewind.api.seal.SealRegistry;

import cpw.mods.fml.common.Loader;

/** Guarded exact EFR enum APIs. No absent modern items are guessed by translated names or ore tags. */
public final class SealEFRIntegration {

    public static void register() {
        if (Loader.isModLoaded("etfuturum")) {
            try {
                Enabled.register();
            } catch (LinkageError incompatible) {
                org.fentanylsolutions.mobrewind.MobRewind.LOG
                    .warn("Seal reward integration requires compatible EFR item/block enum APIs.", incompatible);
            }
        }
    }

    private static final class Enabled {

        static void register() {
            if (ganymedes01.etfuturum.ModItems.PRISMARINE_SHARD.isEnabled()) SealRegistry.registerReward(
                "minecraft:prismarine_shard",
                () -> ganymedes01.etfuturum.ModItems.PRISMARINE_SHARD.newItemStack());
            if (ganymedes01.etfuturum.ModItems.PRISMARINE_CRYSTALS.isEnabled()) SealRegistry.registerReward(
                "minecraft:prismarine_crystals",
                () -> ganymedes01.etfuturum.ModItems.PRISMARINE_CRYSTALS.newItemStack());
            if (ganymedes01.etfuturum.ModBlocks.SPONGE.isEnabled()) SealRegistry.registerReward(
                "minecraft:wet_sponge",
                () -> ganymedes01.etfuturum.ModBlocks.SPONGE.newItemStack(1, 1));
        }
    }

    private SealEFRIntegration() {}
}

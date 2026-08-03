package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.common.registry.GameRegistry;

public final class ModItems {

    public static final Item BEAR_FUR = new Item().setUnlocalizedName("bear_fur")
        .setTextureName(MobRewind.MODID + ":bear_fur")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item BEAR_DUST = new ItemBearDust();
    public static final Item GRIZZLY_BEAR_SPAWN_EGG = new ItemGrizzlyBearSpawnEgg();

    private static boolean registered;

    public static void register() {
        if (registered) throw new IllegalStateException("Mob Rewind items are already registered");
        registered = true;
        GameRegistry.registerItem(BEAR_FUR, "bear_fur");
        GameRegistry.registerItem(BEAR_DUST, "bear_dust");
        GameRegistry.registerItem(GRIZZLY_BEAR_SPAWN_EGG, "spawn_egg_grizzly_bear");
    }

    private ModItems() {}
}

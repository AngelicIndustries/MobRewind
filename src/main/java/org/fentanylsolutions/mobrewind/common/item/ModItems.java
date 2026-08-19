package org.fentanylsolutions.mobrewind.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.EnumHelper;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.common.registry.GameRegistry;

public final class ModItems {

    private static final ItemArmor.ArmorMaterial ROADRUNNER_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_ROADRUNNER", 18, new int[] { 3, 3, 3, 3 }, 20);
    private static final ItemArmor.ArmorMaterial CROCODILE_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_CROCODILE", 22, new int[] { 3, 7, 5, 2 }, 25);

    public static final Item BEAR_FUR = new Item().setUnlocalizedName("bear_fur")
        .setTextureName(MobRewind.MODID + ":bear_fur")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item BEAR_DUST = new ItemBearDust();
    public static final Item GRIZZLY_BEAR_SPAWN_EGG = new ItemGrizzlyBearSpawnEgg();
    public static final Item ROADRUNNER_FEATHER = new Item().setUnlocalizedName("roadrunner_feather")
        .setTextureName(MobRewind.MODID + ":roadrunner_feather")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item ROADRUNNER_BOOTS = new ItemRoadrunnerBoots(ROADRUNNER_ARMOR);
    public static final Item ROADRUNNER_SPAWN_EGG = new ItemRoadrunnerSpawnEgg();
    public static final Item BONE_SERPENT_TOOTH = new ItemBoneSerpentTooth();
    public static final Item BONE_SERPENT_SPAWN_EGG = new ItemBoneSerpentSpawnEgg();
    public static final Item GAZELLE_HORN = new ItemGazelleHorn();
    public static final Item GAZELLE_SPAWN_EGG = new ItemGazelleSpawnEgg();
    public static final Item CROCODILE_SCUTE = new Item().setUnlocalizedName("crocodile_scute")
        .setTextureName(MobRewind.MODID + ":crocodile_scute")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item CROCODILE_CHESTPLATE = new ItemCrocodileChestplate(CROCODILE_ARMOR);
    public static final Item CROCODILE_SPAWN_EGG = new ItemCrocodileSpawnEgg();
    public static final Item MAGGOT = new ItemFood(1, 0.2F, false).setUnlocalizedName("maggot")
        .setTextureName(MobRewind.MODID + ":maggot");
    public static final Item FLY_SPAWN_EGG = new ItemFlySpawnEgg();
    public static final Item HUMMINGBIRD_SPAWN_EGG = new ItemHummingbirdSpawnEgg();
    public static final Item ORCA_SPAWN_EGG = new ItemOrcaSpawnEgg();
    public static final Item SUNBIRD_SPAWN_EGG = new ItemSunbirdSpawnEgg();
    public static final Item BANANA = new ItemFood(4, 0.3F, false).setUnlocalizedName("banana")
        .setTextureName(MobRewind.MODID + ":banana");
    /** Hidden inventory-only item used by the Harambe renderer easter egg. */
    public static final Item HALO = new Item().setUnlocalizedName("halo")
        .setTextureName(MobRewind.MODID + ":halo");
    public static final Item GORILLA_SPAWN_EGG = new ItemGorillaSpawnEgg();

    private static boolean registered;

    public static void register() {
        if (registered) throw new IllegalStateException("Mob Rewind items are already registered");
        registered = true;
        GameRegistry.registerItem(BEAR_FUR, "bear_fur");
        GameRegistry.registerItem(BEAR_DUST, "bear_dust");
        GameRegistry.registerItem(GRIZZLY_BEAR_SPAWN_EGG, "spawn_egg_grizzly_bear");
        GameRegistry.registerItem(ROADRUNNER_FEATHER, "roadrunner_feather");
        GameRegistry.registerItem(ROADRUNNER_BOOTS, "roadrunner_boots");
        GameRegistry.registerItem(ROADRUNNER_SPAWN_EGG, "spawn_egg_roadrunner");
        GameRegistry.registerItem(BONE_SERPENT_TOOTH, "bone_serpent_tooth");
        GameRegistry.registerItem(BONE_SERPENT_SPAWN_EGG, "spawn_egg_bone_serpent");
        GameRegistry.registerItem(GAZELLE_HORN, "gazelle_horn");
        GameRegistry.registerItem(GAZELLE_SPAWN_EGG, "spawn_egg_gazelle");
        GameRegistry.registerItem(CROCODILE_SCUTE, "crocodile_scute");
        GameRegistry.registerItem(CROCODILE_CHESTPLATE, "crocodile_chestplate");
        GameRegistry.registerItem(CROCODILE_SPAWN_EGG, "spawn_egg_crocodile");
        GameRegistry.registerItem(MAGGOT, "maggot");
        GameRegistry.registerItem(FLY_SPAWN_EGG, "spawn_egg_fly");
        ((ItemFlySpawnEgg) FLY_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(HUMMINGBIRD_SPAWN_EGG, "spawn_egg_hummingbird");
        ((ItemHummingbirdSpawnEgg) HUMMINGBIRD_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(ORCA_SPAWN_EGG, "spawn_egg_orca");
        ((ItemOrcaSpawnEgg) ORCA_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(SUNBIRD_SPAWN_EGG, "spawn_egg_sunbird");
        ((ItemSunbirdSpawnEgg) SUNBIRD_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(BANANA, "banana");
        GameRegistry.registerItem(HALO, "halo");
        GameRegistry.registerItem(GORILLA_SPAWN_EGG, "spawn_egg_gorilla");
        ((ItemGorillaSpawnEgg) GORILLA_SPAWN_EGG).registerDispenserBehavior();
        net.minecraftforge.oredict.OreDictionary.registerOre("cropBanana", BANANA);
        net.minecraftforge.oredict.OreDictionary.registerOre("fruitBanana", BANANA);
        GameRegistry.addRecipe(new ItemStack(CROCODILE_CHESTPLATE), "S S", "SSS", "SSS", 'S', CROCODILE_SCUTE);
        GameRegistry.addRecipe(
            new ItemStack(ROADRUNNER_BOOTS),
            "F F",
            "F F",
            "SBS",
            'F',
            ROADRUNNER_FEATHER,
            'S',
            new ItemStack(Blocks.sandstone, 1, 1),
            'B',
            Items.leather_boots);
    }

    private ModItems() {}
}

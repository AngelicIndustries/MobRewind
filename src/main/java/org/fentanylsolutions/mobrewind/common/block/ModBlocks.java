package org.fentanylsolutions.mobrewind.common.block;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

import cpw.mods.fml.common.registry.GameRegistry;

public final class ModBlocks {

    public static final BlockEnderResidue ENDER_RESIDUE = new BlockEnderResidue();
    public static final BlockVoidWormBeak VOID_WORM_BEAK = new BlockVoidWormBeak();
    public static final BlockVoidWormEffigy VOID_WORM_EFFIGY = new BlockVoidWormEffigy();

    public static final BlockCapsid CAPSID = new BlockCapsid();

    public static final BlockLeafcutterAnthill LEAFCUTTER_ANTHILL = new BlockLeafcutterAnthill();
    public static final BlockLeafcutterAntChamber LEAFCUTTER_ANT_CHAMBER = new BlockLeafcutterAntChamber();

    public static final BlockPlatypusEgg PLATYPUS_EGG = new BlockPlatypusEgg();

    public static final BlockGustmaker GUSTMAKER = new BlockGustmaker();
    public static final BlockStraddlite STRADDLITE_BLOCK = new BlockStraddlite();

    public static final BlockBananaPeel BANANA_PEEL = new BlockBananaPeel();

    public static final BlockCrocodileEgg CROCODILE_EGG = new BlockCrocodileEgg();
    public static final BlockHummingbirdFeeder HUMMINGBIRD_FEEDER = new BlockHummingbirdFeeder();

    private static boolean registered;

    public static void register() {
        if (registered) throw new IllegalStateException("Mob Rewind blocks are already registered");
        registered = true;
        GameRegistry.registerBlock(ENDER_RESIDUE, "ender_residue");
        GameRegistry.registerBlock(VOID_WORM_BEAK, ItemBlockVoidWormBeak.class, "void_worm_beak");
        GameRegistry.registerTileEntity(TileEntityVoidWormBeak.class, "mobrewind.void_worm_beak");
        GameRegistry.registerBlock(VOID_WORM_EFFIGY, "void_worm_effigy");
        GameRegistry.addShapelessRecipe(
            new ItemStack(VOID_WORM_BEAK),
            org.fentanylsolutions.mobrewind.common.item.ModItems.VOID_WORM_MANDIBLE,
            org.fentanylsolutions.mobrewind.common.item.ModItems.VOID_WORM_MANDIBLE);
        GameRegistry.registerBlock(CAPSID, "capsid");
        GameRegistry.registerTileEntity(TileEntityCapsid.class, "mobrewind.capsid");
        GameRegistry.registerBlock(LEAFCUTTER_ANTHILL, ItemBlockLeafcutterAnthill.class, "leafcutter_anthill");
        GameRegistry.registerBlock(LEAFCUTTER_ANT_CHAMBER, "leafcutter_ant_chamber");
        GameRegistry.registerTileEntity(TileEntityLeafcutterAnthill.class, "mobrewind.leafcutter_anthill");
        GameRegistry.registerBlock(PLATYPUS_EGG, ItemBlockPlatypusEgg.class, "platypus_egg");
        GameRegistry.registerBlock(STRADDLITE_BLOCK, "straddlite_block");
        GameRegistry.addRecipe(
            new ItemStack(STRADDLITE_BLOCK),
            "SSS",
            "SSS",
            "SSS",
            'S',
            org.fentanylsolutions.mobrewind.common.item.ModItems.STRADDLITE);
        GameRegistry.addShapelessRecipe(
            new ItemStack(org.fentanylsolutions.mobrewind.common.item.ModItems.STRADDLITE, 9),
            new ItemStack(STRADDLITE_BLOCK));
        GameRegistry.registerBlock(GUSTMAKER, ItemBlockGustmaker.class, "gustmaker");
        GameRegistry.addRecipe(
            new ItemStack(GUSTMAKER),
            "SSS",
            "SES",
            "SRS",
            'S',
            new ItemStack(Blocks.sandstone, 1, 2),
            'E',
            org.fentanylsolutions.mobrewind.common.item.ModItems.GUSTER_EYE,
            'R',
            net.minecraft.init.Items.redstone);
        GameRegistry.registerBlock(BANANA_PEEL, ItemBlockBananaPeel.class, "banana_peel");
        GameRegistry.registerBlock(CROCODILE_EGG, ItemBlockCrocodileEgg.class, "crocodile_egg");
        GameRegistry.registerBlock(HUMMINGBIRD_FEEDER, ItemBlockHummingbirdFeeder.class, "hummingbird_feeder");
        GameRegistry.registerTileEntity(TileEntityHummingbirdFeeder.class, "mobrewind.hummingbird_feeder");
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(HUMMINGBIRD_FEEDER),
                " P ",
                "PGP",
                "FPF",
                'P',
                "ingotCopper",
                'G',
                net.minecraft.init.Items.glass_bottle,
                'F',
                new ItemStack(Blocks.double_plant, 1, 0)));
    }

    private ModBlocks() {}
}

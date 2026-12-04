package industries.angelic.mobrewind.common.block;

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

    public static final BlockReptileEgg CROCODILE_EGG = new BlockReptileEgg(
        "crocodile_egg",
        industries.angelic.mobrewind.common.entity.EntityCrocodile.class,
        (world, x, y, z) -> {
            industries.angelic.mobrewind.common.entity.EntityCrocodile baby = new industries.angelic.mobrewind.common.entity.EntityCrocodile(
                world);
            baby.setDesert(
                net.minecraftforge.common.BiomeDictionary.isBiomeOfType(
                    world.getBiomeGenForCoords(x, z),
                    net.minecraftforge.common.BiomeDictionary.Type.SANDY));
            return baby;
        });
    public static final BlockReptileEgg CAIMAN_EGG = new BlockReptileEgg(
        "caiman_egg",
        industries.angelic.mobrewind.common.entity.EntityCaiman.class,
        (world, x, y, z) -> new industries.angelic.mobrewind.common.entity.EntityCaiman(world));
    public static final BlockHummingbirdFeeder HUMMINGBIRD_FEEDER = new BlockHummingbirdFeeder();
    public static final BlockBisonFur BISON_FUR_BLOCK = new BlockBisonFur();
    public static final BlockBisonCarpet BISON_CARPET = new BlockBisonCarpet();
    public static final BlockSkunkSpray SKUNK_SPRAY = new BlockSkunkSpray();
    public static final BlockSandCircle SAND_CIRCLE = new BlockSandCircle();
    public static final BlockTriopsEggs TRIOPS_EGGS = new BlockTriopsEggs();
    public static final BlockBananaSlugSlime BANANA_SLUG_SLIME_BLOCK = new BlockBananaSlugSlime();
    public static final BlockCrystalizedMucus CRYSTALIZED_BANANA_SLUG_MUCUS = new BlockCrystalizedMucus();
    public static final BlockRainbowGlass RAINBOW_GLASS = new BlockRainbowGlass();
    public static final BlockSculkBoomer SCULK_BOOMER = new BlockSculkBoomer();
    public static final BlockTransmutationTable TRANSMUTATION_TABLE = new BlockTransmutationTable();
    public static final BlockTerrapinEgg TERRAPIN_EGG = new BlockTerrapinEgg();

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
            industries.angelic.mobrewind.common.item.ModItems.VOID_WORM_MANDIBLE,
            industries.angelic.mobrewind.common.item.ModItems.VOID_WORM_MANDIBLE);
        GameRegistry.registerBlock(CAPSID, "capsid");
        GameRegistry.registerTileEntity(TileEntityCapsid.class, "mobrewind.capsid");
        GameRegistry.registerBlock(LEAFCUTTER_ANTHILL, ItemBlockLeafcutterAnthill.class, "leafcutter_anthill");
        GameRegistry.registerBlock(LEAFCUTTER_ANT_CHAMBER, "leafcutter_ant_chamber");
        GameRegistry.registerTileEntity(TileEntityLeafcutterAnthill.class, "mobrewind.leafcutter_anthill");
        GameRegistry.registerBlock(PLATYPUS_EGG, ItemBlockPlatypusEgg.class, "platypus_egg");
        GameRegistry.registerBlock(BISON_FUR_BLOCK, "bison_fur_block");
        GameRegistry.registerBlock(BISON_CARPET, "bison_carpet");
        // Its item is the stink bottle.
        GameRegistry.registerBlock(SKUNK_SPRAY, null, "skunk_spray");
        GameRegistry.registerBlock(SAND_CIRCLE, ItemBlockSandCircle.class, "sand_circle");
        BlockSandCircle.Drawing.register();
        GameRegistry.registerBlock(TRIOPS_EGGS, net.minecraft.item.ItemLilyPad.class, "triops_eggs");
        GameRegistry.registerBlock(BANANA_SLUG_SLIME_BLOCK, "banana_slug_slime_block");
        GameRegistry.registerBlock(CRYSTALIZED_BANANA_SLUG_MUCUS, "crystalized_banana_slug_mucus");
        GameRegistry.registerBlock(RAINBOW_GLASS, "rainbow_glass");
        GameRegistry.registerBlock(SCULK_BOOMER, "sculk_boomer");
        GameRegistry.registerTileEntity(TileEntitySculkBoomer.class, "mobrewind:sculk_boomer");
        GameRegistry.registerBlock(TRANSMUTATION_TABLE, "transmutation_table");
        GameRegistry.registerTileEntity(TileEntityTransmutationTable.class, "mobrewind:transmutation_table");
        GameRegistry.addRecipe(
            new ItemStack(TRANSMUTATION_TABLE),
            " N ",
            "S S",
            "OOO",
            'N',
            net.minecraft.init.Items.nether_star,
            'S',
            industries.angelic.mobrewind.common.item.ModItems.FARSEER_ARM,
            'O',
            net.minecraft.init.Blocks.obsidian);
        GameRegistry.addRecipe(
            new ItemStack(BISON_FUR_BLOCK),
            "FFF",
            "FFF",
            "FFF",
            'F',
            industries.angelic.mobrewind.common.item.ModItems.BISON_FUR);
        GameRegistry.addShapelessRecipe(
            new ItemStack(industries.angelic.mobrewind.common.item.ModItems.BISON_FUR, 9),
            new ItemStack(BISON_FUR_BLOCK));
        GameRegistry.addRecipe(new ItemStack(BISON_CARPET, 3), "FF", 'F', BISON_FUR_BLOCK);
        GameRegistry.addRecipe(
            new ItemStack(net.minecraft.init.Blocks.wool, 1, 12),
            "FF",
            "FF",
            'F',
            industries.angelic.mobrewind.common.item.ModItems.BISON_FUR);
        GameRegistry.registerBlock(STRADDLITE_BLOCK, "straddlite_block");
        GameRegistry.addRecipe(
            new ItemStack(STRADDLITE_BLOCK),
            "SSS",
            "SSS",
            "SSS",
            'S',
            industries.angelic.mobrewind.common.item.ModItems.STRADDLITE);
        GameRegistry.addShapelessRecipe(
            new ItemStack(industries.angelic.mobrewind.common.item.ModItems.STRADDLITE, 9),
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
            industries.angelic.mobrewind.common.item.ModItems.GUSTER_EYE,
            'R',
            net.minecraft.init.Items.redstone);
        GameRegistry.registerBlock(BANANA_PEEL, ItemBlockBananaPeel.class, "banana_peel");
        GameRegistry.registerBlock(CROCODILE_EGG, ItemBlockReptileEgg.class, "crocodile_egg");
        GameRegistry.registerBlock(CAIMAN_EGG, ItemBlockReptileEgg.class, "caiman_egg");
        GameRegistry.registerBlock(TERRAPIN_EGG, ItemBlockReptileEgg.class, "terrapin_egg");
        GameRegistry.registerTileEntity(TileEntityTerrapinEgg.class, "mobrewind.terrapin_egg");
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

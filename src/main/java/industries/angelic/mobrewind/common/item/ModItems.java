package industries.angelic.mobrewind.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.EnumHelper;

import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.mobrewind.MobRewind;

public final class ModItems {

    public static final Item COLOSSOTEUS_SPAWN_EGG = new ItemMobSpawnEgg(
        "colossoteus",
        0x43525A,
        0xADB8AB,
        industries.angelic.mobrewind.common.entity.EntityColossoteus::new,
        () -> industries.angelic.mobrewind.thirdparty.ThirdPartyAssets.has("thalassophobia"));
    public static final Item COLOSSOTEUS_SONAR_ORGAN = new ItemThirdPartyAsset("sonar_organ");
    public static final Item COLOSSOTEUS_FOSSIL = new ItemColossoteusFossil();
    public static final Item THALASSOPHOBIA_RAW_FISH = new ItemFood(2, .1F, true) {

        @Override
        @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
        public void registerIcons(net.minecraft.client.renderer.texture.IIconRegister icons) {
            itemIcon = industries.angelic.mobrewind.thirdparty.ThirdPartyAssets.has("thalassophobia")
                ? icons.registerIcon("thalassophobia:raw_fish_meat")
                : Items.fish.getIconFromDamage(0);
        }

        @Override
        @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
        public void getSubItems(Item item, CreativeTabs tab, java.util.List items) {
            if (industries.angelic.mobrewind.thirdparty.ThirdPartyAssets.has("thalassophobia"))
                super.getSubItems(item, tab, items);
        }
    }.setUnlocalizedName("thalassophobia_raw_fish_meat");

    public static final Item VOID_WORM_SPAWN_EGG = new ItemMobSpawnEgg(
        "void_worm",
        0x0F1026,
        0x1699AB,
        industries.angelic.mobrewind.common.entity.EntityVoidWorm::new);
    public static final Item MYSTERIOUS_WORM = new ItemMysteriousWorm();
    public static final Item VOID_WORM_EYE = new Item() {

        @Override
        public net.minecraft.item.EnumRarity getRarity(ItemStack s) {
            return net.minecraft.item.EnumRarity.rare;
        }
    }.setUnlocalizedName("void_worm_eye")
        .setTextureName("mobrewind:void_worm_eye")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item VOID_WORM_MANDIBLE = new Item().setUnlocalizedName("void_worm_mandible")
        .setTextureName("mobrewind:void_worm_mandible")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item DIMENSIONAL_CARVER = new ItemDimensionalCarver(false);
    public static final Item SHATTERED_DIMENSIONAL_CARVER = new ItemDimensionalCarver(true);

    public static final Item TARANTULA_HAWK_SPAWN_EGG = new ItemMobSpawnEgg(
        "tarantula_hawk",
        0x234763,
        0xE37B38,
        industries.angelic.mobrewind.common.entity.EntityTarantulaHawk::new);
    public static final Item TARANTULA_HAWK_WING_FRAGMENT = new Item()
        .setUnlocalizedName("tarantula_hawk_wing_fragment")
        .setTextureName("mobrewind:tarantula_hawk_wing_fragment")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item TARANTULA_HAWK_WING = new Item().setUnlocalizedName("tarantula_hawk_wing")
        .setTextureName("mobrewind:tarantula_hawk_wing")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item TARANTULA_HAWK_ELYTRA = new ItemTarantulaHawkElytra(
        EnumHelper.addArmorMaterial("MOBREWIND_HAWK_ELYTRA", 9, new int[] { 3, 3, 3, 3 }, 5));
    public static final Item HAWK_BANNER_PATTERN = new ItemBannerPattern("new_mexico");

    public static final Item TIGER_SPAWN_EGG = new ItemMobSpawnEgg(
        "tiger",
        0xC7612E,
        0x2A3233,
        industries.angelic.mobrewind.common.entity.EntityTiger::new);

    public static final Item BALD_EAGLE_SPAWN_EGG = new ItemMobSpawnEgg(
        "bald_eagle",
        0x321F18,
        0xF4F4F4,
        industries.angelic.mobrewind.common.entity.EntityBaldEagle::new);
    public static final Item FALCONRY_GLOVE = new ItemFalconryGlove();
    public static final Item FALCONRY_HOOD = new Item().setUnlocalizedName("falconry_hood")
        .setTextureName("mobrewind:falconry_hood");

    public static final Item ENDERIOPHAGE_SPAWN_EGG = new ItemMobSpawnEgg(
        "enderiophage",
        0x872D83,
        0xF6E2CD,
        industries.angelic.mobrewind.common.entity.EntityEnderiophage::new);
    public static final Item ENDERIOPHAGE_ROCKET = new ItemEnderiophageRocket();
    public static final Item MUSIC_DISC_DAZE = new ItemDazeRecord();

    public static final Item LEAFCUTTER_ANT_SPAWN_EGG = new ItemMobSpawnEgg(
        "leafcutter_ant",
        0x964023,
        0xA65930,
        industries.angelic.mobrewind.common.entity.EntityLeafcutterAnt::new);
    public static final Item GONGYLIDIA = new ItemFood(3, 1.2F, false).setUnlocalizedName("gongylidia")
        .setTextureName("mobrewind:gongylidia");
    public static final Item LEAFCUTTER_ANT_PUPA = new ItemLeafcutterPupa();

    public static final Item CACHALOT_WHALE_SPAWN_EGG = new ItemMobSpawnEgg(
        "cachalot_whale",
        0x949899,
        0x5F666E,
        industries.angelic.mobrewind.common.entity.EntityCachalotWhale::new);
    public static final Item AMBERGRIS = new Item().setUnlocalizedName("ambergris")
        .setTextureName("mobrewind:ambergris")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item CACHALOT_WHALE_TOOTH = new Item().setUnlocalizedName("cachalot_whale_tooth")
        .setTextureName("mobrewind:cachalot_whale_tooth")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item ECHOLOCATOR = new ItemEcholocator(ItemEcholocator.Kind.ECHO);
    public static final Item ENDOLOCATOR = new ItemEcholocator(ItemEcholocator.Kind.ENDER);
    public static final Item PUPFISH_LOCATOR = new ItemEcholocator(ItemEcholocator.Kind.PUPFISH);

    public static final Item KANGAROO_SPAWN_EGG = new ItemMobSpawnEgg(
        "kangaroo",
        0xCE9D65,
        0xDEBDA0,
        industries.angelic.mobrewind.common.entity.EntityKangaroo::new);
    public static final Item KANGAROO_MEAT = new ItemFood(4, .6F, true).setUnlocalizedName("kangaroo_meat")
        .setTextureName("mobrewind:kangaroo_meat");
    public static final Item COOKED_KANGAROO_MEAT = new ItemFood(8, .85F, true)
        .setUnlocalizedName("cooked_kangaroo_meat")
        .setTextureName("mobrewind:cooked_kangaroo_meat");
    public static final Item KANGAROO_BURGER = new ItemFood(12, 1, true).setUnlocalizedName("kangaroo_burger")
        .setTextureName("mobrewind:kangaroo_burger");

    public static final Item TASMANIAN_DEVIL_SPAWN_EGG = new ItemMobSpawnEgg(
        "tasmanian_devil",
        0x252426,
        0xA8B4BF,
        industries.angelic.mobrewind.common.entity.EntityTasmanianDevil::new);

    public static final Item DROPBEAR_SPAWN_EGG = new ItemMobSpawnEgg(
        "dropbear",
        0x8A2D35,
        0x60A3A3,
        industries.angelic.mobrewind.common.entity.EntityDropBear::new);
    public static final Item DROPBEAR_CLAW = new Item() {

        @Override
        public boolean isPotionIngredient(ItemStack stack) {
            return true;
        }
    }.setUnlocalizedName("dropbear_claw")
        .setTextureName(MobRewind.MODID + ":dropbear_claw")
        .setCreativeTab(CreativeTabs.tabMaterials);

    public static final Item PLATYPUS_SPAWN_EGG = new ItemMobSpawnEgg(
        "platypus",
        0x7D503E,
        0x363B43,
        industries.angelic.mobrewind.common.entity.EntityPlatypus::new);
    public static final Item PLATYPUS_BUCKET = new ItemPlatypusBucket();
    public static final Item FEDORA = new ItemFedora();

    public static final Item EMU_SPAWN_EGG = new ItemMobSpawnEgg(
        "emu",
        0x665346,
        0x3B3938,
        industries.angelic.mobrewind.common.entity.EntityEmu::new);
    public static final Item EMU_EGG = new ItemEmuEgg();
    public static final Item EMU_FEATHER = new Item() {

        @Override
        public boolean onEntityItemUpdate(net.minecraft.entity.item.EntityItem e) {
            ((industries.angelic.mobrewind.mixins.early.minecraft.AccessorEntity) (Object) e)
                .mobrewind$setImmuneToFire(true);
            return false;
        }
    }.setUnlocalizedName("emu_feather")
        .setTextureName("mobrewind:emu_feather")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item BOILED_EMU_EGG = new ItemFood(4, 1F, true).setUnlocalizedName("boiled_emu_egg")
        .setTextureName("mobrewind:boiled_emu_egg");
    // Shared by the kangaroo's loot and the Emu Outback Leggings recipe: preserve its original identity.
    public static final Item KANGAROO_HIDE = new Item().setUnlocalizedName("kangaroo_hide")
        .setTextureName("mobrewind:kangaroo_hide")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item EMU_LEGGINGS = new ItemEmuLeggings();
    public static final Item EMU_BANNER_PATTERN = new ItemBannerPattern("australia_1");
    public static final Item KANGAROO_BANNER_PATTERN = new ItemBannerPattern("australia_0");

    public static final Item STRADDLER_SPAWN_EGG = new ItemMobSpawnEgg(
        "straddler",
        0x5D5F6E,
        0xCDA886,
        industries.angelic.mobrewind.common.entity.EntityStraddler::new);
    public static final Item STRADPOLE_SPAWN_EGG = new ItemMobSpawnEgg(
        "stradpole",
        0x5D5F6E,
        0x576A8B,
        industries.angelic.mobrewind.common.entity.EntityStradpole::new);
    public static final Item STRADDLITE = new ItemStraddlite();
    public static final Item STRADDLEBOARD = new ItemStraddleboard();
    public static final Item STRADPOLE_BUCKET = new ItemStradpoleBucket();

    public static final Item WARPED_MOSCO_SPAWN_EGG = new ItemMobSpawnEgg(
        "warped_mosco",
        0x322F58,
        0x5B5EF1,
        industries.angelic.mobrewind.common.entity.EntityWarpedMosco::new);
    public static final Item HEMOLYMPH_SAC = new Item().setUnlocalizedName("hemolymph_sac")
        .setTextureName("mobrewind:hemolymph_sac")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item WARPED_MUSCLE = new Item().setUnlocalizedName("warped_muscle")
        .setTextureName("mobrewind:warped_muscle")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item WARPED_MIXTURE = new Item() {

        @Override
        public net.minecraft.item.EnumRarity getRarity(ItemStack s) {
            return net.minecraft.item.EnumRarity.rare;
        }
    }.setUnlocalizedName("warped_mixture")
        .setTextureName("mobrewind:warped_mixture")
        .setMaxStackSize(1)
        .setContainerItem(Items.glass_bottle)
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item HEMOLYMPH_BLASTER = new ItemHemolymphBlaster();

    public static final Item GUSTER_SPAWN_EGG = new ItemMobSpawnEgg(
        "guster",
        0xF8D49A,
        0xFF720A,
        industries.angelic.mobrewind.common.entity.EntityGuster::new);
    public static final Item GUSTER_EYE = new Item().setUnlocalizedName("guster_eye")
        .setTextureName("mobrewind:guster_eye")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item POCKET_SAND = new ItemPocketSand();

    public static final Item MANTIS_SHRIMP_SPAWN_EGG = new ItemMobSpawnEgg(
        "mantis_shrimp",
        0xDB4858,
        0x15991E,
        industries.angelic.mobrewind.common.entity.EntityMantisShrimp::new);
    public static final Item SHRIMP_FRIED_RICE = new ItemFood(12, 1, false).setUnlocalizedName("shrimp_fried_rice")
        .setTextureName("mobrewind:shrimp_fried_rice");

    public static final Item MUNGUS_SPAWN_EGG = new ItemMobSpawnEgg(
        "mungus",
        0x836A8D,
        0x45454C,
        industries.angelic.mobrewind.common.entity.EntityMungus::new);
    public static final Item MUNGAL_SPORES = new Item().setUnlocalizedName("mungal_spores")
        .setTextureName("mobrewind:mungal_spores")
        .setCreativeTab(CreativeTabs.tabMaterials);

    public static final Item SNAPPING_TURTLE_SPAWN_EGG = new ItemMobSpawnEgg(
        "alligator_snapping_turtle",
        0x6C5C52,
        0x456926,
        industries.angelic.mobrewind.common.entity.EntityAlligatorSnappingTurtle::new);
    public static final Item SPIKED_SCUTE = new Item().setUnlocalizedName("spiked_scute")
        .setTextureName("mobrewind:spiked_scute")
        .setCreativeTab(CreativeTabs.tabMaterials);
    private static final ItemArmor.ArmorMaterial SPIKED_TURTLE_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_SPIKED_TURTLE", 35, new int[] { 3, 3, 3, 3 }, 30);
    public static final Item SPIKED_TURTLE_SHELL = new ItemSpikedTurtleShell(SPIKED_TURTLE_ARMOR);

    public static final Item CROW_SPAWN_EGG = new ItemMobSpawnEgg(
        "crow",
        0x0D111C,
        0x1C2030,
        industries.angelic.mobrewind.common.entity.EntityCrow::new);

    public static final Item SPECTRE_SPAWN_EGG = new ItemMobSpawnEgg(
        "spectre",
        0xC8D0EF,
        0x8791EF,
        industries.angelic.mobrewind.common.entity.EntitySpectre::new);

    public static final Item SNOW_LEOPARD_SPAWN_EGG = new ItemMobSpawnEgg(
        "snow_leopard",
        0xACA293,
        0x26201D,
        industries.angelic.mobrewind.common.entity.EntitySnowLeopard::new);

    public static final Item SOUL_VULTURE_SPAWN_EGG = new ItemMobSpawnEgg(
        "soul_vulture",
        0x23262D,
        0x57F4FF,
        industries.angelic.mobrewind.common.entity.EntitySoulVulture::new);
    public static final Item SOUL_HEART = new Item() {

        @Override
        public boolean isPotionIngredient(ItemStack s) {
            return true;
        }
    }.setUnlocalizedName("soul_heart")
        .setTextureName("mobrewind:soul_heart")
        .setCreativeTab(CreativeTabs.tabMaterials);

    public static final Item ELEPHANT_SPAWN_EGG = new ItemMobSpawnEgg(
        "elephant",
        0x8D8987,
        0xEDE5D1,
        industries.angelic.mobrewind.common.entity.EntityElephant::new);
    public static final Item ACACIA_BLOSSOM = new Item().setUnlocalizedName("acacia_blossom")
        .setTextureName("mobrewind:acacia_blossom")
        .setCreativeTab(CreativeTabs.tabMaterials);

    public static final Item SHOEBILL_SPAWN_EGG = new ItemMobSpawnEgg(
        "shoebill",
        0x828282,
        0xD5B48A,
        industries.angelic.mobrewind.common.entity.EntityShoebill::new);
    public static final Item COCKROACH_SPAWN_EGG = new ItemMobSpawnEgg(
        "cockroach",
        0x0D0909,
        0x42241E,
        industries.angelic.mobrewind.common.entity.EntityCockroach::new);
    public static final Item COCKROACH_WING_FRAGMENT = new Item().setUnlocalizedName("cockroach_wing_fragment")
        .setTextureName("mobrewind:cockroach_wing_fragment")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item COCKROACH_WING = new Item() {

        @Override
        public boolean isPotionIngredient(ItemStack s) {
            return true;
        }
    }.setUnlocalizedName("cockroach_wing")
        .setTextureName("mobrewind:cockroach_wing")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item COCKROACH_OOTHECA = new ItemCockroachOotheca();
    public static final Item MARACA = new ItemMaraca();
    private static final ItemArmor.ArmorMaterial SOMBRERO_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_SOMBRERO", 14, new int[] { 2, 2, 2, 2 }, 30);
    public static final Item SOMBRERO = new ItemSombrero(SOMBRERO_ARMOR);

    public static final Item SEAL_SPAWN_EGG = new ItemMobSpawnEgg(
        "seal",
        0x483C32,
        0x66594C,
        industries.angelic.mobrewind.common.entity.EntitySeal::new);
    public static final Item SERRATED_SHARK_TOOTH = new Item().setUnlocalizedName("serrated_shark_tooth")
        .setTextureName("mobrewind:serrated_shark_tooth")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item SKELEWAG_SWORD = new ItemSkelewagSword();
    public static final Item FISH_BONES = new Item().setUnlocalizedName("fish_bones")
        .setTextureName("mobrewind:fish_bones")
        .setCreativeTab(CreativeTabs.tabMaterials);

    public static final Item BLOBFISH_SPAWN_EGG = new ItemMobSpawnEgg(
        "blobfish",
        0xDBC6BD,
        0x9E7A7F,
        industries.angelic.mobrewind.common.entity.EntityBlobfish::new);
    public static final Item BLOBFISH = new net.minecraft.item.ItemFood(3, .4F, true)
        .setPotionEffect(net.minecraft.potion.Potion.poison.id, 6, 0, 1)
        .setUnlocalizedName("blobfish")
        .setTextureName("mobrewind:blobfish");
    public static final Item BLOBFISH_BUCKET = new ItemBlobfishBucket();
    public static final Item FISH_OIL = new ItemFishOil();

    public static final Item RACCOON_SPAWN_EGG = new ItemMobSpawnEgg(
        "raccoon",
        0x85827E,
        0x2A2726,
        industries.angelic.mobrewind.common.entity.EntityRaccoon::new);
    public static final Item RACCOON_TAIL = new Item().setUnlocalizedName("raccoon_tail")
        .setTextureName("mobrewind:raccoon_tail")
        .setCreativeTab(CreativeTabs.tabMaterials);
    private static final ItemArmor.ArmorMaterial RACCOON_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_RACCOON", 17, new int[] { 3, 3, 3, 3 }, 21);
    public static final Item FRONTIER_CAP = new ItemFrontierCap(RACCOON_ARMOR);

    public static final Item MIMICUBE_SPAWN_EGG = new ItemMobSpawnEgg(
        "mimicube",
        0x8A80C1,
        0x5E4F6F,
        industries.angelic.mobrewind.common.entity.EntityMimicube::new);
    public static final Item MIMICREAM = new Item().setUnlocalizedName("mimicream")
        .setTextureName("mobrewind:mimicream")
        .setCreativeTab(CreativeTabs.tabMaterials);

    public static final Item MOOSE_SPAWN_EGG = new ItemMobSpawnEgg(
        "moose",
        0x36302A,
        0xD4B183,
        industries.angelic.mobrewind.common.entity.EntityMoose::new);
    public static final Item MOOSE_ANTLER = new Item().setUnlocalizedName("moose_antler")
        .setTextureName("mobrewind:moose_antler")
        .setCreativeTab(CreativeTabs.tabMaterials);
    private static final ItemArmor.ArmorMaterial MOOSE_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_MOOSE", 19, new int[] { 3, 3, 3, 3 }, 21);
    public static final Item MOOSE_HEADGEAR = new ItemMooseHeadgear(MOOSE_ARMOR);
    public static final Item MOOSE_RIBS = new ItemFood(3, .6F, true).setUnlocalizedName("moose_ribs")
        .setTextureName("mobrewind:moose_ribs");
    public static final Item COOKED_MOOSE_RIBS = new ItemFood(7, .85F, true).setUnlocalizedName("cooked_moose_ribs")
        .setTextureName("mobrewind:cooked_moose_ribs");

    public static final Item WARPED_TOAD_SPAWN_EGG = new ItemMobSpawnEgg(
        "warped_toad",
        0x1F968E,
        0xFEAC6D,
        industries.angelic.mobrewind.common.entity.EntityWarpedToad::new);

    public static final Item CAVE_CENTIPEDE_SPAWN_EGG = new ItemMobSpawnEgg(
        "cave_centipede",
        0x342B2E,
        0x733449,
        industries.angelic.mobrewind.common.entity.EntityCaveCentipede::new);
    public static final Item CENTIPEDE_LEG = new Item() {

        @Override
        public boolean isPotionIngredient(ItemStack stack) {
            return true;
        }
    }.setUnlocalizedName("centipede_leg")
        .setTextureName("mobrewind:centipede_leg")
        .setCreativeTab(CreativeTabs.tabMaterials);
    private static final ItemArmor.ArmorMaterial CENTIPEDE_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_CENTIPEDE", 20, new int[] { 6, 6, 6, 6 }, 22);
    public static final Item CENTIPEDE_LEGGINGS = new ItemCentipedeLeggings(CENTIPEDE_ARMOR);

    public static final Item CAPUCHIN_MONKEY_SPAWN_EGG = new ItemMobSpawnEgg(
        "capuchin_monkey",
        0x25211F,
        0xF1DAB3,
        industries.angelic.mobrewind.common.entity.EntityCapuchinMonkey::new);
    public static final Item ANCIENT_DART = new Item() {

        @Override
        public net.minecraft.item.EnumRarity getRarity(ItemStack stack) {
            return net.minecraft.item.EnumRarity.uncommon;
        }
    }.setMaxStackSize(1)
        .setUnlocalizedName("ancient_dart")
        .setTextureName("mobrewind:ancient_dart")
        .setCreativeTab(CreativeTabs.tabCombat);

    public static final Item KOMODO_DRAGON_SPAWN_EGG = new ItemMobSpawnEgg(
        "komodo_dragon",
        0x746C4F,
        0x564231,
        industries.angelic.mobrewind.common.entity.EntityKomodoDragon::new);
    public static final Item KOMODO_SPIT = new Item() {

        @Override
        public boolean isPotionIngredient(ItemStack stack) {
            return true;
        }
    }.setUnlocalizedName("komodo_spit")
        .setTextureName("mobrewind:komodo_spit")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item KOMODO_SPIT_BOTTLE = new Item().setUnlocalizedName("komodo_spit_bottle")
        .setTextureName("mobrewind:komodo_spit_bottle")
        .setCreativeTab(CreativeTabs.tabMaterials);

    public static final Item BANANA_SLUG_SPAWN_EGG = new ItemMobSpawnEgg(
        "banana_slug",
        0xF5D74A,
        0x3C2F14,
        industries.angelic.mobrewind.common.entity.EntityBananaSlug::new);
    public static final Item BANANA_SLUG_SLIME = new Item().setUnlocalizedName("banana_slug_slime")
        .setTextureName("mobrewind:banana_slug_slime")
        .setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMisc);
    public static final Item MANED_WOLF_SPAWN_EGG = new ItemMobSpawnEgg(
        "maned_wolf",
        0xBB7A47,
        0x40271A,
        industries.angelic.mobrewind.common.entity.EntityManedWolf::new);
    public static final Item RAIN_FROG_SPAWN_EGG = new ItemMobSpawnEgg(
        "rain_frog",
        0xC0B59B,
        0x7B664F,
        industries.angelic.mobrewind.common.entity.EntityRainFrog::new);
    public static final Item RHINOCEROS_SPAWN_EGG = new ItemMobSpawnEgg(
        "rhinoceros",
        0xA19594,
        0x827474,
        industries.angelic.mobrewind.common.entity.EntityRhinoceros::new);
    public static final Item ANTEATER_SPAWN_EGG = new ItemMobSpawnEgg(
        "anteater",
        0x4C3F3A,
        0xCCBCB4,
        industries.angelic.mobrewind.common.entity.EntityAnteater::new);
    public static final Item GELADA_MONKEY_SPAWN_EGG = new ItemMobSpawnEgg(
        "gelada_monkey",
        0xB08C64,
        0xFF4E53,
        industries.angelic.mobrewind.common.entity.EntityGeladaMonkey::new);
    public static final Item BUNFUNGUS_SPAWN_EGG = new ItemMobSpawnEgg(
        "bunfungus",
        0x6F6D91,
        0xC92B29,
        industries.angelic.mobrewind.common.entity.EntityBunfungus::new);
    public static final Item JERBOA_SPAWN_EGG = new ItemMobSpawnEgg(
        "jerboa",
        0xDEC48A,
        0xDE9D90,
        industries.angelic.mobrewind.common.entity.EntityJerboa::new);
    /** Alex's Mobs' pig shoes: a tusklin wearing them bucks its rider later and gentler. */
    public static final Item PIGSHOES = new Item().setUnlocalizedName("pigshoes")
        .setTextureName("mobrewind:pigshoes")
        .setMaxStackSize(1)
        .setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMisc);
    public static final Item TUSKLIN_SPAWN_EGG = new ItemMobSpawnEgg(
        "tusklin",
        0x735841,
        0xE8E2D5,
        industries.angelic.mobrewind.common.entity.EntityTusklin::new);
    public static final Item STINK_BOTTLE = new ItemStinkBottle();
    public static final Item GHOSTLY_PICKAXE = new ItemGhostlyPickaxe();
    public static final Item SNAKE_BANNER_PATTERN = new ItemBannerPattern("brazil");
    public static final Item SHED_SNAKE_SKIN = new Item().setUnlocalizedName("shed_snake_skin")
        .setTextureName("mobrewind:shed_snake_skin")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item FROSTSTALKER_HORN = new Item().setUnlocalizedName("froststalker_horn")
        .setTextureName("mobrewind:froststalker_horn")
        .setCreativeTab(CreativeTabs.tabMaterials);
    private static final ItemArmor.ArmorMaterial FROSTSTALKER_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_FROSTSTALKER", 9, new int[] { 3, 3, 3, 3 }, 15);
    public static final Item FROSTSTALKER_HELMET = new ItemFroststalkerHelmet(FROSTSTALKER_ARMOR);
    public static final Item BISON_FUR = new Item().setUnlocalizedName("bison_fur")
        .setTextureName("mobrewind:bison_fur")
        .setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMaterials);
    public static final Item BISON_SPAWN_EGG = new ItemMobSpawnEgg(
        "bison",
        0x4C3A2E,
        0x7A6546,
        industries.angelic.mobrewind.common.entity.EntityBison::new);
    public static final Item ROCKY_ROLLER_SPAWN_EGG = new ItemMobSpawnEgg(
        "rocky_roller",
        0xB0856F,
        0x999184,
        industries.angelic.mobrewind.common.entity.EntityRockyRoller::new);
    public static final Item SUGAR_GLIDER_SPAWN_EGG = new ItemMobSpawnEgg(
        "sugar_glider",
        0x868181,
        0xEBEBE0,
        industries.angelic.mobrewind.common.entity.EntitySugarGlider::new);
    public static final Item SKUNK_SPAWN_EGG = new ItemMobSpawnEgg(
        "skunk",
        0x222D36,
        0xE4E5F2,
        industries.angelic.mobrewind.common.entity.EntitySkunk::new);
    public static final Item CAIMAN_SPAWN_EGG = new ItemMobSpawnEgg(
        "caiman",
        0x5C5631,
        0xBBC45C,
        industries.angelic.mobrewind.common.entity.EntityCaiman::new);
    public static final Item FROSTSTALKER_SPAWN_EGG = new ItemMobSpawnEgg(
        "froststalker",
        0x788AC1,
        0xA1C3FF,
        industries.angelic.mobrewind.common.entity.EntityFroststalker::new);
    public static final Item ANACONDA_SPAWN_EGG = new ItemMobSpawnEgg(
        "anaconda",
        0x565C22,
        0xD3763F,
        industries.angelic.mobrewind.common.entity.EntityAnaconda::new);
    public static final Item UNDERMINER_SPAWN_EGG = new ItemMobSpawnEgg(
        "underminer",
        0xD6E2FF,
        0x6C84C4,
        industries.angelic.mobrewind.common.entity.EntityUnderminer::new);
    public static final Item BLUE_JAY_SPAWN_EGG = new ItemMobSpawnEgg(
        "blue_jay",
        0x5FB7FE,
        0x293B42,
        industries.angelic.mobrewind.common.entity.EntityBlueJay::new);
    public static final Item SEAGULL_SPAWN_EGG = new ItemMobSpawnEgg(
        "seagull",
        0xC9D2DC,
        0xFFD850,
        industries.angelic.mobrewind.common.entity.EntitySeagull::new);
    public static final Item TOUCAN_SPAWN_EGG = new ItemMobSpawnEgg(
        "toucan",
        0xF58F33,
        0x1E2133,
        industries.angelic.mobrewind.common.entity.EntityToucan::new);
    public static final Item POTOO_SPAWN_EGG = new ItemMobSpawnEgg(
        "potoo",
        0x8C7753,
        0xFFC042,
        industries.angelic.mobrewind.common.entity.EntityPotoo::new);
    public static final Item COMB_JELLY_SPAWN_EGG = new ItemMobSpawnEgg(
        "comb_jelly",
        0xCFE9FE,
        0x6EFF8B,
        industries.angelic.mobrewind.common.entity.EntityCombJelly::new);
    public static final Item COMB_JELLY_BUCKET = new ItemMobBucket(
        "comb_jelly_bucket",
        industries.angelic.mobrewind.common.entity.EntityCombJelly::new);
    public static final Item SEA_BEAR_SPAWN_EGG = new ItemMobSpawnEgg(
        "sea_bear",
        0x7E5A3B,
        0x2E6FA8,
        industries.angelic.mobrewind.common.entity.EntitySeaBear::new);
    public static final Item SKELEWAG_SPAWN_EGG = new ItemMobSpawnEgg(
        "skelewag",
        0xD9FCB1,
        0x3A4F30,
        industries.angelic.mobrewind.common.entity.EntitySkelewag::new);
    public static final Item FRILLED_SHARK_SPAWN_EGG = new ItemMobSpawnEgg(
        "frilled_shark",
        0x726B6B,
        0x873D3D,
        industries.angelic.mobrewind.common.entity.EntityFrilledShark::new);
    public static final Item FRILLED_SHARK_BUCKET = new ItemMobBucket(
        "frilled_shark_bucket",
        industries.angelic.mobrewind.common.entity.EntityFrilledShark::new);
    public static final Item FLYING_FISH_SPAWN_EGG = new ItemMobSpawnEgg(
        "flying_fish",
        0x7BBCED,
        0x6881B3,
        industries.angelic.mobrewind.common.entity.EntityFlyingFish::new);
    public static final Item FLYING_FISH_BUCKET = new ItemMobBucket(
        "flying_fish_bucket",
        industries.angelic.mobrewind.common.entity.EntityFlyingFish::new);
    public static final Item FLYING_FISH = new ItemFood(3, .4F, true).setUnlocalizedName("flying_fish")
        .setTextureName("mobrewind:flying_fish");
    public static final Item TRIOPS_SPAWN_EGG = new ItemMobSpawnEgg(
        "triops",
        0x967954,
        0xCA7150,
        industries.angelic.mobrewind.common.entity.EntityTriops::new);
    public static final Item TRIOPS_BUCKET = new ItemMobBucket(
        "triops_bucket",
        industries.angelic.mobrewind.common.entity.EntityTriops::new);
    public static final Item MUDSKIPPER_SPAWN_EGG = new ItemMobSpawnEgg(
        "mudskipper",
        0x60704A,
        0x49806C,
        industries.angelic.mobrewind.common.entity.EntityMudskipper::new);
    public static final Item MUDSKIPPER_BUCKET = new ItemMobBucket(
        "mudskipper_bucket",
        industries.angelic.mobrewind.common.entity.EntityMudskipper::new);
    public static final Item CATFISH_SPAWN_EGG = new ItemMobSpawnEgg(
        "catfish",
        0x807757,
        0x8A7466,
        industries.angelic.mobrewind.common.entity.EntityCatfish::new);
    public static final Item SMALL_CATFISH_BUCKET = new ItemMobBucket(
        "small_catfish_bucket",
        industries.angelic.mobrewind.common.entity.EntityCatfish::new);
    public static final Item MEDIUM_CATFISH_BUCKET = new ItemMobBucket(
        "medium_catfish_bucket",
        industries.angelic.mobrewind.common.entity.EntityCatfish::new);
    public static final Item LARGE_CATFISH_BUCKET = new ItemMobBucket(
        "large_catfish_bucket",
        industries.angelic.mobrewind.common.entity.EntityCatfish::new);
    public static final Item RAW_CATFISH = new ItemFood(2, .3F, true).setUnlocalizedName("raw_catfish")
        .setTextureName("mobrewind:raw_catfish");
    public static final Item COOKED_CATFISH = new ItemFood(5, .5F, true).setUnlocalizedName("cooked_catfish")
        .setTextureName("mobrewind:cooked_catfish");
    public static final Item DEVILS_HOLE_PUPFISH_SPAWN_EGG = new ItemMobSpawnEgg(
        "devils_hole_pupfish",
        0x567BC4,
        0x6C4475,
        industries.angelic.mobrewind.common.entity.EntityDevilsHolePupfish::new);
    public static final Item DEVILS_HOLE_PUPFISH_BUCKET = new ItemMobBucket(
        "devils_hole_pupfish_bucket",
        industries.angelic.mobrewind.common.entity.EntityDevilsHolePupfish::new);
    public static final Item GIANT_SQUID_SPAWN_EGG = new ItemMobSpawnEgg(
        "giant_squid",
        0xAB4B4D,
        0xD67D6B,
        industries.angelic.mobrewind.common.entity.EntityGiantSquid::new);
    public static final Item LOST_TENTACLE = new Item().setUnlocalizedName("lost_tentacle")
        .setTextureName("mobrewind:lost_tentacle")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item MIMIC_OCTOPUS_SPAWN_EGG = new ItemMobSpawnEgg(
        "mimic_octopus",
        0xFFEBDC,
        0x1D1C1F,
        industries.angelic.mobrewind.common.entity.EntityMimicOctopus::new);
    public static final Item MIMIC_OCTOPUS_BUCKET = new ItemMobBucket(
        "mimic_octopus_bucket",
        industries.angelic.mobrewind.common.entity.EntityMimicOctopus::new);
    public static final Item TERRAPIN_SPAWN_EGG = new ItemMobSpawnEgg(
        "terrapin",
        0x6E6E30,
        0x929647,
        industries.angelic.mobrewind.common.entity.EntityTerrapin::new);
    public static final Item TERRAPIN_BUCKET = new ItemMobBucket(
        "terrapin_bucket",
        industries.angelic.mobrewind.common.entity.EntityTerrapin::new);
    public static final Item COSMIC_COD_SPAWN_EGG = new ItemMobSpawnEgg(
        "cosmic_cod",
        0x6985C7,
        0xE2D1FF,
        industries.angelic.mobrewind.common.entity.EntityCosmicCod::new);
    public static final Item COSMIC_COD_BUCKET = new ItemMobBucket(
        "cosmic_cod_bucket",
        industries.angelic.mobrewind.common.entity.EntityCosmicCod::new,
        false);
    public static final Item COSMIC_COD = new ItemFood(6, .3F, false)
        .setPotionEffect(industries.angelic.mobrewind.config.MobConfig.enderFluPotionId, 600, 0, .15F)
        .setUnlocalizedName("cosmic_cod")
        .setTextureName("mobrewind:cosmic_cod");
    public static final Item FLUTTER_SPAWN_EGG = new ItemMobSpawnEgg(
        "flutter",
        0x70922D,
        0xD07BE3,
        industries.angelic.mobrewind.common.entity.EntityFlutter::new);
    public static final Item POTTED_FLUTTER = new ItemFlutterPot();
    public static final Item COSMAW_SPAWN_EGG = new ItemMobSpawnEgg(
        "cosmaw",
        0x746DBD,
        0xD6BFE3,
        industries.angelic.mobrewind.common.entity.EntityCosmaw::new);
    public static final Item SKREECHER_SPAWN_EGG = new ItemMobSpawnEgg(
        "skreecher",
        0x074857,
        0x7FF8FF,
        industries.angelic.mobrewind.common.entity.EntitySkreecher::new);
    public static final Item SKREECHER_SOUL = new Item().setUnlocalizedName("skreecher_soul")
        .setTextureName("mobrewind:skreecher_soul")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item ELASTIC_TENDON = new Item().setUnlocalizedName("elastic_tendon")
        .setTextureName("mobrewind:elastic_tendon")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item MURMUR_SPAWN_EGG = new ItemMobSpawnEgg(
        "murmur",
        0x804448,
        0xB5AF9C,
        industries.angelic.mobrewind.common.entity.EntityMurmur::new);
    public static final Item FARSEER_ARM = new Item().setUnlocalizedName("farseer_arm")
        .setTextureName("mobrewind:farseer_arm")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item FARSEER_SPAWN_EGG = new ItemMobSpawnEgg(
        "farseer",
        0x33374F,
        0x91FF59,
        industries.angelic.mobrewind.common.entity.EntityFarseer::new);
    private static final ItemArmor.ArmorMaterial ROCKY_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_ROCKY", 20, new int[] { 3, 7, 5, 2 }, 10);
    private static final ItemArmor.ArmorMaterial FLYING_FISH_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_FLYING_FISH", 9, new int[] { 1, 1, 1, 1 }, 8);
    private static final ItemArmor.ArmorMaterial NOVELTY_HAT_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_NOVELTY_HAT", 10, new int[] { 2, 2, 2, 2 }, 30);
    private static final ItemArmor.ArmorMaterial KIMONO_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_KIMONO", 8, new int[] { 3, 3, 3, 3 }, 15);
    public static final Item UNSETTLING_KIMONO = new ItemAlexsArmor(
        "unsettling_kimono",
        KIMONO_ARMOR,
        1,
        Item.getItemFromBlock(net.minecraft.init.Blocks.wool));
    public static final Item MOSQUITO_REPELLENT_STEW = new ItemBowlFood("mosquito_repellent_stew", 4, .3F)
        .setAlwaysEdible()
        .setPotionEffect(industries.angelic.mobrewind.config.MobConfig.mosquitoRepellentPotionId, 1200, 0, 1)
        .setCreativeTab(CreativeTabs.tabFood);
    public static final Item RAINBOW_JELLY = new ItemRainbowJelly();
    public static final Item VINE_LASSO = new ItemVineLasso();
    public static final Item SQUID_GRAPPLE = new ItemSquidGrapple();
    public static final Item TENDON_WHIP = new ItemTendonWhip();
    public static final Item STINK_RAY = new ItemStinkRay();
    public static final Item ROCKY_SHELL = new Item().setUnlocalizedName("rocky_shell")
        .setTextureName("mobrewind:rocky_shell")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item ROCKY_CHESTPLATE = new ItemAlexsArmor("rocky_chestplate", ROCKY_ARMOR, 1, ROCKY_SHELL);
    public static final Item FLYING_FISH_BOOTS = new ItemAlexsArmor(
        "flying_fish_boots",
        FLYING_FISH_ARMOR,
        3,
        FLYING_FISH);
    public static final Item NOVELTY_HAT = new ItemAlexsArmor("novelty_hat", NOVELTY_HAT_ARMOR, 0, Items.bone);
    public static final Item MUSIC_DISC_THIME = new ItemThimeRecord();
    public static final Item SOPA_DE_MACACO = new ItemBowlFood("sopa_de_macaco", 5, .4F)
        .setCreativeTab(CreativeTabs.tabFood);
    public static final Item LAVA_BOTTLE = new Item().setUnlocalizedName("lava_bottle")
        .setTextureName("mobrewind:lava_bottle")
        .setMaxStackSize(1)
        .setCreativeTab(CreativeTabs.tabMisc);
    public static final Item STRADDLE_HELMET = new Item().setUnlocalizedName("straddle_helmet")
        .setTextureName("mobrewind:straddle_helmet")
        .setMaxStackSize(1)
        .setCreativeTab(CreativeTabs.tabTransport);
    public static final Item STRADDLE_SADDLE = new Item().setUnlocalizedName("straddle_saddle")
        .setTextureName("mobrewind:straddle_saddle")
        .setMaxStackSize(1)
        .setCreativeTab(CreativeTabs.tabTransport);
    public static final Item LAVIATHAN_SPAWN_EGG = new ItemMobSpawnEgg(
        "laviathan",
        0xD68356,
        0x3C3947,
        industries.angelic.mobrewind.common.entity.EntityLaviathan::new);
    public static final Item LOBSTER_SPAWN_EGG = new ItemMobSpawnEgg(
        "lobster",
        0xC43123,
        0xDD5F38,
        industries.angelic.mobrewind.common.entity.EntityLobster::new);
    public static final Item LOBSTER_BUCKET = new ItemLobsterBucket();
    public static final Item LOBSTER_TAIL = new net.minecraft.item.ItemFood(2, .4F, true)
        .setUnlocalizedName("lobster_tail")
        .setTextureName("mobrewind:lobster_tail");
    public static final Item COOKED_LOBSTER_TAIL = new net.minecraft.item.ItemFood(6, .65F, true)
        .setUnlocalizedName("cooked_lobster_tail")
        .setTextureName("mobrewind:cooked_lobster_tail");

    public static final Item HAMMERHEAD_SHARK_SPAWN_EGG = new ItemMobSpawnEgg(
        "hammerhead_shark",
        0x8A92B5,
        0xB9BED8,
        industries.angelic.mobrewind.common.entity.EntityHammerheadShark::new);
    public static final Item SHARK_TOOTH = new Item().setUnlocalizedName("shark_tooth")
        .setTextureName(MobRewind.MODID + ":shark_tooth")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item SHARK_TOOTH_ARROW = new Item().setUnlocalizedName("shark_tooth_arrow")
        .setTextureName(MobRewind.MODID + ":shark_tooth_arrow")
        .setCreativeTab(CreativeTabs.tabCombat);

    public static final Item ENDERGRADE_SPAWN_EGG = new ItemEndergradeSpawnEgg();
    public static final Item CHORUS_ON_A_STICK = new Item().setUnlocalizedName("chorus_on_a_stick")
        .setTextureName("mobrewind:chorus_on_a_stick")
        .setMaxStackSize(1)
        .setCreativeTab(CreativeTabs.tabTransport);

    private static final ItemArmor.ArmorMaterial ROADRUNNER_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_ROADRUNNER", 18, new int[] { 3, 3, 3, 3 }, 20);
    private static final ItemArmor.ArmorMaterial CROCODILE_ARMOR = EnumHelper
        .addArmorMaterial("MOBREWIND_CROCODILE", 22, new int[] { 3, 7, 5, 2 }, 25);

    public static final Item BEAR_BANNER_PATTERN = new ItemBannerPattern("bear");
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
    public static final Item BLOOD_SAC = new Item().setUnlocalizedName("blood_sac")
        .setTextureName(MobRewind.MODID + ":blood_sac")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item MOSQUITO_PROBOSCIS = new Item().setUnlocalizedName("mosquito_proboscis")
        .setTextureName(MobRewind.MODID + ":mosquito_proboscis")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item MOSQUITO_LARVA = new Item().setUnlocalizedName("mosquito_larva")
        .setTextureName(MobRewind.MODID + ":mosquito_larva")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item BLOOD_SPRAYER = new ItemBloodSprayer();
    public static final Item CRIMSON_MOSQUITO_SPAWN_EGG = new ItemCrimsonMosquitoSpawnEgg();
    public static final Item RATTLESNAKE_SPAWN_EGG = new ItemRattlesnakeSpawnEgg();
    public static final Item RATTLESNAKE_RATTLE = new Item() {

        @Override
        public boolean isPotionIngredient(ItemStack stack) {
            return true;
        }
    }.setUnlocalizedName("rattlesnake_rattle")
        .setTextureName(MobRewind.MODID + ":rattlesnake_rattle")
        .setCreativeTab(CreativeTabs.tabMaterials);
    public static final Item POISON_BOTTLE = new Item().setUnlocalizedName("poison_bottle")
        .setTextureName(MobRewind.MODID + ":poison_bottle")
        .setCreativeTab(CreativeTabs.tabMaterials);

    private static boolean registered;

    public static void register() {
        GameRegistry.registerItem(COLOSSOTEUS_SPAWN_EGG, "spawn_egg_colossoteus");
        ((ItemMobSpawnEgg) COLOSSOTEUS_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(COLOSSOTEUS_SONAR_ORGAN, "colossoteus_sonar_organ");
        GameRegistry.registerItem(COLOSSOTEUS_FOSSIL, "colossoteus_fossil");
        GameRegistry.registerItem(THALASSOPHOBIA_RAW_FISH, "thalassophobia_raw_fish_meat");
        GameRegistry.registerItem(VOID_WORM_SPAWN_EGG, "spawn_egg_void_worm");
        ((ItemMobSpawnEgg) VOID_WORM_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(MYSTERIOUS_WORM, "mysterious_worm");
        GameRegistry.registerItem(VOID_WORM_EYE, "void_worm_eye");
        GameRegistry.registerItem(VOID_WORM_MANDIBLE, "void_worm_mandible");
        GameRegistry.registerItem(DIMENSIONAL_CARVER, "dimensional_carver");
        GameRegistry.registerItem(SHATTERED_DIMENSIONAL_CARVER, "shattered_dimensional_carver");
        industries.angelic.mobrewind.api.enderiophage.EnderiophageRegistry.registerRecipe(
            new industries.angelic.mobrewind.api.enderiophage.EnderiophageRegistry.Recipe(
                s -> s.getItem() == MOSQUITO_LARVA,
                new ItemStack(MYSTERIOUS_WORM),
                120));
        GameRegistry.registerItem(TARANTULA_HAWK_SPAWN_EGG, "spawn_egg_tarantula_hawk");
        ((ItemMobSpawnEgg) TARANTULA_HAWK_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(TARANTULA_HAWK_WING_FRAGMENT, "tarantula_hawk_wing_fragment");
        GameRegistry.registerItem(TARANTULA_HAWK_WING, "tarantula_hawk_wing");
        GameRegistry.registerItem(TARANTULA_HAWK_ELYTRA, "tarantula_hawk_elytra");
        GameRegistry.registerItem(HAWK_BANNER_PATTERN, "banner_pattern_new_mexico");
        GameRegistry.addShapelessRecipe(new ItemStack(HAWK_BANNER_PATTERN), Items.paper, TARANTULA_HAWK_WING_FRAGMENT);
        GameRegistry
            .addRecipe(new ItemStack(TARANTULA_HAWK_WING), "FFF", "FFF", "FFF", 'F', TARANTULA_HAWK_WING_FRAGMENT);
        GameRegistry.registerItem(ENDERIOPHAGE_SPAWN_EGG, "spawn_egg_enderiophage");
        GameRegistry.registerItem(BALD_EAGLE_SPAWN_EGG, "spawn_egg_bald_eagle");
        GameRegistry.registerItem(TIGER_SPAWN_EGG, "spawn_egg_tiger");
        ((ItemMobSpawnEgg) TIGER_SPAWN_EGG).registerDispenserBehavior();
        ((ItemMobSpawnEgg) BALD_EAGLE_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(FALCONRY_GLOVE, "falconry_glove");
        GameRegistry.registerItem(FALCONRY_HOOD, "falconry_hood");
        GameRegistry.addRecipe(new ItemStack(ROCKY_CHESTPLATE), "S S", "SSS", "SSS", 'S', ROCKY_SHELL);
        GameRegistry.addRecipe(
            new net.minecraftforge.oredict.ShapedOreRecipe(
                new ItemStack(TENDON_WHIP),
                " CC",
                "TTC",
                "ST ",
                'C',
                DROPBEAR_CLAW,
                'T',
                ELASTIC_TENDON,
                'S',
                "stickWood"));
        GameRegistry.addRecipe(
            new ItemStack(STINK_RAY),
            "SS ",
            "IIH",
            "I  ",
            'S',
            STINK_BOTTLE,
            'I',
            Items.iron_ingot,
            'H',
            net.minecraft.init.Blocks.hopper);
        GameRegistry.addRecipe(
            new ItemStack(VINE_LASSO),
            " VL",
            "VSV",
            "SV ",
            'V',
            net.minecraft.init.Blocks.vine,
            'L',
            Items.lead,
            'S',
            SHED_SNAKE_SKIN);
        GameRegistry.addRecipe(
            new ItemStack(industries.angelic.mobrewind.common.block.ModBlocks.RAINBOW_GLASS, 8),
            "GGG",
            "GRG",
            "GGG",
            'G',
            net.minecraft.init.Blocks.glass,
            'R',
            RAINBOW_JELLY);
        GameRegistry.addShapelessRecipe(
            new ItemStack(MOSQUITO_REPELLENT_STEW),
            Items.bowl,
            industries.angelic.mobrewind.common.block.ModBlocks.TRIOPS_EGGS,
            STINK_BOTTLE,
            industries.angelic.mobrewind.common.block.ModBlocks.TRIOPS_EGGS);
        GameRegistry.addRecipe(
            new ItemStack(industries.angelic.mobrewind.common.block.ModBlocks.BANANA_SLUG_SLIME_BLOCK),
            "FFF",
            "FFF",
            "FFF",
            'F',
            BANANA_SLUG_SLIME);
        GameRegistry.addShapelessRecipe(
            new ItemStack(BANANA_SLUG_SLIME, 9),
            industries.angelic.mobrewind.common.block.ModBlocks.BANANA_SLUG_SLIME_BLOCK);
        GameRegistry.addRecipe(new ItemStack(FLYING_FISH_BOOTS), "S S", "F F", 'S', Items.string, 'F', FLYING_FISH);
        GameRegistry.addShapelessRecipe(
            new ItemStack(SOPA_DE_MACACO),
            Items.bowl,
            industries.angelic.mobrewind.common.block.ModBlocks.BANANA_PEEL,
            net.minecraft.init.Blocks.brown_mushroom,
            Items.bone);
        // Alex's Mobs' sculk boomer, of sculk, skreecher souls and bone blocks from Et Futurum Requiem; without it,
        // soul sand and bones.
        Object sculk = net.minecraft.block.Block.blockRegistry.getObject("etfuturum:sculk"),
            boneBlock = net.minecraft.block.Block.blockRegistry.getObject("etfuturum:bone");
        boolean efr = sculk instanceof net.minecraft.block.Block && sculk != net.minecraft.init.Blocks.air
            && boneBlock instanceof net.minecraft.block.Block
            && boneBlock != net.minecraft.init.Blocks.air;
        GameRegistry.addRecipe(
            new ItemStack(industries.angelic.mobrewind.common.block.ModBlocks.SCULK_BOOMER),
            "FFF",
            "SSS",
            "BBB",
            'F',
            efr ? sculk : net.minecraft.init.Blocks.soul_sand,
            'S',
            SKREECHER_SOUL,
            'B',
            efr ? boneBlock : Items.bone);
        // Alex's Mobs' straddlite tack and saddle, for riding laviathans.
        GameRegistry.addRecipe(new ItemStack(STRADDLE_HELMET), "S  ", "SS ", "LL ", 'S', STRADDLITE, 'L', Items.string);
        GameRegistry.addRecipe(new ItemStack(STRADDLE_SADDLE), "EE", "SS", 'S', STRADDLITE, 'E', Items.saddle);
        GameRegistry.addRecipe(new ItemStack(FALCONRY_GLOVE), " L ", "LLL", " H ", 'L', Items.leather, 'H', BEAR_FUR);
        GameRegistry.addRecipe(new ItemStack(FALCONRY_HOOD), " LF", "L L", 'L', Items.leather, 'F', ROADRUNNER_FEATHER);
        GameRegistry.addRecipe(new ItemStack(FALCONRY_HOOD), "FL ", "L L", 'L', Items.leather, 'F', ROADRUNNER_FEATHER);
        ((ItemMobSpawnEgg) ENDERIOPHAGE_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(ENDERIOPHAGE_ROCKET, "enderiophage_rocket");
        GameRegistry.registerItem(MUSIC_DISC_DAZE, "music_disc_daze");
        industries.angelic.mobrewind.api.enderiophage.EnderiophageRegistry.registerRecipe(
            new industries.angelic.mobrewind.api.enderiophage.EnderiophageRegistry.Recipe(
                s -> s.getItem() instanceof net.minecraft.item.ItemRecord && s.getItem() != MUSIC_DISC_DAZE,
                new ItemStack(MUSIC_DISC_DAZE),
                120));
        GameRegistry.addRecipe(
            new net.minecraftforge.oredict.ShapedOreRecipe(
                new ItemStack(ENDERIOPHAGE_ROCKET, 3),
                " C ",
                " I ",
                "EIE",
                'C',
                industries.angelic.mobrewind.common.block.ModBlocks.CAPSID,
                'I',
                "nuggetIron",
                'E',
                Blocks.end_stone));
        net.minecraft.block.BlockDispenser.dispenseBehaviorRegistry
            .putObject(ENDERIOPHAGE_ROCKET, new net.minecraft.dispenser.BehaviorDefaultDispenseItem() {

                @Override
                protected ItemStack dispenseStack(net.minecraft.dispenser.IBlockSource source, ItemStack stack) {
                    net.minecraft.dispenser.IPosition p = net.minecraft.block.BlockDispenser.func_149939_a(source);
                    industries.angelic.mobrewind.common.entity.EntityEnderiophageRocket rocket = new industries.angelic.mobrewind.common.entity.EntityEnderiophageRocket(
                        source.getWorld(),
                        p.getX(),
                        p.getY(),
                        p.getZ());
                    ItemStack before = stack.copy();
                    if (!industries.angelic.mobrewind.api.enderiophage.EnderiophageRegistry.permit(
                        industries.angelic.mobrewind.api.enderiophage.EnderiophageActionEvent.Kind.ROCKET,
                        source.getWorld(),
                        null,
                        rocket,
                        source.getXInt(),
                        source.getYInt(),
                        source.getZInt(),
                        stack) || !ItemStack.areItemStacksEqual(before, stack)) return stack;
                    if (source.getWorld()
                        .spawnEntityInWorld(rocket)) {
                        if (ItemStack.areItemStacksEqual(before, stack)) stack.stackSize--;
                        else rocket.setDead();
                    } else rocket.setDead();
                    return stack;
                }
            });
        GameRegistry.registerItem(CACHALOT_WHALE_SPAWN_EGG, "spawn_egg_cachalot_whale");
        GameRegistry.registerItem(LEAFCUTTER_ANT_SPAWN_EGG, "spawn_egg_leafcutter_ant");
        ((ItemMobSpawnEgg) LEAFCUTTER_ANT_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(GONGYLIDIA, "gongylidia");
        GameRegistry.registerItem(LEAFCUTTER_ANT_PUPA, "leafcutter_ant_pupa");
        ((ItemMobSpawnEgg) CACHALOT_WHALE_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(AMBERGRIS, "ambergris");
        GameRegistry.registerItem(CACHALOT_WHALE_TOOTH, "cachalot_whale_tooth");
        GameRegistry.registerItem(ECHOLOCATOR, "echolocator");
        GameRegistry.registerItem(ENDOLOCATOR, "endolocator");
        GameRegistry.registerFuelHandler(stack -> stack != null && stack.getItem() == AMBERGRIS ? 12800 : 0);
        GameRegistry.addRecipe(
            new net.minecraftforge.oredict.ShapedOreRecipe(
                new ItemStack(ECHOLOCATOR),
                "CPC",
                "PAP",
                " P ",
                'C',
                CACHALOT_WHALE_TOOTH,
                'P',
                "ingotIron",
                'A',
                AMBERGRIS));
        GameRegistry
            .addRecipe(new ItemStack(ENDOLOCATOR), " P ", "PAP", " P ", 'P', Items.ender_pearl, 'A', ECHOLOCATOR);
        GameRegistry.registerItem(PUPFISH_LOCATOR, "pupfish_locator");
        GameRegistry.addRecipe(
            new ItemStack(PUPFISH_LOCATOR),
            "SBS",
            "BAB",
            "SBS",
            'S',
            Items.slime_ball,
            'B',
            FISH_BONES,
            'A',
            ECHOLOCATOR);
        GameRegistry.registerItem(KANGAROO_SPAWN_EGG, "spawn_egg_kangaroo");
        ((ItemMobSpawnEgg) KANGAROO_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(KANGAROO_MEAT, "kangaroo_meat");
        GameRegistry.registerItem(COOKED_KANGAROO_MEAT, "cooked_kangaroo_meat");
        GameRegistry.registerItem(KANGAROO_BURGER, "kangaroo_burger");
        GameRegistry.addSmelting(KANGAROO_MEAT, new ItemStack(COOKED_KANGAROO_MEAT), .15F);
        GameRegistry.addShapelessRecipe(new ItemStack(Items.leather), KANGAROO_HIDE, KANGAROO_HIDE);
        GameRegistry
            .addRecipe(new ItemStack(KANGAROO_BURGER), "B", "K", "B", 'B', Items.bread, 'K', COOKED_KANGAROO_MEAT);
        GameRegistry.registerItem(TASMANIAN_DEVIL_SPAWN_EGG, "spawn_egg_tasmanian_devil");
        ((ItemMobSpawnEgg) TASMANIAN_DEVIL_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(DROPBEAR_SPAWN_EGG, "spawn_egg_dropbear");
        ((ItemMobSpawnEgg) DROPBEAR_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(DROPBEAR_CLAW, "dropbear_claw");
        GameRegistry.addShapelessRecipe(
            new ItemStack(net.minecraft.init.Items.flint_and_steel),
            DROPBEAR_CLAW,
            net.minecraft.init.Items.flint);
        GameRegistry.registerItem(PLATYPUS_SPAWN_EGG, "spawn_egg_platypus");
        ((ItemMobSpawnEgg) PLATYPUS_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(PLATYPUS_BUCKET, "platypus_bucket");
        ((ItemPlatypusBucket) PLATYPUS_BUCKET).registerDispenserBehavior();
        GameRegistry.registerItem(FEDORA, "fedora");
        GameRegistry.registerItem(EMU_SPAWN_EGG, "spawn_egg_emu");
        ((ItemMobSpawnEgg) EMU_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(EMU_EGG, "emu_egg");
        ((ItemEmuEgg) EMU_EGG).registerDispenser();
        GameRegistry.registerItem(EMU_FEATHER, "emu_feather");
        GameRegistry.registerItem(BOILED_EMU_EGG, "boiled_emu_egg");
        GameRegistry.registerItem(KANGAROO_HIDE, "kangaroo_hide");
        GameRegistry.registerItem(KANGAROO_BANNER_PATTERN, "banner_pattern_australia_0");
        GameRegistry.addShapelessRecipe(new ItemStack(KANGAROO_BANNER_PATTERN), Items.paper, KANGAROO_HIDE);
        GameRegistry.registerItem(EMU_LEGGINGS, "emu_leggings");
        GameRegistry.registerItem(EMU_BANNER_PATTERN, "banner_pattern_australia_1");
        GameRegistry.addShapelessRecipe(new ItemStack(EMU_BANNER_PATTERN), Items.paper, EMU_FEATHER);
        GameRegistry.addRecipe(new ItemStack(EMU_LEGGINGS), "FKF", "K K", "F F", 'F', EMU_FEATHER, 'K', KANGAROO_HIDE);
        GameRegistry.addSmelting(EMU_EGG, new ItemStack(BOILED_EMU_EGG), .15F);
        GameRegistry.registerItem(STRADDLER_SPAWN_EGG, "spawn_egg_straddler");
        GameRegistry.registerItem(STRADPOLE_SPAWN_EGG, "spawn_egg_stradpole");
        ((ItemMobSpawnEgg) STRADDLER_SPAWN_EGG).registerDispenserBehavior();
        ((ItemMobSpawnEgg) STRADPOLE_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(STRADDLITE, "straddlite");
        GameRegistry.registerItem(STRADDLEBOARD, "straddleboard");
        GameRegistry.addRecipe(new StraddleboardDyeRecipe());
        GameRegistry.addRecipe(
            new net.minecraftforge.oredict.ShapedOreRecipe(
                new ItemStack(STRADDLEBOARD),
                " SN",
                "SNS",
                "NS ",
                'S',
                STRADDLITE,
                'N',
                "ingotNetherite"));
        GameRegistry.registerItem(STRADPOLE_BUCKET, "stradpole_bucket");
        ((ItemStradpoleBucket) STRADPOLE_BUCKET).registerDispenserBehavior();
        industries.angelic.mobrewind.api.straddler.StraddlerRegistry
            .registerGrowable(s -> s.getItem() == MOSQUITO_LARVA);
        GameRegistry.registerItem(WARPED_MOSCO_SPAWN_EGG, "spawn_egg_warped_mosco");
        ((ItemMobSpawnEgg) WARPED_MOSCO_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(HEMOLYMPH_SAC, "hemolymph_sac");
        GameRegistry.registerItem(WARPED_MUSCLE, "warped_muscle");
        GameRegistry.registerItem(WARPED_MIXTURE, "warped_mixture");
        GameRegistry.registerItem(HEMOLYMPH_BLASTER, "hemolymph_blaster");
        GameRegistry.addRecipe(
            new net.minecraftforge.oredict.ShapedOreRecipe(
                new ItemStack(HEMOLYMPH_BLASTER),
                "SSS",
                "CBP",
                "M  ",
                'S',
                HEMOLYMPH_SAC,
                'C',
                MIMICREAM,
                'B',
                new ItemStack(BLOOD_SPRAYER, 1, 32767),
                'P',
                MOSQUITO_PROBOSCIS,
                'M',
                WARPED_MUSCLE));
        GameRegistry.registerItem(GUSTER_SPAWN_EGG, "spawn_egg_guster");
        ((ItemMobSpawnEgg) GUSTER_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(GUSTER_EYE, "guster_eye");
        GameRegistry.registerItem(POCKET_SAND, "pocket_sand");
        GameRegistry.addRecipe(
            new net.minecraftforge.oredict.ShapedOreRecipe(
                new ItemStack(POCKET_SAND),
                "SSS",
                "LEL",
                "LLL",
                'S',
                new ItemStack(Blocks.sand, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE),
                'L',
                Items.leather,
                'E',
                GUSTER_EYE));
        GameRegistry.registerItem(MANTIS_SHRIMP_SPAWN_EGG, "spawn_egg_mantis_shrimp");
        GameRegistry.registerItem(SHRIMP_FRIED_RICE, "shrimp_fried_rice");
        ((ItemMobSpawnEgg) MANTIS_SHRIMP_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(MUNGUS_SPAWN_EGG, "spawn_egg_mungus");
        GameRegistry.registerItem(MUNGAL_SPORES, "mungal_spores");
        ((ItemMobSpawnEgg) MUNGUS_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(SNAPPING_TURTLE_SPAWN_EGG, "spawn_egg_alligator_snapping_turtle");
        GameRegistry.registerItem(SPIKED_SCUTE, "spiked_scute");
        GameRegistry.registerItem(SPIKED_TURTLE_SHELL, "spiked_turtle_shell");
        ((ItemMobSpawnEgg) SNAPPING_TURTLE_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.addRecipe(new SpikedTurtleShellRecipe());
        GameRegistry.registerItem(SPECTRE_SPAWN_EGG, "spawn_egg_spectre");
        GameRegistry.registerItem(CROW_SPAWN_EGG, "spawn_egg_crow");
        ((ItemMobSpawnEgg) CROW_SPAWN_EGG).registerDispenserBehavior();
        ((ItemMobSpawnEgg) SPECTRE_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(SNOW_LEOPARD_SPAWN_EGG, "spawn_egg_snow_leopard");
        ((ItemMobSpawnEgg) SNOW_LEOPARD_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(SOUL_VULTURE_SPAWN_EGG, "spawn_egg_soul_vulture");
        GameRegistry.registerItem(SOUL_HEART, "soul_heart");
        ((ItemMobSpawnEgg) SOUL_VULTURE_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(COCKROACH_SPAWN_EGG, "spawn_egg_cockroach");
        GameRegistry.registerItem(SHOEBILL_SPAWN_EGG, "spawn_egg_shoebill");
        GameRegistry.registerItem(ELEPHANT_SPAWN_EGG, "spawn_egg_elephant");
        GameRegistry.registerItem(ACACIA_BLOSSOM, "acacia_blossom");
        ((ItemMobSpawnEgg) ELEPHANT_SPAWN_EGG).registerDispenserBehavior();
        ((ItemMobSpawnEgg) SHOEBILL_SPAWN_EGG).registerDispenserBehavior();
        ((ItemMobSpawnEgg) COCKROACH_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(COCKROACH_WING_FRAGMENT, "cockroach_wing_fragment");
        GameRegistry.registerItem(COCKROACH_WING, "cockroach_wing");
        GameRegistry.registerItem(COCKROACH_OOTHECA, "cockroach_ootheca");
        GameRegistry.registerItem(MARACA, "maraca");
        GameRegistry.registerItem(SOMBRERO, "sombrero");
        GameRegistry.addRecipe(new ItemStack(COCKROACH_WING), "FFF", "FFF", "FFF", 'F', COCKROACH_WING_FRAGMENT);
        GameRegistry.addRecipe(
            new net.minecraftforge.oredict.ShapedOreRecipe(
                new ItemStack(MARACA),
                " P ",
                "PRP",
                " S ",
                'P',
                "plankWood",
                'R',
                RATTLESNAKE_RATTLE,
                'S',
                "stickWood"));
        net.minecraft.block.BlockDispenser.dispenseBehaviorRegistry
            .putObject(COCKROACH_OOTHECA, new net.minecraft.dispenser.BehaviorProjectileDispense() {

                @Override
                protected net.minecraft.entity.IProjectile getProjectileEntity(net.minecraft.world.World world,
                    net.minecraft.dispenser.IPosition pos) {
                    industries.angelic.mobrewind.common.entity.EntityCockroachEgg egg = new industries.angelic.mobrewind.common.entity.EntityCockroachEgg(
                        world);
                    egg.setPosition(pos.getX(), pos.getY(), pos.getZ());
                    return egg;
                }
            });
        GameRegistry.registerItem(SEAL_SPAWN_EGG, "spawn_egg_seal");
        GameRegistry.registerItem(SERRATED_SHARK_TOOTH, "serrated_shark_tooth");
        GameRegistry.registerItem(FISH_BONES, "fish_bones");
        GameRegistry.registerItem(SKELEWAG_SWORD, "skelewag_sword");
        GameRegistry.addShapelessRecipe(new ItemStack(Items.dye, 2, 15), FISH_BONES);
        if (registered) throw new IllegalStateException("Mob Rewind items are already registered");
        registered = true;
        GameRegistry.registerItem(MIMICUBE_SPAWN_EGG, "spawn_egg_mimicube");
        GameRegistry.registerItem(RACCOON_SPAWN_EGG, "spawn_egg_raccoon");
        GameRegistry.registerItem(BLOBFISH_SPAWN_EGG, "spawn_egg_blobfish");
        ((ItemMobSpawnEgg) BLOBFISH_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(BLOBFISH, "blobfish");
        GameRegistry.registerItem(BLOBFISH_BUCKET, "blobfish_bucket");
        ((ItemBlobfishBucket) BLOBFISH_BUCKET).registerDispenserBehavior();
        GameRegistry.registerItem(FISH_OIL, "fish_oil");
        GameRegistry
            .addShapelessRecipe(new ItemStack(FISH_OIL), BLOBFISH, BLOBFISH, BLOBFISH, BLOBFISH, Items.glass_bottle);
        GameRegistry.registerItem(RACCOON_TAIL, "raccoon_tail");
        GameRegistry.registerItem(FRONTIER_CAP, "frontier_cap");
        GameRegistry.addRecipe(
            new ItemStack(FRONTIER_CAP),
            "HHH",
            "HCH",
            "  T",
            'H',
            BEAR_FUR,
            'C',
            Items.leather_helmet,
            'T',
            RACCOON_TAIL);
        ((ItemMobSpawnEgg) MIMICUBE_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(MIMICREAM, "mimicream");
        GameRegistry.addRecipe(new MimicreamRecipe());
        GameRegistry.registerItem(MOOSE_SPAWN_EGG, "spawn_egg_moose");
        ((ItemMobSpawnEgg) MOOSE_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(MOOSE_ANTLER, "moose_antler");
        GameRegistry.registerItem(MOOSE_HEADGEAR, "moose_headgear");
        GameRegistry.registerItem(MOOSE_RIBS, "moose_ribs");
        GameRegistry.registerItem(COOKED_MOOSE_RIBS, "cooked_moose_ribs");
        GameRegistry.addSmelting(MOOSE_RIBS, new ItemStack(COOKED_MOOSE_RIBS), .15F);
        GameRegistry.addRecipe(
            new net.minecraftforge.oredict.ShapedOreRecipe(
                new ItemStack(MOOSE_HEADGEAR),
                "AIA",
                "S S",
                'A',
                MOOSE_ANTLER,
                'I',
                "ingotIron",
                'S',
                Items.string));
        GameRegistry.registerItem(WARPED_TOAD_SPAWN_EGG, "spawn_egg_warped_toad");
        ((ItemMobSpawnEgg) WARPED_TOAD_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(CAVE_CENTIPEDE_SPAWN_EGG, "spawn_egg_cave_centipede");
        ((ItemMobSpawnEgg) CAVE_CENTIPEDE_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(CENTIPEDE_LEG, "centipede_leg");
        GameRegistry.registerItem(CENTIPEDE_LEGGINGS, "centipede_leggings");
        GameRegistry.addRecipe(new ItemStack(CENTIPEDE_LEGGINGS), "SSS", "S S", "S S", 'S', CENTIPEDE_LEG);
        GameRegistry.registerItem(CAPUCHIN_MONKEY_SPAWN_EGG, "spawn_egg_capuchin_monkey");
        ((ItemMobSpawnEgg) CAPUCHIN_MONKEY_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(ANCIENT_DART, "ancient_dart");
        GameRegistry.registerItem(KOMODO_DRAGON_SPAWN_EGG, "spawn_egg_komodo_dragon");
        ((ItemMobSpawnEgg) KOMODO_DRAGON_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(KOMODO_SPIT, "komodo_spit");
        GameRegistry.registerItem(KOMODO_SPIT_BOTTLE, "komodo_spit_bottle");
        GameRegistry.addShapelessRecipe(
            new ItemStack(KOMODO_SPIT_BOTTLE),
            Items.glass_bottle,
            KOMODO_SPIT,
            KOMODO_SPIT,
            KOMODO_SPIT,
            KOMODO_SPIT);
        GameRegistry.addShapelessRecipe(new ItemStack(Items.slime_ball), KOMODO_SPIT, KOMODO_SPIT, KOMODO_SPIT);
        GameRegistry.registerItem(BANANA_SLUG_SPAWN_EGG, "spawn_egg_banana_slug");
        ((ItemMobSpawnEgg) BANANA_SLUG_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(BANANA_SLUG_SLIME, "banana_slug_slime");
        // Alex's Mobs only bakes it into a slime block; here it does what slime balls do.
        net.minecraftforge.oredict.OreDictionary.registerOre("slimeball", BANANA_SLUG_SLIME);
        GameRegistry.registerItem(MANED_WOLF_SPAWN_EGG, "spawn_egg_maned_wolf");
        ((ItemMobSpawnEgg) MANED_WOLF_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(RAIN_FROG_SPAWN_EGG, "spawn_egg_rain_frog");
        ((ItemMobSpawnEgg) RAIN_FROG_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(RHINOCEROS_SPAWN_EGG, "spawn_egg_rhinoceros");
        ((ItemMobSpawnEgg) RHINOCEROS_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(ANTEATER_SPAWN_EGG, "spawn_egg_anteater");
        ((ItemMobSpawnEgg) ANTEATER_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(GELADA_MONKEY_SPAWN_EGG, "spawn_egg_gelada_monkey");
        ((ItemMobSpawnEgg) GELADA_MONKEY_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(BUNFUNGUS_SPAWN_EGG, "spawn_egg_bunfungus");
        ((ItemMobSpawnEgg) BUNFUNGUS_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(JERBOA_SPAWN_EGG, "spawn_egg_jerboa");
        ((ItemMobSpawnEgg) JERBOA_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(PIGSHOES, "pigshoes");
        // Alex's Mobs gets them from piglin bartering, which 1.7.10 lacks.
        GameRegistry.addRecipe(new ItemStack(PIGSHOES), "N N", "G G", 'N', Items.gold_nugget, 'G', Items.gold_ingot);
        GameRegistry.registerItem(TUSKLIN_SPAWN_EGG, "spawn_egg_tusklin");
        ((ItemMobSpawnEgg) TUSKLIN_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(BISON_FUR, "bison_fur");
        GameRegistry.registerItem(STINK_BOTTLE, "stink_bottle");
        GameRegistry.registerItem(GHOSTLY_PICKAXE, "ghostly_pickaxe");
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new ItemGhostlyPickaxe.Drops());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new ItemGhostlyPickaxe.Breaking());
        GameRegistry.registerItem(SHED_SNAKE_SKIN, "shed_snake_skin");
        GameRegistry.registerItem(SNAKE_BANNER_PATTERN, "banner_pattern_brazil");
        GameRegistry.addShapelessRecipe(new ItemStack(SNAKE_BANNER_PATTERN), Items.paper, SHED_SNAKE_SKIN);
        GameRegistry.registerItem(FROSTSTALKER_HORN, "froststalker_horn");
        GameRegistry.registerItem(FROSTSTALKER_HELMET, "froststalker_helmet");
        GameRegistry.addRecipe(
            new ItemStack(FROSTSTALKER_HELMET),
            " H ",
            "III",
            "I I",
            'H',
            FROSTSTALKER_HORN,
            'I',
            Blocks.packed_ice);
        GameRegistry.registerItem(BISON_SPAWN_EGG, "spawn_egg_bison");
        ((ItemMobSpawnEgg) BISON_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(ROCKY_ROLLER_SPAWN_EGG, "spawn_egg_rocky_roller");
        ((ItemMobSpawnEgg) ROCKY_ROLLER_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(SUGAR_GLIDER_SPAWN_EGG, "spawn_egg_sugar_glider");
        ((ItemMobSpawnEgg) SUGAR_GLIDER_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(SKUNK_SPAWN_EGG, "spawn_egg_skunk");
        ((ItemMobSpawnEgg) SKUNK_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(CAIMAN_SPAWN_EGG, "spawn_egg_caiman");
        ((ItemMobSpawnEgg) CAIMAN_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(FROSTSTALKER_SPAWN_EGG, "spawn_egg_froststalker");
        ((ItemMobSpawnEgg) FROSTSTALKER_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(ANACONDA_SPAWN_EGG, "spawn_egg_anaconda");
        ((ItemMobSpawnEgg) ANACONDA_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(UNDERMINER_SPAWN_EGG, "spawn_egg_underminer");
        ((ItemMobSpawnEgg) UNDERMINER_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(BLUE_JAY_SPAWN_EGG, "spawn_egg_blue_jay");
        ((ItemMobSpawnEgg) BLUE_JAY_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(SEAGULL_SPAWN_EGG, "spawn_egg_seagull");
        ((ItemMobSpawnEgg) SEAGULL_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(TOUCAN_SPAWN_EGG, "spawn_egg_toucan");
        ((ItemMobSpawnEgg) TOUCAN_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(POTOO_SPAWN_EGG, "spawn_egg_potoo");
        ((ItemMobSpawnEgg) POTOO_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(COMB_JELLY_SPAWN_EGG, "spawn_egg_comb_jelly");
        ((ItemMobSpawnEgg) COMB_JELLY_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(COMB_JELLY_BUCKET, "comb_jelly_bucket");
        ((ItemMobBucket) COMB_JELLY_BUCKET).registerDispenserBehavior();
        GameRegistry.registerItem(SEA_BEAR_SPAWN_EGG, "spawn_egg_sea_bear");
        ((ItemMobSpawnEgg) SEA_BEAR_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(SKELEWAG_SPAWN_EGG, "spawn_egg_skelewag");
        ((ItemMobSpawnEgg) SKELEWAG_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(FRILLED_SHARK_SPAWN_EGG, "spawn_egg_frilled_shark");
        ((ItemMobSpawnEgg) FRILLED_SHARK_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(FRILLED_SHARK_BUCKET, "frilled_shark_bucket");
        ((ItemMobBucket) FRILLED_SHARK_BUCKET).registerDispenserBehavior();
        GameRegistry.registerItem(FLYING_FISH_SPAWN_EGG, "spawn_egg_flying_fish");
        ((ItemMobSpawnEgg) FLYING_FISH_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(FLYING_FISH_BUCKET, "flying_fish_bucket");
        ((ItemMobBucket) FLYING_FISH_BUCKET).registerDispenserBehavior();
        GameRegistry.registerItem(FLYING_FISH, "flying_fish");
        GameRegistry.registerItem(TRIOPS_SPAWN_EGG, "spawn_egg_triops");
        ((ItemMobSpawnEgg) TRIOPS_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(TRIOPS_BUCKET, "triops_bucket");
        ((ItemMobBucket) TRIOPS_BUCKET).registerDispenserBehavior();
        GameRegistry.registerItem(MUDSKIPPER_SPAWN_EGG, "spawn_egg_mudskipper");
        ((ItemMobSpawnEgg) MUDSKIPPER_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(MUDSKIPPER_BUCKET, "mudskipper_bucket");
        ((ItemMobBucket) MUDSKIPPER_BUCKET).registerDispenserBehavior();
        GameRegistry.registerItem(CATFISH_SPAWN_EGG, "spawn_egg_catfish");
        ((ItemMobSpawnEgg) CATFISH_SPAWN_EGG).registerDispenserBehavior();
        for (Item bucket : new Item[] { SMALL_CATFISH_BUCKET, MEDIUM_CATFISH_BUCKET, LARGE_CATFISH_BUCKET }) {
            GameRegistry.registerItem(
                bucket,
                bucket.getUnlocalizedName()
                    .substring("item.".length()));
            ((ItemMobBucket) bucket).registerDispenserBehavior();
        }
        GameRegistry.registerItem(RAW_CATFISH, "raw_catfish");
        GameRegistry.registerItem(COOKED_CATFISH, "cooked_catfish");
        GameRegistry.addSmelting(RAW_CATFISH, new ItemStack(COOKED_CATFISH), .15F);
        GameRegistry.registerItem(DEVILS_HOLE_PUPFISH_SPAWN_EGG, "spawn_egg_devils_hole_pupfish");
        ((ItemMobSpawnEgg) DEVILS_HOLE_PUPFISH_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(DEVILS_HOLE_PUPFISH_BUCKET, "devils_hole_pupfish_bucket");
        ((ItemMobBucket) DEVILS_HOLE_PUPFISH_BUCKET).registerDispenserBehavior();
        GameRegistry.registerItem(GIANT_SQUID_SPAWN_EGG, "spawn_egg_giant_squid");
        ((ItemMobSpawnEgg) GIANT_SQUID_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(LOST_TENTACLE, "lost_tentacle");
        GameRegistry.registerItem(MIMIC_OCTOPUS_SPAWN_EGG, "spawn_egg_mimic_octopus");
        ((ItemMobSpawnEgg) MIMIC_OCTOPUS_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(MIMIC_OCTOPUS_BUCKET, "mimic_octopus_bucket");
        ((ItemMobBucket) MIMIC_OCTOPUS_BUCKET).registerDispenserBehavior();
        GameRegistry.registerItem(TERRAPIN_SPAWN_EGG, "spawn_egg_terrapin");
        ((ItemMobSpawnEgg) TERRAPIN_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(TERRAPIN_BUCKET, "terrapin_bucket");
        ((ItemMobBucket) TERRAPIN_BUCKET).registerDispenserBehavior();
        GameRegistry.registerItem(COSMIC_COD_SPAWN_EGG, "spawn_egg_cosmic_cod");
        ((ItemMobSpawnEgg) COSMIC_COD_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(COSMIC_COD_BUCKET, "cosmic_cod_bucket");
        ((ItemMobBucket) COSMIC_COD_BUCKET).registerDispenserBehavior();
        GameRegistry.registerItem(COSMIC_COD, "cosmic_cod");
        industries.angelic.mobrewind.api.enderiophage.EnderiophageRegistry.registerRecipe(
            new industries.angelic.mobrewind.api.enderiophage.EnderiophageRegistry.Recipe(
                s -> s.getItem() == Items.fish && s.getItemDamage() == 0,
                new ItemStack(COSMIC_COD),
                120));
        GameRegistry.registerItem(FLUTTER_SPAWN_EGG, "spawn_egg_flutter");
        ((ItemMobSpawnEgg) FLUTTER_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(POTTED_FLUTTER, "potted_flutter");
        GameRegistry.registerItem(COSMAW_SPAWN_EGG, "spawn_egg_cosmaw");
        ((ItemMobSpawnEgg) COSMAW_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(SKREECHER_SPAWN_EGG, "spawn_egg_skreecher");
        ((ItemMobSpawnEgg) SKREECHER_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(SKREECHER_SOUL, "skreecher_soul");
        GameRegistry.registerItem(MURMUR_SPAWN_EGG, "spawn_egg_murmur");
        GameRegistry.registerItem(ELASTIC_TENDON, "elastic_tendon");
        ((ItemMobSpawnEgg) MURMUR_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(FARSEER_SPAWN_EGG, "spawn_egg_farseer");
        GameRegistry.registerItem(FARSEER_ARM, "farseer_arm");
        ((ItemMobSpawnEgg) FARSEER_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(LAVIATHAN_SPAWN_EGG, "spawn_egg_laviathan");
        GameRegistry.registerItem(STRADDLE_HELMET, "straddle_helmet");
        GameRegistry.registerItem(ROCKY_SHELL, "rocky_shell");
        GameRegistry.registerItem(RAINBOW_JELLY, "rainbow_jelly");
        GameRegistry.registerItem(VINE_LASSO, "vine_lasso");
        GameRegistry.registerItem(SQUID_GRAPPLE, "squid_grapple");
        GameRegistry.registerItem(TENDON_WHIP, "tendon_whip");
        GameRegistry.registerItem(STINK_RAY, "stink_ray");
        GameRegistry.registerItem(UNSETTLING_KIMONO, "unsettling_kimono");
        GameRegistry.registerItem(MOSQUITO_REPELLENT_STEW, "mosquito_repellent_stew");
        GameRegistry.registerItem(ROCKY_CHESTPLATE, "rocky_chestplate");
        GameRegistry.registerItem(FLYING_FISH_BOOTS, "flying_fish_boots");
        GameRegistry.registerItem(NOVELTY_HAT, "novelty_hat");
        GameRegistry.registerItem(MUSIC_DISC_THIME, "music_disc_thime");
        GameRegistry.registerItem(SOPA_DE_MACACO, "sopa_de_macaco");
        GameRegistry.registerItem(LAVA_BOTTLE, "lava_bottle");
        GameRegistry.registerItem(STRADDLE_SADDLE, "straddle_saddle");
        ((ItemMobSpawnEgg) LAVIATHAN_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(LOBSTER_SPAWN_EGG, "spawn_egg_lobster");
        ((ItemMobSpawnEgg) LOBSTER_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(LOBSTER_BUCKET, "lobster_bucket");
        ((ItemLobsterBucket) LOBSTER_BUCKET).registerDispenserBehavior();
        GameRegistry.registerItem(LOBSTER_TAIL, "lobster_tail");
        GameRegistry.registerItem(COOKED_LOBSTER_TAIL, "cooked_lobster_tail");
        GameRegistry.addSmelting(LOBSTER_TAIL, new ItemStack(COOKED_LOBSTER_TAIL), .15F);
        GameRegistry.registerItem(HAMMERHEAD_SHARK_SPAWN_EGG, "spawn_egg_hammerhead_shark");
        ((ItemMobSpawnEgg) HAMMERHEAD_SHARK_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(SHARK_TOOTH, "shark_tooth");
        GameRegistry.registerItem(SHARK_TOOTH_ARROW, "shark_tooth_arrow");
        SharkToothBowHandler.register();
        GameRegistry.registerItem(ENDERGRADE_SPAWN_EGG, "spawn_egg_endergrade");
        GameRegistry.registerItem(CHORUS_ON_A_STICK, "chorus_on_a_stick");
        ((ItemEndergradeSpawnEgg) ENDERGRADE_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(RATTLESNAKE_SPAWN_EGG, "spawn_egg_rattlesnake");
        ((ItemRattlesnakeSpawnEgg) RATTLESNAKE_SPAWN_EGG).registerDispenserBehavior();
        GameRegistry.registerItem(RATTLESNAKE_RATTLE, "rattlesnake_rattle");
        GameRegistry.registerItem(POISON_BOTTLE, "poison_bottle");
        GameRegistry.registerItem(BEAR_FUR, "bear_fur");
        GameRegistry.registerItem(BEAR_BANNER_PATTERN, "banner_pattern_bear");
        GameRegistry.addShapelessRecipe(new ItemStack(BEAR_BANNER_PATTERN), Items.paper, BEAR_FUR);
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
        GameRegistry.registerItem(BLOOD_SAC, "blood_sac");
        GameRegistry.registerItem(MOSQUITO_PROBOSCIS, "mosquito_proboscis");
        GameRegistry.registerItem(MOSQUITO_LARVA, "mosquito_larva");
        GameRegistry.registerItem(BLOOD_SPRAYER, "blood_sprayer");
        GameRegistry.registerItem(CRIMSON_MOSQUITO_SPAWN_EGG, "spawn_egg_crimson_mosquito");
        ((ItemCrimsonMosquitoSpawnEgg) CRIMSON_MOSQUITO_SPAWN_EGG).registerDispenserBehavior();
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
        GameRegistry.addShapelessRecipe(new ItemStack(MOSQUITO_LARVA), MAGGOT, MOSQUITO_PROBOSCIS);
        GameRegistry.addRecipe(
            new ItemStack(BLOOD_SPRAYER),
            "SS ",
            "BBP",
            "B  ",
            'S',
            BLOOD_SAC,
            'B',
            Items.netherbrick,
            'P',
            MOSQUITO_PROBOSCIS);
    }

    private ModItems() {}
}

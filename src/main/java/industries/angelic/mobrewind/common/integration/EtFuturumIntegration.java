package industries.angelic.mobrewind.common.integration;

import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.blocks.BlockBeeHive;
import ganymedes01.etfuturum.entities.EntityBee;
import ganymedes01.etfuturum.entities.EntityFox;
import ganymedes01.etfuturum.entities.EntityHusk;
import ganymedes01.etfuturum.entities.EntityNewBoat;
import ganymedes01.etfuturum.entities.EntityRabbit;
import ganymedes01.etfuturum.tileentities.TileEntityBeeHive;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.boat.BoatRegistry;
import industries.angelic.mobrewind.api.crocodile.CrocodileHabitatRegistry;
import industries.angelic.mobrewind.api.crocodile.CrocodilePreyRegistry;
import industries.angelic.mobrewind.api.fly.FlyHabitatRegistry;
import industries.angelic.mobrewind.api.gorilla.GorillaBreakableRegistry;
import industries.angelic.mobrewind.api.gorilla.GorillaFoodRegistry;
import industries.angelic.mobrewind.api.grizzly.GrizzlyBearFoodRegistry;
import industries.angelic.mobrewind.api.grizzly.GrizzlyBearHiveRegistry;
import industries.angelic.mobrewind.api.grizzly.GrizzlyBearPreyRegistry;
import industries.angelic.mobrewind.api.guster.GusterRegistry;
import industries.angelic.mobrewind.api.mantisshrimp.MantisShrimpRegistry;
import industries.angelic.mobrewind.api.orca.OrcaBreakableRegistry;
import industries.angelic.mobrewind.api.sunbird.SunbirdScorchTargetRegistry;
import industries.angelic.mobrewind.common.entity.EntityGrizzlyBear;
import industries.angelic.mobrewind.common.entity.EntitySkunk;
import industries.angelic.mobrewind.common.entity.EntitySugarGlider;

final class EtFuturumIntegration {

    /** The ids banners save each pattern under; never change one, or saved banners lose it. */
    private static final java.util.Map<String, String> PATTERN_IDS = com.google.common.collect.ImmutableMap
        .of("new_mexico", "mrnm", "australia_1", "mrau1", "australia_0", "mrau0", "brazil", "mrbr", "bear", "mrbear");

    static void register() {
        GusterRegistry
            .registerSoulBiome(b -> b instanceof ganymedes01.etfuturum.world.nether.biome.BiomeSoulSandValley);
        MantisShrimpRegistry.registerPrey(e -> e instanceof ganymedes01.etfuturum.entities.EntityShulker);
        MantisShrimpRegistry.registerSpawnBase((w, x, y, z) -> {
            net.minecraft.block.Block b = w.getBlock(x, y, z);
            return ganymedes01.etfuturum.configuration.configs.ConfigBlocksItems.enableMud && b == ModBlocks.MUD.get()
                || ganymedes01.etfuturum.configuration.configs.ConfigExperiments.enableMangroveBlocks
                    && b == ModBlocks.MUDDY_MANGROVE_ROOTS.get();
        });
        if (ModItems.NETHERITE_INGOT.isEnabled()) cpw.mods.fml.common.registry.GameRegistry.addRecipe(
            new ItemStack(industries.angelic.mobrewind.common.item.ModItems.DIMENSIONAL_CARVER),
            "MEM",
            " X ",
            " X ",
            'M',
            industries.angelic.mobrewind.common.item.ModItems.VOID_WORM_MANDIBLE,
            'E',
            industries.angelic.mobrewind.common.item.ModItems.VOID_WORM_EYE,
            'X',
            ModItems.NETHERITE_INGOT.get());
        if (ModBlocks.PURPUR_BLOCK.isEnabled()) cpw.mods.fml.common.registry.GameRegistry.addRecipe(
            new ItemStack(industries.angelic.mobrewind.common.block.ModBlocks.VOID_WORM_EFFIGY),
            " B ",
            "PEP",
            "EPE",
            'B',
            industries.angelic.mobrewind.common.block.ModBlocks.VOID_WORM_BEAK,
            'E',
            net.minecraft.init.Items.ender_pearl,
            'P',
            ModBlocks.PURPUR_BLOCK.get());
        if (ModItems.ELYTRA.isEnabled()) cpw.mods.fml.common.registry.GameRegistry.addRecipe(
            new ItemStack(industries.angelic.mobrewind.common.item.ModItems.TARANTULA_HAWK_ELYTRA),
            "WEW",
            'W',
            industries.angelic.mobrewind.common.item.ModItems.TARANTULA_HAWK_WING,
            'E',
            ModItems.ELYTRA.get());
        if (ModBlocks.END_ROD.isEnabled())
            industries.angelic.mobrewind.api.enderiophage.EnderiophageRegistry.registerRod(
                (w, x, y, z) -> w.getBlock(x, y, z) == ModBlocks.END_ROD.get() && w.getBlockMetadata(x, y, z) % 6 < 2);
        industries.angelic.mobrewind.api.enderiophage.EnderiophageRegistry.registerGlider(
            e -> e instanceof ganymedes01.etfuturum.api.elytra.IElytraPlayer
                && ((ganymedes01.etfuturum.api.elytra.IElytraPlayer) e).etfu$isElytraFlying());
        industries.angelic.mobrewind.api.leafcutter.LeafcutterRegistry.registerSoil((w, x, y, z) -> {
            net.minecraft.block.Block b = w.getBlock(x, y, z);
            int m = w.getBlockMetadata(x, y, z);
            return ModBlocks.DEEPSLATE.isEnabled() && b == ModBlocks.DEEPSLATE.get()
                || ModBlocks.MUD.isEnabled() && b == ModBlocks.MUD.get()
                || ModBlocks.STONE.isEnabled() && b == ModBlocks.STONE.get() && (m == 1 || m == 3 || m == 5);
        });
        if (ModBlocks.SHROOMLIGHT.isEnabled()) industries.angelic.mobrewind.api.leafcutter.LeafcutterRegistry
            .registerShroomlight((w, x, y, z) -> w.getBlock(x, y, z) == ModBlocks.SHROOMLIGHT.get());
        ganymedes01.etfuturum.api.CompostingRegistry
            .registerCompostable(industries.angelic.mobrewind.common.item.ModItems.GONGYLIDIA, 90);
        industries.angelic.mobrewind.api.kangaroo.KangarooRegistry.registerSpawnBase((w, x, y, z) -> {
            net.minecraft.block.Block b = w.getBlock(x, y, z);
            int meta = w.getBlockMetadata(x, y, z);
            return ModBlocks.DEEPSLATE.isEnabled() && b == ModBlocks.DEEPSLATE.get()
                || ModBlocks.MUD.isEnabled() && b == ModBlocks.MUD.get()
                || ModBlocks.STONE.isEnabled() && b == ModBlocks.STONE.get() && (meta == 1 || meta == 3 || meta == 5);
        });
        ganymedes01.etfuturum.recipes.SmokerRecipes.smelting()
            .addRecipe(
                new ItemStack(industries.angelic.mobrewind.common.item.ModItems.KANGAROO_MEAT),
                new ItemStack(industries.angelic.mobrewind.common.item.ModItems.COOKED_KANGAROO_MEAT),
                .15F);
        industries.angelic.mobrewind.api.emu.EmuRegistry.registerSpawnBase((w, x, y, z) -> {
            net.minecraft.block.Block b = w.getBlock(x, y, z);
            int meta = w.getBlockMetadata(x, y, z);
            return ModBlocks.DEEPSLATE.isEnabled() && b == ModBlocks.DEEPSLATE.get()
                || ModBlocks.MUD.isEnabled() && b == ModBlocks.MUD.get()
                || ModBlocks.STONE.isEnabled() && b == ModBlocks.STONE.get() && (meta == 1 || meta == 3 || meta == 5);
        });
        ganymedes01.etfuturum.recipes.SmokerRecipes.smelting()
            .addRecipe(
                new ItemStack(industries.angelic.mobrewind.common.item.ModItems.EMU_EGG),
                new ItemStack(industries.angelic.mobrewind.common.item.ModItems.BOILED_EMU_EGG),
                .15F);
        ganymedes01.etfuturum.recipes.SmokerRecipes.smelting()
            .addRecipe(
                new ItemStack(industries.angelic.mobrewind.common.item.ModItems.RAW_CATFISH),
                new ItemStack(industries.angelic.mobrewind.common.item.ModItems.COOKED_CATFISH),
                .15F);
        if (ModBlocks.BANNER.isEnabled()) try {
            for (net.minecraft.item.Item item : new net.minecraft.item.Item[] {
                industries.angelic.mobrewind.common.item.ModItems.HAWK_BANNER_PATTERN,
                industries.angelic.mobrewind.common.item.ModItems.EMU_BANNER_PATTERN,
                industries.angelic.mobrewind.common.item.ModItems.KANGAROO_BANNER_PATTERN,
                industries.angelic.mobrewind.common.item.ModItems.SNAKE_BANNER_PATTERN,
                industries.angelic.mobrewind.common.item.ModItems.BEAR_BANNER_PATTERN }) {
                String key = ((industries.angelic.mobrewind.common.item.ItemBannerPattern) item).key();
                ganymedes01.etfuturum.api.BannerPatternHelper
                    .addPattern("mobrewind_" + key, PATTERN_IDS.get(key), new ItemStack(item));
            }
            // EFR's public extension API updates enum values(), but its recipes/NEI iterate a separate cached array.
            // Refresh that cache through Forge's supported enum field writer, retaining every registered pattern.
            net.minecraftforge.common.util.EnumHelper.setFailsafeFieldValue(
                ganymedes01.etfuturum.tileentities.TileEntityBanner.EnumBannerPattern.class.getField("VALUES"),
                null,
                ganymedes01.etfuturum.tileentities.TileEntityBanner.EnumBannerPattern.values());
        } catch (Exception ex) {
            throw new IllegalStateException("EFR banner provider is missing its declared pattern enum", ex);
        }
        industries.angelic.mobrewind.api.straddler.StraddlerRegistry
            .registerHabitat(b -> b instanceof ganymedes01.etfuturum.world.nether.biome.BiomeBasaltDeltas);
        if (ModBlocks.BASALT.isEnabled()) {
            industries.angelic.mobrewind.api.straddler.StraddlerRegistry
                .registerBase((b, m) -> b == ModBlocks.BASALT.get() && (m & 3) == 0);
            industries.angelic.mobrewind.api.straddler.StraddlerRegistry
                .registerBasaltDrop(() -> new net.minecraft.item.ItemStack(ModBlocks.BASALT.get()));
        }
        if (ModBlocks.BLACKSTONE.isEnabled()) industries.angelic.mobrewind.api.straddler.StraddlerRegistry
            .registerBase((b, m) -> b == ModBlocks.BLACKSTONE.get() && m == 0);
        if (ModBlocks.NETHER_WART.isEnabled())
            industries.angelic.mobrewind.api.warpedmosco.WarpedMoscoRegistry.registerBreakable(
                (b, m) -> b == ModBlocks.NETHER_WART.get()
                    && (m == 0 && ganymedes01.etfuturum.configuration.configs.ConfigBlocksItems.enableNetherwartBlock
                        || m == 1 && ganymedes01.etfuturum.configuration.configs.ConfigExperiments.enableWarpedBlocks));
        if (ModBlocks.NETHER_FUNGUS.isEnabled() && ModBlocks.NYLIUM.isEnabled()) {
            for (int i = 0; i < 2; i++) {
                final int meta = i;
                if (meta == 0 ? !ganymedes01.etfuturum.configuration.configs.ConfigExperiments.enableCrimsonBlocks
                    : !ganymedes01.etfuturum.configuration.configs.ConfigExperiments.enableWarpedBlocks) continue;
                industries.angelic.mobrewind.api.mungus.MungusRegistry.register(
                    new industries.angelic.mobrewind.api.mungus.MungusRegistry.Mushroom(
                        ModBlocks.NETHER_FUNGUS.get(),
                        meta,
                        ModBlocks.NYLIUM.get(),
                        meta,
                        () -> mungusForest(meta == 1),
                        meta == 1,
                        true,
                        s -> s.getItem() == ModBlocks.NETHER_FUNGUS.getItem() && s.getItemDamage() == meta));
            }
        }
        industries.angelic.mobrewind.api.mungus.MungusRegistry.registerSurface(
            (w, x, y, z, nether) -> nether
                ? ModBlocks.NYLIUM.isEnabled() && w.getBlock(x, y, z) == ModBlocks.NYLIUM.get()
                : ModBlocks.COARSE_DIRT.isEnabled() && w.getBlock(x, y, z) == ModBlocks.COARSE_DIRT.get());
        if (ModItems.BEETROOT_SEEDS.isEnabled()) industries.angelic.mobrewind.api.crow.CrowRegistry
            .registerFood(s -> s.getItem() == ModItems.BEETROOT_SEEDS.get());
        if (ModBlocks.BEETROOTS.isEnabled()) industries.angelic.mobrewind.api.crow.CrowRegistry
            .registerCrop(new industries.angelic.mobrewind.api.crow.CrowRegistry.Crop() {

                public boolean matches(World w, int x, int y, int z) {
                    return w.getBlock(x, y, z) == ModBlocks.BEETROOTS.get();
                }

                public int peckMetadata(World w, int x, int y, int z) {
                    // EFR encodes four visual stages in 0..7: 0/1, 2/3, 4/5/6, 7.
                    int meta = w.getBlockMetadata(x, y, z);
                    return meta >= 7 ? 4 : meta >= 4 ? 2 : meta >= 2 ? 0 : -1;
                }
            });
        if (ModBlocks.BONE.isEnabled()) industries.angelic.mobrewind.api.soulvulture.SoulVultureRegistry
            .registerPerch((w, x, y, z) -> w.getBlock(x, y, z) == ModBlocks.BONE.get());
        if (ModBlocks.SOUL_SOIL.isEnabled()) industries.angelic.mobrewind.api.soulvulture.SoulVultureRegistry
            .registerSpawnBase((w, x, y, z) -> w.getBlock(x, y, z) == ModBlocks.SOUL_SOIL.get());
        for (net.minecraft.enchantment.Enchantment e : net.minecraft.enchantment.Enchantment.enchantmentsList)
            if (e instanceof ganymedes01.etfuturum.enchantment.Mending)
                industries.angelic.mobrewind.api.mimicube.MimicubeRegistry.registerMending(e.effectId);
        BoatRegistry.register(EntityNewBoat.class, EntityNewBoat::getControllingPassenger);
        BoatRegistry.registerSeat(
            ganymedes01.etfuturum.entities.EntityNewBoatSeat.class,
            ganymedes01.etfuturum.entities.EntityNewBoatSeat::getBoat);
        industries.angelic.mobrewind.common.entity.CachalotBoatDestruction.registerSeat(
            ganymedes01.etfuturum.entities.EntityNewBoatSeat.class,
            ganymedes01.etfuturum.entities.EntityNewBoatSeat::getBoat);
        industries.angelic.mobrewind.common.entity.CachalotBoatDestruction
            .register(EntityNewBoat.class, EntityNewBoat::getPlankToDrop, EntityNewBoat::removePassengers);
        industries.angelic.mobrewind.common.entity.CachalotBoatDestruction.register(
            ganymedes01.etfuturum.entities.EntityNewBoatWithChest.class,
            EntityNewBoat::getPlankToDrop,
            EntityNewBoat::removePassengers);
        if (ModBlocks.SHROOMLIGHT.isEnabled()) industries.angelic.mobrewind.api.warpedtoad.WarpedToadRegistry
            .registerShroomlight(ModBlocks.SHROOMLIGHT.getItem());
        ganymedes01.etfuturum.api.CompostingRegistry
            .registerCompostable(industries.angelic.mobrewind.common.block.ModBlocks.BANANA_PEEL, 100);
        GrizzlyBearPreyRegistry.register(EntityFox.class);
        CrocodilePreyRegistry.register(EntityFox.class);
        CrocodilePreyRegistry.register(EntityRabbit.class);
        industries.angelic.mobrewind.common.entity.EntityCaiman.registerPrey(EntityRabbit.class::isInstance);
        industries.angelic.mobrewind.common.entity.EntityFroststalker
            .registerPrey(e -> e instanceof EntityRabbit || e instanceof EntityFox);
        if (ModBlocks.FROSTED_ICE.isEnabled()) industries.angelic.mobrewind.common.entity.EntityFroststalker
            .registerFrostedIce(ModBlocks.FROSTED_ICE.get());
        industries.angelic.mobrewind.api.baldeagle.BaldEagleRegistry.registerPrey(EntityRabbit.class::isInstance);
        if (ModBlocks.STONE.isEnabled())
            industries.angelic.mobrewind.api.snowleopard.SnowLeopardRegistry.registerSpawnBase(
                (w, x, y, z) -> w.getBlock(x, y, z) == ModBlocks.STONE.get()
                    && (w.getBlockMetadata(x, y, z) == 1 || w.getBlockMetadata(x, y, z) == 3
                        || w.getBlockMetadata(x, y, z) == 5));
        industries.angelic.mobrewind.api.snowleopard.SnowLeopardRegistry.registerPrey(EntityRabbit.class::isInstance);
        if (ModBlocks.MUD.isEnabled()) {
            CrocodileHabitatRegistry.register(CrocodileHabitatRegistry.block(ModBlocks.MUD.get()));
            FlyHabitatRegistry.register(FlyHabitatRegistry.block(ModBlocks.MUD.get()));
        }
        if (ModBlocks.FROSTED_ICE.isEnabled())
            OrcaBreakableRegistry.registerIce(OrcaBreakableRegistry.block(ModBlocks.FROSTED_ICE.get()));
        SunbirdScorchTargetRegistry.register(SunbirdScorchTargetRegistry.entityClass(EntityHusk.class));

        if (ModBlocks.BAMBOO.isEnabled() && ModItems.BAMBOO.isEnabled()) {
            GorillaBreakableRegistry.registerBreakable(GorillaBreakableRegistry.block(ModBlocks.BAMBOO.get()));
            GorillaFoodRegistry.registerFoodstuff(GorillaFoodRegistry.item(ModItems.BAMBOO.get()));
        }
        if (ModBlocks.BAMBOO.isEnabled())
            industries.angelic.mobrewind.api.tiger.TigerRegistry.registerBamboo(b -> b == ModBlocks.BAMBOO.get());
        industries.angelic.mobrewind.api.tiger.TigerRegistry.registerPrey(EntityRabbit.class::isInstance);

        registerHoney(ModItems.HONEYCOMB.isEnabled() ? ModItems.HONEYCOMB.get() : null);
        registerHoney(ModItems.HONEY_BOTTLE.isEnabled() ? ModItems.HONEY_BOTTLE.get() : null);
        registerHoney(ModBlocks.HONEY_BLOCK.isEnabled() ? ModBlocks.HONEY_BLOCK.getItem() : null);
        registerHoney(ModBlocks.HONEYCOMB_BLOCK.isEnabled() ? ModBlocks.HONEYCOMB_BLOCK.getItem() : null);

        registerFood(ModItems.BEETROOT.isEnabled() ? ModItems.BEETROOT.get() : null);
        industries.angelic.mobrewind.api.elephant.ElephantRegistry.registerBee(e -> e instanceof EntityBee);
        if (ModItems.BEETROOT.isEnabled()) industries.angelic.mobrewind.api.elephant.ElephantRegistry
            .registerFood(s -> s.getItem() == ModItems.BEETROOT.get());
        if (ModItems.BAMBOO.isEnabled()) industries.angelic.mobrewind.api.elephant.ElephantRegistry
            .registerFood(s -> s.getItem() == ModItems.BAMBOO.get());
        if (ModItems.SWEET_BERRIES.isEnabled()) industries.angelic.mobrewind.api.elephant.ElephantRegistry
            .registerFood(s -> s.getItem() == ModItems.SWEET_BERRIES.get());
        if (ModItems.SWEET_BERRIES.isEnabled() && ModBlocks.SWEET_BERRY_BUSH.isEnabled())
            industries.angelic.mobrewind.api.elephant.ElephantRegistry
                .registerFoodBlock(new industries.angelic.mobrewind.api.elephant.ElephantRegistry.BlockFood() {

                    public boolean matches(World world, int x, int y, int z) {
                        return world.getBlock(x, y, z) == ModBlocks.SWEET_BERRY_BUSH.get();
                    }

                    public ItemStack picked(World world, int x, int y, int z) {
                        return new ItemStack(ModItems.SWEET_BERRIES.get());
                    }
                });
        registerFood(ModBlocks.BEE_NEST.isEnabled() ? ModBlocks.BEE_NEST.getItem() : null);

        if (ModItems.HONEYCOMB.isEnabled() && (ModBlocks.BEEHIVE.isEnabled() || ModBlocks.BEE_NEST.isEnabled())) {
            GrizzlyBearHiveRegistry.register(new HiveAdapter());
        }
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new BunfungusTransformation());
        if (ModItems.SWEET_BERRIES.isEnabled()) {
            EntitySkunk.registerFood(s -> s.getItem() == ModItems.SWEET_BERRIES.get());
            EntitySugarGlider.registerTamingFood(s -> s.getItem() == ModItems.SWEET_BERRIES.get());
            EntitySugarGlider.registerForage(10, new ItemStack(ModItems.SWEET_BERRIES.get()));
        }
        if (ModItems.HONEYCOMB.isEnabled()) {
            EntitySugarGlider.registerBreedingFood(s -> s.getItem() == ModItems.HONEYCOMB.get());
            EntitySugarGlider.registerForage(3, new ItemStack(ModItems.HONEYCOMB.get()));
        }
        if (ModItems.BAMBOO.isEnabled()) EntitySugarGlider.registerForage(5, new ItemStack(ModItems.BAMBOO.get()));
        if (ModBlocks.MOSS_CARPET.isEnabled())
            EntitySugarGlider.registerForage(4, new ItemStack(ModBlocks.MOSS_CARPET.get()));
    }

    private static void registerHoney(Item item) {
        if (item == null) return;
        GrizzlyBearFoodRegistry.Matcher matcher = GrizzlyBearFoodRegistry.item(item);
        GrizzlyBearFoodRegistry.registerFood(matcher);
        GrizzlyBearFoodRegistry.registerHoney(matcher);
    }

    private static net.minecraft.world.biome.BiomeGenBase mungusForest(boolean warped) {
        for (net.minecraft.world.biome.BiomeGenBase biome : net.minecraft.world.biome.BiomeGenBase.getBiomeGenArray())
            if (warped ? biome instanceof ganymedes01.etfuturum.world.nether.biome.BiomeWarpedForest
                : biome instanceof ganymedes01.etfuturum.world.nether.biome.BiomeCrimsonForest) return biome;
        return null;
    }

    private static void registerFood(Item item) {
        if (item != null) GrizzlyBearFoodRegistry.registerFood(GrizzlyBearFoodRegistry.item(item));
    }

    private static final class HiveAdapter implements GrizzlyBearHiveRegistry.Adapter {

        @Override
        public GrizzlyBearHiveRegistry.Position findTarget(EntityGrizzlyBear bear, int horizontalRadius,
            int verticalRadius) {
            World world = bear.worldObj;
            TileEntityBeeHive closest = null;
            double closestDistance = Double.MAX_VALUE;
            for (Object object : world.loadedTileEntityList) {
                if (!(object instanceof TileEntityBeeHive)) continue;
                TileEntityBeeHive hive = (TileEntityBeeHive) object;
                double horizontalX = hive.xCoord + 0.5D - bear.posX;
                double horizontalZ = hive.zCoord + 0.5D - bear.posZ;
                double vertical = Math.abs(hive.yCoord + 0.5D - bear.posY);
                if (Math.abs(horizontalX) > horizontalRadius || Math.abs(horizontalZ) > horizontalRadius
                    || vertical > verticalRadius
                    || !isHarvestable(world, hive)) {
                    continue;
                }
                double distance = horizontalX * horizontalX + horizontalZ * horizontalZ + vertical * vertical;
                if (distance < closestDistance) {
                    closest = hive;
                    closestDistance = distance;
                }
            }
            return closest == null ? null
                : new GrizzlyBearHiveRegistry.Position(closest.xCoord, closest.yCoord, closest.zCoord);
        }

        @Override
        public boolean isValid(EntityGrizzlyBear bear, GrizzlyBearHiveRegistry.Position position) {
            TileEntity tile = bear.worldObj.getTileEntity(position.x, position.y, position.z);
            return tile instanceof TileEntityBeeHive && isHarvestable(bear.worldObj, (TileEntityBeeHive) tile);
        }

        @Override
        public boolean raid(EntityGrizzlyBear bear, GrizzlyBearHiveRegistry.Position position) {
            World world = bear.worldObj;
            TileEntity tile = world.getTileEntity(position.x, position.y, position.z);
            if (!(tile instanceof TileEntityBeeHive)) return false;
            TileEntityBeeHive hive = (TileEntityBeeHive) tile;
            if (!isHarvestable(world, hive)) return false;

            int honeyLevel = hive.getHoneyLevel();
            MobRewind.debug(
                "hive_raid_etfuturum bear={} target=({}, {}, {}) honeyLevel={} bees={}",
                bear.getEntityId(),
                position.x,
                position.y,
                position.z,
                honeyLevel,
                hive.getBeeCount());
            hive.angerBees(null, TileEntityBeeHive.State.EMERGENCY);
            for (int count = 0; count < honeyLevel; ++count) {
                EntityItem honeycomb = new EntityItem(
                    world,
                    position.x + world.rand.nextFloat(),
                    position.y + world.rand.nextFloat(),
                    position.z + world.rand.nextFloat(),
                    ModItems.HONEYCOMB.newItemStack());
                honeycomb.delayBeforeCanPickup = 10;
                world.spawnEntityInWorld(honeycomb);
            }

            hive.setHoneyLevel(0);
            hive.markDirty();
            BlockBeeHive.updateHiveState(world, position.x, position.y, position.z, false);
            world.markBlockForUpdate(position.x, position.y, position.z);

            AxisAlignedBB area = AxisAlignedBB
                .getBoundingBox(position.x, position.y, position.z, position.x + 1, position.y + 1, position.z + 1)
                .expand(15, 15, 15);
            @SuppressWarnings("unchecked")
            List<EntityBee> bees = world.getEntitiesWithinAABB(EntityBee.class, area);
            for (EntityBee bee : bees) {
                bee.setBeeAttacker(bear);
                bee.setStayOutOfHiveCountdown(400);
            }
            return true;
        }

        private static boolean isHarvestable(World world, TileEntityBeeHive hive) {
            if (hive.getHoneyLevel() <= 0) return false;
            net.minecraft.block.Block block = world.getBlock(hive.xCoord, hive.yCoord, hive.zCoord);
            return (ModBlocks.BEEHIVE.isEnabled() && block == ModBlocks.BEEHIVE.get())
                || (ModBlocks.BEE_NEST.isEnabled() && block == ModBlocks.BEE_NEST.get());
        }
    }

    private EtFuturumIntegration() {}
}

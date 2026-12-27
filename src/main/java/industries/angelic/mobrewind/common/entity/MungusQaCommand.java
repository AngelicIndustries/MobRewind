package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.mungus.MungusChangeEvent;
import industries.angelic.mobrewind.api.mungus.MungusRegistry;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.entity.ai.MungusGoals;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Real WorldServer fixtures; the live phase leaves native goals and both breeding parents ticking. */
public final class MungusQaCommand extends CommandBase {

    private final List<QaChunkLease> leases = new ArrayList<>();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private int x, z, ticks, passed, failed, mode;
    private boolean active, vetoDrop, vetoHurt, vetoPlace, vetoBreak, reenter, replace;
    private MungusChangeEvent.Kind veto;
    private MungusRegistry.Mushroom qaWarped;
    private EntityMungus protectedMob, grower, food, parentA, parentB;
    private EntityMungus liveWarped;
    private EntityCrimsonMosquito liveMosquito;
    private boolean sawSick;
    private boolean sawGrowth, sawFood, sawBaby;
    private FakePlayer player;
    private String griefing;
    private byte[] originalBiomes;

    public String getCommandName() {
        return "mobrewind_mungusqa";
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_mungusqa <start|status|cleanup>";
    }

    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        MinecraftForge.EVENT_BUS.register(this);
    }

    public void processCommand(ICommandSender sender, String[] args) {
        String action = args.length == 0 ? "status" : args[0];
        if (action.equals("start")) {
            if (active) throw new CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = ((world.getSpawnPoint().posX + 5000) >> 4) * 16 + 8;
            z = ((world.getSpawnPoint().posZ + 5000) >> 4) * 16 + 8;
            active = true;
            ticks = passed = failed = 0;
            mode = MobConfig.mungusBiomeTransformationType;
            griefing = world.getGameRules()
                .getGameRuleStringValue("mobGriefing");
            world.getGameRules()
                .setOrCreateGameRule("mobGriefing", "true");
            MobConfig.mungusBiomeTransformationType = 2;
            try {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    QaChunkLease lease = new QaChunkLease();
                    leases.add(lease);
                    lease.around(world, x + dx * 64, z + dz * 64);
                }
                originalBiomes = world.getChunkFromBlockCoords(x, z)
                    .getBiomeArray()
                    .clone();
                arena();
                immediate();
                cleanup();
                arena();
                setupLive();
                MobRewind.LOG.info("[MungusQA] LIVE_START");
            } catch (Throwable error) {
                fail(error);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[MungusQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private void arena() {
        for (int dx = -31; dx <= 31; dx++) for (int dz = -31; dz <= 31; dz++) for (int y = 179; y <= 213; y++)
            world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.mycelium : Blocks.air, 0, 2);
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        if (e instanceof EntityLiving) ((EntityLiving) e).func_110163_bv();
        world.spawnEntityInWorld(e);
        owned.add(e);
        return e;
    }

    private EntityMungus mob(double dx, double dz, boolean frozen) {
        EntityMungus m = add(new EntityMungus(world), dx, 180, dz);
        m.setCustomNameTag("MungusTraceQA");
        m.setMushroom(MungusRegistry.fromBlock(Blocks.brown_mushroom, 0));
        m.setMushroomCount(3);
        if (frozen) RattlesnakeQaCommand.freeze(m);
        return m;
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[MungusQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void reset(EntityMungus mob) {
        mob.setHealth(mob.getMaxHealth());
        mob.hurtResistantTime = mob.hurtTime = 0;
        mob.setRevengeTarget(null);
        mob.setLastAttacker(null);
        mob.motionX = mob.motionY = mob.motionZ = 0;
    }

    private long items(net.minecraft.item.Item item) {
        long count = 0;
        for (Object o : world.loadedEntityList) if (o instanceof EntityItem && !((EntityItem) o).isDead) {
            EntityItem e = (EntityItem) o;
            if (Math.abs(e.posX - x) < 40 && Math.abs(e.posZ - z) < 40
                && e.getEntityItem()
                    .getItem() == item)
                count += e.getEntityItem().stackSize;
        }
        return count;
    }

    private void target(ChunkCoordinates p) {
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++)
            for (int y = 180; y < 213; y++) world.setBlock(p.posX + dx, y, p.posZ + dz, Blocks.air, 0, 2);
        world.setBlock(p.posX, 180, p.posZ, Blocks.brown_mushroom, 0, 2);
    }

    private void immediate() throws Exception {
        EntityMungus m = mob(.5, .5, true);
        protectedMob = m;
        check(
            "attributes",
            m.getMaxHealth() == 15 && m.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getBaseValue() == .25F
                && m.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue() == 16
                && m.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue() == 2,
            "15/.25/16/2");
        check("adult_collider", m.width == .75F && m.height == 1.45F, ".75/1.45");
        m.setGrowingAge(-24000);
        check("baby_collider", m.width == .375F && Math.abs(m.height - .725F) < 1E-6, "half");
        m.setGrowingAge(0);
        check(
            "spores_only_breed",
            m.isBreedingItem(new ItemStack(ModItems.MUNGAL_SPORES))
                && !m.isBreedingItem(new ItemStack(Blocks.brown_mushroom)),
            "not mushroom");
        EntityMungus newborn = m.createChild(m);
        check(
            "newborn_no_mushrooms",
            newborn.getMushroom() == null && newborn.getMushroomCount() == 0,
            "constructor, not spawn finalization");
        check(
            "mosquito_target_tag",
            industries.angelic.mobrewind.api.mosquito.CrimsonMosquitoTargetRegistry.isTarget(m),
            "passive-land tag member");
        check(
            "exact_habitats",
            MungusRegistry.habitat(BiomeGenBase.mushroomIsland) && !MungusRegistry.habitat(BiomeGenBase.forest),
            "no generic forest");
        check(
            "spawn_support",
            m.getCanSpawnHere() == MungusRegistry.habitat(SpawnTerrain.biome(m)),
            "real habitat gate");
        player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "MungusQa"));
        player.setPosition(m.posX, m.posY, m.posZ);
        player.inventory.currentItem = 0;
        ItemStack brown = new ItemStack(Blocks.brown_mushroom, 8);
        player.inventory.setInventorySlotContents(0, brown);
        m.setMushroomCount(0);
        m.interact(player);
        check("feed_one", m.getMushroomCount() == 1 && brown.stackSize == 7, "one item");
        player.inventory.setInventorySlotContents(0, new ItemStack(Blocks.red_mushroom, 4));
        m.interact(player);
        check("mixed_rejected", m.getMushroomCount() == 1 && player.getHeldItem().stackSize == 4, "same exact type");
        player.inventory.setInventorySlotContents(0, brown);
        veto = MungusChangeEvent.Kind.FEED;
        m.interact(player);
        veto = null;
        check("feed_veto", m.getMushroomCount() == 1 && brown.stackSize == 7, "no cost");
        reenter = true;
        m.interact(player);
        reenter = false;
        check("feed_reentrant", m.getMushroomCount() == 2 && brown.stackSize == 6, "one commit");
        player.capabilities.isCreativeMode = true;
        m.interact(player);
        check("creative_feed", m.getMushroomCount() == 3 && brown.stackSize == 6, "free");
        player.capabilities.isCreativeMode = false;
        for (int i = 0; i < 5; i++) m.interact(player);
        check("cap_five", m.getMushroomCount() == 5 && brown.stackSize == 4, "two remaining feeds");
        ItemStack shears = new ItemStack(Items.shears);
        player.inventory.setInventorySlotContents(0, shears);
        long mushrooms = items(net.minecraft.item.Item.getItemFromBlock(Blocks.brown_mushroom));
        m.interact(player);
        check(
            "shear_one_no_drop",
            m.getMushroomCount() == 4 && shears.getItemDamage() == 1
                && items(net.minecraft.item.Item.getItemFromBlock(Blocks.brown_mushroom)) == mushrooms,
            "native direct");
        veto = MungusChangeEvent.Kind.SHEAR;
        m.interact(player);
        veto = null;
        check("shear_veto", m.getMushroomCount() == 4 && shears.getItemDamage() == 1, "no wear");
        for (int i = 0; i < 4; i++) m.interact(player);
        check(
            "last_shear_clears",
            m.getMushroomCount() == 0 && m.getMushroom() == null && m.getBeamCounter() == -1200,
            "state and cooldown");
        m.setMushroomCount(0);
        player.inventory.setInventorySlotContents(0, new ItemStack(Blocks.red_mushroom));
        m.interact(player);
        check("empty_switch", m.getMushroom().block == Blocks.red_mushroom && m.getMushroomCount() == 1, "new type");
        m.setMushroom(MungusRegistry.fromBlock(Blocks.brown_mushroom, 0));
        m.setMushroomCount(3);
        m.setBeamCounter(0);
        ChunkCoordinates p = new ChunkCoordinates(x + 5, 180, z);
        target(p);
        check("beam_los", MungusGoals.visible(m, p), "target no-collision mushroom");
        world.setBlock(x + 2, 181, z, Blocks.stone, 0, 2);
        world.setBlock(x + 2, 180, z, Blocks.stone, 0, 2);
        check("beam_wall", !MungusGoals.visible(m, p), "solid obstruction");
        world.setBlockToAir(x + 2, 181, z);
        world.setBlockToAir(x + 2, 180, z);
        m.setBeamTarget(p);
        m.setBeamCounter(199);
        m.onLivingUpdate();
        check("beam_200_no_cost", m.getBeamCounter() == 200 && m.getMushroomCount() == 3, "counter200");
        m.onLivingUpdate();
        check(
            "beam_201_completion",
            m.getBeamTarget() == null && m.getBeamCounter() == -1199 && m.getMushroomCount() == 2,
            "counter=" + m.getBeamCounter() + " count=" + m.getMushroomCount());
        check(
            "native_huge_growth",
            world.getBlock(p.posX, p.posY, p.posZ) != Blocks.brown_mushroom,
            "native IGrowable");
        target(p);
        m.setMushroomCount(3);
        m.setBeamCounter(0);
        veto = MungusChangeEvent.Kind.GROW;
        check(
            "grow_veto",
            !MungusWorldActions.grow(m, p) && world.getBlock(p.posX, p.posY, p.posZ) == Blocks.brown_mushroom
                && m.getMushroomCount() == 3,
            "no writes");
        veto = null;
        vetoPlace = true;
        check(
            "grow_place_rollback",
            !MungusWorldActions.grow(m, p) && world.getBlock(p.posX, p.posY, p.posZ) == Blocks.brown_mushroom
                && !world.captureBlockSnapshots
                && world.capturedBlockSnapshots.isEmpty(),
            "all snapshots restored");
        vetoPlace = false;
        vetoBreak = true;
        check(
            "grow_break_rollback",
            !MungusWorldActions.grow(m, p) && world.getBlock(p.posX, p.posY, p.posZ) == Blocks.brown_mushroom,
            "break veto");
        vetoBreak = false;
        target(p);
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -6; dz <= 6; dz++) world.setBlock(p.posX + dx, 182, p.posZ + dz, Blocks.stone, 0, 2);
        m.getRNG()
            .setSeed(1);
        int beforeCount = m.getMushroomCount();
        boolean spread = MungusWorldActions.grow(m, p);
        int small = 0;
        for (int dx = -5; dx <= 4; dx++) for (int dz = -5; dz <= 4; dz++)
            if (world.getBlock(p.posX + dx, 180, p.posZ + dz) == Blocks.brown_mushroom) small++;
        check(
            "blocked_huge_spreads",
            spread && small > 1 && small <= 5 && m.getMushroomCount() == beforeCount - 1,
            "small mushrooms=" + small);
        target(p);
        replace = true;
        check(
            "callback_ownership",
            !MungusWorldActions.grow(m, p) && world.getBlock(p.posX, p.posY, p.posZ) == Blocks.gold_block,
            "listener replacement retained");
        replace = false;
        target(p);
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "false");
        check("griefing_growth", !MungusWorldActions.grow(m, p), "no growth");
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "true");
        m.setBeamTarget(p);
        m.setBeamCounter(50);
        m.attackEntityFrom(DamageSource.generic, 1);
        check("hurt_cooldown", m.getBeamTarget() == null && m.getBeamCounter() == -1200, "accepted damage");
        reset(m);
        m.setBeamTarget(p);
        m.setBeamCounter(50);
        vetoHurt = true;
        m.attackEntityFrom(DamageSource.generic, 1);
        vetoHurt = false;
        check(
            "hurt_veto_preserves",
            m.getBeamTarget() != null && m.getBeamCounter() == 50 && m.getHealth() == 15,
            "no beam cancel");
        reset(m);
        m.setBeamTarget(null);
        long before = items(ModItems.MUNGAL_SPORES);
        m.setEggTime(1);
        m.onLivingUpdate();
        check(
            "spore_drop",
            items(ModItems.MUNGAL_SPORES) == before + 1 && m.getEggTime() >= 24000 && m.getEggTime() < 48000,
            "timer reset");
        m.setEggTime(1);
        vetoDrop = true;
        m.onLivingUpdate();
        vetoDrop = false;
        check(
            "spore_denied_retry",
            items(ModItems.MUNGAL_SPORES) == before + 1 && m.getEggTime() == 20,
            "retry without loss");
        m.setGrowingAge(-24000);
        m.setEggTime(1);
        m.onLivingUpdate();
        check("baby_no_spore_timer", m.getEggTime() == 1, "adult only");
        m.setGrowingAge(0);
        m.disableExplosion();
        for (int i = 0; i < 200; i++) m.onLivingUpdate();
        check("suppression_expires", m.getExplosionSuppression() == 0, "fixed source stuck boolean");
        m.disableExplosion();
        m.setAltOrder(true);
        m.setBeamCounter(-321);
        m.setEggTime(12345);
        m.setReverting(true);
        NBTTagCompound tag = new NBTTagCompound();
        m.writeEntityToNBT(tag);
        EntityMungus restored = mob(15, 15, true);
        restored.readEntityFromNBT(tag);
        check(
            "nbt_roundtrip",
            restored.getExplosionSuppression() == 200 && restored.isAltOrder()
                && restored.isReverting()
                && restored.getBeamCounter() == -321
                && restored.getEggTime() == 12345
                && restored.getMushroomCount() == m.getMushroomCount(),
            "durable timers");
        restored.setDead();
        m.setReverting(false);
        tag.setInteger("MushroomCount", 999);
        tag.setInteger("BeamCounter", 9999);
        tag.setInteger("EggTime", -1);
        tag.setFloat("Swell", Float.NaN);
        restored.readEntityFromNBT(tag);
        check(
            "nbt_clamps",
            restored.getMushroomCount() == 5 && restored.getBeamCounter() == 201
                && restored.getEggTime() == 1
                && restored.swellProgress == 0,
            "finite bounded");
        m.setPosition(x + .5, 180, z + .5);
        m.setMushroomCount(5);
        m.setBeamTarget(null);
        byte[] original = world.getChunkFromBlockCoords(x, z)
            .getBiomeArray()
            .clone();
        veto = MungusChangeEvent.Kind.BURST;
        check(
            "burst_veto",
            !MungusWorldActions.burst(m, false) && Arrays.equals(
                original,
                world.getChunkFromBlockCoords(x, z)
                    .getBiomeArray()),
            "biome untouched");
        veto = null;
        world.setBlock(x, 179, z, Blocks.dirt, 0, 2);
        m.setPosition(x + .5, 179, z + .5);
        vetoPlace = true;
        check(
            "burst_block_protection",
            !MungusWorldActions.burst(m, false) && world.getBlock(x, 179, z) == Blocks.dirt
                && Arrays.equals(
                    original,
                    world.getChunkFromBlockCoords(x, z)
                        .getBiomeArray()),
            "block and biome rollback together");
        vetoPlace = false;
        MobConfig.mungusBiomeTransformationType = 1;
        check(
            "blocks_only",
            MungusWorldActions.burst(m, false) && world.getBlock(x, 179, z) == Blocks.mycelium
                && Arrays.equals(
                    original,
                    world.getChunkFromBlockCoords(x, z)
                        .getBiomeArray()),
            "surface no biome");
        m.setPosition(x + .5, 180, z + .5);
        player.inventory.setInventorySlotContents(0, new ItemStack(Items.poisonous_potato, 2));
        m.interact(player);
        check("disabled_potato_noop", !m.isReverting() && player.getHeldItem().stackSize == 2, "source bug avoided");
        MobConfig.mungusBiomeTransformationType = 2;
        check(
            "biome_burst",
            MungusWorldActions.burst(m, false) && allBiome(BiomeGenBase.mushroomIsland.biomeID),
            "256 native columns");
        m.interact(player);
        for (int i = 0; i < 19; i++) m.onLivingUpdate();
        check(
            "revert_tick19",
            m.isReverting() && m.swellProgress == 9.5F && player.getHeldItem().stackSize == 1,
            "19 ticks");
        m.onLivingUpdate();
        BiomeGenBase[] natural = world.getWorldChunkManager()
            .loadBlockGeneratorData(null, (x >> 4) << 4, (z >> 4) << 4, 16, 16);
        byte[] actual = world.getChunkFromBlockCoords(x, z)
            .getBiomeArray();
        boolean same = true;
        for (int i = 0; i < 256; i++) same &= (actual[i] & 255) == natural[i].biomeID;
        check("revert_tick20", !m.isReverting() && m.swellProgress == 0 && same, "generator restored");
        long potatoes = items(Items.poisonous_potato);
        player.inventory.setInventorySlotContents(0, new ItemStack(Items.poisonous_potato, 2));
        m.interact(player);
        veto = MungusChangeEvent.Kind.REVERT;
        for (int i = 0; i < 20; i++) m.onLivingUpdate();
        veto = null;
        check(
            "revert_denied_refund",
            !m.isReverting() && player.getHeldItem().stackSize == 1 && items(Items.poisonous_potato) == potatoes + 1,
            "escrow returned on canceled completion");
        MobConfig.mungusBiomeTransformationType = 0;
        check("mode_disabled", !MungusWorldActions.burst(m, false), "no changes");
        MobConfig.mungusBiomeTransformationType = 2;
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) {
            ItemStack fungus = new ItemStack(ganymedes01.etfuturum.ModBlocks.NETHER_FUNGUS.get(), 1, 1);
            MungusRegistry.Mushroom warped = MungusRegistry.fromItem(fungus);
            boolean enabled = ganymedes01.etfuturum.ModBlocks.NETHER_FUNGUS.isEnabled()
                && ganymedes01.etfuturum.ModBlocks.NYLIUM.isEnabled()
                && ganymedes01.etfuturum.configuration.configs.ConfigExperiments.enableWarpedBlocks;
            check(
                "efr_fungus_gate",
                enabled ? warped != null && warped.warped && warped.metadata == 1 : warped == null,
                "enabled=" + enabled);
            if (warped == null) {
                qaWarped = new MungusRegistry.Mushroom(
                    Blocks.red_mushroom,
                    7,
                    Blocks.netherrack,
                    0,
                    () -> null,
                    true,
                    true,
                    s -> active && s.getItem() == Items.nether_wart);
                MungusRegistry.register(qaWarped);
                warped = qaWarped;
            }
            if (warped != null) {
                EntityMungus warpedMob = mob(-10, -10, true);
                warpedMob.setMushroom(warped);
                warpedMob.setMushroomCount(5);
                if (warped.biome() == null) check(
                    "no_fake_nether_biome",
                    !MungusWorldActions.burst(warpedMob, false),
                    "provider absent; synthetic bite fixture explicitly separate");
                EntityCrimsonMosquito mosquito = add(new EntityCrimsonMosquito(world), -10, 180, -10);
                RattlesnakeQaCommand.freeze(mosquito);
                mosquito.mountEntity(warpedMob);
                java.lang.reflect.Method drink = EntityCrimsonMosquito.class.getDeclaredMethod("updateDrinking");
                drink.setAccessible(true);
                for (int i = 0; i < 20; i++) drink.invoke(mosquito);
                check(
                    "warped_mosquito_bite",
                    warpedMob.getHealth() == 8 && warpedMob.getExplosionSuppression() == 200
                        && mosquito.isSick()
                        && mosquito.getBloodLevel() == 1,
                    "7 damage and sickness");
                protectedMob = warpedMob;
                vetoHurt = true;
                warpedMob.hurtResistantTime = 0;
                for (int i = 0; i < 20; i++) drink.invoke(mosquito);
                vetoHurt = false;
                check(
                    "mosquito_canceled_no_blood",
                    warpedMob.getHealth() == 8 && mosquito.getBloodLevel() == 1,
                    "accepted health gate");
                mosquito.setDead();
            }
        }
        protectedMob = m;
        EntityMungus dead = mob(1, 1, true);
        dead.setPosition(x + 1, 179, z + 1);
        dead.setMushroomCount(5);
        MobConfig.mungusBiomeTransformationType = 1;
        world.setBlock(x + 1, 179, z + 1, Blocks.dirt, 0, 2);
        dead.setHealth(0);
        for (int i = 0; i < 18; i++) dead.onDeathUpdate();
        check("death_pre19", world.getBlock(x + 1, 179, z + 1) == Blocks.dirt, "no early burst");
        dead.onDeathUpdate();
        check("death_tick19", world.getBlock(x + 1, 179, z + 1) == Blocks.mycelium, "native death burst");
        MobConfig.mungusBiomeTransformationType = 2;
    }

    private boolean allBiome(int id) {
        for (byte b : world.getChunkFromBlockCoords(x, z)
            .getBiomeArray()) if ((b & 255) != id) return false;
        return true;
    }

    private void setupLive() {
        sawGrowth = sawFood = sawBaby = false;
        sawSick = false;
        grower = mob(-16, -16, false);
        world.setBlock(x - 11, 180, z - 16, Blocks.brown_mushroom, 0, 2);
        food = mob(15, -16, false);
        food.setMushroomCount(0);
        add(new EntityItem(world, 0, 0, 0, new ItemStack(Blocks.brown_mushroom)), 20, 180, -16);
        parentA = mob(-10, 16, false);
        parentB = mob(-8, 16, false);
        parentA.func_146082_f(null);
        parentB.func_146082_f(null);
        add(new EntityItem(world, 0, 0, 0, new ItemStack(Blocks.brown_mushroom, 8)), -9, 180, 16);
        if (qaWarped != null) {
            liveWarped = mob(22, 22, true);
            liveWarped.setMushroom(qaWarped);
            liveWarped.setMushroomCount(5);
            liveMosquito = add(new EntityCrimsonMosquito(world), 24, 180, 22);
            liveMosquito.getRNG()
                .setSeed(8123);
            liveMosquito.setCustomNameTag("MosquitoTraceMungusQA");
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!active || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            sawGrowth |= world.getBlock(x - 11, 180, z - 16) != Blocks.brown_mushroom;
            sawFood |= food.getMushroomCount() > 0;
            if (liveMosquito != null) sawSick |= liveMosquito.isSick();
            for (Object o : world.loadedEntityList) if (o instanceof EntityMungus && ((EntityMungus) o).isChild()
                && Math.abs(((EntityMungus) o).posX - x) < 32
                && Math.abs(((EntityMungus) o).posZ - z) < 32) sawBaby = true;
            if (ticks % 100 == 0) MobRewind.LOG.info(
                "[MungusQA] TRACE tick={} beam={} counter={} count={} growth={} food={} baby={}",
                ticks,
                grower.getBeamTarget(),
                grower.getBeamCounter(),
                grower.getMushroomCount(),
                sawGrowth,
                sawFood,
                sawBaby);
            if (ticks >= 850) {
                check("live_growth", sawGrowth && grower.getMushroomCount() == 2, "actual native beam");
                check("live_dropped_food", sawFood, "actual path and pickup");
                check("live_breeding_priority", sawBaby, "baby despite competing dropped mushrooms");
                if (liveMosquito != null) check(
                    "live_warped_target_bite",
                    sawSick,
                    "native target, approach, mount and bite using synthetic exact warped provider");
                finish();
            }
        } catch (Throwable error) {
            fail(error);
        }
    }

    @SubscribeEvent
    public void change(MungusChangeEvent e) {
        if (!active || e.entityLiving != protectedMob) return;
        if (veto == e.kind) e.setCanceled(true);
        if (reenter && e.kind == MungusChangeEvent.Kind.FEED) protectedMob.interact(player);
    }

    @SubscribeEvent
    public void drop(EntityJoinWorldEvent e) {
        if (active && vetoDrop
            && e.entity instanceof EntityItem
            && ((EntityItem) e.entity).getEntityItem()
                .getItem() == ModItems.MUNGAL_SPORES)
            e.setCanceled(true);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && vetoHurt && e.entityLiving == protectedMob) e.setCanceled(true);
    }

    @SubscribeEvent
    public void place(BlockEvent.PlaceEvent e) {
        if (!active || e.player == null
            || !e.player.getCommandSenderName()
                .equals("[MobRewindMungus]"))
            return;
        if (vetoPlace) e.setCanceled(true);
        if (replace) {
            world.setBlock(x + 5, 180, z, Blocks.gold_block, 0, 3);
        }
    }

    @SubscribeEvent
    public void breaking(BlockEvent.BreakEvent e) {
        if (active && vetoBreak
            && e.getPlayer()
                .getCommandSenderName()
                .equals("[MobRewindMungus]"))
            e.setCanceled(true);
    }

    @SubscribeEvent
    public void converted(industries.angelic.mobrewind.api.warpedmosco.WarpedMoscoEvent event) {
        if (event.kind == industries.angelic.mobrewind.api.warpedmosco.WarpedMoscoEvent.Kind.CONVERT
            && owned.contains(event.target)) owned.add(event.mosco);
    }

    private void cleanup() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        if (world != null) for (Object o : new ArrayList<>(world.loadedEntityList)) {
            Entity e = (Entity) o;
            if (Math.abs(e.posX - x) < 40 && Math.abs(e.posZ - z) < 40
                && (e instanceof EntityMungus || e instanceof EntityItem
                    || e instanceof net.minecraft.entity.item.EntityXPOrb))
                e.setDead();
        }
    }

    private void fail(Throwable error) {
        failed++;
        MobRewind.LOG.error("[MungusQA] EXCEPTION", error);
        finish();
    }

    private void finish() {
        if (!active) return;
        cleanup();
        if (originalBiomes != null) {
            world.getChunkFromBlockCoords(x, z)
                .setBiomeArray(originalBiomes);
            world.getChunkFromBlockCoords(x, z)
                .setChunkModified();
        }
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", griefing);
        MobConfig.mungusBiomeTransformationType = mode;
        active = false;
        veto = null;
        vetoDrop = vetoHurt = vetoPlace = vetoBreak = reenter = replace = false;
        for (QaChunkLease lease : leases) lease.close();
        leases.clear();
        if (qaWarped != null) {
            MungusRegistry.unregister(qaWarped);
            qaWarped = null;
        }
        liveMosquito = null;
        liveWarped = null;
        MobRewind.LOG.info("[MungusQA] SUMMARY passed={} failed={}", passed, failed);
    }
}

package industries.angelic.mobrewind.common.entity;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.guster.GusterMotionEvent;
import industries.angelic.mobrewind.api.guster.GusterRegistry;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Isolated native server probes. No players, world weather or unrelated entities are changed. */
public final class GusterQaCommand extends CommandBase {

    private WorldServer world;
    private int x, z, ticks, passed, failed;
    private boolean active, debug, vetoMotion, vetoHurt, vetoShot, reenter, replaceAmmo;
    private final List<QaChunkLease> leases = new ArrayList<>();
    private final List<Entity> owned = new ArrayList<>();
    private final Set<Integer> gusts = new HashSet<>();
    private final List<Integer> pulses = new ArrayList<>();
    private FakePlayer player;
    private EntityCow protectedCow;
    private EntityLiving protectedHurt;
    private EntityGuster hunter, lifter, wet;
    private EntityVillager prey;
    private EntityItem pickup;
    private boolean sawTarget, sawHit, sawLift, released, sawItem;
    private int pulseX, pulseZ;
    private EntityGust lastGust;
    private int gustEmissions;

    @Override
    public String getCommandName() {
        return "mobrewind_gusterqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_gusterqa <start|status|cleanup>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Override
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
            sawTarget = sawHit = sawLift = released = sawItem = false;
            gusts.clear();
            pulses.clear();
            debug = MobConfig.debugGuster;
            MobConfig.debugGuster = true;
            try {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    QaChunkLease lease = new QaChunkLease();
                    leases.add(lease);
                    lease.around(world, x + dx * 64, z + dz * 64);
                }
                arena();
                immediate();
                cleanup();
                arena();
                setupLive();
                MobRewind.LOG.info("[GusterQA] LIVE_START");
            } catch (Throwable t) {
                fail(t);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[GusterQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private void arena() {
        for (int dx = -31; dx <= 31; dx++) for (int dz = -31; dz <= 31; dz++) for (int y = 179; y <= 197; y++)
            world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.stone : y == 197 ? Blocks.glass : Blocks.air, 0, 2);
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        if (e instanceof EntityLiving) ((EntityLiving) e).func_110163_bv();
        world.spawnEntityInWorld(e);
        owned.add(e);
        return e;
    }

    private EntityGuster mob(double dx, double dz, boolean freeze) {
        EntityGuster m = add(new EntityGuster(world), dx, 180, dz);
        if (freeze) RattlesnakeQaCommand.freeze(m);
        return m;
    }

    private EntityCow cow(double dx, double dz) {
        EntityCow c = add(new EntityCow(world), dx, 180, dz);
        RattlesnakeQaCommand.freeze(c);
        return c;
    }

    private void check(String key, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[GusterQA] {} {} {}", ok ? "PASS" : "FAIL", key, detail);
    }

    private void field(EntityGuster m, String key, int value) throws Exception {
        Field f = EntityGuster.class.getDeclaredField(key);
        f.setAccessible(true);
        f.setInt(m, value);
    }

    private void immediate() throws Exception {
        player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "GusterQa"));
        world.playerEntities.add(player);
        player.setPosition(x, 180, z);
        EntityGuster m = mob(0, 0, true);
        check(
            "stats",
            m.getMaxHealth() == 16 && m.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getBaseValue() == .2
                && m.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue() == 32
                && m.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue() == 1,
            "16/.2/32/1");
        check("dimensions_eye", m.width == 1.42F && m.height == 2.35F && m.getEyeHeight() == 1, "source");
        check(
            "fire_fall",
            !m.attackEntityFrom(DamageSource.inFire, 100) && !m.attackEntityFrom(DamageSource.fall, 100)
                && m.getHealth() == 16,
            "immune");
        m.setCustomNameTag("§aBig TWEESTER Friend");
        check("silly_name", m.isGooglyEyes(), "format/case");
        m.setVariant(2);
        NBTTagCompound saved = new NBTTagCompound();
        m.writeEntityToNBT(saved);
        EntityGuster loaded = mob(10, 10, true);
        loaded.readEntityFromNBT(saved);
        check("variant_save", loaded.getVariant() == 2, "soul");
        loaded.setVariant(100);
        check("variant_clamped", loaded.getVariant() == 2, "bad NBT safe");
        loaded.setNoAI(true);
        loaded.writeEntityToNBT(saved);
        m.readEntityFromNBT(saved);
        check("noai_save", m.isNoAI(), "legacy command support");
        m.setNoAI(false);
        field(m, "liftingTime", 0);
        m.attackEntityFrom(DamageSource.causeThrownDamage(new EntitySandShot(world), player), 8);
        check("projectile_resistance", m.getHealth() == 13, "(8+1)/3");
        check(
            "sand_ammo",
            GusterRegistry.isSand(new ItemStack(Blocks.sand)) && GusterRegistry.isSand(new ItemStack(Blocks.sand, 1, 1))
                && !GusterRegistry.isSand(new ItemStack(Blocks.soul_sand))
                && !GusterRegistry.isSand(new ItemStack(Blocks.sand, 0, 0)),
            "normal/red not soul/empty");
        check(
            "red_variant",
            GusterRegistry.variant(net.minecraft.world.biome.BiomeGenBase.mesa) == 1,
            "exact badlands");
        protectedCow = cow(1, 0);
        EntitySandShot shot = new EntitySandShot(world, player, true);
        shot.setVariant(1);
        shot.onImpact(new MovingObjectPosition(protectedCow));
        check(
            "shot_hit_blind",
            protectedCow.getHealth() == 7.5F && protectedCow.isPotionActive(Potion.blindness)
                && protectedCow.getActivePotionEffect(Potion.blindness)
                    .getDuration() == 100
                && shot.isDead,
            "damage2.5 blind100 consume");
        protectedCow.removePotionEffect(Potion.blindness.id);
        protectedCow.hurtResistantTime = 0;
        vetoHurt = true;
        double mx = protectedCow.motionX, my = protectedCow.motionY, mz = protectedCow.motionZ;
        new EntitySandShot(world, player, true).onImpact(new MovingObjectPosition(protectedCow));
        vetoHurt = false;
        check(
            "protected_hit",
            protectedCow.getHealth() == 7.5F && !protectedCow.isPotionActive(Potion.blindness)
                && protectedCow.motionX == mx
                && protectedCow.motionY == my
                && protectedCow.motionZ == mz,
            "no blind/knockback on denied hurt");
        EntitySandShot ballistic = new EntitySandShot(world);
        ballistic.setPosition(x, 190, z);
        ballistic.motionX = 1;
        ballistic.onUpdate();
        check(
            "shot_ballistics",
            Math.abs(ballistic.posX - x - 1) < 1E-6 && Math.abs(ballistic.motionX - .99F) < 1E-6
                && Math.abs(ballistic.motionY + .06F) < 1E-6,
            "source drag/gravity");
        ballistic.setVariant(2);
        ballistic.setShooter(player);
        ballistic.writeEntityToNBT(saved);
        EntitySandShot restored = new EntitySandShot(world);
        restored.readEntityFromNBT(saved);
        check(
            "shot_variant_saved",
            restored.getVariant() == 2 && saved.hasKey("Owner") && saved.getInteger("Age") == 1,
            "source save omissions fixed");
        saved.setInteger("Age", 200);
        restored.readEntityFromNBT(saved);
        restored.setPosition(x, 190, z);
        restored.onUpdate();
        check("shot_lifetime", restored.isDead, "200tick bound");
        m.hurtResistantTime = 0;
        protectedHurt = m;
        vetoHurt = true;
        Entity oldRevenge = m.getAITarget();
        double gx = m.motionX, gy = m.motionY, gz = m.motionZ;
        boolean hurt = m.attackEntityFrom(DamageSource.causeMobDamage(player), 4);
        vetoHurt = false;
        protectedHurt = null;
        check(
            "protected_guster_retaliation",
            !hurt && m.getHealth() == 13
                && m.getAITarget() == oldRevenge
                && m.motionX == gx
                && m.motionY == gy
                && m.motionZ == gz,
            "no rejected-hit revenge or knockback");
        orbitChecks(m);
        pocketChecks();
        gustChecks();
        craftingAndSpawning();
    }

    private void craftingAndSpawning() {
        net.minecraft.inventory.InventoryCrafting grid = new net.minecraft.inventory.InventoryCrafting(
            new net.minecraft.inventory.Container() {

                @Override
                public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer p) {
                    return true;
                }
            },
            3,
            3);
        for (int i = 0; i < 9; i++) grid.setInventorySlotContents(
            i,
            new ItemStack(
                i < 3 ? net.minecraft.item.Item.getItemFromBlock(Blocks.sand) : Items.leather,
                1,
                i < 3 ? i % 2 : 0));
        grid.setInventorySlotContents(4, new ItemStack(ModItems.GUSTER_EYE));
        ItemStack out = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(grid, world);
        check(
            "pocket_recipe",
            out != null && out.getItem() == ModItems.POCKET_SAND,
            "mixed normal/red sand, leather and eye");
        for (int i = 0; i < 9; i++) grid.setInventorySlotContents(i, new ItemStack(Blocks.sandstone, 1, 2));
        grid.setInventorySlotContents(4, new ItemStack(ModItems.GUSTER_EYE));
        grid.setInventorySlotContents(7, new ItemStack(Items.redstone));
        out = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(grid, world);
        check(
            "gustmaker_recipe",
            out != null && out.getItem() == net.minecraft.item.Item.getItemFromBlock(ModBlocks.GUSTMAKER),
            "cut sandstone metadata2");
        grid.setInventorySlotContents(0, new ItemStack(Blocks.sandstone));
        out = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(grid, world);
        check(
            "gustmaker_recipe_metadata",
            out == null || out.getItem() != net.minecraft.item.Item.getItemFromBlock(ModBlocks.GUSTMAKER),
            "ordinary sandstone rejected");
        int bx = x + 25, bz = z - 25;
        player.setPosition(bx + .5, 180, bz + .5);
        player.rotationYaw = 90;
        world.setBlock(bx, 184, bz, Blocks.redstone_block);
        lastGust = null;
        int before = gustEmissions;
        ItemStack item = new ItemStack(ModBlocks.GUSTMAKER);
        ((net.minecraft.item.ItemBlock) item.getItem())
            .placeBlockAt(item, player, world, bx, 185, bz, 1, .5F, .5F, .5F, 0);
        int facing = net.minecraft.block.BlockPistonBase.determineOrientation(world, bx, 185, bz, player);
        net.minecraftforge.common.util.ForgeDirection d = net.minecraftforge.common.util.ForgeDirection
            .getOrientation(facing);
        check(
            "powered_placement_first_direction",
            lastGust != null && lastGust.getGustDir(0) == d.offsetX * .1F
                && lastGust.getGustDir(1) == d.offsetY * .1F
                && lastGust.getGustDir(2) == d.offsetZ * .1F,
            "orientation resolved before onBlockAdded");
        check(
            "powered_placement_once",
            gustEmissions == before + 1 && (world.getBlockMetadata(bx, 185, bz) & 8) != 0,
            "placement callback preserves triggered state");
        if (lastGust != null) lastGust.setDead();
        world.setBlock(bx, 184, bz, Blocks.air);
        world.setBlock(bx, 185, bz, Blocks.air);
        player.setPosition(x, 180, z);
        boolean weather = MobConfig.gusterSpawnWeatherLimit;
        int rolls = MobConfig.gusterSpawnRolls;
        try {
            MobConfig.gusterSpawnRolls = 0;
            MobConfig.gusterSpawnWeatherLimit = false;
            world.setBlock(bx, 178, bz, Blocks.stone);
            world.setBlock(bx, 179, bz, Blocks.sand, 1, 2);
            EntityGuster candidate = new EntityGuster(world);
            candidate.setPosition(bx + .5, 180, bz + .5);
            check("spawn_sand_daylight", candidate.getCanSpawnHere(), "sand support; no vanilla monster light veto");
            MobConfig.gusterSpawnWeatherLimit = true;
            check(
                "spawn_weather_gate",
                candidate.getCanSpawnHere() == (world.isRaining() || world.isThundering()
                    || GusterRegistry.variant(SpawnTerrain.biome(candidate)) == 2),
                "global storm flag or exact soul variant");
            world.setBlock(bx, 179, bz, Blocks.stone);
            MobConfig.gusterSpawnWeatherLimit = false;
            check("spawn_rejects_stone", !candidate.getCanSpawnHere(), "not generic ground");
        } finally {
            MobConfig.gusterSpawnWeatherLimit = weather;
            MobConfig.gusterSpawnRolls = rolls;
            world.setBlock(bx, 179, bz, Blocks.stone);
        }
    }

    private void orbitChecks(EntityGuster m) throws Exception {
        m.hurtResistantTime = 0;
        m.setHealth(16);
        m.setPosition(x, 180, z);
        protectedCow.setPosition(x + 1, 180, z);
        field(m, "liftingTime", 0);
        check("lift_contact", m.beginLift(protectedCow), "nearby living");
        field(m, "maxLiftTime", 40);
        m.onLivingUpdate();
        check("lift_velocity", Math.abs(protectedCow.motionY - .1) < 1E-6, "up .1");
        for (int i = 1; i < 40; i++) m.onLivingUpdate();
        check("lift40_held", m.hasLiftedEntity(), "strict greater-than");
        m.onLivingUpdate();
        check("lift41_release", !m.hasLiftedEntity(), "41 applied ticks");
        check("lift_cooldown", !m.beginLift(protectedCow), "no immediate reacquire");
        for (int i = 0; i < 20; i++) m.onLivingUpdate();
        check("lift_cooldown20", m.beginLift(protectedCow), "ready");
        protectedCow.setPosition(x + 30, 180, z);
        m.onLivingUpdate();
        check("lift_escape_release", !m.hasLiftedEntity(), "not dragged back from distance");
        field(m, "liftingTime", 0);
        protectedCow.setPosition(x + 1, 180, z);
        m.beginLift(protectedCow);
        vetoMotion = true;
        protectedCow.motionX = .01;
        protectedCow.motionY = .02;
        protectedCow.motionZ = .03;
        m.onLivingUpdate();
        vetoMotion = false;
        check(
            "lift_protection",
            !m.hasLiftedEntity() && protectedCow.motionX == .01
                && protectedCow.motionY == .02
                && protectedCow.motionZ == .03,
            "motion veto releases");
        player.capabilities.disableDamage = true;
        field(m, "liftingTime", 0);
        check("creative_not_lifted", !m.beginLift(player), "creative immunity");
        player.capabilities.disableDamage = false;
        check("self_not_lifted", !m.beginLift(m), "no Guster recursion");
        protectedCow.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
            .setBaseValue(1);
        m.beginLift(protectedCow);
        m.onLivingUpdate();
        check(
            "full_resistance",
            protectedCow.motionX == 0 && protectedCow.motionY == 0 && protectedCow.motionZ == 0,
            "all axes");
        m.releaseLift();
        protectedCow.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
            .setBaseValue(0);
        check("nonfinite_motion", !GusterMotion.apply(m, protectedCow, Double.NaN, 0, 0, 3, false), "no NaN");
        GusterMotion.apply(m, protectedCow, 100, 100, 100, 3, false);
        check(
            "bounded_motion",
            Math.sqrt(
                protectedCow.motionX * protectedCow.motionX + protectedCow.motionY * protectedCow.motionY
                    + protectedCow.motionZ * protectedCow.motionZ)
                <= 1.500001,
            "force bounded");
    }

    private void held(ItemStack stack) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, stack);
        player.ticksExisted += 3;
    }

    private void pocketChecks() {
        ItemStack tool = new ItemStack(ModItems.POCKET_SAND);
        held(tool);
        player.inventory.setInventorySlotContents(1, new ItemStack(Blocks.sand, 4, 1));
        check("pocket_durability", tool.getMaxDamage() == 220 && tool.getMaxStackSize() == 1, "220/single");
        ModItems.POCKET_SAND.onItemRightClick(tool, world, player);
        check(
            "survival_cost",
            tool.getItemDamage() == 1 && player.inventory.getStackInSlot(1).stackSize == 3,
            "one ammo/durability");
        ModItems.POCKET_SAND.onItemRightClick(tool, world, player);
        check("cooldown_same_tick", tool.getItemDamage() == 1, "no extra shot");
        player.ticksExisted++;
        ModItems.POCKET_SAND.onItemRightClick(tool, world, player);
        check("cooldown1", tool.getItemDamage() == 1, "wait");
        player.ticksExisted++;
        ModItems.POCKET_SAND.onItemRightClick(tool, world, player);
        check("cooldown2", tool.getItemDamage() == 2, "ready");
        player.inventory.setInventorySlotContents(1, null);
        held(tool);
        ModItems.POCKET_SAND.onItemRightClick(tool, world, player);
        check("no_ammo", tool.getItemDamage() == 2, "no cost");
        player.capabilities.isCreativeMode = true;
        held(tool);
        ModItems.POCKET_SAND.onItemRightClick(tool, world, player);
        check(
            "creative_free",
            tool.getItemDamage() == 2 && player.inventory.getStackInSlot(1) == null,
            "no ammo/durability");
        player.capabilities.isCreativeMode = false;
        player.inventory.setInventorySlotContents(1, new ItemStack(Blocks.sand, 8));
        held(tool);
        vetoShot = true;
        ModItems.POCKET_SAND.onItemRightClick(tool, world, player);
        vetoShot = false;
        check(
            "spawn_veto_free",
            tool.getItemDamage() == 2 && player.inventory.getStackInSlot(1).stackSize == 8,
            "denied spawn");
        held(tool);
        reenter = true;
        ModItems.POCKET_SAND.onItemRightClick(tool, world, player);
        reenter = false;
        check(
            "reentrant_single_shot",
            tool.getItemDamage() == 3 && player.inventory.getStackInSlot(1).stackSize == 7,
            "callback cannot duplicate");
        held(tool);
        replaceAmmo = true;
        ModItems.POCKET_SAND.onItemRightClick(tool, world, player);
        replaceAmmo = false;
        check(
            "changed_inventory_aborts",
            tool.getItemDamage() == 3 && player.inventory.getStackInSlot(1)
                .getItem() == Items.diamond,
            "freshness after spawn callback");
        held(null);
        player.inventory.setInventorySlotContents(1, null);
    }

    private void gustChecks() {
        EntityGust gust = new EntityGust(world);
        gust.setPosition(x, 190, z);
        gust.setGustDir(.1F, .2F, -.3F);
        gust.setVertical(true);
        NBTTagCompound n = new NBTTagCompound();
        gust.writeEntityToNBT(n);
        EntityGust copy = new EntityGust(world);
        copy.readEntityFromNBT(n);
        check(
            "gust_nbt_xyz",
            copy.getGustDir(0) == .1F && copy.getGustDir(1) == .2F && copy.getGustDir(2) == -.3F && copy.getVertical(),
            "source X/Y/Z bug fixed");
        gust.onUpdate();
        check(
            "gust_constant_motion",
            Math.abs(gust.posX - x - .1F) < 1E-6 && Math.abs(gust.posY - 190 - .2F) < 1E-6,
            "constant watched vector");
        n.setInteger("Age", 300);
        copy.readEntityFromNBT(n);
        copy.setPosition(x, 190, z);
        copy.onUpdate();
        check("gust_lifetime", copy.isDead, "301");
        gust.setPosition(x, 190, z);
        EntityGust second = new EntityGust(world);
        second.setPosition(x + .2, 190, z);
        second.setGustDir(.2F, .1F, 0);
        check(
            "gust_merge",
            gust.mergeInto(second) && gust.isDead
                && Math.abs(second.getGustDir(0) - .3F) < 1E-6
                && Math.abs(second.getGustDir(1) - .3F) < 1E-6,
            "directions summed");
        second.setGustDir(100, 100, 100);
        check(
            "gust_merge_cap",
            Math.sqrt(second.getGustDir(0) * second.getGustDir(0) * 3) <= 1.500001,
            "bounded force");
        second.setGustDir(Float.NaN, 0, 0);
        check("gust_finite_nbt", second.getGustDir(0) == 0, "invalid direction zeroed");
        check("gust_no_self_merge", !second.mergeInto(second), "self-exclusion");
        for (int i = 0; i < 6; i++) {
            int bx = x - 24 + i * 4;
            world.setBlock(bx, 185, z + 24, ModBlocks.GUSTMAKER, i, 2);
            check("gustmaker_face_" + i, world.getBlockMetadata(bx, 185, z + 24) == i, "six directions");
            lastGust = null;
            world.setBlock(bx, 184, z + 24, Blocks.redstone_block);
            net.minecraftforge.common.util.ForgeDirection d = net.minecraftforge.common.util.ForgeDirection
                .getOrientation(industries.angelic.mobrewind.common.block.BlockGustmaker.facing(i));
            check(
                "gustmaker_vector_" + i,
                lastGust != null && lastGust.getGustDir(0) == d.offsetX * .1F
                    && lastGust.getGustDir(1) == d.offsetY * .1F
                    && lastGust.getGustDir(2) == d.offsetZ * .1F
                    && Math.abs(lastGust.posY - 185 - .15 - d.offsetY * .7) < 1E-6
                    && lastGust.getVertical() == (d.offsetY != 0),
                "actual powered emission");
            if (lastGust != null) {
                lastGust.setDead();
                owned.add(lastGust);
            }
            world.setBlock(bx, 184, z + 24, Blocks.air);
            world.setBlock(bx, 185, z + 24, Blocks.air);
        }
        EntityCow pushed = cow(-15, 15);
        pushed.fallDistance = 10;
        EntityGust wind = new EntityGust(world);
        wind.setPosition(pushed.posX, 180, pushed.posZ);
        wind.setGustDir(.1F, 0, 0);
        wind.onUpdate();
        check(
            "gust_nearby_push",
            Math.abs(pushed.motionX - .1F) < 1E-6 && Math.abs(pushed.motionY - .008) < 1E-6 && pushed.fallDistance == 0,
            "upward bias/reset fall");
        wind.setPosition(x - 20, 185, z);
        world.setBlock(x - 20, 185, z, Blocks.stone);
        wind.onUpdate();
        check("gust_passes_solids", !wind.isDead, "intentional source mechanic");
        world.setBlock(x - 20, 185, z, Blocks.water);
        wind.setPosition(x - 19.5, 185, z + .5);
        wind.onUpdate();
        check("gust_water_dissolves", wind.isDead, "water removes");
        world.setBlock(x - 20, 185, z, Blocks.air);
    }

    private void setupLive() {
        player.setPosition(x + 25, 180, z + 25);
        hunter = mob(-20, -20, false);
        prey = add(new EntityVillager(world), -10, 180, -20);
        RattlesnakeQaCommand.freeze(prey);
        lifter = mob(15, -15, true);
        pickup = add(new EntityItem(world, 0, 0, 0, new ItemStack(Items.stick)), 16.1, 180.125, -15);
        pickup.motionX = pickup.motionY = pickup.motionZ = 0;
        wet = mob(-20, 20, true);
        for (int dx = -22; dx <= -18; dx++)
            for (int dz = 18; dz <= 22; dz++) for (int y = 180; y <= 184; y++) world.setBlock(
                x + dx,
                y,
                z + dz,
                dx == -22 || dx == -18 || dz == 18 || dz == 22 || y == 184 ? Blocks.glass : Blocks.water);
        pulseX = x + 15;
        pulseZ = z + 15;
        world.setBlock(pulseX, 185, pulseZ, ModBlocks.GUSTMAKER, 5, 2);
        world.setBlock(pulseX, 184, pulseZ, Blocks.redstone_block);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            sawTarget |= hunter.getAttackTarget() == prey;
            sawHit |= prey.getHealth() < prey.getMaxHealth();
            sawLift |= lifter.hasLiftedEntity();
            if (sawLift && !lifter.hasLiftedEntity()) released = true;
            sawItem |= pickup.posY > 180.4;
            for (Object o : world.loadedEntityList)
                if (o instanceof EntityGust && Math.abs(((Entity) o).posZ - pulseZ - .5) < 1
                    && gusts.add(((Entity) o).getEntityId())) {
                        pulses.add(ticks);
                        owned.add((Entity) o);
                    }
            if (ticks % 40 == 0) MobRewind.LOG.info(
                "[GusterQA] ITEM id={} tick={} pos={},{},{} ground={} dead={} noClip={} listed={} dist2={}",
                pickup.getEntityId(),
                pickup.ticksExisted,
                pickup.posX,
                pickup.posY,
                pickup.posZ,
                pickup.onGround,
                pickup.isDead,
                pickup.noClip,
                world.loadedEntityList.contains(pickup),
                lifter.getDistanceSqToEntity(pickup));
            if (ticks % 40 == 0) MobRewind.LOG.info(
                "[GusterQA] TRACE tick={} acquired={} damage={} lift={} itemY={} wetHp={} pulses={}",
                ticks,
                sawTarget,
                sawHit,
                lifter.hasLiftedEntity(),
                pickup.posY,
                wet.getHealth(),
                pulses);
            if (ticks >= 240) {
                check("live_target_acquisition", sawTarget, "native villager selector");
                check("live_combat", sawHit, "real path and projectile collision");
                check("live_item_lift", sawLift && sawItem && released, "pickup/orbit/release");
                check("live_wet_damage", wet.getHealth() == 0, "source 16damage/160ticks");
                boolean cadence = pulses.size() >= 5;
                for (int i = 2; i < pulses.size(); i++) cadence &= pulses.get(i) - pulses.get(i - 1) == 40;
                check("live_redstone40", cadence, "pulses=" + pulses);
                finish();
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    @SubscribeEvent
    public void motion(GusterMotionEvent e) {
        if (active && vetoMotion) e.setCanceled(true);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && vetoHurt && e.entityLiving == (protectedHurt == null ? protectedCow : protectedHurt))
            e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (active && e.entity instanceof EntityGust) {
            gustEmissions++;
            lastGust = (EntityGust) e.entity;
            return;
        }
        if (!active || !(e.entity instanceof EntitySandShot)) return;
        if (vetoShot) e.setCanceled(true);
        if (reenter) ModItems.POCKET_SAND.onItemRightClick(player.getHeldItem(), world, player);
        if (replaceAmmo) player.inventory.setInventorySlotContents(1, new ItemStack(Items.diamond));
    }

    private void cleanup() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        if (world != null) for (Object o : new ArrayList<>(world.loadedEntityList)) {
            Entity e = (Entity) o;
            if ((e instanceof EntityItem || e instanceof net.minecraft.entity.item.EntityXPOrb
                || e instanceof EntityGust
                || e instanceof EntitySandShot) && Math.abs(e.posX - x) < 50 && Math.abs(e.posZ - z) < 50) e.setDead();
        }
    }

    private void fail(Throwable t) {
        failed++;
        MobRewind.LOG.error("[GusterQA] EXCEPTION", t);
        finish();
    }

    private void finish() {
        if (!active) return;
        active = false;
        vetoMotion = vetoHurt = vetoShot = reenter = replaceAmmo = false;
        MobRewind.LOG.info("[GusterQA] SUMMARY passed={} failed={}", passed, failed);
        cleanup();
        if (player != null) world.playerEntities.remove(player);
        MobConfig.debugGuster = debug;
        if (world != null && pulseX != 0) {
            world.setBlock(pulseX, 184, pulseZ, Blocks.air);
            world.setBlock(pulseX, 185, pulseZ, Blocks.air);
        }
        for (QaChunkLease lease : leases) lease.close();
        leases.clear();
    }
}

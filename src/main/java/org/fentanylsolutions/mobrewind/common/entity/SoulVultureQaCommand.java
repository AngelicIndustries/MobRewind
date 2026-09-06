package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.soulvulture.SoulVultureRegistry;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.entity.ai.SoulVultureGoals;
import org.fentanylsolutions.mobrewind.common.event.SoulVultureSpawnHandler;
import org.fentanylsolutions.mobrewind.common.item.CockroachBrewing;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.common.item.SoulstealBrewing;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Isolated, repeatable native server evidence. Fake providers are restricted to this leased arena. */
public final class SoulVultureQaCommand extends CommandBase {

    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private FakePlayer player;
    private int x, z, ticks, passed, failed, circleFirst = -1, circle100 = -1, land = -1;
    private boolean active, cancelHurt, fakeFossil, selected, stolen;
    private EntitySoulVulture circle, flier, hunter;
    private EntityVillager villager;
    private SoulVultureGoals.Circle circleGoal;
    private float lastYaw, maxYaw;
    private double maxSpeed, minY, maxY;
    private TileEntityBrewingStand stand;

    public String getCommandName() {
        return "mobrewind_soulvultureqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_soulvultureqa <start|status|cleanup>";
    }

    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        MinecraftForge.EVENT_BUS.register(this);
        SoulVultureRegistry.registerFossil((w, bx, by, bz) -> active && fakeFossil && w == world && bx == x && bz == z);
    }

    public void processCommand(ICommandSender sender, String[] args) {
        String action = args.length == 0 ? "status" : args[0];
        if (action.equals("start")) {
            if (active) throw new CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = ((world.getSpawnPoint().posX + 5000) >> 4) * 16 + 8;
            z = ((world.getSpawnPoint().posZ + 5000) >> 4) * 16 + 8;
            ticks = passed = failed = 0;
            circleFirst = circle100 = land = -1;
            maxYaw = 0;
            maxSpeed = 0;
            minY = 300;
            maxY = 0;
            selected = stolen = false;
            active = true;
            try {
                lease.around(world, x, z);
                for (int dx = -31; dx <= 31; dx++) for (int dz = -31; dz <= 31; dz++) for (int y = 179; y <= 202; y++)
                    world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.stone : Blocks.air, 0, 2);
                cleanup();
                player = new FakePlayer(
                    world,
                    new GameProfile(UUID.fromString("b1b4d7fa-97de-4e9b-9e2b-311d736037ec"), "SoulVultureQaPlayer")) {

                    @Override
                    public boolean isEntityInvulnerable() {
                        return false;
                    }
                };
                player.playerNetServerHandler = new NetHandlerPlayServer(
                    MinecraftServer.getServer(),
                    new NetworkManager(false),
                    player);
                player.setPosition(x + .5, 180, z + .5);
                immediate();
                cleanup();
                circle = bird(-16.5, .5, true);
                circle.setPosition(x - 10.5, 188, z + .5);
                circle.setFlying(true);
                world.setBlock(x - 17, 184, z, Blocks.log, 0, 2);
                circle.setPerchPos(new ChunkCoordinates(x - 17, 184, z));
                circle.getRNG()
                    .setSeed(17);
                circleGoal = new SoulVultureGoals.Circle(circle);
                circle.tasks.addTask(1, circleGoal);
                flier = bird(17.5, 15.5, true);
                flier.setPosition(x + 17.5, 188, z + 15.5);
                flier.setFlying(true);
                flier.tasks.addTask(1, new SoulVultureGoals.RandomFlight(flier));
                lastYaw = flier.rotationYaw;
                world.setBlock(x + 25, 180, z + 25, Blocks.brewing_stand, 0, 2);
                stand = (TileEntityBrewingStand) world.getTileEntity(x + 25, 180, z + 25);
                stand.setInventorySlotContents(0, new ItemStack(Items.potionitem, 1, 16));
                stand.setInventorySlotContents(3, new ItemStack(ModItems.SOUL_HEART));
                MobRewind.LOG.info("[SoulVultureQA] LIVE_START");
            } catch (Throwable t) {
                fail(t);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[SoulVultureQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private EntitySoulVulture bird(double dx, double dz, boolean frozen) {
        EntitySoulVulture b = new EntitySoulVulture(world);
        b.setPosition(x + dx, 180, z + dz);
        b.func_110163_bv();
        b.setCustomNameTag("SoulVultureTraceQA");
        if (frozen) RattlesnakeQaCommand.freeze(b);
        world.spawnEntityInWorld(b);
        owned.add(b);
        return b;
    }

    private EntityCow cow() {
        EntityCow c = new EntityCow(world);
        c.setPosition(x + .5, 180, z + .5);
        RattlesnakeQaCommand.freeze(c);
        world.spawnEntityInWorld(c);
        owned.add(c);
        return c;
    }

    private void cooldown(EntitySoulVulture b, int v) throws Exception {
        java.lang.reflect.Field f = EntitySoulVulture.class.getDeclaredField("tackleCooldown");
        f.setAccessible(true);
        f.setInt(b, v);
    }

    private void resetVictim(EntityLivingBase v) {
        v.hurtResistantTime = 0;
        v.hurtTime = 0;
        v.setHealth(v.getMaxHealth());
        v.setAbsorptionAmount(0);
        v.motionX = v.motionY = v.motionZ = 0;
        v.setPosition(x + .5, 180, z + .5);
    }

    private void immediate() throws Exception {
        EntitySoulVulture b = bird(.5, .5, true);
        check(
            "attributes",
            b.getMaxHealth() == 12 && b.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getBaseValue() == 4
                && b.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue() == 18
                && b.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue() == (double) .25F,
            "12/4/18/.25F");
        check("dimensions", b.width == .9F && b.height == 1.3F, ".9x1.3");
        check(
            "undead_fire",
            b.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD && b.isImmuneToFire(),
            "undead/fire immune");
        b.fall(100);
        check("fall_safe", b.getHealth() == 12, "100blocks");
        world.setBlock(x, 179, z, Blocks.log, 0, 2);
        ChunkCoordinates p = new ChunkCoordinates(x, 179, z);
        check("log_perch", b.isPerchBlock(p), "two air");
        world.setBlock(x, 181, z, Blocks.stone, 0, 2);
        check("perch_headroom", !b.isPerchBlock(p), "blocked second air");
        world.setBlock(x, 181, z, Blocks.air, 0, 2);
        check("find_perch_below", p.equals(b.findNewPerchPos()), "standing on log");
        b.setFlying(true);
        b.setSoulLevel(4);
        b.setLandingCooldown(777);
        b.setPerchPos(p);
        b.setHealth(3);
        NBTTagCompound n = new NBTTagCompound();
        b.writeToNBT(n);
        EntitySoulVulture copy = bird(5.5, .5, true);
        copy.readFromNBT(n);
        check(
            "nbt_roundtrip",
            copy.isFlying() && copy.getSoulLevel() == 4
                && copy.getLandingCooldown() == 777
                && copy.getPerchPos()
                    .equals(p)
                && copy.getHealth() == 3,
            "full entity");
        copy.readEntityFromNBT(new NBTTagCompound());
        check(
            "nbt_clears",
            copy.getPerchPos() == null && !copy.isTackling() && copy.getSoulLevel() == 0,
            "missing state");
        copy.setSoulLevel(99);
        check("level_clamped", copy.getSoulLevel() == 5, "bounded5");
        copy.setSoulLevel(-1);
        check("negative_level", copy.getSoulLevel() == 0, "bounded0");
        for (int i = 0; i < 6; i++) {
            b.setSoulLevel(i);
            check("heart_" + i, b.hasSoulHeart() == (i > 2), "level>=3");
        }
        EntityCow target = cow();
        b.setAttackTarget(target);
        b.setSoulLevel(0);
        b.setHealth(8);
        resetVictim(target);
        cooldown(b, 0);
        check("accepted_hit", b.tackle(target) && target.getHealth() == 6, "base4");
        check("strict_health", b.getHealth() == 8 && b.getSoulLevel() == 0, "missing exactly4 gives no steal");
        check("attack_cooldown", b.getTackleCooldown() >= 100 && b.getTackleCooldown() <= 299, "100..299");
        resetVictim(target);
        b.setHealth(7);
        cooldown(b, 0);
        b.tackle(target);
        check("steal_heal", b.getHealth() == 11 && b.getSoulLevel() == 1, "source heal4/level1");
        for (int i = 1; i < 5; i++) {
            resetVictim(target);
            b.setHealth(1);
            cooldown(b, 0);
            b.tackle(target);
        }
        check("five_steals", b.getSoulLevel() == 5 && b.getHealth() == 5, "cap");
        b.setHealth(1);
        resetVictim(target);
        cooldown(b, 0);
        b.tackle(target);
        check("cap_no_heal", b.getSoulLevel() == 5 && b.getHealth() == 1, "source cap includes healing");
        b.setSoulLevel(0);
        resetVictim(target);
        cancelHurt = true;
        cooldown(b, 0);
        boolean rejected = !b.tackle(target);
        cancelHurt = false;
        check(
            "hurt_veto",
            rejected && target.getHealth() == 10 && b.getHealth() == 1 && b.getSoulLevel() == 0,
            "source bug corrected");
        check(
            "veto_no_impulse",
            target.motionX == 0 && target.motionY == 0 && target.motionZ == 0,
            "native rejected impulse restored");
        resetVictim(target);
        target.setAbsorptionAmount(4);
        cooldown(b, 0);
        b.tackle(target);
        check(
            "absorption_steal",
            target.getHealth() == 10 && target.getAbsorptionAmount() == 0 && b.getSoulLevel() == 1,
            "accepted absorption counts for innate steal");
        EntityCow other = cow();
        cooldown(b, 0);
        check("wrong_target", !b.tackle(other), "victim token");
        target.setPosition(x + 10, 180, z);
        check("out_of_contact", !b.tackle(target), "fresh bounds");
        resetVictim(target);
        world.setBlock(x, 181, z, Blocks.stone, 0, 2);
        check("wall_no_hit", !b.tackle(target), "fresh LOS");
        world.setBlock(x, 181, z, Blocks.air, 0, 2);
        EntityCow attacker = cow();
        attacker.addPotionEffect(new PotionEffect(ModEffects.SOULSTEAL.id, 1200, 2));
        attacker.setHealth(1);
        resetVictim(target);
        target.attackEntityFrom(DamageSource.causeMobDamage(attacker), 4);
        check("potion_real_damage", attacker.getHealth() == 7, "amp2 certain, heal6");
        attacker.setHealth(1);
        resetVictim(target);
        cancelHurt = true;
        target.attackEntityFrom(DamageSource.causeMobDamage(attacker), 4);
        cancelHurt = false;
        check("potion_veto", attacker.getHealth() == 1, "no early LivingHurt healing");
        attacker.setHealth(1);
        resetVictim(target);
        target.setAbsorptionAmount(4);
        target.attackEntityFrom(DamageSource.causeMobDamage(attacker), 4);
        check("potion_absorption", attacker.getHealth() == 1, "source LivingDamage after absorption");
        attacker.setHealth(1);
        resetVictim(player);
        player.capabilities.disableDamage = false;
        java.lang.reflect.Field respawn = net.minecraft.entity.player.EntityPlayerMP.class
            .getDeclaredField("field_147101_bU");
        respawn.setAccessible(true);
        respawn.setInt(player, 0);
        player.attackEntityFrom(DamageSource.causeMobDamage(attacker), 4);
        check(
            "potion_player_override",
            player.getHealth() < 20 && Math.abs(attacker.getHealth() - 1 - (20 - player.getHealth()) * 1.5) < 1E-4,
            "player damageEntity hook hp=" + player.getHealth() + " attacker=" + attacker.getHealth());
        attacker.setHealth(1);
        resetVictim(target);
        target.addPotionEffect(new PotionEffect(Potion.resistance.id, 200, 0));
        target.attackEntityFrom(DamageSource.causeMobDamage(attacker), 4);
        check("potion_reduced_damage", Math.abs(attacker.getHealth() - 5.8) < 1E-4, "post resistance3.2 heal4.8");
        target.clearActivePotions();
        ItemStack awkward = new ItemStack(Items.potionitem, 1, 16), heart = new ItemStack(ModItems.SOUL_HEART),
            base = SoulstealBrewing.result(awkward, heart);
        TileEntityBrewingStand nativeStand = new TileEntityBrewingStand();
        nativeStand.setWorldObj(world);
        nativeStand.setInventorySlotContents(0, awkward.copy());
        nativeStand.setInventorySlotContents(3, heart.copy());
        java.lang.reflect.Method nativeCan = TileEntityBrewingStand.class.getDeclaredMethod("canBrew"),
            nativeBrew = TileEntityBrewingStand.class.getDeclaredMethod("brewPotions");
        nativeCan.setAccessible(true);
        nativeBrew.setAccessible(true);
        check("native_brewing_can", (Boolean) nativeCan.invoke(nativeStand), "actual private native hook");
        nativeBrew.invoke(nativeStand);
        check(
            "native_brewing_commit",
            SoulstealBrewing.effect(nativeStand.getStackInSlot(0)) != null && nativeStand.getStackInSlot(3) == null,
            "actual private native commit");
        check(
            "brew_base",
            SoulstealBrewing.effect(base)
                .getDuration() == 3600,
            "heart + awkward");
        ItemStack longer = SoulstealBrewing.result(base, new ItemStack(Items.redstone)),
            strong = SoulstealBrewing.result(base, new ItemStack(Items.glowstone_dust));
        check(
            "brew_long",
            SoulstealBrewing.effect(longer)
                .getDuration() == 9600,
            "redstone");
        check(
            "brew_strong",
            SoulstealBrewing.effect(strong)
                .getDuration() == 1800
                && SoulstealBrewing.effect(strong)
                    .getAmplifier() == 1,
            "glowstone");
        check(
            "brew_splash",
            (SoulstealBrewing.result(strong, new ItemStack(Items.gunpowder))
                .getItemDamage() & 16384) != 0,
            "splash strong");
        check(
            "brew_no_double",
            SoulstealBrewing.result(longer, new ItemStack(Items.glowstone_dust)) == null
                && SoulstealBrewing.result(strong, new ItemStack(Items.redstone)) == null,
            "source branches");
        ItemStack bug = CockroachBrewing.potion(3600, false);
        ItemStack[] slots = { base, bug, new ItemStack(Items.potionitem), new ItemStack(Items.redstone, 2) };
        check(
            "brew_batch",
            SoulstealBrewing.brew(slots) && SoulstealBrewing.effect(slots[0])
                .getDuration() == 9600 && slots[1] == bug && slots[3].stackSize == 1,
            "one reagent, protect unrelated custom effect");
        check(
            "potion_ids",
            Potion.potionTypes.length >= 256
                && ModEffects.SOULSTEAL.id == org.fentanylsolutions.mobrewind.config.MobConfig.soulstealPotionId
                && ModEffects.BUG_PHEROMONES != ModEffects.SOULSTEAL,
            "preserve old slots");
        List<BiomeGenBase.SpawnListEntry> original = new ArrayList<>();
        fakeFossil = true;
        List<BiomeGenBase.SpawnListEntry> at = SoulVultureSpawnHandler
            .augment(world, EnumCreatureType.monster, x, 180, z, original);
        fakeFossil = false;
        check(
            "structure_scoped_copy",
            original.isEmpty() && at.size() == 1 && at.get(0).entityClass == EntitySoulVulture.class,
            "no shared biome-list leakage");
        check(
            "no_generic_nether",
            !SoulVultureRegistry.isHabitat(BiomeGenBase.hell)
                && SoulVultureSpawnHandler.augment(world, EnumCreatureType.monster, x, 180, z, original) == original,
            "exact-provider gate");
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) {
            world.setBlock(x + 8, 179, z, ganymedes01.etfuturum.ModBlocks.BONE.get(), 0, 2);
            check("efr_bone_perch", b.isPerchBlock(new ChunkCoordinates(x + 8, 179, z)), "actual installed EFR");
            world.setBlock(x + 8, 179, z, ganymedes01.etfuturum.ModBlocks.SOUL_SOIL.get(), 0, 2);
            check("efr_soul_soil", SoulVultureRegistry.isSpawnBase(world, x + 8, 179, z), "actual installed EFR");
        }
        b.captureDrops = true;
        int hearts = 0;
        boolean correct = true;
        for (int i = 0; i < 256; i++) {
            b.capturedDrops.clear();
            b.setSoulLevel(i < 128 ? 2 : 3);
            b.dropFewItems(false, 0);
            for (EntityItem item : b.capturedDrops) {
                ItemStack s = item.getEntityItem();
                if (s.getItem() == ModItems.SOUL_HEART) {
                    hearts += s.stackSize;
                    correct &= i >= 128 && s.stackSize == 1;
                } else correct &= s.getItem() == Items.bone ? s.stackSize <= 2
                    : s.getItem() == Items.coal && s.stackSize <= 1;
            }
        }
        b.captureDrops = false;
        b.capturedDrops.clear();
        check("loot_source_ranges", correct && hearts > 32 && hearts < 96, "128 eligible heart=" + hearts);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && cancelHurt && owned.contains(e.entityLiving)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            if (ticks == 3) {
                stand = (TileEntityBrewingStand) world.getTileEntity(x + 25, 180, z + 25);
                if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")
                    && stand instanceof ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand) {
                    stand.setInventorySlotContents(4, new ItemStack(Items.blaze_powder));
                    check(
                        "efr_replacement_transfer",
                        stand.getStackInSlot(0) != null && stand.getStackInSlot(3) != null,
                        "EFR migrated both inputs");
                }
            }
            if (ticks <= 1200) {
                int c = circleGoal.debugCircleTicks();
                if (c > 0 && circleFirst < 0) circleFirst = ticks;
                if (c == 100 && circle100 < 0) {
                    circle100 = ticks;
                    check("circle_wall_cadence", ticks - circleFirst == 198, "100updates tick=" + ticks);
                }
                if (!circle.isFlying() && land < 0) {
                    land = ticks;
                    check("live_landing", ticks >= 720 && circle.getLandingCooldown() > 0, "tick=" + ticks);
                }
                if (land > 0 && ticks == land + 20) check(
                    "landing_on_support",
                    Math.abs(circle.posX - (x - 16.5)) < .3 && Math.abs(circle.posZ - (z + .5)) < .3
                        && Math.abs(circle.posY - 185) < .02
                        && !circle.isFlying(),
                    "settled before rest expires");
                double speed = Math.sqrt(
                    flier.motionX * flier.motionX + flier.motionY * flier.motionY + flier.motionZ * flier.motionZ);
                maxSpeed = Math.max(maxSpeed, speed);
                minY = Math.min(minY, flier.posY);
                maxY = Math.max(maxY, flier.posY);
                maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(flier.rotationYaw - lastYaw)));
                lastYaw = flier.rotationYaw;
                if (ticks == 100 || ticks == 200) {
                    flier.attackEntityFrom(DamageSource.generic, 1);
                    flier.addVelocity(.3, .12, -.2);
                }
                if (ticks % 100 == 0) MobRewind.LOG.info(
                    "[SoulVultureQA] LIVE tick={} circle={} landed={} circlePos={},{},{} flightY={} maxYaw={} maxSpeed={}",
                    ticks,
                    c,
                    land,
                    circle.posX,
                    circle.posY,
                    circle.posZ,
                    flier.posY,
                    maxYaw,
                    maxSpeed);
            }
            if (ticks == 100 || ticks == 400) {
                java.lang.reflect.Method can = stand.getClass()
                    .getDeclaredMethod("canBrew");
                can.setAccessible(true);
                MobRewind.LOG.info(
                    "[SoulVultureQA] BREW tick={} time={} can={} valid={} tracked={} sameTile={} class={} bottle={} reagent={}",
                    ticks,
                    stand.getBrewTime(),
                    can.invoke(stand),
                    !stand.isInvalid(),
                    world.loadedTileEntityList.contains(stand),
                    world.getTileEntity(stand.xCoord, stand.yCoord, stand.zCoord) == stand,
                    world.getTileEntity(stand.xCoord, stand.yCoord, stand.zCoord),
                    stand.getStackInSlot(0),
                    stand.getStackInSlot(3));
            }
            if (ticks == 440) check(
                "placed_brewing_stand",
                SoulstealBrewing.effect(stand.getStackInSlot(0)) != null && stand.getStackInSlot(3) == null,
                "400 real world updates");
            if (ticks == 1200) {
                check("circle_completed", circle100 > 0 && land > 0, "orbit/approach/rest");
                check("flight_yaw_bound", maxYaw <= 10.01, "max=" + maxYaw);
                check(
                    "flight_bounded",
                    maxSpeed < 3 && maxY < 220 && minY >= 179,
                    "y=" + minY + ".." + maxY + " speed=" + maxSpeed);
                cleanup();
                hunter = bird(-8.5, .5, false);
                hunter.setHealth(1);
                hunter.setLandingCooldown(1000);
                villager = new EntityVillager(world);
                villager.setPosition(x + .5, 190, z + .5);
                RattlesnakeQaCommand.freeze(villager);
                villager.func_110163_bv();
                world.setBlock(x, 189, z, Blocks.stone, 0, 2);
                world.spawnEntityInWorld(villager);
                owned.add(villager);
                check(
                    "target_fixture_visible",
                    hunter.canEntityBeSeen(villager) && hunter.getDistanceSqToEntity(villager) < 18 * 18,
                    "real elevated candidate");
            }
            if (ticks > 1200) {
                selected |= hunter.getAttackTarget() == villager;
                stolen |= hunter.getSoulLevel() > 0;
            }
            if (ticks >= 1700) {
                check("live_3d_villager_target", selected, "10blocks higher");
                check(
                    "live_swoop_steal",
                    stolen && villager.getHealth() < villager.getMaxHealth(),
                    "full selector/contact/steal");
                finish();
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[SoulVultureQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void cleanup() {
        for (Entity e : owned) {
            e.setDead();
            world.removeEntity(e);
        }
        owned.clear();
        if (world != null) {
            for (Object o : world.getEntitiesWithinAABB(
                EntitySoulVulture.class,
                AxisAlignedBB.getBoundingBox(x - 40, 178, z - 40, x + 40, 220, z + 40))) {
                EntitySoulVulture b = (EntitySoulVulture) o;
                if (b.getCustomNameTag()
                    .equals("SoulVultureTraceQA")) {
                    b.setDead();
                    world.removeEntity(b);
                }
            }
        }
    }

    private void fail(Throwable t) {
        failed++;
        MobRewind.LOG.error("[SoulVultureQA] EXCEPTION", t);
        finish();
    }

    private void finish() {
        if (!active) return;
        active = false;
        cancelHurt = fakeFossil = false;
        cleanup();
        lease.close();
        MobRewind.LOG.info("[SoulVultureQA] SUMMARY passed={} failed={}", passed, failed);
    }
}

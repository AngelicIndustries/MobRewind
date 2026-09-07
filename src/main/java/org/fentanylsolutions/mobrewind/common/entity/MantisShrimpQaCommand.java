package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.mantisshrimp.MantisShrimpRegistry;
import org.fentanylsolutions.mobrewind.api.mantisshrimp.MantisShrimpWorkEvent;
import org.fentanylsolutions.mobrewind.common.entity.ai.MantisShrimpGoals;
import org.fentanylsolutions.mobrewind.common.entity.ai.MantisShrimpWork;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Native server tests, including adversarial callbacks; wheat is an explicitly temporary rice fixture. */
public final class MantisShrimpQaCommand extends CommandBase {

    private final List<QaChunkLease> leases = new ArrayList<>();
    private final List<Entity> owned = new ArrayList<>();
    private final Predicate<ItemStack> rice = s -> s.getItem() == Items.wheat;
    private WorldServer world;
    private int x, z, ticks, passed, failed;
    private boolean active, debug, vetoDrop, vetoHurt, vetoBreak, replace, reenter;
    private String griefing;
    private MantisShrimpWorkEvent.Kind veto;
    private FakePlayer player;
    private EntityLiving protectedVictim;
    private EntityMantisShrimp protectedMob, miner, cook, swimmer, parentA, parentB, follower, hunter;
    private EntitySquid prey;
    private ChunkCoordinates mined, stove;
    private boolean sawMined, sawCooked, sawWater, sawBaby, sawFollow, sawHunt;

    @Override
    public String getCommandName() {
        return "mobrewind_mantisshrimpqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_mantisshrimpqa <start|status|cleanup>";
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
            sawMined = sawCooked = sawWater = sawBaby = sawFollow = sawHunt = false;
            debug = MobConfig.debugMantisShrimp;
            MobConfig.debugMantisShrimp = true;
            griefing = world.getGameRules()
                .getGameRuleStringValue("mobGriefing");
            world.getGameRules()
                .setOrCreateGameRule("mobGriefing", "true");
            MantisShrimpRegistry.registerRice(rice);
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
                MobRewind.LOG.info("[MantisShrimpQA] LIVE_START");
            } catch (Throwable error) {
                fail(error);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[MantisShrimpQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private void arena() {
        for (int dx = -31; dx <= 31; dx++) for (int dz = -31; dz <= 31; dz++) for (int y = 179; y <= 195; y++)
            world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.stone : y == 195 ? Blocks.glass : Blocks.air, 0, 2);
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        if (e instanceof EntityLiving) ((EntityLiving) e).func_110163_bv();
        world.spawnEntityInWorld(e);
        owned.add(e);
        return e;
    }

    private EntityMantisShrimp mob(double dx, double dz, boolean freeze) {
        EntityMantisShrimp m = add(new EntityMantisShrimp(world), dx, 180, dz);
        if (freeze) RattlesnakeQaCommand.freeze(m);
        return m;
    }

    private void held(ItemStack s) {
        player.inventory.setInventorySlotContents(0, s);
        player.inventory.currentItem = 0;
    }

    private void tame(EntityMantisShrimp m) {
        m.setTamed(true);
        m.func_152115_b(
            player.getUniqueID()
                .toString());
    }

    private void check(String key, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[MantisShrimpQA] {} {} {}", ok ? "PASS" : "FAIL", key, detail);
    }

    private void immediate() throws Exception {
        player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "MantisShrimpQa"));
        world.playerEntities.add(player);
        player.setPosition(x, 180, z);
        player.capabilities.isCreativeMode = false;
        EntityMantisShrimp m = mob(0, 0, true);
        protectedMob = m;
        check(
            "registered_stats",
            m.getMaxHealth() == 20 && m.getTotalArmorValue() == 8
                && m.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                    .getBaseValue() == .1
                && m.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue() == 32
                && m.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue() == 3
                && m.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue() == .3F,
            "20/8/.1/32/3/.3F");
        check("adult_dimensions", m.width == 1.25F && m.height == 1.2F, "source");
        m.setGrowingAge(-24000);
        check("baby_dimensions", m.width == .625F && m.height == .6F, "half");
        m.setGrowingAge(0);
        check("arthropod", m.getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD, "bane target");
        check(
            "drown_wall_immune",
            !m.attackEntityFrom(DamageSource.drown, 100) && !m.attackEntityFrom(DamageSource.inWall, 100)
                && m.getHealth() == 20,
            "no damage");
        check("wild_no_breed", !m.isBreedingItem(new ItemStack(ModItems.LOBSTER_TAIL)), "requires tame");
        held(new ItemStack(Items.fish, 64, 2));
        for (int i = 0; i < 10; i++) m.interact(player);
        check("first10_not_tame", !m.isTamed() && player.getHeldItem().stackSize == 54, "threshold");
        NBTTagCompound fed = new NBTTagCompound();
        m.writeEntityToNBT(fed);
        EntityMantisShrimp loaded = mob(10, 10, true);
        loaded.readEntityFromNBT(fed);
        check("tame_progress_saved", loaded.getFishFeedings() == 10, "source persistence fix");
        int n = 10;
        while (!m.isTamed() && n++ < 31) m.interact(player);
        check(
            "tame_by31",
            m.isTamed() && m.isOwner(player) && m.getFishFeedings() >= 11 && m.getFishFeedings() <= 31,
            "offers=" + m.getFishFeedings());
        check(
            "tails_breed",
            m.isBreedingItem(new ItemStack(ModItems.LOBSTER_TAIL))
                && m.isBreedingItem(new ItemStack(ModItems.COOKED_LOBSTER_TAIL)),
            "raw/cooked");
        m.setHealth(10);
        held(new ItemStack(Items.fish, 4));
        m.interact(player);
        check("fish_heal5", m.getHealth() == 15 && player.getHeldItem().stackSize == 3, "one fish");
        m.setHealth(20);
        m.interact(player);
        check("full_fish_no_cost", player.getHeldItem().stackSize == 3, "no consume");
        held(null);
        for (int i = 1; i <= 4; i++) {
            m.interact(player);
            check("command_" + i, m.getCommand() == i % 4 && m.isSitting() == (i == 2), "0/1/2/3");
        }
        player.setSneaking(true);
        held(new ItemStack(Items.water_bucket));
        m.interact(player);
        check("bucket_held", m.bucket() && player.getHeldItem() == null, "not capture");
        m.setMoistness(17);
        m.onLivingUpdate();
        check("bucket_moisture", m.getMoistness() == 60000, "reset");
        m.setCurrentItemOrArmor(0, null);
        m.onLivingUpdate();
        check("dry_clock", m.getMoistness() == 59999, "one tick");
        m.setNoAI(true);
        m.setMoistness(123);
        m.onLivingUpdate();
        check("noai_clock", m.getMoistness() == 123, "paused");
        m.setNoAI(false);
        m.setCommand(2);
        m.setMoistness(0);
        m.onLivingUpdate();
        check("dry_unsits", m.getCommand() == 0 && !m.isSitting(), "escape dryness");
        m.setHealth(20);
        m.setMoistness(60000);
        player.capabilities.isCreativeMode = true;
        held(new ItemStack(Items.stick, 5));
        m.interact(player);
        check(
            "creative_equipment",
            m.getHeldItem()
                .getItem() == Items.stick && player.getHeldItem().stackSize == 5,
            "no cost");
        player.capabilities.isCreativeMode = false;
        vetoDrop = true;
        boolean returned = m.interact(player);
        vetoDrop = false;
        check("rejected_return_keeps_item", !returned && m.getHeldItem() != null, "spawn denied");
        reenter = true;
        m.interact(player);
        reenter = false;
        check("reentrant_return_once", m.getHeldItem() == null, "one equipment transaction");
        player.setSneaking(false);
        held(new ItemStack(Items.wheat, 3));
        m.interact(player);
        check(
            "rice_handoff_nonsneak",
            m.getHeldItem() != null && m.getHeldItem()
                .getItem() == Items.wheat && player.getHeldItem().stackSize == 2,
            "synthetic rice only");
        m.setCurrentItemOrArmor(0, null);
        held(null);
        m.setVariant(3);
        m.setLeftHanded(true);
        m.setCommand(2);
        NBTTagCompound saved = new NBTTagCompound();
        m.writeEntityToNBT(saved);
        loaded.readEntityFromNBT(saved);
        check(
            "nbt_state",
            loaded.getCommand() == 2 && loaded.isSitting()
                && loaded.getVariant() == 3
                && loaded.isLeftHanded()
                && loaded.getMoistness() == 60000,
            "owner/gear/variant");
        EntityMantisShrimp child = (EntityMantisShrimp) m.createChild(m);
        check("child_wild_normal_variant", !child.isTamed() && child.getVariant() < 3, "not inherited white/owner");
        m.setCommand(0);
        combat();
        jobs();
        check(
            "eye_monotonic",
            EntityMantisShrimp.eyeStep(0, 1) == 1 && EntityMantisShrimp.eyeStep(10, -30) == 6
                && EntityMantisShrimp.eyeStep(Float.NaN, 4) == 4,
            "bounded finite servo");
        check(
            "habitat_not_generic_ocean",
            !MantisShrimpRegistry.habitat(net.minecraft.world.biome.BiomeGenBase.ocean),
            "not tagged hot");
        check("spawn_not_sand", !MantisShrimpRegistry.spawnBase(world, x, 179, z), "stone not coral/mud");
        check("rice_not_wheat_production", testRiceGate(), "fixture removed then restored");
    }

    private boolean testRiceGate() {
        MantisShrimpRegistry.unregisterRice(rice);
        boolean result = !MantisShrimpRegistry.rice(new ItemStack(Items.wheat));
        MantisShrimpRegistry.registerRice(rice);
        return result;
    }

    private void combat() {
        EntityMantisShrimp m = mob(-10, 0, true);
        EntityCow victim = add(new EntityCow(world), -9, 180, 0);
        RattlesnakeQaCommand.freeze(victim);
        victim.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(20);
        victim.setHealth(20);
        protectedVictim = victim;
        m.setAttackTarget(victim);
        m.punch();
        m.onLivingUpdate();
        m.onLivingUpdate();
        check("punch_windup", victim.getHealth() == 20 && m.punchProgress == 2, "two steps");
        m.onLivingUpdate();
        check("punch_third_damage", victim.getHealth() == 17 && victim.isBurning(), "3 damage + fire");
        check("punch_victim_resistance", victim.motionY >= .8, "victim zero resistance, not shrimp .1");
        m.onLivingUpdate();
        for (int i = 0; i < 8; i++) m.onLivingUpdate();
        check("punch_recovery", m.punchProgress == 0 && victim.getHealth() == 17, "one hit, .25/tick");
        victim.extinguish();
        victim.hurtResistantTime = 0;
        victim.motionX = victim.motionY = victim.motionZ = 0;
        victim.setPosition(m.posX + 1.8, m.posY, m.posZ);
        vetoHurt = true;
        m.punch();
        for (int i = 0; i < 4; i++) m.onLivingUpdate();
        vetoHurt = false;
        check(
            "canceled_hit_no_effects",
            victim.getHealth() == 17 && !victim.isBurning()
                && victim.motionX == 0
                && victim.motionY == 0
                && victim.motionZ == 0,
            "HP/fire/impulse unchanged: hp=" + victim.getHealth()
                + " fire="
                + victim.isBurning()
                + " motion="
                + victim.motionX
                + ","
                + victim.motionY
                + ","
                + victim.motionZ);
        for (int i = 0; i < 8; i++) m.onLivingUpdate();
        victim.hurtResistantTime = 0;
        world.setBlock(x - 9, 180, z, Blocks.stone);
        world.setBlock(x - 9, 181, z, Blocks.stone);
        victim.setPosition(x - 8, 180, z);
        m.punch();
        for (int i = 0; i < 4; i++) m.onLivingUpdate();
        check("wall_no_hit", victim.getHealth() == 17, "LOS");
        world.setBlockToAir(x - 9, 180, z);
        world.setBlockToAir(x - 9, 181, z);
        for (int i = 0; i < 8; i++) m.onLivingUpdate();
        victim.setPosition(m.posX + 1, m.posY, m.posZ);
        EntityCow other = add(new EntityCow(world), -11, 180, 0);
        RattlesnakeQaCommand.freeze(other);
        m.setAttackTarget(victim);
        m.punch();
        m.setAttackTarget(other);
        for (int i = 0; i < 4; i++) m.onLivingUpdate();
        check(
            "stable_windup_victim",
            victim.getHealth() == 14 && other.getHealth() == other.getMaxHealth(),
            "no retargeted punch");
        EntityMantisShrimp tank = mob(-10, -6, true);
        tank.attackEntityFrom(DamageSource.causeMobDamage(victim), 10);
        check(
            "modern_armor",
            Math.abs(tank.getHealth() - (20 - EntityAlligatorSnappingTurtle.armoredDamage(10, 8, 0))) < .001,
            "armor8 modern curve");
    }

    private void jobs() {
        EntityMantisShrimp dig = mob(0, -10, true);
        tame(dig);
        dig.setCommand(3);
        dig.setCurrentItemOrArmor(0, new ItemStack(Blocks.cobblestone));
        protectedMob = dig;
        ChunkCoordinates p = new ChunkCoordinates(x + 2, 180, z - 10);
        world.setBlock(p.posX, p.posY, p.posZ, Blocks.cobblestone);
        MantisShrimpGoals.Mine goal = new MantisShrimpGoals.Mine(dig);
        check("mine_acquires", goal.shouldExecute(), "matching sample");
        goal.startExecuting();
        dig.ticksExisted = 2;
        goal.updateTask();
        dig.onLivingUpdate();
        dig.ticksExisted = 4;
        goal.updateTask();
        dig.onLivingUpdate();
        check("mine_two_punches", world.getBlock(p.posX, p.posY, p.posZ) == Blocks.cobblestone, "not yet removed");
        dig.ticksExisted = 6;
        goal.updateTask();
        check(
            "mine_third_goal_tick",
            world.isAirBlock(p.posX, p.posY, p.posZ) && dig.getHeldItem().stackSize == 1,
            "drop/no sample cost");
        goal.resetTask();
        world.setBlock(p.posX, p.posY, p.posZ, Blocks.cobblestone);
        vetoBreak = true;
        check(
            "protected_mine",
            !MantisShrimpWork.mine(dig, p) && world.getBlock(p.posX, p.posY, p.posZ) == Blocks.cobblestone,
            "Forge break");
        vetoBreak = false;
        vetoDrop = true;
        check(
            "payout_denied_keeps_block",
            !MantisShrimpWork.mine(dig, p) && world.getBlock(p.posX, p.posY, p.posZ) == Blocks.cobblestone,
            "no destructive loss");
        vetoDrop = false;
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "false");
        check("griefing_mine", !MantisShrimpWork.mine(dig, p), "gamerule");
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "true");
        replace = true;
        check(
            "callback_replacement_preserved",
            !MantisShrimpWork.mine(dig, p) && world.getBlock(p.posX, p.posY, p.posZ) == Blocks.gold_block,
            "not overwritten after callback");
        replace = false;
        world.setBlock(p.posX, p.posY, p.posZ, Blocks.wool, 2, 3);
        dig.setCurrentItemOrArmor(0, new ItemStack(Blocks.wool, 1, 3));
        check(
            "mining_metadata",
            !MantisShrimpWork.matching(dig, p.posX, p.posY, p.posZ),
            "merged subtypes remain distinct");
        world.setBlock(p.posX, p.posY, p.posZ, Blocks.bedrock);
        dig.setCurrentItemOrArmor(0, new ItemStack(Blocks.bedrock));
        check("bedrock_rejected", !MantisShrimpWork.matching(dig, p.posX, p.posY, p.posZ), "hardness");
        world.setBlock(p.posX, p.posY, p.posZ, Blocks.chest);
        IInventory chest = (IInventory) world.getTileEntity(p.posX, p.posY, p.posZ);
        chest.setInventorySlotContents(0, new ItemStack(Items.diamond, 3));
        dig.setCurrentItemOrArmor(0, new ItemStack(Blocks.chest));
        vetoDrop = true;
        check(
            "container_denied_preserves_contents",
            !MantisShrimpWork.mine(dig, p) && chest.getStackInSlot(0).stackSize == 3,
            "escrow");
        vetoDrop = false;
        check(
            "container_success",
            MantisShrimpWork.mine(dig, p) && world.isAirBlock(p.posX, p.posY, p.posZ),
            "contents and block paid once");
        EntityMantisShrimp chef = mob(-10, 10, true);
        tame(chef);
        chef.setCurrentItemOrArmor(0, new ItemStack(Items.wheat, 3));
        protectedMob = chef;
        ChunkCoordinates stovePos = new ChunkCoordinates(x - 8, 180, z + 10);
        world.setBlock(stovePos.posX, stovePos.posY, stovePos.posZ, Blocks.furnace, 3, 3);
        TileEntityFurnace furnace = (TileEntityFurnace) world
            .getTileEntity(stovePos.posX, stovePos.posY, stovePos.posZ);
        furnace.setInventorySlotContents(0, new ItemStack(Items.stick, 2));
        MantisShrimpGoals.Cook riceGoal = new MantisShrimpGoals.Cook(chef);
        check("rice_goal_acquires", riceGoal.shouldExecute(), "native furnace synthetic rice");
        riceGoal.startExecuting();
        for (int i = 0; i < 200; i++) {
            riceGoal.updateTask();
            chef.onLivingUpdate();
        }
        check(
            "rice200_wait",
            chef.getHeldItem()
                .getItem() == Items.wheat && riceGoal.cookingTicks() == 200,
            "201st needed");
        riceGoal.updateTask();
        check(
            "rice201_converts_all",
            chef.getHeldItem()
                .getItem() == ModItems.SHRIMP_FRIED_RICE && chef.getHeldItem().stackSize == 3,
            "whole held stack");
        check(
            "furnace_lit",
            world.getBlock(stovePos.posX, stovePos.posY, stovePos.posZ) == Blocks.lit_furnace,
            "temporary heat");
        riceGoal.resetTask();
        check(
            "furnace_inventory_preserved",
            world.getTileEntity(stovePos.posX, stovePos.posY, stovePos.posZ) == furnace
                && furnace.getStackInSlot(0).stackSize == 2,
            "same tile and inventory");
        check(
            "furnace_restores_unlit",
            world.getBlock(stovePos.posX, stovePos.posY, stovePos.posZ) == Blocks.furnace,
            "stop");
        chef.setCurrentItemOrArmor(0, new ItemStack(Items.wheat, 2));
        vetoBreak = true;
        check(
            "protected_heat",
            MantisShrimpWork.heat(chef, stovePos) == null
                && world.getBlock(stovePos.posX, stovePos.posY, stovePos.posZ) == Blocks.furnace,
            "Forge protection");
        vetoBreak = false;
        MantisShrimpWork.Heat heat = MantisShrimpWork.heat(chef, stovePos);
        veto = MantisShrimpWorkEvent.Kind.COOK;
        check(
            "protected_cook_keeps_rice",
            !MantisShrimpWork.cook(chef, stovePos, heat) && chef.getHeldItem()
                .getItem() == Items.wheat,
            "cancel before consume");
        veto = null;
        furnace.furnaceBurnTime = 30;
        heat.close();
        check(
            "real_fuel_not_extinguished",
            world.getBlock(stovePos.posX, stovePos.posY, stovePos.posZ) == Blocks.lit_furnace,
            "new fuel owns heat");
        furnace.furnaceBurnTime = 0;
        net.minecraft.block.BlockFurnace
            .updateFurnaceBlockState(false, world, stovePos.posX, stovePos.posY, stovePos.posZ);
        EntityMantisShrimp secondChef = mob(-7, 12, true);
        secondChef.setCurrentItemOrArmor(0, new ItemStack(Items.wheat));
        MantisShrimpWork.Heat firstHeat = MantisShrimpWork.heat(chef, stovePos),
            secondHeat = MantisShrimpWork.heat(secondChef, stovePos);
        firstHeat.close();
        check(
            "shared_heat_kept",
            secondHeat.valid() && world.getBlock(stovePos.posX, stovePos.posY, stovePos.posZ) == Blocks.lit_furnace,
            "second cook retains lease");
        secondHeat.close();
        check(
            "last_heat_restores",
            world.getBlock(stovePos.posX, stovePos.posY, stovePos.posZ) == Blocks.furnace,
            "last lease restores initial state");
        MantisShrimpWork.Heat deathHeat = MantisShrimpWork.heat(secondChef, stovePos);
        secondChef.setDead();
        check(
            "death_releases_heat",
            !deathHeat.valid() && world.getBlock(stovePos.posX, stovePos.posY, stovePos.posZ) == Blocks.furnace,
            "no abandoned lit stove");
        for (net.minecraft.block.Block block : new net.minecraft.block.Block[] {
            ganymedes01.etfuturum.ModBlocks.SMOKER.get(), ganymedes01.etfuturum.ModBlocks.BLAST_FURNACE.get() }) {
            if (net.minecraft.block.Block.getIdFromBlock(block) <= 0) continue;
            world.setBlock(stovePos.posX, stovePos.posY, stovePos.posZ, block, 3, 3);
            net.minecraft.tileentity.TileEntity tile = world.getTileEntity(stovePos.posX, stovePos.posY, stovePos.posZ);
            ((IInventory) tile).setInventorySlotContents(0, new ItemStack(Items.diamond, 2));
            MantisShrimpWork.Heat optional = MantisShrimpWork.heat(chef, stovePos);
            check(
                "efr_heat_" + block.getUnlocalizedName(),
                optional != null && optional.valid()
                    && world.getTileEntity(stovePos.posX, stovePos.posY, stovePos.posZ) == tile,
                "exact native EFR tile");
            if (optional != null) optional.close();
            check(
                "efr_restore_" + block.getUnlocalizedName(),
                world.getBlock(stovePos.posX, stovePos.posY, stovePos.posZ) == block
                    && ((IInventory) tile).getStackInSlot(0).stackSize == 2,
                "state and inventory");
        }
        Predicate<net.minecraft.block.Block> qaCampfire = b -> b == Blocks.brick_block;
        MantisShrimpRegistry.registerCampfire(qaCampfire);
        try {
            ChunkCoordinates campfirePos = new ChunkCoordinates(x - 12, 180, z + 12);
            world.setBlock(campfirePos.posX, campfirePos.posY, campfirePos.posZ, Blocks.brick_block);
            MantisShrimpWork.Heat campfireHeat = MantisShrimpWork.heat(chef, campfirePos);
            check(
                "campfire_provider_no_replacement",
                campfireHeat != null && MantisShrimpWork.cook(chef, campfirePos, campfireHeat)
                    && world.getBlock(campfirePos.posX, campfirePos.posY, campfirePos.posZ) == Blocks.brick_block,
                "temporary exact synthetic provider, not installed campfire acceptance");
            if (campfireHeat != null) campfireHeat.close();
        } finally {
            MantisShrimpRegistry.unregisterCampfire(qaCampfire);
        }
        check(
            "campfire_provider_removed",
            !MantisShrimpRegistry.campfire(Blocks.brick_block),
            "no surrogate production heat");
        check(
            "rice_food",
            ((net.minecraft.item.ItemFood) ModItems.SHRIMP_FRIED_RICE)
                .func_150905_g(new ItemStack(ModItems.SHRIMP_FRIED_RICE)) == 12
                && !ModItems.SHRIMP_FRIED_RICE.hasContainerItem(),
            "12 and no bowl return");
        MantisShrimpGoals.Follow follow = new MantisShrimpGoals.Follow(chef);
        world.setBlock(x + 20, 180, z, Blocks.water);
        world.setBlock(x + 20, 181, z, Blocks.stone);
        check("teleport_water_volume", !follow.teleportable(x + 20, 180, z), "water is not sufficient clearance");
        world.setBlockToAir(x + 20, 181, z);
        chef.setMoistness(100);
        check("teleport_dry_moisture", !follow.teleportable(x + 22, 180, z), "2000 threshold");
        EntityMantisShrimp shellHunter = mob(-22, -6, true);
        ganymedes01.etfuturum.entities.EntityShulker shulker = add(
            new ganymedes01.etfuturum.entities.EntityShulker(world),
            -20,
            180,
            -6);
        RattlesnakeQaCommand.freeze(shulker);
        shulker.setHealth(.1F);
        long beforeShells = shells();
        shellHunter.setAttackTarget(shulker);
        shellHunter.punch();
        for (int i = 0; i < 3; i++) shellHunter.onLivingUpdate();
        check(
            "efr_shulker_shell",
            shulker.getHealth() <= 0 && shells() == beforeShells + 1,
            "actual accepted kill one shell");
    }

    private long shells() {
        long count = 0;
        for (Object o : world.loadedEntityList) if (o instanceof EntityItem && !((EntityItem) o).isDead) {
            ItemStack s = ((EntityItem) o).getEntityItem();
            if (s.getItem() == ganymedes01.etfuturum.ModItems.SHULKER_SHELL.get()) count += s.stackSize;
        }
        return count;
    }

    private void setupLive() {
        player.setSneaking(false);
        held(null);
        player.setPosition(x, 180, z);
        parentA = mob(-15, -15, false);
        parentB = mob(-13, -15, false);
        for (EntityMantisShrimp p : new EntityMantisShrimp[] { parentA, parentB }) {
            tame(p);
            p.setCurrentItemOrArmor(0, new ItemStack(Items.wheat));
            p.func_146082_f(null);
        }
        miner = mob(15, -18, false);
        tame(miner);
        miner.setCommand(3);
        miner.setCurrentItemOrArmor(0, new ItemStack(Blocks.cobblestone));
        mined = new ChunkCoordinates(x + 18, 180, z - 17);
        world.setBlock(mined.posX, mined.posY, mined.posZ, Blocks.cobblestone);
        cook = mob(15, 15, false);
        tame(cook);
        cook.setCurrentItemOrArmor(0, new ItemStack(Items.wheat, 2));
        stove = new ChunkCoordinates(x + 18, 180, z + 17);
        world.setBlock(stove.posX, stove.posY, stove.posZ, Blocks.furnace);
        for (int dx = -22; dx <= -5; dx++) for (int dz = 8; dz <= 24; dz++)
            for (int y = 180; y <= 183; y++) world.setBlock(x + dx, y, z + dz, Blocks.water, 0, 2);
        swimmer = mob(-4, 15, false);
        swimmer.getRNG()
            .setSeed(123);
        follower = mob(20, 0, false);
        tame(follower);
        follower.setCommand(1);
        hunter = mob(-17, 16, false);
        hunter.setPosition(x - 17, 182, z + 16);
        prey = add(new EntitySquid(world), -13, 182, 16);
        RattlesnakeQaCommand.freeze(prey);
        prey.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(30);
        prey.setHealth(30);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!active || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            sawMined |= world.isAirBlock(mined.posX, mined.posY, mined.posZ);
            sawCooked |= cook.getHeldItem() != null && cook.getHeldItem()
                .getItem() == ModItems.SHRIMP_FRIED_RICE;
            sawWater |= swimmer.isInWater();
            sawFollow |= follower.getDistanceSqToEntity(player) < 16;
            sawHunt |= prey.getHealth() < 30;
            for (Object o : world.loadedEntityList)
                if (o instanceof EntityMantisShrimp && ((EntityMantisShrimp) o).isChild()
                    && Math.abs(((Entity) o).posX - x) < 32
                    && Math.abs(((Entity) o).posZ - z) < 32) sawBaby = true;
            if (ticks % 100 == 0) MobRewind.LOG.info(
                "[MantisShrimpQA] TRACE tick={} mine={} cook={} water={} baby={} follow={} hunt={}",
                ticks,
                sawMined,
                sawCooked,
                sawWater,
                sawBaby,
                sawFollow,
                sawHunt);
            if (ticks >= 1000) {
                check("live_mining", sawMined, "native goal/path");
                check("live_cooking", sawCooked, "201 world ticks after arrival");
                check("live_water_seek", sawWater, "water path");
                check("live_breeding_priority", sawBaby, "held rice jobs cannot interrupt");
                check("live_owner_follow", sawFollow, "UUID follow/teleport");
                check("live_natural_prey", sawHunt, "target acquisition + swimming punch");
                finish();
            }
        } catch (Throwable error) {
            fail(error);
        }
    }

    @SubscribeEvent
    public void work(MantisShrimpWorkEvent e) {
        if (!active || e.shrimp != protectedMob) return;
        if (veto == e.kind) e.setCanceled(true);
        if (reenter && e.kind == MantisShrimpWorkEvent.Kind.RETURN_ITEM) protectedMob.interact(player);
        if (replace && e.kind == MantisShrimpWorkEvent.Kind.MINE)
            world.setBlock(e.position.posX, e.position.posY, e.position.posZ, Blocks.gold_block);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (active && vetoDrop && e.entity instanceof EntityItem) e.setCanceled(true);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && vetoHurt && e.entityLiving == protectedVictim) e.setCanceled(true);
    }

    @SubscribeEvent
    public void breaking(BlockEvent.BreakEvent e) {
        if (active && vetoBreak && e.world == world) e.setCanceled(true);
    }

    private void cleanup() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        if (world != null) for (Object o : new ArrayList<>(world.loadedEntityList))
            if ((o instanceof EntityItem || o instanceof net.minecraft.entity.item.EntityXPOrb
                || o instanceof EntityMantisShrimp) && Math.abs(((Entity) o).posX - x) < 35
                && Math.abs(((Entity) o).posZ - z) < 35) ((Entity) o).setDead();
    }

    private void fail(Throwable error) {
        failed++;
        MobRewind.LOG.error("[MantisShrimpQA] EXCEPTION", error);
        finish();
    }

    private void finish() {
        if (!active) return;
        active = false;
        veto = null;
        vetoDrop = vetoHurt = vetoBreak = replace = reenter = false;
        MobRewind.LOG.info("[MantisShrimpQA] SUMMARY passed={} failed={}", passed, failed);
        cleanup();
        if (player != null) world.playerEntities.remove(player);
        MantisShrimpRegistry.unregisterRice(rice);
        MobConfig.debugMantisShrimp = debug;
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", griefing);
        for (QaChunkLease lease : leases) lease.close();
        leases.clear();
    }
}

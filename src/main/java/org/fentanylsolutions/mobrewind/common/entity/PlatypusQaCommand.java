package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.platypus.PlatypusActionEvent;
import org.fentanylsolutions.mobrewind.api.platypus.PlatypusActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.platypus.PlatypusRegistry;
import org.fentanylsolutions.mobrewind.common.block.BlockPlatypusEgg;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.item.ItemPlatypusBucket;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.common.item.PlatypusRewards;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Isolated source-matched transactions and actual server-tick digging/mating/shoreline motion. */
public final class PlatypusQaCommand extends CommandBase {

    private WorldServer world;
    private int x, z, passed, failed, ticks, births, drops, liveDrops, firstDig = -1, lastDig = -1;
    private boolean active, live, vetoSpawn, vetoDrop, vetoHurt, mutate, reenter;
    private Kind veto;
    private FakePlayer player;
    private final List<Entity> owned = new ArrayList<>();
    private final List<QaChunkLease> leases = new ArrayList<>();
    private final List<Integer> rewardTicks = new ArrayList<>();
    private EntityPlatypus digger, parentA, parentB, breather, climber;
    private float lastYaw, maxYaw;
    private boolean pregnancy, laid, surfaced, reachedShore;
    private int liveBirthBaseline;
    private boolean vetoPlace;
    private int allowedSpawns = -1;
    private net.minecraft.tileentity.TileEntityDispenser replacedDispenser;

    @Override
    public String getCommandName() {
        return "mobrewind_platypusqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_platypusqa <start|status|cleanup>";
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
        String mode = args.length == 0 ? "status" : args[0];
        if (mode.equals("start")) {
            if (active) throw new CommandException("Platypus QA already active");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX + 5800;
            z = world.getSpawnPoint().posZ + 5800;
            passed = failed = ticks = births = drops = liveDrops = 0;
            firstDig = lastDig = -1;
            live = false;
            pregnancy = laid = surfaced = reachedShore = false;
            maxYaw = 0;
            rewardTicks.clear();
            active = true;
            try {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    QaChunkLease l = new QaChunkLease();
                    leases.add(l);
                    l.around(world, x + 64 * dx, z + 64 * dz);
                }
                for (int dx = -31; dx <= 31; dx++) for (int dz = -31; dz <= 31; dz++) for (int y = 179; y <= 185; y++) {
                    boolean wet = dx >= -27 && dx <= -3 && dz >= -20 && dz <= 20;
                    world.setBlock(
                        x + dx,
                        y,
                        z + dz,
                        y == 179 ? (wet ? Blocks.clay : Blocks.stone)
                            : Math.abs(dx) == 31 || Math.abs(dz) == 31 ? Blocks.glass
                                : wet && y <= 182 ? Blocks.water : Blocks.air,
                        0,
                        2);
                }
                immediate();
                setupLive();
            } catch (Throwable t) {
                error(t);
            }
        } else if (mode.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("PlatypusQA active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T entity, double dx, double y, double dz) {
        entity.setPosition(x + dx, y, z + dz);
        world.spawnEntityInWorld(entity);
        if (!owned.contains(entity)) owned.add(entity);
        return entity;
    }

    private EntityPlatypus frozen(double dx, double dz) {
        EntityPlatypus p = add(new EntityPlatypus(world), dx, 180, dz);
        p.setNoAI(true);
        return p;
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[PlatypusQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    private ItemStack held(ItemStack s) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, s);
        return s;
    }

    private void immediate() throws Exception {
        EntityPlatypus p = frozen(0, 0);
        check(
            "stats",
            p.getMaxHealth() == 10 && near(
                p.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue(),
                .2F)
                && p.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getAttributeValue() == 16,
            "source");
        check("adult_box", near(p.width, .8) && near(p.height, .5), ".8/.5");
        p.setGrowingAge(-24000);
        check("baby_box", near(p.width, .4) && near(p.height, .25), ".4/.25");
        p.setGrowingAge(0);
        check(
            "food_tags",
            p.isBreedingItem(new ItemStack(ModItems.LOBSTER_TAIL))
                && !p.isBreedingItem(new ItemStack(ModItems.COOKED_LOBSTER_TAIL))
                && PlatypusRegistry.isFood(new ItemStack(Items.fish))
                && PlatypusRegistry.isFood(new ItemStack(ModItems.MAGGOT))
                && !PlatypusRegistry.isFood(new ItemStack(Items.wheat)),
            "raw lobster breeding, other tempt foods");
        check(
            "habitats",
            PlatypusRegistry.isHabitat(net.minecraft.world.biome.BiomeGenBase.river)
                && !PlatypusRegistry.isHabitat(net.minecraft.world.biome.BiomeGenBase.frozenRiver)
                && !PlatypusRegistry.isHabitat(net.minecraft.world.biome.BiomeGenBase.swampland),
            "ice-free river only");
        check("initial_air", p.getAir() == 4800 && !p.isPushedByWater(), "4800/current immune");
        p.setAir(2);
        p.onEntityUpdate();
        check("air_refill", p.getAir() == 4800, "instant");
        check("initial_water_intent", p.shouldEnterWater() && !p.shouldLeaveWater(), "-1000");
        p.setSwimTimer(600);
        check("leave_boundary", !p.shouldLeaveWater(), "600");
        p.setSwimTimer(601);
        check("leave_after", p.shouldLeaveWater(), "601");
        p.setSensing(true);
        check("sensing_water_intent", p.shouldEnterWater() && !p.shouldLeaveWater(), "sensing");
        p.setHasEgg(true);
        check("egg_water_intent", !p.shouldEnterWater() && p.shouldLeaveWater(), "egg overrides");
        p.setHasEgg(false);
        p.setSensing(false);
        p.setCustomNameTag("Agent PeRrY");
        check("name_skin", p.isPerry(), "case insensitive");
        p.setCustomNameTag("Ordinary");
        check("ordinary_skin", !p.isPerry(), "name gated");
        player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "PlatypusQa")) {

            @Override
            public boolean isEntityInvulnerable() {
                return false;
            }
        };
        player.playerNetServerHandler = new NetHandlerPlayServer(
            MinecraftServer.getServer(),
            new NetworkManager(false),
            player);
        player.setPosition(x, 180, z + 1);
        world.playerEntities.add(player);
        java.lang.reflect.Field shield = net.minecraft.entity.player.EntityPlayerMP.class
            .getDeclaredField("field_147101_bU");
        shield.setAccessible(true);
        shield.setInt(player, 0);
        ItemStack s = held(new ItemStack(ModItems.FEDORA, 2));
        p.interact(player);
        check("fedora_equip", p.hasFedora() && s.stackSize == 1, "one hat");
        p.interact(player);
        check("fedora_once", s.stackSize == 1, "no second consumption");
        p.setFedora(false);
        veto = Kind.EQUIP;
        p.interact(player);
        veto = null;
        check("fedora_protected", !p.hasFedora() && s.stackSize == 1, "veto");
        p.setFedora(true);
        s = held(new ItemStack(Items.redstone, 2));
        p.interact(player);
        check("normal_charge", p.isSensing() && !p.superCharged && s.stackSize == 1, "one redstone");
        p.interact(player);
        check("charge_once", s.stackSize == 1, "already sensing");
        p.setSensing(false);
        s = held(new ItemStack(Blocks.redstone_block, 2));
        p.interact(player);
        check("supercharge", p.isSensing() && p.superCharged && s.stackSize == 1, "block");
        p.setSensing(false);
        veto = Kind.FEED;
        p.interact(player);
        veto = null;
        check("charge_veto", !p.isSensing() && s.stackSize == 1, "retained");
        mutate = true;
        p.interact(player);
        mutate = false;
        check("charge_mutation", !p.isSensing() && s.stackSize == 1, "fresh stack check");
        s = held(new ItemStack(Items.redstone, 2));
        reenter = true;
        p.interact(player);
        reenter = false;
        check("charge_reentrant", p.isSensing() && s.stackSize == 1, "one consumption");
        p.setSensing(false);
        player.capabilities.isCreativeMode = true;
        p.interact(player);
        player.capabilities.isCreativeMode = false;
        check("creative_charge", p.isSensing() && s.stackSize == 1, "free");
        p.beginSensing(true);
        p.setGrowingAge(-12000);
        p.setHasEgg(true);
        NBTTagCompound data = new NBTTagCompound();
        p.writeEntityToNBT(data);
        EntityPlatypus copy = new EntityPlatypus(world);
        copy.readEntityFromNBT(data);
        check(
            "save_flags",
            copy.superCharged && copy.isSensing()
                && copy.hasFedora()
                && copy.hasEgg()
                && copy.getGrowingAge() == -12000
                && copy.isNoAI(),
            "paid upgrade and exact state");
        data.setInteger("SwimTimer", Integer.MAX_VALUE);
        data.setInteger("DigTime", Integer.MAX_VALUE);
        data.setInteger("MaximumRewards", Integer.MIN_VALUE);
        copy.readEntityFromNBT(data);
        check(
            "bounded_nbt",
            copy.getSwimTimer() == 12000 && copy.getDigTime() == 99 && copy.getMaximumRewards() == 2,
            "bounded clocks");
        ItemStack bucket = p.saveToBucket();
        copy = new EntityPlatypus(world);
        copy.loadFromBucket(bucket);
        check(
            "bucket_persistence",
            copy.fromBucket() && copy.hasFedora()
                && copy.hasEgg()
                && copy.superCharged
                && copy.getGrowingAge() == -12000,
            "PlatypusData");
        p.setGrowingAge(0);
        p.setHasEgg(false);
        p.setSensing(false);
        EntityCow cow = add(new EntityCow(world), 0, 180, 2);
        RattlesnakeQaCommand.freeze(cow);
        p.hurtResistantTime = 0;
        p.attackEntityFrom(DamageSource.causeMobDamage(cow), 1);
        check(
            "direct_poison",
            cow.isPotionActive(Potion.poison) && cow.getActivePotionEffect(Potion.poison)
                .getDuration() == 100,
            "100ticks");
        cow.removePotionEffect(Potion.poison.id);
        p.hurtResistantTime = 0;
        vetoHurt = true;
        p.attackEntityFrom(DamageSource.causeMobDamage(cow), 1);
        vetoHurt = false;
        check(
            "hurt_veto",
            !cow.isPotionActive(Potion.poison) && p.hurtResistantTime == 0,
            "no retaliation or stale immunity");
        p.attackEntityFrom(DamageSource.causeMobDamage(cow), 1);
        check("hit_after_veto", cow.isPotionActive(Potion.poison), "next valid hit accepted");
        cow.removePotionEffect(Potion.poison.id);
        p.hurtResistantTime = 0;
        EntityArrow arrow = new EntityArrow(world, cow, 1);
        p.attackEntityFrom(DamageSource.causeArrowDamage(arrow, cow), 1);
        check("arrow_no_poison", !cow.isPotionActive(Potion.poison), "direct projectile entity");
        p.setHealth(10);
        p.hurtResistantTime = 0;
        veto = Kind.POISON;
        p.attackEntityFrom(DamageSource.causeMobDamage(cow), 1);
        veto = null;
        check("poison_veto", !cow.isPotionActive(Potion.poison), "claim hook");
        p.setHealth(10);
        int before = drops;
        p.dropEquipment(false, 0);
        check("fedora_drop", drops == before + 1, "source equipment payout");
        EntityItem food = add(new EntityItem(world, x, 180, z, new ItemStack(Blocks.redstone_block, 2)), 0, 180, 0);
        p.setSensing(false);
        check(
            "dropped_charge",
            p.eatDropped(food) && p.superCharged && food.getEntityItem().stackSize == 1,
            "one block");
        p.setSensing(false);
        p.func_146082_f(player);
        check(
            "breed_over_dropped",
            !p.eatDropped(food) && food.getEntityItem().stackSize == 1,
            "love beats dropped food");
        p.resetInLove();
        food.setDead();
        int normalClay = 0, normalMaggot = 0, superClay = 0, superMaggot = 0, superHat = 0;
        for (int i = 0; i < 27; i++) {
            ItemStack reward = PlatypusRewards.at(i, false, new Random(1));
            if (reward.getItem() == Items.clay_ball) normalClay++;
            else if (reward.getItem() == ModItems.MAGGOT) normalMaggot++;
        }
        for (int i = 0; i < 31; i++) {
            ItemStack reward = PlatypusRewards.at(i, true, new Random(i));
            if (reward.getItem() == Items.clay_ball) superClay++;
            else if (reward.getItem() == ModItems.MAGGOT) superMaggot++;
            else if (reward.getItem() == ModItems.FEDORA) superHat++;
        }
        check(
            "reward_weights",
            normalClay == 20 && normalMaggot == 7 && superClay == 20 && superMaggot == 10 && superHat == 1,
            "20:7 /20:10:1");
        EntityPlatypus dig = frozen(-15, 0);
        dig.setNoAI(false);
        dig.beginSensing(true);
        NBTTagCompound n = new NBTTagCompound();
        dig.writeEntityToNBT(n);
        n.setInteger("MaximumRewards", 3);
        dig.readEntityFromNBT(n);
        before = drops;
        for (int i = 0; i < 32; i++) dig.advanceDig(x - 15, 179, z);
        check("dig_not_early", drops == before, "32 evaluations");
        dig.advanceDig(x - 15, 179, z);
        check("dig_first", drops == before + 1, "33 evaluations");
        for (int i = 33; i < 100; i++) dig.advanceDig(x - 15, 179, z);
        check("dig_complete", drops == before + 3 && !dig.isSensing() && !dig.isDigging(), "100 evaluations/3items");
        check("clay_retained", world.getBlock(x - 15, 179, z) == Blocks.clay, "not mining");
        dig.beginSensing(true);
        dig.writeEntityToNBT(n);
        n.setInteger("MaximumRewards", 2);
        n.setInteger("DigTime", 49);
        dig.readEntityFromNBT(n);
        before = drops;
        vetoDrop = true;
        dig.advanceDig(x - 15, 179, z);
        vetoDrop = false;
        dig.writeEntityToNBT(n);
        check(
            "reward_spawn_veto",
            drops == before && dig.getDigTime() == 49 && n.hasKey("PendingReward", 10),
            "pending exact loot");
        copy = new EntityPlatypus(world);
        copy.readEntityFromNBT(n);
        copy.setPosition(x - 15, 180, z);
        before = drops;
        copy.advanceDig(x - 15, 179, z);
        check(
            "pending_after_reload",
            drops == before + 1 && copy.getDigTime() == 50 && copy.superCharged,
            "one preserved payout");
        dig.setDead();
        copy.setDead();
        eggChecks(p);
        bucketChecks(p);
        expandedChecks();
        armorChecks(cow);
        // The earlier animal has real knockback from retaliation tests. NoAI must not erase that physics.
        p = frozen(20, -5);
        p.onGround = true;
        p.setNoAI(false);
        p.getMoveHelper()
            .setMoveTo(p.posX + 10, p.posY, p.posZ, 1);
        p.getJumpHelper()
            .setJumping();
        p.setNoAI(true);
        double py = p.posY;
        p.onLivingUpdate();
        check(
            "noai_inputs",
            p.getNavigator()
                .noPath()
                && !p.getMoveHelper()
                    .isUpdating()
                && Math.abs(p.posY - py) < .01,
            "navigation/input/queued jump cleared");
        p.motionY = .2;
        p.onLivingUpdate();
        check("noai_physical_knockback", p.posY > py + .1, "brain suppression retains accepted physical impulses");
    }

    private void eggChecks(EntityPlatypus p) {
        p.setHasEgg(true);
        veto = Kind.LAY;
        boolean result = BlockPlatypusEgg.lay(p, x + 24, 180, z + 20, 3);
        veto = null;
        check("lay_veto", !result && p.hasEgg() && world.isAirBlock(x + 24, 180, z + 20), "retain pregnancy");
        result = BlockPlatypusEgg.lay(p, x + 24, 180, z + 20, 3);
        check(
            "lay_block",
            result && world.getBlock(x + 24, 180, z + 20) == ModBlocks.PLATYPUS_EGG
                && BlockPlatypusEgg.eggs(world.getBlockMetadata(x + 24, 180, z + 20)) == 3,
            "three eggs");
        p.setHasEgg(false);
        Random zero = new Random() {

            @Override
            public int nextInt(int bound) {
                return 0;
            }
        };
        for (int i = 0; i < 2; i++) ModBlocks.PLATYPUS_EGG.updateTick(world, x + 24, 180, z + 20, zero);
        check("egg_cracks", BlockPlatypusEgg.hatch(world.getBlockMetadata(x + 24, 180, z + 20)) == 2, "two stages");
        int before = births;
        vetoSpawn = true;
        ModBlocks.PLATYPUS_EGG.updateTick(world, x + 24, 180, z + 20, zero);
        vetoSpawn = false;
        check(
            "hatch_spawn_veto",
            births == before && BlockPlatypusEgg.eggs(world.getBlockMetadata(x + 24, 180, z + 20)) == 3,
            "retained eggs");
        ModBlocks.PLATYPUS_EGG.updateTick(world, x + 24, 180, z + 20, zero);
        check("hatch_three", births == before + 3 && world.isAirBlock(x + 24, 180, z + 20), "three unclipped babies");
        world.setBlock(x + 24, 180, z + 20, ModBlocks.PLATYPUS_EGG, BlockPlatypusEgg.metadata(0, 3), 3);
        check(
            "trample_exempt",
            !BlockPlatypusEgg.canTrample(world, p) && !BlockPlatypusEgg.canTrample(world, new EntityCrocodile(world)),
            "platypus/croc shared exemption");
        veto = Kind.TRAMPLE;
        boolean broken = ModBlocks.PLATYPUS_EGG.trample(world, x + 24, 180, z + 20, player, 1);
        veto = null;
        check(
            "trample_veto",
            !broken && BlockPlatypusEgg.eggs(world.getBlockMetadata(x + 24, 180, z + 20)) == 3,
            "claim");
        broken = ModBlocks.PLATYPUS_EGG.trample(world, x + 24, 180, z + 20, player, 1);
        check(
            "trample_one",
            broken && BlockPlatypusEgg.eggs(world.getBlockMetadata(x + 24, 180, z + 20)) == 2,
            "one egg");
        world.setBlockToAir(x + 24, 180, z + 20);
    }

    private void bucketChecks(EntityPlatypus p) {
        EntityPlatypus target = frozen(8, 8);
        target.setFedora(true);
        target.beginSensing(true);
        ItemStack water = held(new ItemStack(Items.water_bucket));
        veto = Kind.CAPTURE;
        boolean caught = target.interact(player);
        veto = null;
        check("capture_veto", !caught && !target.isDead && player.getHeldItem() == water, "retain both");
        caught = target.interact(player);
        check(
            "capture",
            caught && target.isDead
                && player.getHeldItem()
                    .getItem() == ModItems.PLATYPUS_BUCKET,
            "filled bucket");
        ItemStack bucket = player.getHeldItem();
        int before = births;
        ItemPlatypusBucket item = (ItemPlatypusBucket) ModItems.PLATYPUS_BUCKET;
        vetoSpawn = true;
        boolean released = item.empty(world, player, bucket, x + 12, 180, z + 12, 1);
        vetoSpawn = false;
        check(
            "release_spawn_veto",
            !released && births == before && world.isAirBlock(x + 12, 180, z + 12),
            "fluid rollback");
        veto = Kind.RELEASE;
        released = item.empty(world, player, bucket, x + 12, 180, z + 12, 1);
        veto = null;
        check("release_action_veto", !released && world.isAirBlock(x + 12, 180, z + 12), "protected");
        released = item.empty(world, player, bucket, x + 12, 180, z + 12, 1);
        check(
            "release",
            released && births == before + 1
                && world.getBlock(x + 12, 180, z + 12)
                    .getMaterial() == net.minecraft.block.material.Material.water,
            "water+mob");
        world.setBlockToAir(x + 12, 180, z + 12);
        target = frozen(9, 9);
        held(new ItemStack(Items.water_bucket));
        player.capabilities.isCreativeMode = true;
        caught = target.interact(player);
        player.capabilities.isCreativeMode = false;
        check(
            "creative_capture",
            caught && target.isDead
                && player.getHeldItem()
                    .getItem() == Items.water_bucket,
            "keeps water and awards filled bucket");
    }

    private void expandedChecks() {
        EntityPlatypus p = frozen(10, 4), other = frozen(12, 4);
        p.setNoAI(false);
        other.setNoAI(false);
        p.func_146082_f(player);
        other.func_146082_f(player);
        org.fentanylsolutions.mobrewind.common.entity.ai.PlatypusGoals.Mate mate = new org.fentanylsolutions.mobrewind.common.entity.ai.PlatypusGoals.Mate(
            p);
        check("mate_goal_ready", mate.shouldExecute(), "real goal pair selection");
        mate.startExecuting();
        p.ticksExisted = 60;
        veto = Kind.MATE;
        mate.updateTask();
        veto = null;
        check(
            "mate_veto",
            !p.hasEgg() && p.isInLove() && other.isInLove() && p.getGrowingAge() == 0,
            "retain breeding eligibility");
        int before = births;
        p.ticksExisted = 120;
        mate.updateTask();
        check(
            "mate_commit",
            p.hasEgg() && !other.hasEgg()
                && p.getGrowingAge() == 6000
                && other.getGrowingAge() == 6000
                && births == before,
            "one pregnancy, no live baby");
        vetoPlace = true;
        boolean placed = BlockPlatypusEgg.lay(p, x + 23, 180, z + 19, 2);
        vetoPlace = false;
        check(
            "lay_forge_place_veto",
            !placed && p.hasEgg() && world.isAirBlock(x + 23, 180, z + 19),
            "block snapshot rolled back");
        world.setBlock(x + 23, 180, z + 19, ModBlocks.PLATYPUS_EGG, BlockPlatypusEgg.metadata(2, 4), 3);
        Random zero = new Random() {

            @Override
            public int nextInt(int bound) {
                return 0;
            }
        };
        before = births;
        allowedSpawns = 1;
        ModBlocks.PLATYPUS_EGG.updateTick(world, x + 23, 180, z + 19, zero);
        allowedSpawns = -1;
        check(
            "partial_hatch_retains_rest",
            births == before + 1 && world.getBlock(x + 23, 180, z + 19) == ModBlocks.PLATYPUS_EGG
                && BlockPlatypusEgg.eggs(world.getBlockMetadata(x + 23, 180, z + 19)) == 3,
            "one accepted, three unspent");
        boolean babyHome = false;
        for (Entity e : owned) if (e instanceof EntityPlatypus) {
            EntityPlatypus baby = (EntityPlatypus) e;
            if (baby.isChild() && baby.getHomePosition().posX == x + 23)
                babyHome = baby.getGrowingAge() == -24000 && baby.func_110174_bM() == 20 && near(baby.width, .4);
        }
        check("hatch_home_and_growth", babyHome, "source age/home with real baby box");
        world.setBlockToAir(x + 23, 180, z + 19);
        world.setBlock(x + 25, 180, z + 17, ModBlocks.PLATYPUS_EGG, BlockPlatypusEgg.metadata(1, 2), 3);
        ItemStack egg = held(new ItemStack(ModBlocks.PLATYPUS_EGG, 3));
        vetoPlace = true;
        placed = ModBlocks.PLATYPUS_EGG.stackEgg(world, player, egg, x + 25, 180, z + 17, 1);
        vetoPlace = false;
        check(
            "egg_stack_place_veto",
            !placed && egg.stackSize == 3 && BlockPlatypusEgg.eggs(world.getBlockMetadata(x + 25, 180, z + 17)) == 2,
            "retain count and held stack");
        placed = ModBlocks.PLATYPUS_EGG.stackEgg(world, player, egg, x + 25, 180, z + 17, 1);
        check(
            "egg_stack_commit",
            placed && egg.stackSize == 2
                && BlockPlatypusEgg.eggs(world.getBlockMetadata(x + 25, 180, z + 17)) == 3
                && BlockPlatypusEgg.hatch(world.getBlockMetadata(x + 25, 180, z + 17)) == 1,
            "count grows without resetting cracks");
        world.setBlockToAir(x + 25, 180, z + 17);
        world.setBlock(x + 24, 180, z + 24, Blocks.dispenser, 2, 2);
        // BlockDispenser.onBlockAdded chooses a default direction, overriding setBlock's metadata.
        world.setBlockMetadataWithNotify(x + 24, 180, z + 24, 2, 2);
        net.minecraft.tileentity.TileEntityDispenser tile = (net.minecraft.tileentity.TileEntityDispenser) world
            .getTileEntity(x + 24, 180, z + 24);
        net.minecraft.dispenser.IBlockSource source = new net.minecraft.block.BlockSourceImpl(
            world,
            x + 24,
            180,
            z + 24);
        net.minecraft.dispenser.IBehaviorDispenseItem behavior = (net.minecraft.dispenser.IBehaviorDispenseItem) net.minecraft.block.BlockDispenser.dispenseBehaviorRegistry
            .getObject(ModItems.PLATYPUS_BUCKET);
        ItemStack bucket = new ItemStack(ModItems.PLATYPUS_BUCKET);
        tile.setInventorySlotContents(0, bucket);
        before = births;
        vetoSpawn = true;
        ItemStack result = behavior.dispense(source, bucket);
        vetoSpawn = false;
        check(
            "dispenser_spawn_veto",
            result == bucket && births == before && world.isAirBlock(x + 24, 180, z + 23),
            "bucket and fluid retained");
        replacedDispenser = tile;
        result = behavior.dispense(source, bucket);
        replacedDispenser = null;
        check(
            "dispenser_slot_replacement",
            result == tile.getStackInSlot(0) && result.getItem() == Items.diamond
                && births == before
                && world.isAirBlock(x + 24, 180, z + 23),
            "native caller retains hook replacement");
        tile.setInventorySlotContents(0, bucket);
        result = behavior.dispense(source, bucket);
        check(
            "dispenser_release",
            result.getItem() == Items.bucket && births == before + 1
                && world.getBlock(x + 24, 180, z + 23)
                    .getMaterial() == net.minecraft.block.material.Material.water,
            "actual dispatcher result=" + result
                + " births="
                + (births - before)
                + " facing="
                + source.getBlockMetadata());
        world.setBlockToAir(x + 24, 180, z + 23);
        world.setBlockToAir(x + 24, 180, z + 24);
    }

    private void armorChecks(EntityCow cow) {
        player.setHealth(20);
        player.setAbsorptionAmount(0);
        player.hurtResistantTime = 0;
        ItemStack hat = new ItemStack(ModItems.FEDORA);
        check(
            "fedora_stats",
            hat.getMaxDamage() == 130 && ((net.minecraft.item.ItemArmor) hat.getItem()).damageReduceAmount == 2
                && hat.getItem()
                    .getItemEnchantability() == 30,
            "measured source 130/2/30; live Forge enum extension");
        player.inventory.armorInventory[3] = hat;
        player.attackEntityFrom(DamageSource.causeMobDamage(cow), 10);
        check(
            "fedora_modern_armor",
            near(player.getHealth(), 20 - EntityAlligatorSnappingTurtle.armoredDamage(10, 2, .5F))
                && hat.getItemDamage() == 2,
            "post-armor actual damage/wear");
        player.setHealth(20);
        player.hurtResistantTime = 0;
        player.inventory.armorInventory[3] = new ItemStack(ModItems.SOMBRERO);
        player.attackEntityFrom(DamageSource.causeMobDamage(cow), 10);
        check(
            "sombrero_modern_armor",
            near(player.getHealth(), 20 - EntityAlligatorSnappingTurtle.armoredDamage(10, 2, .5F))
                && ModItems.SOMBRERO.getMaxDamage() == 182,
            "prior hat regression");
        player.inventory.armorInventory[3] = null;
        player.setHealth(20);
        player.hurtResistantTime = 0;
        cow.setHealth(10);
        cow.hurtResistantTime = 0;
        cow.setCurrentItemOrArmor(4, new ItemStack(ModItems.FEDORA));
        cow.attackEntityFrom(DamageSource.causeMobDamage(player), 5);
        check(
            "fedora_nonplayer_armor",
            near(cow.getHealth(), 10 - EntityAlligatorSnappingTurtle.armoredDamage(5, 2, .5F)),
            "living-base damage path");
        cow.setCurrentItemOrArmor(4, null);
        player.inventory.armorInventory[3] = new ItemStack(ModItems.FEDORA);
        player.inventory.armorInventory[1] = new ItemStack(ModItems.EMU_LEGGINGS);
        player.attackEntityFrom(DamageSource.causeMobDamage(cow), 10);
        check(
            "fedora_leggings_combined",
            near(player.getHealth(), 20 - EntityAlligatorSnappingTurtle.armoredDamage(10, 6, 1)),
            "additive toughness, no turtle bonuses");
        player.inventory.armorInventory[3] = null;
        player.inventory.armorInventory[1] = null;
        player.setHealth(20);
        player.hurtResistantTime = 0;
    }

    private void setupLive() {
        for (Entity e : new ArrayList<>(owned)) e.setDead();
        owned.clear();
        for (int i = 0; i < player.inventory.mainInventory.length; i++) player.inventory.mainInventory[i] = null;
        digger = add(new EntityPlatypus(world), -15, 180, 0);
        digger.setCustomNameTag("PlatypusTraceDigger");
        digger.beginSensing(true);
        lastYaw = digger.rotationYaw;
        parentA = add(new EntityPlatypus(world), 10, 180, -20);
        parentB = add(new EntityPlatypus(world), 14, 180, -20);
        player.setPosition(x + 12, 180, z - 18);
        held(new ItemStack(ModItems.LOBSTER_TAIL, 4));
        parentA.interact(player);
        parentB.interact(player);
        check(
            "live_feed_conditions",
            parentA.isInLove() && parentB.isInLove() && player.getHeldItem().stackSize == 2,
            "keeps holding tail");
        breather = add(new EntityPlatypus(world), -22, 180, 14);
        breather.setCustomNameTag("PlatypusTraceBreather");
        breather.setAir(100);
        climber = add(new EntityPlatypus(world), -4, 180, -14);
        climber.setCustomNameTag("PlatypusTraceShore");
        climber.setHasEgg(true);
        climber.rotationYaw = 90;
        liveBirthBaseline = births;
        live = true;
    }

    @SubscribeEvent
    public void joined(EntityJoinWorldEvent event) {
        if (!active || event.world != world || event.entity.getDistanceSq(x, 180, z) > 4096) return;
        if (event.entity instanceof EntityPlatypus) {
            if (vetoSpawn || allowedSpawns == 0) {
                event.setCanceled(true);
                return;
            }
            if (allowedSpawns > 0) allowedSpawns--;
            births++;
            owned.add(event.entity);
        }
        if (event.entity instanceof EntityItem) {
            if (vetoDrop) {
                event.setCanceled(true);
                return;
            }
            drops++;
            owned.add(event.entity);
            if (live && event.entity.posX < x - 3) {
                liveDrops++;
                rewardTicks.add(ticks);
            }
        }
    }

    @SubscribeEvent
    public void action(PlatypusActionEvent event) {
        if (!active || event.world != world) return;
        if (veto == event.kind) event.setCanceled(true);
        if (replacedDispenser != null && event.kind == Kind.RELEASE)
            replacedDispenser.setInventorySlotContents(0, new ItemStack(Items.diamond));
        if (mutate && event.kind == Kind.FEED && player != null) player.getHeldItem()
            .setStackDisplayName("Changed by QA hook");
        if (reenter && event.kind == Kind.FEED && event.actor instanceof EntityPlatypus)
            ((EntityPlatypus) event.actor).interact(player);
    }

    @SubscribeEvent
    public void place(net.minecraftforge.event.world.BlockEvent.PlaceEvent event) {
        if (active && vetoPlace && event.world == world) event.setCanceled(true);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent event) {
        if (active && event.entityLiving.worldObj == world && vetoHurt && owned.contains(event.entityLiving))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!active || !live || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            if (digger.isDigging()) {
                if (firstDig < 0) firstDig = ticks;
                lastDig = ticks;
            }
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(digger.rotationYaw - lastYaw)));
            lastYaw = digger.rotationYaw;
            pregnancy |= parentA.hasEgg() || parentB.hasEgg();
            surfaced |= breather.getAir() == 4800;
            reachedShore |= !climber.isInWater() && climber.onGround;
            for (int dx = 0; dx <= 29 && !laid; dx++) for (int dz = -29; dz <= -5 && !laid; dz++)
                laid = world.getBlock(x + dx, 180, z + dz) == ModBlocks.PLATYPUS_EGG;
            if (ticks >= 600) {
                check("live_dig_started", firstDig > 0, "first=" + firstDig);
                check(
                    "live_dig_finished",
                    firstDig > 0 && !digger.isSensing() && !digger.isDigging(),
                    "last=" + lastDig);
                check("live_rewards", liveDrops >= 2 && liveDrops <= 6, "count=" + liveDrops + " ticks=" + rewardTicks);
                check("live_yaw", maxYaw <= 10.01, "max=" + maxYaw);
                check("live_mate_eggs", pregnancy || laid, "pregnancy=" + pregnancy + " laid=" + laid);
                check("live_laid", laid, "source goals");
                check("live_no_instant_baby", births == liveBirthBaseline, "egg-only breeding");
                check("live_air_surface", surfaced && breather.getHealth() == 10, "surface before drowning");
                check(
                    "live_shore_return",
                    reachedShore && climber.getHealth() == 10,
                    "facing away initially; any dry shore, not just the eastern bank; pos=" + climber.posX
                        + ","
                        + climber.posY
                        + ","
                        + climber.posZ);
                check(
                    "live_survival",
                    digger.getHealth() == 10 && parentA.getHealth() == 10 && parentB.getHealth() == 10,
                    "unforced");
                finish();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[PlatypusQA] EXCEPTION", t);
        finish();
    }

    private void finish() {
        active = live = false;
        MobRewind.LOG.info("[PlatypusQA] SUMMARY passed={} failed={}", passed, failed);
        for (Entity e : new ArrayList<>(owned)) e.setDead();
        owned.clear();
        if (player != null && world != null) world.playerEntities.remove(player);
        player = null;
        for (QaChunkLease l : leases) l.close();
        leases.clear();
        veto = null;
        vetoSpawn = vetoDrop = vetoHurt = mutate = reenter = false;
        vetoPlace = false;
        allowedSpawns = -1;
        replacedDispenser = null;
    }
}

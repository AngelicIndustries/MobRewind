package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.crow.CrowRegistry;
import org.fentanylsolutions.mobrewind.api.crow.CrowTransferEvent;
import org.fentanylsolutions.mobrewind.common.entity.ai.CrowGoals;
import org.fentanylsolutions.mobrewind.common.entity.ai.CrowTransactions;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Native, unattended parity and protection fixtures. Test-owned entities and chunk tickets only. */
public final class CrowQaCommand extends CommandBase {

    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private final List<FakePlayer> players = new ArrayList<>();
    private WorldServer world;
    private int x, z, ticks, passed, failed;
    private boolean active, vetoHurt, vetoDrop, vetoCrop, replaceFrame;
    private CrowTransferEvent.Kind vetoTransfer;
    private EntityCrow protectedBird, cruise, followA, followB, eater, raider, sorter, parentA, parentB;
    private EntityItemFrame sortingFrame;
    private FakePlayer owner;
    private float yaw, maxYaw;
    private double startX, startZ, minY, maxY;
    private boolean sawTwo, sawFood, sawEat, sawCrop, sawDeposit, sawBaby;

    public String getCommandName() {
        return "mobrewind_crowqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_crowqa <start|status|cleanup>";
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
            sawTwo = sawFood = sawEat = sawCrop = sawDeposit = sawBaby = false;
            try {
                lease.around(world, x, z);
                for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++)
                    world.theChunkProviderServer.loadChunk((x >> 4) + dx, (z >> 4) + dz);
                for (int dx = -31; dx <= 31; dx++) for (int dz = -31; dz <= 31; dz++) for (int y = 179; y <= 202; y++)
                    world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.stone : Blocks.air, 0, 2);
                immediate();
                cleanup();
                setupLive();
                MobRewind.LOG.info("[CrowQA] LIVE_START");
            } catch (Throwable t) {
                fail(t);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[CrowQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        if (e instanceof EntityLiving) ((EntityLiving) e).func_110163_bv();
        world.spawnEntityInWorld(e);
        owned.add(e);
        return e;
    }

    private EntityCrow bird(double dx, double y, double dz, boolean frozen) {
        EntityCrow b = add(new EntityCrow(world), dx, y, dz);
        b.setCustomNameTag("CrowTraceQA");
        if (frozen) RattlesnakeQaCommand.freeze(b);
        return b;
    }

    private FakePlayer player() {
        FakePlayer p = new FakePlayer(
            world,
            new GameProfile(UUID.fromString("273c7868-c13c-492c-95aa-a63e348c2ed9"), "CrowQaOwner"));
        p.setPosition(x + 8.5, 180, z + .5);
        world.playerEntities.add(p);
        players.add(p);
        return p;
    }

    private void tame(EntityCrow b, FakePlayer p) {
        b.setTamed(true);
        b.func_152115_b(
            p.getUniqueID()
                .toString());
        b.setCommand(1);
    }

    private void clock(EntityCrow b, int tick, UUID thrower) {
        NBTTagCompound n = new NBTTagCompound();
        b.writeEntityToNBT(n);
        n.setInteger("CrowHeldTicks", tick);
        if (thrower != null) n.setString("CrowSeedThrower", thrower.toString());
        b.readEntityFromNBT(n);
    }

    private void reset(EntityCrow b) {
        b.setHealth(8);
        b.hurtResistantTime = 0;
        b.hurtTime = 0;
        b.motionX = b.motionY = b.motionZ = 0;
        b.setAttackTarget(null);
    }

    private EntityItem item(ItemStack stack, double dx, double y, double dz) {
        EntityItem item = add(new EntityItem(world, 0, 0, 0, stack), dx, y, dz);
        item.age = 50;
        item.delayBeforeCanPickup = 0;
        return item;
    }

    private void immediate() {
        EntityCrow b = bird(.5, 180, .5, true);
        owner = player();
        check(
            "attributes",
            b.getMaxHealth() == 8 && b.getEntityAttribute(SharedMonsterAttributes.followRange)
                .getBaseValue() == 16
                && b.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue() == 1
                && b.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue() == (double) .2F,
            "8/16/1/.2F");
        check("dimensions", b.width == .45F && b.height == .45F, "adult");
        b.setGrowingAge(-24000);
        b.setFlying(true);
        check(
            "baby_ground_half",
            !b.isFlying() && b.width == .225F && b.height == .225F && b.posX == x + .5,
            "child center and gravity");
        b.setGrowingAge(0);
        check("wild_no_breed", !b.isBreedingItem(new ItemStack(Items.pumpkin_seeds)), "requires tame");
        tame(b, owner);
        check(
            "tame_breed_exact",
            b.isBreedingItem(new ItemStack(Items.pumpkin_seeds)) && !b.isBreedingItem(new ItemStack(Items.wheat_seeds)),
            "pumpkin");
        check("wild_offspring", !((EntityCrow) b.createChild(b)).isTamed(), "source ownership");
        check(
            "food_tags",
            CrowRegistry.food(new ItemStack(Items.sugar)) && CrowRegistry.food(new ItemStack(Items.egg))
                && CrowRegistry.food(new ItemStack(Items.wheat_seeds))
                && !CrowRegistry.food(new ItemStack(Items.stick)),
            "exact native food");
        for (DamageSource s : new DamageSource[] { DamageSource.fall, DamageSource.inWall, DamageSource.cactus })
            check("immune_" + s.getDamageType(), !b.attackEntityFrom(s, 5) && b.getHealth() == 8, "immune");
        EntityCow cow = add(new EntityCow(world), 2.5, 180, .5);
        RattlesnakeQaCommand.freeze(cow);
        b.attackEntityFrom(DamageSource.causeMobDamage(cow), 7);
        check("mob_damage_reduction", b.getHealth() == 6, "(7+1)/4");
        reset(b);
        b.attackEntityFrom(DamageSource.causePlayerDamage(owner), 3);
        check("player_full_damage", b.getHealth() == 5, "3");
        reset(b);
        b.setTamed(false);
        b.setCommand(0);
        b.setCurrentItemOrArmor(0, new ItemStack(Items.apple));
        b.setHealth(1);
        clock(b, 59, null);
        b.onLivingUpdate();
        check("wait_60", b.getHeldItem() != null && b.getHealth() == 1, "not eaten");
        b.onLivingUpdate();
        check("eat_61_heal4", b.getHeldItem() == null && b.getHealth() == 5, "native tick");
        tame(b, owner);
        reset(b);
        b.setCurrentItemOrArmor(0, new ItemStack(Items.apple));
        clock(b, 60, null);
        b.onLivingUpdate();
        check("full_tame_keeps_food", b.getHeldItem() != null, "sorting");
        b.setCurrentItemOrArmor(0, new ItemStack(Items.pumpkin_seeds));
        b.setTamed(false);
        clock(b, 42, owner.getUniqueID());
        NBTTagCompound saved = new NBTTagCompound();
        b.writeEntityToNBT(saved);
        EntityCrow restored = bird(8.5, 180, 8.5, true);
        restored.readEntityFromNBT(saved);
        check(
            "food_timer_thrower_saved",
            restored.getHeldTicks() == 42 && saved.getString("CrowSeedThrower")
                .equals(
                    owner.getUniqueID()
                        .toString()),
            "persistent transaction");
        restored.getRNG()
            .setSeed(4096);
        boolean tamed = false;
        for (int i = 0; i < 40 && !tamed; i++) {
            restored.setCurrentItemOrArmor(0, new ItemStack(Items.pumpkin_seeds));
            clock(restored, 60, owner.getUniqueID());
            restored.consumeHeld();
            tamed = restored.isTamed();
        }
        check(
            "taming_owner",
            tamed && restored.isOwner(owner) && restored.getCommand() == 1,
            ".3 repeated seeded trials");
        b.setCurrentItemOrArmor(0, null);
        tame(b, owner);
        b.setCommand(0);
        owner.inventory.setInventorySlotContents(0, new ItemStack(Items.apple, 2));
        owner.capabilities.isCreativeMode = true;
        b.interact(owner);
        check(
            "creative_no_consume",
            owner.getHeldItem().stackSize == 2 && b.getHeldItem() != null && b.getCommand() == 1,
            "fixed source shrink");
        b.setCurrentItemOrArmor(0, null);
        owner.inventory.setInventorySlotContents(0, null);
        owner.capabilities.isCreativeMode = false;
        for (int i = 0; i < 4; i++) {
            int previous = b.getCommand();
            b.interact(owner);
            check("command_cycle_" + i, b.getCommand() == (previous + 1) % 4, "command=" + b.getCommand());
        }
        b.setCommand(0);
        b.setPosition(x + .5, 180, z + .5);
        b.onGround = true;
        b.setHealth(4);
        world.setBlock(x, 179, z, Blocks.hay_block, 0, 3);
        clock(b, 0, null);
        b.onLivingUpdate();
        check(
            "hay_home_heal",
            b.getHealth() == 5 && new ChunkCoordinates(x, 179, z).equals(b.getPerchPos()),
            "source50tick interval");
        b.setCommand(3);
        world.setBlock(x, 179, z, Blocks.stone, 0, 3);
        clock(b, 0, null);
        b.onLivingUpdate();
        check(
            "lost_home_sits",
            b.getCommand() == 2 && b.getPerchPos() == null && b.isSitting(),
            "fixed unreachable source branch");
        b.setCommand(1);
        b.setPosition(owner.posX + .6, owner.posY + .4, owner.posZ);
        check("shoulder_one", b.attachShoulder(owner) && b.isOnShoulder(), "server attachment");
        EntityCrow second = bird(8.5, 180.4, 1, true), third = bird(8, 180.4, 1, true);
        tame(second, owner);
        tame(third, owner);
        check(
            "shoulder_two",
            second.attachShoulder(owner) && second.getShoulderSlot() != b.getShoulderSlot(),
            "separate slots");
        check("third_refused", !third.attachShoulder(owner) && !third.isOnShoulder(), "capacity2");
        b.onLivingUpdate();
        check(
            "shoulder_offsets",
            Math.abs(b.posY - owner.posY - 1.45) < 1E-7
                && Math.abs(Math.sqrt(Math.pow(b.posX - owner.posX, 2) + Math.pow(b.posZ - owner.posZ, 2)) - .43)
                    < 1E-6,
            "source radius/height");
        protectedBird = b;
        vetoHurt = true;
        b.setCurrentItemOrArmor(0, new ItemStack(Items.stick));
        float hp = b.getHealth();
        b.attackEntityFrom(DamageSource.causeMobDamage(cow), 7);
        check(
            "veto_keeps_shoulder_item",
            b.isOnShoulder() && b.getHeldItem() != null && b.getHealth() == hp && b.motionX == 0,
            "accepted delta gate");
        vetoHurt = false;
        owner.setSneaking(true);
        b.onLivingUpdate();
        second.onLivingUpdate();
        check("sneak_detaches_both", !b.isOnShoulder() && !second.isOnShoulder(), "zero incoming packet authority");
        owner.setSneaking(false);
        b.setPosition(x + .5, 180, z + .5);
        b.setCommand(2);
        reset(b);
        vetoHurt = true;
        b.attackEntityFrom(DamageSource.generic, 3);
        check("veto_keeps_sit", b.isSitting() && b.getHealth() == 8, "no unsit");
        vetoHurt = false;
        reset(b);
        vetoDrop = true;
        b.attackEntityFrom(DamageSource.generic, 3);
        check("protected_drop_retains", !b.isSitting() && b.getHeldItem() != null, "drop spawn veto");
        vetoDrop = false;
        b.setCommand(0);
        b.setCurrentItemOrArmor(0, null);
        b.setTamed(false);
        b.setPosition(x + .5, 180, z + .5);
        EntityItem food = item(new ItemStack(Items.pumpkin_seeds, 2), .7, 180, .5);
        food.func_145799_b(owner.getCommandSenderName());
        protectedBird = b;
        vetoTransfer = CrowTransferEvent.Kind.PICKUP;
        check(
            "pickup_veto",
            !b.takeDroppedItem(food) && food.getEntityItem().stackSize == 2 && b.getHeldItem() == null,
            "no shrink");
        vetoTransfer = null;
        check(
            "pickup_one",
            b.takeDroppedItem(food) && food.getEntityItem().stackSize == 1 && b.getHeldItem().stackSize == 1,
            "one");
        b.setHealth(1);
        vetoTransfer = CrowTransferEvent.Kind.EAT;
        check("eat_veto", !b.consumeHeld() && b.getHealth() == 1 && b.getHeldItem() != null, "no heal or seed loss");
        vetoTransfer = null;
        b.setCurrentItemOrArmor(0, new ItemStack(Items.mushroom_stew));
        vetoDrop = true;
        check(
            "container_veto",
            !b.consumeHeld() && b.getHeldItem()
                .getItem() == Items.mushroom_stew && b.getHealth() == 1,
            "bowl protected");
        vetoDrop = false;
        check("container_commit", b.consumeHeld() && b.getHeldItem() == null && b.getHealth() == 5, "bowl + heal4");
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")
            && ganymedes01.etfuturum.ModBlocks.BEETROOTS.isEnabled()) {
            check(
                "efr_beetroot_seed_food",
                CrowRegistry.food(ganymedes01.etfuturum.ModItems.BEETROOT_SEEDS.newItemStack()),
                "installed exact seed");
            world.setBlock(x + 25, 179, z, Blocks.farmland, 7, 3);
            world.setBlock(x + 25, 180, z, ganymedes01.etfuturum.ModBlocks.BEETROOTS.get(), 7, 3);
            CrowRegistry.Crop beetroot = CrowRegistry.crop(world, x + 25, 180, z);
            check(
                "efr_beetroot_visual_age",
                beetroot != null && beetroot.peckMetadata(world, x + 25, 180, z) == 4,
                "four-stage source maps to EFR 0/2/4/7");
        }
        EntityCrow doomed = bird(-10.5, 180, .5, true);
        int oldDiamonds = 0;
        for (Object o : world.getEntitiesWithinAABB(EntityItem.class, doomed.boundingBox.expand(2, 2, 2))) {
            EntityItem drop = (EntityItem) o;
            if (drop.getEntityItem()
                .getItem() == Items.diamond) oldDiamonds += drop.getEntityItem().stackSize;
        }
        doomed.setCurrentItemOrArmor(0, new ItemStack(Items.diamond));
        doomed.attackEntityFrom(DamageSource.generic, 100);
        int diamonds = 0;
        for (Object o : world.getEntitiesWithinAABB(EntityItem.class, doomed.boundingBox.expand(2, 2, 2))) {
            EntityItem drop = (EntityItem) o;
            if (drop.getEntityItem()
                .getItem() == Items.diamond) diamonds += drop.getEntityItem().stackSize;
        }
        check(
            "lethal_hit_single_spill",
            diamonds - oldDiamonds == 1 && doomed.getHeldItem() == null,
            "new diamonds=" + (diamonds - oldDiamonds));
        b.setTamed(true);
        b.setCommand(3);
        b.setPosition(x + .5, 180, z + 4);
        b.setCurrentItemOrArmor(0, new ItemStack(Items.stick, 2));
        world.setBlock(x, 180, z + 5, Blocks.chest, 0, 3);
        sortingFrame = add(new EntityItemFrame(world, x, 180, z + 5, 2), .5, 180.5, 4.9375);
        sortingFrame.setDirection(2);
        sortingFrame.setDisplayedItem(new ItemStack(Items.stick));
        TileEntityChest chest = (TileEntityChest) world.getTileEntity(x, 180, z + 5);
        check(
            "frame_native_backing",
            CrowTransactions.backing(sortingFrame)
                .equals(new ChunkCoordinates(x, 180, z + 5)) && CrowTransactions.frameSide(2) == 2,
            "legacy support coords");
        vetoTransfer = CrowTransferEvent.Kind.DEPOSIT;
        check(
            "deposit_veto",
            CrowTransactions.deposit(b, sortingFrame) == 0 && b.getHeldItem().stackSize == 2
                && chest.getStackInSlot(0) == null,
            "retains");
        vetoTransfer = null;
        replaceFrame = true;
        check(
            "changed_filter_rejected",
            CrowTransactions.deposit(b, sortingFrame) == 0 && b.getHeldItem().stackSize == 2,
            "event replaced frame item");
        replaceFrame = false;
        sortingFrame.setDisplayedItem(new ItemStack(Items.stick));
        check(
            "deposit_two",
            CrowTransactions.deposit(b, sortingFrame) == 2 && b.getHeldItem() == null
                && chest.getStackInSlot(0).stackSize == 2,
            "native chest");
        for (int i = 0; i < chest.getSizeInventory(); i++)
            chest.setInventorySlotContents(i, new ItemStack(Items.stick, 64));
        b.setCurrentItemOrArmor(0, new ItemStack(Items.stick, 3));
        check(
            "full_inventory",
            !CrowTransactions.accepts(b, sortingFrame) && CrowTransactions.deposit(b, sortingFrame) == 0
                && b.getHeldItem().stackSize == 3,
            "no item loss");
        chest.setInventorySlotContents(0, new ItemStack(Items.stick, 63));
        check(
            "partial_inventory",
            CrowTransactions.deposit(b, sortingFrame) == 1 && b.getHeldItem().stackSize == 2
                && chest.getStackInSlot(0).stackSize == 64,
            "only accepted count");
        SidedChest sided = new SidedChest();
        world.setTileEntity(x, 180, z + 5, sided);
        sided.side = 3;
        check("wrong_face_refused", !CrowTransactions.accepts(b, sortingFrame), "north frame cannot insert south");
        sided.side = 2;
        check(
            "correct_sided_slot",
            CrowTransactions.deposit(b, sortingFrame) == 2 && sided.getStackInSlot(4).stackSize == 2
                && sided.getStackInSlot(0) == null,
            "outward north slot4");
        sided.setInventorySlotContents(4, null);
        sided.acceptLimit = 1;
        b.setCurrentItemOrArmor(0, new ItemStack(Items.stick, 3));
        check(
            "inventory_actual_acceptance",
            CrowTransactions.deposit(b, sortingFrame) == 1 && sided.getStackInSlot(4).stackSize == 1
                && b.getHeldItem().stackSize == 2,
            "setter clamps insertion");
        b.setCommand(0);
        b.setTamed(false);
        b.setCurrentItemOrArmor(0, null);
        b.setPosition(x + .5, 180, z - .2);
        ChunkCoordinates crop = new ChunkCoordinates(x, 180, z - 1);
        world.setBlock(x, 179, z - 1, Blocks.farmland, 7, 3);
        world.setBlock(x, 180, z - 1, Blocks.wheat, 7, 3);
        vetoCrop = true;
        check(
            "crop_break_veto",
            !CrowTransactions.peckCrop(b, crop) && world.getBlockMetadata(x, 180, z - 1) == 7,
            "Forge BreakEvent");
        vetoCrop = false;
        String grief = world.getGameRules()
            .getGameRuleStringValue("mobGriefing");
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "false");
        check(
            "crop_game_rule",
            !CrowTransactions.peckCrop(b, crop) && world.getBlockMetadata(x, 180, z - 1) == 7,
            "disabled");
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", grief);
        check(
            "crop_age_decrement",
            CrowTransactions.peckCrop(b, crop) && world.getBlockMetadata(x, 180, z - 1) == 6,
            "7 to6");
        world.setBlockMetadataWithNotify(x, 180, z - 1, 0, 3);
        vetoDrop = true;
        check(
            "crop_drop_veto",
            !CrowTransactions.peckCrop(b, crop) && world.getBlock(x, 180, z - 1) == Blocks.wheat,
            "seed drop veto");
        vetoDrop = false;
        check(
            "crop_age_zero",
            CrowTransactions.peckCrop(b, crop) && world.isAirBlock(x, 180, z - 1),
            "destroy with drops");
        b.setPosition(x + .5, 184, z + .5);
        b.setFlying(true);
        b.motionX = b.motionY = b.motionZ = 0;
        b.getMoveHelper()
            .setMoveTo(b.posX + 10, b.posY, b.posZ, 1);
        b.getMoveHelper()
            .onUpdateMoveHelper();
        check("source_acceleration", Math.abs(b.motionX - .035) < 1E-9 && b.motionY == 0, "normalized .7*.05");
        b.stopMoving();
        b.motionX = .2;
        b.motionY = .1;
        b.motionZ = .3;
        b.moveEntityWithHeading(0, 0);
        check("native_drag", Math.abs(b.motionX - .182) < 1E-6 && Math.abs(b.motionY - .098) < 1E-6, ".91XZ .98Y");
        b.motionX = .4;
        b.motionY = .2;
        b.motionZ = -.1;
        b.getMoveHelper()
            .setMoveTo(b.posX + .2, b.posY, b.posZ, 1);
        b.getMoveHelper()
            .onUpdateMoveHelper();
        check(
            "arrival_half",
            Math.abs(b.motionX - .2) < 1E-9 && Math.abs(b.motionY - .1) < 1E-9,
            "average .45 arrival");
        Vec3 landing = CrowGoals.grounding(b, b.posX, b.posZ);
        check(
            "supported_landing",
            landing != null && landing.yCoord >= 180
                && CrowGoals.clearPosition(b, landing.xCoord, landing.yCoord, landing.zCoord),
            "above support");
        b.setFlying(false);
        b.setPosition(x + .5, 180, z + .5);
        cow.setPosition(x + 1.5, 180, z + .5);
        cow.setHealth(10);
        cow.hurtResistantTime = 0;
        check("attributed_melee", b.peckVictim(cow) && cow.getHealth() == 9 && cow.getAITarget() == b, "normal1 owner");
        EntityZombie zombie = add(new EntityZombie(world), 1.5, 180, .5);
        RattlesnakeQaCommand.freeze(zombie);
        zombie.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(20);
        zombie.setHealth(20);
        zombie.setCurrentItemOrArmor(1, null);
        check("undead_melee", b.peckVictim(zombie) && zombie.getHealth() < 17, "4 before intrinsic armor");
        tame(b, owner);
        check("owner_ally", !b.validVictim(owner) && !b.validVictim(second), "owner and same-owner tame");
        check(
            "scatter_tag",
            CrowRegistry.feared(new EntitySnowLeopard(world)) && !CrowRegistry.feared(cow),
            "exact strong neutral tag");
        owner.capabilities.isCreativeMode = true;
        check("creative_not_scatter", !CrowRegistry.feared(owner), "creative exempt");
        owner.capabilities.isCreativeMode = false;
        check("native_pumpkin", CrowRegistry.pumpkin(world, x, 179, z) == false, "hay not fear");
        world.setBlock(x - 2, 180, z, Blocks.pumpkin, 0, 3);
        check("carved_legacy_pumpkin", CrowRegistry.pumpkin(world, x - 2, 180, z), "legacy pumpkin carved");
        world.setBlockToAir(x - 2, 180, z);
    }

    public static final class SidedChest extends TileEntityChest implements ISidedInventory {

        int side;
        int acceptLimit = 64;

        @Override
        public void setInventorySlotContents(int slot, ItemStack stack) {
            if (stack != null) {
                stack = stack.copy();
                stack.stackSize = Math.min(stack.stackSize, acceptLimit);
            }
            super.setInventorySlotContents(slot, stack);
        }

        public int[] getAccessibleSlotsFromSide(int s) {
            return s == side ? new int[] { 4 } : new int[0];
        }

        public boolean canInsertItem(int slot, ItemStack stack, int s) {
            return slot == 4 && s == side;
        }

        public boolean canExtractItem(int slot, ItemStack stack, int s) {
            return false;
        }
    }

    private void setupLive() {
        owner = player();
        owner.setPosition(x - 18.5, 180, z - 18.5);
        parentA = bird(8.5, 180, 3.5, false);
        parentB = bird(10.5, 180, 3.5, false);
        tame(parentA, owner);
        tame(parentB, owner);
        parentA.setCommand(0);
        parentB.setCommand(0);
        parentA.func_146082_f(owner);
        parentB.func_146082_f(owner);
        item(new ItemStack(Items.apple, 8), 9.5, 180, 3.5);
        cruise = bird(14.5, 184, 14.5, true);
        cruise.tasks.addTask(1, new CrowGoals.Idle(cruise));
        cruise.setFlying(true);
        cruise.getRNG()
            .setSeed(42);
        yaw = cruise.rotationYaw;
        maxYaw = 0;
        startX = cruise.posX;
        startZ = cruise.posZ;
        minY = maxY = cruise.posY;
        followA = bird(-24.5, 180, -18.5, false);
        followB = bird(-18.5, 180, -24.5, false);
        tame(followA, owner);
        tame(followB, owner);
        followA.getRNG()
            .setSeed(4);
        followB.getRNG()
            .setSeed(9);
        eater = bird(-18.5, 180, 18.5, true);
        eater.tasks.addTask(1, new CrowGoals.Food(eater));
        eater.setHealth(1);
        EntityItem food = item(new ItemStack(Items.apple), -16.5, 180, 18.5);
        food.func_145799_b(owner.getCommandSenderName());
        raider = bird(18.5, 180, -18.5, true);
        raider.tasks.addTask(1, new CrowGoals.Crops(raider));
        raider.getRNG()
            .setSeed(13);
        world.setBlock(x + 15, 179, z - 18, Blocks.farmland, 7, 3);
        world.setBlock(x + 15, 180, z - 18, Blocks.wheat, 7, 3);
        sorter = bird(-6.5, 180, 15.5, true);
        tame(sorter, owner);
        sorter.setCommand(3);
        sorter.setCurrentItemOrArmor(0, new ItemStack(Items.stick));
        sorter.tasks.addTask(1, new CrowGoals.Deposit(sorter));
        world.setBlock(x - 4, 180, z + 15, Blocks.chest, 0, 3);
        sortingFrame = new EntityItemFrame(world, x - 4, 180, z + 15, 1);
        sortingFrame.setDisplayedItem(new ItemStack(Items.stick));
        world.spawnEntityInWorld(sortingFrame);
        owned.add(sortingFrame);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!active || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            for (Object o : world.getEntitiesWithinAABB(EntityCrow.class, parentA.boundingBox.expand(12, 4, 12))) {
                EntityCrow child = (EntityCrow) o;
                if (child.isChild() && !owned.contains(child)) {
                    sawBaby = true;
                    owned.add(child);
                }
            }
            minY = Math.min(minY, cruise.posY);
            maxY = Math.max(maxY, cruise.posY);
            if (cruise.isFlying())
                maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(cruise.rotationYaw - yaw)));
            yaw = cruise.rotationYaw;
            sawTwo |= followA.isOnShoulder() && followB.isOnShoulder();
            sawFood |= eater.getHeldItem() != null;
            sawEat |= sawFood && eater.getHeldItem() == null && eater.getHealth() == 5;
            sawCrop |= world.getBlock(x + 15, 180, z - 18) == Blocks.wheat
                && world.getBlockMetadata(x + 15, 180, z - 18) < 7;
            TileEntityChest chest = (TileEntityChest) world.getTileEntity(x - 4, 180, z + 15);
            sawDeposit |= sorter.getHeldItem() == null && chest.getStackInSlot(0) != null;
            for (EntityCrow b : new EntityCrow[] { cruise, followA, followB, eater, raider, sorter }) {
                int moves = 0;
                for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry entry : ((AccessorEntityAITasks) (Object) b.tasks)
                    .mobrewind$getExecutingTaskEntries()) if ((entry.action.getMutexBits() & 1) != 0) moves++;
                if (moves > 1) check("exclusive_move", false, "id=" + b.getEntityId());
            }
            if (ticks % 100 == 0) MobRewind.LOG.info(
                "[CrowQA] LIVE tick={} flight={},{},{} yawDelta={} shoulders={} food={} eat={} crop={} deposit={}",
                ticks,
                cruise.posX,
                cruise.posY,
                cruise.posZ,
                maxYaw,
                sawTwo,
                sawFood,
                sawEat,
                sawCrop,
                sawDeposit);
            if (ticks == 850) {
                check(
                    "live_flight",
                    cruise.getDistanceSq(startX, 184, startZ) > 4 && Double.isFinite(minY)
                        && minY > 1
                        && cruise.getHealth() == 8,
                    "height=" + minY + ".." + maxY);
                check("live_air_yaw", maxYaw <= 10.01, "max=" + maxYaw);
                check("live_two_shoulders", sawTwo, "owner followed and boarded twice");
                check("live_pickup_eat", sawFood && sawEat, "real dropped apple sequence");
                check("live_crop", sawCrop, "201 goal ticks circle then peck");
                check("live_deposit", sawDeposit, "actual MOVE and chest transfer");
                check("live_breeding_over_food", sawBaby, "native child despite nearby dropped food");
                finish();
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    @SubscribeEvent
    public void transfer(CrowTransferEvent e) {
        if (!active) return;
        if (e.entityLiving == protectedBird && e.kind == vetoTransfer) e.setCanceled(true);
        if (replaceFrame && e.kind == CrowTransferEvent.Kind.DEPOSIT && e.target instanceof EntityItemFrame)
            ((EntityItemFrame) e.target).setDisplayedItem(new ItemStack(Items.apple));
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && vetoHurt && e.entityLiving == protectedBird) e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (active && vetoDrop && e.entity instanceof EntityItem) e.setCanceled(true);
        else if (active && e.world == world
            && (e.entity instanceof EntityItem || e.entity instanceof net.minecraft.entity.item.EntityXPOrb)
            && Math.abs(e.entity.posX - x) < 32
            && Math.abs(e.entity.posZ - z) < 32
            && e.entity.posY >= 179
            && e.entity.posY <= 203
            && !owned.contains(e.entity)) owned.add(e.entity);
    }

    @SubscribeEvent
    public void block(BlockEvent.BreakEvent e) {
        if (active && vetoCrop && e.world == world) e.setCanceled(true);
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[CrowQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void cleanup() {
        if (world != null && world.getTileEntity(x, 180, z + 5) instanceof SidedChest)
            world.setTileEntity(x, 180, z + 5, new TileEntityChest());
        vetoHurt = vetoDrop = vetoCrop = replaceFrame = false;
        vetoTransfer = null;
        protectedBird = null;
        for (Entity e : owned) if (!e.isDead) e.setDead();
        owned.clear();
        for (FakePlayer p : players) world.playerEntities.remove(p);
        players.clear();
    }

    private void finish() {
        cleanup();
        lease.close();
        active = false;
        MobRewind.LOG.info("[CrowQA] COMPLETE passed={} failed={}", passed, failed);
    }

    private void fail(Throwable t) {
        failed++;
        MobRewind.LOG.error("[CrowQA] EXCEPTION", t);
        finish();
    }
}

package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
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
import industries.angelic.mobrewind.api.leafcutter.LeafcutterActionEvent;
import industries.angelic.mobrewind.api.leafcutter.LeafcutterActionEvent.Kind;
import industries.angelic.mobrewind.api.leafcutter.LeafcutterRegistry;
import industries.angelic.mobrewind.common.block.BlockLeafcutterAntChamber;
import industries.angelic.mobrewind.common.block.ItemBlockLeafcutterAnthill;
import industries.angelic.mobrewind.common.block.LeafcutterColonyGenerator;
import industries.angelic.mobrewind.common.block.LeafcutterWorldData;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.block.TileEntityLeafcutterAnthill;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Opt-in real-world colony transactions, followed by autonomous forage/return/climbing observations. */
public final class LeafcutterQaCommand extends CommandBase {

    private final List<Entity> owned = new ArrayList<>();
    private final List<TileEntityLeafcutterAnthill> hives = new ArrayList<>();
    private final List<QaChunkLease> leases = new ArrayList<>();
    private WorldServer world;
    private FakePlayer player;
    private int x, z, passed, failed, ticks, mutation, joinMode, joins, items, multiEvents, singlePlaceEvents;
    private boolean active, live, placeVeto, sawLeaf, sawEntry, sawRelease, sawClimb;
    private Kind veto;
    private EntityLivingBase hurtVeto;
    private TileEntityLeafcutterAnthill joinHive, liveHive;
    private EntityLeafcutterAnt forager, climber, queen;
    private final EntityLeafcutterAnt[] ledgeAnts = new EntityLeafcutterAnt[3];
    private final TileEntityLeafcutterAnthill[] ledgeHives = new TileEntityLeafcutterAnthill[3];
    private final boolean[] toppedOut = new boolean[3];
    private float lastYaw, maxYaw;
    private double maxSpeed, highest;
    private int oldCapacity, oldFeedings;
    private double oldGrowth, oldBreak;
    private String oldGriefing;

    @Override
    public String getCommandName() {
        return "mobrewind_leafcutterqa";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_leafcutterqa <start|status|cleanup>";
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
        if ("start".equals(mode)) {
            if (active) throw new CommandException("Finish active fixture first");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX - 8000;
            z = world.getSpawnPoint().posZ - 8000;
            passed = failed = ticks = mutation = joinMode = joins = items = multiEvents = singlePlaceEvents = 0;
            active = true;
            oldCapacity = MobConfig.leafcutterAntColonySize;
            oldFeedings = MobConfig.leafcutterAntRepopulateFeedings;
            oldGrowth = MobConfig.leafcutterAntFungusGrowChance;
            oldBreak = MobConfig.leafcutterAntBreakLeavesChance;
            oldGriefing = world.getGameRules()
                .getGameRuleStringValue("mobGriefing");
            try {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    QaChunkLease l = new QaChunkLease();
                    leases.add(l);
                    l.around(world, x + dx * 48, z + dz * 48);
                }
                for (int dx = -36; dx <= 36; dx++) for (int dz = -36; dz <= 36; dz++) for (int y = 172; y <= 194; y++)
                    world.setBlock(x + dx, y, z + dz, y < 180 ? Blocks.stone : Blocks.air, 0, 2);
                player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "LeafcutterQa"));
                player.playerNetServerHandler = new NetHandlerPlayServer(
                    MinecraftServer.getServer(),
                    new NetworkManager(false),
                    player);
                player.setGameType(WorldSettings.GameType.SURVIVAL);
                player.setPosition(x, 180, z + 5);
                world.playerEntities.add(player);
                immediate();
                clearOwned();
                stress();
                clearOwned();
                world.playerEntities.remove(player);
                setupLive();
            } catch (Throwable t) {
                error(t);
            }
        } else if ("cleanup".equals(mode)) finish();
        sender.addChatMessage(
            new ChatComponentText("LeafcutterQA active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[LeafcutterQA] " + (ok ? "PASS " : "FAIL ") + name + " " + detail);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    private static void field(Object o, String name, Object value) throws Exception {
        java.lang.reflect.Field f = o.getClass()
            .getDeclaredField(name);
        f.setAccessible(true);
        f.set(o, value);
    }

    private EntityLeafcutterAnt ant(double dx, double dz) {
        EntityLeafcutterAnt a = new EntityLeafcutterAnt(world);
        a.setPosition(x + dx, 180, z + dz);
        a.setCustomNameTag("LeafQa" + owned.size());
        if (!world.spawnEntityInWorld(a)) throw new IllegalStateException("Ant fixture rejected");
        if (!owned.contains(a)) owned.add(a);
        return a;
    }

    private ItemStack held(ItemStack s) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, s);
        return s;
    }

    private ItemStack food(int n) {
        return held(new ItemStack(ModItems.GONGYLIDIA, n));
    }

    private TileEntityLeafcutterAnthill hive(int dx, int dz, int count) {
        int bx = x + dx, bz = z + dz;
        world.setBlock(bx, 179, bz, ModBlocks.LEAFCUTTER_ANTHILL, 0, 2);
        world.setBlock(bx, 178, bz, ModBlocks.LEAFCUTTER_ANT_CHAMBER, 0, 2);
        TileEntityLeafcutterAnthill h = (TileEntityLeafcutterAnthill) world.getTileEntity(bx, 179, bz);
        hives.add(h);
        if (count > 0) h.initializeColony(count);
        return h;
    }

    private NBTTagCompound save(EntityLeafcutterAnt a) {
        NBTTagCompound n = new NBTTagCompound();
        a.writeToNBT(n);
        return n;
    }

    @SubscribeEvent
    public void action(LeafcutterActionEvent e) {
        if (!active || e.world != world) return;
        if (e.kind == veto) e.setCanceled(true);
        if (mutation == 1 && e.kind == Kind.FEED) {
            mutation = 0;
            player.getHeldItem()
                .setTagCompound(new NBTTagCompound());
            player.getHeldItem()
                .getTagCompound()
                .setBoolean("Changed", true);
        }
        if (mutation == 2 && e.kind == Kind.FEED) {
            mutation = 0;
            ((EntityLeafcutterAnt) e.actor).interact(player);
        }
        if (mutation == 3 && e.kind == Kind.HARVEST_LEAF) {
            mutation = 0;
            world.setBlock(e.x, e.y, e.z, Blocks.gold_block, 0, 2);
        }
        if (mutation == 4 && e.kind == Kind.ENTER_HIVE) {
            mutation = 0;
            e.actor.mountEntity(player);
        }
        if (mutation == 5 && e.kind == Kind.GROW_FUNGUS) {
            mutation = 0;
            world.setBlockMetadataWithNotify(e.x, e.y, e.z, 3, 2);
        }
        if (mutation == 6 && e.kind == Kind.NEST_PLACE) {
            mutation = 0;
            world.setBlock(e.x, e.y - 1, e.z, Blocks.gold_block, 0, 2);
        }
        if (mutation == 7 && e.kind == Kind.GENERATE) {
            mutation = 0;
            world.setBlock(e.x, e.y, e.z, Blocks.gold_block, 0, 2);
        }
        if (mutation == 8 && e.kind == Kind.ANGER) {
            mutation = 0;
            ((EntityLeafcutterAnt) e.actor).setNoAI(true);
        }
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (!active || e.world != world || Math.abs(e.entity.posX - x) > 80 || Math.abs(e.entity.posZ - z) > 80) return;
        if (e.entity instanceof EntityLeafcutterAnt) {
            joins++;
            if (joinMode == 1) e.setCanceled(true);
            if (joinMode == 2) {
                joinMode = 0;
                world.setBlockToAir(joinHive.xCoord, joinHive.yCoord, joinHive.zCoord);
            }
            if (live && ((EntityLeafcutterAnt) e.entity).getHivePos() != null
                && e.entity != forager
                && !((EntityLeafcutterAnt) e.entity).isQueen()) sawRelease = true;
        }
        if (e.entity instanceof EntityItem) {
            items++;
            if (joinMode == 3) e.setCanceled(true);
        }
        if (!owned.contains(e.entity)) owned.add(e.entity);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && e.entityLiving == hurtVeto) e.setCanceled(true);
    }

    @SubscribeEvent
    public void place(BlockEvent.MultiPlaceEvent e) {
        if (active && e.world == world) {
            multiEvents++;
            if (placeVeto) e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void placeSingle(BlockEvent.PlaceEvent e) {
        if (active && e.world == world && !(e instanceof BlockEvent.MultiPlaceEvent)) {
            singlePlaceEvents++;
            if (placeVeto) e.setCanceled(true);
        }
    }

    private void immediate() throws Exception {
        MobConfig.leafcutterAntColonySize = 10;
        MobConfig.leafcutterAntRepopulateFeedings = 25;
        MobConfig.leafcutterAntFungusGrowChance = .3;
        MobConfig.leafcutterAntBreakLeavesChance = .2;
        EntityLeafcutterAnt a = ant(0, 0);
        check(
            "worker_stats",
            a.getHealth() == 8 && a.getMaxHealth() == 8
                && a.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue() == 2,
            "8HP/2attack");
        check(
            "worker_geometry",
            near(a.width, .8) && near(a.height, .5) && a.getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD,
            ".8x.5 arthropod");
        a.setQueen(true);
        a.setHealth(11);
        a.setQueen(true);
        check(
            "queen_idempotent",
            a.getHealth() == 11 && a.getMaxHealth() == 36
                && a.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue() == 6,
            "source reset bug fixed");
        EntityLeafcutterAnt reload = new EntityLeafcutterAnt(world);
        reload.readFromNBT(save(a));
        check("injured_queen_reload", reload.isQueen() && reload.getHealth() == 11, "not healed by setter");
        double px = a.posX, pz = a.posZ;
        a.setGrowingAge(-24000);
        check(
            "baby_queen_center",
            near(a.width, .625) && near(a.height, .49) && a.posX == px && a.posZ == pz,
            "half queen collider");
        a.setQueen(false);
        a.setGrowingAge(0);
        check("worker_demotion", a.getMaxHealth() == 8 && a.getHealth() == 8, "not source6HP");
        check(
            "food_no_wheat_love",
            !a.isBreedingItem(new ItemStack(Items.wheat)) && !a.isBreedingItem(new ItemStack(ModItems.GONGYLIDIA)),
            "only custom colony feeding");
        a.setHealth(2);
        ItemStack s = food(3);
        check("worker_heal", a.interact(player) && a.getHealth() == 5 && s.stackSize == 2, "heal3 pay1");
        a.setGrowingAge(-24000);
        food(1);
        a.interact(player);
        check("baby_food_not_growth", a.getGrowingAge() == -24000, "OG custom interaction");
        a.setGrowingAge(0);
        a.setHealth(2);
        s = food(2);
        veto = Kind.FEED;
        check("feed_veto", !a.interact(player) && a.getHealth() == 2 && s.stackSize == 2, "unchanged");
        veto = null;
        mutation = 1;
        check(
            "feed_nbt_changed",
            !a.interact(player) && a.getHealth() == 2 && s.stackSize == 2,
            "foreign hand mutation retained");
        s = food(2);
        mutation = 2;
        check("feed_reentry", a.interact(player) && a.getHealth() == 5 && s.stackSize == 1, "one heal and payment");
        a.setQueen(true);
        s = food(2);
        int n = joins;
        joinMode = 1;
        check(
            "birth_join_veto",
            !a.interact(player) && a.getBabyCooldown() == 0 && s.stackSize == 2 && joins == n + 1,
            "paid state rolls back");
        joinMode = 0;
        n = joins;
        check(
            "queen_birth",
            a.interact(player) && a.getBabyCooldown() == 24000 && s.stackSize == 1 && joins == n + 1,
            "one actual baby");
        a.onLivingUpdate();
        check("queen_cooldown_ticks", a.getBabyCooldown() == 23999, "source frozen bug fixed");
        player.capabilities.isCreativeMode = true;
        s = food(2);
        a.setHealth(20);
        a.interact(player);
        check("creative_food", s.stackSize == 2 && a.getHealth() == 23, "no payment");
        player.capabilities.isCreativeMode = false;
        a.setNoAI(true);
        s = food(2);
        check("noai_food", !a.interact(player) && s.stackSize == 2, "no voluntary action");
        a.setNoAI(false);
        a.setQueen(false);
        float hp = a.getHealth();
        a.fall(100);
        check("fall_immune", a.getHealth() == hp, "direct fall callback");
        a.setHealth(8);
        hurtVeto = a;
        check(
            "hurt_veto",
            !a.attackEntityFrom(DamageSource.causePlayerDamage(player), 2) && a.getHealth() == 8
                && a.getAttackTarget() == null,
            "no false anger");
        hurtVeto = null;
        check(
            "hurt_anger",
            a.attackEntityFrom(DamageSource.causePlayerDamage(player), 2) && a.getAttackTarget() == player
                && a.getRemainingPersistentAngerTime() >= 200,
            "accepted damage");
        food(1);
        a.interact(player);
        check(
            "food_pacifies",
            a.getAttackTarget() == null && a.getRemainingPersistentAngerTime() == 0,
            "colony calming");
        mutation = 8;
        a.angerAt(player);
        check(
            "anger_callback_noai",
            a.isNoAI() && a.getRemainingPersistentAngerTime() == 0 && a.getAttackTarget() == null,
            "fresh actor state");
        a.setNoAI(false);
        EntityCow cow = new EntityCow(world);
        cow.setPosition(a.posX + 1, 180, a.posZ);
        world.spawnEntityInWorld(cow);
        owned.add(cow);
        a.setAttackTarget(cow);
        a.attackEntityAsMob(cow);
        hp = cow.getHealth();
        for (int i = 0; i < 6; i++) a.onLivingUpdate();
        check("bite_windup", a.getAnimationTick() == 6 && cow.getHealth() == hp, "frames zero through five");
        a.onLivingUpdate();
        check("bite_tick6", cow.getHealth() == hp - 2, "actual damage2");
        clearOwned();
        held(null);
        a = ant(0, 0);
        world.setBlock(x + 1, 180, z, Blocks.leaves, 3, 2);
        MobConfig.leafcutterAntBreakLeavesChance = 0;
        check(
            "harvest_store",
            a.harvestLeaf(x + 1, 180, z) && a.hasLeaf()
                && a.getHarvestedBlock() == Blocks.leaves
                && a.getHarvestedMeta() == 3,
            "exact block/meta/pos");
        reload = new EntityLeafcutterAnt(world);
        reload.readFromNBT(save(a));
        check(
            "leaf_reload",
            reload.hasLeaf() && reload.getHarvestedPos().posX == x + 1 && reload.getHarvestedMeta() == 3,
            "NBT");
        a.setLeaf(false);
        veto = Kind.HARVEST_LEAF;
        check("leaf_veto", !a.harvestLeaf(x + 1, 180, z) && !a.hasLeaf(), "no reward");
        veto = null;
        mutation = 3;
        check(
            "leaf_changed",
            !a.harvestLeaf(x + 1, 180, z) && !a.hasLeaf() && world.getBlock(x + 1, 180, z) == Blocks.gold_block,
            "callback replacement retained");
        world.setBlock(x + 1, 180, z, Blocks.leaves, 3, 2);
        MobConfig.leafcutterAntBreakLeavesChance = 1;
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "false");
        check(
            "griefing_off_carry",
            a.harvestLeaf(x + 1, 180, z) && world.getBlock(x + 1, 180, z) == Blocks.leaves,
            "no destroy/restore");
        a.setLeaf(false);
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "true");
        veto = Kind.BREAK_LEAF;
        check(
            "break_veto",
            !a.harvestLeaf(x + 1, 180, z) && world.getBlock(x + 1, 180, z) == Blocks.leaves,
            "protected");
        veto = null;
        check("leaf_consumption", a.harvestLeaf(x + 1, 180, z) && world.isAirBlock(x + 1, 180, z), "chance1");
        clearOwned();
        TileEntityLeafcutterAnthill h = hive(5, 0, 0);
        a = ant(5.5, .5);
        a.setQueen(true);
        veto = Kind.ENTER_HIVE;
        check("entry_veto", !h.tryEnterHive(a, false) && !a.isDead && h.getAntCount() == 0, "no capture");
        veto = null;
        mutation = 4;
        check("entry_new_passenger", !h.tryEnterHive(a, false) && a.ridingEntity == player, "fresh passenger guard");
        a.mountEntity(null);
        a.setPosition(x + 5.5, 180, z + .5);
        check("queen_entry", h.tryEnterHive(a, false) && a.isDead && h.hasQueen(), "stored");
        NBTTagCompound colony = h.colonyTag();
        check(
            "outer_queen_written",
            colony.getTagList("Ants", 10)
                .getCompoundTagAt(0)
                .getBoolean("Queen"),
            "source missing flag fixed");
        colony.getTagList("Ants", 10)
            .getCompoundTagAt(0)
            .removeTag("Queen");
        h.readColony(colony);
        check("legacy_queen_inferred", h.hasQueen(), "nested Queen preserved");
        world.setBlock(x + 5, 180, z, Blocks.stone, 0, 2);
        check("blocked_exit", h.releaseQueens() == 0 && h.getAntCount() == 1, "retain record");
        world.setBlockToAir(x + 5, 180, z);
        n = joins;
        joinMode = 1;
        check("release_join_veto", h.releaseQueens() == 0 && h.getAntCount() == 1 && joins == n + 1, "retry record");
        joinMode = 0;
        check("queen_release", h.releaseQueens() == 1 && h.getAntCount() == 0, "accepted once");
        check("empty_release", h.releaseQueens() == 0, "no duplication");
        clearOwned();
        a = ant(5.5, .5);
        a.setLeaf(true);
        h.tryEnterHive(a, true);
        colony = h.colonyTag();
        NBTTagCompound record = colony.getTagList("Ants", 10)
            .getCompoundTagAt(0);
        record.setInteger("TicksInHive", 100);
        h.readColony(colony);
        h.updateEntity();
        check("strict_occupation", h.getAntCount() == 1, "100 is not greater than100");
        h.updateEntity();
        check("worker_release_timing", h.getAntCount() == 0, "101 before update releases");
        clearOwned();
        h.initializeColony(1);
        colony = h.colonyTag();
        record = colony.getTagList("Ants", 10)
            .getCompoundTagAt(0);
        record.getCompoundTag("EntityData")
            .setInteger("BabyCooldown", 50);
        record.getCompoundTag("EntityData")
            .setInteger("Age", -100);
        h.readColony(colony);
        h.updateEntity();
        record = h.getAnts()
            .getCompoundTagAt(0)
            .getCompoundTag("EntityData");
        check(
            "colony_age_cooldown",
            record.getInteger("Age") == -99 && record.getInteger("BabyCooldown") == 49,
            "not frozen");
        world.setBlockMetadataWithNotify(x + 5, 178, z, 4, 2);
        check("fungus_grow", h.growFungus() && world.getBlockMetadata(x + 5, 178, z) == 5, "4to5");
        check("fungus_shrink", h.shrinkFungus() && world.getBlockMetadata(x + 5, 178, z) == 4, "5to4 not source0");
        veto = Kind.GROW_FUNGUS;
        check("fungus_veto", !h.growFungus() && world.getBlockMetadata(x + 5, 178, z) == 4, "unchanged");
        veto = null;
        mutation = 5;
        check("fungus_mutation", !h.growFungus() && world.getBlockMetadata(x + 5, 178, z) == 3, "callback retained");
        LeafcutterWorldData data = LeafcutterWorldData.get(world);
        int pending = data.pendingCount();
        world.setBlockMetadataWithNotify(x + 5, 178, z, 5, 2);
        veto = Kind.HARVEST_FUNGUS;
        check(
            "fungus_harvest_veto",
            !ModBlocks.LEAFCUTTER_ANT_CHAMBER.onBlockActivated(world, x + 5, 178, z, player, 1, 0, 0, 0)
                && world.getBlockMetadata(x + 5, 178, z) == 5
                && data.pendingCount() == pending,
            "no item");
        veto = null;
        check(
            "fungus_harvest",
            ModBlocks.LEAFCUTTER_ANT_CHAMBER.onBlockActivated(world, x + 5, 178, z, player, 1, 0, 0, 0)
                && world.getBlockMetadata(x + 5, 178, z) == 0
                && data.pendingCount() == pending + 1,
            "paid outbox");
        joinMode = 3;
        data.deliver(world);
        check("reward_join_veto", data.pendingCount() == pending + 1, "retained");
        joinMode = 0;
        data.deliver(world);
        check("reward_retry", data.pendingCount() == pending, "delivered");
        clearOwned();
        NBTTagCompound empty = new NBTTagCompound();
        for (TileEntityLeafcutterAnthill t : hives) t.readColony(empty);
        h = hive(10, 0, 2);
        joinHive = h;
        pending = data.pendingCount();
        joinMode = 2;
        check(
            "release_removes_hive",
            h.releaseQueens() == 1 && data.pendingCount() == pending + 1,
            "only other worker queued by removal");
        data.deliver(world);
        check("removed_hive_delivery", data.pendingCount() == pending, "bounded clear exit");
        clearOwned();
        h = hive(12, 0, 1);
        world.setBlock(x + 12, 180, z, Blocks.stone, 0, 2);
        s = food(1);
        check(
            "blocked_queen_refund",
            !ModBlocks.LEAFCUTTER_ANTHILL.onBlockActivated(world, x + 12, 179, z, player, 1, 0, 0, 0)
                && player.getHeldItem() != null
                && player.getHeldItem().stackSize == 1,
            "not OG consumed on failure");
        world.setBlockToAir(x + 12, 180, z);
        check(
            "queen_paid_release",
            ModBlocks.LEAFCUTTER_ANTHILL.onBlockActivated(world, x + 12, 179, z, player, 1, 0, 0, 0)
                && player.getHeldItem() == null,
            "pay1 accepted");
        clearOwned();
        h = hive(15, 0, 2);
        player.capabilities.isCreativeMode = true;
        pending = data.pendingCount();
        check(
            "creative_nest_pickup",
            ModBlocks.LEAFCUTTER_ANTHILL.removedByPlayer(world, player, x + 15, 179, z, true)
                && data.pendingCount() == pending + 1,
            "occupied NBT item only");
        int beforeItems = items;
        data.deliver(world);
        check(
            "creative_one_drop",
            items == beforeItems + 1 && data.pendingCount() == pending,
            "no duplicated occupants");
        ItemStack captured = null;
        for (Entity e : owned) if (e instanceof EntityItem && ((EntityItem) e).getEntityItem()
            .getItem()
            == ItemStack
                .loadItemStackFromNBT(new ItemStack(ModBlocks.LEAFCUTTER_ANTHILL).writeToNBT(new NBTTagCompound()))
                .getItem())
            captured = ((EntityItem) e).getEntityItem()
                .copy();
        check(
            "nest_item_payload",
            captured != null && captured.getTagCompound()
                .getCompoundTag("BlockEntityTag")
                .getTagList("Ants", 10)
                .tagCount() == 2,
            "queen+worker");
        player.capabilities.isCreativeMode = false;
        if (captured != null) {
            held(captured);
            boolean placed = ((ItemBlockLeafcutterAnthill) captured.getItem())
                .placeBlockAt(captured, player, world, x + 15, 180, z, 1, 0, 0, 0, 0);
            TileEntityLeafcutterAnthill restored = (TileEntityLeafcutterAnthill) world.getTileEntity(x + 15, 180, z);
            if (restored != null) hives.add(restored);
            check(
                "nest_item_restore",
                placed && restored != null && restored.getAntCount() == 2 && restored.hasQueen(),
                "native placement NBT");
        }
        clearOwned();
        int bx = x - 10, bz = z;
        world.setBlock(bx, 179, bz, Blocks.dirt, 1, 2);
        world.setBlock(bx, 178, bz, Blocks.dirt, 0, 2);
        s = held(new ItemStack(ModItems.LEAFCUTTER_ANT_PUPA, 2));
        placeVeto = true;
        int events = multiEvents;
        check(
            "pupa_multiplace_rollback",
            !s.getItem()
                .onItemUse(s, player, world, bx, 179, bz, 1, 0, 0, 0) && s.stackSize == 2
                && world.getBlock(bx, 179, bz) == Blocks.dirt
                && world.getBlockMetadata(bx, 179, bz) == 1
                && world.getBlock(bx, 178, bz) == Blocks.dirt
                && multiEvents == events + 1,
            "two exact snapshots");
        placeVeto = false;
        mutation = 6;
        check(
            "pupa_mutation",
            !s.getItem()
                .onItemUse(s, player, world, bx, 179, bz, 1, 0, 0, 0)
                && world.getBlock(bx, 178, bz) == Blocks.gold_block
                && s.stackSize == 2,
            "foreign block retained");
        world.setBlock(bx, 178, bz, Blocks.dirt, 0, 2);
        check(
            "pupa_colony",
            s.getItem()
                .onItemUse(s, player, world, bx, 179, bz, 1, 0, 0, 0) && s.stackSize == 1,
            "two-block creation");
        h = (TileEntityLeafcutterAnthill) world.getTileEntity(bx, 179, bz);
        hives.add(h);
        check("pupa_queen_workers", h.getAntCount() == 3 && h.hasQueen(), "1queen2workers");
        MobConfig.leafcutterAntColonySize = 1;
        check("capacity_change_no_loss", h.isFullOfAnts() && h.getAntCount() == 3, "save retains overcapacity records");
        MobConfig.leafcutterAntColonySize = 10;
        EntityLeafcutterAnt c1 = ant(-20, -20), c2 = ant(-21, -20), c3 = ant(-22, -20);
        check("caravan_acyclic", c2.joinCaravan(c1) && c3.joinCaravan(c2) && !c1.joinCaravan(c3), "no loops");
        c2.setDead();
        check("caravan_dead_unlinks", c3.getCaravanHead() == null, "tail released");
        check(
            "fortune_chances",
            near(BlockLeafcutterAntChamber.pupaChance(0), .1) && near(BlockLeafcutterAntChamber.pupaChance(1), 1D / 7)
                && near(BlockLeafcutterAntChamber.pupaChance(2), .25)
                && BlockLeafcutterAntChamber.pupaChance(3) == 1,
            "source loot table");
        check(
            "null_registry",
            !LeafcutterRegistry.food(null) && !LeafcutterRegistry.habitat(null)
                && !LeafcutterRegistry.anteater(null)
                && !LeafcutterRegistry.soil(null, 0, 0, 0),
            "safe typed gates");
        int gx = (x >> 4) * 16 + 8, gz = ((z + 20) >> 4) * 16 + 8;
        LeafcutterColonyGenerator gen = new LeafcutterColonyGenerator();
        veto = Kind.GENERATE;
        check(
            "worldgen_veto",
            !gen.generateAt(world, new Random(1), gx, 180, gz) && world.isAirBlock(gx, 180, gz),
            "zero writes");
        veto = null;
        check(
            "worldgen_chunk_edge",
            !gen.generateAt(world, new Random(1), (x >> 4) * 16, 180, gz),
            "no cascading footprint");
        check("worldgen_colony", gen.generateAt(world, new Random(1), gx, 180, gz), "bounded jungle mound API");
        for (int y = 180; y <= 183; y++) if (world.getTileEntity(gx, y, gz) instanceof TileEntityLeafcutterAnthill) {
            TileEntityLeafcutterAnthill t = (TileEntityLeafcutterAnthill) world.getTileEntity(gx, y, gz);
            hives.add(t);
            check("worldgen_occupants", t.hasQueen() && t.getAntCount() >= 3 && t.getAntCount() <= 5, "source3to5");
        }
        for (TileEntityLeafcutterAnthill t : hives) t.readColony(new NBTTagCompound());
    }

    private void stress() throws Exception {
        TileEntityLeafcutterAnthill h = hive(24, 20, 1);
        EntityLeafcutterAnt beside = ant(23.8, 20.5);
        check(
            "entry_requires_nest_top",
            !h.tryEnterHive(beside, false) && h.getAntCount() == 1,
            "nearby alone is insufficient");
        beside.setDead();
        EntityLeafcutterAnt a = ant(24.5, 20.5);
        a.setLeaf(true);
        MobConfig.leafcutterAntRepopulateFeedings = 1;
        MobConfig.leafcutterAntFungusGrowChance = 0;
        check(
            "repopulate",
            h.tryEnterHive(a, true) && h.getAntCount() == 3 && h.hasQueen() && h.getLeafFeedings() == 0,
            "queen+entrant+one brood");
        h.readColony(new NBTTagCompound());
        h.initializeColony(1);
        a = ant(24.5, 20.5);
        a.setLeaf(true);
        veto = Kind.BIRTH;
        check(
            "repopulate_veto",
            h.tryEnterHive(a, true) && h.getAntCount() == 2 && h.getLeafFeedings() == 1,
            "paid leaf retained; brood denied");
        veto = null;
        h.readColony(new NBTTagCompound());
        h.initializeColony(1);
        MobConfig.leafcutterAntColonySize = 2;
        a = ant(24.5, 20.5);
        a.setLeaf(true);
        check(
            "repopulate_capacity",
            h.tryEnterHive(a, true) && h.getAntCount() == 2,
            "entrant consumes capacity before brood");
        a = ant(24.5, 20.5);
        check(
            "full_entry",
            !h.tryEnterHive(a, false) && a.isEntityAlive() && h.getAntCount() == 2,
            "no excess occupant");
        a.setDead();
        MobConfig.leafcutterAntColonySize = 10;
        h.readColony(new NBTTagCompound());
        h.initializeColony(1);
        NBTTagCompound saved = new NBTTagCompound();
        h.writeToNBT(saved);
        TileEntityLeafcutterAnthill loaded = new TileEntityLeafcutterAnthill();
        loaded.readFromNBT(saved);
        world.setTileEntity(x + 24, 179, z + 20, loaded);
        hives.add(loaded);
        h = loaded;
        check(
            "real_tile_reload",
            h.hasQueen() && h.getAntCount() == 1
                && TileEntityLeafcutterAnthill.nearby(world, x + 24, 180, z + 20, 2)
                    .contains(h),
            "NBT+replacement+index");
        a = ant(24.5, 20.5);
        a.setNoAI(true);
        check("noai_entry", !h.tryEnterHive(a, false) && h.getAntCount() == 1, "no voluntary capture");
        a.setDead();
        LeafcutterWorldData data = LeafcutterWorldData.get(world);
        int pending = data.pendingCount();
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++)
            for (int y = 180; y <= 182; y++) world.setBlock(x + 24 + dx, y, z + 20 + dz, Blocks.stone, 0, 2);
        world.setBlockToAir(x + 24, 179, z + 20);
        data.deliver(world);
        check("emergency_blocked", data.pendingCount() == pending + 1, "full body never phases into solids");
        NBTTagCompound disk = new NBTTagCompound();
        data.writeToNBT(disk);
        LeafcutterWorldData reload = new LeafcutterWorldData("leafcutter_qa_copy");
        reload.readFromNBT(disk);
        NBTTagCompound again = new NBTTagCompound();
        reload.writeToNBT(again);
        check(
            "outbox_reload",
            again.equals(disk) && reload.pendingCount() == data.pendingCount(),
            "deep pending save round trip");
        disk.getTagList("Pending", 10)
            .getCompoundTagAt(0)
            .setDouble("X", 0);
        NBTTagCompound independent = new NBTTagCompound();
        reload.writeToNBT(independent);
        check("outbox_nbt_detached", independent.equals(again), "input mutation cannot rewrite saved queue");
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++)
            for (int y = 180; y <= 182; y++) world.setBlockToAir(x + 24 + dx, y, z + 20 + dz);
        veto = Kind.RELEASE;
        data.deliver(world);
        check("outbox_permission_veto", data.pendingCount() == pending + 1, "retained");
        veto = null;
        int j = joins;
        joinMode = 1;
        data.deliver(world);
        check("outbox_join_veto", data.pendingCount() == pending + 1 && joins == j + 1, "actual denied join");
        joinMode = 0;
        j = joins;
        data.deliver(world);
        check("outbox_exactly_one", data.pendingCount() == pending && joins == j + 1, "one accepted retry");
        j = joins;
        data.deliver(world);
        check("outbox_no_replay", joins == j, "empty paid queue");
        clearOwned();
        h = hive(24, 20, 2);
        ItemStack silk = held(new ItemStack(Items.diamond_pickaxe));
        silk.addEnchantment(net.minecraft.enchantment.Enchantment.silkTouch, 1);
        pending = data.pendingCount();
        veto = Kind.TAKE_NEST;
        check(
            "silk_take_veto",
            !ModBlocks.LEAFCUTTER_ANTHILL.removedByPlayer(world, player, x + 24, 179, z + 20, true)
                && h.getAntCount() == 2
                && data.pendingCount() == pending,
            "colony stays");
        veto = null;
        check(
            "silk_take_colony",
            ModBlocks.LEAFCUTTER_ANTHILL.removedByPlayer(world, player, x + 24, 179, z + 20, true)
                && data.pendingCount() == pending + 1,
            "one NBT item no loose ants");
        j = joins;
        data.deliver(world);
        check("silk_no_loose_ants", joins == j, "occupants remain in item");
        clearOwned();
        String drops = world.getGameRules()
            .getGameRuleStringValue("doTileDrops");
        try {
            world.getGameRules()
                .setOrCreateGameRule("doTileDrops", "false");
            h = hive(24, 20, 1);
            pending = data.pendingCount();
            check(
                "silk_drops_rule",
                ModBlocks.LEAFCUTTER_ANTHILL.removedByPlayer(world, player, x + 24, 179, z + 20, true)
                    && data.pendingCount() == pending,
                "doTileDrops false");
            world.setBlock(x + 24, 178, z + 20, ModBlocks.LEAFCUTTER_ANT_CHAMBER, 5, 2);
            check(
                "fungus_drops_rule",
                ModBlocks.LEAFCUTTER_ANT_CHAMBER.onBlockActivated(world, x + 24, 178, z + 20, player, 1, 0, 0, 0)
                    && data.pendingCount() == pending,
                "harvest resets without drop");
        } finally {
            world.getGameRules()
                .setOrCreateGameRule("doTileDrops", drops);
        }
        net.minecraft.block.Block light = cpw.mods.fml.common.registry.GameRegistry
            .findBlock("etfuturum", "shroomlight");
        if (light != null) {
            world.setBlock(x + 24, 179, z + 20, light, 0, 2);
            check(
                "exact_shroomlight",
                BlockLeafcutterAntChamber.calmed(world, x + 24, 178, z + 20),
                "EFR exact block identity");
        }
        if (light == null)
            MobRewind.LOG.info("[LeafcutterQA] SKIP exact_shroomlight: EFR experimental block is disabled");
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) {
            int chance = (Integer) Class.forName("ganymedes01.etfuturum.api.CompostingRegistry")
                .getMethod("getCompostChance", ItemStack.class)
                .invoke(null, new ItemStack(ModItems.GONGYLIDIA));
            check("gongylidia_compost", chance == 90, "installed EFR chance=" + chance);
        }
        world.setBlock(x + 24, 179, z + 20, Blocks.glowstone, 0, 2);
        check(
            "no_fake_shroomlight",
            !BlockLeafcutterAntChamber.calmed(world, x + 24, 178, z + 20),
            "glowstone is not shroomlight");
        int bx = x - 12, bz = z + 20;
        world.setBlock(bx, 179, bz, Blocks.dirt, 1, 2);
        world.setBlock(bx, 178, bz, Blocks.dirt, 0, 2);
        ItemStack pupa = held(new ItemStack(ModItems.LEAFCUTTER_ANT_PUPA));
        pending = data.pendingCount();
        placeVeto = true;
        int priorEvents = multiEvents;
        check(
            "forge_outer_pupa_cancel",
            !net.minecraftforge.common.ForgeHooks.onPlaceItemIntoWorld(pupa, player, world, bx, 179, bz, 1, 0, 0, 0)
                && player.getHeldItem() == pupa
                && pupa.stackSize == 1
                && world.getBlock(bx, 179, bz) == Blocks.dirt
                && world.getBlockMetadata(bx, 179, bz) == 1
                && world.getBlock(bx, 178, bz) == Blocks.dirt
                && world.getTileEntity(bx, 179, bz) == null
                && data.pendingCount() == pending
                && multiEvents == priorEvents + 1,
            "one real outer event, no loose refunded colony");
        placeVeto = false;
        check(
            "forge_outer_pupa_accept",
            net.minecraftforge.common.ForgeHooks.onPlaceItemIntoWorld(pupa, player, world, bx, 179, bz, 1, 0, 0, 0)
                && pupa.stackSize == 0,
            "actual player wrapper commits");
        TileEntityLeafcutterAnthill source = (TileEntityLeafcutterAnthill) world.getTileEntity(bx, 179, bz);
        hives.add(source);
        ItemStack colonyItem = held(ModBlocks.LEAFCUTTER_ANTHILL.colonyItem(source));
        source.readColony(new NBTTagCompound());
        // The earlier chunk-aligned worldgen mound can overlap this site for some spawn coordinates.
        world.setBlock(bx + 2, 179, bz, Blocks.stone, 0, 2);
        world.setBlockToAir(bx + 2, 180, bz);
        placeVeto = true;
        pending = data.pendingCount();
        int priorSingleEvents = singlePlaceEvents;
        check(
            "forge_outer_colony_cancel",
            !net.minecraftforge.common.ForgeHooks
                .onPlaceItemIntoWorld(colonyItem, player, world, bx + 2, 179, bz, 1, 0, 0, 0)
                && player.getHeldItem() == colonyItem
                && colonyItem.stackSize == 1
                && colonyItem.getTagCompound()
                    .getCompoundTag("BlockEntityTag")
                    .getTagList("Ants", 10)
                    .tagCount() == 3
                && world.isAirBlock(bx + 2, 180, bz)
                && data.pendingCount() == pending
                && singlePlaceEvents == priorSingleEvents + 1,
            "original occupied item retained without duplicate ants");
        placeVeto = false;
        a = ant(-25, 25);
        a.setQueen(true);
        check("queen_real_dimensions", near(a.width, 1.25) && near(a.height, .98), "applied legacy collider");
        a.setGrowingAge(-24000);
        check("baby_real_dimensions", near(a.width, .625) && near(a.height, .49), "applied scaled collider");
        a.setQueen(false);
        check("worker_baby_dimensions", near(a.width, .4) && near(a.height, .25), "half worker");
        a.setGrowingAge(0);
        world.setBlock(x - 25, 181, z + 25, Blocks.stone, 0, 2);
        a.setPosition(x - 24.5, 180.5, z + 25.5);
        a.setNoAI(true);
        a.setAttachment(net.minecraftforge.common.util.ForgeDirection.UP);
        for (int i = 0; i < 20; i++) a.onLivingUpdate();
        check(
            "ceiling_hold",
            a.getAttachmentFacing() == net.minecraftforge.common.util.ForgeDirection.UP
                && near(a.boundingBox.maxY, 181),
            "stable inverted full body");
        world.setBlockToAir(x - 25, 181, z + 25);
        for (int i = 0; i < 30; i++) a.onLivingUpdate();
        check(
            "ceiling_removed",
            a.getAttachmentFacing() == net.minecraftforge.common.util.ForgeDirection.DOWN && a.getHealth() == 8,
            "detaches without fall damage");
        for (TileEntityLeafcutterAnthill t : hives) t.readColony(new NBTTagCompound());
    }

    private void setupLive() throws Exception {
        MobConfig.leafcutterAntFungusGrowChance = 1;
        MobConfig.leafcutterAntBreakLeavesChance = 0;
        MobConfig.leafcutterAntRepopulateFeedings = 25;
        for (TileEntityLeafcutterAnthill h : hives) {
            h.readColony(new NBTTagCompound());
            h.setTransferred(true);
            if (world.getTileEntity(h.xCoord, h.yCoord, h.zCoord) == h)
                world.setBlockToAir(h.xCoord, h.yCoord, h.zCoord);
        }
        hives.clear();
        liveHive = hive(0, 10, 1);
        forager = ant(-1.5, 10.5);
        forager.setHivePos(x, 179, z + 10);
        for (int dz = 8; dz <= 12; dz++) world.setBlock(x - 4, 180, z + dz, Blocks.leaves, 0, 2);
        climber = ant(-20, -20);
        climber.setStayOutOfHiveCountdown(2000);
        for (int y = 180; y <= 185; y++) world.setBlock(x - 18, y, z - 20, Blocks.log, 3, 2);
        world.setBlock(x - 18, 183, z - 20, Blocks.leaves, 3, 2);
        queen = ant(20, -20);
        queen.setQueen(true);
        queen.setStayOutOfHiveCountdown(2000);
        field(queen, "haveBabyCooldown", 24000);
        // A partial rise is insufficient: workers must clear the lip and deliver to a nest on top.
        for (int i = 0; i < ledgeAnts.length; i++) {
            int height = i + 1, dz = -12 + i * 5;
            for (int dx = -12; dx <= -4; dx++) for (int bz = dz - 1; bz <= dz + 1; bz++)
                for (int by = 180; by < 180 + height; by++) world.setBlock(x + dx, by, z + bz, Blocks.dirt, 0, 2);
            world.setBlock(x - 6, 179 + height, z + dz, ModBlocks.LEAFCUTTER_ANTHILL, 0, 2);
            TileEntityLeafcutterAnthill hive = (TileEntityLeafcutterAnthill) world
                .getTileEntity(x - 6, 179 + height, z + dz);
            hives.add(hive);
            ledgeHives[i] = hive;
            EntityLeafcutterAnt ant = ant(-15, dz + .5);
            ant.rotationYaw = -90;
            ant.setLeaf(true);
            ant.setHivePos(hive.xCoord, hive.yCoord, hive.zCoord);
            ledgeAnts[i] = ant;
            toppedOut[i] = false;
        }
        live = true;
        sawLeaf = sawEntry = sawRelease = sawClimb = false;
        ticks = 0;
        lastYaw = climber.rotationYaw;
        maxYaw = 0;
        maxSpeed = 0;
        highest = climber.posY;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || !live || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            for (int i = 0; i < ledgeAnts.length; i++) {
                EntityLeafcutterAnt ant = ledgeAnts[i];
                toppedOut[i] |= ant.boundingBox.minY >= ledgeHives[i].yCoord + 1 && ant.posX > x - 11.5;
            }
            sawLeaf |= forager.hasLeaf();
            sawEntry |= liveHive.getLeafFeedings() > 0;
            sawClimb |= climber.getAttachmentFacing() != net.minecraftforge.common.util.ForgeDirection.DOWN;
            highest = Math.max(highest, climber.posY);
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(climber.rotationYaw - lastYaw)));
            lastYaw = climber.rotationYaw;
            maxSpeed = Math.max(
                maxSpeed,
                Math.sqrt(
                    climber.motionX * climber.motionX + climber.motionY * climber.motionY
                        + climber.motionZ * climber.motionZ));
            if (ticks % 40 == 0) MobRewind.LOG.info(
                "[LeafcutterQA] LIVE tick=" + ticks
                    + " leaf="
                    + sawLeaf
                    + " entry="
                    + sawEntry
                    + " release="
                    + sawRelease
                    + " count="
                    + liveHive.getAntCount()
                    + " feed="
                    + liveHive.getLeafFeedings()
                    + " climb="
                    + sawClimb
                    + " high="
                    + highest
                    + " climber="
                    + climber.posX
                    + ","
                    + climber.posY
                    + ","
                    + climber.posZ
                    + " yawMax="
                    + maxYaw
                    + " speedMax="
                    + maxSpeed
                    + " queenCooldown="
                    + queen.getBabyCooldown());
            if (ticks >= 800) {
                check("live_leaf", sawLeaf, "autonomous");
                check("live_entry", sawEntry, "paid leaf delivery");
                check("live_release", sawRelease, "actual new world entity");
                check("live_fungus", world.getBlockMetadata(x, 178, z + 10) > 0, "growth chance1");
                check("live_queen_retained", liveHive.hasQueen(), "queen not auto-released");
                check("live_climb", sawClimb && highest > 180.3, "highest=" + highest);
                for (int i = 0; i < ledgeAnts.length; i++) {
                    EntityLeafcutterAnt ant = ledgeAnts[i];
                    check(
                        "live_ledge_" + (i + 1),
                        toppedOut[i] && ant.isDead && ant.getHealth() == 8 && ledgeHives[i].getLeafFeedings() > 0,
                        "toppedOut=" + toppedOut[i]
                            + " feedings="
                            + ledgeHives[i].getLeafFeedings()
                            + " feet="
                            + ant.boundingBox.minY);
                }
                check("live_yaw", maxYaw <= 15.001, "maximum=" + maxYaw);
                check("live_speed", Double.isFinite(maxSpeed) && maxSpeed < .8, "maximum=" + maxSpeed);
                check(
                    "live_queen_cooldown",
                    queen.getBabyCooldown() == 24000 - queen.ticksExisted && queen.ticksExisted >= 799,
                    "actual=" + queen.getBabyCooldown());
                check("live_survival", climber.isEntityAlive() && climber.getHealth() == 8, "no fall damage");
                finish();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void clearOwned() {
        for (Entity e : new ArrayList<>(owned)) e.setDead();
        owned.clear();
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[LeafcutterQA] ERROR", t);
        finish();
    }

    private void finish() {
        if (!active) return;
        active = live = false;
        veto = null;
        hurtVeto = null;
        mutation = joinMode = 0;
        placeVeto = false;
        MobConfig.leafcutterAntColonySize = oldCapacity;
        MobConfig.leafcutterAntRepopulateFeedings = oldFeedings;
        MobConfig.leafcutterAntFungusGrowChance = oldGrowth;
        MobConfig.leafcutterAntBreakLeavesChance = oldBreak;
        if (world != null) {
            world.getGameRules()
                .setOrCreateGameRule("mobGriefing", oldGriefing);
            if (player != null) world.playerEntities.remove(player);
        }
        clearOwned();
        for (TileEntityLeafcutterAnthill h : hives) h.readColony(new NBTTagCompound());
        hives.clear();
        for (QaChunkLease l : leases) l.close();
        leases.clear();
        MobRewind.LOG.info("[LeafcutterQA] SUMMARY passed=" + passed + " failed=" + failed);
    }
}

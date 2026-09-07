package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.endergrade.EndergradeRegistry;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageActionEvent;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry;
import org.fentanylsolutions.mobrewind.common.block.EnderiophageWorldData;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.block.TileEntityCapsid;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Explicit opt-in real server contract tests and 400 ticks of unforced target/attachment/infection AI. */
public final class EnderiophageQaCommand extends CommandBase {

    private WorldServer world;
    private FakePlayer player;
    private final List<Entity> owned = new ArrayList<>();
    private final List<TileEntityCapsid> capsids = new ArrayList<>();
    private final List<QaChunkLease> leases = new ArrayList<>();
    private boolean active, live, attached, infected, eyeLost;
    private int x, z, passed, failed, ticks, joins, items, joinMode, mutation;
    private Kind veto;
    private EntityLivingBase hurtVeto;
    private EntityEnderiophage hunter, flight;
    private EntityEndergrade prey;
    private float lastYaw, maxYaw;
    private double maxSpeed;

    @Override
    public String getCommandName() {
        return "mobrewind_enderiophageqa";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_enderiophageqa <start|status|cleanup>";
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
            x = world.getSpawnPoint().posX - 10000;
            z = world.getSpawnPoint().posZ - 10000;
            passed = failed = ticks = joins = items = joinMode = mutation = 0;
            active = true;
            try {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    QaChunkLease lease = new QaChunkLease();
                    leases.add(lease);
                    lease.around(world, x + dx * 48, z + dz * 48);
                }
                EnderiophageWorldData.get(world)
                    .deliver(world);
                if (EnderiophageWorldData.get(world)
                    .pendingCount() != 0)
                    throw new IllegalStateException("Existing pending phage deliveries outside the loaded QA site");
                clearOwned();
                joins = items = 0;
                for (int dx = -36; dx <= 36; dx++) for (int dz = -36; dz <= 36; dz++) for (int y = 177; y <= 198; y++)
                    world.setBlock(x + dx, y, z + dz, y < 180 ? Blocks.end_stone : Blocks.air, 0, 2);
                player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "EnderiophageQa"));
                player.playerNetServerHandler = new NetHandlerPlayServer(
                    MinecraftServer.getServer(),
                    new NetworkManager(false),
                    player);
                player.setGameType(WorldSettings.GameType.SURVIVAL);
                player.setPosition(x, 180, z + 4);
                world.playerEntities.add(player);
                controlled();
                clearOwned();
                world.playerEntities.remove(player);
                setupLive();
            } catch (Throwable t) {
                error(t);
            }
        } else if ("cleanup".equals(mode)) finish();
        sender.addChatMessage(
            new ChatComponentText("EnderiophageQA active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private void check(String n, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[EnderiophageQA] {} {} {}", ok ? "PASS" : "FAIL", n, detail);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    private static void field(Object o, String name, Object v) throws Exception {
        var f = o.getClass()
            .getDeclaredField(name);
        f.setAccessible(true);
        f.set(o, v);
    }

    private EntityEnderiophage phage(double dx, double dz) {
        EntityEnderiophage p = new EntityEnderiophage(world);
        p.setPosition(x + dx, 180, z + dz);
        p.setCustomNameTag("PhageQa" + owned.size());
        if (!world.spawnEntityInWorld(p)) throw new IllegalStateException("Fixture join rejected");
        return p;
    }

    private EntityCow cow(double dx, double dz) {
        EntityCow c = new EntityCow(world);
        c.setPosition(x + dx, 180, z + dz);
        world.spawnEntityInWorld(c);
        owned.add(c);
        return c;
    }

    private ItemStack held(ItemStack s) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, s);
        return s;
    }

    private TileEntityCapsid capsid(int dx, int dz) {
        world.setBlock(x + dx, 180, z + dz, ModBlocks.CAPSID, 0, 2);
        TileEntityCapsid c = (TileEntityCapsid) world.getTileEntity(x + dx, 180, z + dz);
        capsids.add(c);
        return c;
    }

    @SubscribeEvent
    public void action(EnderiophageActionEvent e) {
        if (!active || e.world != world || Math.abs(e.x - x) > 64 || Math.abs(e.z - z) > 64) return;
        if (e.kind == veto) e.setCanceled(true);
        if (mutation == 1 && e.kind == Kind.INFECT) {
            mutation = 0;
            ((EntityEnderiophage) e.actor).setNoAI(true);
        }
        if (mutation == 2 && e.kind == Kind.CAPSID_INSERT) {
            mutation = 0;
            player.getHeldItem()
                .setTagCompound(new NBTTagCompound());
            player.getHeldItem()
                .getTagCompound()
                .setBoolean("Changed", true);
        }
        if (mutation == 3 && e.kind == Kind.ATTACH) {
            mutation = 0;
            ((EntityEnderiophage) e.actor).setNoAI(true);
        }
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && e.entityLiving == hurtVeto) e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (!active || e.world != world || Math.abs(e.entity.posX - x) > 64 || Math.abs(e.entity.posZ - z) > 64) return;
        if (e.entity instanceof EntityEnderiophage) {
            joins++;
            if (joinMode == 1) e.setCanceled(true);
            else owned.add(e.entity);
        }
        if (e.entity instanceof EntityItem) {
            items++;
            if (joinMode == 2) e.setCanceled(true);
            else owned.add(e.entity);
        }
        if (e.entity instanceof EntityEnderiophageRocket) {
            if (joinMode == 3) e.setCanceled(true);
            else {
                owned.add(e.entity);
                if (joinMode == 4) held(new ItemStack(Items.diamond));
            }
        }
    }

    private void controlled() throws Exception {
        EntityEnderiophage a = phage(-15, -15);
        check(
            "stats",
            a.getMaxHealth() == 20 && a.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getAttributeValue() == 2
                && near(
                    a.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue(),
                    .15F)
                && a.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getAttributeValue() == 16,
            "20/2/.15/16");
        check(
            "physical_box",
            near(a.width, .85F) && near(a.height, 1.95F) && near(a.boundingBox.maxY - a.boundingBox.minY, 1.95F),
            "real collider");
        check(
            "defaults",
            !a.isFlying() && !a.isMissingEye() && a.getVariant() == 0 && a.getPhageScale() == 1,
            "source defaults");
        check(
            "no_pair_breeding",
            a.createChild(a) == null && !a.isBreedingItem(new ItemStack(Items.wheat)),
            "source accidental wheat disabled");
        a.setNoAI(true);
        a.setSkinForDimension();
        check("noai_keeps_dimension_skin", a.getVariant() == 1, "NoAI is behavior, not skin");
        a.onSpawnFromEffect();
        check("newborn_scale", near(a.getPhageScale(), .2F), ".2");
        for (int i = 0; i < 20; i++) a.onUpdate();
        check("growth_clamped", a.getPhageScale() == 1, "no overshoot");
        a.setMissingEye(true);
        a.setVariant(2);
        a.setFlying(true);
        a.setPhageScale(.4F);
        field(a, "fleeTime", 200);
        field(a, "dismountCooldown", 50);
        NBTTagCompound n = new NBTTagCompound();
        a.writeToNBT(n);
        EntityEnderiophage loaded = new EntityEnderiophage(world);
        loaded.readFromNBT(n);
        check(
            "nbt_complete",
            loaded.isMissingEye() && loaded.isFlying()
                && loaded.isNoAI()
                && loaded.getVariant() == 2
                && near(loaded.getPhageScale(), .4F)
                && loaded.getFleeTime() == 200
                && loaded.getDismountCooldown() == 50,
            "flags+scale+cooldowns");
        float hp = a.getHealth();
        a.attackEntityFrom(DamageSource.fall, 30);
        check("fall_immune", a.getHealth() == hp, "all forms");
        a.setNoAI(false);
        a.setMissingEye(false);
        field(a, "fleeTime", 0);
        field(a, "dismountCooldown", 0);
        EntityCow v = cow(-13, -15);
        a.setPosition(v.posX, v.posY, v.posZ);
        check("ordinary_neutral", !a.canHunt(v), "not automatic prey");
        v.addPotionEffect(new PotionEffect(ModEffects.ENDER_FLU.id, 12000));
        check("infected_is_prey", a.canHunt(v), "source selector");
        v.removePotionEffect(ModEffects.ENDER_FLU.id);
        veto = Kind.ATTACH;
        check("attach_veto", !a.tryAttach(v) && !a.isAttached(), "custom boundary");
        veto = null;
        mutation = 3;
        check("attach_noai_callback", !a.tryAttach(v) && !a.isAttached(), "freshness");
        a.setNoAI(false);
        check("attach_accepted", a.tryAttach(v) && a.getHost() == v, "virtual host");
        for (int i = 0; i < 15; i++) a.onUpdate();
        check("no_bite_first15", v.getHealth() == 10 && a.getAttachTime() == 15, "strict>15");
        a.onUpdate();
        check("bite16_damage6", v.getHealth() == 4, "actual source interval");
        if (!a.isAttached()) {
            field(a, "dismountCooldown", 0);
            a.setMissingEye(false);
            a.setPosition(v.posX, v.posY, v.posZ);
            a.tryAttach(v);
        }
        v.removePotionEffect(ModEffects.ENDER_FLU.id);
        v.setHealth(1);
        v.hurtResistantTime = 0;
        hurtVeto = v;
        field(a, "attachTime", 20);
        for (int i = 0; i < 40; i++) a.onUpdate();
        check(
            "low_health_damage_veto_blocks_infection",
            v.getHealth() == 1 && !a.isMissingEye() && !v.isPotionActive(ModEffects.ENDER_FLU),
            "no source bypass");
        hurtVeto = null;
        v.setHealth(10);
        v.hurtResistantTime = 0;
        mutation = 1;
        a.onUpdate();
        check(
            "infection_noai_callback",
            a.isNoAI() && v.getHealth() == 10 && !a.isMissingEye(),
            "no damage after callback freezes actor");
        a.setNoAI(false);
        for (int i = 0; i < 80 && !a.isMissingEye(); i++) {
            v.setHealth(10);
            v.hurtResistantTime = 0;
            a.onUpdate();
        }
        check(
            "infection_eye_spent",
            a.isMissingEye() && !a.isAttached() && v.isPotionActive(ModEffects.ENDER_FLU),
            "timed accepted bite");
        check(
            "infection_duration",
            v.getActivePotionEffect(ModEffects.ENDER_FLU) != null && v.getActivePotionEffect(ModEffects.ENDER_FLU)
                .getDuration() == 12000,
            "ten minutes");
        v.addPotionEffect(new PotionEffect(ModEffects.ENDER_FLU.id, 12000, 4));
        a.setMissingEye(false);
        field(a, "dismountCooldown", 0);
        a.setPosition(v.posX, v.posY, v.posZ);
        a.tryAttach(v);
        field(a, "attachTime", 16);
        for (int i = 0; i < 80 && !a.isMissingEye(); i++) {
            v.setHealth(10);
            v.hurtResistantTime = 0;
            a.onUpdate();
        }
        check(
            "infection_cap",
            v.getActivePotionEffect(ModEffects.ENDER_FLU)
                .getAmplifier() == 4,
            "levelV maximum");
        EntityEnderman end = new EntityEnderman(world);
        end.setPosition(x - 10, 180, z - 15);
        world.spawnEntityInWorld(end);
        owned.add(end);
        a.setPosition(end.posX, end.posY, end.posZ);
        a.setMissingEye(true);
        a.setHealth(10);
        field(a, "dismountCooldown", 0);
        check("missing_eye_enderman_target", a.canHunt(end) && !a.canHunt(v), "exact prey shift");
        a.tryAttach(end);
        field(a, "attachTime", 15);
        a.onUpdate();
        check(
            "eye_recovery",
            !a.isMissingEye() && a.getHealth() == 15 && end.getHealth() == 34 && !a.isAttached(),
            "heal5/hit6");
        check(
            "eye_blind_escape",
            end.isPotionActive(Potion.blindness) && end.getActivePotionEffect(Potion.blindness)
                .getDuration() == 400 && a.getFleeTime() >= 399,
            "400 tick flight escape");
        a.hurtResistantTime = 0;
        a.setHealth(20);
        a.attackEntityFrom(DamageSource.causeMobDamage(end), 6);
        check("enderman_damage_reduction", near(a.getHealth(), 17.55F), "2.45 accepted");
        EntityEndergrade mount = new EntityEndergrade(world);
        mount.setPosition(x, 180, z - 15);
        world.spawnEntityInWorld(mount);
        owned.add(mount);
        player.mountEntity(mount);
        List<EntityEnderiophage> four = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            EntityEnderiophage p = phage(0, -15);
            four.add(p);
            check("attachment_slot_" + i, p.tryAttach(mount) && p.passengerIndex() == i, "preserve existing rider");
        }
        EntityEnderiophage fifth = phage(0, -15);
        check("fifth_rejected", !fifth.tryAttach(mount) && fifth.attachedCount(mount) == 4, "capacity4");
        check(
            "player_rider_preserved",
            mount.riddenByEntity == player && player.ridingEntity == mount,
            "no vanilla ride overwrite");
        for (EntityEnderiophage p : four) {
            p.setNoAI(true);
            int time = p.getAttachTime();
            p.onUpdate();
            check("noai_attached_idle_" + p.passengerIndex(), p.getAttachTime() == time, "no voluntary biting");
            p.detach();
        }
        player.mountEntity(null);
        EntityCow flu = cow(5, -15);
        int before = joins;
        flu.addPotionEffect(new PotionEffect(ModEffects.ENDER_FLU.id, 2, 0));
        ModEffects.ENDER_FLU.performEffect(flu, 0);
        check("flu_not_early", joins == before && flu.getHealth() == 10, "duration2");
        flu.removePotionEffect(ModEffects.ENDER_FLU.id);
        flu.addPotionEffect(new PotionEffect(ModEffects.ENDER_FLU.id, 1, 2));
        hurtVeto = flu;
        ModEffects.ENDER_FLU.performEffect(flu, 2);
        hurtVeto = null;
        check(
            "flu_birth_independent_damage",
            joins == before + 3 && flu.getHealth() == 10,
            "own hatching gate, source parity");
        ModEffects.ENDER_FLU.performEffect(flu, 2);
        check("flu_expiry_idempotent", joins == before + 3, "same effect cannot hatch twice");
        flu.removePotionEffect(ModEffects.ENDER_FLU.id);
        flu.addPotionEffect(new PotionEffect(ModEffects.ENDER_FLU.id, 1));
        before = joins;
        veto = Kind.FLU_HATCH;
        ModEffects.ENDER_FLU.performEffect(flu, 0);
        veto = null;
        check("flu_hatch_permission", joins == before && flu.getHealth() == 10, "whole hatch canceled");
        flu.removePotionEffect(ModEffects.ENDER_FLU.id);
        flu.addPotionEffect(new PotionEffect(ModEffects.ENDER_FLU.id, 1));
        joinMode = 1;
        hurtVeto = flu;
        ModEffects.ENDER_FLU.performEffect(flu, 0);
        hurtVeto = null;
        check(
            "flu_rejected_birth_saved",
            EnderiophageWorldData.get(world)
                .pendingCount() == 1,
            "one obligation");
        NBTTagCompound pending = new NBTTagCompound();
        EnderiophageWorldData.get(world)
            .writeToNBT(pending);
        EnderiophageWorldData.get(world)
            .readFromNBT(pending);
        joinMode = 0;
        before = joins;
        EnderiophageWorldData.get(world)
            .deliver(world);
        check(
            "flu_reload_retry_once",
            EnderiophageWorldData.get(world)
                .pendingCount() == 0 && joins == before + 1,
            "saved queue");
        EnderiophageWorldData.get(world)
            .deliver(world);
        check("no_hatch_replay", joins == before + 1, "no duplicate");
        player.addPotionEffect(new PotionEffect(ModEffects.ENDER_FLU.id, 100, 2));
        ItemStack milkResult = Items.milk_bucket.onEaten(new ItemStack(Items.milk_bucket), world, player);
        check(
            "native_milk_cure",
            !player.isPotionActive(ModEffects.ENDER_FLU) && milkResult != null && milkResult.getItem() == Items.bucket,
            "native finish-use and container");
        if (EndergradeRegistry.chorusFruit() != null) {
            held(new ItemStack(EndergradeRegistry.chorusFruit(), 3));
            mount.addPotionEffect(new PotionEffect(ModEffects.ENDER_FLU.id, 100));
            mount.setHealth(5);
            veto = Kind.CURE;
            check(
                "endergrade_cure_veto",
                !mount.interact(player) && player.getHeldItem().stackSize == 3
                    && mount.isPotionActive(ModEffects.ENDER_FLU)
                    && !mount.isInLove(),
                "no breeding fallback");
            veto = null;
            check(
                "endergrade_cure_first",
                mount.interact(player) && !mount.isPotionActive(ModEffects.ENDER_FLU)
                    && mount.getHealth() == 13
                    && player.getHeldItem().stackSize == 2
                    && !mount.isInLove(),
                "cure+heal8 before breeding");
        } else MobRewind.LOG.info("[EnderiophageQA] SKIP chorus provider unavailable");
        blocksAndRockets();
    }

    private void blocksAndRockets() throws Exception {
        TileEntityCapsid c = capsid(-15, 0);
        ItemStack hand = held(new ItemStack(Items.diamond, 3));
        veto = Kind.CAPSID_INSERT;
        check(
            "capsid_insert_veto",
            !c.interact(player) && c.getStackInSlot(0) == null && hand.stackSize == 3,
            "no payment");
        veto = null;
        mutation = 2;
        check(
            "capsid_hand_freshness",
            !c.interact(player) && c.getStackInSlot(0) == null && hand.stackSize == 3,
            "NBT callback");
        held(new ItemStack(Items.diamond, 3));
        check(
            "capsid_insert_one",
            c.interact(player) && c.getStackInSlot(0).stackSize == 1 && player.getHeldItem().stackSize == 2,
            "one per click");
        c.setInventorySlotContents(0, new ItemStack(Items.diamond, 63));
        held(new ItemStack(Items.diamond));
        check(
            "capsid_fill64",
            c.interact(player) && c.getStackInSlot(0).stackSize == 64 && player.getHeldItem() == null,
            "fix strict source boundary");
        ItemStack red = new ItemStack(Items.diamond);
        red.setTagCompound(new NBTTagCompound());
        red.getTagCompound()
            .setString("qa", "red");
        ItemStack blue = red.copy();
        blue.getTagCompound()
            .setString("qa", "blue");
        c.setInventorySlotContents(0, red);
        held(blue);
        check(
            "capsid_nbt_not_merged",
            c.interact(player) && c.getStackInSlot(0) == null
                && blue.stackSize == 1
                && EnderiophageWorldData.get(world)
                    .pendingCount() == 1,
            "different tags extract old stack");
        EnderiophageWorldData.get(world)
            .deliver(world);
        c.setInventorySlotContents(0, new ItemStack(Items.diamond, 4));
        NBTTagCompound save = new NBTTagCompound();
        c.writeToNBT(save);
        TileEntityCapsid copy = new TileEntityCapsid();
        copy.readFromNBT(save);
        check(
            "capsid_deep_nbt",
            copy.getStackInSlot(0).stackSize == 4 && copy.getStackInSlot(0)
                .getItem() == Items.diamond,
            "one-slot persistence");
        copy.getStackInSlot(0).stackSize = 1;
        check("capsid_copy_independent", c.getStackInSlot(0).stackSize == 4, "no alias");
        check(
            "capsid_sided",
            c.canInsertItem(0, new ItemStack(Blocks.dirt), 0) && !c.canExtractItem(0, c.getStackInSlot(0), 0),
            "all insert/no extraction");
        world.setBlock(c.xCoord, 181, c.zCoord, Blocks.chest, 0, 2);
        TileEntityChest chest = (TileEntityChest) world.getTileEntity(c.xCoord, 181, c.zCoord);
        for (int i = 0; i < 20; i++) c.updateEntity();
        check("capsid_float20", c.getStackInSlot(0) != null && c.floatUpProgress >= 1, "twenty rising ticks");
        c.updateEntity();
        check(
            "capsid_transfer21",
            c.getStackInSlot(0) == null && chest.getStackInSlot(0).stackSize == 4,
            "upper inventory full acceptance");
        for (int i = 0; i < chest.getSizeInventory(); i++)
            chest.setInventorySlotContents(i, new ItemStack(Items.diamond, 64));
        c.setInventorySlotContents(0, new ItemStack(Items.diamond, 5));
        for (int i = 0; i < 21; i++) c.updateEntity();
        check("capsid_full_retained", c.getStackInSlot(0).stackSize == 5, "all-or-nothing source semantics");
        chest.setInventorySlotContents(0, new ItemStack(Items.diamond, 60));
        for (int i = 0; i < 21; i++) c.updateEntity();
        check(
            "capsid_partial_capacity_retained",
            c.getStackInSlot(0).stackSize == 5 && chest.getStackInSlot(0).stackSize == 60,
            "not enough for full stack");
        chest.setInventorySlotContents(1, null);
        veto = Kind.CAPSID_TRANSFER;
        for (int i = 0; i < 21; i++) c.updateEntity();
        check("capsid_transfer_veto", c.getStackInSlot(0).stackSize == 5, "source held");
        veto = null;
        for (int i = 0; i < 21; i++) c.updateEntity();
        check(
            "capsid_split_capacity",
            c.getStackInSlot(0) == null && chest.getStackInSlot(0).stackSize == 64
                && chest.getStackInSlot(1).stackSize == 1,
            "multiple target slots conserve5");
        for (int i = 0; i < chest.getSizeInventory(); i++) chest.setInventorySlotContents(i, null);
        world.setBlockToAir(c.xCoord, 181, c.zCoord);
        c.setInventorySlotContents(0, new ItemStack(Items.record_13));
        c.writeToNBT(save);
        c.readFromNBT(save);
        for (int i = 0; i < 121; i++) {
            c.updateEntity();
            field(c, "rareSound", false);
        }
        check(
            "recipe_wait121",
            c.getStackInSlot(0)
                .getItem() == Items.record_13,
            "strict time>120");
        c.updateEntity();
        check(
            "recipe_after_reload",
            c.getStackInSlot(0)
                .getItem() == ModItems.MUSIC_DISC_DAZE,
            "no stale missing recipe cache");
        for (int i = 0; i < 180; i++) c.updateEntity();
        check(
            "daze_does_not_reconvert",
            c.getStackInSlot(0)
                .getItem() == ModItems.MUSIC_DISC_DAZE && c.getTransformTime() == 0,
            "no pointless output loop");
        c.setInventorySlotContents(0, new ItemStack(Items.record_cat));
        veto = Kind.RECIPE;
        for (int i = 0; i < 180; i++) c.updateEntity();
        check(
            "recipe_veto",
            c.getStackInSlot(0)
                .getItem() == Items.record_cat,
            "input preserved");
        veto = null;
        c.setInventorySlotContents(0, new ItemStack(Items.diamond, 2));
        held(null);
        joinMode = 2;
        check("extract_reserves", c.interact(player) && c.getStackInSlot(0) == null, "clear before delivery");
        EnderiophageWorldData.get(world)
            .deliver(world);
        check(
            "extract_rejected_item_queued",
            EnderiophageWorldData.get(world)
                .pendingCount() == 1,
            "paid pickup survives rejected join");
        joinMode = 0;
        int before = items;
        EnderiophageWorldData.get(world)
            .deliver(world);
        check(
            "extract_retry",
            EnderiophageWorldData.get(world)
                .pendingCount() == 0 && items == before + 1,
            "one delivery");
        c.setInventorySlotContents(0, new ItemStack(Items.diamond, 7));
        world.setBlockToAir(c.xCoord, c.yCoord, c.zCoord);
        check(
            "break_inventory_saved",
            EnderiophageWorldData.get(world)
                .pendingCount() == 1,
            "tile removal handoff");
        EnderiophageWorldData.get(world)
            .deliver(world);
        net.minecraft.block.Block rod = cpw.mods.fml.common.registry.GameRegistry.findBlock("etfuturum", "end_rod");
        if (rod != null) {
            TileEntityCapsid b = capsid(-5, 0);
            world.setBlock(b.xCoord, 179, b.zCoord, rod, 2, 2);
            b.setInventorySlotContents(0, new ItemStack(Items.ender_eye, 3));
            for (int i = 0; i < 30; i++) b.updateEntity();
            check(
                "horizontal_rod_no_conversion",
                world.getBlock(b.xCoord, 180, b.zCoord) == ModBlocks.CAPSID && b.getTransformTime() == 0,
                "axis gate");
            world.setBlockMetadataWithNotify(b.xCoord, 179, b.zCoord, 1, 2);
            for (int i = 0; i < 21; i++) b.updateEntity();
            check("conversion_wait21", world.getBlock(b.xCoord, 180, b.zCoord) == ModBlocks.CAPSID, "strict source>20");
            veto = Kind.CAPSID_CONVERT;
            b.updateEntity();
            check(
                "conversion_permission_retains",
                b.getStackInSlot(0).stackSize == 3 && world.getBlock(b.xCoord, 179, b.zCoord) == rod,
                "blocks and reagent unchanged");
            veto = null;
            joinMode = 1;
            int phages = joins;
            b.updateEntity();
            check(
                "conversion_paid_pending",
                world.isAirBlock(b.xCoord, 180, b.zCoord) && world.isAirBlock(b.xCoord, 179, b.zCoord)
                    && joins == phages + 1
                    && EnderiophageWorldData.get(world)
                        .pendingCount() == 1,
                "rejected birth obligation retained; excess eyes delivered");
            joinMode = 0;
            phages = joins;
            EnderiophageWorldData.get(world)
                .deliver(world);
            check(
                "conversion_retry_once",
                joins == phages + 1 && EnderiophageWorldData.get(world)
                    .pendingCount() == 0,
                "saved phage delivered");
        } else MobRewind.LOG.info("[EnderiophageQA] SKIP End Rod provider unavailable");
        ItemStack rocket = held(new ItemStack(ModItems.ENDERIOPHAGE_ROCKET, 2));
        veto = Kind.ROCKET;
        check(
            "rocket_permission",
            !rocket.getItem()
                .onItemUse(rocket, player, world, x, 179, z + 10, 1, .5F, 1, .5F) && rocket.stackSize == 2,
            "no unpaid launch");
        veto = null;
        joinMode = 3;
        check(
            "rocket_join_veto",
            !rocket.getItem()
                .onItemUse(rocket, player, world, x, 179, z + 10, 1, .5F, 1, .5F) && rocket.stackSize == 2,
            "no charge");
        joinMode = 4;
        check(
            "rocket_hand_callback",
            !rocket.getItem()
                .onItemUse(rocket, player, world, x, 179, z + 10, 1, .5F, 1, .5F)
                && rocket.stackSize == 2
                && player.getHeldItem()
                    .getItem() == Items.diamond,
            "revoke unpaid projectile");
        joinMode = 0;
        held(rocket);
        check(
            "rocket_success",
            rocket.getItem()
                .onItemUse(rocket, player, world, x, 179, z + 10, 1, .5F, 1, .5F) && rocket.stackSize == 1,
            "one launch, one payment");
        player.capabilities.isCreativeMode = true;
        check(
            "rocket_creative",
            rocket.getItem()
                .onItemUse(rocket, player, world, x, 179, z + 10, 1, .5F, 1, .5F) && rocket.stackSize == 1,
            "free creative");
        player.capabilities.isCreativeMode = false;
        EntityEnderiophageRocket r = new EntityEnderiophageRocket(world, x, 183, z + 10);
        int lifetime = r.getLifetime();
        for (int i = 0; i < lifetime; i++) r.onUpdate();
        check("rocket_lifetime", lifetime >= 18 && lifetime <= 31 && !r.isDead, "18..31 strict expiry");
        r.onUpdate();
        check("rocket_expires_once", r.isDead && r.getLife() == lifetime + 1, "cosmetic burst");
        NBTTagCompound savedRocket = new NBTTagCompound();
        r.writeToNBT(savedRocket);
        EntityEnderiophageRocket r2 = new EntityEnderiophageRocket(world);
        r2.readFromNBT(savedRocket);
        check("rocket_nbt", r2.getLife() == r.getLife() && r2.getLifetime() == lifetime, "life persisted");
        check(
            "exact_habitat_gate",
            !EnderiophageRegistry.habitat(net.minecraft.world.biome.BiomeGenBase.sky)
                && !EnderiophageRegistry.habitat(net.minecraft.world.biome.BiomeGenBase.plains),
            "not central End/Overworld");
    }

    private void setupLive() {
        prey = new EntityEndergrade(world);
        prey.setPosition(x + 5.5, 180, z + 14.5);
        world.spawnEntityInWorld(prey);
        owned.add(prey);
        // Immobilize only the fixture prey via an existing vehicle, retaining its real class and AI target identity.
        EntityCow anchor = cow(5.5, 14.5);
        prey.mountEntity(anchor);
        hunter = phage(3.5, 14.5);
        hunter.setFlying(true);
        flight = phage(-20, 20);
        flight.setFlying(true);
        flight.setPosition(x - 20, 184, z + 20);
        lastYaw = flight.rotationYaw;
        maxYaw = 0;
        maxSpeed = 0;
        attached = infected = eyeLost = false;
        live = true;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || !live || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            attached |= hunter.isAttached();
            infected |= prey.isPotionActive(ModEffects.ENDER_FLU);
            eyeLost |= hunter.isMissingEye();
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(flight.rotationYaw - lastYaw)));
            lastYaw = flight.rotationYaw;
            double speed = Math.sqrt(
                flight.motionX * flight.motionX + flight.motionY * flight.motionY + flight.motionZ * flight.motionZ);
            maxSpeed = Math.max(maxSpeed, speed);
            if (ticks == 100 || ticks == 200) {
                flight.hurtResistantTime = 0;
                flight.attackEntityFrom(DamageSource.generic, 1);
                flight.knockBack(player, 1, .9, .4);
            }
            if (ticks % 20 == 0) MobRewind.LOG.info(
                "[EnderiophageQA] LIVE tick={} hunter={},{},{} attached={} eye={} infected={} preyHp={} yawMax={} speedMax={}",
                ticks,
                hunter.posX,
                hunter.posY,
                hunter.posZ,
                attached,
                eyeLost,
                infected,
                prey.getHealth(),
                maxYaw,
                maxSpeed);
            if (ticks >= 400) {
                check("live_attach", attached, "unforced target acquisition and pursuit");
                check("live_infection", infected, "real bite/infection state");
                check("live_eye_spent", eyeLost, "real detach/eye transition");
                check("live_yaw_bound", maxYaw <= 15.001F, "max=" + maxYaw);
                check("live_speed_bound", Double.isFinite(maxSpeed) && maxSpeed <= .601, "max=" + maxSpeed);
                check(
                    "live_damage_recovery",
                    flight.isEntityAlive() && flight.getHealth() == 18,
                    "two hits plus fall immunity");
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
        MobRewind.LOG.error("[EnderiophageQA] ERROR", t);
        finish();
    }

    private void finish() {
        if (!active) return;
        active = live = false;
        veto = null;
        hurtVeto = null;
        joinMode = mutation = 0;
        clearOwned();
        for (TileEntityCapsid c : capsids)
            if (c.getWorldObj() == world && world.getTileEntity(c.xCoord, c.yCoord, c.zCoord) == c) {
                c.setInventorySlotContents(0, null);
                world.setBlockToAir(c.xCoord, c.yCoord, c.zCoord);
            }
        capsids.clear();
        if (player != null) world.playerEntities.remove(player);
        for (QaChunkLease l : leases) l.close();
        leases.clear();
        MobRewind.LOG.info("[EnderiophageQA] SUMMARY passed={} failed={}", passed, failed);
    }
}

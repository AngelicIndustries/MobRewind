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
import net.minecraft.entity.passive.EntityChicken;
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

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.baldeagle.BaldEagleActionEvent;
import org.fentanylsolutions.mobrewind.api.baldeagle.BaldEagleActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.baldeagle.BaldEagleRegistry;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Opt-in native decisions, adversarial callbacks, persistence and live terrain pursuit. */
public final class BaldEagleQaCommand extends CommandBase {

    private WorldServer world;
    private boolean active, live, captured, slashed, born;
    private int x, z, passed, failed, ticks, joinMode, joins, items, mutation;
    private Kind veto;
    private EntityLivingBase hurtVeto;
    private FakePlayer player, foreign;
    private EntityBaldEagle hunter, large, parentA, parentB, flight;
    private EntityLivingBase prey;
    private EntityCow bigPrey;
    private final List<Entity> owned = new ArrayList<>();
    private final List<QChunk> leases = new ArrayList<>();
    private double maxSpeed;
    private float maxYaw, lastYaw;

    public String getCommandName() {
        return "mobrewind_eagleqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_eagleqa <start|status|cleanup>";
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

    public void processCommand(ICommandSender s, String[] args) {
        String mode = args.length == 0 ? "status" : args[0];
        if ("cleanup".equals(mode)) finish();
        else if ("start".equals(mode)) {
            if (active) throw new CommandException("Eagle fixture already active");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX - 12000;
            z = world.getSpawnPoint().posZ - 12000;
            active = true;
            live = captured = slashed = born = false;
            passed = failed = ticks = joinMode = joins = items = mutation = 0;
            maxSpeed = maxYaw = 0;
            try {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    QChunk lease = new QChunk();
                    leases.add(lease);
                    lease.around(world, x + dx * 48, z + dz * 48);
                }
                BaldEagleDeliveries.get(world)
                    .deliver(world);
                clearOwned();
                if (BaldEagleDeliveries.get(world)
                    .pendingCount() != 0)
                    throw new IllegalStateException("Pending unrelated eagle drops; use a disposable world");
                for (int dx = -36; dx <= 36; dx++) for (int dz = -36; dz <= 36; dz++) for (int y = 176; y <= 199; y++)
                    world.setBlock(x + dx, y, z + dz, y < 180 ? Blocks.stone : Blocks.air, 0, 2);
                player = player("EagleQaOwner");
                foreign = player("EagleQaForeign");
                foreign.setPosition(x + 1, 180, z + 1);
                controlled();
                clearOwned();
                setupLive();
            } catch (Throwable t) {
                error(t);
            }
        }
        s.addChatMessage(new ChatComponentText("EagleQA active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private static final class QChunk {

        private final QaChunkLease l = new QaChunkLease();

        void around(WorldServer w, int x, int z) {
            l.around(w, x, z);
        }

        void close() {
            l.close();
        }
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        if (!world.spawnEntityInWorld(e)) throw new IllegalStateException("QA subject join denied");
        if (!owned.contains(e)) owned.add(e);
        return e;
    }

    private EntityBaldEagle eagle(double dx, double dz) {
        EntityBaldEagle a = add(new EntityBaldEagle(world), dx, 180, dz);
        a.setCustomNameTag("EagleQa" + a.getEntityId());
        a.setNoAI(true);
        return a;
    }

    private FakePlayer player(String name) {
        FakePlayer p = new FakePlayer(world, new GameProfile(UUID.randomUUID(), name));
        p.playerNetServerHandler = new NetHandlerPlayServer(MinecraftServer.getServer(), new NetworkManager(false), p);
        p.setGameType(WorldSettings.GameType.SURVIVAL);
        return add(p, 0, 180, 0);
    }

    private void held(ItemStack s) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, s);
    }

    private void own(EntityBaldEagle a) {
        a.setTamed(true);
        a.func_152115_b(
            player.getUniqueID()
                .toString());
    }

    private static void field(Object o, String n, Object v) throws Exception {
        java.lang.reflect.Field f = o.getClass()
            .getDeclaredField(n);
        f.setAccessible(true);
        f.set(o, v);
    }

    private static int field(Object o, String n) throws Exception {
        java.lang.reflect.Field f = o.getClass()
            .getDeclaredField(n);
        f.setAccessible(true);
        return f.getInt(o);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    private boolean here(Entity e) {
        return e.worldObj == world && Math.abs(e.posX - x) <= 100 && Math.abs(e.posZ - z) <= 100;
    }

    @SubscribeEvent
    public void action(BaldEagleActionEvent e) {
        if (!active || !here(e.eagle)) return;
        if (e.kind == veto) e.setCanceled(true);
        if (mutation == 1 && e.kind == Kind.CAPTURE) {
            mutation = 0;
            e.eagle.setNoAI(true);
        }
        if (mutation == 2 && e.kind == Kind.TAME) {
            mutation = 0;
            player.getHeldItem().stackSize++;
        }
        if (mutation == 3 && e.kind == Kind.CONTROL) {
            mutation = 0;
            e.eagle.func_152115_b(
                foreign.getUniqueID()
                    .toString());
        }
        if (mutation == 4 && e.kind == Kind.BREED) {
            mutation = 0;
            ((EntityBaldEagle) e.subject).setNoAI(true);
        }
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && e.entityLiving == hurtVeto) e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (!active || !here(e.entity)) return;
        if (e.entity instanceof EntityBaldEagle) {
            joins++;
            if (joinMode == 1) e.setCanceled(true);
            else {
                owned.add(e.entity);
                if (live && ((EntityBaldEagle) e.entity).isChild()) born = true;
            }
        }
        if (e.entity instanceof EntityItem) {
            items++;
            if (joinMode == 2) e.setCanceled(true);
            else owned.add(e.entity);
        }
    }

    private void controlled() throws Exception {
        EntityBaldEagle a = eagle(0, 2);
        check(
            "attributes",
            a.getMaxHealth() == 16 && a.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getAttributeValue() == 5
                && near(
                    a.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue(),
                    .3F),
            "16/5/.3");
        check(
            "actual_box",
            near(a.width, .5F) && near(a.height, .95F) && near(a.boundingBox.maxY - a.boundingBox.minY, .95F),
            "not constructor cache only");
        check(
            "defaults",
            !a.isTamed() && !a.hasCap() && !a.isLaunched() && !a.isPerched() && !a.isFlying() && a.getCommand() == 0,
            "wild");
        check(
            "foods",
            a.isBreedingItem(new ItemStack(Items.rotten_flesh)) && !a.isBreedingItem(new ItemStack(Items.fish))
                && BaldEagleRegistry.food(new ItemStack(ModItems.BLOBFISH)),
            "exact source tags");
        double center = a.posX;
        a.setGrowingAge(-24000);
        a.setFlying(true);
        check(
            "baby_scale_grounded",
            near(a.width, .25F) && near(a.height, .475F) && !a.isFlying(),
            "actual half collider");
        a.setGrowingAge(0);
        check("age_preserves_center", near(a.posX, center), "no size transition shove");
        a.setGrowingAge(-24000);
        held(new ItemStack(Items.rotten_flesh, 2));
        a.interact(player);
        NBTTagCompound growth = new NBTTagCompound();
        a.writeToNBT(growth);
        check(
            "baby_growth_and_debt",
            a.getGrowingAge() == -21600 && growth.getInteger("ForcedAge") == 2400
                && player.getHeldItem().stackSize == 1,
            "modern ten percent");
        a.setGrowingAge(-1);
        a.interact(player);
        check(
            "final_seconds_rounding",
            a.getGrowingAge() == -1 && player.getHeldItem() == null,
            "source truncates sub-second growth");
        a.setGrowingAge(0);
        a.setHealth(2);
        held(new ItemStack(Items.fish, 2, 1));
        check(
            "wild_fish_heal",
            a.interact(player) && a.getHealth() == 12 && player.getHeldItem().stackSize == 1 && !a.isTamed(),
            "source heal10");
        held(new ItemStack(ModItems.FISH_OIL, 64));
        veto = Kind.TAME;
        check(
            "tame_permission",
            !a.interact(player) && player.getHeldItem().stackSize == 64 && !a.isTamed(),
            "no payment");
        veto = null;
        mutation = 2;
        check(
            "tame_changed_offering",
            !a.interact(player) && !a.isTamed() && player.getHeldItem().stackSize == 65,
            "callback replacement cannot be charged");
        held(new ItemStack(ModItems.FISH_OIL, 64));
        joinMode = 2;
        for (int i = 0; i < 32 && !a.isTamed(); i++) a.interact(player);
        int paid = 64 - player.getHeldItem().stackSize;
        check("oil_tame", a.isOwner(player) && a.getCommand() == 1, "50percent trials");
        BaldEagleDeliveries.get(world)
            .deliver(world);
        check(
            "paid_bottles_retained",
            paid > 0 && BaldEagleDeliveries.get(world)
                .pendingCount() == paid,
            "rejected joins");
        NBTTagCompound queue = new NBTTagCompound();
        BaldEagleDeliveries.get(world)
            .writeToNBT(queue);
        BaldEagleDeliveries.get(world)
            .readFromNBT(queue);
        joinMode = 0;
        int before = items;
        for (int i = 0; i < 4; i++) BaldEagleDeliveries.get(world)
            .deliver(world);
        check(
            "bottle_reload_retry",
            BaldEagleDeliveries.get(world)
                .pendingCount() == 0 && items - before == paid,
            "one delivery each");
        before = items;
        BaldEagleDeliveries.get(world)
            .deliver(world);
        check("no_bottle_replay", items == before, "idempotent");
        EntityBaldEagle rayEagle = eagle(-35, -33);
        own(rayEagle);
        rayEagle.setNoAI(false);
        rayEagle.setCommand(2);
        player.setPosition(x - 35, 180, z - 35);
        EntityCow rayCow = add(new EntityCow(world), -35, 180, -27);
        player.rotationYaw = 0;
        player.rotationPitch = 5;
        held(new ItemStack(ModItems.FALCONRY_GLOVE));
        check(
            "unhooded_native_ray",
            rayEagle.perch(player) && rayEagle.launch(player) && rayEagle.getAttackTarget() == rayCow,
            "block ray must not mutate entity-ray origin");
        rayEagle.setNoAI(true);
        rayEagle.setLaunched(false);
        rayEagle.setDead();
        rayCow.setDead();
        player.setPosition(x, 180, z);
        foreign.inventory.setInventorySlotContents(0, new ItemStack(ModItems.FISH_OIL, 64));
        check(
            "cannot_steal_tame",
            !a.interact(foreign) && a.isOwner(player) && foreign.getHeldItem().stackSize == 64,
            "OG theft fixed");
        held(new ItemStack(ModItems.FALCONRY_HOOD, 2));
        check("hood_equip", a.interact(player) && a.hasCap() && player.getHeldItem().stackSize == 1, "one");
        a.setHealth(7);
        a.setCommand(2);
        a.setLaunched(true);
        field(a, "launchTime", 321);
        field(a, "tackleCooldown", 22);
        NBTTagCompound n = new NBTTagCompound();
        a.writeToNBT(n);
        EntityBaldEagle loaded = new EntityBaldEagle(world);
        loaded.readFromNBT(n);
        check(
            "state_nbt",
            loaded.getHealth() == 7 && loaded.hasCap()
                && loaded.isSitting()
                && loaded.isLaunched()
                && loaded.getCommand() == 2
                && field(loaded, "launchTime") == 321
                && field(loaded, "tackleCooldown") == 22,
            "injury/cooldown/owner");
        check(
            "reload_no_control_lease",
            !loaded.isControlled() && loaded.leasedChunks() == 0,
            "no stale remote session");
        a.setLaunched(false);
        a.setCommand(0);
        held(new ItemStack(Items.shears));
        veto = Kind.SHEAR;
        check(
            "shear_permission",
            !a.interact(player) && a.hasCap()
                && player.getHeldItem()
                    .getItemDamage() == 0,
            "no cost");
        veto = null;
        check(
            "hood_shear",
            a.interact(player) && !a.hasCap()
                && player.getHeldItem()
                    .getItemDamage() == 1,
            "damage1 and paid hood");
        BaldEagleDeliveries.get(world)
            .deliver(world);
        a.setNoAI(false);
        held(new ItemStack(ModItems.FALCONRY_GLOVE));
        veto = Kind.PERCH;
        check("perch_permission", !a.interact(player) && !a.isPerched(), "no attachment");
        veto = null;
        check(
            "glove_perch",
            a.interact(player) && a.perchOwner() == player && near(a.posY, player.posY + player.height * .45),
            "virtual attachment");
        EntityBaldEagle second = eagle(0, 2);
        own(second);
        second.setNoAI(false);
        check("second_perch_denied", !second.perch(player), "one eagle per glove");
        second.setNoAI(true);
        EntityCow rider = add(new EntityCow(world), 0, 180, 0);
        rider.mountEntity(player);
        check(
            "native_rider_preserved",
            player.riddenByEntity == rider && a.perchOwner() == player,
            "no overwriting native rider");
        rider.mountEntity(null);
        held(null);
        a.onUpdate();
        check("glove_removed_sit", !a.isPerched() && a.isSitting() && a.getCommand() == 2, "safe release");
        a.setCommand(0);
        a.setPosition(x, 180, z + 2);
        a.setCap(true);
        held(new ItemStack(ModItems.FALCONRY_GLOVE));
        a.perch(player);
        player.rotationYaw = 0;
        player.rotationPitch = 0;
        veto = Kind.LAUNCH;
        check("launch_permission", !a.launch(player) && a.isPerched() && !a.isControlled(), "no camera/lease");
        veto = null;
        check("hood_launch", a.launch(player) && a.isControlled() && a.isLaunched() && a.isFlying(), "server session");
        check("bounded_lease", a.leasedChunks() == 9, "3x3 only");
        int epoch = a.controlEpoch();
        check("foreign_control_denied", !a.control(foreign, epoch, 90, 0, false), "sender ownership");
        check("stale_epoch_denied", !a.control(player, epoch + 1, 0, 0, false), "old launch");
        check("nan_denied", !a.control(player, epoch, Float.NaN, 0, false), "finite input");
        check("owner_control", a.control(player, epoch, 30, -10, false), "accepted once per tick");
        check("duplicate_tick_denied", !a.control(player, epoch, 60, 0, false), "flood cannot increase speed");
        field(a, "lastControlTick", Long.MIN_VALUE);
        mutation = 3;
        check(
            "callback_owner_change_denied",
            !a.control(player, epoch, 90, 0, false),
            "freshness after protection hook");
        own(a);
        check(
            "release_control",
            a.control(player, epoch, 0, 0, true) && !a.isControlled() && a.leasedChunks() == 0,
            "release frees chunks");
        a.setPosition(x, 180, z + 2);
        a.perch(player);
        check("remote_relaunch", a.launch(player), "fresh session");
        a.setPosition(x, 185, z + 40);
        check(
            "remote_release_retains_return_lease",
            a.control(player, a.controlEpoch(), 0, 0, true) && !a.isControlled() && a.leasedChunks() == 9,
            "bounded remote return");
        a.setNoAI(true);
        check("noai_releases_return_lease", a.leasedChunks() == 0, "cannot retain immobilized chunks");
        a.setNoAI(false);
        a.setLaunched(false);
        a.setCap(false);
        a.setCommand(1);
        a.setPosition(x + 30, 180, z);
        veto = Kind.TELEPORT;
        for (int i = 0; i < 20; i++) a.onUpdate();
        check("follow_teleport_permission", a.getDistanceSqToEntity(player) > 144, "no blink through denied hook");
        veto = null;
        for (int i = 0; i < 20; i++) a.onUpdate();
        check("source_follow_teleport", a.getDistanceSqToEntity(player) < 144, "25 start /12 teleport");
        a.setNoAI(true);
        a.setFlying(false);
        a.motionX = a.motionY = a.motionZ = 0;
        a.setLaunched(false);
        a.setCap(false);
        a.setCommand(0);
        a.setPosition(x + 5, 180, z + 5);
        a.setNoAI(false);
        EntityCow cow = add(new EntityCow(world), 5, 180, 6);
        a.setAttackTarget(cow);
        check("bite_start", a.attackEntityAsMob(cow), "counter5");
        for (int i = 0; i < 3; i++) a.onUpdate();
        check("bite_wait3", cow.getHealth() == 10, "no early damage");
        a.onUpdate();
        check("bite_tick4", cow.getHealth() == 8, "damage2");
        a.setNoAI(true);
        int timer = a.getAttackTimer();
        for (int i = 0; i < 10; i++) a.onUpdate();
        check("noai_bite_frozen", a.getAttackTimer() == timer && cow.getHealth() == 8, "no voluntary bite");
        a.setNoAI(false);
        field(a, "attackTimer", 0);
        a.attackProgress = 0;
        a.setPosition(x + 5, 180, z + 5);
        cow.setPosition(x + 5, 180, z + 6);
        cow.hurtResistantTime = 0;
        hurtVeto = cow;
        a.attackEntityAsMob(cow);
        for (int i = 0; i < 4; i++) a.onUpdate();
        hurtVeto = null;
        check("bite_damage_veto", cow.getHealth() == 8, "real Forge damage callback");
        a.setNoAI(true);
        a.setHealth(16);
        a.setLaunched(true);
        a.hurtResistantTime = 0;
        a.attackEntityFrom(DamageSource.causeMobDamage(cow), 7);
        check("launch_damage_reduction", a.getHealth() == 14, "(7+1)/4");
        check(
            "fall_and_suffocation_immune",
            !a.attackEntityFrom(DamageSource.fall, 100) && !a.attackEntityFrom(DamageSource.inWall, 10),
            "native hooks");
        a.setNoAI(false);
        a.setLaunched(false);
        a.setAttackTarget(null);
        a.setPosition(x + 8, 180, z + 8);
        EntityChicken chicken = add(new EntityChicken(world), 8, 180, 8);
        veto = Kind.CAPTURE;
        check("capture_permission", !a.capture(chicken) && chicken.ridingEntity == null, "no forced mount");
        veto = null;
        mutation = 1;
        check("capture_noai_callback", !a.capture(chicken) && chicken.ridingEntity == null, "fresh actor");
        a.setNoAI(false);
        check(
            "capture_small",
            a.capture(chicken) && chicken.ridingEntity == a && chicken.getHealth() == 4,
            "no initial damage");
        a.updateRiderPosition();
        field(a, "carryTimer", 39);
        a.onUpdate();
        check("carry_damage40", chicken.getHealth() == 3, "one damage");
        chicken.mountEntity(null);
        a.setNoAI(true);
        EntityBaldEagle mom = eagle(-10, -10), dad = eagle(-8, -10);
        mom.setNoAI(false);
        dad.setNoAI(false);
        mom.func_146082_f(player);
        dad.func_146082_f(player);
        veto = Kind.BREED;
        check(
            "breed_permission",
            !mom.breedWith(dad) && mom.isInLove() && dad.isInLove() && mom.getGrowingAge() == 0,
            "retains love");
        veto = null;
        mutation = 4;
        check("breed_callback_noai", !mom.breedWith(dad) && mom.isInLove(), "fresh mate");
        dad.setNoAI(false);
        before = joins;
        joinMode = 1;
        check(
            "birth_rejected_refund",
            !mom.breedWith(dad) && mom.isInLove()
                && dad.isInLove()
                && mom.getGrowingAge() == 0
                && dad.getGrowingAge() == 0
                && joins == before + 1,
            "reserve and conditional restore");
        joinMode = 0;
        before = joins;
        check(
            "birth_accepted_once",
            mom.breedWith(dad) && mom.getGrowingAge() == 6000
                && dad.getGrowingAge() == 6000
                && joins == before + 1
                && !mom.isInLove(),
            "wild parents can breed");
        check("birth_no_replay", !mom.breedWith(dad) && joins == before + 1, "cooldowns");
        BaldEagleDeliveries.get(world)
            .deliver(world);
        check(
            "no_pending_drop_debt",
            BaldEagleDeliveries.get(world)
                .pendingCount() == 0,
            "fixture clean");
    }

    private void setupLive() {
        // Installed exact rabbit provider. Its native movement remains active: pursuit is not a direct teleport test.
        prey = add(new ganymedes01.etfuturum.entities.EntityRabbit(world), -15, 180, 10);
        hunter = eagle(-22, 10);
        hunter.setPosition(x - 22, 184, z + 10);
        hunter.rotationYaw = -90;
        hunter.setFlying(true);
        hunter.setNoAI(false);
        bigPrey = add(new EntityCow(world), 12, 180, 10);
        bigPrey.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(100);
        bigPrey.setHealth(100);
        large = eagle(5, 10);
        large.setPosition(x + 5, 184, z + 10);
        large.rotationYaw = -90;
        large.setFlying(true);
        large.setNoAI(false);
        large.setAttackTarget(bigPrey);
        parentA = eagle(-3, -15);
        parentB = eagle(3, -15);
        parentA.setNoAI(false);
        parentB.setNoAI(false);
        parentA.func_146082_f(null);
        parentB.func_146082_f(null);
        flight = eagle(0, 22);
        flight.setPosition(x, 185, z + 22);
        flight.setFlying(true);
        flight.setNoAI(false);
        lastYaw = flight.rotationYaw;
        live = true;
        ticks = 0;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || !live || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            captured |= prey.ridingEntity == hunter;
            slashed |= bigPrey.getHealth() < 100;
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(flight.rotationYaw - lastYaw)));
            lastYaw = flight.rotationYaw;
            maxSpeed = Math.max(
                maxSpeed,
                Math.sqrt(
                    flight.motionX * flight.motionX + flight.motionY * flight.motionY
                        + flight.motionZ * flight.motionZ));
            if (ticks == 80 || ticks == 160) flight.attackEntityFrom(DamageSource.cactus, 1);
            if (ticks % 20 == 0) MobRewind.LOG.info(
                "[BaldEagleQA] LIVE tick={} captured={} preyHp={} cowHp={} born={} hunter={},{},{} yawMax={} speedMax={}",
                ticks,
                captured,
                prey.getHealth(),
                bigPrey.getHealth(),
                born,
                hunter.posX,
                hunter.posY,
                hunter.posZ,
                maxYaw,
                maxSpeed);
            if (ticks >= 600) {
                check("live_capture", captured, "unforced exact rabbit target");
                check("live_large_attack", slashed, "autonomous tackle");
                check("live_breeding", born, "love priority and braking");
                check("live_yaw_bound", maxYaw <= 15.001F, "max=" + maxYaw);
                check("live_speed_bound", Double.isFinite(maxSpeed) && maxSpeed <= .751, "max=" + maxSpeed);
                check("live_damage_recovery", flight.isEntityAlive() && flight.getHealth() == 14, "two hits");
                finish();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void check(String n, boolean ok, String details) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[BaldEagleQA] {} {} {}", ok ? "PASS" : "FAIL", n, details);
    }

    private void clearOwned() {
        for (Entity e : new ArrayList<>(owned)) {
            e.mountEntity(null);
            e.setDead();
            if (e instanceof FakePlayer) world.removePlayerEntityDangerously(e);
        }
        owned.clear();
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[BaldEagleQA] ERROR", t);
        finish();
    }

    private void finish() {
        if (!active) return;
        active = live = false;
        veto = null;
        hurtVeto = null;
        joinMode = mutation = 0;
        clearOwned();
        for (QChunk l : leases) l.close();
        leases.clear();
        MobRewind.LOG.info("[BaldEagleQA] SUMMARY passed={} failed={}", passed, failed);
    }
}

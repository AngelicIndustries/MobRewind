package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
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
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.tasmanian.TasmanianActionEvent;
import org.fentanylsolutions.mobrewind.api.tasmanian.TasmanianActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.tasmanian.TasmanianRegistry;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;
import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Real-world protected transactions, followed by unsteered hunting, fear, food and breeding. */
public final class TasmanianQaCommand extends CommandBase {

    private final List<Entity> owned = new ArrayList<>();
    private final List<QaChunkLease> leases = new ArrayList<>();
    private WorldServer world;
    private FakePlayer player;
    private int x, z, passed, failed, ticks, hookMode, joinMode, bonemeal, buckets, births, bredStat;
    private boolean active, live, milkProvider, nestedResult, herdHunt, feared, boneEaten, healed, bred;
    private Kind veto;
    private EntityLivingBase vetoHurt;
    private EntityTasmanianDevil hookActor, hookMate, hunter, herd, roarer, collector, parentA, parentB;
    private EntityChicken prey;
    private EntityZombie fleeing;
    private EntityItem liveBone, liveMeat;
    private float lastYaw, maxYaw;
    private double maxFlee, maxSpeed;

    @Override
    public String getCommandName() {
        return "mobrewind_tasmanianqa";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_tasmanianqa <start|status|cleanup>";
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
        TasmanianRegistry.registerMeat(s -> milkProvider && s.getItem() == Items.milk_bucket);
    }

    @Override
    public void processCommand(ICommandSender s, String[] args) {
        String mode = args.length == 0 ? "status" : args[0];
        if (mode.equals("start")) {
            if (active) throw new CommandException("Finish the active fixture first");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX - 6800;
            z = world.getSpawnPoint().posZ - 6800;
            passed = failed = ticks = bonemeal = buckets = births = bredStat = 0;
            maxYaw = 0;
            maxFlee = maxSpeed = 0;
            herdHunt = feared = boneEaten = healed = bred = false;
            active = true;
            try {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    QaChunkLease lease = new QaChunkLease();
                    leases.add(lease);
                    lease.around(world, x + dx * 64, z + dz * 64);
                }
                world.setWorldTime(18000);
                for (int dx = -48; dx <= 48; dx++) for (int dz = -48; dz <= 48; dz++) for (int y = 179; y <= 190; y++)
                    world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.grass : Blocks.air, 0, 2);
                for (int d = -48; d <= 48; d++) for (int y = 180; y <= 184; y++) {
                    world.setBlock(x + d, y, z - 48, Blocks.stone, 0, 2);
                    world.setBlock(x + d, y, z + 48, Blocks.stone, 0, 2);
                    world.setBlock(x - 48, y, z + d, Blocks.stone, 0, 2);
                    world.setBlock(x + 48, y, z + d, Blocks.stone, 0, 2);
                }
                player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "TasmanianQa")) {

                    @Override
                    public void addStat(net.minecraft.stats.StatBase stat, int amount) {
                        if (stat == net.minecraft.stats.StatList.field_151186_x) bredStat += amount;
                    }
                };
                player.playerNetServerHandler = new NetHandlerPlayServer(
                    MinecraftServer.getServer(),
                    new NetworkManager(false),
                    player);
                player.setPosition(x, 180, z + 1);
                immediate();
                for (Entity e : owned) e.setDead();
                owned.clear();
                setupLive();
            } catch (Throwable t) {
                error(t);
            }
        } else if (mode.equals("cleanup")) finish();
        s.addChatMessage(
            new ChatComponentText("TasmanianQA active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        if (e instanceof EntityLiving) ((EntityLiving) e).func_110163_bv();
        if (!world.spawnEntityInWorld(e)) throw new IllegalStateException("Fixture spawn rejected");
        owned.add(e);
        return e;
    }

    private EntityTasmanianDevil devil(double dx, double dz) {
        return add(new EntityTasmanianDevil(world), dx, 180, dz);
    }

    private EntityCow cow(double dx, double dz) {
        return add(new EntityCow(world) {

            @Override
            public boolean isAIEnabled() {
                return true;
            }

            @Override
            protected void updateAITasks() {}
        }, dx, 180, dz);
    }

    private EntityItem food(ItemStack s, double dx, double dz) {
        // Legacy Item posY is center-offset, unlike modern feet-based items. Do not embed it in the floor.
        EntityItem item = add(new EntityItem(world, 0, 180.25, 0, s), dx, 180.25, dz);
        item.ticksExisted = 40;
        item.motionX = item.motionY = item.motionZ = 0;
        return item;
    }

    private ItemStack held(ItemStack stack) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, stack);
        return stack;
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[TasmanianQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void frame(EntityTasmanianDevil p, int n) {
        p.setAnimationTick(n);
        p.motionX = p.motionY = p.motionZ = 0;
        p.ticksExisted++;
        p.onLivingUpdate();
    }

    private void select(EntityTasmanianDevil p, EntityLivingBase v) {
        p.setAnimation(IAnimatedEntity.NO_ANIMATION);
        p.setAttackTarget(v);
        if (!p.attackEntityAsMob(v)) throw new IllegalStateException("Fixture attack could not start");
    }

    private void immediate() {
        EntityTasmanianDevil p = devil(0, 0);
        check(
            "stats",
            p.getMaxHealth() == 14 && near(
                p.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue(),
                .3F)
                && p.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue() == 2
                && p.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getAttributeValue() == 32,
            "14/.3/2/32");
        check("adult_box", near(p.width, .7F) && near(p.height, .8F), "source .7/.8");
        p.setGrowingAge(-24000);
        check("baby_box", near(p.width, .35F) && near(p.height, .4F), "half scale");
        p.setGrowingAge(0);
        check(
            "clips",
            EntityTasmanianDevil.ANIMATION_ATTACK.getDuration() == 8
                && EntityTasmanianDevil.ANIMATION_HOWL.getDuration() == 40,
            "8/40");
        check(
            "food_contract",
            TasmanianRegistry.breeding(new ItemStack(Items.beef))
                && !TasmanianRegistry.breeding(new ItemStack(Items.rotten_flesh))
                && !TasmanianRegistry.meat(new ItemStack(Items.fish))
                && TasmanianRegistry.dropped(new ItemStack(Items.bone)),
            "meat, not fish; howl separate");
        check(
            "habitats",
            TasmanianRegistry.habitat(BiomeGenBase.forest) && TasmanianRegistry.habitat(BiomeGenBase.birchForest)
                && TasmanianRegistry.habitat(BiomeGenBase.roofedForest)
                && !TasmanianRegistry.habitat(BiomeGenBase.taiga)
                && !TasmanianRegistry.habitat(BiomeGenBase.savanna),
            "exact temperate forests");
        check(
            "prey",
            TasmanianRegistry.prey(new EntityChicken(world)) && !TasmanianRegistry.prey(new EntityCow(world)),
            "chicken, not cow");
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) check(
            "efr_rabbit",
            TasmanianRegistry.prey(new ganymedes01.etfuturum.entities.EntityRabbit(world)),
            "real provider class");
        combat(p);
        p.setDead();
        foodChecks();
        breedingChecks();
        fearChecks();
    }

    private void combat(EntityTasmanianDevil p) {
        EntityCow v = cow(1.4, 0);
        select(p, v);
        frame(p, 4);
        check("attack_before5", v.getHealth() == 10, "pre-handler frame4");
        frame(p, 5);
        check("attack_frame5", v.getHealth() == 8 && p.getAnimationTick() == 6, "actual damage2/post6");
        check("accepted_knockback_away", v.motionX > 0, "fixed source pull; x=" + v.motionX);
        v.hurtResistantTime = 0;
        v.setHealth(10);
        v.setPosition(x + 1.4, 180, z);
        p.setPosition(x, 180, z);
        select(p, v);
        v.setPosition(x + 30, 180, z);
        frame(p, 5);
        check("remote_target_rejected", v.getHealth() == 10, "source incorrectly hits at30 blocks");
        v.setPosition(x + 1.4, 180, z);
        select(p, v);
        veto = Kind.HIT;
        frame(p, 5);
        veto = null;
        check("hit_permission", v.getHealth() == 10, "claim cancellation");
        select(p, v);
        v.func_146082_f(player);
        v.motionX = v.motionY = v.motionZ = 0;
        vetoHurt = v;
        frame(p, 5);
        vetoHurt = null;
        check(
            "forge_canceled_hit",
            v.getHealth() == 10 && v.hurtResistantTime == 0 && near(v.motionX, 0) && near(v.motionY, 0),
            "no immunity or phantom impulse");
        check("canceled_prey_love", v.isInLove(), "Animal superclass clears love before Forge rejection");
        select(p, v);
        frame(p, 5);
        check("next_hit_not_suppressed", v.getHealth() == 8, "no manual immunity reset after cancellation");
        v.setHealth(10);
        v.hurtResistantTime = 0;
        v.setPosition(x + 1.4, 180, z);
        select(p, v);
        p.setAttackTarget(cow(-1.4, 0));
        frame(p, 5);
        check("bound_victim", v.getHealth() == 10, "no switched-target hit");
        p.setAttackTarget(null);
        p.setAnimation(IAnimatedEntity.NO_ANIMATION);
        p.func_146082_f(player);
        vetoHurt = p;
        boolean hit = p.attackEntityFrom(DamageSource.causeMobDamage(v), 2);
        vetoHurt = null;
        check("canceled_incoming_love", !hit && p.getHealth() == 14 && p.isInLove(), "preserve exact paid love state");
        p.resetInLove();
        p.getJumpHelper()
            .setJumping();
        p.setNoAI(true);
        p.motionX = .2;
        p.moveEntityWithHeading(1, 1);
        check(
            "noai_physical_impulse",
            p.motionX > 0 && p.moveForward == 0 && p.getAttackTarget() == null,
            "input cleared, physical motion retained");
        p.setNoAI(false);
        p.setPosition(x, 180, z);
        v.setPosition(x + 1.4, 180, z);
        v.setHealth(10);
        v.hurtResistantTime = 0;
        select(p, v);
        world.setBlock(x + 1, 180, z, Blocks.stone, 0, 2);
        world.setBlock(x + 1, 181, z, Blocks.stone, 0, 2);
        frame(p, 5);
        check("wall_blocks_bite", v.getHealth() == 10, "recheck LOS at strike frame");
        world.setBlockToAir(x + 1, 180, z);
        world.setBlockToAir(x + 1, 181, z);
        p.setPosition(x, 180, z);
        p.setGrowingAge(-24000);
        v.setPosition(x + .8, 180, z);
        select(p, v);
        frame(p, 5);
        check("baby_bite", v.getHealth() == 8, "source has no age combat guard");
        p.setGrowingAge(0);
    }

    private void foodChecks() {
        EntityTasmanianDevil p = devil(0, 0);
        held(new ItemStack(Items.rotten_flesh, 2));
        check(
            "held_howl",
            p.interact(player) && player.getHeldItem().stackSize == 1
                && p.getAnimation() == EntityTasmanianDevil.ANIMATION_HOWL
                && p.isSitting(),
            "consume1/start40/sit");
        check("no_repeat_howl", !p.interact(player) && player.getHeldItem().stackSize == 1, "no retrigger payment");
        NBTTagCompound saved = new NBTTagCompound();
        p.setAnimationTick(17);
        p.writeEntityToNBT(saved);
        EntityTasmanianDevil copy = devil(4, 0);
        copy.readEntityFromNBT(saved);
        check(
            "paid_howl_reload",
            copy.getAnimation() == EntityTasmanianDevil.ANIMATION_HOWL && copy.getAnimationTick() == 17
                && copy.isSitting(),
            "resume paid progress, not restart");
        copy.setDead();
        p.setAnimation(IAnimatedEntity.NO_ANIMATION);
        p.wake();
        player.capabilities.isCreativeMode = true;
        check(
            "creative_howl",
            p.interact(player) && player.getHeldItem().stackSize == 1 && !p.hasPendingFood(),
            "no payment or manufactured remainder");
        player.capabilities.isCreativeMode = false;
        p.setAnimation(IAnimatedEntity.NO_ANIMATION);
        p.wake();
        veto = Kind.HOWL;
        check(
            "howl_veto",
            !p.interact(player) && player.getHeldItem().stackSize == 1
                && p.getAnimation() == IAnimatedEntity.NO_ANIMATION,
            "permission before payment");
        veto = null;
        hookMode = 1;
        check(
            "held_slot_replaced",
            !p.interact(player) && player.getHeldItem()
                .getItem() == Items.stick,
            "preserve callback replacement");
        hookMode = 2;
        ItemStack tagged = held(new ItemStack(Items.rotten_flesh));
        check(
            "held_deep_mutation",
            !p.interact(player) && tagged.hasTagCompound() && tagged.stackSize == 1,
            "no payment of changed stack");
        hookMode = 3;
        held(new ItemStack(Items.rotten_flesh, 2));
        nestedResult = true;
        check(
            "held_reentry",
            p.interact(player) && !nestedResult && player.getHeldItem().stackSize == 1,
            "only one paid howl");
        hookMode = 0;
        p.setAnimation(IAnimatedEntity.NO_ANIMATION);
        p.setGrowingAge(-24000);
        held(new ItemStack(Items.beef));
        boolean grown = p.interact(player);
        saved = new NBTTagCompound();
        p.writeEntityToNBT(saved);
        check(
            "baby_growth",
            grown && p.getGrowingAge() == -21600
                && saved.getInteger("ForcedAge") == 2400
                && player.getHeldItem() == null,
            "modern10percent seconds/forced age");
        held(new ItemStack(Items.rotten_flesh));
        check(
            "baby_howl",
            p.interact(player) && p.getGrowingAge() == -21600
                && p.getAnimation() == EntityTasmanianDevil.ANIMATION_HOWL,
            "source babies can howl");
        p.setAnimation(IAnimatedEntity.NO_ANIMATION);
        p.setGrowingAge(0);
        p.wake();
        held(new ItemStack(Items.beef, 2));
        check(
            "adult_love",
            p.interact(player) && p.loveTime() == 600 && player.getHeldItem().stackSize == 1,
            "meat; untameable");
        EntityItem blocked = food(new ItemStack(Items.bone), .5, 0);
        check("breed_before_forage", !p.acceptDroppedFood(blocked) && !blocked.isDead, "paid love owns movement");
        p.resetInLove();
        veto = Kind.BONE_MEAL;
        check(
            "bone_veto",
            !p.acceptDroppedFood(blocked) && !blocked.isDead && !p.hasPendingFood(),
            "no conversion on rejected claim");
        veto = null;
        check(
            "bone_paid",
            p.acceptDroppedFood(blocked) && blocked.isDead && p.getPendingBonemeal() == 3,
            "consume once; exact3 due source nextInt1");
        joinMode = 1;
        frame(p, 0);
        check("delivery_veto_pending", p.getPendingBonemeal() == 3 && bonemeal == 0, "actual EntityJoinWorld veto");
        saved = new NBTTagCompound();
        p.writeEntityToNBT(saved);
        p.setDead();
        p = devil(0, 0);
        p.readEntityFromNBT(saved);
        joinMode = 2;
        frame(p, 0);
        check("partial_delivery", p.getPendingBonemeal() == 2 && bonemeal == 1, "accepted1/rejected2 stay pending");
        saved = new NBTTagCompound();
        p.writeEntityToNBT(saved);
        p.setDead();
        p = devil(0, 0);
        p.readEntityFromNBT(saved);
        joinMode = 0;
        frame(p, 0);
        frame(p, 0);
        check("reload_delivers_once", p.getPendingBonemeal() == 0 && bonemeal == 3, "not3 again after partial save");
        p.setHealth(5);
        EntityItem meat = food(new ItemStack(Items.rotten_flesh, 2), .5, 0);
        check(
            "dropped_rotten_heals",
            p.acceptDroppedFood(meat) && p.getHealth() == 10
                && meat.getEntityItem().stackSize == 1
                && p.getAnimation() == IAnimatedEntity.NO_ANIMATION,
            "heal5, not howl");
        hookMode = 2;
        check(
            "dropped_deep_mutation",
            !p.acceptDroppedFood(meat) && meat.getEntityItem()
                .hasTagCompound() && p.getHealth() == 10,
            "deep fresh before paid reward");
        hookMode = 4;
        check(
            "dropped_noai_mutation",
            !p.acceptDroppedFood(meat) && p.isNoAI() && meat.getEntityItem().stackSize == 1,
            "actor freshness after permission");
        hookMode = 0;
        p.setNoAI(false);
        milkProvider = true;
        EntityItem milk = food(new ItemStack(Items.milk_bucket), .5, 0);
        check(
            "container_paid",
            p.acceptDroppedFood(milk) && milk.isDead && p.hasPendingFood(),
            "real vanilla container through exact provider");
        joinMode = 1;
        frame(p, 0);
        check("container_delivery_veto", p.hasPendingFood() && buckets == 0, "paid bucket retained");
        saved = new NBTTagCompound();
        p.writeEntityToNBT(saved);
        p.setDead();
        p = devil(0, 0);
        p.readEntityFromNBT(saved);
        joinMode = 0;
        frame(p, 0);
        frame(p, 0);
        check("container_reload", !p.hasPendingFood() && buckets == 1, "exact one bucket delivered");
        milkProvider = false;
        p.setDead();
    }

    private void breedingChecks() {
        EntityTasmanianDevil a = devil(0, 0), b = devil(1, 0);
        a.func_146082_f(player);
        b.func_146082_f(player);
        hookActor = a;
        hookMate = b;
        veto = Kind.BREED;
        check("breed_veto", !a.breedWith(b) && a.loveTime() == 600 && b.loveTime() == 600, "no payment");
        veto = null;
        hookMode = 5;
        check(
            "breed_hook_howl",
            !a.breedWith(b) && a.loveTime() == 600 && b.getAnimation() == EntityTasmanianDevil.ANIMATION_HOWL,
            "callback cannot breed newly busy mate");
        hookMode = 0;
        b.setAnimation(IAnimatedEntity.NO_ANIMATION);
        b.wake();
        joinMode = 3;
        check(
            "birth_veto_rollback",
            !a.breedWith(b) && a.getGrowingAge() == 0
                && b.getGrowingAge() == 0
                && a.loveTime() == 600
                && b.loveTime() == 600,
            "actual child EntityJoinWorld rejection");
        joinMode = 4;
        nestedResult = true;
        int before = births;
        check(
            "birth_reentry",
            a.breedWith(b) && !nestedResult
                && births == before + 1
                && a.getGrowingAge() == 6000
                && b.getGrowingAge() == 6000,
            "one child; pay before event");
        check("breed_stat", bredStat == 1, "credit one successful birth, never a veto");
        joinMode = 0;
        a.setGrowingAge(0);
        b.setGrowingAge(0);
        a.func_146082_f(player);
        b.func_146082_f(player);
        joinMode = 5;
        check(
            "birth_external_edit",
            !a.breedWith(b) && a.getGrowingAge() == 123 && b.getGrowingAge() == 0 && b.loveTime() == 600,
            "rollback only our payment; preserve hook's changed parent");
        joinMode = 0;
        a.setDead();
        b.setDead();
        hookActor = hookMate = null;
    }

    private void fearChecks() {
        EntityTasmanianDevil p = devil(0, 10);
        EntityZombie inside = add(new EntityZombie(world), 6, 180, 10);
        EntityZombie outside = add(new EntityZombie(world), 20, 180, 10);
        EntityZombie high = add(new EntityZombie(world), 0, 190, 10);
        inside.setAttackTarget(player);
        inside.setRevengeTarget(player);
        outside.setAttackTarget(player);
        high.setAttackTarget(player);
        p.setAnimation(EntityTasmanianDevil.ANIMATION_HOWL);
        frame(p, 3);
        check("fear_before4", inside.getAttackTarget() == player && p.getScareTime() == 0, "source onset");
        veto = Kind.FEAR;
        frame(p, 4);
        veto = null;
        check("fear_permission", inside.getAttackTarget() == player, "claim protects other mob AI");
        world.setBlock(x + 3, 180, z + 10, Blocks.stone, 0, 2);
        world.setBlock(x + 3, 181, z + 10, Blocks.stone, 0, 2);
        frame(p, 5);
        check(
            "fear_through_wall",
            inside.getAttackTarget() == null && inside.getAITarget() == null && p.getScareTime() == 39,
            "source no LOS; both target stores clear");
        check(
            "fear_radius",
            outside.getAttackTarget() == player && high.getAttackTarget() == player,
            "16XZ/8Y bounding box");
        p.setAnimation(IAnimatedEntity.NO_ANIMATION);
        for (int i = 0; i < 39; i++) frame(p, 0);
        check("fear_expires", p.getScareTime() == 0, "39 trailing updates");
        inside.setAttackTarget(player);
        frame(p, 0);
        check("fear_stays_expired", inside.getAttackTarget() == player, "no permanent fear");
        net.minecraft.entity.monster.EntitySlime slime = add(
            new net.minecraft.entity.monster.EntitySlime(world),
            0,
            180,
            12);
        slime.setAttackTarget(player);
        p.setAnimation(EntityTasmanianDevil.ANIMATION_HOWL);
        frame(p, 5);
        check("not_all_imob", slime.getAttackTarget() == player, "modern Slime is not Monster");
        p.setNoAI(true);
        check(
            "noai_clears_howl",
            p.getAnimation() == IAnimatedEntity.NO_ANIMATION && p.getScareTime() == 0,
            "cancel future AI effects");
        p.setNoAI(false);
        NBTTagCompound n = new NBTTagCompound();
        p.writeEntityToNBT(n);
        n.setBoolean("Sitting", true);
        n.setInteger("RestTime", 49);
        n.setInteger("MaxRestTime", 50);
        p.readEntityFromNBT(n);
        frame(p, 0);
        NBTTagCompound rest = new NBTTagCompound();
        p.writeEntityToNBT(rest);
        check("rest_boundary", p.isSitting(), "strict greater-than expiry; " + rest);
        frame(p, 0);
        p.writeEntityToNBT(rest);
        check(
            "rest_expires",
            rest.getInteger("RestTime") <= 1 && rest.getInteger("MaxRestTime") >= 75,
            "51 exceeds50; may immediately choose another idle rest; " + rest);
        p.setAnimation(EntityTasmanianDevil.ANIMATION_ATTACK);
        p.writeEntityToNBT(n);
        p.readEntityFromNBT(n);
        check(
            "no_attack_replay",
            p.getAnimation() == IAnimatedEntity.NO_ANIMATION && p.getAttackTarget() == null,
            "no saved hostile impulse");
        p.setDead();
        // The engine calls getCanSpawnHere BEFORE insertion. An inserted animal collides with itself.
        p = new EntityTasmanianDevil(world);
        p.setPosition(x - 10.5, 180, z + 10.5);
        world.setBlock(x - 11, 180, z + 11, Blocks.glowstone, 0, 2);
        world.setLightValue(net.minecraft.world.EnumSkyBlock.Block, x - 11, 180, z + 10, 15);
        check(
            "valid_spawn",
            p.getCanSpawnHere(),
            "grass/light/full collision volume light=" + world.getBlockLightValue(x - 11, 180, z + 10)
                + " entities="
                + world.checkNoEntityCollision(p.boundingBox)
                + " collisions="
                + world.getCollidingBoundingBoxes(p, p.boundingBox)
                    .size()
                + " base="
                + world.getBlock(x - 11, 179, z + 10)
                + " box="
                + p.boundingBox);
        world.setBlock(x - 11, 180, z + 10, Blocks.stone, 0, 2);
        check("clipped_spawn_rejected", !p.getCanSpawnHere(), "negative coordinates floor correctly");
        world.setBlockToAir(x - 11, 180, z + 10);
        world.setBlockToAir(x - 11, 180, z + 11);
        world.setBlockToAir(x + 3, 180, z + 10);
        world.setBlockToAir(x + 3, 181, z + 10);
    }

    private void setupLive() {
        hunter = devil(-30, -30);
        herd = devil(-36, -30);
        hunter.setCustomNameTag("TasmanianTraceHunter");
        herd.setCustomNameTag("TasmanianTraceHerd");
        prey = add(new EntityChicken(world) {

            @Override
            public boolean isAIEnabled() {
                return true;
            }

            @Override
            protected void updateAITasks() {}
        }, -12, 180, -30);
        prey.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        prey.setHealth(200);
        hunter.setAttackTarget(prey);
        for (int dx = -22; dx <= -20; dx++)
            for (int dz = -32; dz <= -28; dz++) world.setBlock(x + dx, 180, z + dz, Blocks.stone, 0, 2);
        roarer = devil(-24, 24);
        roarer.setAnimation(EntityTasmanianDevil.ANIMATION_HOWL);
        fleeing = add(new EntityZombie(world), -18, 180, 24);
        fleeing.setAttackTarget(player);
        collector = devil(40, 0);
        collector.setCustomNameTag("TasmanianTraceCollector");
        collector.setHealth(5);
        collector.setSitting(true);
        liveBone = food(new ItemStack(Items.bone), 44, 0);
        liveMeat = null;
        parentA = devil(23, 24);
        parentB = devil(25, 24);
        parentA.func_146082_f(player);
        parentB.func_146082_f(player);
        lastYaw = hunter.rotationYaw;
        live = true;
        MobRewind.LOG.info("[TasmanianQA] LIVE_BEGIN x={} z={} ticks=1200", x, z);
    }

    @SubscribeEvent
    public void action(TasmanianActionEvent e) {
        if (!active || live) return;
        if (e.kind == veto) e.setCanceled(true);
        if (hookMode == 1 && e.subject == player) held(new ItemStack(Items.stick));
        if (hookMode == 2 && (e.kind == Kind.FEED || e.kind == Kind.HOWL)) {
            ItemStack stack = e.subject instanceof EntityItem ? ((EntityItem) e.subject).getEntityItem()
                : player.getHeldItem();
            stack.setTagCompound(new NBTTagCompound());
            stack.getTagCompound()
                .setBoolean("ExternalEdit", true);
        }
        if (hookMode == 3 && e.subject == player) nestedResult = ((EntityTasmanianDevil) e.actor).interact(player);
        if (hookMode == 4) ((EntityTasmanianDevil) e.actor).setNoAI(true);
        if (hookMode == 5 && e.kind == Kind.BREED)
            ((EntityTasmanianDevil) e.subject).setAnimation(EntityTasmanianDevil.ANIMATION_HOWL);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && e.entityLiving == vetoHurt) e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (!active || e.world != world) return;
        if (e.entity instanceof EntityTasmanianDevil && ((EntityTasmanianDevil) e.entity).isChild()) {
            if (joinMode == 3) {
                e.setCanceled(true);
                return;
            }
            if (joinMode == 4) nestedResult = hookActor.breedWith(hookMate);
            if (joinMode == 5) {
                hookActor.setGrowingAge(123);
                e.setCanceled(true);
                return;
            }
            births++;
            if (live) bred = true;
            owned.add(e.entity);
        }
        if (!(e.entity instanceof EntityItem)) return;
        ItemStack stack = ((EntityItem) e.entity).getEntityItem();
        boolean meal = stack.getItem() == Items.dye && stack.getItemDamage() == 15;
        boolean bucket = stack.getItem() == Items.bucket;
        if (!meal && !bucket) return;
        if (joinMode == 1 || joinMode == 2 && bonemeal >= 1) {
            e.setCanceled(true);
            return;
        }
        if (meal) bonemeal += stack.stackSize;
        if (bucket) buckets += stack.stackSize;
        owned.add(e.entity);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || !live || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(hunter.rotationYaw - lastYaw)));
            lastYaw = hunter.rotationYaw;
            maxSpeed = Math.max(maxSpeed, Math.sqrt(hunter.motionX * hunter.motionX + hunter.motionZ * hunter.motionZ));
            herdHunt |= herd.getAttackTarget() == prey;
            feared |= fleeing.getAttackTarget() == null && roarer.getScareTime() > 0;
            maxFlee = Math.max(maxFlee, fleeing.getDistanceToEntity(roarer));
            if (liveBone.isDead && !boneEaten) {
                boneEaten = true;
                liveMeat = food(new ItemStack(Items.beef), collector.posX - x - 3, collector.posZ - z);
            }
            healed |= collector.getHealth() >= 10;
            if (ticks % 100 == 0 && liveMeat != null) MobRewind.LOG.info(
                "[TasmanianQA] FOOD collector={},{},{} sit={} bask={} target={} path={} item={},{},{} dead={} age={}",
                collector.posX,
                collector.posY,
                collector.posZ,
                collector.isSitting(),
                collector.isBasking(),
                collector.getAttackTarget(),
                collector.getNavigator()
                    .getPath(),
                liveMeat.posX,
                liveMeat.posY,
                liveMeat.posZ,
                liveMeat.isDead,
                liveMeat.ticksExisted);
            if (ticks % 40 == 0) MobRewind.LOG.info(
                "[TasmanianQA] LIVE tick={} preyHP={} herd={} fear={} maxFlee={} bone={} meat={} hp={} pos={},{},{} yaw={} maxYaw={} breed={}",
                ticks,
                prey.getHealth(),
                herdHunt,
                feared,
                maxFlee,
                boneEaten,
                liveMeat == null ? "absent" : liveMeat.isDead,
                collector.getHealth(),
                hunter.posX,
                hunter.posY,
                hunter.posZ,
                hunter.rotationYaw,
                maxYaw,
                bred);
            if (ticks >= 1200) {
                check(
                    "live_terrain_predation",
                    prey.getHealth() < 200,
                    "actual movement/clip/damage hp=" + prey.getHealth());
                check("live_herd", herdHunt, "unforced secondary target");
                check("live_fear_clear", feared, "actual world-tick howl");
                check("live_flee", maxFlee > 8, "initial6 max=" + maxFlee);
                check("live_bone", boneEaten, "real item selection and collection");
                check("live_meat", healed && liveMeat != null && liveMeat.isDead, "real dropped-meat heal");
                check(
                    "live_breed",
                    bred && !parentA.isInLove() && !parentB.isInLove(),
                    "actual offspring; no forced breed call");
                check("live_yaw", maxYaw <= 15.01F, "single owner max=" + maxYaw);
                check(
                    "live_survival",
                    hunter.isEntityAlive() && herd.isEntityAlive()
                        && parentA.isEntityAlive()
                        && parentB.isEntityAlive()
                        && hunter.getHealth() == 14
                        && herd.getHealth() == 14
                        && parentA.getHealth() == 14
                        && parentB.getHealth() == 14,
                    "no terrain damage; speed=" + maxSpeed);
                finish();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[TasmanianQA] EXCEPTION", t);
        finish();
    }

    private void finish() {
        active = live = milkProvider = false;
        MobRewind.LOG.info("[TasmanianQA] SUMMARY passed={} failed={}", passed, failed);
        for (Entity e : new ArrayList<>(owned)) e.setDead();
        owned.clear();
        if (player != null && world != null) world.playerEntities.remove(player);
        player = null;
        for (QaChunkLease lease : leases) lease.close();
        leases.clear();
        veto = null;
        vetoHurt = null;
        hookMode = joinMode = 0;
    }
}

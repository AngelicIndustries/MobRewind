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
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.potion.PotionEffect;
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
import org.fentanylsolutions.mobrewind.api.tiger.TigerActionEvent;
import org.fentanylsolutions.mobrewind.api.tiger.TigerActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.tiger.TigerRegistry;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Explicit debug fixture: native callbacks, persistence, foliage physics and unforced pursuit. */
public final class TigerQaCommand extends CommandBase {

    private WorldServer w;
    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private boolean active, live, leaped, held, bit, born, denyBirth;
    private int x, z, ticks, passed, failed, mutation;
    private Kind veto;
    private EntityLivingBase hurtVeto;
    private FakePlayer player;
    private EntityTiger hunter, parentA, parentB;
    private EntityCow cow;
    private float previousYaw, maxYaw;
    private double maxSpeed;

    public String getCommandName() {
        return "mobrewind_tigerqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_tigerqa <start|status|cleanup>";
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
            if (active) throw new CommandException("TigerQA already active");
            w = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = w.getSpawnPoint().posX - 14000;
            z = w.getSpawnPoint().posZ - 14000;
            active = true;
            live = leaped = held = bit = born = false;
            passed = failed = ticks = mutation = 0;
            maxYaw = 0;
            maxSpeed = 0;
            try {
                lease.around(w, x, z);
                for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) for (int y = 178; y <= 189; y++)
                    w.setBlock(x + dx, y, z + dz, y < 180 ? Blocks.stone : Blocks.air, 0, 2);
                player = new FakePlayer(w, new GameProfile(UUID.randomUUID(), "TigerQaPlayer"));
                player.playerNetServerHandler = new NetHandlerPlayServer(
                    MinecraftServer.getServer(),
                    new NetworkManager(false),
                    player);
                player.setGameType(WorldSettings.GameType.SURVIVAL);
                add(player, 0, 0);
                controlled();
                clearOwned();
                setupLive();
            } catch (Throwable t) {
                error(t);
            }
        }
        s.addChatMessage(new ChatComponentText("TigerQA active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double dz) {
        e.setPosition(x + dx, 180, z + dz);
        if (!w.spawnEntityInWorld(e)) throw new IllegalStateException("Fixture join denied");
        owned.add(e);
        return e;
    }

    private EntityTiger tiger(double dx, double dz) {
        EntityTiger a = add(new EntityTiger(w), dx, dz);
        a.setCustomNameTag("TigerQA");
        a.func_110163_bv();
        return a;
    }

    private EntityCow cow(double dx, double dz) {
        EntityCow c = add(new EntityCow(w) {

            protected void updateAITasks() {}
        }, dx, dz);
        c.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(500);
        c.setHealth(500);
        return c;
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[TigerQA] {} {}", ok ? "PASS" : "FAIL", name);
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

    private static void invoke(Object o, String name) throws Exception {
        java.lang.reflect.Method m = o.getClass()
            .getDeclaredMethod(name);
        m.setAccessible(true);
        m.invoke(o);
    }

    private void hand(ItemStack s) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, s);
    }

    @SubscribeEvent
    public void action(TigerActionEvent e) {
        if (!active || !owned.contains(e.tiger)) return;
        if (e.kind == veto) e.setCanceled(true);
        if (e.kind == Kind.FEED && mutation == 1 && e.subject == player) {
            mutation = 0;
            hand(new ItemStack(Items.diamond));
        }
        if (e.kind == Kind.ATTACK && mutation == 2) {
            mutation = 0;
            e.tiger.setAttackTarget(null);
        }
        if (e.kind == Kind.FEED && mutation == 3 && e.subject instanceof EntityItem) {
            mutation = 0;
            e.tiger.acceptDroppedFood((EntityItem) e.subject);
        }
        if (e.kind == Kind.FEED && mutation == 4 && e.subject instanceof EntityItem) {
            mutation = 0;
            e.subject.getEntityData()
                .setString(
                    "MobRewindThrowerUUID",
                    UUID.randomUUID()
                        .toString());
        }
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && e.entityLiving == hurtVeto) e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (!active || e.world != w) return;
        if (e.entity instanceof EntityTiger && ((EntityTiger) e.entity).isChild()
            && Math.abs(e.entity.posX - x) < 24
            && Math.abs(e.entity.posZ - z) < 24) {
            if (denyBirth) e.setCanceled(true);
            else if (live) {
                born = true;
                owned.add(e.entity);
            }
        }
    }

    private void controlled() throws Exception {
        EntityTiger a = tiger(0, 2);
        EntityCow v = cow(0, 4);
        check(
            "stats",
            a.getMaxHealth() == 50 && a.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getBaseValue() == 12
                && near(
                    a.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getBaseValue(),
                    .25F)
                && a.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue() == 86);
        check("dimensions", near(a.width, 1.45F) && near(a.height, 1.2F));
        a.setGrowingAge(-24000);
        check("baby_half", near(a.width, .725F) && near(a.height, .6F));
        a.setGrowingAge(0);
        check(
            "food_tags",
            TigerRegistry.meat(new ItemStack(Items.porkchop)) && !TigerRegistry.meat(new ItemStack(Items.rotten_flesh))
                && !TigerRegistry.meat(new ItemStack(Items.fish))
                && a.isBreedingItem(new ItemStack(ModItems.ACACIA_BLOSSOM))
                && !a.isBreedingItem(new ItemStack(Items.porkchop)));
        check(
            "chances",
            near(TigerRegistry.blessingChance(new ItemStack(Items.porkchop)), .4F)
                && near(TigerRegistry.blessingChance(new ItemStack(Items.chicken)), .3F)
                && near(TigerRegistry.blessingChance(new ItemStack(Items.beef)), .1F));
        a.setRunning(true);
        check(
            "run_speed_step",
            near(
                a.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue(),
                .4F) && near(a.stepHeight, 1));
        a.setRunning(false);
        check(
            "walk_speed_step",
            near(
                a.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue(),
                .25F) && near(a.stepHeight, .6F));
        float hp = a.getHealth();
        a.attackEntityFrom(DamageSource.fall, 100);
        check("fall_immune", a.getHealth() == hp);
        a.setAttackTarget(v);
        a.beginPaw(v);
        a.setAnimationTick(7);
        a.tickAttack();
        check("paw_wait7", v.getHealth() == 500);
        a.setAnimationTick(8);
        a.tickAttack();
        check("paw_frame8", v.getHealth() >= 489 && v.getHealth() <= 493);
        hp = v.getHealth();
        a.tickAttack();
        check("paw_once", v.getHealth() == hp);
        a.setAnimation(EntityTiger.NO_ANIMATION);
        a.beginLeap(v);
        a.setAnimationTick(15);
        v.hurtResistantTime = 0;
        hurtVeto = v;
        hp = v.getHealth();
        a.tickAttack();
        hurtVeto = null;
        check("veto_no_capture", v.getHealth() == hp && !a.isHolding());
        a.setAnimation(EntityTiger.NO_ANIMATION);
        a.beginPaw(v);
        a.setAnimationTick(8);
        v.hurtResistantTime = 0;
        mutation = 2;
        a.tickAttack();
        check("changed_victim_no_hit", v.getHealth() == hp && a.getAttackTarget() == null);
        a.setAttackTarget(v);
        a.setAnimation(EntityTiger.NO_ANIMATION);
        a.beginLeap(v);
        a.setAnimationTick(15);
        v.hurtResistantTime = 0;
        veto = Kind.GRAPPLE;
        a.tickAttack();
        veto = null;
        check("grapple_veto", !a.isHolding() && v.getHealth() == hp - 2);
        a.setAnimation(EntityTiger.NO_ANIMATION);
        a.beginLeap(v);
        a.setAnimationTick(15);
        v.hurtResistantTime = 0;
        a.tickAttack();
        check("accepted_leap_grab", a.isHolding());
        v.hurtResistantTime = 0;
        hp = v.getHealth();
        invoke(a, "tickHold");
        check("hold_immediate", v.getHealth() >= hp - 6 && v.getHealth() <= hp - 5 && a.getHoldTime() == 1);
        check(
            "bounded_pull",
            Math.sqrt(v.motionX * v.motionX + v.motionY * v.motionY + v.motionZ * v.motionZ) <= .60001);
        hp = v.getHealth();
        for (int i = 0; i < 19; i++) invoke(a, "tickHold");
        check("hold_wait19", v.getHealth() == hp);
        v.hurtResistantTime = 0;
        invoke(a, "tickHold");
        check("hold_frame20", v.getHealth() <= hp - 5);
        field(a, "holdTime", 100);
        invoke(a, "tickHold");
        check("hold_expires101", !a.isHolding() && a.getHoldTime() == 0);
        a.setAnimation(EntityTiger.NO_ANIMATION);
        a.beginLeap(v);
        a.setAnimationTick(15);
        v.hurtResistantTime = 0;
        a.tickAttack();
        field(a, "holdTime", 37);
        NBTTagCompound holdSave = new NBTTagCompound();
        a.writeToNBT(holdSave);
        EntityTiger restored = new EntityTiger(w);
        restored.readFromNBT(holdSave);
        check("saved_hold_identity_pending", restored.isResolvingHold() && restored.getHoldTime() == 37);
        hp = v.getHealth();
        invoke(restored, "tickHold");
        check(
            "saved_hold_rebind_no_extra_hit",
            restored.isHolding() && restored.getAttackTarget() == v
                && restored.getHoldTime() == 38
                && v.getHealth() == hp);
        restored.setNoAI(true);
        veto = Kind.GRAPPLE;
        double pullX = v.motionX, pullY = v.motionY, pullZ = v.motionZ;
        invoke(a, "tickHold");
        veto = null;
        check(
            "revoked_hold_releases_without_pull",
            !a.isHolding() && v.motionX == pullX && v.motionY == pullY && v.motionZ == pullZ);
        a.setAnimation(EntityTiger.NO_ANIMATION);
        a.beginPaw(v);
        com.github.alexthe666.citadel.animation.AnimationHandler.INSTANCE.updateAnimations(a);
        a.setAnimationTick(8);
        v.hurtResistantTime = 0;
        a.tickAttack();
        check("broadcast_preserves_bound_victim", v.getHealth() < hp);
        a.setAnimation(EntityTiger.NO_ANIMATION);
        v.setPosition(a.posX, a.posY, a.posZ + 25);
        field(a, "jumpCooldown", 70);
        for (int i = 0; i < 40; i++) {
            a.ticksExisted = 100 + i;
            a.combatTick();
        }
        NBTTagCompound cadence = new NBTTagCompound();
        a.writeToNBT(cadence);
        check("cooldown_halfrate", cadence.getInteger("JumpCooldown") == 50);
        a.ticksExisted = 0;
        v.setPosition(x, 180, z + 4);
        v.addPotionEffect(new PotionEffect(ModEffects.TIGERS_BLESSING.id, 12000));
        a.setAttackTarget(v);
        check("blessed_not_target", a.getAttackTarget() == null);
        v.removePotionEffect(ModEffects.TIGERS_BLESSING.id);
        a.setAttackTarget(v);
        a.setAnimation(EntityTiger.NO_ANIMATION);
        a.beginLeap(v);
        a.setAnimationTick(15);
        v.hurtResistantTime = 0;
        a.tickAttack();
        a.setNoAI(true);
        check("noai_clears_capture", !a.isHolding() && a.getAttackTarget() == null);
        a.setNoAI(false);
        a.setAnimation(EntityTiger.NO_ANIMATION);
        player.addPotionEffect(new PotionEffect(ModEffects.TIGERS_BLESSING.id, 12000));
        a.hurtResistantTime = 0;
        a.attackEntityFrom(DamageSource.causePlayerDamage(player), 1);
        check("hurt_strips_blessing", !EntityTiger.blessed(player));
        a.setAttackTarget(null);
        a.setHealth(20);
        hand(new ItemStack(ModItems.ACACIA_BLOSSOM, 2));
        veto = Kind.FEED;
        check("feeding_veto", !a.interact(player) && player.getHeldItem().stackSize == 2 && !a.isInLove());
        veto = null;
        mutation = 1;
        check(
            "changed_hand_not_consumed",
            !a.interact(player) && player.getHeldItem()
                .getItem() == Items.diamond);
        hand(new ItemStack(ModItems.ACACIA_BLOSSOM, 2));
        a.setGrowingAge(-24000);
        check("baby_feed", a.interact(player) && a.getGrowingAge() == -21600 && player.getHeldItem().stackSize == 1);
        a.setGrowingAge(-24000);
        hand(new ItemStack(ModItems.ACACIA_BLOSSOM, 2));
        veto = Kind.FEED;
        MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.EntityInteractEvent(player, a));
        check("baby_event_veto_before_efr", a.getGrowingAge() == -24000 && player.getHeldItem().stackSize == 2);
        veto = null;
        MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.EntityInteractEvent(player, a));
        check("baby_event_paid_once", a.getGrowingAge() == -21600 && player.getHeldItem().stackSize == 1);
        a.setGrowingAge(0);
        check("adult_blossom_love", a.interact(player) && a.isInLove());
        EntityItem food = add(new EntityItem(w, 0, 0, 0, new ItemStack(Items.porkchop, 64)), 0, 2.5);
        food.ticksExisted = 20;
        food.getEntityData()
            .setString(
                "MobRewindThrowerUUID",
                player.getUniqueID()
                    .toString());
        check("breeding_over_food", !a.acceptDroppedFood(food) && food.getEntityItem().stackSize == 64);
        a.resetInLove();
        a.setHealth(20);
        mutation = 4;
        check(
            "changed_thrower_not_consumed",
            !a.acceptDroppedFood(food) && food.getEntityItem().stackSize == 64 && a.getHealth() == 20);
        food.getEntityData()
            .setString(
                "MobRewindThrowerUUID",
                player.getUniqueID()
                    .toString());
        mutation = 3;
        check(
            "food_paid_once",
            a.acceptDroppedFood(food) && food.getEntityItem().stackSize == 63 && a.getHealth() == 25);
        for (int i = 0; i < 48 && !EntityTiger.blessed(player); i++) a.acceptDroppedFood(food);
        check(
            "thrower_blessing",
            EntityTiger.blessed(player) && player.getActivePotionEffect(ModEffects.TIGERS_BLESSING)
                .getDuration() == 12000);
        a.setWhite(true);
        a.setHealth(17);
        a.setSleeping(true);
        field(a, "maxSitTime", 650);
        field(a, "sittingTime", 123);
        a.setRemainingPersistentAngerTime(777);
        NBTTagCompound n = new NBTTagCompound();
        a.writeToNBT(n);
        EntityTiger copy = new EntityTiger(w);
        copy.readFromNBT(n);
        check("saved_form_health", copy.isWhite() && copy.isSleeping() && copy.getHealth() == 17);
        check(
            "saved_timers",
            copy.getRemainingPersistentAngerTime() == 777 && n.getInteger("RestTime") == 123
                && n.getInteger("MaxRestTime") == 650);
        a.wake();
        a.setAttackTarget(null);
        a.setGrowingAge(0);
        a.func_146082_f(player);
        EntityTiger b = tiger(1, 2);
        b.func_146082_f(player);
        denyBirth = true;
        check(
            "rejected_birth_refunded",
            !a.breedWith(b) && a.getGrowingAge() == 0 && b.getGrowingAge() == 0 && a.isInLove() && b.isInLove());
        denyBirth = false;
        a.resetInLove();
        b.resetInLove();
        a.setNoAI(true);
        a.setPosition(x + 10.5, 180, z + 10.5);
        w.setBlock(x + 10, 180, z + 10, Blocks.leaves, 0, 2);
        check(
            "leaf_collision_pass",
            a.blockCollisions(a.boundingBox)
                .isEmpty()
                && w.getCollidingBoundingBoxes(a, a.boundingBox)
                    .isEmpty());
        a.moveEntity(1, 0, 0);
        check("leaf_physics_pass", near(a.posX, x + 11.5) && w.getBlock(x + 10, 180, z + 10) == Blocks.leaves);
        w.setBlock(x + 11, 180, z + 10, Blocks.stone, 0, 2);
        check(
            "stone_collision_kept",
            !a.blockCollisions(a.boundingBox)
                .isEmpty());
        w.setBlockToAir(x + 11, 180, z + 10);
        w.setBlockToAir(x + 10, 180, z + 10);
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) {
            net.minecraft.block.Block bamboo = ganymedes01.etfuturum.ModBlocks.BAMBOO.get();
            w.setBlock(x + 11, 180, z + 10, bamboo, 0, 2);
            check(
                "efr_bamboo_pass",
                a.blockCollisions(a.boundingBox)
                    .isEmpty());
            w.setBlockToAir(x + 11, 180, z + 10);
        }
        v.addPotionEffect(new PotionEffect(ModEffects.FEAR.id, 100));
        v.motionY = .4;
        ModEffects.FEAR.performEffect(v, 0);
        check(
            "fear_freezes",
            v.motionY == 0 && near(
                v.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue(),
                0));
        v.removePotionEffect(ModEffects.FEAR.id);
        net.minecraft.entity.monster.EntityZombie observer = add(
            new net.minecraft.entity.monster.EntityZombie(w),
            20,
            10);
        a.setPosition(x + 10, 180, z + 10);
        a.setStealth(false);
        VisibilityGoal visibility = new VisibilityGoal(observer);
        check("normal_detection", visibility.accepts(a));
        a.setStealth(true);
        check("stealth_detection_reduced", !visibility.accepts(a));
        observer.setAttackTarget(a);
        check("stealth_keeps_existing_hostility", visibility.accepts(a));
        a.setStealth(false);
        a.setNoAI(false);
        a.setPosition(x + 3, 180, z + 2);
        a.setAnimation(EntityTiger.NO_ANIMATION);
        a.setAttackTarget(null);
        player.addPotionEffect(new PotionEffect(ModEffects.TIGERS_BLESSING.id, 12000));
        net.minecraftforge.event.entity.player.AttackEntityEvent assist = new net.minecraftforge.event.entity.player.AttackEntityEvent(
            player,
            v);
        new org.fentanylsolutions.mobrewind.common.event.TigerEvents().attack(assist);
        check("blessing_assists_player_attack", a.getAttackTarget() == v);
        a.setAttackTarget(null);
        assist.setCanceled(true);
        new org.fentanylsolutions.mobrewind.common.event.TigerEvents().attack(assist);
        check("canceled_assist_ignored", a.getAttackTarget() == null);
        int habitats = 0;
        for (net.minecraft.world.biome.BiomeGenBase biome : net.minecraft.world.biome.BiomeGenBase.getBiomeGenArray())
            if (TigerRegistry.habitat(biome)) habitats++;
        if (cpw.mods.fml.common.Loader.isModLoaded("BiomesOPlenty")) check("bop_exact_habitats", habitats == 2);
        check("ordinary_jungle_excluded", !TigerRegistry.habitat(net.minecraft.world.biome.BiomeGenBase.jungle));
        EntityTiger walker = tiger(10.5, 10.5);
        walker.onGround = true;
        walker.getNavigator()
            .tryMoveToXYZ(x + 13.5, 180, z + 13.5, 1);
        walker.getNavigator()
            .onUpdateNavigation();
        net.minecraft.pathfinding.PathEntity path = walker.getNavigator()
            .getPath();
        check("clear_corridor_shortcut", path != null && path.getCurrentPathIndex() == path.getCurrentPathLength() - 1);
        walker.getNavigator()
            .clearPathEntity();
        // Keep the destination clear of the adult's1.45-wide box; block only the diagonal corridor.
        w.setBlock(x + 12, 180, z + 11, Blocks.stone);
        walker.getNavigator()
            .tryMoveToXYZ(x + 13.5, 180, z + 13.5, 1);
        walker.getNavigator()
            .onUpdateNavigation();
        path = walker.getNavigator()
            .getPath();
        MobRewind.LOG.info(
            "[TigerQA] WALL path={} index={} length={} collisions={} block={} box={}",
            path,
            path == null ? -1 : path.getCurrentPathIndex(),
            path == null ? -1 : path.getCurrentPathLength(),
            walker.blockCollisions(
                walker.boundingBox.getOffsetBoundingBox(0, .001, 0)
                    .addCoord(3, 0, 3))
                .size(),
            w.getBlock(x + 12, 180, z + 11),
            walker.boundingBox);
        check("shortcut_preserves_wall", path != null && path.getCurrentPathIndex() < path.getCurrentPathLength() - 1);
        w.setBlockToAir(x + 12, 180, z + 11);
    }

    private static final class VisibilityGoal extends net.minecraft.entity.ai.EntityAITarget {

        VisibilityGoal(net.minecraft.entity.EntityCreature creature) {
            super(creature, false, false);
        }

        public boolean shouldExecute() {
            return false;
        }

        boolean accepts(EntityLivingBase target) {
            return isSuitableTarget(target, false);
        }
    }

    private void setupLive() {
        live = true;
        hunter = tiger(-18, 0);
        cow = cow(3, 0);
        hunter.setAttackTarget(cow);
        previousYaw = hunter.rotationYaw;
        parentA = tiger(-5, -18);
        parentB = tiger(-2, -18);
        parentA.func_146082_f(null);
        parentB.func_146082_f(null);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || !live || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            leaped |= hunter.getAnimation() == EntityTiger.ANIMATION_LEAP;
            held |= hunter.isHolding();
            bit |= cow.getHealth() < 500;
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(hunter.rotationYaw - previousYaw)));
            previousYaw = hunter.rotationYaw;
            maxSpeed = Math.max(
                maxSpeed,
                Math.sqrt(
                    // Bound deliberate travel/launch, not vanilla terminal velocity after leaving the platform.
                    hunter.motionX * hunter.motionX + Math.max(0, hunter.motionY) * Math.max(0, hunter.motionY)
                        + hunter.motionZ * hunter.motionZ));
            if (ticks % 20 == 0) MobRewind.LOG.info(
                "[TigerQA] LIVE tick={} hp={} hold={} born={} yawMax={} speedMax={}",
                ticks,
                cow.getHealth(),
                held,
                born,
                maxYaw,
                maxSpeed);
            if (ticks >= 600) {
                check("live_leap", leaped);
                check("live_hold", held);
                check("live_damage", bit);
                check("live_breeding", born);
                check("bounded_yaw", maxYaw <= 15.01);
                check("bounded_launch_speed", maxSpeed < 3.1);
                finish();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void clearOwned() {
        for (Entity e : new ArrayList<>(owned)) {
            e.setDead();
            if (e instanceof FakePlayer) w.removePlayerEntityDangerously(e);
        }
        owned.clear();
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[TigerQA] ERROR", t);
        finish();
    }

    private void finish() {
        if (!active) return;
        active = live = false;
        denyBirth = false;
        hurtVeto = null;
        veto = null;
        mutation = 0;
        clearOwned();
        lease.close();
        MobRewind.LOG.info("[TigerQA] SUMMARY passed={} failed={}", passed, failed);
    }
}

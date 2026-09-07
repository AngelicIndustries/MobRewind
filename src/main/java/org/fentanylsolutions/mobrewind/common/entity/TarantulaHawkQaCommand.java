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
import net.minecraft.entity.monster.EntitySpider;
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
import org.fentanylsolutions.mobrewind.api.tarantulahawk.TarantulaHawkActionEvent;
import org.fentanylsolutions.mobrewind.api.tarantulahawk.TarantulaHawkActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.tarantulahawk.TarantulaHawkRegistry;
import org.fentanylsolutions.mobrewind.common.effect.HawkStingLifecycle;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Explicit disposable fixture, including an unforced full-length2400tick brood cycle. */
public final class TarantulaHawkQaCommand extends CommandBase {

    private WorldServer w;
    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private boolean active, live, denyBirth, stung, carried, buried, born;
    private int x, z, ticks, passed, failed, mutation, births;
    private Kind veto;
    private EntityLivingBase hurtVeto;
    private FakePlayer player;
    private EntityTarantulaHawk hunter, grub;
    private EntitySpider prey;
    private float previousYaw, maxYaw;
    private double maxSpeed, minPreyY;

    public String getCommandName() {
        return "mobrewind_hawkqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_hawkqa <start|status|cleanup>";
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
            if (active) throw new CommandException("HawkQA already active");
            w = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = w.getSpawnPoint().posX - 15000;
            z = w.getSpawnPoint().posZ - 15000;
            active = true;
            live = denyBirth = stung = carried = buried = born = false;
            ticks = passed = failed = mutation = births = 0;
            maxYaw = 0;
            maxSpeed = 0;
            minPreyY = 180;
            try {
                lease.around(w, x, z);
                for (int dx = -28; dx <= 28; dx++) for (int dz = -28; dz <= 28; dz++) for (int y = 176; y <= 192; y++)
                    w.setBlock(x + dx, y, z + dz, y < 179 ? Blocks.stone : y == 179 ? Blocks.sand : Blocks.air, 0, 2);
                player = new FakePlayer(w, new GameProfile(UUID.randomUUID(), "HawkQaPlayer"));
                player.playerNetServerHandler = new NetHandlerPlayServer(
                    MinecraftServer.getServer(),
                    new NetworkManager(false),
                    player);
                player.setGameType(WorldSettings.GameType.SURVIVAL);
                add(player, 0, 0);
                controlled();
                extraChecks();
                clearOwned();
                setupLive();
            } catch (Throwable t) {
                error(t);
            }
        }
        s.addChatMessage(
            new ChatComponentText(
                "HawkQA active=" + active + " ticks=" + ticks + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double dz) {
        e.setPosition(x + dx, 180, z + dz);
        owned.add(e);
        if (!w.spawnEntityInWorld(e)) throw new IllegalStateException("Fixture join denied");
        return e;
    }

    private EntityTarantulaHawk hawk(double dx, double dz) {
        EntityTarantulaHawk a = add(new EntityTarantulaHawk(w), dx, dz);
        a.func_110163_bv();
        a.setCustomNameTag("HawkQA");
        return a;
    }

    private EntitySpider spider(double dx, double dz) {
        EntitySpider v = add(new EntitySpider(w), dx, dz);
        v.func_110163_bv();
        v.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(100);
        v.setHealth(100);
        return v;
    }

    private void tame(EntityTarantulaHawk a) {
        a.setTamed(true);
        a.func_152115_b(
            player.getUniqueID()
                .toString());
    }

    private void hand(ItemStack s) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, s);
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[HawkQA] {} {}", ok ? "PASS" : "FAIL", name);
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

    private static NBTTagCompound save(Entity e) {
        NBTTagCompound n = new NBTTagCompound();
        e.writeToNBT(n);
        return n;
    }

    private void arm(EntityTarantulaHawk a, EntityLivingBase v) throws Exception {
        field(a, "attackTimer", 0);
        a.attackProgress = 0;
        a.setAttackTarget(v);
        a.beginSting(v);
        a.attackProgress = 5;
        v.hurtResistantTime = 0;
    }

    @SubscribeEvent
    public void action(TarantulaHawkActionEvent e) {
        if (!active || e.hawk != null && !owned.contains(e.hawk)
            || e.hawk == null && e.subject != null && e.subject.worldObj != w) return;
        if (e.kind == veto) e.setCanceled(true);
        if (mutation == 1 && e.kind == Kind.TAME) {
            mutation = 0;
            hand(new ItemStack(Items.diamond));
        }
        if (mutation == 2 && e.kind == Kind.STING) {
            mutation = 0;
            e.hawk.setAttackTarget(null);
        }
        if (mutation == 3 && e.kind == Kind.FEED) {
            mutation = 0;
            e.hawk.interact(player);
        }
        if (mutation == 4 && e.kind == Kind.COMMAND) {
            mutation = 0;
            e.hawk.setCommand(2);
        }
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && e.entityLiving == hurtVeto) e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (!active || e.world != w
            || !(e.entity instanceof EntityTarantulaHawk)
            || !((EntityTarantulaHawk) e.entity).isChild()
            || Math.abs(e.entity.posX - x) > 32
            || Math.abs(e.entity.posZ - z) > 32
            || owned.contains(e.entity)) return;
        if (denyBirth) e.setCanceled(true);
        else {
            births++;
            if (live) born = true;
            owned.add(e.entity);
        }
    }

    private void controlled() throws Exception {
        EntityTarantulaHawk a = hawk(0, 2);
        check(
            "stats",
            a.getMaxHealth() == 18 && a.getTotalArmorValue() == 4
                && near(
                    a.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getBaseValue(),
                    .3));
        check("ground_dimensions", near(a.width, 1.2) && near(a.height, .9));
        double px = a.posX, pz = a.posZ;
        a.setFlying(true);
        check(
            "flight_dimensions_center_preserved",
            near(a.width, .9) && near(a.height, 1.5) && a.posX == px && a.posZ == pz);
        a.setGrowingAge(-24000);
        a.setFlying(true);
        check("grub_not_adult_flyer", !a.isFlying() && near(a.width, .6) && near(a.height, .45));
        a.setGrowingAge(0);
        a.setFlying(true);
        a.setPosition(px, 180.1, pz);
        a.motionY = -.01;
        invoke(a, "land");
        check("landing_floor_epsilon_clears_flight", !a.isFlying());
        a.setNoAI(true);
        a.setHealth(12);
        a.ticksExisted = 300;
        a.onUpdate();
        check("regeneration_300", a.getHealth() == 13);
        a.setFlying(false);
        a.setPosition(px, 180, pz);
        a.motionX = a.motionY = a.motionZ = 0;
        a.onGround = true;
        a.getJumpHelper()
            .setJumping();
        a.setJumping(true);
        a.setNoAI(true);
        a.onUpdate();
        check("noai_clears_queued_jump", a.posY <= 180.001);
        a.setHealth(18);
        a.setNoAI(false);
        a.setPosition(px, 180, pz);
        float hp = a.getHealth();
        a.hurtResistantTime = 0;
        check("cactus_immune", !a.attackEntityFrom(DamageSource.cactus, 5) && a.getHealth() == hp);
        a.setNether(true);
        check("nether_fireproof", a.isImmuneToFire());
        a.setNether(false);
        hand(new ItemStack(Items.spider_eye, 64));
        veto = Kind.TAME;
        check(
            "tame_veto_unpaid",
            !a.interact(player) && player.getHeldItem().stackSize == 64 && save(a).getInteger("SpiderFeedings") == 0);
        veto = null;
        mutation = 1;
        check(
            "tame_changed_hand_unpaid",
            !a.interact(player) && player.getHeldItem()
                .getItem() == Items.diamond);
        hand(new ItemStack(Items.spider_eye, 64));
        for (int i = 0; i < 14; i++) a.interact(player);
        check(
            "first14_never_tame",
            !a.isTamed() && save(a).getInteger("SpiderFeedings") == 14 && player.getHeldItem().stackSize == 50);
        for (int i = 14; i < 26 && !a.isTamed(); i++) a.interact(player);
        check("tame_by26", a.isTamed() && a.isOwner(player) && save(a).getInteger("SpiderFeedings") <= 26);
        a.setHealth(10);
        hand(new ItemStack(Blocks.red_flower, 3));
        mutation = 3;
        check(
            "heal_reentry_paid_once",
            a.interact(player) && a.getHealth() == 15 && player.getHeldItem().stackSize == 2);
        a.interact(player);
        check("heal_cap", a.getHealth() == 18 && player.getHeldItem().stackSize == 1);
        check("full_health_flower_unpaid", !a.interact(player) && player.getHeldItem().stackSize == 1);
        hand(null);
        veto = Kind.COMMAND;
        check("command_veto", !a.interact(player) && a.getCommand() == 0);
        veto = null;
        a.interact(player);
        check("command_follow", a.getCommand() == 1);
        a.interact(player);
        check("command_sit", a.getCommand() == 2 && a.isSitting());
        a.interact(player);
        mutation = 4;
        check("changed_command_not_reapplied", !a.interact(player) && a.getCommand() == 2);
        a.setCommand(0);
        player.setSneaking(true);
        hand(new ItemStack(Items.diamond, 2));
        check(
            "carry_single_payment",
            a.interact(player) && a.getHeldItem().stackSize == 1 && player.getHeldItem().stackSize == 1);
        int pending = TarantulaHawkWorldData.get(w)
            .pendingCount();
        check(
            "return_saved_delivery",
            a.interact(player) && a.getHeldItem() == null
                && TarantulaHawkWorldData.get(w)
                    .pendingCount() == pending + 1);
        player.capabilities.isCreativeMode = true;
        check("creative_carry_free", a.interact(player) && player.getHeldItem().stackSize == 1);
        a.setCurrentItemOrArmor(0, null);
        player.capabilities.isCreativeMode = false;
        player.setSneaking(false);
        a.setGrowingAge(-24000);
        hand(new ItemStack(Items.fermented_spider_eye, 2));
        veto = Kind.FEED;
        MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.EntityInteractEvent(player, a));
        check("baby_efr_veto", a.getGrowingAge() == -24000 && player.getHeldItem().stackSize == 2);
        veto = null;
        MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.EntityInteractEvent(player, a));
        check("baby_efr_payment_once", a.getGrowingAge() == -21600 && player.getHeldItem().stackSize == 1);
        EntityTarantulaHawk loaded = new EntityTarantulaHawk(w);
        loaded.readFromNBT(save(a));
        check(
            "baby_growth_debt_saved",
            loaded.getGrowingAge() == -21600 && save(loaded).getInteger("ForcedAge") == 2400);
        a.setGrowingAge(0);
        hand(new ItemStack(Items.fermented_spider_eye, 3));
        a.interact(player);
        EntityTarantulaHawk b = hawk(2, 2);
        tame(b);
        b.func_146082_f(player);
        veto = Kind.BREED;
        check("breed_veto_preserves_love", !a.breedWith(b) && a.isInLove() && b.isInLove());
        veto = null;
        int count = births;
        check(
            "breed_reserves_one_brood",
            a.breedWith(b) && a.hasBrood()
                && !b.hasBrood()
                && births == count
                && a.getGrowingAge() == 6000
                && b.getGrowingAge() == 6000);
        a.setAttackTarget(null);
        a.setNoAI(true);
        loaded.readFromNBT(save(a));
        check("paid_brood_survives_interrupt_reload", loaded.hasBrood());
        a.setNoAI(false);
        EntitySpider v = spider(0, 4);
        arm(a, v);
        a.attackProgress = 4;
        check("sting_waits_for_peak", !a.strike() && !HawkStingLifecycle.stung(v));
        a.attackProgress = 5;
        hurtVeto = v;
        check("denied_damage_no_sting", !a.strike() && !HawkStingLifecycle.stung(v) && a.hasBrood());
        hurtVeto = null;
        arm(a, v);
        mutation = 2;
        check("changed_target_no_sting", !a.strike() && !HawkStingLifecycle.stung(v));
        arm(a, v);
        hp = v.getHealth();
        check(
            "accepted_sting_amp1",
            a.strike() && near(v.getHealth(), hp - 5)
                && v.getActivePotionEffect(ModEffects.DEBILITATING_STING)
                    .getAmplifier() == 1
                && v.getActivePotionEffect(ModEffects.DEBILITATING_STING)
                    .getDuration() == 2400
                && !a.hasBrood());
        hp = v.getHealth();
        check("one_hit_per_windup", !a.strike() && v.getHealth() == hp);
        check("old_spider_voluntary_motion_zero", v.getAIMoveSpeed() == 0);
        a.hurtResistantTime = 0;
        hp = a.getHealth();
        check(
            "stung_arthropod_cannot_hurt_hawk",
            !a.attackEntityFrom(DamageSource.causeMobDamage(v), 4) && a.getHealth() == hp);
        veto = Kind.CAPTURE;
        check("capture_veto", !a.capture(v) && v.ridingEntity == null);
        veto = null;
        check("capture_mount", a.capture(v) && a.isDragging() && v.ridingEntity == a && !a.isFlying());
        field(a, "sandX", x);
        field(a, "sandY", 179);
        field(a, "sandZ", z + 2);
        a.ticksExisted = 2;
        double stage = v.posY;
        invoke(a, "buryBrain");
        check(
            "bury_first_step_ejects",
            a.isDigging() && v.ridingEntity == null && v.noClip && near(v.posY, stage - .05));
        for (int i = 1; i < 60; i++) {
            a.ticksExisted += 2;
            invoke(a, "buryBrain");
        }
        check("burial_depth3_at60_goal_ticks", near(v.posY, stage - 3));
        veto = Kind.BURY;
        invoke(a, "buryBrain");
        veto = null;
        check(
            "interrupted_burial_restores_host",
            !v.noClip && !a.isDigging()
                && v.posY >= 180
                && !v.getEntityData()
                    .hasKey("MobRewindHawkBurial"));
        a.setPosition(px, 180, pz);
        a.capture(v);
        field(a, "sandX", x);
        field(a, "sandY", 179);
        field(a, "sandZ", z + 2);
        invoke(a, "buryBrain");
        NBTTagCompound interrupted = save(a);
        interrupted.setBoolean("NoAI", true);
        a.releaseCapture(false);
        loaded.readFromNBT(interrupted);
        invoke(loaded, "resolveCapture");
        check(
            "loaded_noai_restores_owned_host",
            !v.noClip && v.posY >= 180 && !loaded.isDragging() && !loaded.isDigging());
        HawkStingLifecycle.beginBurial(v, a);
        v.setPosition(v.posX, 177, v.posZ);
        v.removePotionEffect(ModEffects.DEBILITATING_STING.id);
        new HawkStingLifecycle().tick(new net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent(v));
        check("cure_restores_burial", !v.noClip && v.posY >= 180 && v.getAIMoveSpeed() > 0);
        v.addPotionEffect(new PotionEffect(ModEffects.FEAR.id, 100));
        v.addPotionEffect(new PotionEffect(ModEffects.DEBILITATING_STING.id, 100));
        v.removePotionEffect(ModEffects.DEBILITATING_STING.id);
        check(
            "fear_modifier_independent",
            v.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getAttributeValue()
                < v.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue());
        v.removePotionEffect(ModEffects.FEAR.id);
        EntityCow c = add(new EntityCow(w), 5, 4);
        c.addPotionEffect(new PotionEffect(ModEffects.DEBILITATING_STING.id, 600));
        for (int i = 0; i < 30; i++) {
            c.hurtResistantTime = 0;
            ModEffects.DEBILITATING_STING.performEffect(c, 0);
        }
        check(
            "nonarthropod_half_health_floor",
            c.getHealth() == c.getMaxHealth() / 2 && near(
                c.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue(),
                c.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue()));
        v.setHealth(100);
        v.hurtResistantTime = 0;
        v.addPotionEffect(new PotionEffect(ModEffects.DEBILITATING_STING.id, 1, 0));
        ModEffects.DEBILITATING_STING.performEffect(v, 0);
        check("normal_expiry30", v.getHealth() == 70);
        v.removePotionEffect(ModEffects.DEBILITATING_STING.id);
        v.setHealth(100);
        v.hurtResistantTime = 0;
        v.addPotionEffect(new PotionEffect(ModEffects.DEBILITATING_STING.id, 1, 1));
        count = TarantulaHawkWorldData.get(w)
            .pendingCount();
        hurtVeto = v;
        ModEffects.DEBILITATING_STING.performEffect(v, 1);
        ModEffects.DEBILITATING_STING.performEffect(v, 1);
        hurtVeto = null;
        check(
            "hatch_independent_damage_once",
            v.getHealth() == 100 && TarantulaHawkWorldData.get(w)
                .pendingCount() == count + 1);
        TarantulaHawkWorldData d = TarantulaHawkWorldData.get(w);
        NBTTagCompound out = new NBTTagCompound();
        d.writeToNBT(out);
        d.readFromNBT(out);
        denyBirth = true;
        count = births;
        d.deliver(w);
        check("denied_hatch_retains_saved_delivery", births == count && d.pendingCount() == 1);
        denyBirth = false;
        d.deliver(w);
        d.deliver(w);
        check("hatch_retry_exactly_one", births == count + 1 && d.pendingCount() == 0);
        check(
            "desert_habitat_not_mesa",
            TarantulaHawkRegistry.habitat(net.minecraft.world.biome.BiomeGenBase.desert)
                && !TarantulaHawkRegistry.habitat(net.minecraft.world.biome.BiomeGenBase.mesa));
        ItemStack wings = new ItemStack(ModItems.TARANTULA_HAWK_ELYTRA);
        player.setCurrentItemOrArmor(3, wings);
        check(
            "wing_stats_provider",
            wings.getMaxDamage() == 800 && ((net.minecraft.item.ItemArmor) wings.getItem()).damageReduceAmount == 3
                && wings.getItem()
                    .getItemEnchantability() == 5
                && Class.forName("ganymedes01.etfuturum.items.equipment.ItemArmorElytra")
                    .getMethod("getElytra", EntityLivingBase.class)
                    .invoke(null, player) == wings);
        wings.setItemDamage(798);
        wings.damageItem(1, player);
        check(
            "broken_wings_retained",
            wings.stackSize == 1 && wings.getItemDamage() == 799
                && (Boolean) Class.forName("ganymedes01.etfuturum.items.equipment.ItemArmorElytra")
                    .getMethod("isBroken", ItemStack.class)
                    .invoke(null, wings));
        wings.damageItem(100, player);
        check("armor_damage_cannot_destroy_wings", wings.stackSize == 1 && wings.getItemDamage() == 799);
        check(
            "fragment_only_repair",
            wings.getItem()
                .getIsRepairable(wings, new ItemStack(ModItems.TARANTULA_HAWK_WING_FRAGMENT))
                && !wings.getItem()
                    .getIsRepairable(wings, new ItemStack(Items.leather)));
    }

    private void extraChecks() throws Exception {
        EntityCow c = add(new EntityCow(w), 5, 8);
        EntityTarantulaHawk defender = hawk(8, 8), child = hawk(6, 8);
        child.setGrowingAge(-24000);
        child.hurtResistantTime = 0;
        veto = Kind.DEFEND;
        child.attackEntityFrom(DamageSource.causeMobDamage(c), 1);
        check("baby_help_permission", defender.getAttackTarget() == null);
        veto = null;
        child.hurtResistantTime = 0;
        child.attackEntityFrom(DamageSource.causeMobDamage(c), 1);
        check("baby_alerts_adult_not_self", defender.getAttackTarget() == c && child.getAttackTarget() == null);
        defender.setAttackTarget(null);
        EntityRoadrunner runner = add(new EntityRoadrunner(w), 8, 8);
        runner.setPosition(x + 8, 200, z + 8);
        field(defender, "searchTime", 0);
        invoke(defender, "brain");
        check("roadrunner_source_vertical_search", defender.isScared() && defender.isFlying());
        runner.setDead();
        defender.setNoAI(true);
        EntitySpider fragile = spider(11, 8);
        EntityTarantulaHawk mother = hawk(10, 8);
        field(mother, "brood", true);
        fragile.setHealth(6);
        arm(mother, fragile);
        mother.strike();
        check(
            "brood_sting_preserves_fragile_host",
            fragile.getHealth() == 6 && fragile.getActivePotionEffect(ModEffects.DEBILITATING_STING)
                .getAmplifier() == 1);
        net.minecraft.inventory.InventoryCrafting grid = new net.minecraft.inventory.InventoryCrafting(
            new net.minecraft.inventory.Container() {

                public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer p) {
                    return true;
                }
            },
            3,
            3);
        for (int i = 0; i < 9; i++)
            grid.setInventorySlotContents(i, new ItemStack(ModItems.TARANTULA_HAWK_WING_FRAGMENT));
        ItemStack result = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(grid, w);
        check("nine_fragments_recipe", result != null && result.getItem() == ModItems.TARANTULA_HAWK_WING);
        for (int i = 0; i < 9; i++) grid.setInventorySlotContents(i, null);
        grid.setInventorySlotContents(0, new ItemStack(ModItems.TARANTULA_HAWK_WING));
        grid.setInventorySlotContents(1, new ItemStack(ganymedes01.etfuturum.ModItems.ELYTRA.get()));
        grid.setInventorySlotContents(2, new ItemStack(ModItems.TARANTULA_HAWK_WING));
        result = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(grid, w);
        check("efr_wing_elytra_recipe", result != null && result.getItem() == ModItems.TARANTULA_HAWK_ELYTRA);
        for (int i = 0; i < 9; i++) grid.setInventorySlotContents(i, null);
        grid.setInventorySlotContents(0, new ItemStack(ganymedes01.etfuturum.ModBlocks.BANNER.get()));
        grid.setInventorySlotContents(1, new ItemStack(ModItems.HAWK_BANNER_PATTERN));
        grid.setInventorySlotContents(2, new ItemStack(Items.dye, 1, 1));
        result = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(grid, w);
        check(
            "efr_sun_symbol_banner_recipe",
            result != null && result.hasTagCompound()
                && "mrnm".equals(
                    result.getTagCompound()
                        .getCompoundTag("BlockEntityTag")
                        .getTagList("Patterns", 10)
                        .getCompoundTagAt(0)
                        .getString("Pattern")));
        check(
            "banner_pattern_reusable",
            ModItems.HAWK_BANNER_PATTERN.getContainerItem(new ItemStack(ModItems.HAWK_BANNER_PATTERN))
                .getItem() == ModItems.HAWK_BANNER_PATTERN);
    }

    private void setupLive() throws Exception {
        hunter = hawk(-8, 0);
        tame(hunter);
        field(hunter, "brood", true);
        prey = spider(5, 0);
        hunter.setAttackTarget(prey);
        previousYaw = hunter.rotationYaw;
        grub = hawk(-15, -15);
        grub.setGrowingAge(-24000);
        live = true;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || !live || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            stung |= HawkStingLifecycle.stung(prey);
            carried |= hunter.isDragging();
            buried |= hunter.isDigging();
            minPreyY = Math.min(minPreyY, prey.posY);
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(hunter.rotationYaw - previousYaw)));
            previousYaw = hunter.rotationYaw;
            if (hunter.isFlying()) maxSpeed = Math.max(
                maxSpeed,
                Math.sqrt(
                    hunter.motionX * hunter.motionX + hunter.motionY * hunter.motionY
                        + hunter.motionZ * hunter.motionZ));
            if (ticks == 100) {
                check("live_grub_ground_safe", !grub.isFlying() && grub.getHealth() == 18 && grub.posY >= 179.9);
            }
            if (ticks % 40 == 0) MobRewind.LOG.info(
                "[HawkQA] LIVE tick={} stung={} carry={} bury={} born={} preyY={} noclip={} maxYaw={} maxSpeed={} preyAlive={} preyHP={}",
                ticks,
                stung,
                carried,
                buried,
                born,
                prey.posY,
                prey.noClip,
                maxYaw,
                maxSpeed,
                prey.isEntityAlive(),
                prey.getHealth());
            if (ticks >= 2800) {
                check("live_sting", stung);
                check("live_carry", carried);
                check("live_bury", buried);
                check("live_hatch", born);
                check("live_burial_depth", minPreyY <= 177.1);
                check("live_yaw_one_owner", maxYaw <= 15.01);
                check("live_flight_bounded", maxSpeed <= .901);
                check("live_expiry_not_ghost", !prey.noClip);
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
        MobRewind.LOG.error("[HawkQA] ERROR", t);
        finish();
    }

    private void finish() {
        if (!active) return;
        active = live = denyBirth = false;
        veto = null;
        hurtVeto = null;
        mutation = 0;
        clearOwned();
        lease.close();
        MobRewind.LOG.info("[HawkQA] SUMMARY passed={} failed={}", passed, failed);
    }
}

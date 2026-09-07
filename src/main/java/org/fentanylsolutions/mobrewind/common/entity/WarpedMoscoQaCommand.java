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
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.warpedmosco.WarpedMoscoEvent;
import org.fentanylsolutions.mobrewind.api.warpedmosco.WarpedMoscoRegistry;
import org.fentanylsolutions.mobrewind.common.item.ItemHemolymphBlaster;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.github.alexthe666.citadel.animation.Animation;
import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Timed native combat, transactional fault injection and actual target/flight integration. */
public final class WarpedMoscoQaCommand extends CommandBase {

    private WorldServer world;
    private int x, z, ticks, passed, failed, shots, conversions, goalFrame;
    private final java.util.Set<Integer> burstFrames = new java.util.LinkedHashSet<>();
    private boolean active, debug, vetoHurt, vetoGrab, vetoBreak, vetoShot, vetoConversion, reenter;
    private boolean collectDrops;
    private int sacs, muscles, minSac, maxSac;
    private final List<Entity> owned = new ArrayList<>();
    private final List<QaChunkLease> leases = new ArrayList<>();
    private FakePlayer player;
    private EntityWarpedMosco hunter;
    private EntityVillager prey;
    private boolean acquired, approached, attacked, flightSeen;
    private float hunterHitHealth = -1;
    private float lastYaw, maxYaw;
    private EntityLivingBase protectedVictim;

    @Override
    public String getCommandName() {
        return "mobrewind_moscoqa";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_moscoqa <start|status|cleanup>";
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
            if (active) throw new CommandException("QA already active");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = ((world.getSpawnPoint().posX + 5000) >> 4) * 16 + 8;
            z = ((world.getSpawnPoint().posZ + 5000) >> 4) * 16 + 8;
            active = true;
            ticks = passed = failed = shots = conversions = 0;
            acquired = approached = attacked = flightSeen = false;
            hunterHitHealth = -1;
            maxYaw = 0;
            debug = MobConfig.debugWarpedMosco;
            MobConfig.debugWarpedMosco = true;
            try {
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                    QaChunkLease l = new QaChunkLease();
                    leases.add(l);
                    l.around(world, x + a * 64, z + b * 64);
                }
                // Recover previous disposable fixtures AFTER loading the chunks that contain them.
                for (Object old : world.getEntitiesWithinAABB(
                    EntityWarpedMosco.class,
                    net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 64, 179, z - 64, x + 64, 203, z + 64)))
                    ((Entity) old).setDead();
                for (int a = -31; a <= 31; a++) for (int b = -31; b <= 31; b++) for (int y = 179; y <= 201; y++) world
                    .setBlock(x + a, y, z + b, y == 179 ? Blocks.stone : y == 201 ? Blocks.glass : Blocks.air, 0, 2);
                immediate();
                cleanEntities();
                hunter = add(new EntityWarpedMosco(world), -18, 180, 0);
                prey = add(new EntityVillager(world), 18, 180, 0);
                RattlesnakeQaCommand.freeze(prey);
                prey.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                    .setBaseValue(200);
                prey.setHealth(200);
                lastYaw = hunter.rotationYaw;
                MobRewind.LOG.info("[MoscoQA] LIVE_START");
            } catch (Throwable t) {
                error(t);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[MoscoQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        if (e instanceof EntityLiving) ((EntityLiving) e).func_110163_bv();
        world.spawnEntityInWorld(e);
        owned.add(e);
        return e;
    }

    private EntityWarpedMosco mob(double dx, double dz) {
        EntityWarpedMosco m = add(new EntityWarpedMosco(world), dx, 180, dz);
        RattlesnakeQaCommand.freeze(m);
        return m;
    }

    private EntityCow cow(double dx, double dz) {
        EntityCow c = add(new EntityCow(world), dx, 180, dz);
        RattlesnakeQaCommand.freeze(c);
        c.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        c.setHealth(200);
        return c;
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[MoscoQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void immediate() throws Exception {
        EntityWarpedMosco m = mob(0, 0);
        EntityCow c = cow(0, 3);
        protectedVictim = c;
        check(
            "stats",
            m.getMaxHealth() == 100 && m.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getBaseValue() == 10
                && m.getTotalArmorValue() == 10
                && m.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                    .getBaseValue() == 1
                && m.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue() == 128,
            "100/10/10/1/128");
        check("dimensions", m.width == 1.99F && m.height == 3.25F, "1.99x3.25");
        check(
            "fire_fall",
            !m.attackEntityFrom(DamageSource.inFire, 100) && !m.attackEntityFrom(DamageSource.fall, 100)
                && m.getHealth() == 100,
            "immune");
        m.attackEntityFrom(DamageSource.causeMobDamage(c), 10);
        check("armor_toughness", Math.abs(m.getHealth() - 92.4F) < .001, "hp=" + m.getHealth());
        m.setHealth(100);
        check(
            "ranged_threshold",
            EntityWarpedMosco.ranged(24, 100) && !EntityWarpedMosco.ranged(25, 100)
                && !EntityWarpedMosco.ranged(40, 100),
            "strict quarter / observed OG bug");
        boolean any = false;
        for (net.minecraft.world.biome.BiomeGenBase b : net.minecraft.world.biome.BiomeGenBase.getBiomeGenArray())
            any |= WarpedMoscoRegistry.habitat(b);
        check("default_no_habitat", !any, "empty source list");
        m.setFlying(true);
        m.setDashRight(true);
        for (int i = 0; i < 5; i++) m.onLivingUpdate();
        check("flight_progress5", m.flyRightProgress == 5 && m.flyLeftProgress == 0, "right");
        NBTTagCompound n = new NBTTagCompound();
        m.writeEntityToNBT(n);
        EntityWarpedMosco copy = mob(20, 20);
        copy.readEntityFromNBT(n);
        check("flight_nbt", copy.isFlying(), "port persists safe flight");
        copy.setDead();
        for (Animation a : new Animation[] { EntityWarpedMosco.ANIMATION_PUNCH_L, EntityWarpedMosco.ANIMATION_PUNCH_R,
            EntityWarpedMosco.ANIMATION_SLAM }) {
            reset(m, c);
            m.startAnimation(a);
            int first = -1;
            float damage = 0;
            for (int i = 0; i < a.getDuration(); i++) {
                place(m, c);
                float hp = c.getHealth();
                int at = m.getAnimationTick();
                m.onLivingUpdate();
                c.onUpdate();
                if (c.getHealth() < hp) {
                    if (first < 0) first = at;
                    damage += hp - c.getHealth();
                }
            }
            boolean slam = a == EntityWarpedMosco.ANIMATION_SLAM;
            check(
                slam ? "slam19" : "punch13",
                first == (slam ? 19 : 13) && damage >= 10 && damage < (slam ? 18 : 10.01),
                "first=" + first + " damage=" + damage);
        }
        reset(m, c);
        vetoHurt = true;
        c.motionX = .17;
        c.motionY = .11;
        c.motionZ = -.2;
        check("veto_damage", !m.hit(c, 10, 1) && c.getHealth() == 200, "accepted health gate");
        check("veto_impulse", c.motionX == .17 && c.motionY == .11 && c.motionZ == -.2, "preserved");
        vetoHurt = false;
        c.hurtResistantTime = 0;
        m.startAnimation(EntityWarpedMosco.ANIMATION_SUCK);
        vetoGrab = true;
        check("grab_veto", !m.grab(c) && c.ridingEntity == null, "cancelable");
        vetoGrab = false;
        reset(m, c);
        m.startAnimation(EntityWarpedMosco.ANIMATION_SUCK);
        int mounted = -1;
        double height = 0;
        List<Integer> hits = new ArrayList<>();
        for (int i = 0; i < 62; i++) {
            m.setPosition(x, 180, z);
            m.motionX = m.motionY = m.motionZ = 0;
            m.renderYawOffset = m.rotationYaw = 0;
            if (c.ridingEntity == null) {
                c.setPosition(x, 180, z + 3);
                c.motionX = c.motionY = c.motionZ = 0;
            }
            float hp = c.getHealth();
            int at = m.getAnimationTick();
            m.onLivingUpdate();
            c.onUpdate();
            if (c.ridingEntity != null) {
                if (mounted < 0) mounted = at;
                m.updateRiderPosition();
                height = Math.max(height, c.posY - m.posY);
            }
            if (c.getHealth() < hp) hits.add(at);
        }
        check("suck_mount3", mounted == 3, "mount=" + mounted);
        check("suck_damage", hits.size() >= 4, "accepted=" + hits);
        check("suck_height", Math.abs(height - 2.35) < .01, "max=" + height);
        check(
            "suck_regen",
            m.isPotionActive(Potion.regeneration) && m.getActivePotionEffect(Potion.regeneration)
                .getAmplifier() == 1,
            "100/1");
        check("suck_release", c.ridingEntity == null, "after60");
        reset(m, c);
        m.startAnimation(EntityWarpedMosco.ANIMATION_SUCK);
        check("grab_success", m.grab(c), "legal volume");
        m.setNoAI(true);
        check("noai_release", c.ridingEntity == null, "interruption");
        m.setNoAI(false);
        reset(m, c);
        world.setBlock(x, 181, z + 2, Blocks.stone);
        check("wall_grab", !m.grab(c), "collision/LOS");
        world.setBlockToAir(x, 181, z + 2);
        reset(m, c);
        EntityHemolymph shot = new EntityHemolymph(world, m);
        shot.onImpact(new MovingObjectPosition(c));
        check("hemolymph7_piercing", c.getHealth() == 193 && !shot.isDead, "source");
        c.hurtResistantTime = 0;
        vetoHurt = true;
        double mx = c.motionX;
        shot.onImpact(new MovingObjectPosition(c));
        check("projectile_veto", c.getHealth() == 193 && c.motionX == mx, "no impulse");
        vetoHurt = false;
        EntityHemolymph ball = new EntityHemolymph(world);
        ball.setPosition(x + 10, 190, z + 10);
        ball.motionX = 1;
        ball.onUpdate();
        check(
            "ballistics",
            Math.abs(ball.posX - (x + 11)) < 1E-6 && Math.abs(ball.motionX - .99F) < 1E-6
                && Math.abs(ball.motionY + .02F) < 1E-6,
            "delta=" + ball.motionX + "," + ball.motionY);
        shot.writeEntityToNBT(n);
        EntityHemolymph saved = new EntityHemolymph(world);
        saved.readEntityFromNBT(n);
        check("projectile_owner_nbt", saved.getShooter() == m, "UUID");
        ball.writeEntityToNBT(n);
        n.setInteger("Age", 200);
        ball.readEntityFromNBT(n);
        ball.onUpdate();
        check("projectile_lifetime", ball.isDead, "201 bounded");
        reset(m, c);
        m.startAnimation(EntityWarpedMosco.ANIMATION_SPIT);
        int before = shots;
        m.spit(c);
        check("spit_count", shots - before >= 2 && shots - before <= 3, "count=" + (shots - before));
        reset(m, c);
        m.clearActivePotions();
        m.setHealth(10);
        burstFrames.clear();
        Class<?> goalType = java.util.Arrays.stream(EntityWarpedMosco.class.getDeclaredClasses())
            .filter(
                t -> t.getSimpleName()
                    .equals("Attack"))
            .findFirst()
            .get();
        java.lang.reflect.Constructor<?> constructor = goalType.getDeclaredConstructor(EntityWarpedMosco.class);
        constructor.setAccessible(true);
        net.minecraft.entity.ai.EntityAIBase goal = (net.minecraft.entity.ai.EntityAIBase) constructor.newInstance(m);
        before = shots;
        for (int i = 1; i <= 100; i++) {
            goalFrame = i;
            m.ticksExisted = i;
            m.setPosition(x + 20, 190, z);
            m.motionX = m.motionY = m.motionZ = 0;
            c.setPosition(x, 180, z);
            goal.updateTask();
            m.onLivingUpdate();
        }
        goalFrame = 0;
        check(
            "ranged_world_frames",
            burstFrames.equals(new java.util.LinkedHashSet<>(java.util.Arrays.asList(12, 22, 32, 42, 72, 82, 92))),
            "frames=" + burstFrames);
        check("ranged_heal60", m.getHealth() == 11, "hp=" + m.getHealth());
        check("ranged_bursts", shots - before >= 14 && shots - before <= 21, "count=" + (shots - before));
        reset(m, c);
        blockTests(m);
        weaponTests();
        conversionTests();
        lootAndRecipe(m);
    }

    private void lootAndRecipe(EntityWarpedMosco m) {
        collectDrops = true;
        sacs = muscles = 0;
        minSac = 100;
        maxSac = 0;
        try {
            for (int i = 0; i < 200; i++) m.dropFewItems(true, 0);
        } finally {
            collectDrops = false;
        }
        check(
            "loot_sacs",
            minSac == 1 && maxSac == 5 && sacs >= 200 && sacs <= 1000,
            "min/max/total=" + minSac + "/" + maxSac + "/" + sacs);
        check("loot_muscle_chance", muscles > 100 && muscles < 180, "200 kills -> " + muscles);
        collectDrops = true;
        sacs = muscles = 0;
        minSac = 100;
        maxSac = 0;
        try {
            for (int i = 0; i < 20; i++) m.dropFewItems(true, 3);
        } finally {
            collectDrops = false;
        }
        check("looting3_muscle", muscles == 20 && maxSac <= 8, "guaranteed muscle; sacs <=8");
        net.minecraft.inventory.InventoryCrafting grid = new net.minecraft.inventory.InventoryCrafting(
            new net.minecraft.inventory.Container() {

                @Override
                public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer p) {
                    return true;
                }
            },
            3,
            3);
        for (int i = 0; i < 3; i++) grid.setInventorySlotContents(i, new ItemStack(ModItems.HEMOLYMPH_SAC));
        grid.setInventorySlotContents(3, new ItemStack(ModItems.MIMICREAM));
        grid.setInventorySlotContents(4, new ItemStack(ModItems.BLOOD_SPRAYER, 1, 95));
        grid.setInventorySlotContents(5, new ItemStack(ModItems.MOSQUITO_PROBOSCIS));
        grid.setInventorySlotContents(6, new ItemStack(ModItems.WARPED_MUSCLE));
        ItemStack out = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(grid, world);
        check(
            "blaster_recipe",
            out != null && out.getItem() == ModItems.HEMOLYMPH_BLASTER && out.getItemDamage() == 0,
            "damaged blood sprayer ingredient");
        grid.setInventorySlotContents(0, new ItemStack(ModItems.BLOOD_SAC));
        out = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(grid, world);
        check("recipe_wrong_sac", out == null || out.getItem() != ModItems.HEMOLYMPH_BLASTER, "exact hemolymph");
        EntityCrimsonMosquito old = add(new EntityCrimsonMosquito(world), -25, 180, 25);
        RattlesnakeQaCommand.freeze(old);
        player.inventory.mainInventory[0] = new ItemStack(ModItems.WARPED_MIXTURE);
        check(
            "mixture",
            old.interact(player) && old.isSick() && player.getHeldItem() == null,
            "one mixture, bottle drop");
        NBTTagCompound saved = new NBTTagCompound();
        old.onLivingUpdate();
        old.writeEntityToNBT(saved);
        EntityCrimsonMosquito restored = new EntityCrimsonMosquito(world);
        restored.readEntityFromNBT(saved);
        check("sickness_nbt", restored.isSick() && restored.getSickTicks() == 1, "resumes timer");
    }

    private void place(EntityWarpedMosco m, EntityCow c) {
        m.setPosition(x, 180, z);
        m.rotationYaw = m.renderYawOffset = 0;
        m.motionX = m.motionY = m.motionZ = 0;
        c.setPosition(x, 180, z + 3);
        c.motionX = c.motionY = c.motionZ = 0;
        c.onGround = true;
    }

    private void reset(EntityWarpedMosco m, EntityCow c) {
        c.mountEntity(null);
        c.setHealth(200);
        c.hurtResistantTime = 0;
        m.setFlying(false);
        m.setAnimation(EntityWarpedMosco.NO_ANIMATION);
        m.setAnimationTick(0);
        m.setAttackTarget(c);
        place(m, c);
    }

    private void blockTests(EntityWarpedMosco m) {
        m.setPosition(x, 180, z);
        world.setBlock(x + 1, 181, z, Blocks.leaves, 0, 2);
        vetoBreak = true;
        check(
            "break_veto",
            !WarpedMoscoWorldActions.breakBlock(m, x + 1, 181, z) && world.getBlock(x + 1, 181, z) == Blocks.leaves,
            "claims");
        vetoBreak = false;
        String old = world.getGameRules()
            .getGameRuleStringValue("mobGriefing");
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "false");
        check("mobGriefing", !WarpedMoscoWorldActions.breakBlock(m, x + 1, 181, z), "disabled");
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", old);
        reenter = true;
        check(
            "break_leaves",
            WarpedMoscoWorldActions.breakBlock(m, x + 1, 181, z) && world.isAirBlock(x + 1, 181, z),
            "single transaction");
        reenter = false;
        world.setBlock(x + 1, 181, z, Blocks.stone);
        check("stone_protected", !WarpedMoscoWorldActions.breakBlock(m, x + 1, 181, z), "exact tag");
        world.setBlockToAir(x + 1, 181, z);
    }

    private void weaponTests() {
        player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "MoscoQa"));
        player.setPosition(x + 20, 180, z + 20);
        world.playerEntities.add(player);
        ItemStack tool = new ItemStack(ModItems.HEMOLYMPH_BLASTER);
        player.inventory.mainInventory[0] = tool;
        ItemHemolymphBlaster gun = (ItemHemolymphBlaster) tool.getItem();
        check("blaster150", tool.getMaxDamage() == 150, "149 usable shots");
        int before = shots;
        for (int i = 0; i < 8; i++) gun.onUsingTick(tool, player, 100 - i);
        check("weapon_cadence", shots - before == 4 && tool.getItemDamage() == 4, "count=" + (shots - before));
        vetoShot = true;
        gun.onUsingTick(tool, player, 80);
        check("spawn_veto_cost", tool.getItemDamage() == 4, "no charge");
        vetoShot = false;
        tool.setItemDamage(149);
        player.inventory.mainInventory[1] = new ItemStack(ModItems.HEMOLYMPH_SAC, 2);
        gun.onUsingTick(tool, player, 78);
        check("reload_one", tool.getItemDamage() == 0 && player.inventory.mainInventory[1].stackSize == 1, "sac");
        check("reload20", ItemHemolymphBlaster.isReloading(player), "cooldown");
        player.getEntityData()
            .setLong("MobRewindHemolymphReloadUntil", world.getTotalWorldTime() - 1);
        check("cooldown_expired", !ItemHemolymphBlaster.isReloading(player), "past deadline");
        player.capabilities.isCreativeMode = true;
        player.inventory.mainInventory[1] = null;
        tool.setItemDamage(149);
        gun.onItemRightClick(tool, world, player);
        for (int i = 0; i < 20; i++) gun.onUsingTick(tool, player, 100 - i);
        check(
            "creative_free",
            tool.getItemDamage() == 0 && player.inventory.mainInventory[1] == null,
            "empty repair/no ammo");
        player.clearItemInUse();
        check("release_stops", !player.isUsingItem(), "native use lifecycle");
        player.capabilities.isCreativeMode = false;
        tool.setItemDamage(149);
        gun.onUsingTick(tool, player, 40);
        check("empty_no_reload", tool.getItemDamage() == 149 && !player.isUsingItem(), "no ammo");
    }

    private void conversionTests() {
        EntityCrimsonMosquito old = add(new EntityCrimsonMosquito(world), -20, 180, -20);
        RattlesnakeQaCommand.freeze(old);
        old.setSick(true);
        for (int i = 0; i < 100; i++) old.onLivingUpdate();
        check("sick100", old.getSickTicks() == 100 && old.getMosquitoScale() == 1, "no growth");
        old.onLivingUpdate();
        check("grow101", Math.abs(old.getMosquitoScale() - 1.015F) < 1E-5, "scale=" + old.getMosquitoScale());
        for (int i = 101; i < 160; i++) old.onLivingUpdate();
        check("not_converted160", !old.isDead, "sick=" + old.getSickTicks());
        // Put the enlarged result in a verified open volume before the conversion tick.
        old.setPosition(x - 20, 180, z - 20);
        old.motionX = old.motionY = old.motionZ = 0;
        vetoConversion = true;
        old.onLivingUpdate();
        check("conversion_spawn_veto", !old.isDead, "preserved");
        vetoConversion = false;
        int before = conversions;
        old.onLivingUpdate();
        check("conversion161_retry", old.isDead && conversions == before + 1, "count=" + (conversions - before));
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && vetoHurt && e.entityLiving == protectedVictim) e.setCanceled(true);
        if (active && e.entityLiving == prey && e.source.getEntity() == hunter && !e.isCanceled())
            hunterHitHealth = prey.getHealth() + prey.getAbsorptionAmount();
    }

    @SubscribeEvent
    public void action(WarpedMoscoEvent e) {
        if (!active) return;
        if (vetoGrab && e.kind == WarpedMoscoEvent.Kind.GRAB) e.setCanceled(true);
        if (reenter && e.kind == WarpedMoscoEvent.Kind.BREAK)
            check("break_reentrant", !WarpedMoscoWorldActions.breakBlock(e.mosco, e.x, e.y, e.z), "nested rejected");
    }

    @SubscribeEvent
    public void breaking(BlockEvent.BreakEvent e) {
        if (active && vetoBreak) e.setCanceled(true);
    }

    @SubscribeEvent
    public void joined(EntityJoinWorldEvent e) {
        if (!active || e.world != world) return;
        if (collectDrops && e.entity instanceof net.minecraft.entity.item.EntityItem) {
            ItemStack drop = ((net.minecraft.entity.item.EntityItem) e.entity).getEntityItem();
            if (drop.getItem() == ModItems.HEMOLYMPH_SAC) {
                sacs += drop.stackSize;
                minSac = Math.min(minSac, drop.stackSize);
                maxSac = Math.max(maxSac, drop.stackSize);
            }
            if (drop.getItem() == ModItems.WARPED_MUSCLE) muscles += drop.stackSize;
            e.setCanceled(true);
            return;
        }
        if (e.entity instanceof EntityHemolymph) {
            if (vetoShot) e.setCanceled(true);
            else {
                shots++;
                if (goalFrame > 0) burstFrames.add(goalFrame);
                owned.add(e.entity);
            }
        }
        if (e.entity instanceof EntityWarpedMosco && ((EntityWarpedMosco) e.entity).getCustomNameTag()
            .isEmpty()) {
            if (vetoConversion) e.setCanceled(true);
            else {
                conversions++;
                if (!owned.contains(e.entity)) owned.add(e.entity);
            }
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            acquired |= hunter.getAttackTarget() == prey;
            approached |= hunter.getDistanceSqToEntity(prey) < 25;
            flightSeen |= hunter.isFlying();
            attacked |= hunterHitHealth >= 0 && prey.getHealth() + prey.getAbsorptionAmount() < hunterHitHealth;
            hunterHitHealth = -1;
            float delta = Math.abs(MathHelper.wrapAngleTo180_float(hunter.rotationYaw - lastYaw));
            maxYaw = Math.max(maxYaw, delta);
            lastYaw = hunter.rotationYaw;
            if (ticks % 20 == 0) MobRewind.LOG.info(
                "[MoscoQA] LIVE tick={} distance={} yawStep={} hp={} shots={} hunter={} noAI={} goals={}/{} target={} LOS={}",
                ticks,
                hunter.getDistanceToEntity(prey),
                delta,
                prey.getHealth(),
                shots,
                hunter.getEntityId(),
                hunter.isNoAI(),
                hunter.tasks.taskEntries.size(),
                hunter.targetTasks.taskEntries.size(),
                hunter.getAttackTarget() == null ? -1
                    : hunter.getAttackTarget()
                        .getEntityId(),
                hunter.canEntityBeSeen(prey));
            if (ticks >= 1000 || ticks >= 320 && acquired && approached && attacked && flightSeen) {
                check("native_acquisition", acquired, "villager");
                check("native_approach", approached, "range5");
                check("native_flight", flightSeen, "distant target");
                check("native_combat", attacked, "hp=" + prey.getHealth());
                check("bounded_yaw", maxYaw <= 15.01F, "max=" + maxYaw);
                finish();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void cleanEntities() {
        for (Entity e : new ArrayList<>(owned)) e.setDead();
        owned.clear();
        if (player != null) {
            world.playerEntities.remove(player);
            player = null;
        }
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[MoscoQA] EXCEPTION", t);
        finish();
    }

    private void finish() {
        active = false;
        MobRewind.LOG.info("[MoscoQA] SUMMARY passed={} failed={}", passed, failed);
        cleanEntities();
        for (QaChunkLease l : leases) l.close();
        leases.clear();
        MobConfig.debugWarpedMosco = debug;
    }
}

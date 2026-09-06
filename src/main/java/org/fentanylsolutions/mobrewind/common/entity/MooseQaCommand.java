package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.moose.MooseRegistry;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Debug-only isolated live-server scenarios; command setup does not count as AI evidence. */
public final class MooseQaCommand extends CommandBase {

    private final QaChunkLease chunks = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private int x, z, stage, ticks, passed, failed, hits, lastHit, maxJostle;
    private EntityMoose moose, mate;
    private EntityCow victim;
    private EntityWolf wolf;
    private FakePlayer player;
    private boolean insertedPlayer;
    private double maxTurn, maxSpeed, previousYaw;

    public String getCommandName() {
        return "mobrewind_mooseqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_mooseqa <start|status|cleanup>";
    }

    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    public void processCommand(ICommandSender s, String[] a) {
        String action = a.length == 0 ? "status" : a[0];
        if (action.equals("start")) {
            if (stage != 0) throw new net.minecraft.command.CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX + 3100;
            z = world.getSpawnPoint().posZ + 3100;
            passed = failed = 0;
            try {
                chunks.around(world, x, z);
                clean();
                prepare();
                immediate();
                next(1);
            } catch (Throwable t) {
                fail(t);
            }
        } else if (action.equals("cleanup")) finish();
        s.addChatMessage(new ChatComponentText("[MooseQA] stage=" + stage + " passed=" + passed + " failed=" + failed));
    }

    private AxisAlignedBB area() {
        return AxisAlignedBB.getBoundingBox(x - 24, 175, z - 24, x + 24, 225, z + 24);
    }

    private void prepare() {
        for (int dx = -23; dx <= 23; dx++) for (int dz = -23; dz <= 23; dz++) for (int y = 178; y <= 192; y++)
            world.setBlock(x + dx, y, z + dz, y <= 180 ? Blocks.stone : Blocks.air, 0, 2);
    }

    private void clean() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        if (world != null) for (Object o : world.getEntitiesWithinAABB(Entity.class, area()))
            if (!(o instanceof EntityPlayer)) ((Entity) o).setDead();
        if (insertedPlayer) {
            world.playerEntities.remove(player);
            insertedPlayer = false;
        }
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setLocationAndAngles(x + dx, y, z + dz, 0, 0);
        if (e instanceof EntityLiving) ((EntityLiving) e).setCustomNameTag("MooseTraceQA");
        check(
            "spawn",
            world.spawnEntityInWorld(e),
            e.getClass()
                .getSimpleName());
        owned.add(e);
        return e;
    }

    private EntityMoose moose(double dx, double dz) {
        return add(new EntityMoose(world), dx, 181, dz);
    }

    private EntityCow cow(double dx, double dz) {
        EntityCow c = add(new EntityCow(world), dx, 181, dz);
        RattlesnakeQaCommand.freeze(c);
        c.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        c.setHealth(200);
        return c;
    }

    private void check(String label, boolean pass, String detail) {
        if (pass) passed++;
        else failed++;
        MobRewind.LOG.info("[MooseQA] {} {} {}", pass ? "PASS" : "FAIL", label, detail);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .001;
    }

    private void immediate() {
        EntityMoose m = moose(.5, .5);
        RattlesnakeQaCommand.freeze(m);
        check(
            "attributes",
            m.getMaxHealth() == 55 && near(m.width, 1.7)
                && near(m.height, 2.4)
                && near(m.stepHeight, 1.1)
                && near(
                    m.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue(),
                    .25)
                && near(
                    m.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                        .getAttributeValue(),
                    7.5)
                && near(
                    m.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                        .getAttributeValue(),
                    .5),
            "55/1.7/2.4/1.1/.25/7.5/.5");
        check(
            "initial_timers",
            m.isAntlered() && m.timeUntilAntlerDrop >= 168000
                && m.timeUntilAntlerDrop <= 216000
                && m.timeUntilAntlerDrop % 24000 == 0
                && m.jostleCooldown >= 100
                && m.jostleCooldown <= 139,
            "antlers=" + m.timeUntilAntlerDrop + " cooldown=" + m.jostleCooldown);
        double px = m.posX, pz = m.posZ;
        m.setGrowingAge(-24000);
        m.setScaleForAge(true);
        check(
            "baby_center_size",
            near(m.width, .85) && near(m.height, 1.2) && near(m.posX, px) && near(m.posZ, pz),
            "half; stable center");
        m.setGrowingAge(0);
        m.setScaleForAge(false);
        check("adult_center_restore", near(m.width, 1.7) && near(m.posX, px) && near(m.posZ, pz), "stable center");
        int count = countItems(ModItems.MOOSE_ANTLER);
        m.timeUntilAntlerDrop = 1;
        m.tickAntlers();
        check(
            "shed_one",
            !m.isAntlered() && countItems(ModItems.MOOSE_ANTLER) == count + 1,
            "count=" + countItems(ModItems.MOOSE_ANTLER));
        check(
            "regrowth_timer",
            m.timeUntilAntlerDrop >= 48000 && m.timeUntilAntlerDrop <= 96000 && m.timeUntilAntlerDrop % 24000 == 0,
            "timer=" + m.timeUntilAntlerDrop);
        m.timeUntilAntlerDrop = 1;
        m.tickAntlers();
        check(
            "regrow_no_drop",
            m.isAntlered() && countItems(ModItems.MOOSE_ANTLER) == count + 1
                && m.timeUntilAntlerDrop >= 168000
                && m.timeUntilAntlerDrop <= 216000,
            "timer=" + m.timeUntilAntlerDrop);
        player = FakePlayerFactory
            .get(world, new GameProfile(UUID.fromString("d69601f1-d598-48e3-a1f3-31d19b29c8fc"), "MooseQaPlayer"));
        player.setPosition(x + 15, 181, z + 15);
        if (player.playerNetServerHandler == null)
            player.playerNetServerHandler = new net.minecraft.network.NetHandlerPlayServer(
                MinecraftServer.getServer(),
                new net.minecraft.network.NetworkManager(false),
                player) {

                @Override
                public void sendPacket(net.minecraft.network.Packet p) {}
            };
        player.capabilities.isCreativeMode = false;
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, new ItemStack(Blocks.yellow_flower, 64));
        m.getRNG()
            .setSeed(147);
        for (int i = 0; i < 100; i++) m.isBreedingItem(new ItemStack(Blocks.yellow_flower));
        int after = m.getRNG()
            .nextInt();
        m.getRNG()
            .setSeed(147);
        check(
            "food_predicate_pure",
            after == m.getRNG()
                .nextInt() && MooseRegistry.isFood(new ItemStack(Blocks.yellow_flower))
                && !MooseRegistry.isFood(new ItemStack(Items.wheat)),
            "no RNG advancement");
        int attempts = 0, rejections = 0;
        while (!m.isInLove() && attempts++ < 64) {
            int before = player.getHeldItem().stackSize;
            m.interact(player);
            if (!m.isInLove()) {
                check("rejection_no_consume", player.getHeldItem().stackSize == before, "try=" + attempts);
                rejections++;
            }
        }
        check(
            "breed_roll_consumes_success_only",
            m.isInLove() && player.getHeldItem().stackSize == 63,
            "attempts=" + attempts + " rejection=" + rejections);
        m.resetInLove();
        m.setGrowingAge(-24000);
        m.interact(player);
        check(
            "baby_no_growth_food",
            m.getGrowingAge() == -24000 && player.getHeldItem().stackSize == 63 && !m.isInLove(),
            "source baby rejection");
        m.setGrowingAge(0);
        player.capabilities.isCreativeMode = true;
        for (int i = 0; i < 100 && !m.isInLove(); i++) m.interact(player);
        check("creative_food", m.isInLove() && player.getHeldItem().stackSize == 63, "no consume");
        m.resetInLove();
        player.capabilities.isCreativeMode = false;
        player.inventory.setInventorySlotContents(0, new ItemStack(Blocks.snow_layer, 2));
        m.interact(player);
        check(
            "permanent_snow",
            m.isSnowy() && m.permanentSnowForQa() && player.getHeldItem().stackSize == 1,
            "one snow layer");
        m.updateSnow();
        check("permanent_snow_survives_clear_weather", m.isSnowy(), "not natural");
        NBTTagCompound n = new NBTTagCompound();
        m.writeEntityToNBT(n);
        EntityMoose restored = new EntityMoose(world);
        restored.readEntityFromNBT(n);
        check(
            "nbt",
            restored.isSnowy() && restored.permanentSnowForQa()
                && restored.isAntlered()
                && restored.timeUntilAntlerDrop == m.timeUntilAntlerDrop
                && restored.partnerForQa() == null
                && !restored.isJostling(),
            "persistent state / transient pair");
        n.setInteger("AntlerTime", -999);
        n.setInteger("JostlingCooldown", Integer.MAX_VALUE);
        restored.readEntityFromNBT(n);
        check("malformed_nbt_bounded", restored.timeUntilAntlerDrop == 0 && restored.jostleCooldown == 2499, "clamped");
        restored.readEntityFromNBT(new NBTTagCompound());
        check("missing_antler_nbt_default", restored.isAntlered(), "commands preserve default");
        player.inventory.setInventorySlotContents(0, new ItemStack(Items.iron_shovel));
        m.interact(player);
        check(
            "shovel",
            !m.isSnowy() && !m.permanentSnowForQa()
                && player.getHeldItem()
                    .getItemDamage() == 1,
            "one durability/no snow drop");
        m.setSnowy(true);
        player.capabilities.isCreativeMode = true;
        m.interact(player);
        check(
            "creative_shovel",
            !m.isSnowy() && player.getHeldItem()
                .getItemDamage() == 1,
            "no wear");
        player.capabilities.isCreativeMode = false;
        m.setSnowy(true);
        m.setFire(2);
        m.updateSnow();
        check("natural_snow_melts", !m.isSnowy(), "fire");
        m.extinguish();
        EntityCow c = cow(.5, 2.5);
        m.setAttackTarget(c);
        m.attackContact();
        check("antlered_damage", near(c.getHealth(), 192.5), "HP=" + c.getHealth());
        check("outward_knockback", c.motionZ > 0, "motionZ=" + c.motionZ);
        c.hurtResistantTime = 0;
        c.setHealth(200);
        m.setAntlered(false);
        m.attackContact();
        check("antlerless_damage", near(c.getHealth(), 197), "HP=" + c.getHealth());
        m.setAntlered(true);
        c.hurtResistantTime = 0;
        c.setHealth(200);
        c.setPosition(x + .5, 181, z + 12.5);
        m.attackContact();
        check("range_recheck", c.getHealth() == 200, "moved out of range");
        c.setPosition(x + .5, 181, z + 2.5);
        for (int y = 181; y <= 184; y++) world.setBlock(x, y, z + 1, Blocks.stone);
        m.attackContact();
        check("wall_recheck", c.getHealth() == 200, "fresh LOS");
        for (int y = 181; y <= 184; y++) world.setBlockToAir(x, y, z + 1);
        CancelDamage cancel = new CancelDamage(c);
        MinecraftForge.EVENT_BUS.register(cancel);
        try {
            c.motionX = c.motionY = c.motionZ = 0;
            c.hurtResistantTime = 0;
            m.attackContact();
            check(
                "cancelled_hit_no_shove",
                c.getHealth() == 200 && c.motionX == 0 && c.motionZ == 0,
                "LivingHurtEvent cancelled");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(cancel);
        }
        EntityWolf w = add(new EntityWolf(world), 4.5, 181, .5);
        RattlesnakeQaCommand.freeze(w);
        w.setHealth(8);
        m.setAttackTarget(w);
        m.setPosition(x + 3, 181, z + .5);
        m.attackContact();
        check("damage_vs_wolf", near(w.getHealth(), 6.5), "raw damage2; wolf halves (2+1), HP=" + w.getHealth());
        m.setHealth(55);
        m.hurtResistantTime = 0;
        m.attackEntityFrom(DamageSource.causeMobDamage(w), 2);
        check("incoming_wolf_multiplier", near(m.getHealth(), 46), "(2+1)*3");
        EntityMoose baby = moose(8.5, .5);
        RattlesnakeQaCommand.freeze(baby);
        baby.setGrowingAge(-24000);
        m.setAttackTarget(null);
        baby.attackEntityFrom(DamageSource.causeMobDamage(c), 1);
        check(
            "baby_alerts_adult",
            baby.getAttackTarget() == null && m.getAttackTarget() == c,
            "baby flees/adult defends");
        baby.setAttackTarget(c);
        check("baby_no_combat", baby.getAttackTarget() == null, "target rejected");
        helmet(c);
        resistantMobs();
        check(
            "headgear_properties",
            ModItems.MOOSE_HEADGEAR.getMaxDamage() == 247
                && ((ItemArmor) ModItems.MOOSE_HEADGEAR).damageReduceAmount == 3
                && ModItems.MOOSE_HEADGEAR.getItemEnchantability() == 21
                && ModItems.MOOSE_HEADGEAR
                    .getIsRepairable(new ItemStack(ModItems.MOOSE_HEADGEAR), new ItemStack(ModItems.MOOSE_ANTLER)),
            "247/3/21/antler repair");
        check(
            "ribs_food",
            ((ItemFood) ModItems.MOOSE_RIBS).func_150905_g(new ItemStack(ModItems.MOOSE_RIBS)) == 3
                && ((ItemFood) ModItems.COOKED_MOOSE_RIBS).func_150905_g(new ItemStack(ModItems.COOKED_MOOSE_RIBS))
                    == 7,
            "3/7 nutrition");
        check(
            "ribs_smelting",
            FurnaceRecipes.smelting()
                .getSmeltingResult(new ItemStack(ModItems.MOOSE_RIBS))
                .getItem() == ModItems.COOKED_MOOSE_RIBS,
            "exact result");
        check("orca_prey_hook", org.fentanylsolutions.mobrewind.api.orca.OrcaPreyRegistry.isPrey(m), "source tag");
    }

    private void resistantMobs() {
        player.setCurrentItemOrArmor(4, null);
        player.setCurrentItemOrArmor(0, null);
        player.onGround = true;
        player.fallDistance = 0;
        player.rotationYaw = 0;
        for (EntityLiving e : new EntityLiving[] { new EntityMoose(world), new EntityWarpedToad(world),
            new EntityCaveCentipede(world) }) {
            String label = e.getClass()
                .getSimpleName();
            double resistance = e.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                .getAttributeValue(), scale = 1 - resistance;
            e.setPosition(player.posX, player.posY, player.posZ + 2);
            e.onGround = true;
            for (int i = 0; i < 8; i++) {
                e.getRNG()
                    .setSeed(i);
                e.motionX = e.motionY = e.motionZ = 0;
                e.knockBack(player, 7, 1, 0);
                check(
                    "deterministic_knockback_" + label,
                    near(e.motionX, -.4 * scale) && near(e.motionY, .4 * scale) && e.velocityChanged,
                    "seed=" + i + " x=" + e.motionX + " y=" + e.motionY);
            }
            e.onGround = false;
            e.motionX = e.motionZ = 0;
            e.motionY = -.1;
            e.knockBack(player, 7, 1, 0);
            check(
                "air_knockback_" + label,
                near(e.motionX, -.4 * scale) && near(e.motionY, -.1),
                "does not relaunch airborne mob");
            e.onGround = true;
            e.motionX = e.motionY = e.motionZ = 0;
            ((IModernKnockbackEntity) e).mobrewind$applyBonusKnockback(0, .5);
            check(
                "bonus_knockback_" + label,
                near(e.motionZ, .5 * scale) && near(e.motionY, Math.min(.4, .5 * scale)),
                "enchantment bridge");
            e.motionX = e.motionY = e.motionZ = 0;
            e.hurtResistantTime = 0;
            player.setSprinting(true);
            player.attackTargetEntityWithCurrentItem(e);
            check(
                "actual_sprint_knockback_" + label,
                near(e.motionZ, .7 * scale),
                "x=" + e.motionX + " z=" + e.motionZ);
            player.setSprinting(false);
            e.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                .setBaseValue(1);
            e.motionX = e.motionY = e.motionZ = 0;
            e.knockBack(player, 7, 1, 0);
            check("full_resistance_" + label, e.motionX == 0 && e.motionY == 0 && e.motionZ == 0, "no impulse");
        }
    }

    private int countItems(net.minecraft.item.Item item) {
        int n = 0;
        for (Object o : world.getEntitiesWithinAABB(EntityItem.class, area())) {
            ItemStack s = ((EntityItem) o).getEntityItem();
            if (s.getItem() == item) n += s.stackSize;
        }
        return n;
    }

    private void helmet(EntityCow c) {
        player.setPosition(x + .5, 181, z + .5);
        player.rotationYaw = 0;
        player.onGround = true;
        player.fallDistance = 0;
        player.setSprinting(false);
        player.inventory.setInventorySlotContents(0, null);
        player.setCurrentItemOrArmor(4, new ItemStack(ModItems.MOOSE_HEADGEAR));
        c.setPosition(x + .5, 181, z + 2.5);
        c.setHealth(200);
        c.hurtResistantTime = 0;
        c.motionX = c.motionY = c.motionZ = 0;
        player.attackTargetEntityWithCurrentItem(c);
        check(
            "actual_melee_helmet_mixin",
            c.getHealth() < 200 && c.motionZ >= .99,
            "HP=" + c.getHealth() + " motion=" + c.motionZ);
        c.setHealth(200);
        c.hurtResistantTime = 0;
        c.motionX = c.motionY = c.motionZ = 0;
        CancelDamage cancel = new CancelDamage(c);
        MinecraftForge.EVENT_BUS.register(cancel);
        try {
            player.attackTargetEntityWithCurrentItem(c);
            check("helmet_cancelled_hit", c.getHealth() == 200 && c.motionX == 0 && c.motionZ == 0, "no shove");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(cancel);
        }
        player.setCurrentItemOrArmor(4, null);
        c.hurtResistantTime = 0;
        c.motionX = c.motionY = c.motionZ = 0;
        player.attackTargetEntityWithCurrentItem(c);
        check("without_helmet", c.getHealth() < 200 && Math.abs(c.motionZ) < .5, "motionZ=" + c.motionZ);
    }

    public static final class CancelDamage {

        private final Entity target;

        CancelDamage(Entity t) {
            target = t;
        }

        @SubscribeEvent
        public void hurt(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
            if (e.entityLiving == target) e.setCanceled(true);
        }
    }

    private void next(int s) {
        clean();
        stage = s;
        ticks = 0;
        maxTurn = maxSpeed = 0;
        hits = 0;
        lastHit = -1;
        if (s == 1) {
            moose = moose(.5, .5);
            mate = moose(.5, 4.5);
            moose.func_146082_f(null);
            mate.func_146082_f(null);
        } else if (s == 2) {
            moose = moose(.5, .5);
            victim = cow(.5, 2.5);
            moose.setAttackTarget(victim);
            previousYaw = moose.rotationYaw;
        } else if (s == 3) {
            moose = moose(.5, .5);
            mate = moose(.5, 4.75);
            moose.jostleCooldown = mate.jostleCooldown = 0;
            moose.getRNG()
                .setSeed(7);
            mate.getRNG()
                .setSeed(8);
            moose.forceJostleWith(mate);
            maxJostle = 0;
            previousYaw = moose.rotationYaw;
        } else if (s == 4) {
            moose = moose(.5, 6.5);
            RattlesnakeQaCommand.freeze(moose);
            wolf = add(new EntityWolf(world), .5, 181, .5);
            wolf.getRNG()
                .setSeed(13);
        } else if (s == 5) {
            moose = moose(.5, .5);
            RattlesnakeQaCommand.freeze(moose);
            mate = moose(.5, 8.5);
            mate.setGrowingAge(-24000);
        } else if (s == 6) {
            moose = moose(.5, .5);
            player.inventory.setInventorySlotContents(0, new ItemStack(Blocks.yellow_flower));
            player.setPosition(x + .5, 181, z + 8.5);
            insertedPlayer = !world.playerEntities.contains(player);
            if (insertedPlayer) world.playerEntities.add(player);
        } else finish();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (stage == 0 || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            if (stage == 1) {
                List<EntityMoose> babies = new ArrayList<>();
                for (Object o : world.getEntitiesWithinAABB(EntityMoose.class, area()))
                    if (((EntityMoose) o).isEntityAlive() && ((EntityMoose) o).isChild()) babies.add((EntityMoose) o);
                if (!babies.isEmpty() || ticks >= 150) {
                    check(
                        "full_ai_breeding",
                        babies.size() == 1 && moose.getGrowingAge() > 0 && mate.getGrowingAge() > 0,
                        "tick=" + ticks + " babies=" + babies.size());
                    owned.addAll(babies);
                    next(2);
                }
            } else if (stage == 2) {
                victim.setPosition(x + .5, 181, z + 2.5);
                victim.motionX = victim.motionY = victim.motionZ = 0;
                float expected = 200 - hits * 7.5F;
                if (victim.getHealth() < expected - .1) {
                    hits++;
                    check(
                        "attack_cadence_" + hits,
                        lastHit < 0 || ticks - lastHit == 20,
                        "tick=" + ticks + " interval=" + (ticks - lastHit) + " anim=" + moose.getAnimationTick());
                    lastHit = ticks;
                }
                if (ticks >= 85) {
                    check(
                        "full_ai_attack",
                        hits >= 4 && near(victim.getHealth(), 200 - hits * 7.5),
                        "hits=" + hits + " HP=" + victim.getHealth());
                    next(3);
                }
            } else if (stage == 3) {
                if (ticks > 4) maxTurn = Math
                    .max(maxTurn, Math.abs(MathHelper.wrapAngleTo180_double(moose.rotationYaw - previousYaw)));
                previousYaw = moose.rotationYaw;
                maxSpeed = Math.max(maxSpeed, Math.hypot(moose.motionX, moose.motionZ));
                maxJostle = Math.max(maxJostle, moose.jostleTimer);
                if (ticks % 100 == 0) MobRewind.LOG.info(
                    "[MooseQA] JOSTLE tick={} timer={} max={} distance={} maxTurn={} maxSpeed={}",
                    ticks,
                    moose.jostleTimer,
                    maxJostle,
                    moose.getDistanceToEntity(mate),
                    maxTurn,
                    maxSpeed);
                if (moose.jostleCooldown > 0 || ticks >= 1600) {
                    check(
                        "full_ai_jostle",
                        maxJostle >= 900 && moose.jostleCooldown > 0
                            && mate.jostleCooldown > 0
                            && !moose.isJostling()
                            && !mate.isJostling(),
                        "maxTimer=" + maxJostle + " cooldowns=" + moose.jostleCooldown + "," + mate.jostleCooldown);
                    check("jostle_no_harm", moose.getHealth() == 55 && mate.getHealth() == 55, "55/55");
                    check(
                        "jostle_bounded_turn_speed",
                        maxTurn <= 90.01 && maxSpeed < 1,
                        "yaw=" + maxTurn + " speed=" + maxSpeed);
                    moose.jostleCooldown = mate.jostleCooldown = 0;
                    moose.setAnimation(EntityMoose.NO_ANIMATION);
                    mate.setAnimation(EntityMoose.NO_ANIMATION);
                    moose.forceJostleWith(mate);
                    moose.setAntlered(false);
                    check(
                        "antler_loss_cancels_pair",
                        moose.partnerForQa() == null && mate.partnerForQa() == null,
                        "symmetric");
                    next(4);
                }
            } else if (stage == 4) {
                if (wolf.getAttackTarget() == moose || ticks >= 150) {
                    check("wild_wolf_targets_moose", wolf.getAttackTarget() == moose, "tick=" + ticks);
                    wolf.setTamed(true);
                    wolf.setAttackTarget(null);
                    for (int i = 0; i < 100; i++) wolf.targetTasks.onUpdateTasks();
                    check("tamed_wolf_no_hunt", wolf.getAttackTarget() == null, "no target");
                    next(5);
                }
            } else if (stage == 5) {
                if (mate.getDistanceToEntity(moose) < 3 || ticks >= 150) {
                    check(
                        "baby_follows_parent",
                        mate.getDistanceToEntity(moose) < 3 && mate.getHealth() == 55,
                        "tick=" + ticks + " dist=" + mate.getDistanceToEntity(moose));
                    next(6);
                }
            } else if (stage == 6) {
                if (moose.getDistanceToEntity(player) < 3 || ticks >= 150) {
                    check(
                        "held_dandelion_tempt",
                        moose.getDistanceToEntity(player) < 3,
                        "tick=" + ticks + " dist=" + moose.getDistanceToEntity(player));
                    next(7);
                }
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    private void fail(Throwable t) {
        failed++;
        MobRewind.LOG.error("[MooseQA] exception", t);
        finish();
    }

    private void finish() {
        stage = 0;
        clean();
        chunks.close();
        MobRewind.LOG.info("[MooseQA] COMPLETE passed={} failed={}", passed, failed);
    }
}

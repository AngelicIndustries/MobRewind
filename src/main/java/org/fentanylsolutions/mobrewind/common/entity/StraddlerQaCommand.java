package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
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
import org.fentanylsolutions.mobrewind.api.straddler.StraddlerEvent;
import org.fentanylsolutions.mobrewind.common.item.ItemStradpoleBucket;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Controlled combat/transactions plus native, unscripted land/lava target acquisition and shooting. */
public final class StraddlerQaCommand extends CommandBase {

    private WorldServer world;
    private int x, z, ticks, passed, failed, frame;
    private boolean active, debug, vetoHurt, vetoSpawn, vetoPlace, reenter;
    private StraddlerEvent.Kind vetoAction;
    private StraddlerEvent.Kind mutateAction;
    private final List<Entity> owned = new ArrayList<>();
    private final List<QaChunkLease> leases = new ArrayList<>();
    private final List<Integer> shots = new ArrayList<>();
    private EntityStradpole lastShot;
    private EntityStraddleboard lastBoard;
    private boolean vetoDrop;
    private FakePlayer player;
    private final EntityStraddler[] hunters = new EntityStraddler[2];
    private final EntityVillager[] prey = new EntityVillager[2];
    private final boolean[] acquired = new boolean[2], hit = new boolean[2];
    private final EntityStradpole[] swimmers = new EntityStradpole[3];
    private final double[] swimTravel = new double[3], swimX = new double[3], swimZ = new double[3];
    private final int[] liquidTicks = new int[3];
    private final float[] swimYaw = new float[3], swimYawMax = new float[3];
    private final float[] priorYaw = new float[2], maxYaw = new float[2], pendingHealth = { -1, -1 };

    @Override
    public String getCommandName() {
        return "mobrewind_straddlerqa";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_straddlerqa <start|status|cleanup>";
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
        if (action.equals("rider")) {
            if (active) throw new CommandException("Finish native QA before the client rider fixture");
            net.minecraft.entity.player.EntityPlayerMP rider = getPlayer(sender, "MobBoardQa");
            if (rider.dimension != 0) throw new CommandException("Dedicated QA account must be in the Overworld");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            clean();
            for (QaChunkLease l : leases) l.close();
            leases.clear();
            debug = MobConfig.debugStraddler;
            MobConfig.debugStraddler = true;
            x = ((world.getSpawnPoint().posX + 5000) >> 4) * 16 + 8;
            z = ((world.getSpawnPoint().posZ + 5000) >> 4) * 16 + 8;
            QaChunkLease l = new QaChunkLease();
            leases.add(l);
            l.around(world, x, z);
            for (int dx = -31; dx <= 31; dx++) for (int dz = -31; dz <= 31; dz++) for (int y = 179; y <= 205; y++)
                world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.stone : y == 180 ? Blocks.lava : Blocks.air, 0, 2);
            rider.mountEntity(null);
            rider.addPotionEffect(
                new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.fireResistance.id, 12000, 0));
            rider.addPotionEffect(
                new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.resistance.id, 12000, 4));
            rider.setPositionAndUpdate(x + .5, 181, z - 22.5);
            rider.rotationYaw = 0;
            EntityStraddleboard board = add(new EntityStraddleboard(world), .5, 181, -20.5);
            ItemStack stack = new ItemStack(ModItems.STRADDLEBOARD);
            org.fentanylsolutions.mobrewind.common.item.ItemStraddleboard.setColor(stack, 0xB02E26);
            stack.addEnchantment(org.fentanylsolutions.mobrewind.common.enchantment.StraddleEnchantments.JUMP, 3);
            stack.addEnchantment(org.fentanylsolutions.mobrewind.common.enchantment.StraddleEnchantments.LAVAWAX, 1);
            board.setItemStack(stack);
            board.setDefaultColor(false);
            board.setColor(0xB02E26);
            MobRewind.LOG.info(
                "[BoardClientFixture] READY board={} player={}",
                board.getEntityId(),
                rider.getCommandSenderName());
        } else if (action.equals("start")) {
            if (active) throw new CommandException("QA already active");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = ((world.getSpawnPoint().posX + 5000) >> 4) * 16 + 8;
            z = ((world.getSpawnPoint().posZ + 5000) >> 4) * 16 + 8;
            active = true;
            ticks = passed = failed = 0;
            debug = MobConfig.debugStraddler;
            MobConfig.debugStraddler = true;
            try {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    QaChunkLease l = new QaChunkLease();
                    leases.add(l);
                    l.around(world, x + 64 * dx, z + 64 * dz);
                }
                for (int dx = -31; dx <= 31; dx++)
                    for (int dz = -31; dz <= 31; dz++) for (int y = 179; y <= 205; y++) world.setBlock(
                        x + dx,
                        y,
                        z + dz,
                        y == 179 ? Blocks.stone : y == 205 ? Blocks.glass : Blocks.air,
                        0,
                        2);
                immediate();
                clean();
                live();
            } catch (Throwable t) {
                error(t);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[StraddlerQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        if (e instanceof EntityLiving) ((EntityLiving) e).func_110163_bv();
        world.spawnEntityInWorld(e);
        if (!owned.contains(e)) owned.add(e);
        return e;
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[StraddlerQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void immediate() {
        EntityStraddler m = add(new EntityStraddler(world), 0, 180, 0);
        RattlesnakeQaCommand.freeze(m);
        EntityCow c = add(new EntityCow(world), 0, 180, 12);
        RattlesnakeQaCommand.freeze(c);
        c.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        c.setHealth(200);
        check(
            "adult_stats",
            m.getMaxHealth() == 28 && m.getTotalArmorValue() == 5
                && m.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                    .getBaseValue() == .8
                && m.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue() == 32,
            "28/5/.8/32");
        check("adult_dimensions", m.width == 1.65F && m.height == 3, "source");
        check("fire_immunity", !m.attackEntityFrom(DamageSource.inFire, 5), "source");
        m.attackEntityFrom(DamageSource.causeMobDamage(c), 10);
        check("armor_curve", Math.abs(m.getHealth() - 18.4F) < .001, "hp=" + m.getHealth());
        m.setHealth(28);
        m.setAttackTarget(c);
        m.setAnimation(EntityStraddler.ANIMATION_LAUNCH);
        shots.clear();
        for (frame = 0; frame < 31; frame++) {
            m.setPosition(x, 180, z);
            m.motionX = m.motionY = m.motionZ = 0;
            m.onLivingUpdate();
        }
        check("launch20", shots.equals(Arrays.asList(20)), "frames=" + shots);
        check(
            "launch_speed2",
            lastShot != null && Math.abs(
                Math.sqrt(
                    lastShot.motionX * lastShot.motionX + lastShot.motionY * lastShot.motionY
                        + lastShot.motionZ * lastShot.motionZ)
                    - 2)
                < 1E-6,
            "shot");
        check(
            "parent_uuid",
            lastShot != null && m.getUniqueID()
                .equals(lastShot.getParentId()),
            "source");
        m.setAnimation(EntityStraddler.NO_ANIMATION);
        EntityStraddler.Shoot goal = m.new Shoot();
        shots.clear();
        for (frame = 1; frame <= 110; frame++) {
            m.ticksExisted = frame;
            m.setPosition(x, 180, z);
            m.motionX = m.motionY = m.motionZ = 0;
            goal.updateTask();
            m.onLivingUpdate();
        }
        check("world_frames", shots.equals(Arrays.asList(22, 52, 82)), "frames=" + shots);
        frame = 0;
        vetoSpawn = true;
        check("launch_spawn_veto", !m.launch(c), "rejected");
        vetoSpawn = false;
        vetoAction = StraddlerEvent.Kind.LAUNCH;
        check("launch_action_veto", !m.launch(c), "rejected");
        vetoAction = null;
        reenter = true;
        check("launch_reentrant_outer", m.launch(c), "one outer");
        reenter = false;
        NBTTagCompound n = new NBTTagCompound();
        m.setStradpoleCount(7);
        m.writeEntityToNBT(n);
        EntityStraddler loaded = new EntityStraddler(world);
        loaded.readEntityFromNBT(n);
        check(
            "adult_nbt",
            loaded.getStradpoleCount() == 7 && loaded.getAnimation() == EntityStraddler.NO_ANIMATION,
            "safe animation reset");
        larvaChecks(m, c);
        bucketChecks();
        boardChecks();
        craftingAndSpawnChecks();
    }

    private void larvaChecks(EntityStraddler m, EntityCow c) {
        EntityStradpole p = add(new EntityStradpole(world), 20, 190, 0);
        p.setNoAI(true);
        check("larva_stats", p.getMaxHealth() == 4 && p.width == .5F && p.height == .5F, "source");
        p.setParentId(m.getUniqueID());
        p.shoot(1, .2, 0, 2, 0);
        check("launched", p.isLaunched() && p.isDespawnSoon(), "source");
        p.motionX = 1;
        p.motionY = .25;
        p.motionZ = .5;
        p.onImpact(
            new MovingObjectPosition(x + 21, 190, z, 4, net.minecraft.util.Vec3.createVectorHelper(x + 21, 190, z)));
        check("bounce_x", p.motionX == -1 && p.motionY == .25 && p.motionZ == .5, "reflection");
        c.hurtResistantTime = 0;
        c.setHealth(200);
        p.setPosition(x, 180, z + 11);
        p.onImpact(new MovingObjectPosition(c));
        check("damage3", c.getHealth() == 197 && !p.isLaunched(), "hp=" + c.getHealth());
        p.setLaunched(true);
        c.hurtResistantTime = 0;
        vetoHurt = true;
        double dx = c.motionX, dy = c.motionY, dz = c.motionZ;
        p.onImpact(new MovingObjectPosition(c));
        vetoHurt = false;
        check(
            "damage_veto",
            c.getHealth() == 197 && c.motionX == dx && c.motionY == dy && c.motionZ == dz,
            "no added impulse");
        p.setLaunched(true);
        p.onImpact(new MovingObjectPosition(m));
        check("family_immune", p.isLaunched() && m.getHealth() == 28, "not a valid hit");
        NBTTagCompound n = new NBTTagCompound();
        p.writeEntityToNBT(n);
        n.setInteger("DespawnTimer", 100);
        EntityStradpole saved = new EntityStradpole(world);
        saved.readEntityFromNBT(n);
        saved.setPosition(x + 20, 190, z + 20);
        check(
            "projectile_nbt",
            saved.isLaunched() && saved.getParentId()
                .equals(m.getUniqueID()),
            "launch/parent/timer retained");
        saved.onLivingUpdate();
        check("expires101_reload", saved.isDead, "bounded after save");
        EntityStradpole exp = add(new EntityStradpole(world), 20, 190, 20);
        exp.setNoAI(true);
        exp.setDespawnSoon(true);
        for (int i = 0; i < 100; i++) {
            exp.setPosition(x + 20, 190, z + 20);
            exp.motionX = exp.motionY = exp.motionZ = 0;
            exp.onLivingUpdate();
        }
        check("alive100", !exp.isDead, "source");
        exp.onLivingUpdate();
        check("expires101", exp.isDead, "source");
        p.setCustomNameTag("BucketReference");
        p.setHealth(3);
        ItemStack bucket = new ItemStack(ModItems.STRADPOLE_BUCKET);
        p.saveToBucket(bucket);
        EntityStradpole release = new EntityStradpole(world);
        release.loadFromBucket(bucket);
        check(
            "bucket_state",
            release.isFromBucket() && !release.isDespawnSoon()
                && !release.isLaunched()
                && release.getHealth() == 3
                && release.getCustomNameTag()
                    .equals("BucketReference"),
            "health/name/persistent/clear temporary");
        p.setPosition(x + 20, 190, z);
        world.setBlock(x + 20, 190, z, Blocks.lava, 0, 2);
        p.handleWaterMovement();
        check("small_lava_detection", p.handleLavaMovement(), ".5-high box is not inverted");
        world.setBlockToAir(x + 20, 190, z);
        p.motionY = 20;
        p.onLivingUpdate();
        check("bounded_pitch", Math.abs(p.swimPitch) <= 55, "pitch=" + p.swimPitch);
    }

    private void bucketChecks() {
        player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "StraddlerQA"));
        player.setPosition(x - 20, 180, z - 20);
        world.playerEntities.add(player);
        EntityStradpole p = add(new EntityStradpole(world), -20, 180, -18);
        p.setNoAI(true);
        ItemStack lava = new ItemStack(Items.lava_bucket);
        player.setCurrentItemOrArmor(0, lava);
        vetoAction = StraddlerEvent.Kind.CAPTURE;
        check("capture_veto", !p.capture(player, lava) && !p.isDead && player.getHeldItem() == lava, "preserved");
        vetoAction = null;
        mutateAction = StraddlerEvent.Kind.CAPTURE;
        check(
            "capture_changed_stack",
            !p.capture(player, lava) && !p.isDead && lava.stackSize == 1,
            "hook mutation retained without payout");
        mutateAction = null;
        reenter = true;
        check(
            "capture_success",
            p.capture(player, lava) && p.isDead
                && player.getHeldItem()
                    .getItem() == ModItems.STRADPOLE_BUCKET,
            "one bucket");
        reenter = false;
        ItemStradpoleBucket item = (ItemStradpoleBucket) ModItems.STRADPOLE_BUCKET;
        ItemStack bucket = player.getHeldItem();
        mutateAction = StraddlerEvent.Kind.RELEASE;
        check(
            "release_changed_stack",
            !item.empty(world, player, bucket, x - 20, 180, z - 15, 1) && world.isAirBlock(x - 20, 180, z - 15),
            "no free fish after callback inventory mutation");
        mutateAction = null;
        vetoPlace = true;
        check(
            "release_place_veto",
            !item.empty(world, player, bucket, x - 20, 180, z - 15, 1) && world.isAirBlock(x - 20, 180, z - 15),
            "rollback lava");
        vetoPlace = false;
        vetoSpawn = true;
        check(
            "release_spawn_veto",
            !item.empty(world, player, bucket, x - 20, 180, z - 15, 1) && world.isAirBlock(x - 20, 180, z - 15),
            "rollback lava");
        vetoSpawn = false;
        check(
            "release_success",
            item.empty(world, player, bucket, x - 20, 180, z - 15, 1) && world.getBlock(x - 20, 180, z - 15)
                .getMaterial() == net.minecraft.block.material.Material.lava,
            "fish+lava");
        world.setBlockToAir(x - 20, 180, z - 15);
        EntityStradpole grow = add(new EntityStradpole(world), -20, 180, -18);
        grow.setNoAI(true);
        grow.setFromBucket(true);
        ItemStack food = new ItemStack(ModItems.MOSQUITO_LARVA, 2);
        player.setCurrentItemOrArmor(0, food);
        seedGrowth(grow, true);
        vetoAction = StraddlerEvent.Kind.GROW;
        check("grow_veto", !grow.feed(player, food) && !grow.isDead && food.stackSize == 2, "preserved");
        vetoAction = null;
        seedGrowth(grow, true);
        mutateAction = StraddlerEvent.Kind.GROW;
        check(
            "growth_changed_stack",
            !grow.feed(player, food) && !grow.isDead && food.stackSize == 2,
            "abort stale resource");
        mutateAction = null;
        seedGrowth(grow, true);
        vetoSpawn = true;
        check("grow_spawn_veto", !grow.feed(player, food) && !grow.isDead && food.stackSize == 2, "preserved");
        vetoSpawn = false;
        seedGrowth(grow, true);
        check("growth_success", grow.feed(player, food) && grow.isDead && food.stackSize == 1, "adult/one food");
        EntityStradpole noGrowth = add(new EntityStradpole(world), -20, 180, -18);
        seedGrowth(noGrowth, false);
        check(
            "failed_roll_consumes",
            noGrowth.feed(player, food) && !noGrowth.isDead && food.stackSize == 0,
            "source roll failure");
    }

    private void seedGrowth(EntityStradpole pole, boolean success) {
        // BugTorch replaces java.util.Random; find a seed against the installed generator, not Java's LCG.
        for (long seed = 0; seed < 10000; seed++) {
            pole.getRNG()
                .setSeed(seed);
            if ((pole.getRNG()
                .nextFloat() < .45F) == success) {
                pole.getRNG()
                    .setSeed(seed);
                return;
            }
        }
        throw new IllegalStateException("No reproducible growth seed");
    }

    private void boardChecks() {
        player.playerNetServerHandler = new net.minecraft.network.NetHandlerPlayServer(
            MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            player);
        player.setPosition(x - 20, 180, z - 20);
        org.fentanylsolutions.mobrewind.common.item.ItemStraddleboard item = (org.fentanylsolutions.mobrewind.common.item.ItemStraddleboard) ModItems.STRADDLEBOARD;
        ItemStack stack = new ItemStack(item);
        player.setCurrentItemOrArmor(0, stack);
        vetoAction = StraddlerEvent.Kind.BOARD_PLACE;
        check(
            "board_place_veto",
            !item.place(world, player, stack, x - 20, 180, z - 22) && stack.stackSize == 1,
            "retained");
        vetoAction = null;
        vetoSpawn = true;
        check(
            "board_spawn_veto",
            !item.place(world, player, stack, x - 20, 180, z - 22) && stack.stackSize == 1,
            "retained");
        vetoSpawn = false;
        mutateAction = StraddlerEvent.Kind.BOARD_PLACE;
        check(
            "board_changed_stack",
            !item.place(world, player, stack, x - 20, 180, z - 22) && stack.stackSize == 1,
            "no free board after callback mutation");
        mutateAction = null;
        reenter = true;
        check(
            "board_place",
            item.place(world, player, stack, x - 20, 180, z - 22) && stack.stackSize == 0,
            "one consumed");
        reenter = false;
        EntityStraddleboard b = lastBoard;
        check("board_dimensions", b.width == 1.5F && b.height == .35F, "source");
        check("board_default_color", b.getColor() == 0xADC3D7, "source");
        check("board_owns_stack", b.getItemStack() != stack && b.getItemStack().stackSize == 1, "snapshot");
        check(
            "board_non_damageable_enchantable",
            new ItemStack(item).isItemEnchantable()
                && !net.minecraft.enchantment.Enchantment.unbreaking.canApplyAtEnchantingTable(new ItemStack(item)),
            "unused source durability omitted");
        net.minecraft.enchantment.Enchantment jump = org.fentanylsolutions.mobrewind.common.enchantment.StraddleEnchantments.JUMP;
        net.minecraft.enchantment.Enchantment wax = org.fentanylsolutions.mobrewind.common.enchantment.StraddleEnchantments.LAVAWAX;
        net.minecraft.enchantment.Enchantment friend = org.fentanylsolutions.mobrewind.common.enchantment.StraddleEnchantments.SERPENTFRIEND;
        net.minecraft.enchantment.Enchantment returns = org.fentanylsolutions.mobrewind.common.enchantment.StraddleEnchantments.RETURN;
        check(
            "board_book_list",
            Arrays.asList(net.minecraft.enchantment.Enchantment.enchantmentsBookList)
                .containsAll(Arrays.asList(jump, wax, friend, returns)),
            "all four registered after legacy static initialization");
        check(
            "board_enchants",
            jump.getMaxLevel() == 3 && jump.getMinEnchantability(3) == 14
                && jump.getMaxEnchantability(3) == 40
                && wax.getMaxLevel() == 1
                && wax.getMinEnchantability(1) == 18
                && wax.getMaxEnchantability(1) == 21
                && !friend.canApply(new ItemStack(Items.stick)),
            "source windows");
        java.util.Map enchantable = net.minecraft.enchantment.EnchantmentHelper
            .mapEnchantmentData(20, new ItemStack(item));
        check(
            "board_table",
            enchantable != null && enchantable.containsKey(jump.effectId)
                && enchantable.containsKey(wax.effectId)
                && enchantable.containsKey(friend.effectId)
                && enchantable.containsKey(returns.effectId),
            "all four available");
        stack = new ItemStack(item);
        stack.setStackDisplayName("QA Board");
        stack.addEnchantment(jump, 3);
        stack.addEnchantment(wax, 1);
        stack.addEnchantment(friend, 1);
        stack.addEnchantment(returns, 1);
        org.fentanylsolutions.mobrewind.common.item.ItemStraddleboard.setColor(stack, 0x123456);
        b.setItemStack(stack);
        b.setColor(0x123456);
        b.setDefaultColor(false);
        NBTTagCompound saved = new NBTTagCompound();
        b.writeEntityToNBT(saved);
        EntityStraddleboard loaded = new EntityStraddleboard(world);
        loaded.readEntityFromNBT(saved);
        check(
            "board_nbt",
            loaded.getColor() == 0x123456 && ItemStack.areItemStacksEqual(stack, loaded.getItemStack()),
            "name/dye/enchantments");
        vetoAction = StraddlerEvent.Kind.BOARD_MOUNT;
        check("board_mount_veto", !b.interactFirst(player) && player.ridingEntity == null, "no mount");
        vetoAction = null;
        check(
            "board_mount",
            b.interactFirst(player) && player.ridingEntity == b && b.riddenByEntity == player,
            "bidirectional");
        b.updateRiderPosition();
        check(
            "board_standing",
            !b.shouldRiderSit() && Math.abs(player.boundingBox.minY - b.posY - .5) < .001,
            "feet+.5");
        EntityBoneSerpent serpent = add(new EntityBoneSerpent(world), -25, 180, -22);
        check(
            "serpentfriend_immunity",
            EntityBoneSerpent.isSerpentFriend(player) && !serpent.attackEntityAsMob(player),
            "mount protection");
        check("serpentfriend_attraction", serpent.getFriendlyBoard() == b, "loaded occupied board");
        serpent.setDead();
        b.setPosition(x - 20.5, 181, z - 22.5);
        for (int dx = -23; dx <= -18; dx++)
            for (int dz = -26; dz <= -20; dz++) world.setBlock(x + dx, 180, z + dz, Blocks.lava, 0, 2);
        b.motionX = b.motionY = b.motionZ = 0;
        b.onGround = false;
        check("board_surface_jump", b.canJump(), "lava surface");
        player.moveForward = 1;
        player.rotationYaw = 90;
        b.ticksExisted = 50;
        b.onUpdate();
        check("lavawax", player.isPotionActive(net.minecraft.potion.Potion.fireResistance), "100 ticks");
        float yaw = b.rotationYaw;
        double before = b.posZ;
        b.onUpdate();
        check("board_forward", Math.abs(b.posZ - before) > .05, "server rider input");
        check("board_yaw_cap", Math.abs(MathHelper.wrapAngleTo180_float(b.rotationYaw - yaw)) <= 6.001, "one writer");
        b.setPosition(x - 20.5, 181, z - 22.5);
        b.motionX = b.motionY = b.motionZ = 0;
        player.moveForward = 0;
        b.jumpInput(player, true);
        for (int i = 0; i < 5; i++) b.onUpdate();
        b.jumpInput(player, false);
        double y = b.posY;
        b.onUpdate();
        check("board_charged_jump", b.posY > y + 1.9, "measured server hold");
        check(
            "board_charge_curve",
            EntityStraddleboard.chargeStrength(5) == 50 && EntityStraddleboard.chargeStrength(10) == 100
                && EntityStraddleboard.chargeStrength(11) == 90,
            "horse input curve");
        player.mountEntity(null);
        b.setPosition(x - 20.5, 190, z - 22.5);
        b.motionX = b.motionY = b.motionZ = 0;
        b.onGround = false;
        // Loading clears transient jump charge and forward input before the source air-gravity check.
        b.writeEntityToNBT(saved);
        b.readEntityFromNBT(saved);
        b.onUpdate();
        check(
            "board_air_gravity",
            Math.abs(b.motionY + .98F) < .0001 && b.motionX == 0 && b.motionZ == 0,
            "unridden has no stale throttle");
        vetoAction = StraddlerEvent.Kind.BOARD_BREAK;
        check("board_break_veto", !b.attackEntityFrom(DamageSource.generic, 1) && !b.isRemoveLogic(), "retained");
        vetoAction = null;
        check("board_fireproof", !b.attackEntityFrom(DamageSource.inFire, 100), "source");
        player.inventory.clearInventory(null, -1);
        b.attackEntityFrom(DamageSource.generic, 1);
        for (int i = 0; i < 4; i++) b.onUpdate();
        check("board_remove_pending4", !b.isDead, "source delay");
        b.onUpdate();
        check("board_return5", b.isDead && player.inventory.hasItem(item), "exactly one return");
        check(
            "board_return_state",
            ItemStack.areItemStacksEqual(stack, player.inventory.getStackInSlot(0)),
            "dye/enchant/name preserved");
        EntityStraddleboard dropped = add(new EntityStraddleboard(world), -28, 180, -28);
        dropped.attackEntityFrom(DamageSource.generic, 1);
        vetoDrop = true;
        for (int i = 0; i < 5; i++) dropped.onUpdate();
        check("board_drop_veto", !dropped.isDead && dropped.isRemoveLogic(), "retryable item not lost");
        dropped.writeEntityToNBT(saved);
        EntityStraddleboard resumed = add(new EntityStraddleboard(world), -28, 180, -28);
        resumed.readEntityFromNBT(saved);
        dropped.setDead();
        vetoDrop = false;
        resumed.onUpdate();
        check("board_drop_reload", resumed.isDead, "pending return survives save/load");
        player.setPosition(x - 20, 180, z - 20);
        player.capabilities.isCreativeMode = true;
        ItemStack free = new ItemStack(item);
        player.setCurrentItemOrArmor(0, free);
        check(
            "board_creative",
            item.place(world, player, free, x - 18, 181, z - 20) && free.stackSize == 1,
            "no consumption");
        player.capabilities.isCreativeMode = false;
        for (int dx = -23; dx <= -18; dx++)
            for (int dz = -26; dz <= -20; dz++) world.setBlockToAir(x + dx, 180, z + dz);
    }

    private void craftingAndSpawnChecks() {
        net.minecraft.inventory.InventoryCrafting inv = new net.minecraft.inventory.InventoryCrafting(
            new net.minecraft.inventory.Container() {

                @Override
                public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer p) {
                    return true;
                }
            },
            3,
            3);
        org.fentanylsolutions.mobrewind.common.item.StraddleboardDyeRecipe dye = new org.fentanylsolutions.mobrewind.common.item.StraddleboardDyeRecipe();
        ItemStack source = new ItemStack(ModItems.STRADDLEBOARD);
        source.setStackDisplayName("Dye QA");
        source.addEnchantment(org.fentanylsolutions.mobrewind.common.enchantment.StraddleEnchantments.JUMP, 3);
        inv.setInventorySlotContents(0, source);
        inv.setInventorySlotContents(1, new ItemStack(Items.dye, 1, 1));
        ItemStack red = dye.getCraftingResult(inv);
        check(
            "dye_red_source",
            red != null && org.fentanylsolutions.mobrewind.common.item.ItemStraddleboard.color(red) == 0xB02E26,
            "modern not legacy sheep palette");
        check(
            "dye_copies_nbt",
            red != source && red.getDisplayName()
                .equals("Dye QA")
                && red.isItemEnchanted()
                && !org.fentanylsolutions.mobrewind.common.item.ItemStraddleboard.hasColor(source),
            "name/enchantment/source retained");
        inv.setInventorySlotContents(0, red);
        inv.setInventorySlotContents(1, new ItemStack(Items.dye, 1, 15));
        ItemStack blend = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(inv, world);
        check(
            "dye_red_white_og",
            blend != null && org.fentanylsolutions.mobrewind.common.item.ItemStraddleboard.color(blend) == 14129300,
            "measured OG brightness-preserving blend");
        inv.setInventorySlotContents(2, source);
        check("dye_reject_two_boards", !dye.matches(inv, world), "no duplication");
        inv.setInventorySlotContents(2, null);
        inv.setInventorySlotContents(1, new ItemStack(Items.stick));
        check("dye_reject_other", !dye.matches(inv, world), "exact dye");
        for (int i = 0; i < 9; i++) inv.setInventorySlotContents(i, new ItemStack(ModItems.STRADDLITE));
        ItemStack block = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(inv, world);
        check(
            "straddlite_compress",
            block != null && block.getItem() == net.minecraft.item.Item
                .getItemFromBlock(org.fentanylsolutions.mobrewind.common.block.ModBlocks.STRADDLITE_BLOCK),
            "nine shards");
        for (int i = 0; i < 9; i++) inv.setInventorySlotContents(i, i == 0 ? block : null);
        ItemStack shards = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(inv, world);
        check(
            "straddlite_decompress",
            shards != null && shards.getItem() == ModItems.STRADDLITE && shards.stackSize == 9,
            "nine returned");
        java.util.List<ItemStack> netherite = net.minecraftforge.oredict.OreDictionary.getOres("ingotNetherite");
        if (!netherite.isEmpty()) {
            for (int i = 0; i < 9; i++) inv.setInventorySlotContents(
                i,
                i == 0 || i == 8 ? null
                    : i == 2 || i == 4 || i == 6 ? netherite.get(0)
                        .copy() : new ItemStack(ModItems.STRADDLITE));
            ItemStack board = net.minecraft.item.crafting.CraftingManager.getInstance()
                .findMatchingRecipe(inv, world);
            check(
                "board_netherite_recipe",
                board != null && board.getItem() == ModItems.STRADDLEBOARD,
                "EFR exact ore provider");
        }
        check(
            "straddlite_resistance",
            Math.abs(
                org.fentanylsolutions.mobrewind.common.block.ModBlocks.STRADDLITE_BLOCK.getExplosionResistance(null)
                    - 1200)
                < .001,
            "source blast1200");
        int rolls = MobConfig.stradpoleSpawnRolls;
        MobConfig.stradpoleSpawnRolls = 0;
        try {
            EntityStradpole pole = new EntityStradpole(world);
            pole.setPosition(x + 25.5, 180, z + 25.5);
            world.setBlock(x + 25, 180, z + 25, Blocks.lava, 0, 2);
            check("larva_shallow_spawn", pole.getCanSpawnHere(), "one lava block and air above");
            world.setBlock(x + 25, 179, z + 25, Blocks.lava, 0, 2);
            check("larva_no_deep_spawn", !pole.getCanSpawnHere(), "source shallow floor rule");
            world.setBlock(x + 25, 179, z + 25, Blocks.stone, 0, 2);
            world.setBlock(x + 25, 181, z + 25, Blocks.stone, 0, 2);
            check("larva_no_ceiling_spawn", !pole.getCanSpawnHere(), "source open air rule");
            world.setBlockToAir(x + 25, 181, z + 25);
            world.setBlock(x + 25, 180, z + 25, Blocks.water, 0, 2);
            check("larva_no_water_spawn", !pole.getCanSpawnHere(), "water is not lava");
            check(
                "no_wrong_biome_natural_spawn",
                !org.fentanylsolutions.mobrewind.common.event.StradpoleSpawnHandler
                    .trySpawn(world, x + 25, 180, z + 25),
                "exact basalt delta gate");
        } finally {
            MobConfig.stradpoleSpawnRolls = rolls;
            world.setBlockToAir(x + 25, 180, z + 25);
        }
    }

    private void live() {
        for (int i = 0; i < 3; i++) {
            int cz = z - 20 + i * 20;
            for (int dx = -5; dx <= 5; dx++)
                for (int dz = -5; dz <= 5; dz++) for (int y = 179; y <= 187; y++) world.setBlock(
                    x + 48 + dx,
                    y,
                    cz + dz,
                    y == 179 || Math.abs(dx) == 5 || Math.abs(dz) == 5 ? Blocks.stone
                        : y <= 182 && i < 2 ? i == 0 ? Blocks.water : Blocks.lava : Blocks.air,
                    0,
                    2);
            swimmers[i] = add(new EntityStradpole(world), 48, i < 2 ? 181 : 180, -20 + i * 20);
            swimTravel[i] = 0;
            liquidTicks[i] = 0;
            swimYawMax[i] = 0;
            swimX[i] = swimmers[i].posX;
            swimZ[i] = swimmers[i].posZ;
            swimYaw[i] = swimmers[i].rotationYaw;
        }
        for (int i = 0; i < 2; i++) {
            acquired[i] = hit[i] = false;
            maxYaw[i] = 0;
            pendingHealth[i] = -1;
            if (i == 1) {
                for (int a = -26; a <= 26; a++) for (int b = 6; b <= 29; b++)
                    for (int y = 180; y <= 182; y++) world.setBlock(x + a, y, z + b, Blocks.lava, 0, 2);
                for (int a = 12; a <= 16; a++)
                    for (int b = 16; b <= 20; b++) world.setBlock(x + a, 182, z + b, Blocks.stone, 0, 2);
            }
            hunters[i] = add(new EntityStraddler(world), -16, i == 0 ? 180 : 183, i == 0 ? -18 : 18);
            prey[i] = add(new EntityVillager(world), 14, i == 0 ? 180 : 183, i == 0 ? -18 : 18);
            RattlesnakeQaCommand.freeze(prey[i]);
            prey[i].getEntityAttribute(SharedMonsterAttributes.maxHealth)
                .setBaseValue(200);
            prey[i].setHealth(200);
            priorYaw[i] = hunters[i].rotationYaw;
        }
        MobRewind.LOG.info("[StraddlerQA] LIVE_START");
    }

    @SubscribeEvent
    public void joined(EntityJoinWorldEvent e) {
        if (!active || e.world != world) return;
        if (e.entity instanceof net.minecraft.entity.item.EntityItem && vetoDrop) {
            e.setCanceled(true);
            return;
        }
        if (e.entity instanceof net.minecraft.entity.item.EntityItem && e.entity.getDistanceSq(x, 180, z) < 4096
            && !owned.contains(e.entity)) owned.add(e.entity);
        if (e.entity instanceof EntityStradpole || e.entity instanceof EntityStraddler
            || e.entity instanceof EntityStraddleboard) {
            if (vetoSpawn) {
                e.setCanceled(true);
                return;
            }
            if (!owned.contains(e.entity)) owned.add(e.entity);
            if (e.entity instanceof EntityStraddleboard) lastBoard = (EntityStraddleboard) e.entity;
            if (e.entity instanceof EntityStradpole && ((EntityStradpole) e.entity).getParentId() != null) {
                lastShot = (EntityStradpole) e.entity;
                shots.add(frame);
            }
        }
    }

    @SubscribeEvent
    public void action(StraddlerEvent e) {
        if (!active) return;
        if (e.kind == vetoAction) e.setCanceled(true);
        if (e.kind == mutateAction && e.player != null && e.player.getHeldItem() != null) e.player.getHeldItem()
            .setStackDisplayName("Changed by QA hook");
        if (reenter && e.kind == StraddlerEvent.Kind.CAPTURE) check(
            "capture_reentrant",
            !((EntityStradpole) e.entity).capture(e.player, e.player.getHeldItem()),
            "nested rejected");
        if (reenter && e.kind == StraddlerEvent.Kind.BOARD_PLACE) check(
            "board_reentrant",
            !((org.fentanylsolutions.mobrewind.common.item.ItemStraddleboard) ModItems.STRADDLEBOARD)
                .place(world, e.player, e.player.getHeldItem(), e.entity.posX, e.entity.posY, e.entity.posZ),
            "nested rejected");
        if (reenter && e.kind == StraddlerEvent.Kind.LAUNCH) {
            EntityStraddler m = (EntityStraddler) e.entity;
            check("launch_reentrant", !m.launch(m.getAttackTarget()), "nested rejected");
        }
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (!active) return;
        if (vetoHurt) e.setCanceled(true);
        for (int i = 0; i < 2; i++)
            if (e.entityLiving == prey[i] && e.source.getEntity() == hunters[i] && !e.isCanceled())
                pendingHealth[i] = prey[i].getHealth();
    }

    @SubscribeEvent
    public void place(BlockEvent.PlaceEvent e) {
        if (active && vetoPlace) e.setCanceled(true);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            for (int i = 0; i < swimmers.length; i++) {
                EntityStradpole s = swimmers[i];
                double dx = s.posX - swimX[i], dz = s.posZ - swimZ[i];
                swimTravel[i] += Math.sqrt(dx * dx + dz * dz);
                swimX[i] = s.posX;
                swimZ[i] = s.posZ;
                swimYawMax[i] = Math
                    .max(swimYawMax[i], Math.abs(MathHelper.wrapAngleTo180_float(s.rotationYaw - swimYaw[i])));
                swimYaw[i] = s.rotationYaw;
                if (s.isInWater() || s.handleLavaMovement()) liquidTicks[i]++;
            }
            for (int i = 0; i < 2; i++) {
                acquired[i] |= hunters[i].getAttackTarget() == prey[i];
                hit[i] |= pendingHealth[i] >= 0 && prey[i].getHealth() < pendingHealth[i];
                pendingHealth[i] = -1;
                maxYaw[i] = Math
                    .max(maxYaw[i], Math.abs(MathHelper.wrapAngleTo180_float(hunters[i].rotationYaw - priorYaw[i])));
                priorYaw[i] = hunters[i].rotationYaw;
                if (ticks % 40 == 0) MobRewind.LOG.info(
                    "[StraddlerQA] LIVE phase={} tick={} pos={},{},{} hp={} hit={} yawMax={}",
                    i,
                    ticks,
                    hunters[i].posX,
                    hunters[i].posY,
                    hunters[i].posZ,
                    prey[i].getHealth(),
                    hit[i],
                    maxYaw[i]);
            }
            if (ticks >= 800 || ticks >= 400 && hit[0] && hit[1]) {
                for (int i = 0; i < swimmers.length; i++) {
                    check("native_larva_movement_" + i, swimTravel[i] > 1, "distance=" + swimTravel[i]);
                    check(
                        "native_larva_alive_" + i,
                        swimmers[i].isEntityAlive() && swimmers[i].getHealth() == 4,
                        "hp=" + swimmers[i].getHealth());
                    check("native_larva_yaw_" + i, swimYawMax[i] <= 3.01, "yawMax=" + swimYawMax[i]);
                    if (i < 2) check(
                        "native_larva_retains_liquid_" + i,
                        liquidTicks[i] > ticks * .95,
                        "liquid=" + liquidTicks[i] + "/" + ticks);
                }
                for (int i = 0; i < 2; i++) {
                    check("native_acquire_" + i, acquired[i], "actual goals");
                    check("native_hit_" + i, hit[i], "actual launched larva");
                    check("native_yaw_" + i, maxYaw[i] <= 15.01F, "max=" + maxYaw[i]);
                    check("native_survives_" + i, hunters[i].getHealth() == 28, "hp=" + hunters[i].getHealth());
                }
                finish();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void clean() {
        for (Entity e : new ArrayList<>(owned)) e.setDead();
        owned.clear();
        if (player != null) {
            world.playerEntities.remove(player);
            player = null;
        }
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[StraddlerQA] EXCEPTION", t);
        finish();
    }

    private void finish() {
        active = false;
        MobRewind.LOG.info("[StraddlerQA] SUMMARY passed={} failed={}", passed, failed);
        clean();
        for (QaChunkLease l : leases) l.close();
        leases.clear();
        MobConfig.debugStraddler = debug;
    }
}

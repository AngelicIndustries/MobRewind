package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.structure.ComponentScatteredFeaturePieces;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.item.AncientDartLoot;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public final class CapuchinQaCommand extends CommandBase {

    private final QaChunkLease chunks = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private int x, z, stage, ticks, passed, failed, throwsSeen, firstThrow = -1, lastThrow = -1;
    private boolean foodProtected;
    private EntityCapuchinMonkey a, b;
    private EntityCow victim;
    private EntityItem food;

    public String getCommandName() {
        return "mobrewind_capuchinqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_capuchinqa <start|status|cleanup>";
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
            if (stage != 0) throw new net.minecraft.command.CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX + 1900;
            z = world.getSpawnPoint().posZ + 1900;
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
        sender.addChatMessage(
            new ChatComponentText("[CapuchinQA] stage=" + stage + " passed=" + passed + " failed=" + failed));
    }

    private AxisAlignedBB area() {
        return AxisAlignedBB.getBoundingBox(x - 27, 173, z - 27, x + 27, 212, z + 27);
    }

    private void prepare() {
        for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) for (int y = 175; y <= 201; y++)
            world.setBlock(x + dx, y, z + dz, y <= 180 ? Blocks.stone : Blocks.air, 0, 2);
    }

    private void clean() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        if (world != null) for (Object o : world.getEntitiesWithinAABB(Entity.class, area()))
            if (!(o instanceof EntityPlayer)) ((Entity) o).setDead();
    }

    private <T extends Entity> T add(T e, double dx, double dz) {
        e.setLocationAndAngles(x + dx, 181, z + dz, 0, 0);
        if (e instanceof EntityLiving) ((EntityLiving) e).setCustomNameTag("CapuchinTraceQA");
        check(
            "spawn",
            world.spawnEntityInWorld(e),
            e.getClass()
                .getSimpleName());
        owned.add(e);
        return e;
    }

    private EntityCapuchinMonkey monkey(double dx, double dz) {
        return add(new EntityCapuchinMonkey(world), dx, dz);
    }

    private void tame(EntityCapuchinMonkey e) {
        e.setTamed(true);
        e.func_152115_b("6a9f0df4-7126-4900-ae53-5c2027cb6c62");
    }

    private void keep(EntityLiving e, String goal) {
        for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<EntityAITasks.EntityAITaskEntry>(
            e.tasks.taskEntries))
            if (!entry.action.getClass()
                .getSimpleName()
                .equals(goal)) e.tasks.removeTask(entry.action);
        for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<EntityAITasks.EntityAITaskEntry>(
            e.targetTasks.taskEntries)) e.targetTasks.removeTask(entry.action);
    }

    private EntityCow cow(double dx, double dz) {
        EntityCow e = add(new EntityCow(world) {

            @Override
            public void knockBack(Entity source, float damage, double x, double z) {}

            @Override
            public boolean canBePushed() {
                return false;
            }
        }, dx, dz);
        RattlesnakeQaCommand.freeze(e);
        e.entityCollisionReduction = 1;
        e.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(100);
        e.setHealth(100);
        return e;
    }

    private void immediate() {
        EntityCapuchinMonkey e = monkey(.5, .5);
        RattlesnakeQaCommand.freeze(e);
        check(
            "attributes",
            e.getMaxHealth() == 10 && near(e.width, .65)
                && near(e.height, .75)
                && near(
                    e.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getBaseValue(),
                    .4)
                && e.stepHeight == 2,
            "10/2/.4/.65/.75/step2");
        e.setGrowingAge(-24000);
        check("baby", near(e.width, .325) && near(e.height, .375), "half box");
        e.setGrowingAge(0);
        IEntityLivingData group = null;
        int variant = -1;
        for (int i = 0; i < 16; i++) {
            EntityCapuchinMonkey spawn = new EntityCapuchinMonkey(world);
            group = spawn.onSpawnWithEgg(group);
            if (i == 0) variant = spawn.getVariant();
            check("group_variant_" + i, spawn.getVariant() == variant, "shared variant=" + variant);
        }
        FakePlayer p = FakePlayerFactory
            .get(world, new GameProfile(UUID.fromString("6a9f0df4-7126-4900-ae53-5c2027cb6c62"), "CapuchinQA"));
        if (p.playerNetServerHandler == null) p.playerNetServerHandler = new net.minecraft.network.NetHandlerPlayServer(
            MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            p);
        ItemStack saved = p.getHeldItem();
        boolean creative = p.capabilities.isCreativeMode, sneaking = p.isSneaking();
        double px = p.posX, py = p.posY, pz = p.posZ;
        try {
            p.setPosition(x + .5, 181, z + .5);
            p.capabilities.isCreativeMode = false;
            p.setSneaking(false);
            p.setCurrentItemOrArmor(0, new ItemStack(ModItems.BANANA, 64));
            e.getRNG()
                .setSeed(12);
            int attempts = 0;
            while (!e.isTamed() && attempts++ < 30) e.interact(p);
            check("banana_tame", e.isOwner(p) && p.getHeldItem().stackSize == 64 - attempts, "attempts=" + attempts);
            e.setHealth(3);
            check("heal", e.interact(p) && e.getHealth() == 8, "banana +5");
            e.setHealth(10);
            p.setCurrentItemOrArmor(0, new ItemStack(ModItems.MAGGOT, 2));
            check("insect_breeding", e.interact(p) && e.isInLove() && p.getHeldItem().stackSize == 1, "not bananas");
            e.resetInLove();
            p.setCurrentItemOrArmor(0, new ItemStack(ModItems.ANCIENT_DART, 2));
            check(
                "dart_upgrade",
                e.interact(p) && e.hasDart() && p.getHeldItem().stackSize == 1,
                "one permanent upgrade");
            p.setCurrentItemOrArmor(0, new ItemStack(Items.shears));
            check(
                "shear_dart",
                e.interact(p) && !e.hasDart()
                    && p.getHeldItem()
                        .getItemDamage() == 1,
                "source removes dart/damages shears");
            p.setCurrentItemOrArmor(0, null);
            e.interact(p);
            check("follow_command", e.getCommand() == 1, "command");
            e.interact(p);
            check("stay_command", e.getCommand() == 2 && e.isSitting() && e.forcedSit, "command");
            e.interact(p);
            check("wander_command", e.getCommand() == 0 && !e.isSitting(), "command");
            p.setSneaking(true);
            check("head_mount", e.interact(p) && e.ridingEntity == p, "owner sneaks");
            for (int i = 0; i < 19; i++) e.updateRidden();
            check(
                "head_mount_grace",
                e.ridingEntity == p && near(e.posY, p.posY + p.height + .1) && e.limbSwingAmount == 0,
                "19ticks grace no walking gait");
            e.updateRidden();
            check("head_dismount", e.ridingEntity == null, "20tick sneaking");
            p.setSneaking(false);
            e.setDart(true);
            e.setVariant(3);
            e.setCommand(2);
            NBTTagCompound tag = new NBTTagCompound();
            e.writeEntityToNBT(tag);
            EntityCapuchinMonkey reload = new EntityCapuchinMonkey(world);
            reload.readEntityFromNBT(tag);
            check(
                "nbt",
                reload.isOwner(p) && reload.hasDart()
                    && reload.getVariant() == 3
                    && reload.getCommand() == 2
                    && reload.isSitting()
                    && reload.forcedSit
                    && reload.getAnimation() == EntityCapuchinMonkey.NO_ANIMATION,
                "transient targets/animation not saved");
            EntityCapuchinMonkey child = e.createChild(e);
            check("offspring", child.getVariant() == 3 && !child.isTamed(), "inherited skin, wild");
            p.capabilities.isCreativeMode = true;
            e.setHealth(3);
            p.setCurrentItemOrArmor(0, new ItemStack(ModItems.BANANA, 2));
            e.interact(p);
            check("creative_feed", p.getHeldItem().stackSize == 2 && e.getHealth() == 8, "no consume");
        } finally {
            if (e.ridingEntity != null) e.mountEntity(null);
            p.setCurrentItemOrArmor(0, saved);
            p.capabilities.isCreativeMode = creative;
            p.setSneaking(sneaking);
            p.setPosition(px, py, pz);
        }
        e.setCommand(0);
        e.setPosition(x + .5, 181, z + .5);
        e.setAnimation(EntityCapuchinMonkey.NO_ANIMATION);
        EntityCow c = cow(.5, 1.5);
        e.setAttackTarget(c);
        e.setAnimation(EntityCapuchinMonkey.ANIMATION_SCRATCH);
        e.setAnimationTick(10);
        e.scratch();
        check("scratch_contact", c.getHealth() == 98, "2 damage");
        c.hurtResistantTime = 0;
        c.motionX = c.motionY = c.motionZ = 0;
        KomodoQaCommand.CancelDamage cancellation = new KomodoQaCommand.CancelDamage(c);
        MinecraftForge.EVENT_BUS.register(cancellation);
        try {
            e.scratch();
            check("scratch_cancel_no_knockback", c.getHealth() == 98 && c.motionX == 0 && c.motionZ == 0, "protection");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(cancellation);
        }
        c.setPosition(x + .5, 181, z + 8.5);
        c.hurtResistantTime = 0;
        e.scratch();
        check("scratch_range", c.getHealth() == 98, "no long-distance hit");
        c.setPosition(x + .5, 181, z + 2.5);
        world.setBlock(x, 181, z + 1, Blocks.stone);
        world.setBlock(x, 182, z + 1, Blocks.stone);
        e.scratch();
        check("scratch_wall", c.getHealth() == 98, "fresh LOS");
        check("throw_wall", !e.throwAtTarget(), "no projectiles through wall");
        world.setBlockToAir(x, 181, z + 1);
        world.setBlockToAir(x, 182, z + 1);
        e.setHealth(10);
        e.hurtResistantTime = 0;
        check("tamed_damage", e.attackEntityFrom(DamageSource.causeMobDamage(c), 7) && e.getHealth() == 8, "(7+1)/4");
        check("inwall_immune", !e.attackEntityFrom(DamageSource.inWall, 10), "immune");
        e.captureDrops = true;
        e.capturedDrops.clear();
        e.setDart(true);
        e.dropEquipment(false, 0);
        check(
            "dart_death_drop",
            e.capturedDrops.size() == 1 && e.capturedDrops.get(0)
                .getEntityItem()
                .getItem() == ModItems.ANCIENT_DART && !e.hasDart(),
            "exactly one");
        e.capturedDrops.clear();
        e.captureDrops = false;
        c.setPosition(x + .5, 181, z + 2.5);
        c.setHealth(100);
        c.hurtResistantTime = 0;
        EntityTossedItem rock = new EntityTossedItem(world, e);
        rock.onImpact(new MovingObjectPosition(c));
        check("rock_impact", c.getHealth() == 96 && rock.isDead, "4 and consumed");
        c.hurtResistantTime = 0;
        EntityTossedItem dart = new EntityTossedItem(world, e);
        dart.setDart(true);
        dart.onImpact(new MovingObjectPosition(c));
        check("dart_pierces", c.getHealth() == 88 && !dart.isDead, "8 and survives entity");
        c.hurtResistantTime = 0;
        dart.onImpact(new MovingObjectPosition(c));
        check("dart_once_per_entity", c.getHealth() == 88, "no duplicate collision hit");
        dart.onImpact(new MovingObjectPosition(x, 181, z, 1, net.minecraft.util.Vec3.createVectorHelper(x, 181, z)));
        check("dart_breaks_block", dart.isDead, "block hit");
        EntityCapuchinMonkey ally = monkey(-8.5, -8.5);
        ally.setTamed(true);
        ally.func_152115_b(e.func_152113_b());
        EntityTossedItem friendly = new EntityTossedItem(world, e);
        friendly.setDart(true);
        friendly.onImpact(new MovingObjectPosition(ally));
        check("dart_friendly_fire", ally.getHealth() == 10, "same-owner ally unharmed");
        EntityCapuchinMonkey wild = monkey(-11.5, -8.5);
        EntityTossedItem wildRock = new EntityTossedItem(world, wild);
        wildRock.onImpact(new MovingObjectPosition(ally));
        check("wild_conspecific_safe", ally.getHealth() == 10, "wild monkey cannot hit conspecific");
        EntityTossedItem savedDart = new EntityTossedItem(world, e);
        savedDart.setDart(true);
        NBTTagCompound projectileTag = new NBTTagCompound();
        savedDart.writeEntityToNBT(projectileTag);
        EntityTossedItem loaded = new EntityTossedItem(world);
        loaded.readEntityFromNBT(projectileTag);
        check("projectile_owner_nbt", loaded.isDart() && loaded.getThrower() == e, "mob owner UUID restored");
        TileEntityChest inv = new TileEntityChest();
        inv.setInventorySlotContents(0, new ItemStack(Items.diamond));
        check(
            "dart_loot_add",
            AncientDartLoot.add(inv) && inv.getStackInSlot(0)
                .getItem() == Items.diamond
                && inv.getStackInSlot(1)
                    .getItem() == ModItems.ANCIENT_DART,
            "does not replace loot");
        boolean enabled = MobConfig.addAncientDartsToTempleLoot;
        try {
            MobConfig.addAncientDartsToTempleLoot = false;
            check("loot_toggle", !AncientDartLoot.add(inv), "disabled");
        } finally {
            MobConfig.addAncientDartsToTempleLoot = enabled;
        }
        for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, new ItemStack(Items.diamond));
        check(
            "loot_full_preserves",
            !AncientDartLoot.add(inv) && inv.getStackInSlot(0)
                .getItem() == Items.diamond,
            "full inventory not overwritten");
        check(
            "peel_support",
            ModBlocks.BANANA_PEEL.canPlaceBlockAt(world, x, 181, z)
                && !ModBlocks.BANANA_PEEL.canPlaceBlockAt(world, x, 185, z),
            "solid support");
        world.setBlock(x, 181, z, ModBlocks.BANANA_PEEL);
        check(
            "peel_shape",
            near(ModBlocks.BANANA_PEEL.getCollisionBoundingBoxFromPool(world, x, 181, z).maxY, 181.5625)
                && ModBlocks.BANANA_PEEL.slipperiness == 1,
            "9px collision friction1");
        world.setBlockToAir(x, 181, z);
        double peelTravel = slideDistance(true), stoneTravel = slideDistance(false);
        check("actual_peel_slide", peelTravel > stoneTravel * 2, "peel=" + peelTravel + " stone=" + stoneTravel);
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) check(
            "peel_compost",
            ganymedes01.etfuturum.api.CompostingRegistry.getCompostChance(new ItemStack(ModBlocks.BANANA_PEEL)) == 100,
            "100 percent");
        temple();
    }

    private double slideDistance(boolean peel) {
        for (int dx = -16; dx <= 16; dx++)
            world.setBlock(x + dx, 181, z + 16, peel ? ModBlocks.BANANA_PEEL : Blocks.air, 0, 2);
        EntityCow slider = cow(-12.5, 16.5);
        slider.setPosition(slider.posX, peel ? 181.5625 : 181, slider.posZ);
        slider.motionX = .2;
        slider.motionY = 0;
        slider.motionZ = 0;
        slider.onGround = true;
        double start = slider.posX;
        for (int i = 0; i < 20; i++) slider.moveEntityWithHeading(0, 0);
        double traveled = slider.posX - start;
        slider.setDead();
        return traveled;
    }

    private void temple() {
        ComponentScatteredFeaturePieces.JunglePyramid temple = new ComponentScatteredFeaturePieces.JunglePyramid(
            new java.util.Random(22),
            x - 20,
            z - 20);
        check(
            "temple_generated",
            temple.addComponentParts(
                world,
                new java.util.Random(22),
                new StructureBoundingBox(x - 24, 0, z - 24, x + 24, 255, z + 24)),
            "real generation mixin");
        int containers = 0;
        for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) for (int y = 175; y <= 201; y++) {
            TileEntity tile = world.getTileEntity(x + dx, y, z + dz);
            if (tile instanceof IInventory) {
                IInventory inv = (IInventory) tile;
                int darts = 0;
                for (int i = 0; i < inv.getSizeInventory(); i++) {
                    ItemStack stack = inv.getStackInSlot(i);
                    if (stack != null && stack.getItem() == ModItems.ANCIENT_DART) darts += stack.stackSize;
                }
                check("temple_container_" + containers, darts == 1, "darts=" + darts);
                containers++;
            }
        }
        check("temple_four_containers", containers == 4, "count=" + containers);
        prepare();
    }

    private void next(int value) {
        clean();
        stage = value;
        ticks = throwsSeen = 0;
        firstThrow = lastThrow = -1;
        foodProtected = true;
        if (stage == 1) {
            a = monkey(.5, .5);
            b = monkey(.5, 2.5);
            tame(a);
            tame(b);
            a.setVariant(2);
            b.setVariant(2);
            a.func_146082_f(null);
            b.func_146082_f(null);
            food = add(new EntityItem(world, x + .5, 181.25, z + .5, new ItemStack(ModItems.BANANA, 4)), .5, .5);
            food.setPosition(x + .5, 181.25, z + .5);
        } else if (stage == 2) {
            a = monkey(.5, .5);
            keep(a, "RangedGoal");
            a.setDart(true);
            victim = cow(.5, 8.5);
            a.setAttackTarget(victim);
        } else if (stage == 3) {
            a = monkey(.5, .5);
            a.setHealth(2);
            food = add(new EntityItem(world, x + 4.5, 181.25, z + .5, new ItemStack(Items.egg)), 4.5, .5);
            food.setPosition(x + 4.5, 181.25, z + .5);
        } else if (stage == 4) {
            a = monkey(.5, .5);
            keep(a, "MeleeGoal");
            victim = cow(.5, 1.5);
            a.setAttackTarget(victim);
            a.attackDecision = false;
        } else finish();
    }

    @SubscribeEvent
    public void joined(EntityJoinWorldEvent e) {
        if (stage == 2 && e.entity instanceof EntityTossedItem && ((EntityTossedItem) e.entity).getThrower() == a) {
            throwsSeen++;
            if (firstThrow < 0) firstThrow = ticks;
            MobRewind.LOG.info(
                "[CapuchinQA] THROW wall={} frame={} interval={}",
                ticks,
                a.getAnimationTick(),
                lastThrow < 0 ? -1 : ticks - lastThrow);
            check("throw_frame_" + throwsSeen, a.getAnimationTick() == 5, "frame5");
            lastThrow = ticks;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (stage == 0 || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            if (stage == 1) {
                if (a.isInLove() && (!food.isEntityAlive() || food.getEntityItem().stackSize != 4))
                    foodProtected = false;
                int babies = 0;
                for (Object o : world.getEntitiesWithinAABB(EntityCapuchinMonkey.class, area())) {
                    EntityCapuchinMonkey monkey = (EntityCapuchinMonkey) o;
                    if (monkey.isChild()) {
                        babies++;
                        check("baby_inherits_variant", monkey.getVariant() == 2 && !monkey.isTamed(), "wild skin2");
                    }
                }
                if (babies > 0) {
                    check(
                        "full_ai_breed",
                        babies == 1 && ticks >= 58 && ticks <= 66 && foodProtected,
                        "tick=" + ticks + " babies=" + babies + " foodProtected=" + foodProtected);
                    next(2);
                } else if (ticks > 140) {
                    check("breed", false, "timeout");
                    next(2);
                }
            } else if (stage == 2) {
                if (ticks == 180) {
                    check(
                        "ranged_throws",
                        throwsSeen >= 8 && firstThrow <= 12,
                        "count=" + throwsSeen + " first=" + firstThrow);
                    check("ranged_hits", victim.getHealth() < 100, "health=" + victim.getHealth());
                    next(3);
                }
            } else if (stage == 3) {
                if (food.isDead) {
                    check("dropped_egg_heal", a.getHealth() == 7, "health=" + a.getHealth() + " tick=" + ticks);
                    next(4);
                } else if (ticks > 360) {
                    check("dropped_food", false, "timeout");
                    next(4);
                }
            } else if (stage == 4) {
                if (victim.getHealth() < 100) {
                    check(
                        "live_scratch",
                        victim.getHealth() == 98 && ticks >= 10 && ticks <= 15,
                        "tick=" + ticks + " health=" + victim.getHealth());
                    next(5);
                } else if (ticks > 90) {
                    check("live_scratch", false, "timeout");
                    next(5);
                }
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    private void finish() {
        clean();
        chunks.close();
        stage = 0;
        MobRewind.LOG.info("[CapuchinQA] COMPLETE passed={} failed={}", passed, failed);
    }

    private void fail(Throwable t) {
        failed++;
        MobRewind.LOG.error("[CapuchinQA] exception", t);
        finish();
    }

    private void check(String name, boolean pass, String detail) {
        if (pass) passed++;
        else failed++;
        MobRewind.LOG.info("[CapuchinQA] {} {} {}", pass ? "PASS" : "FAIL", name, detail);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }
}

package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Isolated real-world tests: no player teleport, production tuning or ordinary-session autorun. */
public final class KomodoQaCommand extends CommandBase {

    private final QaChunkLease chunks = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private int x, z, stage, ticks, passed, failed, firstHit, hitCount;
    private EntityKomodoDragon a, b;
    private EntityCow victim;
    private EntityItem food;
    private float previousHealth, previousYaw;
    private double maxYaw, maxMotion;
    private boolean sawJostle, sawAngle;
    private boolean foodProtected;

    public String getCommandName() {
        return "mobrewind_komodoqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_komodoqa <start|status|cleanup>";
    }

    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    public void processCommand(ICommandSender sender, String[] args) {
        String action = args.length == 0 ? "status" : args[0];
        if (action.equals("start")) {
            if (stage != 0) throw new net.minecraft.command.CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX + 1500;
            z = world.getSpawnPoint().posZ + 1500;
            passed = failed = 0;
            try {
                chunks.around(world, x, z);
                cleanEntities();
                for (int dx = -22; dx <= 22; dx++) for (int dz = -22; dz <= 22; dz++) for (int y = 180; y <= 188; y++)
                    world.setBlock(x + dx, y, z + dz, y == 180 ? Blocks.stone : Blocks.air, 0, 2);
                immediate();
                next(1);
            } catch (Throwable t) {
                fail(t);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[KomodoQA] stage=" + stage + " passed=" + passed + " failed=" + failed));
    }

    private AxisAlignedBB area() {
        return AxisAlignedBB.getBoundingBox(x - 25, 179, z - 25, x + 25, 210, z + 25);
    }

    private void cleanEntities() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        if (world != null) for (Object o : world.getEntitiesWithinAABB(Entity.class, area())) {
            Entity e = (Entity) o;
            if (!(e instanceof EntityPlayer)) e.setDead();
        }
    }

    private <T extends Entity> T add(T e, double dx, double dz) {
        e.setLocationAndAngles(x + dx, 181, z + dz, 0, 0);
        if (e instanceof EntityLiving) ((EntityLiving) e).setCustomNameTag("KomodoTraceQA");
        check(
            "spawn",
            world.spawnEntityInWorld(e),
            e.getClass()
                .getSimpleName());
        owned.add(e);
        return e;
    }

    private EntityKomodoDragon dragon(double dx, double dz) {
        return add(new EntityKomodoDragon(world), dx, dz);
    }

    private void keep(EntityLiving e, String... names) {
        List<EntityAITasks.EntityAITaskEntry> entries = new ArrayList<>(e.tasks.taskEntries);
        for (EntityAITasks.EntityAITaskEntry entry : entries) {
            boolean wanted = false;
            for (String n : names) if (entry.action.getClass()
                .getSimpleName()
                .equals(n)) wanted = true;
            if (!wanted) e.tasks.removeTask(entry.action);
        }
        entries = new ArrayList<>(e.targetTasks.taskEntries);
        for (EntityAITasks.EntityAITaskEntry entry : entries) e.targetTasks.removeTask(entry.action);
    }

    private void tame(EntityKomodoDragon e) {
        e.setTamed(true);
        e.func_152115_b("6a9f0df4-7126-4900-ae53-5c2027cb6c61");
    }

    private void immediate() {
        EntityKomodoDragon e = dragon(.5, .5);
        RattlesnakeQaCommand.freeze(e);
        check(
            "attributes",
            e.getMaxHealth() == 30 && near(e.width, 1.9)
                && near(e.height, .9)
                && near(
                    e.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getBaseValue(),
                    .23)
                && e.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue() == 4,
            "30/4/.23/1.9/.9");
        for (int i = 0; i < 20; i++) {
            double oldX = e.posX, oldY = e.posY, oldZ = e.posZ;
            e.setGrowingAge(-24000);
            e.setJostling(true);
            check("baby_size_" + i, near(e.width, .95) && near(e.height, .45), "no compounding");
            e.setGrowingAge(0);
            check("jostle_size_" + i, near(e.width, 1.35) && near(e.height, 1.85), "adult");
            e.setJostling(false);
            check("adult_size_" + i, near(e.width, 1.9) && near(e.height, .9), "restored");
            check(
                "resize_keeps_position_" + i,
                near(e.posX, oldX) && near(e.posY, oldY) && near(e.posZ, oldZ),
                "center anchor");
        }
        FakePlayer p = FakePlayerFactory
            .get(world, new GameProfile(UUID.fromString("6a9f0df4-7126-4900-ae53-5c2027cb6c61"), "KomodoQA"));
        if (p.playerNetServerHandler == null) p.playerNetServerHandler = new net.minecraft.network.NetHandlerPlayServer(
            MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            p);
        ItemStack saved = p.getHeldItem();
        boolean creative = p.capabilities.isCreativeMode;
        double px = p.posX, py = p.posY, pz = p.posZ;
        try {
            p.setPosition(x + .5, 181, z + 2.5);
            p.capabilities.isCreativeMode = false;
            p.setCurrentItemOrArmor(0, new ItemStack(Items.rotten_flesh, 58));
            check(
                "small_stack_fails",
                e.interact(p) && !e.isTamed() && p.getHeldItem() == null,
                "whole stack consumed");
            p.setCurrentItemOrArmor(0, new ItemStack(Items.rotten_flesh, 75));
            check(
                "large_stack_tames",
                e.interact(p) && e.isTamed() && e.isOwner(p) && p.getHeldItem() == null,
                "dictionary tag correction");
            e.setHealth(15);
            p.setCurrentItemOrArmor(0, new ItemStack(Items.rotten_flesh, 3));
            check("heal_once", e.interact(p) && e.getHealth() == 25 && p.getHeldItem().stackSize == 2, "+10 one item");
            e.setHealth(30);
            check(
                "breed_feed_once",
                e.interact(p) && e.isInLove() && p.getHeldItem().stackSize == 1,
                "full adult breeds");
            e.resetInLove();
            p.setCurrentItemOrArmor(0, new ItemStack(Items.saddle, 2));
            check("saddle", e.interact(p) && e.isSaddled() && p.getHeldItem().stackSize == 1, "owner");
            p.setCurrentItemOrArmor(0, new ItemStack(Items.shears));
            e.captureDrops = true;
            e.capturedDrops.clear();
            check("shear_saddle", e.interact(p) && !e.isSaddled() && e.capturedDrops.size() == 1, "exactly one drop");
            e.capturedDrops.clear();
            e.captureDrops = false;
            e.setSaddled(true);
            p.setCurrentItemOrArmor(0, null);
            check("mount", e.interact(p) && p.ridingEntity == e, "owner adult saddle");
            p.rotationYaw = 90;
            p.moveForward = 1;
            p.moveStrafing = 0;
            e.onGround = true;
            double oldX = e.posX;
            e.moveEntityWithHeading(0, 0);
            check(
                "rider_forward",
                e.posX < oldX && near(e.rotationYaw, 90) && near(e.stepHeight, 1),
                "dx=" + (e.posX - oldX));
            p.mountEntity(null);
            p.moveForward = p.moveStrafing = 0;
            e.motionX = e.motionY = e.motionZ = 0;
            e.setSaddled(false);
            e.interact(p);
            check("command_follow", e.getCommand() == 1, "empty hand");
            e.interact(p);
            check("command_stay", e.getCommand() == 2 && e.isSitting(), "empty hand");
            e.interact(p);
            check("command_wander", e.getCommand() == 0 && !e.isSitting(), "empty hand");
            p.capabilities.isCreativeMode = true;
            e.setHealth(15);
            p.setCurrentItemOrArmor(0, new ItemStack(Items.rotten_flesh, 3));
            check("creative_heal_no_consume", e.interact(p) && p.getHeldItem().stackSize == 3, "creative");
            EntityKomodoDragon ally = new EntityKomodoDragon(world);
            tame(ally);
            check("offline_same_owner_alliance", e.isOnSameTeam(ally), "UUID not online owner lookup");
            e.setSaddled(true);
            e.timeUntilSpit = 42;
            e.jostleCooldown = 123;
            e.setCommand(2);
            e.setGrowingAge(-12000);
            NBTTagCompound tag = new NBTTagCompound();
            e.writeEntityToNBT(tag);
            EntityKomodoDragon reload = new EntityKomodoDragon(world);
            reload.readEntityFromNBT(tag);
            check(
                "nbt",
                reload.isTamed() && reload.isOwner(p)
                    && reload.isSaddled()
                    && reload.getCommand() == 2
                    && reload.timeUntilSpit == 42
                    && reload.jostleCooldown == 123
                    && reload.getGrowingAge() == -12000
                    && near(reload.width, .95)
                    && !reload.isJostling(),
                tag.toString());
        } finally {
            if (p.ridingEntity != null) p.mountEntity(null);
            p.moveForward = p.moveStrafing = 0;
            p.setCurrentItemOrArmor(0, saved);
            p.capabilities.isCreativeMode = creative;
            p.setPosition(px, py, pz);
        }
        e.setGrowingAge(0);
        e.setCommand(0);
        e.setHealth(30);
        e.setPosition(x + .5, 181, z + .5);
        EntityCow cow = add(new EntityCow(world), .5, 1.5);
        RattlesnakeQaCommand.freeze(cow);
        cow.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(100);
        cow.setHealth(100);
        check(
            "accepted_bite_poison",
            e.attackEntityAsMob(cow) && cow.getHealth() == 96 && cow.isPotionActive(Potion.poison),
            "health=" + cow.getHealth());
        check(
            "poison_immunity",
            !e.isPotionApplicable(new net.minecraft.potion.PotionEffect(Potion.poison.id, 100)),
            "immune");
        cow.clearActivePotions();
        cow.hurtResistantTime = 0;
        CancelDamage reject = new CancelDamage(cow);
        MinecraftForge.EVENT_BUS.register(reject);
        try {
            check(
                "cancel_no_poison",
                !e.attackEntityAsMob(cow) && !cow.isPotionActive(Potion.poison) && cow.getHealth() == 96,
                "Forge hurt cancellation");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(reject);
        }
        cow.setPosition(x + .5, 181, z + 2.5);
        world.setBlock(x, 181, z + 1, Blocks.stone);
        world.setBlock(x, 182, z + 1, Blocks.stone);
        cow.hurtResistantTime = 0;
        check("wall_no_poison", !e.attackEntityAsMob(cow) && !cow.isPotionActive(Potion.poison), "fresh LOS");
        world.setBlockToAir(x, 181, z + 1);
        world.setBlockToAir(x, 182, z + 1);
        e.hurtResistantTime = 0;
        check(
            "tamed_damage_reduction",
            e.attackEntityFrom(DamageSource.causeMobDamage(cow), 8) && e.getHealth() == 27,
            "(8+1)/3 health=" + e.getHealth());
        e.timeUntilSpit = 1;
        e.captureDrops = true;
        e.capturedDrops.clear();
        e.onLivingUpdate();
        check(
            "timed_spit",
            e.capturedDrops.size() == 1 && e.capturedDrops.get(0)
                .getEntityItem()
                .getItem() == ModItems.KOMODO_SPIT && e.timeUntilSpit >= 24000 && e.timeUntilSpit < 36000,
            "adult spit reset");
        e.capturedDrops.clear();
        e.setGrowingAge(-24000);
        e.timeUntilSpit = 1;
        e.onLivingUpdate();
        check("baby_no_spit", e.timeUntilSpit == 1 && e.capturedDrops.isEmpty(), "baby paused");
        e.captureDrops = false;
        e.setGrowingAge(0);
        e.func_146082_f(null);
        CancelBabies cancel = new CancelBabies();
        MinecraftForge.EVENT_BUS.register(cancel);
        try {
            check(
                "cancelled_birth_keeps_love",
                e.spawnBabies(e) == 0 && e.isInLove() && e.getGrowingAge() == 0,
                "no parents consumed");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(cancel);
        }
        e.resetInLove();
    }

    private void next(int value) {
        cleanEntities();
        stage = value;
        ticks = 0;
        firstHit = -1;
        hitCount = 0;
        maxYaw = maxMotion = 0;
        sawJostle = sawAngle = false;
        foodProtected = true;
        if (stage == 1 || stage == 2) {
            a = dragon(.5, .5);
            tame(a);
            a.func_146082_f(null);
            if (stage == 1) {
                b = dragon(.5, 2.5);
                tame(b);
                b.func_146082_f(null);
            } else b = null;
            food = add(new EntityItem(world, x + .5, 181.25, z + .5, new ItemStack(Items.beef, 4)), .5, 1.5);
            food.setPosition(x + .5, 181.25, z + 1.5);
        } else if (stage == 3) {
            a = dragon(.5, .5);
            b = dragon(.5, 2.6);
            keep(a, "JostleGoal");
            keep(b, "JostleGoal");
            a.jostleCooldown = b.jostleCooldown = 0;
            a.forceJostleWith(b);
            previousYaw = a.rotationYaw;
        } else if (stage == 4) {
            a = dragon(.5, .5);
            a.setHealth(10);
            List<EntityAITasks.EntityAITaskEntry> entries = new ArrayList<>(a.tasks.taskEntries);
            for (EntityAITasks.EntityAITaskEntry entry : entries) a.tasks.removeTask(entry.action);
            entries = new ArrayList<>(a.targetTasks.taskEntries);
            for (EntityAITasks.EntityAITaskEntry entry : entries) if (!entry.action.getClass()
                .getSimpleName()
                .equals("FoodGoal")) a.targetTasks.removeTask(entry.action);
            food = add(new EntityItem(world, x + 4.5, 181.25, z + .5, new ItemStack(Items.beef)), 4.5, .5);
            food.setPosition(x + 4.5, 181.25, z + .5);
        } else if (stage == 5) {
            a = dragon(.5, .5);
            keep(a, "MeleeGoal");
            victim = add(new EntityCow(world) {

                @Override
                public void knockBack(Entity source, float strength, double x, double z) {}

                @Override
                public boolean canBePushed() {
                    return false;
                }
            }, .5, 2.5);
            RattlesnakeQaCommand.freeze(victim);
            victim.entityCollisionReduction = 1;
            a.entityCollisionReduction = 1;
            victim.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                .setBaseValue(100);
            victim.setHealth(100);
            a.setAttackTarget(victim);
            previousHealth = 100;
        } else finish();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (stage == 0 || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            if (stage == 1 || stage == 2) {
                if (a.isInLove() && (!food.isEntityAlive() || food.getEntityItem().stackSize != 4))
                    foodProtected = false;
                int babies = 0;
                for (Object o : world.getEntitiesWithinAABB(EntityKomodoDragon.class, area()))
                    if (((EntityKomodoDragon) o).isChild()) {
                        babies++;
                        check("wild_baby", !((EntityKomodoDragon) o).isTamed(), "offspring wild");
                    }
                if (babies > 0) {
                    check(
                        "breeding_" + stage,
                        babies >= 2 && babies <= 3
                            && ticks >= (stage == 1 ? 58 : 118)
                            && ticks <= (stage == 1 ? 65 : 125),
                        "tick=" + ticks + " babies=" + babies);
                    check(
                        "breed_ignores_food",
                        foodProtected,
                        "food untouched while in love; newborns may eat after birth");
                    check(
                        "breed_parent_cooldown",
                        a.getGrowingAge() > 5900 && !a.isInLove(),
                        "age=" + a.getGrowingAge());
                    next(stage + 1);
                } else if (ticks > 160) {
                    check("breeding_" + stage, false, "timeout");
                    next(stage + 1);
                }
            } else if (stage == 3) {
                sawJostle |= a.isJostling();
                sawAngle |= Math.abs(a.getJostleAngle()) >= 5;
                maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(a.rotationYaw - previousYaw)));
                previousYaw = a.rotationYaw;
                maxMotion = Math.max(maxMotion, Math.abs(a.motionY));
                if (a.jostleCooldown > 0) {
                    check(
                        "jostle_cycle",
                        sawJostle && sawAngle
                            && a.getJostlingPartner() == null
                            && b.getJostlingPartner() == null
                            && !a.isJostling()
                            && !b.isJostling()
                            && a.jostleCooldown >= 690
                            && b.jostleCooldown >= 690,
                        "ticks=" + ticks + " cooldown=" + a.jostleCooldown + "," + b.jostleCooldown);
                    check(
                        "jostle_bounded",
                        maxYaw <= 90.01 && maxMotion < .8,
                        "yawStep=" + maxYaw + " vertical=" + maxMotion);
                    check(
                        "jostle_restores_size",
                        near(a.width, 1.9) && near(a.height, .9),
                        "size=" + a.width + "," + a.height);
                    a.jostleCooldown = b.jostleCooldown = 0;
                    a.forceJostleWith(b);
                    b.setDead();
                    check(
                        "jostle_partner_death",
                        a.getJostlingPartner() == null && !a.isJostling(),
                        "two-sided cleanup");
                    next(4);
                } else if (ticks >= 1800) {
                    check(
                        "jostle_cycle",
                        false,
                        "timeout timer=" + a.jostleTimer + " distance=" + a.getDistanceToEntity(b));
                    next(4);
                }
            } else if (stage == 4) {
                if (food.isDead) {
                    check("food_heals_once", a.getHealth() == 20, "health=" + a.getHealth() + " tick=" + ticks);
                    next(5);
                } else if (ticks > 400) {
                    check("food_consumed", false, "timeout distance=" + a.getDistanceToEntity(food));
                    next(5);
                }
            } else if (stage == 5) {
                victim.removePotionEffect(Potion.poison.id);
                if (victim.getHealth() != previousHealth) {
                    hitCount++;
                    if (firstHit < 0) firstHit = ticks;
                    check(
                        "melee_spacing_" + hitCount,
                        ticks - firstHit == (hitCount - 1) * 20 && previousHealth - victim.getHealth() == 4,
                        "tick=" + ticks + " health=" + victim.getHealth());
                    previousHealth = victim.getHealth();
                }
                if (ticks >= 65) {
                    check("melee_hits", hitCount >= 3, "hits=" + hitCount);
                    next(6);
                }
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    private void finish() {
        cleanEntities();
        chunks.close();
        stage = 0;
        MobRewind.LOG.info("[KomodoQA] COMPLETE passed={} failed={}", passed, failed);
    }

    private void fail(Throwable t) {
        failed++;
        MobRewind.LOG.error("[KomodoQA] exception", t);
        finish();
    }

    private void check(String name, boolean pass, String detail) {
        if (pass) passed++;
        else failed++;
        MobRewind.LOG.info("[KomodoQA] {} {} {}", pass ? "PASS" : "FAIL", name, detail);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    public static final class CancelDamage {

        private final Entity entity;

        CancelDamage(Entity e) {
            entity = e;
        }

        @SubscribeEvent
        public void hurt(LivingHurtEvent e) {
            if (e.entityLiving == entity) e.setCanceled(true);
        }
    }

    public static final class CancelBabies {

        @SubscribeEvent
        public void spawn(EntityJoinWorldEvent e) {
            if (e.entity instanceof EntityKomodoDragon && ((EntityKomodoDragon) e.entity).isChild())
                e.setCanceled(true);
        }
    }
}

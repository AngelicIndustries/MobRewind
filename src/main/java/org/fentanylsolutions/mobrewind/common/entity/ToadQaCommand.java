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
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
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
import org.fentanylsolutions.mobrewind.api.warpedtoad.WarpedToadRegistry;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Debug-only bounded arenas. Actual server AI/physics; no live-player manipulation. */
public final class ToadQaCommand extends CommandBase {

    private final QaChunkLease chunks = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private int x, z, stage, ticks, passed, failed, hits, lastHit;
    private EntityWarpedToad toad, mate;
    private EntityCow victim;
    private EntityItem food;
    private double previousYaw, maxTurn, maxMotion;
    private boolean foodProtected;

    public String getCommandName() {
        return "mobrewind_toadqa";
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_toadqa <start|status|cleanup>";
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
        String a = args.length == 0 ? "status" : args[0];
        if (a.equals("start")) {
            if (stage != 0) throw new net.minecraft.command.CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX + 2700;
            z = world.getSpawnPoint().posZ + 2700;
            passed = failed = 0;
            try {
                chunks.around(world, x, z);
                clean();
                prepare(false, false);
                immediate();
                next(1);
            } catch (Throwable t) {
                fail(t);
            }
        } else if (a.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[ToadQA] stage=" + stage + " passed=" + passed + " failed=" + failed));
    }

    private AxisAlignedBB area() {
        return AxisAlignedBB.getBoundingBox(x - 25, 175, z - 25, x + 25, 230, z + 25);
    }

    private void clean() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        if (world != null) for (Object o : world.getEntitiesWithinAABB(Entity.class, area()))
            if (!(o instanceof EntityPlayer)) ((Entity) o).setDead();
    }

    private void prepare(boolean pond, boolean lava) {
        // Clear both fluids first: replacing them cell-by-cell creates obsidian inside the next fixture.
        for (int dx = -25; dx <= 25; dx++) for (int dz = -25; dz <= 25; dz++)
            for (int y = 176; y <= 195; y++) world.setBlock(x + dx, y, z + dz, Blocks.air, 0, 2);
        for (int dx = -24; dx <= 24; dx++)
            for (int dz = -24; dz <= 24; dz++) for (int y = 176; y <= 194; y++) world.setBlock(
                x + dx,
                y,
                z + dz,
                pond && Math.abs(dx) < 12 && Math.abs(dz) < 12
                    ? (y == 176 ? Blocks.stone : y <= 183 ? (lava ? Blocks.lava : Blocks.water) : Blocks.air)
                    : (y <= (pond ? 183 : 180) ? Blocks.stone : Blocks.air),
                0,
                2);
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setLocationAndAngles(x + dx, y, z + dz, 0, 0);
        if (e instanceof EntityLiving) ((EntityLiving) e).setCustomNameTag("ToadTraceQA");
        check(
            "spawn",
            world.spawnEntityInWorld(e),
            e.getClass()
                .getSimpleName());
        owned.add(e);
        return e;
    }

    private EntityWarpedToad toad(double dx, double y, double dz) {
        return add(new EntityWarpedToad(world), dx, y, dz);
    }

    private EntityCow cow(double dx, double y, double dz) {
        EntityCow c = add(new EntityCow(world) {

            @Override
            public void knockBack(Entity e, float amount, double dx, double dz) {}

            @Override
            public boolean canBePushed() {
                return false;
            }
        }, dx, y, dz);
        RattlesnakeQaCommand.freeze(c);
        c.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        c.setHealth(200);
        return c;
    }

    private void immediate() {
        EntityWarpedToad t = toad(.5, 181, .5);
        RattlesnakeQaCommand.freeze(t);
        check(
            "attributes",
            t.getMaxHealth() == 30 && near(t.width, .9)
                && near(t.height, 1.4)
                && near(
                    t.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                        .getAttributeValue(),
                    2)
                && near(
                    t.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue(),
                    .2)
                && near(
                    t.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                        .getAttributeValue(),
                    .25),
            "30/2/.2/.25/.9x1.4");
        double px = t.posX, pz = t.posZ;
        t.setGrowingAge(-24000);
        check(
            "baby_center",
            near(t.width, .45) && near(t.height, .7)
                && near(t.posX, px)
                && near(t.posZ, pz)
                && t.getEyeHeight() < t.height,
            "half/correcteyes/center");
        t.setGrowingAge(0);
        check("adult_center", near(t.width, .9) && near(t.posX, px) && near(t.posZ, pz), "growthcenter");
        t.setCustomNameTag("super PEPE");
        check("pepe", t.isBased(), "case insensitive");
        t.setCustomNameTag("ToadTraceQA");
        check("fluids", t.canBreatheUnderwater() && !t.isPushedByWater(), "drowning/flow immunity");
        float hp = t.getHealth();
        t.fall(30);
        check("fall_immunity", t.getHealth() == hp, "30blockfall");
        FakePlayer p = FakePlayerFactory
            .get(world, new GameProfile(UUID.fromString("f8171f62-e347-4f13-b895-607ac90ddc41"), "ToadQA"));
        if (p.playerNetServerHandler == null) p.playerNetServerHandler = new net.minecraft.network.NetHandlerPlayServer(
            MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            p);
        ItemStack saved = p.getHeldItem();
        boolean creative = p.capabilities.isCreativeMode;
        double oldX = p.posX, oldY = p.posY, oldZ = p.posZ;
        try {
            p.setPosition(x + .5, 181, z + .5);
            p.capabilities.isCreativeMode = false;
            p.setCurrentItemOrArmor(0, new ItemStack(ModItems.MOSQUITO_LARVA, 64));
            t.getRNG()
                .setSeed(12);
            int tries = 0;
            while (!t.isTamed() && tries++ < 30) t.interact(p);
            check("tame", t.isOwner(p) && p.getHeldItem().stackSize == 64 - tries, "tries=" + tries);
            t.setHealth(20);
            int before = p.getHeldItem().stackSize;
            t.interact(p);
            check(
                "heal_one_before_love",
                t.getHealth() == 25 && !t.isInLove() && p.getHeldItem().stackSize == before - 1,
                "single item +5 no love");
            t.setHealth(30);
            t.interact(p);
            check("breeding_food", t.isInLove(), "larva");
            t.resetInLove();
            t.setHealth(20);
            p.capabilities.isCreativeMode = true;
            before = p.getHeldItem().stackSize;
            t.interact(p);
            check("creative_healing", t.getHealth() == 25 && p.getHeldItem().stackSize == before, "preserved");
            p.setCurrentItemOrArmor(0, null);
            for (int command = 1; command <= 3; command++) {
                t.interact(p);
                check("command_" + command, t.getCommand() == command % 3 && t.isSitting() == (command == 2), "cycle");
            }
            t.setCommand(2);
            t.setSitting(true);
            NBTTagCompound n = new NBTTagCompound();
            t.writeEntityToNBT(n);
            EntityWarpedToad reload = new EntityWarpedToad(world);
            reload.readEntityFromNBT(n);
            check(
                "nbt_owner_command_sit",
                reload.isOwner(p) && reload.getCommand() == 2
                    && reload.isSitting()
                    && reload.attackProgress == 0
                    && reload.swimTimerForQa() == -100,
                "persistent vs transient");
            n.setInteger("Command", 999);
            reload.readEntityFromNBT(n);
            check("nbt_clamp", reload.getCommand() == 2, "clamp");
            EntityWarpedToad ally = new EntityWarpedToad(world);
            ally.setTamed(true);
            ally.func_152115_b(
                p.getUniqueID()
                    .toString());
            check("offline_alliance", t.allied(ally) && t.allied(p), "UUID");
            t.setSitting(false);
            t.setHealth(30);
            EntityCow c = cow(.5, 181, 4.5);
            check(
                "tamed_damage",
                t.attackEntityFrom(DamageSource.causeMobDamage(c), 8) && near(t.getHealth(), 27),
                "(8+1)/3");
        } finally {
            p.setCurrentItemOrArmor(0, saved);
            p.capabilities.isCreativeMode = creative;
            p.setPosition(oldX, oldY, oldZ);
        }
        t.setTamed(false);
        t.setSitting(false);
        t.setHealth(30);
        for (int height : new int[] { 181, 221 }) {
            EntityWarpedToad a = toad(6.5, height, .5);
            RattlesnakeQaCommand.freeze(a);
            EntityCow c = cow(6.5, height, 4.5);
            check("tongue_start_" + height, a.beginTongue(c), "range4");
            double worst = 0;
            int hit = -1;
            for (int i = 1; i <= 13; i++) {
                a.updatePoseAndTongue();
                worst = Math.min(worst, c.motionY);
                if (c.getHealth() < 200 && hit < 0) hit = i;
            }
            check("tongue_timing_" + height, c.getHealth() == 198 && hit == 12, "hit=" + hit + " hp=" + c.getHealth());
            check("tongue_height_" + height, worst > -1, "minYmotion=" + worst);
            a.setDead();
            c.setDead();
        }
        EntityWarpedToad a = toad(-6.5, 181, .5);
        RattlesnakeQaCommand.freeze(a);
        EntityCow c = cow(-6.5, 181, 4.5);
        CentipedeQaCommand.CancelHurt blocker = new CentipedeQaCommand.CancelHurt(c);
        MinecraftForge.EVENT_BUS.register(blocker);
        try {
            a.beginTongue(c);
            for (int i = 0; i < 13; i++) a.updatePoseAndTongue();
            check(
                "cancelled_damage",
                c.getHealth() == 200 && a.attackProgress == 0,
                "temporary pull allowed, no damage");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(blocker);
        }
        c.motionX = c.motionY = c.motionZ = 0;
        a.beginTongue(c);
        for (int y = 181; y <= 184; y++) world.setBlock(x - 7, y, z + 2, Blocks.stone, 0, 2);
        a.updatePoseAndTongue();
        check("los_abort", a.attackProgress == 0 && !a.isTongueOut() && c.motionY == 0, "new wall aborts");
        for (int y = 181; y <= 184; y++) world.setBlockToAir(x - 7, y, z + 2);
        EntityCrimsonMosquito m = add(new EntityCrimsonMosquito(world), -6.5, 181, 4.5);
        RattlesnakeQaCommand.freeze(m);
        check("mosquito_capture", a.beginTongue(m), "begin");
        for (int i = 0; i < 13; i++) a.updatePoseAndTongue();
        check("mosquito_kill", m.getHealth() == 0 && !m.isShrinking(), "instant accepted hit; released shrink");
        check(
            "prey_tags",
            WarpedToadRegistry.isPrey(new EntityFly(world)) && WarpedToadRegistry.isPrey(m)
                && !WarpedToadRegistry.isPrey(new EntityCaveCentipede(world))
                && !WarpedToadRegistry.isPrey(c),
            "exact insects");
        check(
            "food_tags",
            WarpedToadRegistry.isFood(new ItemStack(ModItems.MAGGOT))
                && !WarpedToadRegistry.isTamingFood(new ItemStack(ModItems.MAGGOT))
                && !WarpedToadRegistry.isFood(new ItemStack(Items.rotten_flesh)),
            "maggot food not tame");
        t.setCommand(0);
        t.setSwimTimerForQa(-201);
        check("enter_timer", t.shouldEnterWater(), "dry>200");
        t.setCommand(1);
        check("follow_no_water_switch", !t.shouldEnterWater(), "follow");
        t.setCommand(0);
        t.setSwimTimerForQa(601);
        check("leave_timer", t.shouldLeaveWater(), "wet>600");
    }

    private void next(int s) {
        clean();
        stage = s;
        ticks = hits = 0;
        lastHit = -1;
        maxTurn = maxMotion = 0;
        if (s <= 4) {
            prepare(true, s == 2 || s == 4);
            toad = toad(.5, 180.5, -6.5);
            RattlesnakeQaCommand.freeze(toad);
            toad.setCommand(1);
            toad.getNavigator()
                .tryMoveToXYZ(x + .5, s >= 3 ? 184 : 180, z + (s >= 3 ? 16.5 : 6.5), 1);
        } else if (s == 5) {
            prepare(false, false);
            toad = toad(.5, 181, .5);
            mate = toad(.5, 181, 3.5);
            toad.setTamed(true);
            mate.setTamed(true);
            toad.func_146082_f(null);
            mate.func_146082_f(null);
            food = add(
                new EntityItem(world, x + .5, 181, z + 1.5, new ItemStack(ModItems.MOSQUITO_LARVA, 32)),
                .5,
                181,
                1.5);
            foodProtected = true;
        } else if (s == 6) {
            toad = toad(.5, 181, .5);
            toad.setHealth(10);
            food = add(new EntityItem(world, x + .5, 181, z + 3.5, new ItemStack(ModItems.MAGGOT)), .5, 181, 3.5);
        } else if (s == 7) {
            toad = toad(.5, 181, .5);
            victim = cow(.5, 181, 4.5);
            toad.setAttackTarget(victim);
        } else if (s == 8) {
            toad = toad(.5, 193, .5);
            toad.setGrowingAge(-24000);
            RattlesnakeQaCommand.freeze(toad);
        } else finish();
        if (toad != null) previousYaw = toad.rotationYaw;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (stage == 0 || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            double turn = Math.abs(MathHelper.wrapAngleTo180_double(toad.rotationYaw - previousYaw));
            maxTurn = Math.max(maxTurn, turn);
            previousYaw = toad.rotationYaw;
            maxMotion = Math.max(maxMotion, Math.sqrt(toad.motionX * toad.motionX + toad.motionZ * toad.motionZ));
            if (stage <= 4) {
                if (ticks % 10 == 0) toad.getNavigator()
                    .tryMoveToXYZ(x + .5, stage >= 3 ? 184 : 180, z + (stage >= 3 ? 16.5 : 6.5), 1);
                if (ticks % 40 == 0) MobRewind.LOG.info(
                    "[ToadQA] swim={} tick={} pos={},{},{} wet={} motion={},{},{} path={}",
                    stage,
                    ticks,
                    toad.posX,
                    toad.posY,
                    toad.posZ,
                    toad.shouldSwim(),
                    toad.motionX,
                    toad.motionY,
                    toad.motionZ,
                    toad.getNavigator()
                        .noPath());
                if (ticks == (stage >= 3 ? 450 : 200)) {
                    check(
                        "navigation_" + stage,
                        stage <= 2 ? toad.posZ > z + 2 : toad.posZ > z + 12 && !toad.shouldSwim(),
                        "pos=" + toad.posX + "," + toad.posY + "," + toad.posZ + " tick=" + ticks);
                    check(
                        "physics_" + stage,
                        toad.getHealth() == 30 && maxTurn <= 90.001 && maxMotion < 1,
                        "HP=" + toad.getHealth() + " maxYaw=" + maxTurn + " maxMotion=" + maxMotion);
                    next(stage + 1);
                }
            } else if (stage == 5) {
                List<EntityWarpedToad> babies = new ArrayList<>();
                for (Object o : world.getEntitiesWithinAABB(EntityWarpedToad.class, area()))
                    if (((EntityWarpedToad) o).isChild()) babies.add((EntityWarpedToad) o);
                if (babies.isEmpty()) foodProtected &= !food.isDead && food.getEntityItem().stackSize == 32;
                if (!babies.isEmpty() || ticks == 150) {
                    check(
                        "full_ai_breed",
                        babies.size() == 1 && !babies.get(0)
                            .isTamed(),
                        "tick=" + ticks + " babies=" + babies.size());
                    check("love_over_dropped_food", foodProtected, "unconsumed before birth");
                    owned.addAll(babies);
                    next(6);
                }
            } else if (stage == 6 && (food.isDead || ticks == 200)) {
                check(
                    "dropped_food",
                    food.isDead && toad.getHealth() == 15 && !toad.isTamed(),
                    "HP=" + toad.getHealth() + " tick=" + ticks);
                next(7);
            } else if (stage == 7) {
                if (victim.getHealth() < 200 - hits * 2) {
                    hits++;
                    check(
                        "full_ai_tongue_" + hits,
                        near(victim.getHealth(), 200 - hits * 2) && (lastHit < 0 || ticks - lastHit >= 20),
                        "tick=" + ticks + " interval=" + (ticks - lastHit));
                    lastHit = ticks;
                }
                if (ticks == 90) {
                    check("tongue_repeats", hits >= 3, "hits=" + hits);
                    next(8);
                }
            } else if (stage == 8 && ticks == 80) {
                check(
                    "baby_fall",
                    toad.onGround && toad.getHealth() == 30 && near(toad.posY, 181),
                    "Y=" + toad.posY + " HP=" + toad.getHealth());
                next(9);
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    private void check(String n, boolean pass, String detail) {
        if (pass) passed++;
        else failed++;
        MobRewind.LOG.info("[ToadQA] {} {} {}", pass ? "PASS" : "FAIL", n, detail);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .001;
    }

    private void fail(Throwable t) {
        failed++;
        MobRewind.LOG.error("[ToadQA] exception", t);
        finish();
    }

    private void finish() {
        stage = 0;
        clean();
        chunks.close();
        MobRewind.LOG.info("[ToadQA] COMPLETE passed={} failed={}", passed, failed);
    }
}

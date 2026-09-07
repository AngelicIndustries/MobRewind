package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLeashKnot;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.spectre.SpectreRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.SpectreGoals;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Native server evidence for phasing flight, long-lead restoration and exclusive heart temptation. */
public final class SpectreQaCommand extends CommandBase {

    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private final List<FakePlayer> players = new ArrayList<>();
    private WorldServer world;
    private int x, z, ticks, passed, failed;
    private boolean active, veto, heartSeen, heartStopped, released;
    private EntityLivingBase vetoVictim;
    private EntitySpectre cruise, lured, wallFlier, tow;
    private FakePlayer player;
    private EntityCow cargo;
    private float lastYaw, maxYaw, maxPitch, maxPitchStep, lastPitch;
    private double minY, maxY, startX, startZ, maxCargoDistance;
    private double minClearance;

    public String getCommandName() {
        return "mobrewind_spectreqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_spectreqa <start|status|cleanup>";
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
            if (active) throw new CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = ((world.getSpawnPoint().posX + 5000) >> 4) * 16 + 8;
            z = ((world.getSpawnPoint().posZ + 5000) >> 4) * 16 + 8;
            ticks = passed = failed = 0;
            heartSeen = heartStopped = released = false;
            active = true;
            try {
                lease.around(world, x, z);
                for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++)
                    world.theChunkProviderServer.loadChunk((x >> 4) + dx, (z >> 4) + dz);
                for (int dx = -31; dx <= 31; dx++) for (int dz = -31; dz <= 31; dz++) for (int y = 179; y <= 210; y++)
                    world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.stone : Blocks.air, 0, 2);
                immediate();
                cleanup();
                setupLive();
                MobRewind.LOG.info("[SpectreQA] LIVE_START");
            } catch (Throwable t) {
                fail(t);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[SpectreQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        if (e instanceof net.minecraft.entity.EntityLiving) ((net.minecraft.entity.EntityLiving) e).func_110163_bv();
        world.spawnEntityInWorld(e);
        owned.add(e);
        return e;
    }

    private EntitySpectre bird(double dx, double y, double dz, boolean frozen) {
        EntitySpectre c = add(new EntitySpectre(world), dx, y, dz);
        c.setCustomNameTag("SpectreTraceQA");
        if (frozen) RattlesnakeQaCommand.freeze(c);
        return c;
    }

    private EntityCow cow(double dx, double y, double dz) {
        EntityCow c = add(new EntityCow(world), dx, y, dz);
        RattlesnakeQaCommand.freeze(c);
        return c;
    }

    private FakePlayer player(String id, String name, double dx, double y, double dz) {
        FakePlayer p = new FakePlayer(world, new GameProfile(UUID.fromString(id), name));
        p.setPosition(x + dx, y, z + dz);
        world.playerEntities.add(p);
        players.add(p);
        return p;
    }

    private void reset(EntityLivingBase c) {
        c.hurtResistantTime = 0;
        c.hurtTime = 0;
        c.setHealth(c.getMaxHealth());
        c.motionX = c.motionY = c.motionZ = 0;
    }

    private void immediate() {
        EntitySpectre c = bird(.5, 188, .5, true);
        check(
            "attributes",
            c.getMaxHealth() == 50 && c.getEntityAttribute(SharedMonsterAttributes.followRange)
                .getBaseValue() == 64
                && c.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue() == 2
                && c.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue() == 1,
            "50/64/2/1");
        check(
            "size_phase",
            Math.abs(c.width - 3.15) < 1E-6 && Math.abs(c.height - .8) < 1E-6 && c.noClip && c.isFlying(),
            "3.15x.8, phase from first tick");
        for (DamageSource s : new DamageSource[] { DamageSource.generic, DamageSource.inFire, DamageSource.onFire,
            DamageSource.lava, DamageSource.fall, DamageSource.inWall, DamageSource.drown, DamageSource.wither,
            DamageSource.causeMobDamage(cow(4, 188, .5)) })
            check("immune_" + s.getDamageType(), !c.attackEntityFrom(s, 6) && c.getHealth() == 50, "ordinary damage");
        check("magic", c.attackEntityFrom(DamageSource.magic, 6) && c.getHealth() == 44, "direct magic6");
        reset(c);
        check("void", c.attackEntityFrom(DamageSource.outOfWorld, 6) && c.getHealth() == 44, "void6");
        reset(c);
        player = player("640d3457-cb20-4762-8a75-e2639b0f2f62", "SpectreQaPlayer", 8.5, 188, .5);
        player.capabilities.isCreativeMode = true;
        check(
            "creative",
            c.attackEntityFrom(DamageSource.causePlayerDamage(player), 6) && c.getHealth() == 44,
            "creative6");
        reset(c);
        player.capabilities.isCreativeMode = false;
        check(
            "indirect_magic_rejected",
            !c.attackEntityFrom(DamageSource.causeIndirectMagicDamage(player, player), 6) && c.getHealth() == 50,
            "source distinct indirect damage type");
        veto = true;
        vetoVictim = c;
        check(
            "protected_magic",
            !c.attackEntityFrom(DamageSource.magic, 6) || c.getHealth() == 50,
            "veto cannot damage");
        check("protected_health", c.getHealth() == 50, "50HP");
        check("protected_impulse", c.motionX == 0 && c.motionY == 0 && c.motionZ == 0, "rejected damage cannot shove");
        veto = false;
        reset(c);
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, new ItemStack(Items.wheat, 2));
        check(
            "no_useless_wheat",
            !c.interact(player) && !c.isInLove() && player.getHeldItem().stackSize == 2,
            "no null-offspring breeding");
        Set<Integer> dirs = new HashSet<>();
        for (int i = 0; i < 300; i++) {
            c.randomizeDirection();
            dirs.add(c.getCardinalInt());
        }
        check("four_cardinals", dirs.size() == 4 && dirs.contains(5), "includes east");
        c.setCardinalInt(-999);
        check("bad_direction_clamped", c.getCardinalInt() == 2, "horizontal only");
        c.setCardinalInt(5);
        NBTTagCompound n = new NBTTagCompound();
        c.writeEntityToNBT(n);
        EntitySpectre copy = bird(4, 188, .5, true);
        copy.readEntityFromNBT(n);
        check(
            "direction_reload",
            copy.getCardinalInt() == 5 && !copy.isLured()
                && !copy.getMoveHelper()
                    .isUpdating(),
            "persistent cardinal, transient intent clear");
        copy.setDead();
        c.setPosition(x + .5, 188, z + .5);
        reset(c);
        c.getMoveHelper()
            .setMoveTo(x + 10.5, 188, z + .5, 1);
        c.getMoveHelper()
            .onUpdateMoveHelper();
        check("acceleration", Math.abs(c.motionX - .05) < 1E-9 && c.motionY == 0, ".05");
        c.motionX = .4;
        c.motionY = .2;
        c.motionZ = -.1;
        c.getMoveHelper()
            .setMoveTo(c.posX + .1, c.posY, c.posZ, 1);
        c.getMoveHelper()
            .onUpdateMoveHelper();
        check(
            "arrival_damping",
            Math.abs(c.motionX - .2) < 1E-9 && Math.abs(c.motionY - .1) < 1E-9
                && !c.getMoveHelper()
                    .isUpdating(),
            ".5 within.3");
        c.motionX = .2;
        c.motionY = .1;
        c.motionZ = .3;
        c.moveEntityWithHeading(0, 0);
        check("flight_drag", Math.abs(c.motionX - .182) < 1E-6 && Math.abs(c.motionY - .098) < 1E-6, ".91XZ/.98Y");
        c.setPosition(x + .5, 188, z + .5);
        c.motionX = 0;
        c.motionY = 20;
        c.motionZ = 0;
        c.onLivingUpdate();
        check("pitch_bounded", Math.abs(c.birdPitch) <= 3.001 && Math.abs(c.birdPitch) <= 35, "first step3, total35");
        reset(c);
        c.setPosition(x + .5, 188, z + .5);
        EntityCow holder = cow(-19.5, 188, .5);
        holder.motionX = 0;
        holder.motionY = -1;
        holder.motionZ = 0;
        holder.fallDistance = 30;
        c.setLeashedToEntity(holder, false);
        c.onLivingUpdate();
        check(
            "holder_pull",
            Math.abs(holder.motionX - .4) < 1E-6 && Math.abs(holder.motionY + .7) < 1E-6
                && holder.fallDistance == 0
                && holder.velocityChanged,
            "20blocks pull, slow fall, network dirty");
        c.setPosition(x + .5, 188, z + .5);
        holder.setPosition(x - 39.5, 188, z + .5);
        c.motionX = c.motionY = c.motionZ = 0;
        c.updateLeashedState();
        check("long_lead", c.getLeashed() && Math.abs(c.motionX + .4) < 1E-6, "40blocks self pull, no10snap");
        n = new NBTTagCompound();
        c.writeEntityToNBT(n);
        copy = bird(.5, 188, .5, true);
        copy.readEntityFromNBT(n);
        copy.updateLeashedState();
        check(
            "long_lead_reload",
            copy.getLeashedToEntity() == holder && copy.getLeashed(),
            "actual holder40blocks outside legacy restore radius10");
        copy.clearLeashed(false, false);
        copy.setDead();
        holder.setSneaking(true);
        c.onLivingUpdate();
        check("sneak_detach", !c.getLeashed(), "holder sneaks");
        holder.setSneaking(false);
        c.setLeashedToEntity(holder, false);
        holder.setDead();
        c.updateLeashedState();
        check("dead_holder", !c.getLeashed(), "dead holder cleanup");
        EntityLeashKnot knot = EntityLeashKnot.func_110129_a(world, x + 12, 188, z);
        owned.add(knot);
        c.setPosition(x + .5, 188, z + .5);
        c.setLeashedToEntity(knot, false);
        c.updateLeashedState();
        check("knot_normal_break", !c.getLeashed(), "normal tether breaks over10");
        knot.setDead();
        reset(c);
        c.setPosition(x + .5, 188, z + .5);
        player.setPosition(x + 8.5, 188, z + .5);
        player.inventory.setInventorySlotContents(0, new ItemStack(ModItems.SOUL_HEART));
        FakePlayer near = player("ab708b94-1b06-481e-9868-707b12b3af94", "SpectreQaNear", 3.5, 188, .5);
        SpectreGoals.Heart heart = new SpectreGoals.Heart(c);
        check("nearest_valid_heart", heart.shouldExecute(), "empty handed nearer player does not mask heart");
        heart.startExecuting();
        heart.updateTask();
        check(
            "lure_owns_move",
            heart.getMutexBits() == 3 && c.isLured()
                && c.getMoveHelper()
                    .isUpdating(),
            "exclusive MOVE+LOOK");
        player.setPosition(x + 1.5, 188, z + .5);
        heart.updateTask();
        heart.updateTask();
        check(
            "near_heart_stops",
            !c.getMoveHelper()
                .isUpdating(),
            "within2.5 stops direct controller");
        player.inventory.setInventorySlotContents(0, null);
        check("hand_change_revalidates", !heart.continueExecuting(), "fresh item");
        heart.resetTask();
        check(
            "lure_clears",
            !c.isLured() && !c.getMoveHelper()
                .isUpdating(),
            "all intent cleared");
        player.inventory.setInventorySlotContents(0, new ItemStack(ModItems.SOUL_HEART));
        c.setLeashedToEntity(player, false);
        check("holder_not_lure", !new SpectreGoals.Heart(c).shouldExecute(), "holder excluded");
        c.clearLeashed(false, false);
        world.playerEntities.remove(near);
        players.remove(near);
        check(
            "central_end_excluded",
            !SpectreRegistry.isHabitat(BiomeGenBase.sky) && !SpectreRegistry.isHabitat(BiomeGenBase.plains),
            "no absent outer biome replacement");
        world.setBlock(x, 200, z, Blocks.leaves, 0, 2);
        world.setBlock(x, 195, z, Blocks.stone, 0, 2);
        check("surface_excludes_leaves", c.surfaceHeight(x, z) == 196, "solid top plus1");
        world.setBlockToAir(x, 200, z);
        world.setBlockToAir(x, 195, z);
    }

    private void setupLive() {
        minY = 300;
        minClearance = 300;
        maxY = maxCargoDistance = 0;
        maxYaw = maxPitch = maxPitchStep = 0;
        cruise = bird(.5, 194, -20, true);
        cruise.tasks.addTask(2, new SpectreGoals.Fly(cruise));
        cruise.getRNG()
            .setSeed(42);
        startX = cruise.posX;
        startZ = cruise.posZ;
        lastYaw = cruise.rotationYaw;
        lastPitch = cruise.birdPitch;
        player = player("640d3457-cb20-4762-8a75-e2639b0f2f62", "SpectreQaPlayer", 18, 190, 15);
        player.inventory.setInventorySlotContents(0, new ItemStack(ModItems.SOUL_HEART));
        lured = bird(2, 190, 15, false);
        wallFlier = bird(-20, 190, -4, true);
        wallFlier.getMoveHelper()
            .setMoveTo(x - 6, 190, z - 4, 1);
        for (int by = 187; by <= 193; by++)
            for (int dz = -7; dz <= -1; dz++) world.setBlock(x - 14, by, z + dz, Blocks.stone, 0, 2);
        tow = bird(-15, 194, 20, true);
        cargo = cow(-30, 190, 20);
        tow.setLeashedToEntity(cargo, false);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && veto && e.entityLiving == vetoVictim) e.setCanceled(true);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!active || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            heartSeen |= lured.isLured();
            if (ticks < 160) heartStopped |= lured.isLured() && lured.getDistanceSqToEntity(player) < 6.25
                && !lured.getMoveHelper()
                    .isUpdating();
            if (ticks == 160) {
                player.inventory.setInventorySlotContents(0, null);
                check("live_lure_arrival", heartSeen && heartStopped, "actual goal reached heart");
            }
            if (ticks > 162) released |= !lured.isLured();
            minY = Math.min(minY, cruise.posY);
            minClearance = Math.min(
                minClearance,
                cruise.posY
                    - cruise.surfaceHeight(MathHelper.floor_double(cruise.posX), MathHelper.floor_double(cruise.posZ)));
            maxY = Math.max(maxY, cruise.posY);
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(cruise.rotationYaw - lastYaw)));
            lastYaw = cruise.rotationYaw;
            maxPitch = Math.max(maxPitch, Math.abs(cruise.birdPitch));
            maxPitchStep = Math.max(maxPitchStep, Math.abs(cruise.birdPitch - lastPitch));
            lastPitch = cruise.birdPitch;
            maxCargoDistance = Math.max(maxCargoDistance, cargo.posX - (x - 30));
            int moving = 0;
            for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry entry : ((AccessorEntityAITasks) (Object) lured.tasks)
                .mobrewind$getExecutingTaskEntries()) if ((entry.action.getMutexBits() & 1) != 0) moving++;
            if (moving > 1) check("exclusive_move", false, "multiple MOVE goals");
            if (ticks % 50 == 0) MobRewind.LOG.info(
                "[SpectreQA] LIVE tick={} cruise={},{},{} yaw={} pitch={} lure={} distance={} cargo={},{},{}",
                ticks,
                cruise.posX,
                cruise.posY,
                cruise.posZ,
                maxYaw,
                maxPitch,
                lured.isLured(),
                Math.sqrt(lured.getDistanceSqToEntity(player)),
                cargo.posX,
                cargo.posY,
                cargo.posZ);
            if (ticks == 320) {
                check(
                    "live_flight",
                    cruise.getDistanceSq(startX, 194, startZ) > 25 && Double.isFinite(minY) && minClearance > 5,
                    "height=" + minY + ".." + maxY + " clearance=" + minClearance);
                check("bounded_yaw", maxYaw <= 10.01, "max=" + maxYaw);
                check(
                    "bounded_pitch",
                    maxPitch <= 35.01 && maxPitchStep <= 3.01,
                    "max=" + maxPitch + " step=" + maxPitchStep);
                check("live_release", released, "heart removed");
                check(
                    "phase_wall",
                    wallFlier.posX > x - 10 && wallFlier.getHealth() == 50,
                    "crossed solid wall x=" + wallFlier.posX);
                check(
                    "live_towing",
                    maxCargoDistance > 5 && tow.getLeashed() && cargo.isEntityAlive(),
                    "holder advanced=" + maxCargoDistance + " distance=" + tow.getDistanceToEntity(cargo));
                check("no_flight_damage", cruise.getHealth() == 50 && lured.getHealth() == 50, "passive flight");
                finish();
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[SpectreQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void cleanup() {
        for (Entity e : owned) if (!e.isDead) e.setDead();
        owned.clear();
        for (FakePlayer p : players) world.playerEntities.remove(p);
        players.clear();
        if (world != null) for (Object o : world.getEntitiesWithinAABB(
            EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 32, 179, z - 32, x + 32, 240, z + 32)))
            ((EntityItem) o).setDead();
    }

    private void fail(Throwable t) {
        failed++;
        MobRewind.LOG.error("[SpectreQA] EXCEPTION", t);
        finish();
    }

    private void finish() {
        active = false;
        veto = false;
        cleanup();
        lease.close();
        MobRewind.LOG.info("[SpectreQA] SUMMARY passed={} failed={}", passed, failed);
    }
}

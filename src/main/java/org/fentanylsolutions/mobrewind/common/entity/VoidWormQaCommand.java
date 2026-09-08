package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.voidworm.VoidWormActionEvent;
import org.fentanylsolutions.mobrewind.common.item.ItemDimensionalCarver;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Controlled lifecycle, portal, held-use and loot regression followed by a thousand natural combat ticks. */
public final class VoidWormQaCommand extends CommandBase {

    private WorldServer w;
    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private final List<ChunkCoordinates> residue = new ArrayList<>();
    private final Set<String> modes = new HashSet<>();
    private boolean active, denySplit, denySplitJoin, denyPairJoin, denyTravelJoin;
    private int pairJoins;
    private Entity travelVeto, travelMutation;
    private WorldServer otherWorld;
    private boolean denySummon, denySummonJoin, denyCarve;
    private boolean denyLootJoin, denyDrops;
    private int dropEvents;
    private EntityLivingBase hurtVeto, deathVeto;
    private int x, z, ticks, passed, failed, shots;
    private EntityVoidWorm live;
    private float lastYaw, maxYaw, maxPitch, maxBank, lastBank, maxBankStep;

    public String getCommandName() {
        return "mobrewind_voidwormqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_voidwormqa <start|status|cleanup>";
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
        if ("cleanup".equals(action)) finish();
        else if ("start".equals(action)) {
            if (active) throw new CommandException("VoidWormQA already active");
            w = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = w.getSpawnPoint().posX - 17000;
            z = w.getSpawnPoint().posZ - 17000;
            active = true;
            ticks = passed = failed = shots = 0;
            maxYaw = maxPitch = maxBank = lastBank = maxBankStep = 0;
            denySplit = false;
            modes.clear();
            try {
                lease.around(w, x, z);
                for (int dx = -28; dx <= 28; dx++)
                    for (int dz = -28; dz <= 28; dz++) w.setBlock(x + dx, 179, z + dz, Blocks.stone, 0, 2);
                controlled();
                clearOwned();
                portals();
                clearOwned();
                equipment();
                clearOwned();
                deaths();
                clearOwned();
                live = worm(-12, 210, 0, 10);
                live.setNoAI(false);
                live.setCustomNameTag("VoidWormTraceQA");
                lastYaw = live.rotationYaw;
                EntityCow target = add(new EntityCow(w), 10, 180, 10);
                target.func_110163_bv();
                NBTTagCompound n = new NBTTagCompound();
                target.writeToNBT(n);
                n.setBoolean("Invulnerable", true);
                target.readFromNBT(n);
                live.setAttackTarget(target);
                shots = 0;
            } catch (Throwable error) {
                error(error);
            }
        }
        sender.addChatMessage(
            new ChatComponentText(
                "VoidWormQA active=" + active + " passed=" + passed + " failed=" + failed + " ticks=" + ticks));
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        owned.add(e);
        if (!w.spawnEntityInWorld(e)) throw new IllegalStateException("fixture join denied");
        return e;
    }

    private EntityVoidWorm worm(double dx, double y, double dz, int count) {
        EntityVoidWorm h = new EntityVoidWorm(w);
        h.setNoAI(true);
        h.setSegmentCount(count);
        return add(h, dx, y, dz);
    }

    private void step(EntityVoidWorm h, int count) {
        for (int i = 0; i < count; i++) {
            h.ticksExisted++;
            h.onLivingUpdate();
        }
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    private void controlled() {
        EntityVoidWorm a = worm(0, 210, 15, 10);
        step(a, 4);
        check(
            "head_stats",
            a.getMaxHealth() == 160 && a.getTotalArmorValue() == 4
                && a.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getAttributeValue() == 256);
        check("head_box", near(a.width, 3.4F) && a.height == 3);
        boolean all = true;
        for (int i = 0; i < 10; i++) all &= a.getSegment(i) != null && a.getSegment(i)
            .getWorm() == a;
        check("ten_linked_projections", all);
        EntityVoidWormPart p = a.getSegment(0);
        check("part_stats", p.getMaxHealth() == 30 && near(p.width, 1.8F) && near(p.height, 2.025F));
        check(
            "part_damage_independent",
            p.attackEntityFrom(DamageSource.generic, 7) && p.getHealth() == 23 && a.getHealth() == 160);
        hurtVeto = p;
        p.hurtResistantTime = 0;
        p.attackEntityFrom(DamageSource.generic, 100);
        hurtVeto = null;
        check("canceled_part_hit", p.getHealth() == 23 && a.getSegmentCount() == 10);
        deathVeto = p;
        p.hurtResistantTime = 0;
        p.attackEntityFrom(DamageSource.generic, 100);
        deathVeto = null;
        step(a, 2);
        check("canceled_part_death", p.getHealth() > 0 && a.getSegmentCount() == 10);
        p.setHealth(9);
        p.setDead();
        step(a, 2);
        check(
            "missing_projection_retains_injury",
            a.getSegment(0) != p && a.getSegment(0)
                .getHealth() == 9 && a.getSegmentCount() == 10);
        p.hurtResistantTime = 0;
        check(
            "stale_projection_cannot_hurt",
            !p.attackEntityFrom(DamageSource.generic, 100) && a.getSegment(0)
                .getHealth() == 9);
        check(
            "parts_not_independent_saves",
            !a.getSegment(0)
                .writeToNBTOptional(new NBTTagCompound())
                && !a.getSegment(0)
                    .writeMountToNBT(new NBTTagCompound()));
        NBTTagCompound n = new NBTTagCompound();
        a.writeToNBT(n);
        EntityVoidWorm copy = new EntityVoidWorm(w);
        copy.readFromNBT(n);
        NBTTagCompound n2 = new NBTTagCompound();
        copy.writeToNBT(n2);
        check(
            "save_count_and_injury",
            copy.getSegmentCount() == 10 && n2.getCompoundTag("WormChain")
                .getTagList("Nodes", 10)
                .getCompoundTagAt(0)
                .getFloat("Health") == 9);
        check(
            "fall_void_fire_immunity",
            !a.attackEntityFrom(DamageSource.fall, 50) && !a.attackEntityFrom(DamageSource.outOfWorld, 50)
                && !a.attackEntityFrom(DamageSource.lava, 50));
        a.openMouth(15);
        step(a, 5);
        check("jaw_rise", a.jawProgress == 5 && a.isMouthOpen());
        step(a, 16);
        check("jaw_close", a.jawProgress == 0 && !a.isMouthOpen());
        EntityVoidWormPart cut = a.getSegment(2), tail = a.getSegment(3);
        cut.hurtResistantTime = 0;
        denySplit = true;
        cut.attackEntityFrom(DamageSource.generic, 100);
        step(a, 2);
        check(
            "denied_split_retains_paid_cut",
            a.getSegmentCount() == 10 && cut.getHealth() == 0 && tail.getWorm() == a);
        n = new NBTTagCompound();
        a.writeToNBT(n);
        check(
            "pending_cut_saved",
            n.getCompoundTag("WormChain")
                .getTagList("Nodes", 10)
                .getCompoundTagAt(2)
                .getBoolean("Severed"));
        denySplit = false;
        step(a, 22);
        EntityVoidWorm child = tail.getWorm();
        check(
            "asymmetric_split_count",
            a.getSegmentCount() == 2 && child != null && child != a && child.getSegmentCount() == 7);
        check(
            "split_stats",
            child != null && child.getMaxHealth() == 80
                && child.getHealth() == 80
                && child.isSplitter()
                && near(child.getWormSpeed(), .8F));
        check(
            "survivor_projection_transferred",
            child != null && child.getSegment(0) == tail && tail.getBodyIndex() == 0 && near(tail.getWormScale(), 1));
        check(
            "split_family",
            child != null && a.isRelated(child)
                && a.getUniqueID()
                    .equals(child.getSplitFromUUID()));
        if (child != null) {
            n = new NBTTagCompound();
            child.writeToNBT(n);
            copy = new EntityVoidWorm(w);
            copy.readFromNBT(n);
            check(
                "split_reload_lineage",
                a.isRelated(copy) && copy.getSegmentCount() == 7
                    && a.getUniqueID()
                        .equals(copy.getSplitFromUUID()));
        }
        EntityVoidWorm empty = worm(15, 215, 15, 0);
        n = new NBTTagCompound();
        empty.writeToNBT(n);
        copy = new EntityVoidWorm(w);
        copy.readFromNBT(n);
        step(empty, 3);
        check("empty_chain_stays_empty", copy.getSegmentCount() == 0 && empty.getSegmentCount() == 0);
        EntityVoidWorm shooter = worm(-15, 230, 10, 0);
        EntityCow victim = add(new EntityCow(w), 10, 230, 10);
        shooter.setAttackTarget(victim);
        EntityVoidWormShot shot = add(new EntityVoidWormShot(w, shooter), -10, 230, 10);
        shot.shoot(0, 0, 1, .5F, 0);
        for (int i = 0; i < 40; i++) shot.onUpdate();
        check("crystal_first40", shot.getStopHomingProgress() == 0 && shot.getShotAge() == 40 && !shot.isDead);
        shot.onUpdate();
        check(
            "crystal_homing41",
            shot.getStopHomingProgress() == 1 && near(
                Math.sqrt(shot.motionX * shot.motionX + shot.motionY * shot.motionY + shot.motionZ * shot.motionZ),
                1.17F * .99F));
        n = new NBTTagCompound();
        shot.writeToNBT(n);
        EntityVoidWormShot savedShot = new EntityVoidWormShot(w);
        savedShot.readFromNBT(n);
        check("crystal_saved_age_and_phase", savedShot.getShotAge() == 41 && savedShot.getStopHomingProgress() == 1);
        EntityVoidWorm joinHead = worm(10, 240, -20, 5);
        step(joinHead, 2);
        EntityVoidWormPart joinCut = joinHead.getSegment(1);
        denySplitJoin = true;
        joinCut.attackEntityFrom(DamageSource.generic, 100);
        step(joinHead, 2);
        check(
            "split_actual_join_veto_keeps_original_chain",
            joinHead.getSegmentCount() == 5 && joinCut.getHealth() == 0);
        denySplitJoin = false;
        step(joinHead, 22);
        check("split_retries_after_join_veto", joinHead.getSegmentCount() == 1);
        EntityVoidWorm direct = worm(15, 240, -15, 3);
        step(direct, 2);
        EntityVoidWormPart directPart = direct.getSegment(1);
        directPart.setHealth(0);
        directPart.onUpdate();
        step(direct, 2);
        check("direct_zero_health_requests_real_cut", direct.getSegmentCount() == 1);
        EntityVoidWorm moving = worm(-10, 240, 20, 0);
        moving.setNoAI(false);
        for (int i = 0; i < 80; i++) {
            moving.setPosition(x - 10 + (i % 40) * .25, 240, z + 20);
            moving.prevPosX = moving.posX;
            moving.prevPosY = moving.posY;
            moving.prevPosZ = moving.posZ;
            moving.ticksExisted++;
            moving.updateAITasks();
        }
        n = new NBTTagCompound();
        moving.writeToNBT(n);
        check(
            "pre_move_previous_position_is_not_false_stuck",
            n.getCompoundTag("Flight")
                .getInteger("StillTicks") == 0
                && n.getCompoundTag("Flight")
                    .getInteger("PortalCooldown") == 0);
    }

    private EntityVoidPortal pair(Entity actor, WorldServer end, int life) {
        return EntityVoidPortal.createPair(
            actor,
            w,
            Vec3.createVectorHelper(x - 20, 230, z - 20),
            2,
            end,
            Vec3.createVectorHelper(x + 20, 230, z - 20),
            3,
            life,
            false,
            () -> !actor.isDead);
    }

    private void portals() {
        EntityVoidWorm actor = worm(0, 210, 15, 0);
        denyPairJoin = true;
        pairJoins = 0;
        EntityVoidPortal denied = pair(actor, w, 1200);
        denyPairJoin = false;
        boolean leaked = false;
        for (Entity e : owned) if (e instanceof EntityVoidPortal && !e.isDead) leaked = true;
        check("pair_second_join_veto_rolls_back_both", denied == null && !leaked);
        EntityVoidPortal portal = pair(actor, w, 1200);
        if (portal == null) throw new IllegalStateException("portal fixture failed");
        EntityVoidPortal sister = portal.getLoadedSister();
        check(
            "pair_preserves_requested_lifetime",
            sister != null && portal.getLifespan() == 1200 && sister.getLifespan() == 1200);
        check(
            "pair_reciprocal_identity",
            sister != null && portal.getUniqueID()
                .equals(sister.getSisterId()));
        boolean shape = true;
        for (int face = 0; face < 6; face++) {
            portal.setAttachmentFacing(face);
            double dx = portal.boundingBox.maxX - portal.boundingBox.minX,
                dy = portal.boundingBox.maxY - portal.boundingBox.minY,
                dz = portal.boundingBox.maxZ - portal.boundingBox.minZ;
            shape &= near(face >= 4 ? dx : face <= 1 ? dy : dz, .3);
            shape &= portal.triggerBounds().minX < portal.triggerBounds().maxX
                && portal.triggerBounds().minY < portal.triggerBounds().maxY
                && portal.triggerBounds().minZ < portal.triggerBounds().maxZ;
        }
        check("six_faces_noninverted_trigger_slabs", shape);
        portal.setAttachmentFacing(2);
        EntityCow cow = add(new EntityCow(w), -20, 230, -20);
        check("opening_gate", !portal.travel(cow));
        cow.setPosition(x, 230, z);
        for (int i = 0; i < 21; i++) portal.onUpdate();
        cow.setPosition(x - 20, 230, z - 20);
        travelVeto = cow;
        check("travel_veto_unchanged", !portal.travel(cow) && near(cow.posX, x - 20) && cow.timeUntilPortal == 0);
        travelVeto = null;
        travelMutation = cow;
        check("travel_callback_move_invalidates_snapshot", !portal.travel(cow) && near(cow.posX, x - 19));
        travelMutation = null;
        cow.setPosition(x - 20, 230, z - 20);
        check(
            "same_world_travel_and_cooldown",
            portal.travel(cow) && near(cow.posX, x + 20.5) && near(cow.posZ, z - 17.5) && cow.timeUntilPortal >= 100);
        check("arrival_cannot_bounce", !sister.travel(cow));
        NBTTagCompound n = new NBTTagCompound();
        portal.writeToNBT(n);
        EntityVoidPortal restored = new EntityVoidPortal(w);
        restored.readFromNBT(n);
        check(
            "portal_reload_preserves_age_pair_and_life",
            restored.getPortalAge() == 21 && restored.getLifespan() == 1179
                && restored.getSisterId()
                    .equals(sister.getUniqueID())
                && restored.isPublished());
        cow.timeUntilPortal = 0;
        cow.setPosition(x - 20, 230, z - 20);
        portal.setLifespan(20);
        check("closing_gate", !portal.travel(cow));
        for (int i = 0; i < 20; i++) portal.onUpdate();
        check("portal_expiry", portal.isDead);
        sister.setDead();
        cow.setDead();

        EntityVoidWorm traveler = worm(-20, 230, -20, 6);
        step(traveler, 2);
        portal = pair(actor, w, 10000);
        traveler.setPosition(x, 230, z);
        for (int i = 0; i < 21; i++) portal.onUpdate();
        traveler.setPosition(x - 20, 230, z - 20);
        check("worm_enters_hidden_transit", portal.travel(traveler) && traveler.getPortalTicks() == 10);
        step(traveler, 5);
        check(
            "first_segment_exits_before_head",
            near(traveler.posX, x - 20) && near(traveler.getSegment(0).posX, x + 20.5)
                && traveler.getSegment(0)
                    .getPortalTicks() == 5);
        n = new NBTTagCompound();
        traveler.writeToNBT(n);
        traveler.setDead();
        w.removeEntity(traveler);
        EntityVoidWorm loaded = new EntityVoidWorm(w);
        loaded.readFromNBT(n);
        w.spawnEntityInWorld(loaded);
        step(loaded, 3);
        check(
            "mid_transit_reload_head_exits_without_replay",
            near(loaded.posX, x + 20.5) && loaded.getPortalTicks() == 2);
        step(loaded, 40);
        boolean arrived = true;
        for (int i = 0; i < 6; i++) arrived &= loaded.getSegment(i) != null && loaded.getSegment(i)
            .getPortalTicks() == 0 && Math.abs(loaded.getSegment(i).posX - loaded.posX) < 20;
        check("all_segments_complete_saved_cascade", arrived);
        clearOwned();

        otherWorld = MinecraftServer.getServer()
            .worldServerForDimension(1);
        lease.around(otherWorld, x, z);
        actor = worm(0, 210, 15, 0);
        portal = pair(actor, otherWorld, 1200);
        if (portal == null) throw new IllegalStateException("crossdimension portal fixture failed");
        for (int i = 0; i < 21; i++) portal.onUpdate();
        cow = add(new EntityCow(w), -20, 230, -20);
        cow.setHealth(7);
        cow.setCustomNameTag("VoidWormQaTraveler");
        java.util.UUID id = cow.getUniqueID();
        denyTravelJoin = true;
        check(
            "crossdim_join_veto_keeps_original_alive",
            !portal.travel(cow) && !cow.isDead && cow.worldObj == w && cow.getHealth() == 7);
        denyTravelJoin = false;
        check("crossdim_accepted_transfer", portal.travel(cow) && cow.isDead);
        EntityCow transferred = null;
        for (Object o : otherWorld.loadedEntityList)
            if (o instanceof EntityCow && !((Entity) o).isDead && id.equals(((Entity) o).getUniqueID()))
                transferred = (EntityCow) o;
        check(
            "crossdim_preserves_identity_health_and_name",
            transferred != null && transferred.getHealth() == 7
                && "VoidWormQaTraveler".equals(transferred.getCustomNameTag())
                && transferred.timeUntilPortal >= 100);
        if (transferred != null) owned.add(transferred);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (!active || e.world != w && e.world != otherWorld) return;
        if (e.entity instanceof EntityVoidWorm && ((EntityVoidWorm) e.entity).isSplitter()
            && (denySplit || denySplitJoin)) e.setCanceled(true);
        if (e.entity instanceof EntityVoidPortal) {
            pairJoins++;
            if (denyPairJoin && pairJoins == 2) e.setCanceled(true);
            owned.add(e.entity);
        }
        if (denyTravelJoin && e.world == otherWorld && e.entity instanceof EntityCow) e.setCanceled(true);
        if (denySummonJoin && e.entity instanceof EntityVoidWorm) e.setCanceled(true);
        if (e.entity instanceof EntityVoidWormLoot || e.entity instanceof net.minecraft.entity.item.EntityXPOrb) {
            owned.add(e.entity);
            if (denyLootJoin) e.setCanceled(true);
        }
        if (e.entity instanceof EntityVoidWormShot) shots++;
        if (e.entity instanceof IVoidWormEntity || e.entity instanceof EntityVoidWormShot) owned.add(e.entity);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && e.entityLiving == hurtVeto) e.setCanceled(true);
    }

    @SubscribeEvent
    public void death(LivingDeathEvent e) {
        if (active && e.entityLiving == deathVeto) e.setCanceled(true);
    }

    @SubscribeEvent
    public void drops(LivingDropsEvent e) {
        if (active && e.entityLiving instanceof EntityVoidWorm) {
            dropEvents++;
            if (denyDrops) e.setCanceled(true);
        }
    }

    private void deaths() {
        dropEvents = 0;
        FakePlayer killer = carverPlayer(new ItemStack(net.minecraft.init.Items.stick));
        EntityVoidWorm head = worm(0, 215, 0, 4);
        step(head, 2);
        deathVeto = head;
        head.attackEntityFrom(DamageSource.causePlayerDamage(killer), 1000);
        deathVeto = null;
        check("head_death_veto_restores_living_health", head.getHealth() > 0 && !head.isDead && dropEvents == 0);
        head.setHealth(160);
        head.hurtResistantTime = 0;
        head.attackEntityFrom(DamageSource.causePlayerDamage(killer), 1000);
        check("main_death_defers_loot_hook", head.getHealth() == 0 && !head.isDead && dropEvents == 0);
        for (int i = 0; i < 40; i++) head.onDeathUpdate();
        NBTTagCompound n = new NBTTagCompound();
        head.writeToNBT(n);
        head.setDead();
        EntityVoidWorm saved = new EntityVoidWorm(w);
        saved.readFromNBT(n);
        w.spawnEntityInWorld(saved);
        for (int i = 0; i < 39; i++) saved.onDeathUpdate();
        check(
            "main_death_reload_preserves_remaining80_timer",
            !saved.isDead && saved.deathTime == 79 && dropEvents == 0);
        saved.onDeathUpdate();
        VoidWormLoot data = VoidWormLoot.get(w);
        check(
            "main_death80_queues_exact_materials_and_xp",
            saved.isDead && dropEvents == 1 && data.pendingCount() == 3);
        saved.onDeathUpdate();
        check("death_callback_does_not_reissue_loot", dropEvents == 1 && data.pendingCount() == 3);
        denyLootJoin = true;
        data.deliver(w);
        denyLootJoin = false;
        check("rejected_loot_and_xp_joins_remain_pending", data.pendingCount() == 3);
        n = new NBTTagCompound();
        data.writeToNBT(n);
        VoidWormLoot reloaded = new VoidWormLoot("qa_only");
        reloaded.readFromNBT(n);
        check("paid_loot_queue_persists", reloaded.pendingCount() == 3);
        data.deliver(w);
        int eyes = 0, mandibles = 0, xp = 0;
        EntityVoidWormLoot floating = null;
        for (Object o : w.loadedEntityList) if (!((Entity) o).isDead) {
            if (o instanceof EntityVoidWormLoot) {
                EntityVoidWormLoot item = (EntityVoidWormLoot) o;
                ItemStack stack = item.getEntityItem();
                floating = item;
                if (stack.getItem() == ModItems.VOID_WORM_EYE) eyes += stack.stackSize;
                if (stack.getItem() == ModItems.VOID_WORM_MANDIBLE) mandibles += stack.stackSize;
            }
            if (o instanceof net.minecraft.entity.item.EntityXPOrb)
                xp += ((net.minecraft.entity.item.EntityXPOrb) o).xpValue;
        }
        check(
            "accepted_loot_one_eye_two_mandibles_xp50",
            data.pendingCount() == 0 && eyes == 1 && mandibles == 2 && xp == 50);
        if (floating != null) {
            double y = floating.posY;
            floating.age = 5999;
            for (int i = 0; i < 20; i++) floating.onUpdate();
            check(
                "boss_loot_floats_and_does_not_expire",
                !floating.isDead && floating.posY == y
                    && floating.motionY == 0
                    && floating.lifespan == Integer.MAX_VALUE);
        }
        clearOwned();
        int before = dropEvents;
        EntityVoidWorm split = worm(20, 220, 0, 0);
        split.setSplitter(true);
        split.attackEntityFrom(DamageSource.causePlayerDamage(killer), 1000);
        for (int i = 0; i < 19; i++) split.onDeathUpdate();
        check("split_death_waits20", !split.isDead && dropEvents == before);
        split.onDeathUpdate();
        data.deliver(w);
        xp = 0;
        boolean materials = false;
        for (Object o : w.loadedEntityList) if (!((Entity) o).isDead) {
            if (o instanceof EntityVoidWormLoot) materials = true;
            if (o instanceof net.minecraft.entity.item.EntityXPOrb)
                xp += ((net.minecraft.entity.item.EntityXPOrb) o).xpValue;
        }
        check("split_death_no_material_loot_xp8", split.isDead && !materials && xp == 8);
        clearOwned();
        EntityVoidWorm canceled = worm(-20, 220, 0, 0);
        canceled.attackEntityFrom(DamageSource.generic, 1000);
        denyDrops = true;
        for (int i = 0; i < 80; i++) canceled.onDeathUpdate();
        denyDrops = false;
        check("canceled_livingdrops_has_no_pending_materials", canceled.isDead && data.pendingCount() == 0);
    }

    @SubscribeEvent
    public void action(VoidWormActionEvent e) {
        if (active && e.kind == VoidWormActionEvent.Kind.PLACE_RESIDUE && e.world == w && owned.contains(e.actor))
            residue.add(new ChunkCoordinates(e.x, e.y, e.z));
        if (active && denySplit && e.kind == VoidWormActionEvent.Kind.SPLIT) e.setCanceled(true);
        if (active && e.kind == VoidWormActionEvent.Kind.TELEPORT) {
            if (e.subject == travelVeto) e.setCanceled(true);
            if (e.subject == travelMutation) e.subject.setPosition(e.subject.posX + 1, e.subject.posY, e.subject.posZ);
        }
        if (active && denySummon && e.kind == VoidWormActionEvent.Kind.SUMMON) e.setCanceled(true);
        if (active && denyCarve && e.kind == VoidWormActionEvent.Kind.CARVE) e.setCanceled(true);
    }

    private FakePlayer carverPlayer(ItemStack s) {
        FakePlayer p = FakePlayerFactory.get(w, new GameProfile(java.util.UUID.randomUUID(), "WormCarverQA"));
        p.setPosition(x, 230, z - 10);
        p.rotationYaw = p.rotationPitch = 0;
        p.capabilities.isCreativeMode = false;
        p.inventory.currentItem = 0;
        p.inventory.setInventorySlotContents(0, s);
        p.setSpawnChunk(new ChunkCoordinates(x + 10, 230, z + 10), true, 0);
        return p;
    }

    private void equipment() {
        org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry.Recipe recipe = org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry
            .recipe(new ItemStack(ModItems.MOSQUITO_LARVA));
        check(
            "mysterious_worm_capsid_recipe",
            recipe != null && recipe.ticks == 120
                && recipe.result()
                    .getItem() == ModItems.MYSTERIOUS_WORM);
        EntityItem offering = new EntityItem(otherWorld, x, -61, z, new ItemStack(ModItems.MYSTERIOUS_WORM, 3));
        otherWorld.spawnEntityInWorld(offering);
        owned.add(offering);
        denySummon = true;
        offering.onUpdate();
        denySummon = false;
        check("summon_permission_veto_preserves_stack", !offering.isDead && offering.getEntityItem().stackSize == 3);
        denySummonJoin = true;
        for (int i = 0; i < 22; i++) offering.onUpdate();
        denySummonJoin = false;
        check("summon_join_veto_preserves_stack", !offering.isDead && offering.getEntityItem().stackSize == 3);
        for (int i = 0; i < 22; i++) offering.onUpdate();
        EntityVoidWorm summoned = null;
        for (Object o : otherWorld.loadedEntityList)
            if (o instanceof EntityVoidWorm && !((Entity) o).isDead) summoned = (EntityVoidWorm) o;
        check(
            "accepted_summon_costs_exactly_one",
            summoned != null && !offering.isDead && offering.getEntityItem().stackSize == 2);
        check(
            "summoned_count_health_and_pitch",
            summoned != null && summoned.getSegmentCount() >= 25
                && summoned.getSegmentCount() <= 39
                && summoned.getHealth() == 160
                && summoned.posY == 0
                && summoned.rotationPitch == -90);
        if (summoned != null) {
            NBTTagCompound n = new NBTTagCompound();
            summoned.writeToNBT(n);
            check(
                "summoned_staggered_segment_emergence",
                n.getCompoundTag("WormChain")
                    .getTagList("Nodes", 10)
                    .getCompoundTagAt(10)
                    .getInteger("PortalTicks") == 20);
        }
        clearOwned();

        ItemDimensionalCarver tool = (ItemDimensionalCarver) ModItems.DIMENSIONAL_CARVER;
        ItemStack stack = new ItemStack(tool);
        FakePlayer player = carverPlayer(stack);
        check(
            "carver_stats",
            tool.getMaxDamage() == 20 && tool.getMaxItemUseDuration(stack) == 200
                && tool.getItemUseAction(stack) == net.minecraft.item.EnumAction.none);
        tool.onItemRightClick(stack, w, player);
        check(
            "carver_anchor_and_held_use",
            tool.getActiveAnchor(player) != null && ItemDimensionalCarver.activeStack(player) == stack);
        tool.onUsingTick(stack, player, 1);
        check(
            "carver_cannot_skip_full_charge",
            stack.getItemDamage() == 0 && tool.coolingDown(player) && !player.isUsingItem());
        player.ticksExisted += 41;
        tool.onItemRightClick(stack, w, player);
        player.setPosition(x + 10, 230, z - 10);
        tool.onUsingTick(stack, player, 150);
        check(
            "carver_movement_cancels_without_payment",
            stack.getItemDamage() == 0 && tool.coolingDown(player) && !player.isUsingItem());
        player.ticksExisted += 41;
        player.setPosition(x, 230, z - 10);
        tool.onItemRightClick(stack, w, player);
        player.ticksExisted += 199;
        denyCarve = true;
        tool.onUsingTick(stack, player, 1);
        denyCarve = false;
        check(
            "carver_permission_veto_without_payment",
            stack.getItemDamage() == 0 && tool.getActiveAnchor(player) == null);
        player.ticksExisted += 41;
        tool.onItemRightClick(stack, w, player);
        player.ticksExisted += 199;
        denyPairJoin = true;
        pairJoins = 0;
        tool.onUsingTick(stack, player, 1);
        denyPairJoin = false;
        check("carver_second_portal_join_veto_without_payment", stack.getItemDamage() == 0 && pairJoins == 2);
        player.ticksExisted += 41;
        tool.onItemRightClick(stack, w, player);
        player.ticksExisted += 199;
        tool.onUsingTick(stack, player, 1);
        check(
            "carver_completed_charge_paid_once",
            stack.getItemDamage() == 1 && tool.coolingDown(player) && !player.isUsingItem());
        tool.onUsingTick(stack, player, 1);
        check("carver_completed_callback_cannot_replay", stack.getItemDamage() == 1);
        player.ticksExisted += 201;
        player.capabilities.isCreativeMode = true;
        tool.onItemRightClick(stack, w, player);
        player.ticksExisted += 199;
        tool.onUsingTick(stack, player, 1);
        check("creative_carver_costs_no_durability", stack.getItemDamage() == 1 && tool.coolingDown(player));
        ItemDimensionalCarver shattered = (ItemDimensionalCarver) ModItems.SHATTERED_DIMENSIONAL_CARVER;
        check(
            "shattered_stats",
            shattered.getMaxDamage() == 4
                && shattered.getRarity(new ItemStack(shattered)) == net.minecraft.item.EnumRarity.rare);
        Vec3 v = ItemDimensionalCarver.shatteredDestination(29999000, 80, 100, 4, 256);
        check(
            "shattered_million_and_world_limit",
            v.xCoord == 29999970 && ItemDimensionalCarver.shatteredDestination(0, 80, 0, 2, 256).zCoord == 1000000);
        player.clearItemInUse();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!active || event.phase != TickEvent.Phase.END || live == null) return;
        try {
            ticks++;
            modes.add(live.getAttackMode());
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(live.rotationYaw - lastYaw)));
            lastYaw = live.rotationYaw;
            maxPitch = Math.max(maxPitch, Math.abs(live.rotationPitch));
            maxBank = Math.max(maxBank, Math.abs(live.getWormAngle()));
            maxBankStep = Math.max(maxBankStep, Math.abs(live.getWormAngle() - lastBank));
            lastBank = live.getWormAngle();
            if (ticks % 20 == 0) MobRewind.LOG.info(
                "[VoidWormQA] LIVE tick={} pos={},{},{} yaw={} pitch={} bank={} mode={} shots={}",
                ticks,
                live.posX,
                live.posY,
                live.posZ,
                live.rotationYaw,
                live.rotationPitch,
                live.getWormAngle(),
                live.getAttackMode(),
                shots);
            if (ticks >= 1000) {
                check(
                    "live_all_attack_modes",
                    modes.contains("CIRCLE") && modes.contains("SLAM_RISE") && modes.contains("SLAM_FALL"));
                check("live_crystals", shots >= 4);
                check("bounded_yaw", maxYaw <= 12.001F);
                check("bounded_pitch", maxPitch <= 75.001F);
                check("finite_roll_bounded_step", Float.isFinite(maxBank) && maxBankStep <= 20.001F);
                finish();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[VoidWormQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[VoidWormQA] ERROR", t);
        finish();
    }

    private void clearOwned() {
        for (Entity e : new ArrayList<>(owned)) e.setDead();
        owned.clear();
        for (ChunkCoordinates p : residue) if (w.getBlock(p.posX, p.posY, p.posZ)
            == org.fentanylsolutions.mobrewind.common.block.ModBlocks.ENDER_RESIDUE)
            w.setBlockToAir(p.posX, p.posY, p.posZ);
        residue.clear();
    }

    private void finish() {
        if (!active) return;
        active = false;
        clearOwned();
        lease.close();
        live = null;
        MobRewind.LOG.info("[VoidWormQA] SUMMARY passed={} failed={}", passed, failed);
    }
}

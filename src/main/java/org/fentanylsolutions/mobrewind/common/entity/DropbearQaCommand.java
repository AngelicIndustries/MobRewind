package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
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
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.dropbear.DropbearActionEvent;
import org.fentanylsolutions.mobrewind.api.dropbear.DropbearRegistry;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.effect.PotionClinging;
import org.fentanylsolutions.mobrewind.common.item.ClingingBrewing;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.github.alexthe666.citadel.animation.Animation;
import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Controlled source contracts followed by unsteered ceiling/ground/reattachment fixtures. */
public final class DropbearQaCommand extends CommandBase {

    private final List<QaChunkLease> leases = new ArrayList<>();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private int x, z, passed, failed, ticks, detach = -1, land = -1;
    private boolean active, live, cling, dropped, landed, reattached;
    private DropbearActionEvent.Kind veto;
    private EntityLivingBase vetoHurt;
    private EntityDropBear ambusher, hunter, jumper;
    private EntityVillager victim, huntVictim;
    private float lastYaw, maxYaw;
    private double maxRise;
    private int brewMode;
    private ItemStack[] brewingSlots;
    private net.minecraftforge.common.util.FakePlayer distantPlayer;
    private net.minecraft.entity.player.EntityPlayerMP clientPlayer;
    private int clientTicks;
    private double clientStartZ;
    private boolean clientSawAttached, clientSawReleased;
    private boolean oldFlightAllowed;
    private int attackHookMode, lootHooks;
    private boolean lootReentry;

    @Override
    public String getCommandName() {
        return "mobrewind_dropbearqa";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_dropbearqa <start|status|cleanup|client>";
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
    public void processCommand(ICommandSender s, String[] args) {
        String mode = args.length == 0 ? "status" : args[0];
        if (mode.equals("client")) {
            if (active || clientPlayer != null) throw new CommandException("Finish the active QA fixture first");
            net.minecraft.entity.player.EntityPlayerMP player = getPlayer(s, "MobClingQa");
            if (player.dimension != 0) throw new CommandException("Dedicated QA player must be in the Overworld");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX - 6500;
            z = world.getSpawnPoint().posZ - 6500;
            QaChunkLease lease = new QaChunkLease();
            leases.add(lease);
            lease.around(world, x, z);
            for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) for (int y = 179; y <= 187; y++) world
                .setBlock(x + dx, y, z + dz, y == 179 ? Blocks.glowstone : y == 184 ? Blocks.stone : Blocks.air, 0, 2);
            for (int dx = -3; dx <= 3; dx++) world.setBlock(x + dx, 181, z + 8, Blocks.wool, dx + 3, 2);
            player.mountEntity(null);
            player.setGameType(net.minecraft.world.WorldSettings.GameType.SURVIVAL);
            player.capabilities.allowFlying = false;
            player.capabilities.isFlying = false;
            player.capabilities.disableDamage = false;
            player.sendPlayerAbilities();
            player.setHealth(20);
            player.setPositionAndUpdate(x + .5, 180.8, z - 6.5);
            player.onGround = false;
            player.motionX = player.motionY = player.motionZ = 0;
            player.addPotionEffect(new net.minecraft.potion.PotionEffect(ModEffects.CLINGING.id, 240));
            clientPlayer = player;
            oldFlightAllowed = MinecraftServer.getServer()
                .isFlightAllowed();
            MinecraftServer.getServer()
                .setAllowFlight(false);
            clientTicks = 0;
            clientStartZ = player.posZ;
            clientSawAttached = clientSawReleased = false;
            passed = failed = 0;
            MobRewind.LOG.info(
                "[ClingingClientFixture] READY player={} pos={},{},{}",
                player.getCommandSenderName(),
                player.posX,
                player.posY,
                player.posZ);
        } else if (mode.equals("start")) {
            if (active || clientPlayer != null) throw new CommandException("Finish the active QA fixture first");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX - 6200;
            z = world.getSpawnPoint().posZ - 6200;
            passed = failed = ticks = 0;
            detach = land = -1;
            maxYaw = 0;
            maxRise = 0;
            cling = dropped = landed = reattached = live = false;
            active = true;
            try {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    QaChunkLease l = new QaChunkLease();
                    leases.add(l);
                    l.around(world, x + 64 * dx, z + 64 * dz);
                }
                for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) for (int y = 179; y <= 195; y++)
                    world.setBlock(x + dx, y, z + dz, y == 179 || y == 192 && dx < 0 ? Blocks.stone : Blocks.air, 0, 2);
                immediate();
                setupLive();
            } catch (Throwable t) {
                error(t);
            }
        } else if (mode.equals("cleanup")) finish();
        s.addChatMessage(
            new ChatComponentText("DropbearQA active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        if (e instanceof net.minecraft.entity.EntityLiving) ((net.minecraft.entity.EntityLiving) e).func_110163_bv();
        e.setPosition(x + dx, y, z + dz);
        if (!world.spawnEntityInWorld(e)) throw new IllegalStateException("fixture spawn rejected");
        owned.add(e);
        return e;
    }

    private EntityDropBear bear(double dx, double y, double dz) {
        return add(new EntityDropBear(world), dx, y, dz);
    }

    private EntityCow cow(double dx, double dz) {
        return add(new EntityCow(world) {

            @Override
            public boolean isAIEnabled() {
                return true;
            }

            @Override
            protected void updateAITasks() {}
        }, dx, 180, dz);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[DropbearQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void select(EntityDropBear p, EntityLivingBase v, Animation desired) {
        for (int i = 0; i < 100; i++) {
            p.setAnimation(IAnimatedEntity.NO_ANIMATION);
            p.setAttackTarget(v);
            p.attackEntityAsMob(v);
            if (p.getAnimation() == desired) return;
        }
        throw new IllegalStateException("unreachable animation");
    }

    private void frame(EntityDropBear p, int frame) {
        p.setAnimationTick(frame - 1);
        p.motionX = p.motionY = p.motionZ = 0;
        p.ticksExisted++;
        p.onLivingUpdate();
    }

    private void immediate() throws Exception {
        EntityDropBear p = bear(10, 180, 0);
        EntityCow v = cow(12, 0);
        check(
            "stats",
            p.getMaxHealth() == 22 && p.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getAttributeValue() == .25F
                && p.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue() == 2
                && p.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getAttributeValue() == 20
                && near(
                    p.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                        .getAttributeValue(),
                    .7F),
            "source attributes");
        check("adult_box", near(p.width, 1.65F) && p.height == 1.5F, "source full volume");
        check(
            "spawn_biomes",
            DropbearRegistry.habitat(BiomeGenBase.hell) && !DropbearRegistry.habitat(BiomeGenBase.plains),
            "exact Nether Wastes");
        check("initial_animation", p.getAnimation() == IAnimatedEntity.NO_ANIMATION, "no dropped first attack");
        check("fall_immunity", !p.attackEntityFrom(DamageSource.fall, 5) && p.getHealth() == 22, "fall");
        check("wall_immunity", !p.attackEntityFrom(DamageSource.inWall, 5) && p.getHealth() == 22, "wall");
        check("fire_immunity", p.isImmuneToFire() && !p.attackEntityFrom(DamageSource.inFire, 5), "fire");
        for (Animation a : new Animation[] { EntityDropBear.ANIMATION_BITE, EntityDropBear.ANIMATION_SWIPE_L,
            EntityDropBear.ANIMATION_SWIPE_R }) {
            int hit = a == EntityDropBear.ANIMATION_BITE ? 6 : 9;
            p.setPosition(x + 10, 180, z);
            v.setPosition(x + 12, 180, z);
            v.setHealth(10);
            v.hurtResistantTime = 0;
            v.motionX = v.motionY = v.motionZ = 0;
            select(p, v, a);
            frame(p, hit - 1);
            check("before_hit_" + hit, v.getHealth() == 10, "frame=" + p.getAnimationTick());
            frame(p, hit);
            check("at_hit_" + hit, v.getHealth() == 8, "frame=" + p.getAnimationTick() + " hp=" + v.getHealth());
        }
        v.setHealth(10);
        v.hurtResistantTime = 0;
        v.motionX = v.motionY = v.motionZ = 0;
        select(p, v, EntityDropBear.ANIMATION_BITE);
        veto = DropbearActionEvent.Kind.HIT;
        frame(p, 6);
        veto = null;
        check(
            "claim_hit_veto",
            v.getHealth() == 10 && v.motionX == 0 && v.motionY == 0 && v.motionZ == 0,
            "no damage or impulse");
        v.hurtResistantTime = 0;
        select(p, v, EntityDropBear.ANIMATION_BITE);
        vetoHurt = v;
        frame(p, 6);
        vetoHurt = null;
        check(
            "forge_hit_veto",
            v.getHealth() == 10 && v.motionX == 0 && v.motionY == 0 && v.motionZ == 0,
            "no damage-dependent impulse");
        v.hurtResistantTime = 0;
        v.hurtTime = 2;
        v.setRevengeTarget(null);
        int revengeBefore = v.func_142015_aE();
        org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorLivingDamageState damageAccess = (org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorLivingDamageState) v;
        damageAccess.mobrewind$setLastDamage(1.25F);
        select(p, v, EntityDropBear.ANIMATION_BITE);
        vetoHurt = v;
        frame(p, 6);
        vetoHurt = null;
        check(
            "rejected_hit_bookkeeping",
            v.hurtResistantTime == 0 && v.hurtTime == 2
                && v.getAITarget() == null
                && v.func_142015_aE() == revengeBefore
                && damageAccess.mobrewind$getLastDamage() == 1.25F,
            "no phantom immunity or retaliation");
        select(p, v, EntityDropBear.ANIMATION_BITE);
        frame(p, 6);
        check("valid_hit_after_veto", v.getHealth() == 8, "accepted without resetting canceled-hit immunity");
        v.setHealth(10);
        v.hurtResistantTime = 0;
        select(p, v, EntityDropBear.ANIMATION_BITE);
        attackHookMode = 1;
        frame(p, 6);
        attackHookMode = 0;
        check(
            "hook_target_teleport",
            v.getHealth() == 10 && v.posX > p.posX + 50,
            "revalidate range after claim callback");
        v.setPosition(x + 12, 180, z);
        select(p, v, EntityDropBear.ANIMATION_BITE);
        attackHookMode = 2;
        frame(p, 6);
        attackHookMode = 0;
        check("hook_actor_noai", v.getHealth() == 10 && p.isNoAI(), "revalidate actor after callback");
        p.setNoAI(false);
        v.setPosition(x + 15, 180, z);
        v.hurtResistantTime = 0;
        select(p, v, EntityDropBear.ANIMATION_BITE);
        frame(p, 6);
        check("range", v.getHealth() == 10, "five blocks");
        v.setPosition(x + 12, 180, z);
        p.setPosition(x + 10, 180, z);
        world.setBlock(x + 11, 181, z, Blocks.stone, 0, 2);
        select(p, v, EntityDropBear.ANIMATION_BITE);
        frame(p, 6);
        check("wall_los", v.getHealth() == 10, "solid wall");
        world.setBlockToAir(x + 11, 181, z);
        p.motionX = p.motionY = p.motionZ = 0;
        p.onGround = true;
        ModernKnockback.apply(p, -1, 0, .5);
        check("deterministic_resistance", near(p.motionX, -.15), ".7 resistance");
        // Legacy setPosition does not immediately update entity chunk lists used by the area query.
        // Fresh entities prove the real AoE query, rather than relying on a same-command cross-chunk teleport.
        p = bear(20, 180, 20);
        v = cow(21, 20);
        v.hurtResistantTime = 0;
        v.setHealth(10);
        v.onGround = true;
        p.slam();
        check("landing_damage", v.getHealth() <= 8 && v.getHealth() > 3, "hp=" + v.getHealth());
        v.setHealth(10);
        v.hurtResistantTime = 0;
        v.motionX = v.motionY = v.motionZ = 0;
        vetoHurt = v;
        p.slam();
        vetoHurt = null;
        check(
            "slam_veto",
            v.getHealth() == 10 && v.motionY == 0 && v.motionX == 0 && v.motionZ == 0,
            "no rejected launch");
        v.setPosition(p.posX + .01, 180, p.posZ);
        v.hurtResistantTime = 0;
        v.motionX = v.motionY = v.motionZ = 0;
        p.slam();
        check(
            "near_slam_bounded",
            v.getHealth() < 10 && Math.hypot(v.motionX, v.motionZ) < 1.2,
            "accepted hit without inverse-square explosion");
        EntityDropBear ceiling = bear(-12, 190.5, 0);
        ceiling.setUpsideDown(true);
        check("negative_ceiling", ceiling.nearbyCeiling() == 192, "floor coordinates/full box");
        NBTTagCompound n = new NBTTagCompound();
        ceiling.writeEntityToNBT(n);
        EntityDropBear copy = bear(-12, 190.5, 3);
        copy.readEntityFromNBT(n);
        check("reload_cling_intent", copy.isUpsideDown() && !copy.isRising(), "support revalidated on tick");
        copy.setPosition(x + 16, 190.5, z + 3);
        copy.setNoAI(true);
        copy.onLivingUpdate();
        check("reload_missing_support", !copy.isUpsideDown(), "saved flag cannot cling to air");
        EntityDropBear natural = new EntityDropBear(world);
        natural.setPosition(x - 19.5, 180, z + 8.5);
        check("natural_any_light_candidate", natural.getCanSpawnHere(), "source any-light solid placement");
        natural.onSpawnWithEgg(null);
        check(
            "natural_roof_unclipped",
            natural.isUpsideDown() && near(natural.posY, 190.5)
                && world.getCollidingBoundingBoxes(natural, natural.boundingBox)
                    .isEmpty(),
            "feet below ceiling, full adult clearance");
        EntityDropBear manual = new EntityDropBear(world);
        manual.setPosition(x - 19.5, 180, z + 12.5);
        manual.onSpawnWithEgg(null);
        check(
            "manual_spawn_stays_local",
            manual.posY == 180 && !manual.isUpsideDown(),
            "egg/summon never teleport to ceiling");
        world.setBlock(x - 20, 191, z + 13, Blocks.stone, 0, 2);
        check(
            "roof_full_width_clearance",
            manual.ceiling(manual.posX, manual.posZ, 182, 16) == -1,
            "off-center obstruction rejects adult volume");
        world.setBlockToAir(x - 20, 191, z + 13);
        EntityDropBear loot = bear(20, 180, -20);
        loot.captureDrops = true;
        boolean bounds = true, reentry = true;
        lootReentry = true;
        for (int i = 0; i < 32; i++) {
            loot.capturedDrops.clear();
            lootHooks = 0;
            loot.dropFewItems(true, 3);
            int count = 0;
            for (net.minecraft.entity.item.EntityItem item : loot.capturedDrops) {
                bounds &= item.getEntityItem()
                    .getItem() == ModItems.DROPBEAR_CLAW;
                count += item.getEntityItem().stackSize;
            }
            bounds &= count >= 0 && count <= 5;
            reentry &= lootHooks <= 1;
        }
        lootReentry = false;
        check("claw_looting_bounds", bounds, "source0..2 plus rounded looting random");
        check("claw_loot_reentry", reentry, "one delivery per outer call");
        loot.capturedDrops.clear();
        veto = DropbearActionEvent.Kind.LOOT;
        for (int i = 0; i < 32; i++) loot.dropFewItems(true, 3);
        veto = null;
        check("claw_loot_veto", loot.capturedDrops.isEmpty(), "claim hook before delivery");
        net.minecraft.inventory.InventoryCrafting craft = new net.minecraft.inventory.InventoryCrafting(
            new net.minecraft.inventory.Container() {

                @Override
                public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer player) {
                    return true;
                }
            },
            3,
            3);
        craft.setInventorySlotContents(0, new ItemStack(ModItems.DROPBEAR_CLAW));
        craft.setInventorySlotContents(8, new ItemStack(Items.flint));
        ItemStack crafted = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(craft, world);
        check(
            "claw_actual_recipe",
            crafted != null && crafted.getItem() == Items.flint_and_steel
                && crafted.stackSize == 1
                && crafted.getItemDamage() == 0,
            "real shapeless crafting lookup");
        check(
            "spawn_egg_registered",
            cpw.mods.fml.common.registry.GameRegistry.findItem("mobrewind", "spawn_egg_dropbear")
                == ModItems.DROPBEAR_SPAWN_EGG,
            "shared protected liquid/dispenser egg");
        EntityDropBear frozen = bear(18, 180, -16);
        frozen.onGround = true;
        frozen.getJumpHelper()
            .setJumping();
        frozen.setNoAI(true);
        double oldY = frozen.posY;
        frozen.onLivingUpdate();
        check("noai_queued_jump", near(frozen.posY, oldY), "clear brain input");
        frozen.motionY = .2;
        frozen.onLivingUpdate();
        check("noai_physical_impulse", frozen.posY > oldY + .1, "keep physical knockback");
        v.setPosition(x + 5, 180, z - 15);
        v.onGround = false;
        v.isCollidedVertically = false;
        v.isCollidedHorizontally = false;
        world.setBlock(x + 5, 182, z - 15, Blocks.stone, 0, 2);
        check("clinging_ceiling", PotionClinging.isUpsideDown(v), "maxY+1.51 source");
        v.motionX = v.motionZ = 1;
        v.motionY = 0;
        v.fallDistance = 5;
        ModEffects.CLINGING.performEffect(v, 0);
        check(
            "clinging_motion",
            near(v.motionX, .998F) && near(v.motionY, .3F) && v.fallDistance == 0,
            "source drift/rise");
        v.setSneaking(true);
        v.motionY = 0;
        ModEffects.CLINGING.performEffect(v, 0);
        check("clinging_sneak", v.motionY == 0, "release upward input");
        v.setSneaking(false);
        v.isCollidedHorizontally = true;
        ModEffects.CLINGING.performEffect(v, 0);
        check("clinging_wall", v.motionY == 0, "no wall lift");
        v.onGround = true;
        check("clinging_ground", !PotionClinging.isUpsideDown(v), "not attached");
        world.setBlockToAir(x + 5, 182, z - 15);
        ItemStack awkward = new ItemStack(Items.potionitem, 1, 16), claw = new ItemStack(ModItems.DROPBEAR_CLAW, 2);
        ItemStack potion = ClingingBrewing.result(awkward, claw);
        check(
            "brew_normal",
            potion != null && ClingingBrewing.effect(potion)
                .getDuration() == 3600,
            "claw+awkward");
        ItemStack longer = ClingingBrewing.result(potion, new ItemStack(Items.redstone));
        check(
            "brew_long",
            ClingingBrewing.effect(longer)
                .getDuration() == 9600,
            "redstone");
        check(
            "no_strong",
            ClingingBrewing.result(potion, new ItemStack(Items.glowstone_dust)) == null,
            "no source strong recipe");
        ItemStack splash = ClingingBrewing.result(longer, new ItemStack(Items.gunpowder));
        check(
            "brew_splash",
            (splash.getItemDamage() & 16384) != 0 && ClingingBrewing.effect(splash)
                .getDuration() == 9600,
            "native splash");
        ItemStack[] slots = { awkward.copy(), awkward.copy(), new ItemStack(Items.potionitem, 1, 0), claw };
        check(
            "brew_batch",
            ClingingBrewing.brew(slots) && claw.stackSize == 1
                && ClingingBrewing.effect(slots[0]) != null
                && ClingingBrewing.effect(slots[1]) != null
                && slots[2].getItemDamage() == 0,
            "one reagent, preserve unrelated bottle");
        expandedBrewing();
        playerEyeChecks();
    }

    private ItemStack[] brewFixture() {
        return new ItemStack[] { new ItemStack(Items.potionitem, 1, 16), null, null,
            new ItemStack(ModItems.DROPBEAR_CLAW, 2) };
    }

    private void expandedBrewing() {
        ItemStack[] mixed = { ClingingBrewing.potion(3600, 0, false),
            org.fentanylsolutions.mobrewind.common.item.SoulstealBrewing.potion(3600, 0, false),
            new ItemStack(Items.potionitem, 1, 8194), new ItemStack(Items.redstone, 2) };
        boolean ok = ClingingBrewing.brew(mixed);
        check(
            "mixed_effects_one_reagent",
            ok && mixed[3].stackSize == 1
                && ClingingBrewing.effect(mixed[0])
                    .getDuration() == 9600
                && org.fentanylsolutions.mobrewind.common.item.SoulstealBrewing.effect(mixed[1])
                    .getDuration() == 9600
                && mixed[2].getItemDamage() == 8258,
            "Clinging/Soulsteal/vanilla all extend together");
        brewingSlots = brewFixture();
        brewMode = 1;
        ok = ClingingBrewing.brew(brewingSlots);
        brewMode = 0;
        check(
            "brew_veto",
            !ok && brewingSlots[0].getItemDamage() == 16 && brewingSlots[3].stackSize == 2,
            "no consumption");
        brewingSlots = brewFixture();
        brewMode = 2;
        ok = ClingingBrewing.brew(brewingSlots);
        brewMode = 0;
        check(
            "brew_pre_replacement",
            !ok && brewingSlots[0].getItem() == Items.diamond && brewingSlots[3].stackSize == 2,
            "canceled event replacement retained");
        brewingSlots = brewFixture();
        brewMode = 3;
        ok = ClingingBrewing.brew(brewingSlots);
        brewMode = 0;
        check(
            "brew_inventory_replacement",
            !ok && brewingSlots[0].getItem() == Items.emerald && brewingSlots[3].stackSize == 2,
            "direct slot replacement retained");
        brewingSlots = brewFixture();
        brewMode = 4;
        ok = ClingingBrewing.brew(brewingSlots);
        brewMode = 0;
        check(
            "brew_reentry",
            ok && ClingingBrewing.effect(brewingSlots[0]) != null && brewingSlots[3].stackSize == 1,
            "single commit");
        brewingSlots = brewFixture();
        brewMode = 5;
        ok = ClingingBrewing.brew(brewingSlots);
        brewMode = 0;
        check(
            "brew_nbt_change",
            !ok && brewingSlots[0].hasDisplayName() && brewingSlots[3].stackSize == 2,
            "mutated stack preserved without stale recipe");
        brewingSlots = brewFixture();
        brewMode = 7;
        ok = ClingingBrewing.brew(brewingSlots);
        brewMode = 0;
        check(
            "brew_uncanceled_event_copy",
            ok && ClingingBrewing.effect(brewingSlots[0]) != null
                && !brewingSlots[0].getDisplayName()
                    .equals("QA ignored event copy")
                && brewingSlots[3].stackSize == 1,
            "Forge discards modifications to uncanceled Pre copies");
        brewingSlots = brewFixture();
        brewMode = 6;
        ok = ClingingBrewing.brew(brewingSlots);
        brewMode = 0;
        check(
            "brew_post_replacement",
            ok && brewingSlots[0].getItem() == Items.emerald && brewingSlots[3].stackSize == 1,
            "post-commit owner replacement retained");
        brewingSlots = null;
        world.setBlock(x + 20, 180, z - 20, Blocks.brewing_stand, 0, 2);
        net.minecraft.tileentity.TileEntityBrewingStand stand = (net.minecraft.tileentity.TileEntityBrewingStand) world
            .getTileEntity(x + 20, 180, z - 20);
        check(
            "native_brew_slot",
            stand.isItemValidForSlot(3, new ItemStack(ModItems.DROPBEAR_CLAW)),
            "automation slot");
        stand.setInventorySlotContents(0, new ItemStack(Items.potionitem, 1, 16));
        stand.setInventorySlotContents(3, new ItemStack(ModItems.DROPBEAR_CLAW));
        for (int i = 0; i < 405; i++) stand.updateEntity();
        check(
            "native_actual_brew",
            ClingingBrewing.effect(stand.getStackInSlot(0)) != null && stand.getStackInSlot(3) == null,
            "real tile timer");
        stand.setInventorySlotContents(3, new ItemStack(Items.redstone));
        for (int i = 0; i < 405; i++) stand.updateEntity();
        check(
            "native_actual_long",
            ClingingBrewing.effect(stand.getStackInSlot(0))
                .getDuration() == 9600 && stand.getStackInSlot(3) == null,
            "real extension");
        for (int i = 0; i < 4; i++) stand.setInventorySlotContents(i, null);
        world.setBlockToAir(x + 20, 180, z - 20);
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) Efr.run(this);
    }

    private static final class Efr {

        static void run(DropbearQaCommand q) {
            ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand stand = new ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand();
            stand.setWorldObj(q.world);
            stand.xCoord = q.x + 20;
            stand.yCoord = 180;
            stand.zCoord = q.z - 20;
            q.world.setTileEntity(stand.xCoord, 180, stand.zCoord, stand);
            stand.setInventorySlotContents(0, new ItemStack(Items.potionitem, 1, 16));
            stand.setInventorySlotContents(3, new ItemStack(ModItems.DROPBEAR_CLAW));
            for (int i = 0; i < 405; i++) stand.updateEntity();
            q.check(
                "efr_no_fuel",
                stand.getStackInSlot(0)
                    .getItemDamage() == 16 && stand.getStackInSlot(3) != null,
                "requires fuel");
            stand.setInventorySlotContents(4, new ItemStack(Items.blaze_powder));
            for (int i = 0; i < 405; i++) stand.updateEntity();
            q.check(
                "efr_actual_brew",
                ClingingBrewing.effect(stand.getStackInSlot(0)) != null && stand.getStackInSlot(3) == null,
                "real fueled timer");
            stand.setInventorySlotContents(
                1,
                org.fentanylsolutions.mobrewind.common.item.CockroachBrewing.potion(3600, false));
            stand.setInventorySlotContents(2, new ItemStack(Items.potionitem, 1, 8194));
            stand.setInventorySlotContents(3, new ItemStack(Items.redstone));
            for (int i = 0; i < 405; i++) stand.updateEntity();
            q.check(
                "efr_actual_mixed",
                ClingingBrewing.effect(stand.getStackInSlot(0))
                    .getDuration() == 9600
                    && org.fentanylsolutions.mobrewind.common.item.CockroachBrewing.duration(stand.getStackInSlot(1))
                        == 9600
                    && stand.getStackInSlot(2)
                        .getItemDamage() == 8258
                    && stand.getStackInSlot(3) == null,
                "mixed source effects and vanilla");
            for (int i = 0; i < 5; i++) stand.setInventorySlotContents(i, null);
            q.world.removeTileEntity(stand.xCoord, 180, stand.zCoord);
        }
    }

    private void playerEyeChecks() {
        distantPlayer = new net.minecraftforge.common.util.FakePlayer(
            world,
            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "DropbearQaObserver"));
        distantPlayer.playerNetServerHandler = new net.minecraft.network.NetHandlerPlayServer(
            MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            distantPlayer);
        distantPlayer.setPosition(x + 10, 180, z - 15);
        distantPlayer.onGround = false;
        distantPlayer.isCollidedVertically = false;
        world.setBlock(x + 10, 183, z - 15, Blocks.stone, 0, 2);
        float normal = distantPlayer.getEyeHeight();
        distantPlayer.addPotionEffect(new net.minecraft.potion.PotionEffect(ModEffects.CLINGING.id, 3600));
        check(
            "clinging_server_eye",
            near(normal, 1.62) && near(distantPlayer.getEyeHeight(), .18),
            "fix original inactive eye-height hook without moving feet");
        check(
            "clinging_eye_position",
            distantPlayer.posY == 180 && near(distantPlayer.height, 1.8),
            "unchanged physical box");
        distantPlayer.setPosition(x + 10, 183 - distantPlayer.height, z - 15);
        distantPlayer.isCollidedVertically = false;
        check(
            "thin_roof_without_collision_flag",
            PotionClinging.playerAttached(distantPlayer) && near(distantPlayer.getEyeHeight(), .18),
            "real overhead contact supplies missing server packet flag");
        world.setBlockToAir(x + 10, 183, z - 15);
        check(
            "removed_thin_roof",
            !PotionClinging.playerAttached(distantPlayer) && near(distantPlayer.getEyeHeight(), normal),
            "no sticky support after block removal");
        distantPlayer.removePotionEffect(ModEffects.CLINGING.id);
        check(
            "clinging_eye_restored",
            near(distantPlayer.getEyeHeight(), normal),
            "no sticky pose after effect removal");
        world.setBlockToAir(x + 10, 183, z - 15);
        distantPlayer.setPosition(world.getSpawnPoint().posX, 180, world.getSpawnPoint().posZ);
        world.playerEntities.add(distantPlayer);
        check(
            "distant_observer",
            distantPlayer.getDistanceSq(x, 180, z) > 16384,
            "live fixtures must survive normal distance despawn rules");
    }

    @SubscribeEvent
    public void brewingPre(net.minecraftforge.event.brewing.PotionBrewEvent.Pre e) {
        if (!active || brewingSlots == null || brewMode == 0) return;
        if (brewMode == 1) e.setCanceled(true);
        else if (brewMode == 2) {
            e.setItem(0, new ItemStack(Items.diamond));
            e.setCanceled(true);
        } else if (brewMode == 3) brewingSlots[0] = new ItemStack(Items.emerald);
        else if (brewMode == 4) ClingingBrewing.brew(brewingSlots);
        else if (brewMode == 5) brewingSlots[0].setStackDisplayName("QA hook changed input");
        else if (brewMode == 7) e.getItem(0)
            .setStackDisplayName("QA ignored event copy");
    }

    @SubscribeEvent
    public void brewingPost(net.minecraftforge.event.brewing.PotionBrewEvent.Post e) {
        if (active && brewingSlots != null && brewMode == 6) brewingSlots[0] = new ItemStack(Items.emerald);
    }

    private EntityVillager prey(double dx, double dz) {
        EntityVillager v = add(new EntityVillager(world) {

            @Override
            public boolean isAIEnabled() {
                return true;
            }

            @Override
            protected void updateAITasks() {}
        }, dx, 180, dz);
        v.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(100);
        v.setHealth(100);
        return v;
    }

    private void setupLive() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        ambusher = bear(-12, 190.5, 0);
        ambusher.setCustomNameTag("DropbearTraceAmbusher");
        ambusher.setUpsideDown(true);
        victim = prey(-3, 0);
        ambusher.setAttackTarget(victim);
        lastYaw = ambusher.rotationYaw;
        hunter = bear(5, 180, 15);
        hunter.setCustomNameTag("DropbearTraceHunter");
        huntVictim = prey(14, 15);
        hunter.setAttackTarget(huntVictim);
        jumper = bear(-16, 180, -16);
        jumper.setCustomNameTag("DropbearTraceJumper");
        jumper.onGround = true;
        check("live_jump_start", jumper.startCeilingJump(), "one initial source-like jump request");
        live = true;
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && e.entityLiving == vetoHurt) e.setCanceled(true);
    }

    @SubscribeEvent
    public void action(DropbearActionEvent e) {
        if (!active) return;
        if (e.kind == veto) e.setCanceled(true);
        if (e.kind == DropbearActionEvent.Kind.HIT && attackHookMode == 1)
            e.subject.setPosition(e.subject.posX + 100, e.subject.posY, e.subject.posZ);
        if (e.kind == DropbearActionEvent.Kind.HIT && attackHookMode == 2) ((EntityDropBear) e.actor).setNoAI(true);
        if (e.kind == DropbearActionEvent.Kind.LOOT && lootReentry && ++lootHooks < 32)
            ((EntityDropBear) e.actor).dropFewItems(true, 3);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (clientPlayer != null && e.phase == TickEvent.Phase.END) {
            clientTick();
            return;
        }
        if (!active || !live || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            cling |= ambusher.isUpsideDown();
            if (cling && !ambusher.isUpsideDown()) {
                dropped = true;
                if (detach < 0) detach = ticks;
            }
            if (dropped && ambusher.onGround) {
                landed = true;
                if (land < 0) land = ticks;
            }
            reattached |= jumper.isUpsideDown();
            maxRise = Math.max(maxRise, jumper.motionY);
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(ambusher.rotationYaw - lastYaw)));
            lastYaw = ambusher.rotationYaw;
            if (ticks >= 600) {
                check("live_cling", cling, "ceiling");
                check("live_drop", dropped, "tick=" + detach);
                check("live_land", landed, "tick=" + land);
                check("live_ambush_damage", victim.getHealth() < 100, "hp=" + victim.getHealth());
                check("live_ground_hunt", huntVictim.getHealth() < 100, "hp=" + huntVictim.getHealth());
                check("live_reattach", reattached, "bounded rise=" + maxRise);
                check("live_yaw", maxYaw <= 15.01, "max=" + maxYaw);
                check("live_rise_bound", maxRise <= .8001, "max=" + maxRise);
                check(
                    "live_survival",
                    ambusher.isEntityAlive() && hunter.isEntityAlive()
                        && jumper.isEntityAlive()
                        && ambusher.getHealth() == 22
                        && hunter.getHealth() == 22
                        && jumper.getHealth() == 22,
                    "fall/fire safety");
                finish();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[DropbearQA] EXCEPTION", t);
        finish();
    }

    private void clientTick() {
        clientTicks++;
        clientSawAttached |= PotionClinging.playerAttached(clientPlayer);
        clientSawReleased |= clientSawAttached && clientPlayer.onGround;
        if (clientTicks % 20 == 0) MobRewind.LOG.info(
            "[ClingingClientFixture] TRACE tick={} pos={},{},{} eye={} attached={} ground={} health={}",
            clientTicks,
            clientPlayer.posX,
            clientPlayer.posY,
            clientPlayer.posZ,
            clientPlayer.getEyeHeight(),
            PotionClinging.playerAttached(clientPlayer),
            clientPlayer.onGround,
            clientPlayer.getHealth());
        if (clientTicks == 100) {
            check(
                "client_server_no_flight_bypass",
                !MinecraftServer.getServer()
                    .isFlightAllowed() && !clientPlayer.capabilities.allowFlying,
                "ordinary server flying validation remains enabled");
            check(
                "client_server_attach",
                clientSawAttached && PotionClinging.playerAttached(clientPlayer),
                "real packet-controlled player");
            check("client_server_walk", clientPlayer.posZ - clientStartZ > 2, "real forward input");
            check("client_server_eye", near(clientPlayer.getEyeHeight(), .18), "server ray origin");
        }
        if (clientTicks == 200) check(
            "client_server_release",
            clientSawReleased && near(clientPlayer.getEyeHeight(), 1.62),
            "sneak packets restore normal eye");
        if (clientTicks == 260) {
            check("client_server_expiry", !clientPlayer.isPotionActive(ModEffects.CLINGING), "actual effect clock");
            check(
                "client_server_survival",
                clientPlayer.isEntityAlive() && clientPlayer.getHealth() == 20,
                "no fall damage or flying kick");
            MobRewind.LOG.info("[ClingingClientFixture] SUMMARY passed={} failed={}", passed, failed);
            MinecraftServer.getServer()
                .setAllowFlight(oldFlightAllowed);
            clientPlayer = null;
            for (QaChunkLease l : leases) l.close();
            leases.clear();
        }
    }

    private void finish() {
        if (clientPlayer != null) {
            clientPlayer.removePotionEffect(ModEffects.CLINGING.id);
            MinecraftServer.getServer()
                .setAllowFlight(oldFlightAllowed);
        }
        clientPlayer = null;
        if (distantPlayer != null && world != null) world.playerEntities.remove(distantPlayer);
        distantPlayer = null;
        brewingSlots = null;
        brewMode = 0;
        active = live = false;
        veto = null;
        vetoHurt = null;
        for (Entity e : owned) e.setDead();
        owned.clear();
        for (QaChunkLease l : leases) l.close();
        leases.clear();
        MobRewind.LOG.info("[DropbearQA] SUMMARY passed={} failed={}", passed, failed);
    }
}

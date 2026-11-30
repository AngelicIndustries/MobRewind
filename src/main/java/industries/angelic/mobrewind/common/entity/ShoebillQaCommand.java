package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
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
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.shoebill.ShoebillFishingEvent;
import industries.angelic.mobrewind.api.shoebill.ShoebillOfferingEvent;
import industries.angelic.mobrewind.api.shoebill.ShoebillRegistry;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.config.MobConfig;

/** Real dedicated-server checks in a disposable, leased arena. Never enabled outside explicit debug mode. */
public final class ShoebillQaCommand extends CommandBase {

    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private final Item luckToken = new Item();
    private WorldServer world;
    private FakePlayer player;
    private int x, z, ticks, passed, failed, firstIdle = -1, animationStart = -1;
    private boolean active, cancelFood, cancelHurt, cancelItems, cancelCatch, forceDiamond, oldDebug, caught,
        approached, flew, reloaded;
    private EntityShoebill fisher, approach, collector, flier, witness;
    private EntityShoebill fishHunter, reptileHunter;
    private EntityBlobfish fishPrey;
    private EntityCrocodile reptilePrey;
    private boolean fishChosen, reptileChosen;
    private EntityItem meal;
    private double maxY, maxSpeed;
    private float lastYaw, maxYawStep;
    private boolean lastFlying;

    public String getCommandName() {
        return "mobrewind_shoebillqa";
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_shoebillqa <start|status|cleanup>";
    }

    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        MinecraftForge.EVENT_BUS.register(this);
        ShoebillRegistry.registerLuckFood(s -> s.getItem() == luckToken);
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
            firstIdle = animationStart = -1;
            caught = approached = flew = reloaded = false;
            fishChosen = reptileChosen = false;
            maxY = maxSpeed = maxYawStep = 0;
            lastFlying = false;
            active = true;
            oldDebug = MobConfig.debugShoebill;
            MobConfig.debugShoebill = true;
            try {
                lease.around(world, x, z);
                for (int dx = -30; dx <= 30; dx++) for (int dz = -30; dz <= 30; dz++) for (int y = 179; y <= 190; y++)
                    world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.stone : Blocks.air, 0, 2);
                cleanup();
                player = new FakePlayer(
                    world,
                    new GameProfile(UUID.fromString("b1b4d7fa-97de-4e9b-9e2b-311d736037ea"), "ShoebillQaPlayer"));
                player.setPosition(x + .5, 180, z + .5);
                immediate();
                cleanup();
                for (int dx = -2; dx <= 2; dx++)
                    for (int dz = -2; dz <= 2; dz++) world.setBlock(x + dx, 180, z + dz, Blocks.water, 0, 2);
                fisher = bird(.5, .5, true);
                fisher.fishingCooldown = 0;
                // Its own brain, standing in water with nothing else to do: it fishes.
                Hosts.setNoAI(fisher, false);
                approach = bird(-10.5, .5, false);
                approach.getRNG()
                    .setSeed(17);
                approach.fishingCooldown = 0;
                collector = bird(.5, 10.5, false);
                meal = drop(collector, new ItemStack(Items.fish, 2));
                meal.setPosition(x + 7.5, 180, z + 10.5);
                meal.motionX = meal.motionY = meal.motionZ = 0;
                check(
                    "loaded_path_area",
                    world.checkChunksExist(x - 32, 148, z - 32, x + 32, 212, z + 32),
                    "centered follow16+16");
                MobRewind.LOG.info("[ShoebillQA] LIVE_START");
            } catch (Throwable e) {
                fail(e);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[ShoebillQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private EntityShoebill bird(double dx, double dz, boolean frozen) {
        EntityShoebill b = new EntityShoebill(world);
        b.setPosition(x + dx, 180, z + dz);
        b.func_110163_bv();
        b.setCustomNameTag("ShoebillTraceQA");
        if (frozen) RattlesnakeQaCommand.freeze(b);
        check("spawn", world.spawnEntityInWorld(b), "real entity");
        owned.add(b);
        return b;
    }

    private EntityItem drop(Entity e, ItemStack stack) {
        EntityItem item = new EntityItem(world, e.posX, e.posY, e.posZ, stack);
        world.spawnEntityInWorld(item);
        owned.add(item);
        return item;
    }

    private void hand(ItemStack s) {
        player.inventory.setInventorySlotContents(player.inventory.currentItem, s);
    }

    private void immediate() {
        EntityShoebill b = bird(.5, .5, true);
        check(
            "attributes",
            b.getMaxHealth() == 10 && b.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getBaseValue() == 4
                && b.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue() == (double) .2F
                && b.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue() == 16,
            "10/4/.2F/16");
        check("dimensions", Math.abs(b.width - .8) < 1E-5 && b.height == 1.5F, ".8/1.5");
        double center = b.posX;
        b.setGrowingAge(-24000);
        check("baby_size", Math.abs(b.width - .4) < 1E-5 && b.height == .75F && b.posX == center, "center preserved");
        b.setGrowingAge(0);
        for (int m = 0; m < 4; m++) check(
            "raw_fish_" + m,
            b.canTargetItem(new ItemStack(Items.fish, 1, m)) && !b.isBreedingItem(new ItemStack(Items.fish, 1, m)),
            "pickup, no love");
        for (int m = 0; m < 2; m++)
            check("cooked_fish_" + m, b.canTargetItem(new ItemStack(Items.cooked_fished, 1, m)), "tag");
        check(
            "no_other_food",
            !b.canTargetItem(new ItemStack(Items.bread)) && !b.canTargetItem(new ItemStack(Items.fish, 1, 4)),
            "exact identities");
        b.setHealth(1);
        hand(new ItemStack(ModBlocks.CROCODILE_EGG, 3));
        b.fishingCooldown = 1200;
        b.interact(player);
        check(
            "hand_lure",
            b.lureLevel == 1 && b.fishingCooldown == 1000 && b.getHealth() == 1 && player.getHeldItem().stackSize == 2,
            "one, no hand healing");
        player.capabilities.isCreativeMode = true;
        b.interact(player);
        check(
            "creative_lure",
            b.lureLevel == 2 && b.fishingCooldown == 800 && player.getHeldItem().stackSize == 2,
            "creative fix");
        player.capabilities.isCreativeMode = false;
        hand(new ItemStack(luckToken, 3));
        b.interact(player);
        check(
            "luck_provider_fixture",
            b.luckLevel == 1 && player.getHeldItem().stackSize == 2 && b.getHealth() == 1,
            "not real Terrapin provider acceptance");
        b.luckLevel = 10;
        b.setAnimation(b.NO_ANIMATION);
        b.interact(player);
        check(
            "cap_rejection",
            b.getAnimation() == b.ANIMATION_BEAKSHAKE && player.getHeldItem().stackSize == 2
                && !b.canTargetItem(player.getHeldItem()),
            "shake, no use");
        hand(new ItemStack(Items.fish, 2));
        b.interact(player);
        check("no_breeding", !b.isInLove() && player.getHeldItem().stackSize == 2, "source isFood false");
        hand(null);
        EntityItem fish = drop(b, new ItemStack(Items.fish, 2));
        cancelFood = true;
        check(
            "offering_veto",
            !b.consumeOffering(fish) && fish.getEntityItem().stackSize == 2 && b.getHealth() == 1,
            "no mutation");
        cancelFood = false;
        check(
            "offering_accept",
            b.consumeOffering(fish) && fish.getEntityItem().stackSize == 1 && b.getHealth() == 6,
            "one/heal5");
        fish.setDead();
        EntityItem egg = drop(b, new ItemStack(ModBlocks.CROCODILE_EGG, 2));
        int old = b.fishingCooldown;
        b.consumeOffering(egg);
        check(
            "dropped_lure",
            b.lureLevel == 3 && b.fishingCooldown == old && b.getHealth() == 10 && egg.getEntityItem().stackSize == 1,
            "no immediate reduction");
        egg.setDead();
        boolean ranges = true;
        for (int level = 0; level <= 10; level++) {
            b.lureLevel = level;
            for (int i = 0; i < 100; i++) {
                b.resetFishingCooldown();
                ranges &= b.fishingCooldown >= Math.max(1200 - level * 120, 200)
                    && b.fishingCooldown <= Math.max(2399 - level * 120, 200);
            }
        }
        check("all_lure_ranges", ranges, "eleven levels");
        b.fall(40);
        check("fall_immune", b.getHealth() == 10, "native fall callback");
        EntityShoebill group = bird(3, .5, true);
        cancelHurt = true;
        b.hurtResistantTime = 0;
        b.attackEntityFrom(DamageSource.causePlayerDamage(player), 1);
        cancelHurt = false;
        check("damage_veto", b.getHealth() == 10 && b.revengeCooldown == 0 && group.revengeCooldown == 0, "no alarm");
        b.hurtResistantTime = 0;
        b.attackEntityFrom(DamageSource.causePlayerDamage(player), 1);
        check(
            "damage_alarm",
            b.revengeCooldown >= 100 && b.revengeCooldown < 250 && group.revengeCooldown == b.revengeCooldown,
            "same group timer");
        b.revengeCooldown = 0;
        b.setRevengeTarget(null);
        b.setFlying(false);
        b.setHealth(10);
        b.setAnimation(b.NO_ANIMATION);
        b.motionX = b.motionY = b.motionZ = 0;
        EntityCow victim = new EntityCow(world);
        victim.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(20);
        victim.setHealth(20);
        victim.setPosition(b.posX + 1, b.posY, b.posZ);
        RattlesnakeQaCommand.freeze(victim);
        world.spawnEntityInWorld(victim);
        owned.add(victim);
        b.setAttackTarget(victim);
        b.attackEntityAsMob(victim);
        b.setAnimationTick(9);
        b.onLivingUpdate();
        check("attack_frame", victim.getHealth() == 16, "four damage frame9");
        victim.hurtResistantTime = 0;
        victim.setHealth(20);
        b.setAnimation(b.NO_ANIMATION);
        b.attackEntityAsMob(victim);
        b.setAnimationTick(9);
        double mx = victim.motionX, mz = victim.motionZ;
        cancelHurt = true;
        b.onLivingUpdate();
        cancelHurt = false;
        check(
            "attack_veto",
            victim.getHealth() == 20 && victim.motionX == mx && victim.motionZ == mz,
            "no rejected shove");
        victim.setPosition(b.posX + 8, b.posY, b.posZ);
        b.setAnimation(b.NO_ANIMATION);
        b.attackEntityAsMob(victim);
        b.setAnimationTick(9);
        b.onLivingUpdate();
        check("range_recheck", victim.getHealth() == 20, "no remote bite");
        b.setAttackTarget(null);
        victim.setDead();
        EntityCrocodile croc = new EntityCrocodile(world);
        croc.setGrowingAge(-24000);
        check("baby_croc_prey", ShoebillRegistry.preyRank(croc) == 2, "exact existing reptile");
        croc.setGrowingAge(0);
        check("adult_not_prey", ShoebillRegistry.preyRank(croc) == 0, "baby predicate");
        check(
            "blobfish_prey",
            ShoebillRegistry.isFish(new EntityBlobfish(world)),
            "exact fish, not all water creatures");
        check("orca_not_fish", !ShoebillRegistry.isFish(new EntityOrca(world)), "typed identity");
        b.luckLevel = 7;
        b.lureLevel = 8;
        b.fishingCooldown = 456;
        b.revengeCooldown = 123;
        b.setFlying(true);
        NBTTagCompound n = new NBTTagCompound();
        b.writeEntityToNBT(n);
        EntityShoebill copy = bird(5, .5, true);
        copy.readEntityFromNBT(n);
        check(
            "nbt",
            copy.isFlying() && copy.luckLevel == 7
                && copy.lureLevel == 8
                && copy.fishingCooldown == 456
                && copy.revengeCooldown == 123,
            "five fields");
        n.setInteger("FishingLuck", Integer.MAX_VALUE);
        n.setInteger("FishingLure", -1);
        n.setInteger("FishingTimer", Integer.MIN_VALUE);
        n.setInteger("RevengeCooldownTimer", Integer.MAX_VALUE);
        copy.readEntityFromNBT(n);
        check(
            "nbt_validation",
            copy.luckLevel == 10 && copy.lureLevel == 0 && copy.fishingCooldown == 0 && copy.revengeCooldown == 249,
            "bounds");
        b.setFlying(false);
        b.revengeCooldown = 0;
        b.setRevengeTarget(null);
        b.setAttackTarget(null);
        b.fishingCooldown = 0;
        cancelCatch = true;
        b.finishFishing();
        cancelCatch = false;
        check("catch_veto", !b.hasPendingCatch() && b.fishingCooldown >= 200, "no retry reroll loop");
        forceDiamond = cancelItems = true;
        b.finishFishing();
        cancelItems = false;
        check("spawn_veto_retains", b.hasPendingCatch(), "committed reward retained");
        n = new NBTTagCompound();
        b.writeEntityToNBT(n);
        copy.readEntityFromNBT(n);
        b.setDead();
        check("pending_nbt", copy.hasPendingCatch(), "no reroll after load");
        copy.ticksExisted = 20;
        copy.onLivingUpdate();
        forceDiamond = false;
        check("pending_delivered", !copy.hasPendingCatch() && diamonds() == 1, "one actual saved reward");
        int junk = 0;
        for (int i = 0; i < 2048; i++) if (ShoebillFishingLoot.roll(b.getRNG(), 0)
            .getItem() != Items.fish) junk++;
        check("loot_luck_zero", junk > 140 && junk < 300, "junk=" + junk);
        boolean onlyFish = true;
        for (int i = 0; i < 2048; i++) onlyFish &= ShoebillFishingLoot.roll(b.getRNG(), 10)
            .getItem() == Items.fish;
        check("loot_luck_ten", onlyFish, "actual OG context excludes treasure");
    }

    private int diamonds() {
        int count = 0;
        for (Object o : world.getEntitiesWithinAABB(EntityItem.class, arena())) {
            EntityItem e = (EntityItem) o;
            if (!e.isDead && e.getEntityItem()
                .getItem() == Items.diamond) count += e.getEntityItem().stackSize;
        }
        return count;
    }

    @SubscribeEvent
    public void food(ShoebillOfferingEvent e) {
        if (active && cancelFood && owned.contains(e.bird)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void fishing(ShoebillFishingEvent e) {
        if (active && owned.contains(e.bird)) {
            if (cancelCatch) e.setCanceled(true);
            if (forceDiamond) e.reward = new ItemStack(Items.diamond);
        }
    }

    @SubscribeEvent
    public void damage(LivingHurtEvent e) {
        if (active && cancelHurt && owned.contains(e.entityLiving)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (active && cancelItems
            && e.world == world
            && e.entity instanceof EntityItem
            && arena()
                .isVecInside(net.minecraft.util.Vec3.createVectorHelper(e.entity.posX, e.entity.posY, e.entity.posZ)))
            e.setCanceled(true);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            if (ticks <= 750) {
                if (fisher.fishIdle > 0 && firstIdle < 0) firstIdle = ticks;
                if (fisher.getAnimation() == fisher.ANIMATION_FISH && animationStart < 0) animationStart = ticks;
                if (!caught && fisher.fishingCooldown > 0) {
                    caught = true;
                    check(
                        "live_fishing_cadence",
                        firstIdle >= 0 && ticks - firstIdle == 90,
                        "first=" + firstIdle + " catch=" + ticks);
                    check("live_animation_start", animationStart - firstIdle == 50, "26th update");
                }
                approached |= approach.fishingCooldown > 0;
                if (ticks % 40 == 0) MobRewind.LOG.info(
                    "[ShoebillQA] FISH tick={} idle={} caught={} approach={} approachPos={},{},{} meal={}",
                    ticks,
                    fisher.fishIdle,
                    caught,
                    approached,
                    approach.posX,
                    approach.posY,
                    approach.posZ,
                    meal.isDead);
            }
            if (ticks == 750) {
                check("fishing_full_cycle", caught, "source cadence and catch");
                check("approach_full_ai", approached, "shore to water to catch");
                check("food_full_ai", meal.isDead, "approach and consume two");
                cleanup();
                fishHunter = bird(6.5, .5, false);
                reptileHunter = bird(-15.5, 15.5, false);
                fishPrey = new EntityBlobfish(world);
                fishPrey.setPosition(x + .5, 180, z + .5);
                fishPrey.setSlimed(true);
                RattlesnakeQaCommand.freeze(fishPrey);
                world.spawnEntityInWorld(fishPrey);
                owned.add(fishPrey);
                reptilePrey = new EntityCrocodile(world);
                reptilePrey.setGrowingAge(-24000);
                reptilePrey.setPosition(x - 11.5, 180, z + 15.5);
                RattlesnakeQaCommand.freeze(reptilePrey);
                world.spawnEntityInWorld(reptilePrey);
                owned.add(reptilePrey);
            }
            if (ticks > 750 && ticks <= 990) {
                fishChosen |= fishHunter.getAttackTarget() == fishPrey;
                reptileChosen |= reptileHunter.getAttackTarget() == reptilePrey;
            }
            if (ticks == 990) {
                check(
                    "fish_hunt_full_ai",
                    fishChosen && fishPrey.getHealth() < fishPrey.getMaxHealth(),
                    "selected/path/bite exact Blobfish");
                check(
                    "reptile_hunt_full_ai",
                    reptileChosen && reptilePrey.getHealth() < reptilePrey.getMaxHealth(),
                    "selected/path/bite baby Crocodile");
                cleanup();
                for (int dx = -6; dx <= 6; dx += 3) {
                    world.setBlock(x + dx, 180, z - 8, Blocks.stone, 0, 2);
                    if (dx % 2 == 0) world.setBlock(x + dx, 181, z - 8, Blocks.stone, 0, 2);
                }
                flier = bird(.5, -12.5, false);
                witness = bird(3.5, -12.5, true);
                flier.attackEntityFrom(DamageSource.causePlayerDamage(player), 1);
                check(
                    "live_alarm_group",
                    flier.revengeCooldown > 0 && flier.revengeCooldown == witness.revengeCooldown,
                    "real hit");
            }
            if (ticks > 990) {
                boolean flying = flier.isFlying();
                flew |= flying;
                if (flying && lastFlying) maxYawStep = Math
                    .max(maxYawStep, Math.abs(MathHelper.wrapAngleTo180_float(flier.rotationYaw - lastYaw)));
                lastYaw = flier.rotationYaw;
                lastFlying = flying;
                maxY = Math.max(maxY, flier.posY);
                maxSpeed = Math.max(
                    maxSpeed,
                    Math.sqrt(
                        flier.motionX * flier.motionX + flier.motionY * flier.motionY + flier.motionZ * flier.motionZ));
                if (ticks == 1050 && flying) {
                    NBTTagCompound n = new NBTTagCompound();
                    flier.writeToNBT(n);
                    flier.setDead();
                    world.removeEntity(flier);
                    EntityShoebill restored = new EntityShoebill(world);
                    restored.readFromNBT(n);
                    world.spawnEntityInWorld(restored);
                    owned.add(restored);
                    flier = restored;
                    reloaded = true;
                    lastFlying = false;
                    check("flight_save_reload", flier.isFlying(), "full entity NBT including motion and pose");
                }
                if (ticks % 20 == 0) MobRewind.LOG.info(
                    "[ShoebillQA] FLIGHT tick={} flying={} ground={} revenge={} pos={},{},{} maxYaw={} peakY={} speed={}",
                    ticks,
                    flying,
                    flier.onGround,
                    flier.revengeCooldown,
                    flier.posX,
                    flier.posY,
                    flier.posZ,
                    maxYawStep,
                    maxY,
                    maxSpeed);
            }
            if (ticks >= 1590) {
                check("flight_started", flew, "accepted hit");
                check("flight_reload_exercised", reloaded, "saved while flying");
                check("flight_landed", !flier.isFlying() && (flier.onGround || flier.isInWater()), "natural recovery");
                check("flight_yaw_bound", maxYawStep <= 10.01, "max=" + maxYawStep);
                check("flight_no_runaway", maxY < 225 && maxSpeed < 3, "height=" + maxY + " speed=" + maxSpeed);
                finish();
            }
        } catch (Throwable error) {
            fail(error);
        }
    }

    private AxisAlignedBB arena() {
        return AxisAlignedBB.getBoundingBox(x - 40, 170, z - 40, x + 40, 240, z + 40);
    }

    private void cleanup() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        if (world != null)
            for (Object o : world.getEntitiesWithinAABB(EntityItem.class, arena())) ((Entity) o).setDead();
    }

    private void finish() {
        active = cancelFood = cancelHurt = cancelItems = cancelCatch = forceDiamond = false;
        cleanup();
        lease.close();
        MobConfig.debugShoebill = oldDebug;
        MobRewind.LOG.info("[ShoebillQA] SUMMARY passed={} failed={}", passed, failed);
    }

    private void fail(Throwable e) {
        failed++;
        MobRewind.LOG.error("[ShoebillQA] EXCEPTION", e);
        finish();
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[ShoebillQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }
}

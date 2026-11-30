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
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.seal.SealOfferingEvent;
import industries.angelic.mobrewind.api.seal.SealRegistry;
import industries.angelic.mobrewind.common.entity.ai.SealPathNavigator;
import industries.angelic.mobrewind.common.item.ModItems;

/** Opt-in disposable shore, deterministic transaction checks, then a live full-selector treasure cycle. */
public final class SealQaCommand extends CommandBase {

    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private FakePlayer player;
    private int x, z, ticks, passed, failed, firstDig, rewardTick;
    private boolean active, cancelOffering, cancelHurt, cancelItem, entered, left, surfaced, delivered;
    private EntitySeal diver, stranded, leaver, breather;
    private float lastYaw, maxYaw;
    private EntitySeal parentA, parentB;
    private EntityItem breedingFood;
    private boolean bred;
    private double returnPeak;

    public String getCommandName() {
        return "mobrewind_sealqa";
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_sealqa <start|status|cleanup>";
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
            x = world.getSpawnPoint().posX + 4100;
            z = world.getSpawnPoint().posZ + 4100;
            ticks = passed = failed = 0;
            active = true;
            try {
                lease.around(world, x, z);
                for (int dx = -18; dx <= 25; dx++) for (int dz = -18; dz <= 18; dz++) for (int y = 163; y <= 184; y++) {
                    boolean tank = dx >= -12 && dx <= 12 && Math.abs(dz) <= 12 && y >= 165 && y <= 170;
                    boolean wall = Math.abs(dx) == 13 && Math.abs(dz) <= 13 || Math.abs(dz) == 13 && Math.abs(dx) <= 13;
                    world.setBlock(
                        x + dx,
                        y,
                        z + dz,
                        tank ? Blocks.water
                            : y <= 163 ? Blocks.stone
                                : y == 164 ? Blocks.sand
                                    : wall && y <= 170 || dx >= 14 && y <= 170 ? Blocks.stone : Blocks.air,
                        0,
                        2);
                }
                // Wide non-colliding exit at the water surface; stable one-block bank, not falling sand.
                for (int dz = -10; dz <= 10; dz++) world.setBlock(x + 13, 170, z + dz, Blocks.water, 0, 2);
                cleanupEntities();
                player = new FakePlayer(
                    world,
                    new GameProfile(UUID.fromString("270a32f1-7cd6-43c0-aa0f-644df5e325ef"), "SealQaPlayer"));
                player.setPosition(x + 16.5, 171, z + .5);
                immediate();
                cleanupEntities();
                diver = seal(.5, 165, .5, false);
                diver.feederUUID = player.getUniqueID();
                diver.setAir(4800);
                // The real random table is tested separately; fixed seed chooses an available reward without provider
                // substitution.
                diver.getRNG()
                    .setSeed(12);
                stranded = seal(17.5, 171, -7.5, true);
                stranded.feederUUID = UUID.randomUUID();
                stranded.rotationYaw = stranded.renderYawOffset = stranded.rotationYawHead = -90;
                check(
                    "enter_path",
                    stranded.getNavigator()
                        .tryMoveToXYZ(x + 10.5, 170, z - 7.5, 1),
                    "facing away");
                leaver = seal(9.5, 169, 7.5, true);
                leaver.feederUUID = UUID.randomUUID();
                check(
                    "exit_path",
                    leaver.getNavigator()
                        .tryMoveToXYZ(x + 16.5, 171, z + 7.5, 1),
                    "one-block shore");
                breather = seal(-6.5, 165, -6.5, false);
                breather.setAir(100);
                parentA = seal(20.5, 171, -10.5, false);
                parentB = seal(22.5, 171, -10.5, false);
                player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(ModItems.LOBSTER_TAIL, 4);
                check(
                    "feed_breeding",
                    parentA.interact(player) && parentB.interact(player)
                        && player.getHeldItem().stackSize == 2
                        && parentA.isInLove()
                        && parentB.isInLove(),
                    "tails/survival");
                player.inventory.mainInventory[player.inventory.currentItem] = null;
                breedingFood = fish(parentA, new ItemStack(Items.fish, 2));
                bred = false;
                returnPeak = 165;
                entered = left = surfaced = delivered = false;
                firstDig = rewardTick = -1;
                lastYaw = stranded.rotationYaw;
                maxYaw = 0;
                MobRewind.LOG.info("[SealQA] LIVE_START 1200ticks");
            } catch (Throwable e) {
                fail(e);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[SealQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private EntitySeal seal(double dx, int y, double dz, boolean frozen) {
        EntitySeal seal = new EntitySeal(world) {

            @Override
            public EntityPlayer feeder() {
                return feederUUID != null && feederUUID.equals(player.getUniqueID()) ? player : null;
            }

            @Override
            protected EntityPlayer resolveThrower(EntityItem item) {
                return player;
            }

            @Override
            public void commitReward() {
                // Fix only this fixture's roll, not the production table or any registered provider.
                getRNG().setSeed(1);
                super.commitReward();
            }
        };
        seal.setLocationAndAngles(x + dx, y, z + dz, 0, 0);
        seal.func_110163_bv();
        seal.setCustomNameTag("SealTraceQA");
        if (frozen) RattlesnakeQaCommand.freeze(seal);
        check("spawn", world.spawnEntityInWorld(seal), "fixture");
        owned.add(seal);
        return seal;
    }

    private EntityItem fish(EntitySeal seal, ItemStack stack) {
        EntityItem item = new EntityItem(world, seal.posX, seal.posY, seal.posZ, stack);
        item.delayBeforeCanPickup = 0;
        world.spawnEntityInWorld(item);
        owned.add(item);
        return item;
    }

    private void immediate() {
        EntitySeal seal = seal(.5, 166, .5, true);
        check(
            "attributes",
            seal.getMaxHealth() == 10 && seal.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getBaseValue() == (double) .18F
                && seal.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue() == 2
                && seal.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue() == 16,
            "10/.18F/2/16");
        check("dimensions", Math.abs(seal.width - 1.45) < 1E-5 && Math.abs(seal.height - .9) < 1E-5, "1.45/.9");
        double sx = seal.posX, sz = seal.posZ;
        seal.setGrowingAge(-24000);
        check(
            "baby_center",
            seal.posX == sx && seal.posZ == sz && Math.abs(seal.width - .725) < 1E-5,
            ".5 scale center");
        check("baby_water", seal.handleWaterMovement(), "non-inverted water AABB");
        player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(ModItems.LOBSTER_TAIL, 2);
        MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.EntityInteractEvent(player, seal));
        check(
            "baby_tail_growth",
            seal.getGrowingAge() == -21600 && player.getHeldItem().stackSize == 1,
            "shared modern growth handler");
        player.inventory.mainInventory[player.inventory.currentItem] = null;
        EntitySeal natural = new EntitySeal(world);
        natural.setPosition(x + 23.5, 171, z + 4.5);
        net.minecraft.entity.IEntityLivingData group = natural.onSpawnWithEgg(null);
        EntitySeal groupMate = new EntitySeal(world);
        groupMate.setPosition(x + 24.5, 171, z + 4.5);
        groupMate.onSpawnWithEgg(group);
        check(
            "natural_group",
            natural.getVariant() == groupMate.getVariant() && natural.getAir() == 4800 && groupMate.getAir() == 4800,
            "shared variant/air");
        seal.setGrowingAge(0);
        check(
            "breed_tails",
            seal.isBreedingItem(new ItemStack(ModItems.LOBSTER_TAIL))
                && seal.isBreedingItem(new ItemStack(ModItems.COOKED_LOBSTER_TAIL))
                && !seal.isBreedingItem(new ItemStack(Items.fish)),
            "raw/cooked tails,notfish");
        for (int i = 0; i < 4; i++)
            check("fish_offering_" + i, SealRegistry.isOffering(new ItemStack(Items.fish, 1, i)), "source tag");
        for (int i = 0; i < 2; i++) check(
            "cooked_offering_" + i,
            SealRegistry.isOffering(new ItemStack(Items.cooked_fished, 1, i)),
            "source tag");
        check("invalid_fish_metadata", !SealRegistry.isOffering(new ItemStack(Items.fish, 1, 10)), "range");
        seal.setHealth(2);
        EntityItem fish = fish(seal, new ItemStack(Items.fish, 5));
        fish.setPosition(seal.posX + 1.5, seal.posY, seal.posZ);
        check(
            "pickup_radius",
            !seal.consumeOffering(fish) && fish.getEntityItem().stackSize == 5,
            "source distanceSquared<2");
        fish.setPosition(seal.posX, seal.posY, seal.posZ);
        cancelOffering = true;
        check(
            "offering_cancel",
            !seal.consumeOffering(fish) && fish.getEntityItem().stackSize == 5 && seal.getHealth() == 2,
            "atomic");
        cancelOffering = false;
        check(
            "offering_one",
            seal.consumeOffering(fish) && fish.getEntityItem().stackSize == 4
                && seal.getHealth() == 10
                && seal.fishFeedings == 1,
            "one/heal10");
        seal.consumeOffering(fish);
        seal.consumeOffering(fish);
        check(
            "third_owner",
            seal.fishFeedings == 0 && player.getUniqueID()
                .equals(seal.feederUUID) && fish.getEntityItem().stackSize == 2,
            "three");
        check(
            "pending_not_overwritten",
            !seal.consumeOffering(fish) && fish.getEntityItem().stackSize == 2,
            "transaction");
        seal.setArctic(true);
        seal.setVariant(1);
        seal.setBasking(true);
        NBTTagCompound save = new NBTTagCompound();
        seal.writeEntityToNBT(save);
        EntitySeal restored = seal(20.5, 171, .5, true);
        restored.readEntityFromNBT(save);
        check(
            "nbt_fields",
            restored.isArctic() && restored.getVariant() == 1
                && restored.isBasking()
                && player.getUniqueID()
                    .equals(restored.feederUUID),
            "arctic/bask/variant/owner");
        NBTTagCompound broken = new NBTTagCompound();
        broken.setInteger("Variant", 999);
        broken.setInteger("FishFeedings", -10);
        broken.setString("FeederUUID", "bad");
        restored.readEntityFromNBT(broken);
        check(
            "nbt_validation",
            restored.getVariant() == 1 && restored.fishFeedings == 0
                && restored.feederUUID == null
                && restored.shouldEnterWater(),
            "bounds/defaults");
        seal.setPosition(x + .5, 166, z + .5);
        seal.handleWaterMovement();
        seal.setAir(4800);
        seal.onEntityUpdate();
        check("wet_air", seal.getAir() == 4799, "4800->4799");
        seal.setPosition(x + 20.5, 171, z + .5);
        seal.handleWaterMovement();
        seal.onEntityUpdate();
        check("dry_air", seal.getAir() == 4800, "refill");
        seal.feederUUID = null;
        seal.setHealth(10);
        seal.revengeCooldown = 0;
        seal.setBasking(true);
        cancelHurt = true;
        seal.hurtResistantTime = 0;
        seal.attackEntityFrom(DamageSource.generic, 1);
        cancelHurt = false;
        check(
            "hurt_cancel",
            seal.getHealth() == 10 && seal.revengeCooldown == 0 && seal.isBasking(),
            "actual accepted damage gate");
        seal.hurtResistantTime = 0;
        seal.attackEntityFrom(DamageSource.generic, 1);
        check(
            "hurt_herd",
            seal.revengeCooldown >= 100 && seal.revengeCooldown <= 249
                && !seal.isBasking()
                && restored.revengeCooldown == seal.revengeCooldown,
            "range15");
        seal.revengeCooldown = 0;
        seal.setRevengeTarget(null);
        seal.setCustomNameTag("He Was a brave seal");
        check("tears", seal.isTearsEasterEgg(), "name");
        seal.setCustomNameTag("SealTraceQA");
        seal.setPosition(x + 16.5, 171, z + 1.5);
        seal.feederUUID = player.getUniqueID();
        // Stable saved selection models unload between choosing and materializing a gift.
        seal.writeEntityToNBT(save);
        save.setString("SealReward", "minecraft:sand");
        save.setInteger("SealRewardCount", 7);
        save.setFloat("SealRewardDamage", -1);
        seal.readEntityFromNBT(save);
        seal.ticksExisted = 40;
        seal.onLivingUpdate();
        check(
            "saved_reward_resolves",
            seal.getHeldItem() != null && seal.getHeldItem().stackSize == 7,
            "committed once");
        cancelItem = true;
        check(
            "delivery_cancel",
            !seal.deliverReward(player) && seal.getHeldItem() != null,
            "spawn cancellation retains");
        cancelItem = false;
        check(
            "delivery_once",
            seal.deliverReward(player) && seal.getHeldItem() == null
                && !seal.hasPendingReward()
                && !seal.deliverReward(player),
            "one release");
        seal.writeEntityToNBT(save);
        save.setString("SealReward", "test:unavailable");
        save.setInteger("SealRewardCount", 2);
        save.setString(
            "FeederUUID",
            player.getUniqueID()
                .toString());
        seal.readEntityFromNBT(save);
        seal.ticksExisted = 80;
        seal.onLivingUpdate();
        check(
            "missing_provider_retains",
            seal.getHeldItem() == null && seal.pendingRewardKey()
                .equals("test:unavailable"),
            "no reweight/reroll");
        seal.commitReward();
        check(
            "committed_not_rerolled",
            seal.pendingRewardKey()
                .equals("test:unavailable"),
            "repeat threshold safe");
        // The seal paths on Behavioral now; the navigator it had stays the platypus's.
        SealPathNavigator nav = new SealPathNavigator(seal, world);
        check("no_ocean_air_nodes", !nav.clearWater(x, 171, z), "not a leaping Toad");
        check("shore_air_node", nav.clearWater(x + 13, 171, z), "adjacent bank permits exit");
        world.setBlock(x + 22, 171, z, Blocks.lava, 0, 2);
        check("lava_not_pathable", !nav.clearWater(x + 22, 171, z), "water only");
        world.setBlockToAir(x + 22, 171, z);
        check(
            "EFR_prismarine",
            SealRegistry.reward("minecraft:prismarine_shard") != null
                && SealRegistry.reward("minecraft:prismarine_crystals") != null,
            "installed enum providers");
        check(
            "EFR_wet_sponge",
            SealRegistry.reward("minecraft:wet_sponge") != null && SealRegistry.reward("minecraft:wet_sponge")
                .getItemDamage() == 1,
            "wet metadata");
        check("Orca_prey", industries.angelic.mobrewind.api.orca.OrcaPreyRegistry.isPrey(seal), "food web");
    }

    @SubscribeEvent
    public void offering(SealOfferingEvent e) {
        if (cancelOffering && owned.contains(e.entityLiving)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (cancelHurt && owned.contains(e.entityLiving)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (cancelItem && e.world == world && e.entity instanceof EntityItem) e.setCanceled(true);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!active || event.phase != TickEvent.Phase.END || diver == null) return;
        try {
            ticks++;
            if (ticks == 40) check(
                "breeding_over_dropped_food",
                !breedingFood.isDead && breedingFood.getEntityItem().stackSize == 2,
                "food goal gated while in love");
            if (!bred) for (Object raw : world.getEntitiesWithinAABB(
                EntitySeal.class,
                AxisAlignedBB.getBoundingBox(x + 17, 169, z - 14, x + 26, 178, z - 7))) {
                    EntitySeal child = (EntitySeal) raw;
                    if (child.isChild() && !owned.contains(child)) {
                        bred = true;
                        owned.add(child);
                    }
                }
            if (rewardTick >= 0 && diver.posX < x + 10) returnPeak = Math.max(returnPeak, diver.posY);
            entered |= stranded.isInWater();
            left |= !leaver.isInWater() && leaver.posX > x + 14;
            surfaced |= breather.getAir() == 4800;
            float step = Math.abs(MathHelper.wrapAngleTo180_float(stranded.rotationYaw - lastYaw));
            maxYaw = Math.max(maxYaw, step);
            lastYaw = stranded.rotationYaw;
            if (diver.isDigging() && firstDig < 0) firstDig = ticks;
            if ((diver.getHeldItem() != null || !diver.pendingRewardKey()
                .isEmpty()) && rewardTick < 0) rewardTick = ticks;
            if (rewardTick >= 0 && !diver.hasPendingReward() && diver.getHeldItem() == null) delivered = true;
            if (ticks % 20 == 0) MobRewind.LOG.info(
                "[SealQA] LIVE tick={} enter={} exit={} air={} firstDig={} reward={} delivered={} diver={},{},{}",
                ticks,
                entered,
                left,
                breather.getAir(),
                firstDig,
                rewardTick,
                delivered,
                diver.posX,
                diver.posY,
                diver.posZ);
            if (ticks >= 1200 || ticks >= 600 && delivered && entered && left && surfaced) {
                check(
                    "enter_water_facing_away",
                    entered && stranded.isEntityAlive(),
                    "pos=" + stranded.posX + "," + stranded.posY);
                check("exit_water", left && leaver.isEntityAlive(), "pos=" + leaver.posX + "," + leaver.posY);
                check("surface_for_air", surfaced && breather.isEntityAlive(), "air=" + breather.getAir());
                check("intent_yaw_rate", maxYaw <= 10.01, "max=" + maxYaw);
                check(
                    "dig_timing",
                    firstDig >= 0 && rewardTick - firstDig >= 195 && rewardTick - firstDig <= 205,
                    "first=" + firstDig + " reward=" + rewardTick);
                check(
                    "return_full_ai",
                    delivered,
                    "key=" + diver.pendingRewardKey() + " distance=" + diver.getDistanceToEntity(player));
                check(
                    "body_pitch",
                    Float.isFinite(diver.getBodyPitch()) && Math.abs(diver.getBodyPitch()) <= 45,
                    "bounded");
                check("breed_full_ai", bred, "child spawned");
                check("no_surface_hopping", returnPeak < 171, "open-ocean return peak=" + returnPeak);
                finish();
            }
        } catch (Throwable e) {
            fail(e);
        }
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[SealQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void cleanupEntities() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        if (world != null) for (Object e : world.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(x - 18, 163, z - 18, x + 26, 185, z + 19))) ((Entity) e).setDead();
    }

    private void finish() {
        active = cancelOffering = cancelHurt = cancelItem = false;
        diver = stranded = leaver = breather = null;
        cleanupEntities();
        lease.close();
        MobRewind.LOG.info("[SealQA] SUMMARY passed={} failed={}", passed, failed);
    }

    private void fail(Throwable e) {
        failed++;
        MobRewind.LOG.error("[SealQA] EXCEPTION", e);
        finish();
    }
}

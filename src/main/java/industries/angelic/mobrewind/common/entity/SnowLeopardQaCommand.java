package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityMooshroom;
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
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.behavioral.compat.alexsmobs.goal.CreatureAITargetItems;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.snowleopard.SnowLeopardOfferingEvent;
import industries.angelic.mobrewind.api.snowleopard.SnowLeopardRegistry;
import industries.angelic.mobrewind.common.entity.ai.SnowLeopardAIMelee;
import industries.angelic.mobrewind.common.item.ModItems;

/** Production-method checks followed by actual ticking AI in a leased, isolated arena. */
public final class SnowLeopardQaCommand extends CommandBase {

    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private FakePlayer player;
    private int x, z, ticks, passed, failed, looting = -1;
    private boolean active, cancelHurt, cancelFood, mutateFood, stalked, pounced, bred, clawed;
    private EntityLivingBase vetoVictim, lootVictim;
    private EntitySnowLeopard hunter, food, rest, falling, breederA, breederB;
    private EntityCow prey;
    private EntitySnowLeopard naturalHunter;
    private EntityCow naturalPrey;
    private boolean acquiredPrey;
    private double maxCreeperDistance;
    private EntitySnowLeopard stepper;
    private boolean reachedStep, cancelContainer;
    private EntityItem meal;
    private EntityCreeper creeper;
    private float lastYaw, maxYaw;
    private double maxY;
    private int firstHit = -1;

    public String getCommandName() {
        return "mobrewind_snowleopardqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_snowleopardqa <start|status|cleanup>";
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
            if (active) throw new CommandException("QA already active");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = ((world.getSpawnPoint().posX + 5000) >> 4) * 16 + 8;
            z = ((world.getSpawnPoint().posZ + 5000) >> 4) * 16 + 8;
            ticks = passed = failed = 0;
            stalked = pounced = bred = clawed = false;
            maxYaw = 0;
            maxY = 180;
            firstHit = -1;
            active = true;
            try {
                lease.around(world, x, z);
                for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++)
                    world.theChunkProviderServer.loadChunk((x >> 4) + dx, (z >> 4) + dz);
                for (int dx = -31; dx <= 31; dx++) for (int dz = -31; dz <= 31; dz++) for (int y = 179; y <= 202; y++)
                    world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.stone : Blocks.air, 0, 2);
                player = new FakePlayer(
                    world,
                    new GameProfile(UUID.fromString("a414568b-27c9-4c53-bb8f-e01acf547c24"), "SnowLeopardQaPlayer"));
                player.setPosition(x + .5, 180, z + .5);
                immediate();
                cleanup();
                setupLive();
                MobRewind.LOG.info("[SnowLeopardQA] LIVE_START");
            } catch (Throwable t) {
                fail(t);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[SnowLeopardQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double dz) {
        e.setPosition(x + dx, 180, z + dz);
        if (e instanceof net.minecraft.entity.EntityLiving) ((net.minecraft.entity.EntityLiving) e).func_110163_bv();
        world.spawnEntityInWorld(e);
        owned.add(e);
        return e;
    }

    private EntitySnowLeopard cat(double dx, double dz, boolean frozen) {
        EntitySnowLeopard c = add(new EntitySnowLeopard(world), dx, dz);
        c.setCustomNameTag("SnowLeopardTraceQA");
        if (frozen) RattlesnakeQaCommand.freeze(c);
        return c;
    }

    private EntityCow cow(double dx, double dz) {
        EntityCow c = add(new EntityCow(world), dx, dz);
        c.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(20);
        c.setHealth(20);
        RattlesnakeQaCommand.freeze(c);
        return c;
    }

    private EntityItem item(ItemStack s, double dx, double dz) {
        return add(new EntityItem(world, 0, 0, 0, s), dx, dz);
    }

    private void reset(EntityLivingBase v) {
        v.hurtResistantTime = 0;
        v.hurtTime = 0;
        v.setHealth(v.getMaxHealth());
        v.setAbsorptionAmount(0);
        v.motionX = v.motionY = v.motionZ = 0;
    }

    private void claw(EntitySnowLeopard c, EntityLivingBase v) {
        c.setAnimation(c.NO_ANIMATION);
        c.setAttackTarget(v);
        c.attackEntityAsMob(v);
        c.setAnimationTick(7);
        c.onLivingUpdate();
    }

    private boolean strike(EntitySnowLeopard c, EntityLivingBase v, boolean leap) throws Exception {
        java.lang.reflect.Method m = EntitySnowLeopard.class
            .getDeclaredMethod("strike", EntityLivingBase.class, boolean.class);
        m.setAccessible(true);
        return (Boolean) m.invoke(c, v, leap);
    }

    private void immediate() throws Exception {
        EntitySnowLeopard c = cat(.5, .5, true);
        EntityCow v = cow(2, .5);
        check(
            "attributes",
            c.getMaxHealth() == 30 && c.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getBaseValue() == 6
                && c.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue() == 64,
            "30/6/64");
        check(
            "size_step",
            Math.abs(c.width - 1.2) < .001 && Math.abs(c.height - 1.3) < .001 && c.stepHeight == 2,
            "1.2/1.3/2");
        c.setGrowingAge(-24000);
        check("baby_size", Math.abs(c.width - .6) < .001 && Math.abs(c.height - .65) < .001, "half collider");
        check("baby_no_claw", !c.attackEntityAsMob(v), "wild baby");
        c.setGrowingAge(0);
        check(
            "ribs_breeding",
            c.isBreedingItem(new ItemStack(ModItems.MOOSE_RIBS))
                && c.isBreedingItem(new ItemStack(ModItems.COOKED_MOOSE_RIBS))
                && !c.isBreedingItem(new ItemStack(Items.beef)),
            "exact ribs");
        for (net.minecraft.item.Item meat : new net.minecraft.item.Item[] { Items.beef, Items.cooked_beef,
            Items.porkchop, Items.cooked_porkchop, Items.chicken, Items.rotten_flesh })
            check("meat_" + meat.getUnlocalizedName(), c.canTargetItem(new ItemStack(meat)), "source meat flag");
        check(
            "non_meat",
            !c.canTargetItem(new ItemStack(Items.fish)) && !c.canTargetItem(new ItemStack(Items.apple)),
            "fish/apple excluded");
        check(
            "native_prey",
            SnowLeopardRegistry.isPrey(v) && !SnowLeopardRegistry.isPrey(new EntityMooshroom(world))
                && !SnowLeopardRegistry.isPrey(player),
            "cow only, not mooshroom/player");
        EntityHorse horse = new EntityHorse(world);
        horse.setHorseType(2);
        check("mule_prey", SnowLeopardRegistry.isPrey(horse), "type2");
        horse.setHorseType(3);
        check("undead_horse_excluded", !SnowLeopardRegistry.isPrey(horse), "type3");
        check(
            "habitat",
            SnowLeopardRegistry.isHabitat(BiomeGenBase.icePlains) && !SnowLeopardRegistry.isHabitat(BiomeGenBase.hell)
                && !SnowLeopardRegistry.isHabitat(BiomeGenBase.plains),
            "snowy overworld");
        c.setSlSneaking(true);
        c.onLivingUpdate();
        check(
            "sneak_speed",
            Math.abs(
                c.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue() - .25)
                < 1E-6,
            ".25");
        c.setSlSneaking(false);
        c.onLivingUpdate();
        check(
            "normal_speed",
            Math.abs(
                c.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getBaseValue() - .35)
                < 1E-6,
            ".35");
        c.setSleeping(true);
        NBTTagCompound n = new NBTTagCompound();
        c.writeEntityToNBT(n);
        EntitySnowLeopard copy = cat(8, .5, true);
        copy.readEntityFromNBT(n);
        check(
            "rest_reload",
            copy.isSleeping() && !copy.isTackling() && !copy.isSLSneaking() && copy.getAnimation() == copy.NO_ANIMATION,
            "persist rest, clear transient combat");
        copy.setDead();
        c.wake();
        c.setPosition(x + .5, 180, z + .5);
        v.setPosition(x + 2, 180, z + .5);
        c.setAttackTarget(v);
        check("claw_requested", c.attackEntityAsMob(v), "animation starts");
        c.setAnimationTick(6);
        c.onLivingUpdate();
        check("no_early_frame", v.getHealth() == 20, "frame6");
        c.onLivingUpdate();
        check("frame7_damage", v.getHealth() == 14, "six damage");
        float hp = v.getHealth();
        v.hurtResistantTime = 0;
        c.setAnimationTick(7);
        c.onLivingUpdate();
        check("single_hit_token", v.getHealth() == hp, "no repeat frame");
        reset(v);
        c.setPosition(x + .5, 180, z + .5);
        v.setPosition(x + 2, 180, z + .5);
        cancelHurt = true;
        vetoVictim = v;
        claw(c, v);
        check(
            "canceled_claw",
            v.getHealth() == 20 && v.motionX == 0 && v.motionY == 0 && v.motionZ == 0,
            "no damage or shove");
        cancelHurt = false;
        reset(v);
        c.setPosition(x + .5, 180, z + .5);
        v.setPosition(x + 2, 180, z + .5);
        c.setAnimation(c.NO_ANIMATION);
        c.setAttackTarget(v);
        c.attackEntityAsMob(v);
        c.setAttackTarget(null);
        c.setAnimationTick(7);
        c.onLivingUpdate();
        check("stale_victim", v.getHealth() == 20, "changed target cannot hit");
        c.setPosition(x + .5, 180, z + .5);
        v.setPosition(x + 2, 180, z + .5);
        c.setAttackTarget(v);
        world.setBlock(x + 1, 180, z, Blocks.stone);
        world.setBlock(x + 1, 181, z, Blocks.stone);
        check("wall_blocks_contact", !strike(c, v, false) && !strike(c, v, true), "claw and pounce sight");
        world.setBlockToAir(x + 1, 180, z);
        world.setBlockToAir(x + 1, 181, z);
        reset(v);
        check("pounce_damage", strike(c, v, true) && v.getHealth() == 5, "15 damage");
        reset(v);
        cancelHurt = true;
        check(
            "canceled_pounce",
            !strike(c, v, true) && v.getHealth() == 20 && v.motionX == 0 && v.motionY == 0 && v.motionZ == 0,
            "accepted-only");
        cancelHurt = false;
        c.setPosition(x + .5, 180, z + .5);
        v.setPosition(x + 8, 180, z + .5);
        c.motionX = .1;
        c.motionZ = .2;
        c.onGround = true;
        check(
            "leap_impulse",
            c.beginLeap(v) && Math.abs(c.motionX - .98) < 1E-6
                && Math.abs(c.motionZ - .16) < 1E-6
                && Math.abs(c.motionY - .6) < 1E-6,
            ".9 normalized + old*.8/.6Y");
        c.endLeap();
        c.setAttackTarget(null);
        c.motionX = c.motionY = c.motionZ = 0;
        c.setAnimation(c.NO_ANIMATION);
        EntityItem offering = item(new ItemStack(Items.beef, 3), .5, .5);
        c.setHealth(10);
        cancelFood = true;
        check(
            "offering_veto",
            !c.consumeOffering(offering) && offering.getEntityItem().stackSize == 3 && c.getHealth() == 10,
            "event blocks consumption");
        cancelFood = false;
        mutateFood = true;
        check("offering_mutation", !c.consumeOffering(offering) && c.getHealth() == 10, "event changed stack");
        mutateFood = false;
        offering.setEntityItemStack(new ItemStack(Items.beef, 3));
        check(
            "food_heals_five",
            c.consumeOffering(offering) && c.getHealth() == 15 && offering.getEntityItem().stackSize == 2,
            "one consumed");
        c.setHealth(30);
        check(
            "full_health_eats",
            c.consumeOffering(offering) && offering.getEntityItem().stackSize == 1,
            "source parity");
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, new ItemStack(ModItems.MOOSE_RIBS, 2));
        check("wild_hand_breeding", c.interact(player) && c.isInLove(), "does not require tame");
        check(
            "love_blocks_food",
            !c.consumeOffering(offering) && offering.getEntityItem().stackSize == 1,
            "breeding priority");
        c.resetInLove();
        net.minecraft.item.Item bowlFood = new net.minecraft.item.ItemFood(2, .1F, true).setContainerItem(Items.bowl);
        EntityItem bowlMeal = item(new ItemStack(bowlFood, 2), .5, .5);
        cancelContainer = true;
        check(
            "container_veto",
            !c.consumeOffering(bowlMeal) && bowlMeal.getEntityItem().stackSize == 2,
            "no loss when returned container is rejected");
        cancelContainer = false;
        check(
            "container_commit",
            c.consumeOffering(bowlMeal) && bowlMeal.getEntityItem().stackSize == 1,
            "one food and one returned bowl");
        int bowls = 0;
        for (Object o : world.getEntitiesWithinAABB(EntityItem.class, c.boundingBox.expand(2, 2, 2))) {
            EntityItem it = (EntityItem) o;
            if (!it.isDead && it.getEntityItem()
                .getItem() == Items.bowl) {
                bowls += it.getEntityItem().stackSize;
                owned.add(it);
            }
        }
        check("single_container", bowls == 1, "count=" + bowls);
        c.setAttackTarget(v);
        c.setPosition(x + .25, 180, z + .5);
        v.setPosition(x + .75, 180, z + .5);
        world.setBlock(x, 181, z, Blocks.stone);
        check("embedded_eye_contact", !strike(c, v, false) && !strike(c, v, true), "same voxel ray cannot tunnel");
        world.setBlockToAir(x, 181, z);
        c.setAttackTarget(null);
        reset(v);
        v.setAbsorptionAmount(10);
        c.setPosition(x + .5, 180, z + .5);
        v.setPosition(x + 2, 180, z + .5);
        c.setAttackTarget(v);
        check(
            "absorption_accepts_hit",
            strike(c, v, false) && v.getHealth() == 20 && v.getAbsorptionAmount() == 4,
            "six absorbed damage is accepted");
        c.setAttackTarget(null);
        EntitySnowLeopard baby = cat(12, 8, true), adult = cat(14, 8, true);
        baby.setGrowingAge(-24000);
        EntityCow attacker = cow(16, 8);
        baby.attackEntityFrom(DamageSource.causeMobDamage(attacker), 1);
        check(
            "baby_alarm",
            adult.getAttackTarget() == attacker && baby.getAttackTarget() == null,
            "adult responds, baby cannot attack");
        EntityCow killed = cow(20, 8);
        lootVictim = killed;
        looting = -1;
        killed.attackEntityFrom(DamageSource.causeMobDamage(c), 100);
        check("actual_death_looting", looting == 2, "native death event looting=" + looting);
        killed = cow(22, 8);
        lootVictim = killed;
        looting = -1;
        killed.attackEntityFrom(DamageSource.generic, 100);
        check("other_killer_looting", looting == 0, "native generic death=" + looting);
        lootVictim = null;
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) {
            check(
                "efr_rabbit",
                SnowLeopardRegistry.isPrey(new ganymedes01.etfuturum.entities.EntityRabbit(world)),
                "installed provider");
            if (ganymedes01.etfuturum.ModBlocks.STONE.isEnabled()) {
                world.setBlock(x + 25, 179, z, ganymedes01.etfuturum.ModBlocks.STONE.get(), 1, 2);
                check("efr_granite_base", SnowLeopardRegistry.isSpawnBase(world, x + 25, 179, z), "unpolished");
                world.setBlockMetadataWithNotify(x + 25, 179, z, 2, 2);
                check(
                    "efr_polished_excluded",
                    !SnowLeopardRegistry.isSpawnBase(world, x + 25, 179, z),
                    "polished granite");
                world.setBlock(x + 25, 179, z, Blocks.stone);
            }
        }
    }

    private void setupLive() {
        acquiredPrey = false;
        maxCreeperDistance = 0;
        naturalHunter = cat(-25, -23, false);
        naturalPrey = cow(-22, -23);
        naturalPrey.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        naturalPrey.setHealth(200);
        reachedStep = false;
        for (int dx = -8; dx <= -2; dx++) for (int dz = 23; dz <= 28; dz++)
            for (int by = 180; by <= 181; by++) world.setBlock(x + dx, by, z + dz, Blocks.stone, 0, 2);
        stepper = cat(-13, 25, true);
        stepper.getNavigator()
            .tryMoveToXYZ(x - 5.5, 182, z + 25.5, 1);
        hunter = cat(-17, -12, true);
        // Only its melee, on Behavioral as its own brain runs it.
        Hosts.setNoAI(hunter, false);
        Hosts.drive(
            hunter,
            Behavior.builder(
                Nodes.parallel(
                    "ai",
                    ModernGoals.<EntitySnowLeopard>goalSelector()
                        .add(3, "melee", p -> new SnowLeopardAIMelee(p, NavProfile.MODERN_WALKER))
                        .build(),
                    ModernGoals.controls(EntitySnowLeopard::isResting)))
                .walk(WalkProfile.NATURAL)
                .build());
        prey = cow(-5, -12);
        prey.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        prey.setHealth(200);
        hunter.setAttackTarget(prey);
        hunter.getRNG()
            .setSeed(23);
        lastYaw = hunter.rotationYaw;
        food = cat(-18, 15, true);
        // Only its going for meat.
        Hosts.setNoAI(food, false);
        Hosts.drive(
            food,
            Behavior.builder(
                Nodes.parallel(
                    "ai",
                    ModernGoals.<EntitySnowLeopard>targetSelector()
                        .add(
                            3,
                            "targetItems",
                            p -> ModernGoals.onlyWhen(
                                EntitySnowLeopard::wantsFood,
                                new CreatureAITargetItems<>(p, NavProfile.MODERN_WALKER, false, 30)))
                        .build(),
                    ModernGoals.controls(EntitySnowLeopard::isResting)))
                .walk(WalkProfile.NATURAL)
                .build());
        food.setHealth(1);
        meal = item(new ItemStack(Items.beef, 2), -12, 15);
        meal.ticksExisted = 40;
        rest = cat(1, 19, true);
        rest.setSleeping(true);
        NBTTagCompound n = new NBTTagCompound();
        rest.writeEntityToNBT(n);
        n.setInteger("MaxRestTime", 20);
        rest.readEntityFromNBT(n);
        falling = cat(18, 19, true);
        falling.setPosition(x + 18, 200, z + 19);
        breederA = cat(13, 4, false);
        breederB = cat(16, 4, false);
        breederA.targetTasks.taskEntries.clear();
        breederB.targetTasks.taskEntries.clear();
        player.inventory.setInventorySlotContents(0, new ItemStack(ModItems.MOOSE_RIBS, 2));
        breederA.interact(player);
        breederB.interact(player);
        item(new ItemStack(Items.beef, 20), 14, 4).ticksExisted = 40;
        EntitySnowLeopard scare = cat(13, -20, true);
        scare.setSitting(true);
        creeper = add(new EntityCreeper(world), 16, -20);
        creeper.targetTasks.taskEntries.clear();
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && cancelHurt && e.entityLiving == vetoVictim) e.setCanceled(true);
    }

    @SubscribeEvent
    public void offering(SnowLeopardOfferingEvent e) {
        if (!active || !owned.contains(e.leopard)) return;
        if (cancelFood) e.setCanceled(true);
        if (mutateFood) e.item.setEntityItemStack(new ItemStack(Items.apple));
    }

    @SubscribeEvent
    public void drops(LivingDropsEvent e) {
        if (active && e.entityLiving == lootVictim) {
            looting = e.lootingLevel;
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void containerJoin(net.minecraftforge.event.entity.EntityJoinWorldEvent e) {
        if (active && cancelContainer
            && e.world == world
            && e.entity instanceof EntityItem
            && ((EntityItem) e.entity).getEntityItem()
                .getItem() == Items.bowl
            && e.entity.getDistanceSq(x + .5, 180, z + .5) < 4) e.setCanceled(true);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!active || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            acquiredPrey |= naturalHunter.getAttackTarget() == naturalPrey;
            maxCreeperDistance = Math.max(maxCreeperDistance, creeper.getDistanceSq(x + 13, 180, z - 20));
            reachedStep |= stepper.posY >= 181.99 && stepper.posX > x - 8;
            stalked |= hunter.isSLSneaking();
            pounced |= hunter.isLeaping();
            if (prey.getHealth() < 200 && firstHit < 0) firstHit = ticks;
            clawed |= hunter.getAnimation() != hunter.NO_ANIMATION;
            maxY = Math.max(maxY, hunter.posY);
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(hunter.rotationYaw - lastYaw)));
            lastYaw = hunter.rotationYaw;
            for (Object o : world.getEntitiesWithinAABB(
                EntitySnowLeopard.class,
                AxisAlignedBB.getBoundingBox(x + 7, 179, z - 2, x + 24, 186, z + 12)))
                if (((EntitySnowLeopard) o).isChild()) {
                    bred = true;
                    owned.add((Entity) o);
                }
            if (rest.ticksExisted == 20) check("rest_before_expiry", rest.isSleeping(), "20 entity ticks");
            if (rest.ticksExisted == 21)
                check("rest_expiry", !rest.isResting(), "strictly greater than20 entity ticks");
            if (ticks % 50 == 0) MobRewind.LOG.info(
                "[SnowLeopardQA] LIVE tick={} hp={} cat={},{},{} sneak={} leap={} yawDelta={} food={} bred={}",
                ticks,
                prey.getHealth(),
                hunter.posX,
                hunter.posY,
                hunter.posZ,
                hunter.isSLSneaking(),
                hunter.isLeaping(),
                maxYaw,
                food.getHealth(),
                bred);
            if (ticks == 400) {
                check(
                    "natural_prey_acquisition",
                    acquiredPrey && naturalPrey.getHealth() < 200,
                    "actual native target selector, hp=" + naturalPrey.getHealth());
                check("live_two_block_step", reachedStep, "position=" + stepper.posX + "," + stepper.posY);
                check("live_stalking", stalked, "source approach");
                check("live_pounce", pounced && maxY > 180.2, "height=" + maxY);
                check(
                    "live_combat_progress",
                    prey.getHealth() < 185 && firstHit > 0 && firstHit <= 260,
                    "hp=" + prey.getHealth() + " first=" + firstHit);
                check("live_claw", clawed, "post-pounce melee");
                check("bounded_yaw", maxYaw <= 12.01, "max=" + maxYaw);
                check("live_food", meal.isDead && food.getHealth() == 11, "two actual pickups hp=" + food.getHealth());
                check("live_breeding", bred, "wild pair with nearby dropped beef");
                check("fall_immunity", falling.onGround && falling.getHealth() == 30, "20-block fall");
                check(
                    "creeper_avoidance",
                    maxCreeperDistance > 36,
                    "escaped source six-block radius, max=" + Math.sqrt(maxCreeperDistance));
                finish();
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[SnowLeopardQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void cleanup() {
        for (Entity e : owned) if (!e.isDead) e.setDead();
        owned.clear();
    }

    private void fail(Throwable t) {
        failed++;
        MobRewind.LOG.error("[SnowLeopardQA] EXCEPTION", t);
        finish();
    }

    private void finish() {
        active = false;
        cancelHurt = cancelFood = mutateFood = false;
        cleanup();
        lease.close();
        MobRewind.LOG.info("[SnowLeopardQA] SUMMARY passed={} failed={}", passed, failed);
    }
}

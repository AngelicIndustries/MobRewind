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
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIFleeLight;
import industries.angelic.behavioral.compat.modern.ModernGoals;
import industries.angelic.behavioral.core.motion.WalkProfile;
import industries.angelic.behavioral.core.node.Nodes;
import industries.angelic.behavioral.entity.Behavior;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.centipede.CentipedeRegistry;
import industries.angelic.mobrewind.api.cockroach.CockroachOfferingEvent;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.common.item.CockroachBrewing;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Isolated, repeatable real-world transactions and full AI fixtures. Never registers without debug mode. */
public final class CockroachQaCommand extends CommandBase {

    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private FakePlayer player;
    private int x, z, ticks, passed, failed;
    private boolean active, cancelFood, cancelHurt, cancelItems, bred, oldDebug;
    private EntityCockroach musician, follower, layer, parentA, parentB, collector, fleer;
    private EntityItem breedFood, food;
    private EntityItem mutateOffering, lastContainer;

    public String getCommandName() {
        return "mobrewind_cockroachqa";
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_cockroachqa <start|status|cleanup>";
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
            x = world.getSpawnPoint().posX + 4500;
            z = world.getSpawnPoint().posZ + 4500;
            ticks = passed = failed = 0;
            active = true;
            oldDebug = MobConfig.debugCockroach;
            MobConfig.debugCockroach = true;
            try {
                lease.around(world, x, z);
                for (int dx = -22; dx <= 22; dx++) for (int dz = -22; dz <= 22; dz++) for (int y = 179; y <= 185; y++)
                    world.setBlock(x + dx, y, z + dz, y == 179 || y == 185 ? Blocks.stone : Blocks.air, 0, 2);
                cleanup();
                player = new FakePlayer(
                    world,
                    new GameProfile(UUID.fromString("e6f2049d-a348-4898-b5c7-5d8b930b4bbf"), "RoachQaPlayer")) {

                    @Override
                    protected void onNewPotionEffect(PotionEffect effect) {}

                    @Override
                    protected void onChangedPotionEffect(PotionEffect effect, boolean value) {}

                    @Override
                    protected void onFinishedPotionEffect(PotionEffect effect) {}
                };
                player.setPosition(x + .5, 180, z + .5);
                immediate();
                cleanup();
                musician = roach(-15, -15, true);
                follower = roach(-13, -15, true);
                layer = roach(-17, -15, true);
                musician.setMaracas(true);
                layer.timeUntilNextEgg = 2;
                parentA = roach(2, 7, false);
                parentB = roach(9, 7, false);
                hand(new ItemStack(Items.sugar, 4));
                parentA.interact(player);
                parentB.interact(player);
                hand(null);
                check("breed_feed", parentA.isInLove() && parentB.isInLove(), "sugar");
                breedFood = drop(parentA, new ItemStack(Items.bread, 2));
                bred = false;
                collector = roach(.5, .5, false);
                collector.setBreaded(true);
                food = drop(collector, new ItemStack(Items.bread, 2));
                food.setPosition(x + 5.5, 180.125, z + .5);
                food.motionX = food.motionY = food.motionZ = 0;
                check(
                    "food_path_chunks",
                    world.checkChunksExist(x - 32, 148, z - 32, x + 32, 212, z + 32),
                    "full follow16+16 search area");
                fleer = roach(14, 14, false);
                // Only its flight from light, on Behavioral as its own brain runs it.
                Hosts.drive(
                    fleer,
                    Behavior.builder(
                        Nodes.parallel(
                            "ai",
                            ModernGoals.<EntityCockroach>goalSelector()
                                .add(5, "fleeLight", p -> new AnimalAIFleeLight<>(p, NavProfile.MODERN_WALKER, 1.0D))
                                .build(),
                            ModernGoals.controls()))
                        .walk(WalkProfile.NATURAL)
                        .build());
                world.setBlock(x + 14, 179, z + 14, Blocks.glowstone, 0, 3);
                MobRewind.LOG.info("[CockroachQA] LIVE_START");
            } catch (Throwable e) {
                fail(e);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[CockroachQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private EntityCockroach roach(double dx, double dz, boolean freeze) {
        EntityCockroach r = new EntityCockroach(world);
        r.setPosition(x + dx, 180, z + dz);
        r.func_110163_bv();
        r.setCustomNameTag("CockroachTraceQA");
        if (freeze) RattlesnakeQaCommand.freeze(r);
        check("spawn", world.spawnEntityInWorld(r), "real entity");
        owned.add(r);
        return r;
    }

    private void hand(ItemStack s) {
        player.inventory.setInventorySlotContents(player.inventory.currentItem, s);
    }

    private EntityItem drop(Entity r, ItemStack s) {
        EntityItem item = new EntityItem(world, r.posX, r.posY, r.posZ, s);
        item.delayBeforeCanPickup = 0;
        world.spawnEntityInWorld(item);
        owned.add(item);
        return item;
    }

    private void immediate() {
        EntityCockroach r = roach(.5, .5, true);
        check(
            "attributes",
            r.getMaxHealth() == 6 && r.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getBaseValue() == (double) .35F
                && r.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getBaseValue() == 16,
            "6/.35F/16");
        check("size", Math.abs(r.width - .7) < 1E-5 && Math.abs(r.height - .3) < 1E-5, ".7/.3");
        double center = r.posX;
        r.setDancing(true);
        check("dance_hitbox", Math.abs(r.height - .9) < 1E-5 && r.posX == center, "center retained");
        r.setGrowingAge(-24000);
        check("baby_hitbox", Math.abs(r.width - .35) < 1E-5 && Math.abs(r.height - .45) < 1E-5, "age/pose");
        r.setDancing(false);
        r.setGrowingAge(0);
        check("pose_restored", Math.abs(r.height - .3) < 1E-5 && r.posX == center, "adult ordinary");
        check(
            "sugar_only",
            r.isBreedingItem(new ItemStack(Items.sugar)) && !r.isBreedingItem(new ItemStack(Items.bread)),
            "breeding tag");
        check(
            "food_predicate",
            r.canTargetItem(new ItemStack(Items.apple)) && r.canTargetItem(new ItemStack(Items.sugar))
                && !r.canTargetItem(new ItemStack(ModItems.MARACA)),
            "source predicate");
        r.setHealth(1);
        EntityItem bread = drop(r, new ItemStack(Items.bread, 3));
        cancelFood = true;
        check(
            "food_veto",
            !r.consumeOffering(bread) && bread.getEntityItem().stackSize == 3 && r.getHealth() == 1 && !r.isBreaded(),
            "atomic");
        cancelFood = false;
        check(
            "food_accept",
            r.consumeOffering(bread) && bread.getEntityItem().stackSize == 2 && r.getHealth() == 6 && r.isBreaded(),
            "one/heal/calm");
        bread.setPosition(r.posX + 1.5, r.posY, r.posZ);
        check("pickup_distance", !r.consumeOffering(bread), "distance squared <2");
        bread.setDead();
        r.setHealth(1);
        EntityItem soup = drop(r, new ItemStack(new ItemFood(1, false).setContainerItem(Items.bowl), 2));
        cancelItems = true;
        check(
            "container_veto",
            !r.consumeOffering(soup) && soup.getEntityItem().stackSize == 2 && r.getHealth() == 1,
            "no food or healing committed");
        cancelItems = false;
        mutateOffering = soup;
        check(
            "container_callback_revalidation",
            !r.consumeOffering(soup) && lastContainer != null && lastContainer.isDead && r.getHealth() == 1,
            "callback changed source; rollback container");
        mutateOffering = null;
        soup.getEntityItem().stackSize = 2;
        check(
            "container_accept",
            r.consumeOffering(soup) && soup.getEntityItem().stackSize == 1
                && lastContainer != null
                && !lastContainer.isDead
                && r.getHealth() == 6,
            "one bowl and one meal");
        soup.setDead();
        lastContainer.setDead();
        r.setGrowingAge(-24000);
        hand(new ItemStack(Items.sugar, 2));
        MinecraftForge.EVENT_BUS.post(new EntityInteractEvent(player, r));
        check("baby_growth", r.getGrowingAge() == -21600 && player.getHeldItem().stackSize == 1, "shared growth");
        r.setGrowingAge(0);
        player.capabilities.isCreativeMode = true;
        hand(new ItemStack(ModItems.MARACA, 2));
        r.interact(player);
        check("creative_maraca", r.hasMaracas() && player.getHeldItem().stackSize == 2, "free creative");
        hand(null);
        cancelItems = true;
        r.interact(player);
        cancelItems = false;
        check("maraca_return_veto", r.hasMaracas(), "retain ownership");
        r.interact(player);
        check("maraca_return", !r.hasMaracas() && !r.isDancing(), "return once");
        player.capabilities.isCreativeMode = false;
        hand(new ItemStack(ModItems.MARACA, 2));
        r.interact(player);
        check("survival_maraca", r.hasMaracas() && player.getHeldItem().stackSize == 1, "one used");
        hand(null);
        r.interact(player);
        check("shear_ready", r.isShearable(new ItemStack(Items.shears), world, x, 180, z), "adult");
        r.onSheared(new ItemStack(Items.shears), world, x, 180, z, 0);
        check(
            "sheared",
            r.isHeadless() && r.getHealth() == 6 && !r.isShearable(new ItemStack(Items.shears), world, x, 180, z),
            "no health cost");
        r.setSilent(true);
        r.setMaracas(true);
        r.timeUntilNextEgg = 12345;
        NBTTagCompound n = new NBTTagCompound();
        r.writeEntityToNBT(n);
        EntityCockroach copy = roach(4, .5, true);
        copy.readEntityFromNBT(n);
        check(
            "nbt",
            copy.isHeadless() && copy.isBreaded()
                && copy.hasMaracas()
                && copy.isSilent()
                && copy.timeUntilNextEgg == 12345,
            "persist head fix");
        n.setInteger("EggTime", Integer.MIN_VALUE);
        copy.readEntityFromNBT(n);
        check("nbt_timer", copy.timeUntilNextEgg == 1, "bounded");
        copy.setDead();
        r.setMaracas(false);
        r.setHeadless(false);
        r.setWingFlapTicks(0);
        r.hurtResistantTime = 0;
        cancelHurt = true;
        r.attackEntityFrom(DamageSource.generic, 5);
        cancelHurt = false;
        check(
            "damage_veto",
            r.getHealth() == 6 && !r.isHeadless() && r.getWingFlapTicks() == 0,
            "accepted actual damage");
        for (DamageSource s : new DamageSource[] { DamageSource.fall, DamageSource.drown, DamageSource.inWall,
            DamageSource.anvil, new DamageSource("qa").setExplosion() })
            check("immunity_" + s.damageType, !r.attackEntityFrom(s, 100) && r.isEntityAlive(), "source immune");
        r.hurtResistantTime = 0;
        r.attackEntityFrom(DamageSource.generic, 1);
        check("hurt_wings", r.getHealth() == 5 && r.getWingFlapTicks() >= 5 && r.getWingFlapTicks() <= 19, "5..19");
        check("centipede_prey", CentipedeRegistry.isPrey(r), "exact link");
        check(
            "sombrero",
            ModItems.SOMBRERO.getMaxDamage() == 182
                && ((net.minecraft.item.ItemArmor) ModItems.SOMBRERO).damageReduceAmount == 2
                && ModItems.SOMBRERO.getIsRepairable(new ItemStack(ModItems.SOMBRERO), new ItemStack(Blocks.hay_block)),
            "182/2/hay; measured modern helmet base13 times14");
        EntitySpider spider = new EntitySpider(world);
        player.addPotionEffect(new PotionEffect(ModEffects.BUG_PHEROMONES.id, 3600));
        spider.setAttackTarget(player);
        spider.setTarget(player);
        check(
            "pheromone_both_setters",
            spider.getAttackTarget() == null && spider.getEntityToAttack() == null,
            "modern/legacy");
        spider.setRevengeTarget(player);
        spider.setAttackTarget(player);
        spider.setTarget(player);
        check(
            "retaliation",
            spider.getAttackTarget() == player && spider.getEntityToAttack() == player,
            "attacker exception");
        EntityZombie zombie = new EntityZombie(world);
        zombie.setAttackTarget(player);
        check("non_arthropod", zombie.getAttackTarget() == player, "unrelated unaffected");
        OldSpider oldSpider = new OldSpider();
        oldSpider.setPosition(x + .5, 180, z + .5);
        oldSpider.search();
        check("legacy_ai_veto", oldSpider.getEntityToAttack() == null, "actual old finder assignment");
        player.clearActivePotions();
        oldSpider.search();
        check("legacy_ai_unprotected", oldSpider.getEntityToAttack() == player, "normal acquisition");
        player.addPotionEffect(new PotionEffect(ModEffects.BUG_PHEROMONES.id, 3600));
        check("existing_target_retained", oldSpider.getEntityToAttack() == player, "no retroactive clearing");
        player.clearActivePotions();
        check(
            "effect_capacity",
            net.minecraft.potion.Potion.potionTypes.length >= 256 && ModEffects.BUG_PHEROMONES.id == 32
                && net.minecraft.potion.Potion.potionTypes[25] != ModEffects.BUG_PHEROMONES,
            "BOP slots retained");
        loot(r);
        brewing();
        int babies = 0;
        for (int i = 0; i < 60; i++) {
            EntityCockroachEgg egg = new EntityCockroachEgg(world);
            egg.setPosition(x - 5, 180, z);
            egg.onImpact(new MovingObjectPosition(r));
            check("egg_removed", egg.isDead, "impact once");
        }
        for (Object o : world.getEntitiesWithinAABB(EntityCockroach.class, arena())) {
            EntityCockroach baby = (EntityCockroach) o;
            if (!owned.contains(baby)) {
                babies++;
                check("egg_baby", baby.getGrowingAge() == -24000 && !baby.isBreaded(), "ordinary nymph");
                owned.add(baby);
            }
        }
        check("egg_distribution", babies > 30 && babies < 90, "60 uniform0..2 actual=" + babies);
        EntityCockroachEgg trajectory = new EntityCockroachEgg(world, player);
        check(
            "egg_origin",
            trajectory.posX == player.posX
                && Math.abs(trajectory.posY - player.posY - player.getEyeHeight() + .1) < 1E-6,
            "center eye-.1");
    }

    private final class OldSpider extends EntitySpider {

        OldSpider() {
            super(world);
        }

        @Override
        protected Entity findPlayerToAttack() {
            return player;
        }

        void search() {
            super.updateEntityActionState();
        }
    }

    private void loot(EntityCockroach r) {
        r.captureDrops = true;
        r.setMaracas(true);
        r.setHeadless(true);
        r.capturedDrops.clear();
        r.dropFewItems(true, 3);
        int maracas = 0, hats = 0, fragments = 0;
        for (EntityItem item : r.capturedDrops) {
            ItemStack s = item.getEntityItem();
            if (s.getItem() == ModItems.MARACA) maracas += s.stackSize;
            if (s.getItem() == ModItems.SOMBRERO) hats += s.stackSize;
            if (s.getItem() == ModItems.COCKROACH_WING_FRAGMENT) fragments += s.stackSize;
        }
        check("headless_loot", maracas == 1 && hats == 0 && fragments <= 4, "one maraca/no hat/fragment bound");
        int hatRolls = 0;
        r.setHeadless(false);
        for (int i = 0; i < 300; i++) {
            r.capturedDrops.clear();
            r.dropFewItems(true, 0);
            for (EntityItem item : r.capturedDrops) if (item.getEntityItem()
                .getItem() == ModItems.SOMBRERO) hatRolls++;
        }
        check("hat_probability", hatRolls >= 30 && hatRolls <= 90, "300 source20% rolls hats=" + hatRolls);
        r.capturedDrops.clear();
        r.captureDrops = false;
        r.setMaracas(false);
    }

    private void brewing() {
        world.setBlock(x + 8, 180, z, Blocks.brewing_stand, 0, 2);
        TileEntityBrewingStand stand = (TileEntityBrewingStand) world.getTileEntity(x + 8, 180, z);
        check("brew_slot", stand.isItemValidForSlot(3, new ItemStack(ModItems.COCKROACH_WING)), "automation");
        stand.setInventorySlotContents(0, new ItemStack(Items.potionitem, 1, 16));
        stand.setInventorySlotContents(3, new ItemStack(ModItems.COCKROACH_WING));
        for (int i = 0; i < 405; i++) stand.updateEntity();
        check(
            "brew_normal",
            CockroachBrewing.duration(stand.getStackInSlot(0)) == 3600 && stand.getStackInSlot(3) == null,
            "awkward+wing");
        stand.setInventorySlotContents(3, new ItemStack(Items.redstone));
        for (int i = 0; i < 405; i++) stand.updateEntity();
        check("brew_long", CockroachBrewing.duration(stand.getStackInSlot(0)) == 9600, "redstone");
        stand.setInventorySlotContents(3, new ItemStack(Items.gunpowder));
        for (int i = 0; i < 405; i++) stand.updateEntity();
        check(
            "brew_splash",
            CockroachBrewing.duration(stand.getStackInSlot(0)) == 9600 && (stand.getStackInSlot(0)
                .getItemDamage() & 16384) != 0,
            "preserves effect");
        stand.setInventorySlotContents(3, new ItemStack(Items.glowstone_dust));
        for (int i = 0; i < 405; i++) stand.updateEntity();
        check(
            "brew_protect",
            CockroachBrewing.duration(stand.getStackInSlot(0)) == 9600 && stand.getStackInSlot(3).stackSize == 1,
            "no unsupported amplification");
        for (int i = 0; i < 4; i++) stand.setInventorySlotContents(i, null);
        world.setBlockToAir(x + 8, 180, z);
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) Efr.run(this);
    }

    private static final class Efr {

        static void run(CockroachQaCommand q) {
            ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand stand = new ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand();
            stand.setWorldObj(q.world);
            stand.xCoord = q.x + 8;
            stand.yCoord = 180;
            stand.zCoord = q.z;
            q.world.setTileEntity(stand.xCoord, 180, stand.zCoord, stand);
            stand.setInventorySlotContents(0, new ItemStack(Items.potionitem, 1, 16));
            stand.setInventorySlotContents(3, new ItemStack(ModItems.COCKROACH_WING));
            stand.setInventorySlotContents(4, new ItemStack(Items.blaze_powder));
            for (int i = 0; i < 405; i++) stand.updateEntity();
            q.check(
                "efr_brew",
                CockroachBrewing.duration(stand.getStackInSlot(0)) == 3600 && stand.getStackInSlot(3) == null,
                "actual fuelled stand");
            for (int i = 0; i < 5; i++) stand.setInventorySlotContents(i, null);
            q.world.removeTileEntity(stand.xCoord, 180, stand.zCoord);
        }
    }

    @SubscribeEvent
    public void food(CockroachOfferingEvent e) {
        if (active && cancelFood && owned.contains(e.cockroach)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && cancelHurt && owned.contains(e.entityLiving)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (!active || e.world != world) return;
        if (e.entity instanceof EntityItem && ((EntityItem) e.entity).getEntityItem()
            .getItem() == Items.bowl
            && arena()
                .isVecInside(net.minecraft.util.Vec3.createVectorHelper(e.entity.posX, e.entity.posY, e.entity.posZ))) {
            lastContainer = (EntityItem) e.entity;
            if (mutateOffering != null) mutateOffering.getEntityItem().stackSize = 0;
        }
        if (cancelItems && e.entity instanceof EntityItem
            && arena()
                .isVecInside(net.minecraft.util.Vec3.createVectorHelper(e.entity.posX, e.entity.posY, e.entity.posZ)))
            e.setCanceled(true);
        if (e.entity instanceof EntityCockroach && ((EntityCockroach) e.entity).isChild()
            && parentA != null
            && e.entity.getDistanceSqToEntity(parentA) < 25) {
            bred = true;
            owned.add(e.entity);
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            if (ticks == 12) {
                check("musician_live", musician.isDancing() && musician.danceProgress == 5, "progress5");
                check(
                    "follower_live",
                    follower.isDancing() && musician.getUniqueID()
                        .equals(follower.getNearestMusicianId()),
                    "group");
                int eggs = 0;
                for (Object o : world.getEntitiesWithinAABB(EntityItem.class, layer.boundingBox.expand(4, 2, 4)))
                    if (((EntityItem) o).getEntityItem()
                        .getItem() == ModItems.COCKROACH_OOTHECA) eggs++;
                check("lay_live", eggs == 1 && layer.timeUntilNextEgg > 23900, "one egg/reset");
                check("breed_priority", breedFood.getEntityItem().stackSize == 2, "no eating in love");
                musician.setMaracas(false);
            }
            if (ticks == 20) {
                check(
                    "follower_stop",
                    !follower.isDancing() && follower.getNearestMusicianId() == null,
                    "lost maracas");
                musician.setMaracas(true);
            }
            if (ticks == 32) {
                musician.setDead();
            }
            if (ticks == 40)
                check("orphan_stop", !follower.isDancing() && follower.getNearestMusicianId() == null, "dead musician");
            if (ticks % 40 == 0) MobRewind.LOG.info(
                "[CockroachQA] LIVE tick={} bred={} food={} flee={},{} light={} yaw={}",
                ticks,
                bred,
                food.isDead,
                fleer.posX,
                fleer.posZ,
                world.getBlockLightValue((int) Math.floor(fleer.posX), 180, (int) Math.floor(fleer.posZ)),
                fleer.rotationYaw);
            if (ticks >= 500) {
                check("breed_full_ai", bred, "child");
                check("food_full_ai", food.isDead, "path/pickup");
                check("flee_light", fleer.getDistanceSq(x + 14, 180, z + 14) > 4, "moved from light");
                finish();
            }
        } catch (Throwable error) {
            fail(error);
        }
    }

    private AxisAlignedBB arena() {
        return AxisAlignedBB.getBoundingBox(x - 23, 178, z - 23, x + 24, 187, z + 24);
    }

    private void cleanup() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        if (world != null)
            for (Object o : world.getEntitiesWithinAABB(EntityItem.class, arena())) ((Entity) o).setDead();
    }

    private void finish() {
        active = cancelFood = cancelHurt = cancelItems = false;
        parentA = parentB = null;
        mutateOffering = lastContainer = null;
        cleanup();
        lease.close();
        MobConfig.debugCockroach = oldDebug;
        MobRewind.LOG.info("[CockroachQA] SUMMARY passed={} failed={}", passed, failed);
    }

    private void fail(Throwable e) {
        failed++;
        MobRewind.LOG.error("[CockroachQA] EXCEPTION", e);
        finish();
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[CockroachQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }
}

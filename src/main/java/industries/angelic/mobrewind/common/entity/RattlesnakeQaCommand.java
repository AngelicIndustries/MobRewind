package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.util.FakePlayer;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.rattlesnake.RattlesnakeRegistry;
import industries.angelic.mobrewind.api.roadrunner.RoadrunnerPreyRegistry;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.common.item.RattlesnakeBrewing;

/** Debug-only fixtures. Exact action-frame probes plus live warning, breeding, and crowd integration. */
public final class RattlesnakeQaCommand extends CommandBase {

    private WorldServer world;
    private ForgeChunkManager.Ticket ticket;
    private final List<Entity> owned = new ArrayList<>();
    private EntityRattlesnake snake, mate;
    private EntityRoadrunner predator;
    private int x, z, stage, ticks, passed, failed, firstRattle;
    private boolean oldSpawning;
    private long crowdNanos;

    @Override
    public String getCommandName() {
        return "mobrewind_rattlesnakeqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_rattlesnakeqa <start|status|cleanup>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        String action = args.length == 0 ? "status" : args[0];
        if ("start".equals(action)) {
            if (stage != 0) throw new net.minecraft.command.CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX + 448;
            z = world.getSpawnPoint().posZ + 448;
            oldSpawning = world.getGameRules()
                .getGameRuleBooleanValue("doMobSpawning");
            world.getGameRules()
                .setOrCreateGameRule("doMobSpawning", "false");
            passed = failed = 0;
            Object mod = Loader.instance()
                .getIndexedModList()
                .get(MobRewind.MODID)
                .getMod();
            ticket = ForgeChunkManager.requestTicket(mod, world, ForgeChunkManager.Type.NORMAL);
            if (ticket == null) {
                finish();
                throw new net.minecraft.command.CommandException("No chunk ticket");
            }
            // Hodgepodge's ground-path guard requires the full followRange + 16 block neighborhood.
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                ForgeChunkManager.forceChunk(ticket, new ChunkCoordIntPair((x >> 4) + dx, (z >> 4) + dz));
                world.theChunkProviderServer.loadChunk((x >> 4) + dx, (z >> 4) + dz);
            }
            for (int dx = -16; dx <= 16; dx++) for (int dz = -16; dz <= 16; dz++) {
                world.setBlock(x + dx, 180, z + dz, Blocks.stone, 0, 2);
                for (int y = 181; y < 190; y++) world.setBlockToAir(x + dx, y, z + dz);
            }
            try {
                immediate();
                beginWarning();
            } catch (Throwable error) {
                check("exception", false, error.toString());
                MobRewind.LOG.error("[SnakeQA] exception", error);
                finish();
            }
        } else if ("cleanup".equals(action)) finish();
        sender.addChatMessage(
            new ChatComponentText("[SnakeQA] stage=" + stage + " passed=" + passed + " failed=" + failed));
    }

    private EntityRattlesnake probe() {
        EntityRattlesnake entity = new EntityRattlesnake(world);
        entity.setLocationAndAngles(x, 181, z, 0, 0);
        entity.setCustomNameTag("RattlesnakeTraceQa");
        entity.getRNG()
            .setSeed(123);
        freeze(entity);
        return entity;
    }

    static void freeze(EntityLiving entity) {
        // A mob run by Behavioral has no tasks to clear: rest its brain.
        if (Hosts.isPorted(entity)) Hosts.setNoAI(entity, true);
        for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<>(entity.tasks.taskEntries))
            entity.tasks.removeTask(entry.action);
        for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<>(entity.targetTasks.taskEntries))
            entity.targetTasks.removeTask(entry.action);
        entity.getNavigator()
            .clearPathEntity();
    }

    private void immediate() {
        EntityRattlesnake entity = probe();
        check(
            "attributes",
            entity.getMaxHealth() == 8 && close(entity.width, .95)
                && close(entity.height, .35)
                && close(
                    entity.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getBaseValue(),
                    .28)
                && entity.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue() == 2,
            "health/dimensions/speed/damage");
        entity.setGrowingAge(-24000);
        check(
            "baby_dimensions",
            close(entity.width, .475) && close(entity.height, .175),
            "width=" + entity.width + " height=" + entity.height);
        check(
            "meats_and_not_fish",
            entity.isBreedingItem(new ItemStack(Items.beef))
                && entity.isBreedingItem(new ItemStack(Items.cooked_chicken))
                && entity.isBreedingItem(new ItemStack(Items.rotten_flesh))
                && !entity.isBreedingItem(new ItemStack(Items.fish))
                && !entity.isBreedingItem(new ItemStack(Items.wheat)),
            "exact meat flag");
        check("roadrunner_reciprocity", RoadrunnerPreyRegistry.isPrey(entity), "snake is registered prey");
        entity.addPotionEffect(new PotionEffect(Potion.poison.id, 300, 2));
        check("poison_immune", !entity.isPotionActive(Potion.poison), "no poison applied");
        entity.setCurled(true);
        entity.setRattling(true);
        entity.attackEntityAsMob(new EntityPig(world));
        NBTTagCompound saved = new NBTTagCompound();
        entity.writeToNBT(saved);
        EntityRattlesnake loaded = probe();
        loaded.readFromNBT(saved);
        check(
            "reload",
            loaded.isChild() && !loaded.isCurled() && !loaded.isRattling() && loaded.getAnimationTick() == 0,
            "age saved; stale warning/animation released");

        bite(false, false, false, false);
        bite(true, false, false, false);
        bite(false, true, false, false);
        bite(false, false, true, false);
        bite(false, false, false, true);
        EntityRattlesnake rest = probe();
        rest.setCurled(true);
        for (int i = 0; i < 10; i++) rest.onUpdate();
        check("coil_blend", rest.curlProgress == 5, "ten ticks -> five");
        for (int i = 10; i < 75; i++) rest.onUpdate();
        check("rest_75", rest.isCurled(), "still curled at 75");
        rest.onUpdate();
        check("rest_76", !rest.isCurled(), "uncurls at 76 like OG");
        for (int i = 0; i < 5; i++) rest.onUpdate();
        check("uncoil_blend", rest.curlProgress == 0, "five ticks -> zero");
        rest.setCurled(true);
        rest.onGround = true;
        double px = rest.posX, pz = rest.posZ;
        for (int i = 0; i < 20; i++) rest.moveEntityWithHeading(1, 1);
        check("curled_stops_input", close(px, rest.posX) && close(pz, rest.posZ), "no slither while coiled");

        EntityRattlesnake loot = probe();
        loot.captureDrops = true;
        int total = 0;
        boolean bounded = true;
        for (int i = 0; i < 256; i++) {
            loot.capturedDrops.clear();
            loot.dropFewItems(true, 10);
            bounded &= loot.capturedDrops.size() <= 1;
            total += loot.capturedDrops.size();
        }
        check("loot_no_looting_multiplier", bounded && total > 90 && total < 166, "drops=" + total + "/256");
        loot.setGrowingAge(-24000);
        loot.capturedDrops.clear();
        loot.dropFewItems(true, 10);
        check("baby_no_loot", loot.capturedDrops.isEmpty(), "no baby rattle");

        ItemStack[] brew = { new ItemStack(Items.potionitem, 1, 8196), new ItemStack(Items.potionitem, 1, 8228),
            new ItemStack(Items.potionitem, 1, 16388), new ItemStack(ModItems.RATTLESNAKE_RATTLE, 2) };
        check(
            "brewing_exact_recipe",
            RattlesnakeBrewing.brew(brew) && brew[0].getItem() == ModItems.POISON_BOTTLE
                && brew[1].getItemDamage() == 8228
                && brew[2].getItemDamage() == 16388
                && brew[3].stackSize == 1,
            "only ordinary poison; one rattle");
        TileEntityBrewingStand stand = new TileEntityBrewingStand();
        stand.setWorldObj(world);
        stand.xCoord = x;
        stand.yCoord = 180;
        stand.zCoord = z;
        stand.setInventorySlotContents(0, new ItemStack(Items.potionitem, 1, 8196));
        stand.setInventorySlotContents(3, new ItemStack(ModItems.RATTLESNAKE_RATTLE));
        for (int i = 0; i < 402; i++) stand.updateEntity();
        check(
            "vanilla_brewing_stand",
            stand.getStackInSlot(0)
                .getItem() == ModItems.POISON_BOTTLE && stand.getStackInSlot(3) == null,
            "400-tick engine recipe");
        check(
            "spawn_habitats",
            RattlesnakeRegistry.isHabitat(net.minecraft.world.biome.BiomeGenBase.desert)
                && RattlesnakeRegistry.isHabitat(net.minecraft.world.biome.BiomeGenBase.mesa)
                && !RattlesnakeRegistry.isHabitat(net.minecraft.world.biome.BiomeGenBase.hell),
            "desert/mesa, not Nether");
        playerAndEggChecks();
        if (Loader.isModLoaded("etfuturum")) check(
            "etfuturum_brewing_stand",
            EfrBrewingProbe.run(world, x, z),
            "fuelled stand produces essence and consumes one fuel");
    }

    private void playerAndEggChecks() {
        FakePlayer player = new FakePlayer(
            world,
            new com.mojang.authlib.GameProfile(
                java.util.UUID.fromString("ea47f5c1-f96b-4451-ad5b-9bc857e72c07"),
                "SnakeQaPlayer")) {

            @Override
            public boolean isEntityInvulnerable() {
                return false;
            }
        };
        player.setPosition(x, 181, z + 2.1);
        net.minecraft.world.chunk.Chunk chunk = world.getChunkFromBlockCoords(x, z + 2);
        chunk.addEntity(player);
        try {
            EntityRattlesnake adult = new EntityRattlesnake(world);
            adult.setPosition(x, 181, z);
            adult.onGround = true; // The nearby-only target goal asks the ground navigator for a path.
            net.minecraft.entity.ai.EntityAIBase goal = null;
            for (EntityAITasks.EntityAITaskEntry entry : adult.targetTasks.taskEntries) if (entry.action.getClass()
                .getSimpleName()
                .equals("ShortDistanceTarget")) goal = entry.action;
            if (goal == null) throw new IllegalStateException("missing close-player target goal");
            check(
                "player_outside_two_blocks",
                !goal.shouldExecute(),
                "2.1 blocks; exclude inflated-box false positive");
            player.setPosition(x, 181, z + 1.8);
            check(
                "ground_navigation_path",
                adult.getNavigator()
                    .getPathToEntityLiving(player) != null,
                "loaded 5x5 path neighborhood");
            check(
                "adult_close_player_target",
                goal.shouldExecute(),
                "1.8 blocks; alive=" + player.isEntityAlive()
                    + " invulnerable="
                    + player.capabilities.disableDamage
                    + " sight="
                    + adult.getEntitySenses()
                        .canSee(player)
                    + " path="
                    + adult.getNavigator()
                        .getPathToEntityLiving(player)
                    + " found="
                    + world
                        .getEntitiesWithinAABB(
                            net.minecraft.entity.player.EntityPlayer.class,
                            adult.boundingBox.expand(3, 4, 3))
                        .size());
            adult.setGrowingAge(-24000);
            check("baby_no_proactive_player_attack", !goal.shouldExecute(), "baby at same distance");
            adult.setGrowingAge(0);
            player.capabilities.disableDamage = true;
            player.capabilities.isCreativeMode = true;
            check(
                "creative_not_targeted",
                !goal.shouldExecute() && !EntityRattlesnake.isWarnable(player),
                "creative mode");
            player.capabilities.disableDamage = false;
            player.capabilities.isCreativeMode = false;

            ItemStack egg = new ItemStack(ModItems.RATTLESNAKE_SPAWN_EGG);
            egg.setStackDisplayName("RattlesnakeTraceEggQa");
            ModItems.RATTLESNAKE_SPAWN_EGG.onItemUse(egg, player, world, x + 8, 180, z, 1, .5F, 1, .5F);
            @SuppressWarnings("unchecked")
            List<EntityRattlesnake> eggs = world.getEntitiesWithinAABB(
                EntityRattlesnake.class,
                AxisAlignedBB.getBoundingBox(x + 7, 180, z - 1, x + 10, 184, z + 2));
            check(
                "egg_spawn",
                egg.stackSize == 0 && eggs.size() == 1
                    && eggs.get(0)
                        .getCustomNameTag()
                        .equals("RattlesnakeTraceEggQa"),
                "count=" + eggs.size() + " remaining=" + egg.stackSize);
            if (eggs.size() == 1) {
                ItemStack babyEgg = new ItemStack(ModItems.RATTLESNAKE_SPAWN_EGG);
                ModItems.RATTLESNAKE_SPAWN_EGG.itemInteractionForEntity(babyEgg, player, eggs.get(0));
                List<EntityRattlesnake> family = world.getEntitiesWithinAABB(
                    EntityRattlesnake.class,
                    AxisAlignedBB.getBoundingBox(x + 7, 180, z - 1, x + 10, 184, z + 2));
                boolean child = false;
                for (EntityRattlesnake member : family) {
                    child |= member.isChild();
                    member.setDead();
                }
                check(
                    "egg_on_adult_creates_baby",
                    family.size() == 2 && child && babyEgg.stackSize == 0,
                    "family=" + family.size());
            }
            for (Entity entity : eggs) entity.setDead();
            world.setBlock(x + 8, 181, z, Blocks.mob_spawner, 0, 2);
            ItemStack spawnerEgg = new ItemStack(ModItems.RATTLESNAKE_SPAWN_EGG);
            ModItems.RATTLESNAKE_SPAWN_EGG.onItemUse(spawnerEgg, player, world, x + 8, 181, z, 1, .5F, 1, .5F);
            net.minecraft.tileentity.TileEntityMobSpawner spawner = (net.minecraft.tileentity.TileEntityMobSpawner) world
                .getTileEntity(x + 8, 181, z);
            NBTTagCompound data = new NBTTagCompound();
            spawner.writeToNBT(data);
            check(
                "spawner_identity",
                "mobrewind.rattlesnake".equals(data.getString("EntityId")) && spawnerEgg.stackSize == 0,
                "id=" + data.getString("EntityId"));
            world.setBlockToAir(x + 8, 181, z);
            world.setBlock(x + 8, 181, z + 8, Blocks.dispenser, 5, 2);
            ItemStack dispensed = new ItemStack(ModItems.RATTLESNAKE_SPAWN_EGG);
            net.minecraft.dispenser.IBehaviorDispenseItem behavior = (net.minecraft.dispenser.IBehaviorDispenseItem) net.minecraft.block.BlockDispenser.dispenseBehaviorRegistry
                .getObject(ModItems.RATTLESNAKE_SPAWN_EGG);
            behavior.dispense(new net.minecraft.block.BlockSourceImpl(world, x + 8, 181, z + 8), dispensed);
            List<EntityRattlesnake> spawned = world.getEntitiesWithinAABB(
                EntityRattlesnake.class,
                AxisAlignedBB.getBoundingBox(x + 7, 180, z + 7, x + 12, 185, z + 10));
            check("egg_dispenser", spawned.size() == 1 && dispensed.stackSize == 0, "count=" + spawned.size());
            for (Entity entity : spawned) entity.setDead();
            world.setBlockToAir(x + 8, 181, z + 8);
        } finally {
            chunk.removeEntity(player);
        }
    }

    private static final class EfrBrewingProbe {

        static boolean run(WorldServer world, int x, int z) {
            ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand stand = new ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand();
            stand.setWorldObj(world);
            stand.xCoord = x;
            stand.yCoord = 180;
            stand.zCoord = z;
            stand.setInventorySlotContents(0, new ItemStack(Items.potionitem, 1, 8196));
            stand.setInventorySlotContents(3, new ItemStack(ModItems.RATTLESNAKE_RATTLE));
            stand.setInventorySlotContents(4, new ItemStack(Items.blaze_powder));
            for (int i = 0; i < 403; i++) stand.updateEntity();
            NBTTagCompound saved = new NBTTagCompound();
            stand.writeToNBT(saved);
            return stand.getStackInSlot(0)
                .getItem() == ModItems.POISON_BOTTLE && stand.getStackInSlot(3) == null
                && stand.getCurrentFuel() > 0
                && saved.getInteger("Fuel") == stand.getCurrentFuel() - 1;
        }
    }

    private void bite(boolean baby, boolean roadrunner, boolean blocked, boolean cancelled) {
        EntityRattlesnake attacker = probe();
        if (baby) attacker.setGrowingAge(-24000);
        EntityLiving target;
        DamagePig pig = new DamagePig(world, cancelled);
        target = roadrunner ? new EntityRoadrunner(world) : pig;
        freeze(target);
        target.setLocationAndAngles(x, 181, z + (blocked ? 1.9 : 1.2), 0, 0);
        target.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(100);
        target.setHealth(100);
        if (blocked) world.setBlock(x, 181, z + 1, Blocks.stone, 0, 2);
        attacker.setAttackTarget(target);
        attacker.attackEntityAsMob(target);
        for (int i = 0; i < 8; i++) attacker.onUpdate();
        check("no_early_bite", target.getHealth() == 100, "baby=" + baby + " roadrunner=" + roadrunner);
        attacker.onUpdate();
        float expected = blocked || cancelled ? 0 : roadrunner ? 1 : baby ? 4 : 2;
        check(
            "bite_damage",
            close(100 - target.getHealth(), expected),
            "expected=" + expected + " actual=" + (100 - target.getHealth()));
        if (!roadrunner && !blocked) check("hit_frame", pig.frame == 8, "frame=" + pig.frame);
        PotionEffect effect = target.getActivePotionEffect(Potion.poison);
        check(
            "bite_poison",
            blocked || cancelled || roadrunner ? effect == null
                : effect != null && effect.getDuration() == 300 && effect.getAmplifier() == (baby ? 4 : 2),
            "effect=" + effect);
        for (int i = 0; i < 14; i++) attacker.onUpdate();
        check(
            "animation_ends",
            attacker.getAnimation() == com.github.alexthe666.citadel.animation.IAnimatedEntity.NO_ANIMATION,
            "frame=" + attacker.getAnimationTick());
        if (blocked) world.setBlockToAir(x, 181, z + 1);
    }

    private <T extends EntityLiving> T spawn(T entity, double dx, double dz) {
        entity.setLocationAndAngles(x + dx, 181, z + dz, 0, 0);
        entity.forceSpawn = true;
        entity.func_110163_bv();
        owned.add(entity);
        check(
            "fixture_spawn",
            world.spawnEntityInWorld(entity),
            entity.getClass()
                .getSimpleName());
        return entity;
    }

    private void beginWarning() {
        stage = 1;
        ticks = 0;
        firstRattle = -1;
        snake = spawn(new EntityRattlesnake(world), 0, 0);
        snake.setCustomNameTag("RattlesnakeTraceWarning");
        predator = new EntityRoadrunner(world);
        freeze(predator);
        spawn(predator, 0, 4);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (stage == 0) return;
        if (event.phase == TickEvent.Phase.START) {
            if (stage == 3) crowdNanos -= System.nanoTime();
            return;
        }
        if (stage == 3) crowdNanos += System.nanoTime();
        ticks++;
        try {
            if (stage == 1) {
                if (firstRattle < 0 && snake.isRattling()) {
                    firstRattle = ticks;
                    check(
                        "warn_at_four_blocks",
                        snake.isCurled() && snake.getAttackTarget() == null,
                        "tick=" + ticks + " distance=" + snake.getDistanceToEntity(predator));
                }
                if (firstRattle > 0 && ticks == firstRattle + 60) predator.setPosition(x, 181, z + 20);
                if (firstRattle > 0 && ticks == firstRattle + 64) {
                    check("warning_releases", !snake.isRattling(), "predator left");
                    beginBreeding();
                } else if (ticks > 300) {
                    check("warning_timeout", false, "300 ticks");
                    beginBreeding();
                }
            } else if (stage == 2) {
                @SuppressWarnings("unchecked")
                List<EntityRattlesnake> snakes = world.getEntitiesWithinAABB(
                    EntityRattlesnake.class,
                    AxisAlignedBB.getBoundingBox(x - 16, 180, z - 16, x + 16, 190, z + 16));
                for (EntityRattlesnake child : snakes) if (child.isChild() && !owned.contains(child)) {
                    owned.add(child);
                    check("breeding_despite_predator", true, "birth=" + ticks + " age=" + child.getGrowingAge());
                    beginCrowd();
                    return;
                }
                if (ticks > 250) {
                    check("breeding_despite_predator", false, "timeout");
                    beginCrowd();
                }
            } else if (stage == 3 && ticks >= 200) {
                boolean finite = true;
                for (Entity entity : owned) finite &= !Double.isNaN(entity.posX) && !Double.isInfinite(entity.posY)
                    && !Float.isNaN(entity.rotationYaw)
                    && entity.posY > 175;
                check("crowd_finite", finite, "snakes=" + owned.size());
                log(
                    "PROFILE 48 snakes: %.3f ms/world tick across %d ticks (includes other loaded world work)",
                    crowdNanos / 1e6 / ticks,
                    ticks);
                finish();
            }
        } catch (Throwable error) {
            check("tick_exception", false, error.toString());
            MobRewind.LOG.error("[SnakeQA] exception", error);
            finish();
        }
    }

    private void beginBreeding() {
        clearOwned();
        stage = 2;
        ticks = 0;
        snake = spawn(new EntityRattlesnake(world), -1, 0);
        mate = spawn(new EntityRattlesnake(world), 1, 0);
        snake.func_146082_f(null);
        mate.func_146082_f(null);
        snake.setCurled(true);
        mate.setCurled(true);
        predator = new EntityRoadrunner(world);
        freeze(predator);
        spawn(predator, 0, 4);
    }

    private void beginCrowd() {
        clearOwned();
        stage = 3;
        ticks = 0;
        crowdNanos = 0;
        for (int i = 0; i < 48; i++) spawn(new EntityRattlesnake(world), (i % 8 - 4) * 2.5, (i / 8 - 3) * 2.5);
    }

    private void clearOwned() {
        for (Entity entity : owned) entity.setDead();
        owned.clear();
    }

    private void finish() {
        clearOwned();
        stage = 0;
        if (world != null) world.getGameRules()
            .setOrCreateGameRule("doMobSpawning", Boolean.toString(oldSpawning));
        if (ticket != null) ForgeChunkManager.releaseTicket(ticket);
        ticket = null;
        log("COMPLETE passed=%d failed=%d", passed, failed);
    }

    private void check(String name, boolean pass, String details) {
        if (pass) passed++;
        else failed++;
        log("%s %s %s", pass ? "PASS" : "FAIL", name, details);
    }

    private static void log(String format, Object... args) {
        MobRewind.LOG.info("[SnakeQA] " + String.format(java.util.Locale.ROOT, format, args));
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) < 0.0001;
    }

    private static final class DamagePig extends EntityPig {

        private final boolean cancelled;
        private int frame = -1;

        DamagePig(WorldServer world, boolean cancelled) {
            super(world);
            this.cancelled = cancelled;
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            if (source.getEntity() instanceof EntityRattlesnake)
                frame = ((EntityRattlesnake) source.getEntity()).getAnimationTick();
            return !cancelled && super.attackEntityFrom(source, amount);
        }
    }
}

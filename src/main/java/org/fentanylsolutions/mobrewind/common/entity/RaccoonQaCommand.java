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
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.raccoon.RaccoonLootEvent;
import org.fentanylsolutions.mobrewind.api.raccoon.RaccoonRegistry;
import org.fentanylsolutions.mobrewind.common.entity.ai.RaccoonGoals;
import org.fentanylsolutions.mobrewind.common.event.FrontierCapHandler;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Deliberately opt-in and destructive only inside its disposable far-away arena. */
public final class RaccoonQaCommand extends CommandBase {

    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private int x, z, stage, ticks, passed, failed, firstWash, finishWash;
    private boolean oldGrief, cancelLoot, cancelEgg;
    private Entity cancelDamage;
    private EntityRaccoon raccoon, mate;
    private EntityCow cow;
    private TileEntityChest liveChest;
    private EntityVillager liveVillager;
    private boolean foodEarly;

    public String getCommandName() {
        return "mobrewind_raccoonqa";
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_raccoonqa <start|status|cleanup>";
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
            if (stage != 0) throw new net.minecraft.command.CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX + 3600;
            z = world.getSpawnPoint().posZ + 3600;
            passed = failed = 0;
            oldGrief = world.getGameRules()
                .getGameRuleBooleanValue("mobGriefing");
            world.getGameRules()
                .setOrCreateGameRule("mobGriefing", "true");
            try {
                lease.around(world, x, z);
                for (int dx = -25; dx <= 25; dx++) for (int dz = -25; dz <= 25; dz++) for (int y = 178; y <= 188; y++)
                    world.setBlock(x + dx, y, z + dz, y <= 180 ? Blocks.stone : Blocks.air, 0, 2);
                clearArenaItems();
                immediate();
                clean();
                next(1);
            } catch (Throwable error) {
                fail(error);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[RaccoonQA] stage=" + stage + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T entity, double dx, double dz) {
        entity.setLocationAndAngles(x + dx, 181, z + dz, 0, 0);
        if (entity instanceof EntityLiving) {
            ((EntityLiving) entity).func_110163_bv();
            ((EntityLiving) entity).setCustomNameTag("RaccoonTraceQA");
        }
        check(
            "spawn",
            world.spawnEntityInWorld(entity),
            entity.getClass()
                .getSimpleName());
        owned.add(entity);
        return entity;
    }

    private EntityRaccoon raccoon(double dx, double dz, boolean freeze) {
        EntityRaccoon result = add(new EntityRaccoon(world), dx, dz);
        if (freeze) RattlesnakeQaCommand.freeze(result);
        return result;
    }

    private void immediate() {
        EntityRaccoon r = raccoon(.5, .5, true);
        r.setCustomNameTag("RaccoonImmediateQA");
        check(
            "cap_material",
            ModItems.FRONTIER_CAP.getMaxDamage() == 221 && ModItems.FRONTIER_CAP.getItemEnchantability() == 21
                && ((net.minecraft.item.ItemArmor) ModItems.FRONTIER_CAP).damageReduceAmount == 3,
            "221/21/3");
        check(
            "attributes",
            r.getMaxHealth() == 9 && Math.abs(r.width - .8) < 1E-5
                && Math.abs(r.height - .9) < 1E-5
                && r.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue() == .25,
            "9/.8/.9/.25");
        check(
            "tags",
            RaccoonRegistry.isBreedingFood(new ItemStack(Items.bread))
                && RaccoonRegistry.isTamingFood(new ItemStack(Items.egg))
                && RaccoonRegistry.dissolves(new ItemStack(Items.sugar))
                && RaccoonRegistry.isFood(new ItemStack(Items.rotten_flesh))
                && !RaccoonRegistry.isFood(new ItemStack(Items.stick)),
            "food/breed/tame/dissolve");
        r.setGrowingAge(-24000);
        check("baby_center", r.posX == x + .5 && r.posZ == z + .5 && r.width < .5, "center retained");
        world.setBlock(x, 181, z, Blocks.water, 0, 2);
        check("baby_water_query", r.handleWaterMovement(), "small collision box detects water");
        world.setBlockToAir(x, 181, z);
        r.handleWaterMovement();
        r.setGrowingAge(0);
        NBTTagCompound empty = new NBTTagCompound();
        r.readEntityFromNBT(empty);
        r.setPosition(x + .5, 181, z + .5);
        r.setHealth(9);
        check("missing_nbt", r.getCarpetColor() == -1 && r.getCommand() == 0, "no free carpet");
        FakePlayer player = FakePlayerFactory
            .get(world, new GameProfile(UUID.fromString("5ca10bd1-0299-4d15-a245-e813de3e73cd"), "RaccoonQaPlayer"));
        player.setPosition(r.posX, r.posY, r.posZ + 1);
        player.capabilities.isCreativeMode = false;
        r.setTamed(true);
        r.func_152115_b(
            player.getUniqueID()
                .toString());
        r.setHealth(1);
        player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(Items.apple, 5);
        check(
            "heal_once",
            r.interact(player) && r.getHealth() == 9 && player.getHeldItem().stackSize == 4 && r.getHeldItem() == null,
            "5->4,heal10");
        player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(Blocks.carpet, 3, 14);
        check(
            "carpet_once",
            r.interact(player) && r.getCarpetColor() == 14 && player.getHeldItem().stackSize == 2,
            "red");
        check("same_carpet_no_consume", !r.interact(player) && player.getHeldItem().stackSize == 2, "same color");
        player.capabilities.isCreativeMode = true;
        player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(Blocks.carpet, 2, 11);
        check(
            "creative_carpet",
            r.interact(player) && r.getCarpetColor() == 11 && player.getHeldItem().stackSize == 2,
            "creative retains");
        player.capabilities.isCreativeMode = false;
        player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(Items.shears);
        check(
            "shear_carpet",
            r.interact(player) && r.getCarpetColor() == -1
                && player.getHeldItem()
                    .getItemDamage() == 0,
            "remove");
        player.inventory.mainInventory[player.inventory.currentItem] = null;
        r.interact(player);
        check("follow_command", r.getCommand() == 1 && !r.isSitting(), "follow");
        r.interact(player);
        check("sit_command", r.getCommand() == 2 && r.isSitting(), "sit");
        cancelDamage = r;
        float hp = r.getHealth();
        r.attackEntityFrom(DamageSource.magic, 2);
        check("cancel_keeps_sit", r.getHealth() == hp && r.isSitting(), "LivingHurt veto");
        cancelDamage = null;
        r.hurtResistantTime = 0;
        r.attackEntityFrom(DamageSource.magic, 2);
        check("hurt_unsits", !r.isSitting(), "accepted");
        r.setCommand(0);
        r.giveFood(new ItemStack(Items.egg, 4), player.getUniqueID(), 100);
        r.setCarpetColor(5);
        r.stealCooldown = 42000;
        NBTTagCompound save = new NBTTagCompound();
        r.writeEntityToNBT(save);
        EntityRaccoon restored = raccoon(8.5, .5, true);
        restored.readEntityFromNBT(save);
        check(
            "reload_transaction",
            restored.getHeldItem().stackSize == 1 && restored.getCarpetColor() == 5
                && restored.stealCooldown == 42000
                && save.getString("EggThrower")
                    .equals(
                        player.getUniqueID()
                            .toString())
                && restored.lookForWaterBeforeEatingTimer == 100,
            "held/feeder/timer");
        r.setCurrentItemOrArmor(0, null);
        r.setTamed(false);
        r.setHealth(1);
        r.giveFood(new ItemStack(Items.egg), player.getUniqueID(), 100);
        for (int i = 0; i < 100; i++) r.onLivingUpdate();
        check("dry_food_wait", r.getHeldItem() != null && r.getHealth() == 1, "100ticks");
        r.onLivingUpdate();
        check("dry_food_not_tame", r.getHeldItem() == null && r.getHealth() == 9 && !r.isTamed(), "101ticks, no wash");
        r.setHealth(1);
        r.giveFood(new ItemStack(Items.sugar), null, 1);
        r.consumeHeld(true);
        check("sugar_no_heal", r.getHealth() == 1 && r.getHeldItem() == null, "dissolves");
        int tames = 0;
        for (int i = 0; i < 500; i++) {
            r.setTamed(false);
            r.giveFood(new ItemStack(Items.egg), player.getUniqueID(), 0);
            r.consumeHeld(true);
            if (r.isTamed()) tames++;
        }
        check("washed_egg_probability", tames > 110 && tames < 190, "tames=" + tames + "/500");
        r.setTamed(false);
        r.setPosition(x + .5, 181, z + .5);
        r.stealCooldown = 0;
        EntityItem food = add(new EntityItem(world, 0, 0, 0, new ItemStack(Items.apple, 4)), 1, .5);
        food.delayBeforeCanPickup = 0;
        check(
            "pickup_one",
            r.takeDroppedItem(food) && food.getEntityItem().stackSize == 3 && r.getHeldItem().stackSize == 1,
            "4->3/1");
        check("pickup_no_repeat", !r.takeDroppedItem(food) && food.getEntityItem().stackSize == 3, "occupied");
        r.setCurrentItemOrArmor(0, null);
        world.setBlock(x + 1, 181, z, Blocks.chest, 0, 2);
        TileEntityChest chest = (TileEntityChest) world.getTileEntity(x + 1, 181, z);
        chest.setInventorySlotContents(26, new ItemStack(Items.apple, 4));
        cancelLoot = true;
        check(
            "chest_veto",
            !RaccoonGoals.takeInventory(r, chest) && chest.getStackInSlot(26).stackSize == 4,
            "unchanged");
        cancelLoot = false;
        check(
            "chest_last_slot",
            RaccoonGoals.takeInventory(r, chest) && chest.getStackInSlot(26).stackSize == 3
                && r.getHeldItem().stackSize == 1,
            "last eligible slot");
        r.setCurrentItemOrArmor(0, null);
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "false");
        check("grief_veto", !RaccoonGoals.takeInventory(r, chest), "gamerule");
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "true");
        chest.setInventorySlotContents(26, null);
        world.setBlockToAir(x + 1, 181, z);
        EntityVillager villager = add(new EntityVillager(world), .5, 1.5);
        RattlesnakeQaCommand.freeze(villager);
        MerchantRecipeList offers = villager.getRecipes(null);
        offers.clear();
        MerchantRecipe trade = new MerchantRecipe(new ItemStack(Items.emerald, 2), new ItemStack(Items.bread, 5));
        offers.add(trade);
        cancelLoot = true;
        check(
            "trade_veto",
            !RaccoonGoals.takeTrade(r, villager) && trade.writeToTags()
                .getInteger("uses") == 0,
            "unchanged");
        cancelLoot = false;
        check(
            "trade_once",
            RaccoonGoals.takeTrade(r, villager) && trade.writeToTags()
                .getInteger("uses") == 1
                && r.getHeldItem().stackSize == 1
                && trade.getItemToSell().stackSize == 5
                && r.stealCooldown >= 24000,
            "one use independent copy");
        r.setCurrentItemOrArmor(0, null);
        r.stealCooldown = 0;
        EntityIronGolem golem = add(new EntityIronGolem(world), 4.5, 1.5);
        check("golem_veto", !RaccoonGoals.takeTrade(r, villager), "nearby golem");
        golem.setDead();
        while (!trade.isRecipeDisabled()) trade.incrementToolUses();
        check("sold_out_veto", !RaccoonGoals.takeTrade(r, villager), "disabled trade");
        player.inventory.armorInventory[3] = new ItemStack(ModItems.FRONTIER_CAP);
        player.setSneaking(true);
        double base = player.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue();
        for (int i = 0; i < 100; i++) FrontierCapHandler.update(player);
        check(
            "cap_no_stack",
            Math.abs(
                player.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue() - base
                    - .1)
                < 1E-6,
            "+.1 once");
        player.setSneaking(false);
        FrontierCapHandler.update(player);
        check(
            "cap_unsneak_cleanup",
            player.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getModifier(FrontierCapHandler.SPEED_ID) == null,
            "removed");
        player.setSneaking(true);
        FrontierCapHandler.update(player);
        player.inventory.armorInventory[3] = null;
        FrontierCapHandler.update(player);
        check(
            "cap_unequip_cleanup",
            player.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getModifier(FrontierCapHandler.SPEED_ID) == null,
            "removed");
        player.setSneaking(false);
        player.inventory.clearInventory(null, -1);
        turtleRaid();
    }

    private void turtleRaid() {
        final int ex = x + 15, ez = z - 15;
        RaccoonRegistry.TurtleEggProvider provider = new RaccoonRegistry.TurtleEggProvider() {

            public boolean matches(net.minecraft.world.World w, int bx, int by, int bz) {
                return w == world && bx == ex && by == 181 && bz == ez && w.getBlock(bx, by, bz) == Blocks.dragon_egg;
            }

            public String progressSound() {
                return null;
            }

            public String breakSound() {
                return null;
            }
        };
        RaccoonRegistry.registerTurtleEggs(provider);
        try {
            world.setBlock(ex, 181, ez, Blocks.dragon_egg, 0, 2);
            EntityRaccoon r = raccoon(15.5, -14.5, true);
            r.setPosition(ex + .5, 182, ez + .5);
            r.onGround = true;
            for (int run = 0; run < 2; run++) {
                org.fentanylsolutions.mobrewind.common.entity.ai.RaccoonTurtleEggGoal goal = new org.fentanylsolutions.mobrewind.common.entity.ai.RaccoonTurtleEggGoal(
                    r);
                boolean found = false;
                for (int i = 0; i < 540 && !found; i++) found = goal.shouldExecute();
                check(
                    "egg_provider_target_" + run,
                    found,
                    "private coordinate-limited provider, not real turtle geometry");
                cancelEgg = run == 0;
                goal.startExecuting();
                for (int i = 0; i < 61; i++) goal.updateTask();
                check(
                    "egg_windup_" + run,
                    world.getBlock(ex, 181, ez) == Blocks.dragon_egg,
                    "61updates before removal");
                goal.updateTask();
                check(
                    "egg_break_" + run,
                    world.getBlock(ex, 181, ez) == (run == 0 ? Blocks.dragon_egg : Blocks.air),
                    "veto=" + cancelEgg);
                goal.resetTask();
            }
            r.setDead();
        } finally {
            cancelEgg = false;
            world.setBlockToAir(ex, 181, ez);
            RaccoonRegistry.unregisterTurtleEggs(provider);
        }
    }

    @SubscribeEvent
    public void breakEgg(net.minecraftforge.event.world.BlockEvent.BreakEvent event) {
        if (cancelEgg && event.world == world && event.x == x + 15 && event.y == 181 && event.z == z - 15)
            event.setCanceled(true);
    }

    private void next(int value) {
        clean();
        stage = value;
        ticks = 0;
        firstWash = finishWash = -1;
        foodEarly = false;
        if (stage <= 2) {
            for (int dx = 2; dx <= 10; dx++)
                for (int dz = -8; dz <= 8; dz++) world.setBlock(x + dx, 180, z + dz, Blocks.water, 0, 2);
            raccoon = raccoon(1.5, .5, false);
            raccoon.setHealth(1);
            raccoon.giveFood(new ItemStack(stage == 1 ? Items.egg : Items.sugar), null, 100);
        } else if (stage == 3) {
            raccoon = raccoon(-8.5, .5, false);
            mate = raccoon(-3.5, .5, false);
            raccoon.func_146082_f(null);
            mate.func_146082_f(null);
            for (int i = 0; i < 4; i++) add(new EntityItem(world, 0, 0, 0, new ItemStack(Items.bread, 3)), -12.5, i);
        } else if (stage == 4) {
            raccoon = raccoon(-10.5, .5, false);
            cow = add(new EntityCow(world), -6.5, .5);
            RattlesnakeQaCommand.freeze(cow);
            cow.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                .setBaseValue(200);
            cow.setHealth(200);
            raccoon.setAttackTarget(cow);
        } else if (stage == 5) {
            raccoon = raccoon(-8.5, -12.5, false);
            world.setBlock(x - 3, 181, z - 12, Blocks.chest, 0, 2);
            liveChest = (TileEntityChest) world.getTileEntity(x - 3, 181, z - 12);
            liveChest.setInventorySlotContents(26, new ItemStack(Items.apple, 4));
        } else {
            if (liveChest != null) {
                liveChest.setInventorySlotContents(26, null);
                world.setBlockToAir(liveChest.xCoord, liveChest.yCoord, liveChest.zCoord);
            }
            liveChest = null;
            raccoon = raccoon(-8.5, -12.5, false);
            liveVillager = add(new EntityVillager(world), -3.5, -12.5);
            RattlesnakeQaCommand.freeze(liveVillager);
            MerchantRecipeList offers = liveVillager.getRecipes(null);
            offers.clear();
            offers.add(new MerchantRecipe(new ItemStack(Items.emerald, 2), new ItemStack(Items.bread, 5)));
        }
        MobRewind.LOG.info("[RaccoonQA] STAGE " + stage);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent event) {
        if (event.entityLiving == cancelDamage) event.setCanceled(true);
    }

    @SubscribeEvent
    public void loot(RaccoonLootEvent event) {
        if (cancelLoot && owned.contains(event.entityLiving)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || stage == 0) return;
        try {
            ticks++;
            if (stage == 3 && raccoon.isInLove() && raccoon.getHeldItem() != null) foodEarly = true;
            if (stage <= 2) {
                if (raccoon.isWashing() && firstWash < 0) firstWash = ticks;
                if (raccoon.getHeldItem() == null && finishWash < 0) finishWash = ticks;
                if (finishWash >= 0 || ticks >= 600) {
                    int elapsed = finishWash - firstWash;
                    check(
                        "wash_" + stage,
                        firstWash >= 0 && finishWash > 0
                            && elapsed >= (stage == 1 ? 199 : 39)
                            && elapsed <= (stage == 1 ? 203 : 43),
                        "start=" + firstWash + " finish=" + finishWash + " elapsed=" + elapsed);
                    check(
                        "wash_health_" + stage,
                        raccoon.getHealth() == (stage == 1 ? 9 : 1),
                        "hp=" + raccoon.getHealth());
                    next(stage + 1);
                }
            } else if (stage == 3 && ticks >= 160) {
                int babies = 0;
                for (Object raw : world
                    .getEntitiesWithinAABB(EntityRaccoon.class, raccoon.boundingBox.expand(20, 4, 20))) {
                    EntityRaccoon baby = (EntityRaccoon) raw;
                    if (baby.isChild()) {
                        babies++;
                        if (!owned.contains(baby)) owned.add(baby);
                    }
                }
                check("breed_over_dropped_food", babies == 1, "babies=" + babies);
                check("no_food_during_love", !foodEarly, "breeding path not preempted");
                next(4);
            } else if (stage == 4 && ticks >= 240) {
                check("melee_full_ai", raccoon.isEntityAlive() && cow.getHealth() < 200, "victimHp=" + cow.getHealth());
                next(5);
            } else if (stage == 5 && (liveChest.getStackInSlot(26).stackSize < 4 || ticks >= 400)) {
                check(
                    "chest_full_ai",
                    liveChest.getStackInSlot(26).stackSize == 3,
                    "remaining=" + liveChest.getStackInSlot(26).stackSize);
                check("chest_closes", liveChest.numPlayersUsing == 0, "openUsers=" + liveChest.numPlayersUsing);
                next(6);
            } else if (stage == 6 && (raccoon.stealCooldown > 0 || ticks >= 600)) {
                check(
                    "villager_full_ai",
                    raccoon.stealCooldown > 0 && ((MerchantRecipe) liveVillager.getRecipes(null)
                        .get(0)).writeToTags()
                            .getInteger("uses")
                        == 1,
                    "cooldown=" + raccoon.stealCooldown);
                finish();
            }
        } catch (Throwable error) {
            fail(error);
        }
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[RaccoonQA] " + (ok ? "PASS " : "FAIL ") + name + " " + detail);
    }

    private void clean() {
        for (Entity entity : owned) entity.setDead();
        owned.clear();
        clearArenaItems();
    }

    private void clearArenaItems() {
        if (world == null) return;
        // This command owns only this explicitly disposable arena, including leftovers from earlier QA runs.
        for (Object raw : world.getEntitiesWithinAABB(
            EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 25, 178, z - 25, x + 26, 189, z + 26))) {
            ((EntityItem) raw).setDead();
        }
    }

    private void finish() {
        clean();
        cancelLoot = false;
        cancelDamage = null;
        stage = 0;
        lease.close();
        if (world != null) world.getGameRules()
            .setOrCreateGameRule("mobGriefing", Boolean.toString(oldGrief));
        MobRewind.LOG.info("[RaccoonQA] SUMMARY passed=" + passed + " failed=" + failed);
    }

    private void fail(Throwable error) {
        failed++;
        MobRewind.LOG.error("[RaccoonQA] EXCEPTION", error);
        finish();
    }
}

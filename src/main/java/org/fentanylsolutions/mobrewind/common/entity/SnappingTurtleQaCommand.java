package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.snappingturtle.SnappingTurtleRegistry;
import org.fentanylsolutions.mobrewind.api.snappingturtle.SnappingTurtleShearEvent;
import org.fentanylsolutions.mobrewind.common.event.SpikedTurtleShellHandler;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.common.item.SpikedTurtleShellRecipe;
import org.fentanylsolutions.mobrewind.mixins.early.minecraft.AccessorEntityAITasks;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Native source-timing, protected inventory and independently ticking movement fixtures. */
public final class SnappingTurtleQaCommand extends CommandBase {

    private final QaChunkLease lease = new QaChunkLease();
    private final List<QaChunkLease> searchMargins = new ArrayList<>();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private int x, z, ticks, passed, failed;
    private boolean active, provider, vetoDrop, vetoShear, reenter;
    private EntityLivingBase vetoVictim;
    private FakePlayer player;
    private EntityAlligatorSnappingTurtle walker, hunter, parentA, parentB, protectedTurtle;
    private EntityCow huntingVictim;
    private boolean sawBaby;
    private double startX, startZ, minY, maxY, maxSpeed;
    private float yaw, maxYaw;

    public String getCommandName() {
        return "mobrewind_snappingturtleqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_snappingturtleqa <start|status|cleanup>";
    }

    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        MinecraftForge.EVENT_BUS.register(this);
        SnappingTurtleRegistry.registerSeagrass(() -> active && provider ? new ItemStack(Items.stick) : null);
        SnappingTurtleRegistry.registerTurtleHelmet(s -> active && provider && s.getItem() == Items.leather_helmet);
    }

    public void processCommand(ICommandSender sender, String[] args) {
        String action = args.length == 0 ? "status" : args[0];
        if (action.equals("start")) {
            if (active) throw new CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = ((world.getSpawnPoint().posX + 5000) >> 4) * 16 + 8;
            z = ((world.getSpawnPoint().posZ + 5000) >> 4) * 16 + 8;
            active = true;
            ticks = passed = failed = 0;
            try {
                lease.around(world, x, z);
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (dx != 0 || dz != 0) {
                    QaChunkLease margin = new QaChunkLease();
                    searchMargins.add(margin);
                    margin.around(world, x + dx * 64, z + dz * 64);
                }
                // Hodgepodge checks the entire follow-range+16 path cache, not just the arena entity chunks.
                for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++)
                    world.theChunkProviderServer.loadChunk((x >> 4) + dx, (z >> 4) + dz);
                for (int dx = -31; dx <= 31; dx++) for (int dz = -31; dz <= 31; dz++) for (int y = 179; y <= 202; y++)
                    world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.stone : Blocks.air, 0, 2);
                immediate();
                cleanup();
                setupLive();
                MobRewind.LOG.info("[SnappingTurtleQA] LIVE_START");
            } catch (Throwable t) {
                fail(t);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[SnappingTurtleQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        if (e instanceof EntityLiving) ((EntityLiving) e).func_110163_bv();
        world.spawnEntityInWorld(e);
        owned.add(e);
        return e;
    }

    private EntityAlligatorSnappingTurtle turtle(double dx, double y, double dz, boolean frozen) {
        EntityAlligatorSnappingTurtle t = add(new EntityAlligatorSnappingTurtle(world), dx, y, dz);
        t.setCustomNameTag("SnappingTurtleTraceQA");
        if (frozen) RattlesnakeQaCommand.freeze(t);
        return t;
    }

    private void timer(EntityAlligatorSnappingTurtle t, String key, int value) {
        NBTTagCompound n = new NBTTagCompound();
        t.writeEntityToNBT(n);
        n.setInteger(key, value);
        t.readEntityFromNBT(n);
    }

    private void reset(EntityLivingBase e) {
        e.setHealth(e.getMaxHealth());
        e.setAbsorptionAmount(0);
        e.hurtResistantTime = e.hurtTime = 0;
        e.motionX = e.motionY = e.motionZ = 0;
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[SnappingTurtleQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void pool(int dx, int dz, int radius) {
        for (int a = -radius; a <= radius; a++) for (int b = -radius; b <= radius; b++)
            for (int y = 180; y <= 183; y++) world.setBlock(x + dx + a, y, z + dz + b, Blocks.water, 0, 2);
    }

    private void immediate() throws Exception {
        EntityAlligatorSnappingTurtle t = turtle(.5, 180, .5, true);
        protectedTurtle = t;
        check(
            "attributes",
            t.getMaxHealth() == 18 && t.getTotalArmorValue() == 8
                && t.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue() == 4
                && t.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                    .getBaseValue() == .7,
            "18/8/4/.7");
        check("dimensions", t.width == 1.25F && t.height == .65F && t.stepHeight == 1, "adult");
        t.setGrowingAge(-24000);
        check(
            "baby_collider",
            Math.abs(t.width - .375) < 1E-6 && Math.abs(t.height - .195) < 1E-6 && t.posX == x + .5,
            ".3 centered");
        t.setGrowingAge(0);
        check(
            "cod_only",
            t.isBreedingItem(new ItemStack(Items.fish, 1, 0)) && !t.isBreedingItem(new ItemStack(Items.fish, 1, 1))
                && !t.isBreedingItem(new ItemStack(Items.wheat)),
            "exact");
        check("offspring", t.createChild(t) instanceof EntityAlligatorSnappingTurtle, "native child");
        t.onSpawnWithEgg(null);
        check("spawn_random", t.getMoss() <= 5 && t.getTurtleScale() >= .8 && t.getTurtleScale() <= 1, "moss/scale");
        t.setTurtleScale(Float.NaN);
        check("scale_sanitize", t.getTurtleScale() == 1, "finite");
        EntityCow cow = add(new EntityCow(world), 1.5, 180, .5);
        RattlesnakeQaCommand.freeze(cow);
        check(
            "target_species",
            t.validVictim(cow) && !t.validVictim(new EntityAlligatorSnappingTurtle(world)),
            "source ambush");
        check("melee_goal_no_early_damage", t.attackEntityAsMob(cow) && cow.getHealth() == 10, "animation owns damage");
        t.setAttackTarget(cow);
        int first = -1, hits = 0;
        float health = cow.getHealth();
        for (int i = 0; i < 27; i++) {
            t.setPosition(x + .5, 180, z + .5);
            cow.setPosition(x + 1.5, 180, z + .5);
            t.motionX = t.motionY = t.motionZ = cow.motionX = cow.motionY = cow.motionZ = 0;
            cow.onUpdate();
            t.onLivingUpdate();
            if (cow.getHealth() < health) {
                hits++;
                if (first < 0) first = i;
                health = cow.getHealth();
            }
        }
        check(
            "bite_timeline",
            first == 9 && hits == 2 && cow.getHealth() == 2,
            "first=" + first + " hits=" + hits + " hp=" + cow.getHealth());
        t.setAttackTarget(null);
        reset(cow);
        t.setGrowingAge(-24000);
        check("baby_bite", t.bite(cow) && cow.getHealth() == 9, "one");
        t.setGrowingAge(0);
        reset(cow);
        vetoVictim = cow;
        check("bite_veto", !t.bite(cow) && cow.getHealth() == 10 && cow.motionX == 0, "protected");
        vetoVictim = null;
        reset(cow);
        world.setBlock(x + 1, 180, z, Blocks.stone, 0, 2);
        check("bite_wall", !t.bite(cow), "eye blocked");
        world.setBlockToAir(x + 1, 180, z);
        reset(t);
        t.attackEntityFrom(DamageSource.causeMobDamage(cow), 4);
        check("modern_armor", Math.abs(t.getHealth() - 14.96) < 1E-4, "4 ->3.04");
        reset(t);
        vetoVictim = t;
        check(
            "incoming_veto",
            !t.attackEntityFrom(DamageSource.causeMobDamage(cow), 4) && t.getHealth() == 18
                && t.motionX == 0
                && t.motionY == 0,
            "no rejected impulse");
        vetoVictim = null;
        reset(t);
        t.onGround = true;
        t.knockBack(cow, 1, 1, 0);
        check("resistance_deterministic", Math.abs(t.motionX + .12) < 1E-6 && Math.abs(t.motionY - .12) < 1E-6, ".7");
        reset(t);
        t.setAttackTarget(cow);
        t.chaseTime = 40;
        cow.setPosition(x + 20.5, 180, z + .5);
        for (int i = 0; i < 20 && t.chaseTime >= 0; i++) t.onLivingUpdate();
        check("chase_abandon", t.chaseTime == -50 && t.getAttackTarget() == null, "far >40 chase=" + t.chaseTime);
        for (int i = 0; i < 49; i++) t.onLivingUpdate();
        check("cooldown_49", t.chaseTime == -1, "49");
        t.onLivingUpdate();
        check("cooldown_50", t.chaseTime == 0, "50");
        pool(-10, -10, 4);
        t.setPosition(x - 9.5, 181, z - 9.5);
        t.handleWaterMovement();
        timer(t, "WaitTime2", 0);
        t.onLivingUpdate();
        check("water_wait", t.isWaiting(), "immediate");
        timer(t, "WaitTime", 1499);
        t.setWaiting(true);
        t.onLivingUpdate();
        check("wait_1500", t.isWaiting() && t.getWaitTime() == 1500, "boundary");
        t.onLivingUpdate();
        check("wait_1501", !t.isWaiting() && t.getTimeUntilWait() == 1500, "boundary");
        t.setMoss(3);
        timer(t, "MossTime", 11999);
        t.onLivingUpdate();
        check("moss_12000", t.getMoss() == 3, "not yet");
        t.onLivingUpdate();
        check("moss_12001", t.getMoss() == 4 && t.getMossTime() == 0, "grows");
        t.setMoss(10);
        timer(t, "MossTime", 12000);
        t.onLivingUpdate();
        check("moss_cap", t.getMoss() == 10, "10");
        t.setWaiting(false);
        timer(t, "WaitTime2", 1000);
        t.motionX = .2;
        t.motionY = .1;
        t.motionZ = .3;
        t.setAIMoveSpeed(0);
        t.moveEntityWithHeading(0, 0);
        check(
            "water_drag_sink",
            Math.abs(t.motionX - .08) < 1E-6 && Math.abs(t.motionY + .04) < 1E-6 && Math.abs(t.motionZ - .12) < 1E-6,
            ".4 /-.08");
        t.setPosition(x + .5, 180, z + .5);
        t.handleWaterMovement();
        t.setWaiting(true);
        t.onLivingUpdate();
        check("land_wait_clears", !t.isWaiting(), "intentional source fix");
        NBTTagCompound saved = new NBTTagCompound();
        t.setMoss(8);
        t.setTurtleScale(.87F);
        timer(t, "MossTime", 42);
        t.writeEntityToNBT(saved);
        EntityAlligatorSnappingTurtle restored = turtle(4.5, 180, 4.5, true);
        restored.readEntityFromNBT(saved);
        check(
            "nbt_roundtrip",
            restored.getMoss() == 8 && restored.getMossTime() == 42 && restored.getTurtleScale() == .87F,
            "durable timers");
        restored.readEntityFromNBT(new NBTTagCompound());
        check("blank_nbt_scale", restored.getTurtleScale() == 1, "not invisible");
        player = new FakePlayer(
            world,
            new GameProfile(UUID.fromString("a4ce4892-1972-4c64-8318-4fca81e882a4"), "SnappingTurtleQA")) {

            @Override
            public boolean isEntityInvulnerable() {
                return false;
            }
        };
        player.playerNetServerHandler = new NetHandlerPlayServer(
            MinecraftServer.getServer(),
            new NetworkManager(false),
            player);
        player.setPosition(x + .5, 180, z + 1.5);
        world.playerEntities.add(player);
        java.lang.reflect.Field shield = net.minecraft.entity.player.EntityPlayerMP.class
            .getDeclaredField("field_147101_bU");
        shield.setAccessible(true);
        shield.setInt(player, 0);
        ItemStack shears = new ItemStack(Items.shears);
        player.inventory.mainInventory[player.inventory.currentItem] = shears;
        provider = false;
        t.setMoss(10);
        check(
            "absent_provider_no_mutation",
            !t.shearProtected(player, shears) && t.getMoss() == 10 && shears.getItemDamage() == 0,
            "exact seagrass gate");
        provider = true;
        vetoShear = true;
        check(
            "shear_event_veto",
            !t.shearProtected(player, shears) && t.getMoss() == 10 && shears.getItemDamage() == 0,
            "transaction");
        vetoShear = false;
        t.writeEntityToNBT(saved);
        ItemStack pending = ItemStack.loadItemStackFromNBT(saved.getCompoundTag("PendingShear"));
        check("pending_payout_saved", pending != null, "no random reroll after veto/reload");
        vetoDrop = true;
        check(
            "shear_join_veto",
            !t.shearProtected(player, shears) && t.getMoss() == 10 && shears.getItemDamage() == 0,
            "world veto");
        vetoDrop = false;
        reenter = true;
        int before = countItems();
        check(
            "shear_success",
            t.shearProtected(player, shears) && t.getMoss() == 0 && shears.getItemDamage() == 1,
            "one transaction");
        reenter = false;
        check("shear_no_reentrant_dupe", countItems() == before + 1, "one payout");
        t.setMoss(1);
        player.capabilities.isCreativeMode = true;
        check("creative_shear", t.shearProtected(player, shears) && shears.getItemDamage() == 1, "no wear");
        player.capabilities.isCreativeMode = false;
        t.setMoss(1);
        check(
            "automation_owns_payout",
            t.onSheared(shears, world, x, 180, z, 3)
                .isEmpty() && t.getMoss() == 0,
            "no second stack");
        helmet(cow);
        t.setMoss(10);
        t.setPosition(x + .5, 180, z + 1.5);
        world.setBlock(x, 180, z, Blocks.dispenser, 3, 2);
        ItemStack dispenserShears = new ItemStack(Items.shears);
        net.minecraft.dispenser.IBehaviorDispenseItem dispenser = (net.minecraft.dispenser.IBehaviorDispenseItem) net.minecraft.block.BlockDispenser.dispenseBehaviorRegistry
            .getObject(Items.shears);
        vetoDrop = true;
        dispenser.dispense(new net.minecraft.block.BlockSourceImpl(world, x, 180, z), dispenserShears);
        vetoDrop = false;
        check(
            "dispenser_veto",
            t.getMoss() == 10 && dispenserShears.getItemDamage() == 0 && dispenserShears.stackSize == 1,
            "no loss");
        dispenser.dispense(new net.minecraft.block.BlockSourceImpl(world, x, 180, z), dispenserShears);
        check(
            "dispenser_success",
            t.getMoss() == 0 && dispenserShears.getItemDamage() == 1 && dispenserShears.stackSize == 1,
            "protected reward plus wear");
        world.setBlockToAir(x, 180, z);
        provider = false;
    }

    private int countItems() {
        int count = 0;
        for (Entity e : owned)
            if (e instanceof EntityItem && !e.isDead) count += ((EntityItem) e).getEntityItem().stackSize;
        return count;
    }

    private void helmet(EntityCow cow) {
        ItemStack helmet = new ItemStack(ModItems.SPIKED_TURTLE_SHELL);
        player.setCurrentItemOrArmor(4, helmet);
        player.setPosition(x + .5, 180, z + .5);
        check(
            "helmet_material",
            helmet.getMaxDamage() == 455 && ((net.minecraft.item.ItemArmor) helmet.getItem()).damageReduceAmount == 3
                && helmet.getItem()
                    .getItemEnchantability() == 30,
            "455/3/30");
        check(
            "helmet_repair",
            helmet.getItem()
                .getIsRepairable(helmet, new ItemStack(ModItems.SPIKED_SCUTE)),
            "scute");
        SpikedTurtleShellHandler.update(player);
        check(
            "helmet_breath",
            player.getActivePotionEffect(Potion.waterBreathing)
                .getDuration() == 310,
            "eyes dry");
        player.setPosition(x - 9.5, 181, z - 9.5);
        player.handleWaterMovement();
        player.onEntityUpdate();
        SpikedTurtleShellHandler.update(player);
        check(
            "helmet_submerged_countdown",
            player.getActivePotionEffect(Potion.waterBreathing)
                .getDuration() == 309,
            "eyes wet, not refreshed");
        player.setPosition(x + .5, 180, z + .5);
        player.handleWaterMovement();
        check(
            "helmet_resist",
            Math.abs(
                player.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                    .getAttributeValue() - .2)
                < 1E-6,
            "attribute");
        reset(player);
        reset(cow);
        cow.setPosition(x + 1.5, 180, z + .5);
        player.attackEntityFrom(DamageSource.causeMobDamage(cow), 4);
        check(
            "helmet_real_armor",
            Math.abs(player.getHealth() - (20 - EntityAlligatorSnappingTurtle.armoredDamage(4, 3, 1))) < 1E-4,
            "hp=" + player.getHealth());
        check(
            "helmet_retaliation",
            cow.getHealth() == 9 && cow.getAITarget() == player,
            "accepted owner-attributed thorns");
        reset(player);
        reset(cow);
        vetoVictim = player;
        player.attackEntityFrom(DamageSource.causeMobDamage(cow), 4);
        vetoVictim = null;
        check("helmet_damage_veto", player.getHealth() == 20 && cow.getHealth() == 10, "no retaliation");
        reset(player);
        reset(cow);
        vetoVictim = cow;
        player.attackEntityFrom(DamageSource.causeMobDamage(cow), 4);
        vetoVictim = null;
        check(
            "helmet_retaliation_veto",
            cow.getHealth() == 10 && cow.motionX == 0 && cow.motionZ == 0,
            "no protected impulse");
        reset(player);
        reset(cow);
        player.setAbsorptionAmount(5);
        player.attackEntityFrom(DamageSource.causeMobDamage(cow), 4);
        check("helmet_absorption_accepted", player.getHealth() == 20 && cow.getHealth() == 9, "accepted absorption");
        reset(player);
        reset(cow);
        player.attackEntityFrom(DamageSource.causeThornsDamage(cow), 1);
        check("helmet_no_thorns_recursion", cow.getHealth() == 10, "bounded");
        reset(player);
        reset(cow);
        cow.setPosition(x + 8.5, 180, z + .5);
        player.attackEntityFrom(DamageSource.causeMobDamage(cow), 4);
        check("helmet_range", cow.getHealth() == 10, "nearby only");
        reset(player);
        int wearBefore = helmet.getItemDamage();
        player.attackEntityFrom(DamageSource.causeMobDamage(cow), 8);
        check("helmet_modern_wear", helmet.getItemDamage() == wearBefore + 2, "incoming8/4");
        reset(player);
        SpikedTurtleShellHandler.bonusKnockback(player, .5, 0);
        check("helmet_bonus_resistance", Math.abs(player.motionX - .4) < 1E-6, "modern enchantment impulse");
        EntityCow equipped = add(new EntityCow(world), 20.5, 180, 20.5);
        RattlesnakeQaCommand.freeze(equipped);
        equipped.setCurrentItemOrArmor(4, new ItemStack(ModItems.SPIKED_TURTLE_SHELL));
        equipped.attackEntityFrom(DamageSource.causeMobDamage(cow), 4);
        check(
            "helmet_nonplayer_armor",
            Math.abs(equipped.getHealth() - (10 - EntityAlligatorSnappingTurtle.armoredDamage(4, 3, 1))) < 1E-4,
            "ordinary mob wearing helmet");
        player.setCurrentItemOrArmor(4, null);
        SpikedTurtleShellHandler.update(player);
        check(
            "helmet_remove_resist",
            player.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                .getAttributeValue() == 0,
            "removed");
        InventoryCrafting grid = new InventoryCrafting(new Container() {

            public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer p) {
                return true;
            }
        }, 3, 3);
        for (int slot : new int[] { 0, 1, 2, 3, 5 })
            grid.setInventorySlotContents(slot, new ItemStack(ModItems.SPIKED_SCUTE));
        grid.setInventorySlotContents(4, new ItemStack(Items.leather_helmet));
        SpikedTurtleShellRecipe recipe = new SpikedTurtleShellRecipe();
        check("recipe_exact_fixture", recipe.matches(grid, world), "test provider, not installed acceptance");
        provider = false;
        check("recipe_missing_provider", !recipe.matches(grid, world), "no surrogate helmet");
        provider = true;
    }

    private void setupLive() {
        pool(-14, -14, 7);
        for (int a = -2; a <= 2; a++)
            for (int b = -6; b <= 6; b++) world.setBlock(x - 14 + a, 180, z - 14 + b, Blocks.stone, 0, 2);
        walker = turtle(-19.5, 180, -13.5, true);
        timer(walker, "WaitTime2", 1500);
        // Independent navigation fixture, not a lure masking random movement.
        startX = walker.posX;
        startZ = walker.posZ;
        minY = maxY = walker.posY;
        maxSpeed = 0;
        yaw = walker.rotationYaw;
        maxYaw = 0;
        hunter = turtle(12.5, 180, -12.5, false);
        huntingVictim = add(new EntityCow(world), 13.5, 180, -12.5);
        RattlesnakeQaCommand.freeze(huntingVictim);
        hunter.setAttackTarget(huntingVictim);
        parentA = turtle(10.5, 180, 12.5, false);
        parentB = turtle(13.5, 180, 12.5, false);
        parentA.func_146082_f(null);
        parentB.func_146082_f(null);
        sawBaby = false;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!active || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            if (ticks < 160) {
                walker.setAttackTarget(null);
                walker.setWaiting(false);
                walker.getNavigator()
                    .tryMoveToXYZ(x - 8.5, 181, z - 13.5, 1);
            }
            minY = Math.min(minY, walker.posY);
            maxY = Math.max(maxY, walker.posY);
            maxSpeed = Math.max(
                maxSpeed,
                Math.sqrt(
                    walker.motionX * walker.motionX + walker.motionY * walker.motionY
                        + walker.motionZ * walker.motionZ));
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(walker.rotationYaw - yaw)));
            yaw = walker.rotationYaw;
            for (Object o : world
                .getEntitiesWithinAABB(EntityAlligatorSnappingTurtle.class, parentA.boundingBox.expand(8, 4, 8))) {
                EntityAlligatorSnappingTurtle t = (EntityAlligatorSnappingTurtle) o;
                if (t.isChild()) {
                    sawBaby = true;
                    if (!owned.contains(t)) owned.add(t);
                }
            }
            for (EntityAlligatorSnappingTurtle t : new EntityAlligatorSnappingTurtle[] { walker, hunter, parentA,
                parentB }) {
                int moves = 0;
                for (net.minecraft.entity.ai.EntityAITasks.EntityAITaskEntry entry : ((AccessorEntityAITasks) (Object) t.tasks)
                    .mobrewind$getExecutingTaskEntries()) if ((entry.action.getMutexBits() & 1) != 0) moves++;
                if (moves > 1) check("exclusive_MOVE", false, "id=" + t.getEntityId());
            }
            if (ticks % 100 == 0) MobRewind.LOG.info(
                "[SnappingTurtleQA] LIVE tick={} walker={},{},{} height={}..{} speed={} yaw={} baby={}",
                ticks,
                walker.posX,
                walker.posY,
                walker.posZ,
                minY,
                maxY,
                maxSpeed,
                maxYaw,
                sawBaby);
            if (ticks % 100 == 0)
                for (EntityAlligatorSnappingTurtle t : new EntityAlligatorSnappingTurtle[] { hunter, parentA, parentB })
                    MobRewind.LOG.info(
                        "[SnappingTurtleQA] NAV id={} love={} target={} path={} updating={} speed={} tasks={}",
                        t.getEntityId(),
                        t.isInLove(),
                        t.getAttackTarget() == null ? -1
                            : t.getAttackTarget()
                                .getEntityId(),
                        t.getNavigator()
                            .getPath(),
                        t.getMoveHelper()
                            .isUpdating(),
                        t.getMoveHelper()
                            .getSpeed(),
                        ((AccessorEntityAITasks) (Object) t.tasks).mobrewind$getExecutingTaskEntries());
            if (ticks == 400) {
                check(
                    "live_uneven_travel",
                    walker.getDistanceSq(startX, 180, startZ) > 9,
                    "distance=" + walker.getDistanceSq(startX, 180, startZ));
                check(
                    "live_uneven_bounded",
                    minY >= 179.99 && maxY <= 184.5 && maxSpeed < 1 && walker.getHealth() == 18,
                    "height=" + minY + ".." + maxY + " speed=" + maxSpeed);
                check("live_yaw", maxYaw <= 10.01, "max=" + maxYaw);
                check("live_hunting", hunter.getHealth() == 18 && huntingVictim.isDead, "predation completes");
                check("live_breeding", sawBaby, "native child");
                finish();
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    @SubscribeEvent
    public void shear(SnappingTurtleShearEvent e) {
        if (active && e.entityLiving == protectedTurtle) {
            if (vetoShear) e.setCanceled(true);
            if (reenter)
                check("reentrant_rejected", !protectedTurtle.shearProtected(player, player.getHeldItem()), "lock");
        }
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && e.entityLiving == vetoVictim) e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (!active || e.world != world) return;
        if (vetoDrop && e.entity instanceof EntityItem) {
            e.setCanceled(true);
            return;
        }
        if ((e.entity instanceof EntityItem || e.entity instanceof net.minecraft.entity.item.EntityXPOrb)
            && Math.abs(e.entity.posX - x) < 32
            && Math.abs(e.entity.posZ - z) < 32
            && !owned.contains(e.entity)) owned.add(e.entity);
    }

    private void cleanup() {
        provider = vetoDrop = vetoShear = reenter = false;
        vetoVictim = null;
        protectedTurtle = null;
        for (Entity e : owned) if (!e.isDead) e.setDead();
        owned.clear();
        if (player != null) {
            world.playerEntities.remove(player);
            player = null;
        }
    }

    private void finish() {
        cleanup();
        lease.close();
        for (QaChunkLease margin : searchMargins) margin.close();
        searchMargins.clear();
        active = false;
        MobRewind.LOG.info("[SnappingTurtleQA] COMPLETE passed={} failed={}", passed, failed);
    }

    private void fail(Throwable t) {
        failed++;
        MobRewind.LOG.error("[SnappingTurtleQA] EXCEPTION", t);
        finish();
    }
}

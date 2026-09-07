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
import net.minecraft.inventory.ContainerDispenser;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.kangaroo.KangarooActionEvent;
import org.fentanylsolutions.mobrewind.api.kangaroo.KangarooActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.kangaroo.KangarooRegistry;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;
import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Native engine tests, including adversarial callbacks and unsteered 800-tick behavior. */
public final class KangarooQaCommand extends CommandBase {

    private final List<Entity> owned = new ArrayList<>();
    private final List<QaChunkLease> leases = new ArrayList<>();
    private WorldServer world;
    private FakePlayer player;
    private int x, z, passed, failed, ticks, hookMode, joinMode, bowls, births, helmetDrops, jumps;
    private boolean active, live, nested, mounted, bred, reachedWater;
    private Kind veto;
    private EntityLivingBase vetoHurt;
    private EntityKangaroo hunter, mother, joey, parentA, parentB, retaliator;
    private EntityCow prey, enemy, frozenPrey;
    private EntityKangaroo frozenHunter;
    private float lastYaw, maxYaw;
    private double maxRise, maxSpeed;

    @Override
    public String getCommandName() {
        return "mobrewind_kangarooqa";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_kangarooqa <start|status|cleanup>";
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
        if (mode.equals("start")) {
            if (active) throw new CommandException("Finish the active fixture first");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX - 7000;
            z = world.getSpawnPoint().posZ - 7000;
            passed = failed = ticks = bowls = births = helmetDrops = jumps = 0;
            maxYaw = 0;
            maxRise = maxSpeed = 0;
            mounted = bred = reachedWater = false;
            active = true;
            try {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    QaChunkLease l = new QaChunkLease();
                    leases.add(l);
                    l.around(world, x + dx * 64, z + dz * 64);
                }
                world.setWorldTime(6000);
                for (int dx = -48; dx <= 48; dx++)
                    for (int dz = -48; dz <= 48; dz++) for (int y = 178; y <= 190; y++) world.setBlock(
                        x + dx,
                        y,
                        z + dz,
                        y <= 179 ? Blocks.grass : Math.abs(dx) == 48 || Math.abs(dz) == 48 ? Blocks.stone : Blocks.air,
                        0,
                        2);
                player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "KangarooQa"));
                player.playerNetServerHandler = new NetHandlerPlayServer(
                    MinecraftServer.getServer(),
                    new NetworkManager(false),
                    player);
                player.setPosition(x, 180, z + 1);
                world.playerEntities.add(player);
                immediate();
                for (Entity e : new ArrayList<>(owned)) e.setDead();
                owned.clear();
                player.closeScreen();
                world.playerEntities.remove(player);
                setupLive();
            } catch (Throwable t) {
                error(t);
            }
        } else if (mode.equals("cleanup")) finish();
        s.addChatMessage(
            new ChatComponentText("KangarooQA active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        if (e instanceof EntityLiving) ((EntityLiving) e).func_110163_bv();
        if (!world.spawnEntityInWorld(e)) throw new IllegalStateException("Fixture spawn rejected");
        owned.add(e);
        return e;
    }

    private EntityKangaroo roo(double dx, double dz) {
        return add(new EntityKangaroo(world), dx, 180, dz);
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

    private ItemStack held(ItemStack s) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, s);
        return s;
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    private void check(String name, boolean ok, Object detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[KangarooQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private void tame(EntityKangaroo p) {
        p.setTamed(true);
        p.func_152115_b(
            player.getUniqueID()
                .toString());
    }

    private void isolated(EntityKangaroo p) {
        p.tasks.taskEntries.clear();
        p.targetTasks.taskEntries.clear();
    }

    private void frame(EntityKangaroo p, int n) {
        p.setAnimationTick(n);
        p.motionX = p.motionY = p.motionZ = 0;
        p.onGround = true;
        p.ticksExisted++;
        p.onLivingUpdate();
    }

    private void select(EntityKangaroo p, EntityLivingBase v) {
        p.setAnimation(IAnimatedEntity.NO_ANIMATION);
        p.setAttackTarget(v);
        if (!p.attackEntityAsMob(v)) throw new IllegalStateException("Fixture could not queue attack");
    }

    private int hitFrame(EntityKangaroo p) {
        return p.getAnimation() == EntityKangaroo.ANIMATION_KICK ? 8 : 6;
    }

    private NBTTagCompound save(EntityKangaroo p) {
        NBTTagCompound n = new NBTTagCompound();
        p.writeEntityToNBT(n);
        return n;
    }

    private void immediate() {
        EntityKangaroo p = roo(0, 0);
        isolated(p);
        check(
            "stats",
            p.getMaxHealth() == 22 && near(
                p.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue(),
                .5)
                && p.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue() == 4
                && p.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getAttributeValue() == 32,
            "22/.5/4/32");
        check("adult_box", near(p.width, 1.65F) && near(p.height, 1.5F), p.width + "/" + p.height);
        p.setCustomNameTag("\u00a76RoGeR");
        check("server_safe_name", p.isRoger(), "formatted exact source name on dedicated server");
        p.setCustomNameTag("RogerToo");
        check("exact_name", !p.isRoger(), "not substring");
        p.setCustomNameTag("");
        p.setGrowingAge(-24000);
        check("baby_box", near(p.width, .825F) && near(p.height, .75F), p.width + "/" + p.height);
        p.setGrowingAge(0);
        check(
            "clips",
            p.ANIMATION_EAT_GRASS.getDuration() == 30 && p.ANIMATION_KICK.getDuration() == 15
                && p.ANIMATION_PUNCH_L.getDuration() == 13
                && p.ANIMATION_PUNCH_R.getDuration() == 13,
            "30/15/13/13");
        check(
            "food_tags",
            KangarooRegistry.tameFood(new ItemStack(Items.carrot))
                && !KangarooRegistry.tameFood(new ItemStack(Items.apple))
                && p.isBreedingItem(new ItemStack(Blocks.deadbush))
                && p.isBreedingItem(new ItemStack(Blocks.tallgrass, 1, 1))
                && !p.isBreedingItem(new ItemStack(Blocks.tallgrass, 1, 2)),
            "carrot; dead bush and short grass, not fern");
        check(
            "plant_food",
            KangarooRegistry.nutrition(new ItemStack(Items.apple)) == 4
                && KangarooRegistry.nutrition(new ItemStack(Items.beef)) == 0,
            "4/0");
        check(
            "habitats",
            KangarooRegistry.habitat(BiomeGenBase.savanna) && KangarooRegistry.habitat(BiomeGenBase.mesa)
                && !KangarooRegistry.habitat(BiomeGenBase.plains),
            "canonical exact biome types");
        check("wall_immunity", !p.attackEntityFrom(DamageSource.inWall, 4) && p.getHealth() == 22, "real damage route");
        p.fall(40);
        check("natural_fall", p.getHealth() == 22, "native landing callback");
        check(
            "hurt_audio",
            "mobrewind:kangaroo_idle".equals(p.getHurtSound()) && p.getDeathSound()
                .equals(p.getHurtSound()),
            "source idle clips on hurt/death");
        for (int i = 0; i < 10; i++) {
            held(new ItemStack(Items.carrot));
            p.interact(player);
        }
        check("ten_carrots_wild", !p.isTamed() && p.getCarrotFeedings() == 10, p.getCarrotFeedings());
        EntityKangaroo loaded = roo(7, 0);
        loaded.readEntityFromNBT(save(p));
        check(
            "tame_progress_saved",
            loaded.getCarrotFeedings() == 10 && !loaded.isTamed(),
            "intentional OG unsaved-counter fix");
        loaded.setDead();
        ItemStack offering = held(new ItemStack(Items.carrot, 2));
        veto = Kind.TAME;
        check(
            "veto_carrot",
            !p.interact(player) && offering.stackSize == 2 && p.getCarrotFeedings() == 10,
            "no paid feeding");
        veto = null;
        hookMode = 1;
        held(new ItemStack(Items.carrot));
        check(
            "held_replaced",
            !p.interact(player) && player.getHeldItem()
                .getItem() == Items.stick && p.getCarrotFeedings() == 10,
            "callback owns replacement");
        hookMode = 0;
        hookMode = 2;
        offering = held(new ItemStack(Items.carrot));
        check(
            "held_nbt_edited",
            !p.interact(player) && offering.hasTagCompound() && offering.stackSize == 1 && p.getCarrotFeedings() == 10,
            "deep revalidation");
        hookMode = 0;
        hookMode = 3;
        nested = true;
        held(new ItemStack(Items.carrot));
        p.interact(player);
        check("nested_feed", !nested && p.getCarrotFeedings() == 11, "one payment");
        hookMode = 0;
        while (!p.isTamed() && p.getCarrotFeedings() < 16) {
            held(new ItemStack(Items.carrot));
            p.interact(player);
        }
        check(
            "tame_window",
            p.isTamed() && p.getCarrotFeedings() >= 11 && p.getCarrotFeedings() <= 16 && p.isOwner(player),
            p.getCarrotFeedings());
        held(null);
        p.interact(player);
        check("command_follow", p.getCommand() == 1, "0 to 1");
        p.interact(player);
        check("command_sit", p.getCommand() == 2 && p.forcedSit() && !p.shouldMove(), "1 to 2");
        p.interact(player);
        check("command_wander", p.getCommand() == 0 && !p.forcedSit(), "2 to 0");
        veto = Kind.COMMAND;
        check("command_veto", !p.interact(player) && p.getCommand() == 0, "unchanged");
        veto = null;
        p.setHealth(10);
        offering = held(new ItemStack(Items.apple, 2));
        p.interact(player);
        check("held_heal", p.getHealth() == 14 && player.getHeldItem().stackSize == 1, "nutrition once");
        held(new ItemStack(Items.beef));
        p.interact(player);
        check("held_meat_no_heal", p.getHealth() == 14 && player.getHeldItem().stackSize == 1, "meat excluded");
        p.setCommand(0);
        player.capabilities.isCreativeMode = true;
        offering = held(new ItemStack(Items.apple));
        p.interact(player);
        check(
            "creative_free",
            p.getHealth() == 18 && player.getHeldItem() == offering && offering.stackSize == 1,
            "heal without ammo");
        player.capabilities.isCreativeMode = false;
        p.setHealth(10);
        p.kangarooInventory.setInventorySlotContents(0, new ItemStack(Items.apple));
        p.kangarooInventory.setInventorySlotContents(8, new ItemStack(Items.bread));
        p.eatFromPouch();
        check(
            "last_pouch_food",
            p.getHealth() == 20 && p.kangarooInventory.getStackInSlot(0) != null
                && p.kangarooInventory.getStackInSlot(8) == null,
            "last matching slot and 2x nutrition");
        p.setHealth(10);
        veto = Kind.FEED;
        check(
            "pouch_food_veto",
            !p.eatFromPouch() && p.getHealth() == 10 && p.kangarooInventory.getStackInSlot(0).stackSize == 1,
            "unpaid");
        veto = null;
        p.kangarooInventory.setInventorySlotContents(0, null);
        p.kangarooInventory.setInventorySlotContents(4, new ItemStack(Items.mushroom_stew));
        p.eatFromPouch();
        check(
            "container_paid_outbox",
            p.getHealth() == 22 && p.pendingReturnCount() == 1 && p.kangarooInventory.getStackInSlot(4) == null,
            "bowl preserved");
        joinMode = 1;
        frame(p, 0);
        check("rejected_container_retained", p.pendingReturnCount() == 1 && bowls == 0, "join canceled");
        NBTTagCompound paid = save(p);
        p.readEntityFromNBT(paid);
        p.setNoAI(true);
        joinMode = 0;
        frame(p, 0);
        frame(p, 0);
        check("saved_return_once", p.pendingReturnCount() == 0 && bowls == 1, "NoAI delivers paid bowl exactly once");
        p.setNoAI(false);
        p.setPosition(x, 180, z);
        p.setHealth(10);
        p.setAnimation(p.ANIMATION_EAT_GRASS);
        frame(p, 19);
        check(
            "grass_before_frame",
            p.getHealth() == 10 && world.getBlock(x, 179, z) == Blocks.grass,
            "19 before handler");
        frame(p, 20);
        check(
            "grass_frame20",
            p.getHealth() == 16 && world.getBlock(x, 179, z) == Blocks.dirt,
            "heal6 and real grass conversion");
        world.setBlock(x, 179, z, Blocks.grass, 0, 2);
        p.setHealth(22);
        frame(p, 20);
        check("full_health_grass", world.getBlock(x, 179, z) == Blocks.grass, "unchanged at full hp");
        p.setHealth(10);
        String grief = world.getGameRules()
            .getGameRuleStringValue("mobGriefing");
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "false");
        frame(p, 20);
        check(
            "griefing_grass",
            p.getHealth() == 10 && world.getBlock(x, 179, z) == Blocks.grass,
            "protected adaptation");
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", grief);
        veto = Kind.GRAZE;
        frame(p, 20);
        check("grass_veto", p.getHealth() == 10 && world.getBlock(x, 179, z) == Blocks.grass, "species permission");
        veto = null;
        p.setAnimation(IAnimatedEntity.NO_ANIMATION);
        p.setHealth(22);
        EntityCow victim = cow(0, 1.5);
        victim.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        victim.setHealth(200);
        for (int type = 0; type < 3; type++) {
            do {
                select(p, victim);
            } while (type == 0 ? p.getAnimation() != p.ANIMATION_KICK
                : type == 1 ? p.getAnimation() != p.ANIMATION_PUNCH_L : p.getAnimation() != p.ANIMATION_PUNCH_R);
            p.rotationYaw = 0;
            victim.hurtResistantTime = 0;
            victim.motionX = victim.motionY = victim.motionZ = 0;
            victim.onGround = true;
            float hp = victim.getHealth();
            int hit = hitFrame(p);
            frame(p, hit - 1);
            check("attack_before_" + type, victim.getHealth() == hp, hit - 1);
            frame(p, hit);
            check("attack_frame_" + type, victim.getHealth() == hp - 4, victim.getHealth());
            if (type == 0) check("kick_source_impulse", near(victim.motionZ, 1.05), victim.motionZ);
        }
        victim.hurtResistantTime = 0;
        victim.motionX = victim.motionY = victim.motionZ = 0;
        victim.func_146082_f(player);
        select(p, victim);
        vetoHurt = victim;
        float hp = victim.getHealth();
        frame(p, hitFrame(p));
        check(
            "canceled_hit",
            victim.getHealth() == hp && victim.motionX == 0
                && victim.motionY == 0
                && victim.motionZ == 0
                && victim.hurtResistantTime == 0
                && victim.isInLove(),
            "no push, hurt lock, or lost breeding state");
        vetoHurt = null;
        select(p, victim);
        frame(p, hitFrame(p));
        check("next_hit_after_cancel", victim.getHealth() == hp - 4, "no manual immunity reset");
        victim.hurtResistantTime = 0;
        select(p, victim);
        hp = victim.getHealth();
        victim.setPosition(x + 20, 180, z);
        frame(p, hitFrame(p));
        check("bound_hit_range", victim.getHealth() == hp, "target moved before impact");
        victim.setPosition(x, 180, z + 1.5);
        p.setAttackTarget(null);
        p.setAnimation(IAnimatedEntity.NO_ANIMATION);
        p.kangarooInventory.setInventorySlotContents(0, new ItemStack(Items.iron_sword));
        p.kangarooInventory.setInventorySlotContents(1, new ItemStack(Items.diamond_sword));
        p.kangarooInventory.setInventorySlotContents(2, new ItemStack(Items.diamond_helmet));
        p.kangarooInventory.setInventorySlotContents(3, new ItemStack(Items.diamond_chestplate));
        p.onUpdate();
        check(
            "gear_selection_alias",
            p.getHeldItem() == p.kangarooInventory.getStackInSlot(1)
                && p.getEquipmentInSlot(4) == p.kangarooInventory.getStackInSlot(2)
                && p.getTotalArmorValue() == 11,
            "same inventory objects");
        check(
            "actual_weapon_attribute",
            near(
                p.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue(),
                10),
            p.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getAttributeValue());
        check(
            "modern_armor",
            near(p.applyArmorCalculations(DamageSource.causeMobDamage(victim), 10), 10 * (1 - (11 - 10 / 3F) / 25)),
            p.applyArmorCalculations(DamageSource.causeMobDamage(victim), 10));
        p.setPosition(x, 180, z);
        victim.hurtResistantTime = 0;
        ItemStack sword = p.getHeldItem();
        int wear = sword.getItemDamage();
        select(p, victim);
        vetoHurt = victim;
        frame(p, hitFrame(p));
        check("canceled_weapon_wear", sword.getItemDamage() == wear, "no durability payment");
        vetoHurt = null;
        sword.setItemDamage(sword.getMaxDamage());
        select(p, victim);
        frame(p, hitFrame(p));
        check(
            "broken_weapon_removed",
            p.kangarooInventory.getStackInSlot(1) == null && p.getHeldItem() == p.kangarooInventory.getStackInSlot(0),
            "source broken-sword bug fixed");
        p.kangarooInventory.setInventorySlotContents(2, new ItemStack(Blocks.pumpkin));
        p.hurtResistantTime = 0;
        p.attackEntityFrom(DamageSource.generic, 1);
        check(
            "undamageable_hat_preserved",
            p.kangarooInventory.getStackInSlot(2) != null && p.getEquipmentInSlot(4)
                .getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.pumpkin),
            "source hat deletion fixed");
        p.setGrowingAge(-24000);
        p.refreshEquipment();
        check(
            "baby_equipment",
            p.getHeldItem() != null && p.getEquipmentInSlot(4) == null && p.getEquipmentInSlot(3) == null,
            "weapon yes, armor no");
        check("baby_no_attack", !p.attackEntityAsMob(victim), "adult combat guard");
        p.setGrowingAge(0);
        p.setAttackTarget(null);
        p.setAnimation(IAnimatedEntity.NO_ANIMATION);
        p.setHealth(22);
        p.setCommand(0);
        p.onUpdate();
        NBTTagCompound inv = save(p);
        loaded = roo(9, 0);
        loaded.readEntityFromNBT(inv);
        isolated(loaded);
        loaded.onUpdate();
        check(
            "inventory_nbt",
            loaded.kangarooInventory.getStackInSlot(0) != null && loaded.kangarooInventory.getStackInSlot(2) != null
                && loaded.kangarooInventory.getStackInSlot(3) != null
                && loaded.isOwner(player),
            "saved pouch is authoritative");
        check(
            "weapon_nbt_attribute",
            near(
                loaded.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue(),
                9),
            loaded.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getAttributeValue());
        loaded.setDead();
        p.setPosition(x, 180, z);
        player.setPosition(x, 180, z + 1);
        p.setHealth(22);
        held(null);
        check(
            "native_pouch_open",
            p.openPouch(player) && player.openContainer instanceof ContainerDispenser
                && player.openContainer.inventorySlots.size() == 45
                && p.getPouchTick() == -1,
            "real vanilla 9+36 container");
        check(
            "pouch_slot_alias",
            ((net.minecraft.inventory.Slot) player.openContainer.inventorySlots.get(0)).inventory
                == p.kangarooInventory,
            "actual pouch backing");
        player.closeScreen();
        frame(p, 0);
        check("pouch_close_delay", p.getPouchTick() == 10, p.getPouchTick());
        player.setPosition(x + 30, 180, z);
        check("remote_pouch_denied", !p.openPouch(player) && !p.canUsePouch(player), "source remote-menu bug fixed");
        player.setPosition(x, 180, z + 1);
        veto = Kind.OPEN_POUCH;
        check("pouch_veto", !p.openPouch(player), "permission");
        veto = null;
        for (int i = 0; i < 10; i++) frame(p, 0);
        EntityKangaroo baby = roo(1, 0);
        baby.setGrowingAge(-24000);
        isolated(baby);
        veto = Kind.MOUNT;
        check("mount_veto", !baby.enterPouch(p) && baby.ridingEntity == null, "no move");
        veto = null;
        check("actual_mount", baby.enterPouch(p) && p.riddenByEntity == baby, "native mount graph");
        frame(p, 0);
        frame(baby, 0);
        check(
            "pouch_pose",
            p.getPouchTick() == 10 && p.isStanding()
                && baby.limbSwingAmount == 0
                && baby.rotationYaw == p.renderYawOffset,
            "stable baby pose");
        check(
            "open_ejects_baby",
            p.openPouch(player) && baby.ridingEntity == null && p.riddenByEntity == null,
            "real GUI eject");
        player.closeScreen();
        baby.setGrowingAge(-24000);
        held(new ItemStack(Blocks.deadbush));
        baby.setPosition(x, 180, z);
        baby.interact(player);
        check(
            "baby_food_growth",
            baby.getGrowingAge() == -21600 && save(baby).getInteger("ForcedAge") == 2400,
            "modern growth semantics");
        baby.setDead();
        EntityKangaroo a = roo(15, 10), b = roo(16, 10);
        isolated(a);
        isolated(b);
        player.setPosition(x + 15, 180, z + 11);
        held(new ItemStack(Blocks.deadbush, 2));
        a.interact(player);
        b.interact(player);
        check(
            "wild_breed_food",
            !a.isTamed() && !b.isTamed() && a.isInLove() && b.isInLove(),
            "no taming prerequisite");
        veto = Kind.BREED;
        check("breed_veto", !a.breedWith(b) && a.isInLove() && b.isInLove() && a.getGrowingAge() == 0, "no cooldown");
        veto = null;
        joinMode = 2;
        check(
            "birth_rejection",
            !a.breedWith(b) && a.isInLove() && b.isInLove() && a.getGrowingAge() == 0 && b.getGrowingAge() == 0,
            "rollback own cooldown and exact love");
        joinMode = 0;
        int beforeBirths = births;
        check(
            "accepted_birth",
            a.breedWith(b) && births == beforeBirths + 1
                && a.getGrowingAge() == 6000
                && b.getGrowingAge() == 6000
                && !a.isInLove(),
            "one spawned child");
        EntityKangaroo death = roo(-15, 10);
        death.kangarooInventory.setInventorySlotContents(0, new ItemStack(Items.diamond_helmet));
        death.setEquipmentDropChance(4, 2);
        death.attackEntityFrom(DamageSource.outOfWorld, 1000);
        check(
            "death_no_gear_duplication",
            helmetDrops == 1 && death.kangarooInventory.getStackInSlot(0) == null,
            helmetDrops);
        p.setNoAI(true);
        check("noai_attack", !p.attackEntityAsMob(victim), "no queued attack");
        p.setHealth(10);
        p.kangarooInventory.setInventorySlotContents(8, new ItemStack(Items.apple));
        check("noai_pouch_eating", !p.eatFromPouch() && p.getHealth() == 10, "no new payments");
        check("noai_saved", save(p).getBoolean("NoAI"), "NBT");
        safetyAndRecipes();
    }

    private void safetyAndRecipes() {
        net.minecraft.entity.IEntityLivingData group = null;
        boolean spawnMatch = true;
        int babies = 0, lefties = 0;
        for (int i = 0; i < 200; i++) {
            EntityKangaroo sample = new EntityKangaroo(world);
            long seed = 81737L + i * 997;
            sample.getRNG()
                .setSeed(seed);
            // BugTorch replaces Entity.rand with Xoshiro in this pack; compare the installed RNG, not java's LCG.
            java.util.Random expected = new EntityCow(world).getRNG();
            expected.setSeed(seed);
            boolean child = i > 0 && expected.nextFloat() <= .05F;
            double range = 32 * (1 + (expected.nextDouble() - expected.nextDouble()) * .11485);
            boolean left = expected.nextFloat() < .05F;
            group = sample.onSpawnWithEgg(group);
            spawnMatch &= child == sample.isChild() && left == sample.isLeftHanded()
                && near(
                    range,
                    sample.getEntityAttribute(SharedMonsterAttributes.followRange)
                        .getAttributeValue());
            if (sample.isChild()) babies++;
            if (sample.isLeftHanded()) lefties++;
        }
        check(
            "modern_spawn_group_and_hand",
            spawnMatch && babies > 0 && lefties > 0,
            "200 seeded rolls; babies=" + babies + " lefties=" + lefties);
        EntityKangaroo p = roo(-30, 5);
        isolated(p);
        tame(p);
        p.setCommand(1);
        player.setPosition(x + 30, 180, z + 5);
        veto = Kind.TELEPORT;
        double startX = p.posX;
        for (int i = 0; i < 10; i++) p.teleportToOwner(player);
        check("teleport_veto", p.posX == startX, "no move before permission");
        veto = null;
        boolean teleported = false;
        for (int i = 0; i < 20 && !teleported; i++) teleported = p.teleportToOwner(player);
        check(
            "follow_teleport",
            teleported && p.getDistanceSqToEntity(player) <= 36
                && world.getCollidingBoundingBoxes(p, p.boundingBox)
                    .isEmpty(),
            "real full-size destination clearance");
        p.setPosition(x - 30, 180, z + 5);
        p.func_152115_b(
            UUID.randomUUID()
                .toString());
        check("other_owner_teleport", !p.teleportToOwner(player) && p.posX == x - 30, "owner identity");
        tame(p);
        player.setPosition(x - 30, 180, z + 6);
        held(new ItemStack(Items.apple));
        p.setHealth(10);
        hookMode = 4;
        check(
            "noai_during_feed",
            !p.interact(player) && p.getHealth() == 10 && player.getHeldItem().stackSize == 1,
            "callback state wins");
        hookMode = 0;
        p.setNoAI(false);
        p.kangarooInventory.setInventorySlotContents(0, new ItemStack(Items.apple));
        hookMode = 5;
        check(
            "pouch_replaced_during_feed",
            !p.eatFromPouch() && p.getHealth() == 10
                && p.kangarooInventory.getStackInSlot(0)
                    .getItem() == Items.stick,
            "preserve external replacement");
        hookMode = 0;
        p.kangarooInventory.setInventorySlotContents(0, new ItemStack(Items.apple, 2));
        hookMode = 6;
        nested = true;
        check(
            "pouch_reentry",
            p.eatFromPouch() && !nested && p.getHealth() == 18 && p.kangarooInventory.getStackInSlot(0).stackSize == 1,
            "one pouch payment");
        hookMode = 0;
        p.setHealth(22);
        p.kangarooInventory.setInventorySlotContents(0, null);
        p.setPosition(x - 35, 180, z + 20);
        p.setCommand(0);
        for (int dx = -38; dx <= -30; dx++) for (int dz = 17; dz <= 24; dz++)
            for (int y = 179; y <= 182; y++) world.setBlock(x + dx, y, z + dz, Blocks.water, 0, 2);
        EntityCow v = cow(-34, 20);
        v.handleWaterMovement();
        v.setAir(300);
        p.handleWaterMovement();
        p.setAttackTarget(v);
        p.setRevengeTarget(v);
        v.motionX = v.motionY = v.motionZ = 0;
        check(
            "drown_once",
            p.drownRetaliator(v) && v.getAir() == 270 && near(v.motionY, -.09),
            "air=" + v.getAir() + " motion=" + v.motionY);
        veto = Kind.DROWN;
        int air = v.getAir();
        double motion = v.motionY;
        check("drown_veto", !p.drownRetaliator(v) && v.getAir() == air && v.motionY == motion, "no ghost air or pull");
        veto = null;
        v.setAir(0);
        v.hurtResistantTime = 0;
        float hp = v.getHealth();
        p.drownRetaliator(v);
        v.onEntityUpdate();
        check(
            "drown_legacy_threshold",
            v.getHealth() == hp - 2 && v.getAir() == 0,
            "adapt <=-20 to native exact -20; hp=" + v.getHealth() + " air=" + v.getAir());
        EntityKangaroo armorRoo = roo(-30, -5);
        isolated(armorRoo);
        SpecialHelmet special = new SpecialHelmet();
        ItemStack helmet = new ItemStack(special);
        armorRoo.kangarooInventory.setInventorySlotContents(0, helmet);
        armorRoo.attackEntityFrom(DamageSource.causeMobDamage(v), 8);
        check(
            "foreign_special_armor",
            armorRoo.getHealth() == 18 && special.queries == 1 && special.wears == 1,
            "provider absorbs50percent and owns wear hp=" + armorRoo
                .getHealth() + " calls=" + special.queries + "/" + special.wears);
        armorRoo.kangarooInventory.setInventorySlotContents(0, null);
        net.minecraft.item.Item meat = org.fentanylsolutions.mobrewind.common.item.ModItems.KANGAROO_MEAT,
            cooked = org.fentanylsolutions.mobrewind.common.item.ModItems.COOKED_KANGAROO_MEAT;
        check(
            "food_stats",
            ((net.minecraft.item.ItemFood) meat).func_150905_g(new ItemStack(meat)) == 4
                && ((net.minecraft.item.ItemFood) cooked).func_150905_g(new ItemStack(cooked)) == 8
                && ((net.minecraft.item.ItemFood) org.fentanylsolutions.mobrewind.common.item.ModItems.KANGAROO_BURGER)
                    .func_150905_g(new ItemStack(org.fentanylsolutions.mobrewind.common.item.ModItems.KANGAROO_BURGER))
                    == 12,
            "4/8/12");
        check(
            "smelting_recipe",
            net.minecraft.item.crafting.FurnaceRecipes.smelting()
                .getSmeltingResult(new ItemStack(meat))
                .getItem() == cooked,
            "real registry recipe");
        net.minecraft.inventory.InventoryCrafting craft = new net.minecraft.inventory.InventoryCrafting(
            new net.minecraft.inventory.Container() {

                @Override
                public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer player) {
                    return true;
                }
            },
            3,
            3);
        craft.setInventorySlotContents(0, new ItemStack(Items.bread));
        craft.setInventorySlotContents(3, new ItemStack(cooked));
        craft.setInventorySlotContents(6, new ItemStack(Items.bread));
        ItemStack result = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(craft, world);
        check(
            "burger_recipe",
            result != null && result.getItem() == org.fentanylsolutions.mobrewind.common.item.ModItems.KANGAROO_BURGER,
            "actual shifted vertical recipe");
        for (int i = 0; i < 9; i++) craft.setInventorySlotContents(i, null);
        craft.setInventorySlotContents(
            1,
            new ItemStack(org.fentanylsolutions.mobrewind.common.item.ModItems.KANGAROO_HIDE));
        craft.setInventorySlotContents(
            7,
            new ItemStack(org.fentanylsolutions.mobrewind.common.item.ModItems.KANGAROO_HIDE));
        result = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(craft, world);
        check(
            "hide_recipe",
            result != null && result.getItem() == Items.leather && result.stackSize == 1,
            "2hide to leather");
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) {
            result = ganymedes01.etfuturum.recipes.SmokerRecipes.smelting()
                .getSmeltingResult(new ItemStack(meat));
            check("efr_smoker", result != null && result.getItem() == cooked, "exact installed provider");
            if (ganymedes01.etfuturum.ModBlocks.MUD.isEnabled()) {
                world.setBlock(x, 179, z, ganymedes01.etfuturum.ModBlocks.MUD.get(), 0, 2);
                check(
                    "efr_mud_spawn_base",
                    KangarooRegistry.spawnBase(world, x, 179, z),
                    "exact installed mud identity");
                world.setBlock(x, 179, z, Blocks.grass, 0, 2);
            }
        }
    }

    private static final class SpecialHelmet extends net.minecraft.item.ItemArmor
        implements net.minecraftforge.common.ISpecialArmor {

        int queries, wears;

        SpecialHelmet() {
            super(net.minecraft.item.ItemArmor.ArmorMaterial.IRON, 0, 0);
        }

        @Override
        public ArmorProperties getProperties(EntityLivingBase e, ItemStack s, DamageSource d, double amount, int slot) {
            queries++;
            return new ArmorProperties(1, .5, Integer.MAX_VALUE);
        }

        @Override
        public int getArmorDisplay(net.minecraft.entity.player.EntityPlayer e, ItemStack s, int slot) {
            return 2;
        }

        @Override
        public void damageArmor(EntityLivingBase e, ItemStack s, DamageSource d, int amount, int slot) {
            wears++;
        }
    }

    private void setupLive() {
        live = true;
        frozenHunter = roo(15, -5);
        // Modern NoAI also disables travel. Keep the moving native cow test and add a separately matched fixture.
        frozenPrey = add(new EntityCow(world) {

            @Override
            protected void updateAITasks() {}

            @Override
            public void moveEntityWithHeading(float side, float forward) {
                motionX *= .98;
                motionY *= .98;
                motionZ *= .98;
            }
        }, 33, 180, -5);
        frozenPrey.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(1000);
        frozenPrey.setHealth(1000);
        frozenHunter.setAttackTarget(frozenPrey);
        hunter = roo(-25, -25);
        hunter.setCustomNameTag("KangarooTraceQaHunter");
        prey = cow(-7, -25);
        prey.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        prey.setHealth(200);
        hunter.setAttackTarget(prey);
        lastYaw = hunter.rotationYaw;
        for (int dx = -17; dx <= -15; dx++)
            for (int dz = -27; dz <= -23; dz++) world.setBlock(x + dx, 180, z + dz, Blocks.stone, 0, 2);
        parentA = roo(23, 24);
        parentB = roo(25, 24);
        parentA.func_146082_f(player);
        parentB.func_146082_f(player);
        mother = roo(-25, 24);
        joey = roo(-20, 24);
        joey.setGrowingAge(-24000);
        retaliator = roo(25, -26);
        enemy = cow(23, -26);
        enemy.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        enemy.setHealth(200);
        retaliator.setAttackTarget(enemy);
        retaliator.setRevengeTarget(enemy);
        for (int dx = 28; dx <= 36; dx++) for (int dz = -30; dz <= -22; dz++)
            for (int y = 179; y <= 180; y++) world.setBlock(x + dx, y, z + dz, Blocks.water, 0, 2);
    }

    @SubscribeEvent
    public void action(KangarooActionEvent e) {
        if (!active || live) return;
        if (e.kind == veto) e.setCanceled(true);
        if (hookMode == 1 && e.subject == player) held(new ItemStack(Items.stick));
        if (hookMode == 2 && e.subject == player) {
            player.getHeldItem()
                .setTagCompound(new NBTTagCompound());
            player.getHeldItem()
                .getTagCompound()
                .setBoolean("Edited", true);
        }
        if (hookMode == 3 && e.subject == player) nested = ((EntityKangaroo) e.actor).interact(player);
        if (hookMode == 4) ((EntityKangaroo) e.actor).setNoAI(true);
        if (hookMode == 5 && e.subject == e.actor)
            ((EntityKangaroo) e.actor).kangarooInventory.setInventorySlotContents(0, new ItemStack(Items.stick));
        if (hookMode == 6 && e.subject == e.actor) nested = ((EntityKangaroo) e.actor).eatFromPouch();
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && e.entityLiving == vetoHurt) e.setCanceled(true);
    }

    @SubscribeEvent
    public void drops(LivingDropsEvent e) {
        if (!active || !(e.entityLiving instanceof EntityKangaroo) || !owned.contains(e.entityLiving)) return;
        for (EntityItem item : e.drops) if (item.getEntityItem()
            .getItem() == Items.diamond_helmet) helmetDrops += item.getEntityItem().stackSize;
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (!active || e.world != world) return;
        if (e.entity instanceof EntityKangaroo && ((EntityKangaroo) e.entity).isChild()) {
            if (joinMode == 2) {
                e.setCanceled(true);
                return;
            }
            births++;
            if (live) bred = true;
            owned.add(e.entity);
        }
        if (e.entity instanceof EntityItem && ((EntityItem) e.entity).getEntityItem()
            .getItem() == Items.bowl) {
            if (joinMode == 1) {
                e.setCanceled(true);
                return;
            }
            bowls += ((EntityItem) e.entity).getEntityItem().stackSize;
            owned.add(e.entity);
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || !live || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(hunter.rotationYaw - lastYaw)));
            lastYaw = hunter.rotationYaw;
            maxSpeed = Math.max(maxSpeed, Math.hypot(hunter.motionX, hunter.motionZ));
            maxRise = Math.max(maxRise, hunter.motionY);
            if (hunter.motionY > .4) jumps++;
            mounted |= joey.ridingEntity instanceof EntityKangaroo;
            reachedWater |= retaliator.isInWater();
            if (ticks % 40 == 0) MobRewind.LOG.info(
                "[KangarooQA] LIVE tick={} hp={} jumps={} speed={} rise={} yaw={} mounted={} breed={} water={} hunter={},{},{}",
                ticks,
                prey.getHealth(),
                jumps,
                maxSpeed,
                maxRise,
                maxYaw,
                mounted,
                bred,
                reachedWater,
                hunter.posX,
                hunter.posY,
                hunter.posZ);
            if (ticks >= 800) {
                check(
                    "live_matched_noai_combat",
                    frozenPrey.getHealth() < 900 && frozenHunter.isEntityAlive(),
                    "source NoAI travel gate hp=" + frozenPrey.getHealth());
                check("live_hopping", jumps > 3 && maxRise > .4 && maxRise < .43, jumps + "/" + maxRise);
                check("live_terrain_combat", prey.getHealth() < 200, prey.getHealth());
                check("live_yaw", maxYaw <= 15.01, maxYaw);
                check("live_pouch_mount", mounted, "actual world AI");
                check(
                    "live_breeding",
                    bred && parentA.getGrowingAge() > 0 && parentB.getGrowingAge() > 0,
                    "actual spawned joey");
                check("live_water_retreat", reachedWater, "retaliator finds real water");
                check(
                    "live_survival",
                    hunter.isEntityAlive() && hunter.getHealth() == 22
                        && mother.isEntityAlive()
                        && joey.isEntityAlive(),
                    "no hop/fall damage");
                finish();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[KangarooQA] EXCEPTION", t);
        finish();
    }

    private void finish() {
        active = live = false;
        MobRewind.LOG.info("[KangarooQA] SUMMARY passed={} failed={}", passed, failed);
        for (Entity e : new ArrayList<>(owned)) e.setDead();
        owned.clear();
        if (player != null) {
            player.closeScreen();
            if (world != null) world.playerEntities.remove(player);
        }
        player = null;
        for (QaChunkLease l : leases) l.close();
        leases.clear();
        veto = null;
        vetoHurt = null;
        hookMode = joinMode = 0;
    }
}

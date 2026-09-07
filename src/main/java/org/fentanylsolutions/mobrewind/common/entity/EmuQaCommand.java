package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.emu.EmuActionEvent;
import org.fentanylsolutions.mobrewind.api.emu.EmuRegistry;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Disposable controlled transactions and real-world unsteered pursuit/panic/projectile tests. */
public final class EmuQaCommand extends CommandBase {

    private WorldServer world;
    private int x, z, passed, failed, ticks, eggDrops, babies, thrown;
    private boolean active, vetoHurt, vetoDrop, vetoSpawn, reenter, mutateThrow;
    private EmuActionEvent.Kind veto;
    private final List<Entity> owned = new ArrayList<>();
    private final List<QaChunkLease> leases = new ArrayList<>();
    private FakePlayer player;
    private net.minecraft.tileentity.TileEntityDispenser mutatedDispenser;
    private EntityEmu hunter, panicked, indirect;
    private EntityEmu climber, parentA, parentB;
    private EntitySkeleton highPrey;
    private float highPending = -1, highYaw, highYawMax;
    private boolean highAccepted;
    private int birthBaseline;
    private EntitySkeleton prey;
    private boolean acquired, accepted;
    private float pending = -1, lastYaw, maxYaw;
    private double panicTravel, lastX, lastZ;

    @Override
    public String getCommandName() {
        return "mobrewind_emuqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_emuqa <start|status|cleanup>";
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
    public void processCommand(ICommandSender sender, String[] args) {
        String mode = args.length == 0 ? "status" : args[0];
        if (mode.equals("start")) {
            if (active) throw new CommandException("Emu QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX + 5600;
            z = world.getSpawnPoint().posZ + 5600;
            passed = failed = ticks = eggDrops = babies = thrown = 0;
            active = true;
            owned.clear();
            try {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    QaChunkLease l = new QaChunkLease();
                    leases.add(l);
                    l.around(world, x + 64 * dx, z + 64 * dz);
                }
                for (int dx = -31; dx <= 31; dx++)
                    for (int dz = -31; dz <= 31; dz++) for (int y = 179; y <= 185; y++) world.setBlock(
                        x + dx,
                        y,
                        z + dz,
                        y == 179 ? Blocks.stone : Math.abs(dx) == 31 || Math.abs(dz) == 31 ? Blocks.glass : Blocks.air,
                        0,
                        2);
                for (Object o : new ArrayList<>(world.loadedEntityList))
                    if (o instanceof EntityEmu && ((Entity) o).getDistanceSq(x, 180, z) < 4096) ((Entity) o).setDead();
                immediate();
                setupLive();
            } catch (Throwable t) {
                error(t);
            }
        } else if (mode.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("EmuQA active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        world.spawnEntityInWorld(e);
        if (!owned.contains(e)) owned.add(e);
        return e;
    }

    private EntityEmu frozen(double dx, double dz) {
        EntityEmu e = add(new EntityEmu(world), dx, 180, dz);
        RattlesnakeQaCommand.freeze(e);
        return e;
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[EmuQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    private static String biome(net.minecraft.world.biome.BiomeGenBase b) {
        return b == null ? "null"
            : b.getClass()
                .getName() + "/"
                + b.biomeID
                + "/"
                + EmuRegistry.isHabitat(b);
    }

    private void immediate() throws Exception {
        EntityEmu e = frozen(0, 0);
        EntityCow cow = add(new EntityCow(world), 0, 180, 2);
        RattlesnakeQaCommand.freeze(cow);
        cow.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        cow.setHealth(200);
        check(
            "stats",
            e.getMaxHealth() == 20 && near(
                e.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue(),
                .35F)
                && e.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue() == 3,
            "20/.35F/3");
        check("adult_box", e.width == 1.1F && e.height == 1.8F, "1.1x1.8");
        e.setGrowingAge(-24000);
        check("baby_box", e.width == .55F && e.height == .9F, ".55x.9");
        check("baby_no_attack", !e.attackEntityAsMob(cow), "age gated");
        e.setGrowingAge(0);
        check(
            "foods",
            e.isBreedingItem(new ItemStack(Items.wheat)) && !e.isBreedingItem(new ItemStack(Items.wheat_seeds)),
            "wheat only");
        for (int v = 0; v < 3; v++) {
            e.setVariant(v);
            check("breed_variant_" + v, ((EntityEmu) e.createChild(e)).getVariant() == v, "inherited");
        }
        check(
            "habitats",
            EmuRegistry.isHabitat(net.minecraft.world.biome.BiomeGenBase.savanna)
                && EmuRegistry.isHabitat(net.minecraft.world.biome.BiomeGenBase.mesa)
                && !EmuRegistry.isHabitat(net.minecraft.world.biome.BiomeGenBase.desert),
            "savanna=" + biome(net.minecraft.world.biome.BiomeGenBase.savanna)
                + " mesa="
                + biome(net.minecraft.world.biome.BiomeGenBase.mesa)
                + " desert="
                + biome(net.minecraft.world.biome.BiomeGenBase.desert));
        e.timeUntilNextEgg = 345;
        NBTTagCompound tag = new NBTTagCompound();
        e.writeEntityToNBT(tag);
        EntityEmu saved = new EntityEmu(world);
        saved.readEntityFromNBT(tag);
        check("nbt_variant_egg", saved.getVariant() == 2 && saved.timeUntilNextEgg == 345, "durable");
        tag.setInteger("Variant", 900);
        tag.setInteger("EggLayTime", -300);
        tag.setInteger("RevengeCooldown", Integer.MAX_VALUE);
        saved.readEntityFromNBT(tag);
        check(
            "nbt_bounds",
            saved.getVariant() == 2 && saved.timeUntilNextEgg == 1 && saved.getRevengeCooldown() == 104,
            "clamped");
        int before = eggDrops;
        e.timeUntilNextEgg = 1;
        e.onUpdate();
        check(
            "adult_lay",
            eggDrops == before + 1 && e.timeUntilNextEgg >= 6000 && e.timeUntilNextEgg < 12000,
            "timer=" + e.timeUntilNextEgg);
        e.setGrowingAge(-24000);
        e.timeUntilNextEgg = 1;
        e.onUpdate();
        check("baby_timer_pauses", e.timeUntilNextEgg == 1, "source");
        e.setGrowingAge(0);
        before = eggDrops;
        vetoDrop = true;
        e.timeUntilNextEgg = 1;
        e.onUpdate();
        vetoDrop = false;
        check("lay_spawn_veto", eggDrops == before && e.timeUntilNextEgg == 20, "bounded retry");
        veto = EmuActionEvent.Kind.LAY;
        e.timeUntilNextEgg = 1;
        e.onUpdate();
        veto = null;
        check("lay_action_veto", eggDrops == before && e.timeUntilNextEgg == 20, "protected");
        e.setAttackTarget(cow);
        e.setAnimation(EntityEmu.ANIMATION_SCRATCH);
        List<Integer> hits = new ArrayList<>();
        float hp = cow.getHealth();
        for (int frame = 0; frame < 21; frame++) {
            e.setPosition(x, 180, z);
            cow.setPosition(x, 180, z + 2);
            e.motionX = e.motionY = e.motionZ = 0;
            cow.motionX = cow.motionY = cow.motionZ = 0;
            e.onUpdate();
            if (cow.getHealth() < hp) {
                hits.add(frame);
                hp = cow.getHealth();
            }
            cow.onUpdate();
        }
        check(
            "scratch_iframe_cadence",
            hits.equals(java.util.Arrays.asList(8)) && cow.getHealth() == 197,
            "accepted=" + hits + " hp=" + cow.getHealth());
        e.setAnimation(EntityEmu.ANIMATION_SCRATCH);
        e.setAnimationTick(15);
        cow.hurtResistantTime = 0;
        e.onUpdate();
        check("scratch_second_attempt", cow.getHealth() == 194, "independent15");
        cow.hurtResistantTime = 0;
        cow.motionX = cow.motionY = cow.motionZ = 0;
        hp = cow.getHealth();
        vetoHurt = true;
        e.setAnimationTick(8);
        e.onUpdate();
        vetoHurt = false;
        check(
            "scratch_protection",
            cow.getHealth() == hp && cow.motionX == 0 && cow.motionY == 0 && cow.motionZ == 0,
            "no protected push");
        e.setAttackTarget(null);
        e.setAnimation(EntityEmu.NO_ANIMATION);
        e.setPosition(x, 180, z);
        EntityEmu herd = frozen(5, 0);
        vetoHurt = true;
        e.hurtResistantTime = 0;
        e.motionX = e.motionY = e.motionZ = 0;
        e.attackEntityFrom(DamageSource.causeMobDamage(cow), 1);
        vetoHurt = false;
        check(
            "hurt_protection",
            e.getHealth() == 20 && e.getRevengeCooldown() == 0
                && herd.getRevengeCooldown() == 0
                && e.getAITarget() == null
                && e.motionX == 0
                && e.motionZ == 0,
            "no phantom panic");
        e.attackEntityFrom(DamageSource.causeMobDamage(cow), 1);
        check(
            "direct_short_panic",
            e.wasDirectlyAttacked() && e.getRevengeCooldown() >= 10 && e.getRevengeCooldown() <= 39,
            "ticks=" + e.getRevengeCooldown());
        check(
            "herd_long_panic",
            !herd.wasDirectlyAttacked() && herd.getRevengeCooldown() >= 100 && herd.getRevengeCooldown() <= 104,
            "ticks=" + herd.getRevengeCooldown());
        e.setAnimation(EntityEmu.NO_ANIMATION);
        e.setPosition(x, 180, z);
        e.rotationYaw = 0;
        e.motionX = e.motionY = e.motionZ = 0;
        EntityArrow arrow = new EntityArrow(world);
        arrow.setPosition(x + 1, 181, z);
        arrow.motionZ = 1;
        check("dodge_first", e.dodgeProjectile(arrow) && e.getAnimation() == EntityEmu.ANIMATION_DODGE_RIGHT, "side");
        check(
            "dodge_motion",
            near(e.motionX, .5) && near(e.motionY, .32) && near(e.posX, x + .25) && near(e.posY, 180.1),
            "step/impulse");
        for (int f : new int[] { 0, 6, 7, 9 }) {
            e.setAnimationTick(f);
            check("dodge_window_" + f, e.dodgeProjectile(arrow) == (f < 7), "source");
        }
        e.setAnimation(EntityEmu.NO_ANIMATION);
        veto = EmuActionEvent.Kind.DODGE;
        check("dodge_veto", !e.dodgeProjectile(arrow) && e.getAnimation() == EntityEmu.NO_ANIMATION, "hook");
        veto = null;
        e.setNoAI(true);
        check("noai_no_dodge", !e.dodgeProjectile(arrow), "deliberate stopped AI");
        double px = e.posX;
        e.motionX = e.motionY = e.motionZ = 0;
        for (int i = 0; i < 20; i++) e.onUpdate();
        check("noai_no_drift", near(e.posX, px), "no stale forward");
        e.setNoAI(false);
        e.getJumpHelper()
            .setJumping();
        e.setJumping(true);
        e.setNoAI(true);
        e.motionX = e.motionY = e.motionZ = 0;
        e.setPosition(x, 180, z);
        e.onGround = true;
        e.onUpdate();
        check("noai_clears_queued_jump", e.posY <= 180.001, "stale jump cannot restart on frozen AI");
        e.setDead();
        herd.setDead();
        projectileChecks();
        itemChecks(cow);
        craftingChecks();
        dispenserChecks();
        bindingAndDefenseChecks(cow);
        for (int desired : new int[] { 0, 1, 4 }) {
            EntityEmuEgg egg = add(new EntityEmuEgg(world), 20, 180, 20);
            seedEgg(egg, desired);
            before = babies;
            hp = cow.getHealth();
            egg.onImpact(new MovingObjectPosition(cow));
            check(
                "egg_hatch_" + desired,
                babies - before == desired && egg.isDead && cow.getHealth() == hp,
                "born=" + (babies - before));
        }
        EntityEmuEgg egg = add(new EntityEmuEgg(world), 20, 180, 20);
        seedEgg(egg, 4);
        before = babies;
        vetoSpawn = true;
        egg.onImpact(new MovingObjectPosition(cow));
        vetoSpawn = false;
        check("hatch_spawn_veto", babies == before && egg.isDead, "no duplication");
        EntityEmu rare = frozen(-25, 20);
        for (int desired = 0; desired < 3; desired++) {
            long seed = 0;
            for (; seed < 100000; seed++) {
                rare.getRNG()
                    .setSeed(seed);
                int variant = rare.getRNG()
                    .nextInt(200) == 0 ? 2
                        : rare.getRNG()
                            .nextInt(3) == 0 ? 1 : 0;
                if (variant == desired) break;
            }
            rare.getRNG()
                .setSeed(seed);
            rare.onSpawnWithEgg(null);
            check("natural_variant_" + desired, rare.getVariant() == desired, "actual RNG seed=" + seed);
        }
    }

    private void seedEgg(EntityEmuEgg egg, int desired) throws Exception {
        java.lang.reflect.Field f = Entity.class.getDeclaredField("rand");
        f.setAccessible(true);
        java.util.Random rng = (java.util.Random) f.get(egg);
        long seed = 0;
        for (; seed < 100000; seed++) {
            rng.setSeed(seed);
            int count = rng.nextInt(8) == 0 ? (rng.nextInt(32) == 0 ? 4 : 1) : 0;
            if (count == desired) break;
        }
        rng.setSeed(seed);
    }

    private void projectileChecks() {
        EntityEmu target = frozen(-20, -20);
        target.rotationYaw = 0;
        EntityArrow arrow = add(new EntityArrow(world), -20, 180.8, -22);
        arrow.motionZ = 3;
        arrow.onUpdate();
        check(
            "native_arrow_passthrough",
            target.isDodging() && target.getHealth() == 20 && arrow.motionZ > 0 && !arrow.isDead,
            "actual arrow collision hook");
        target.setPosition(x - 20, 180, z - 20);
        target.setAnimation(EntityEmu.NO_ANIMATION);
        target.motionX = target.motionY = target.motionZ = 0;
        EntitySnowball ball = add(new EntitySnowball(world), -20, 180.8, -22);
        ball.motionZ = 3;
        ball.onUpdate();
        check(
            "native_throwable_passthrough",
            target.isDodging() && ball.motionZ > 0 && !ball.isDead,
            "actual throwable hook");
        target.setPosition(x - 20, 180, z - 20);
        target.setAnimation(EntityEmu.NO_ANIMATION);
        target.motionX = target.motionY = target.motionZ = 0;
        net.minecraft.entity.projectile.EntitySmallFireball fireball = add(
            new net.minecraft.entity.projectile.EntitySmallFireball(world),
            -20,
            180.8,
            -22);
        fireball.motionZ = 3;
        fireball.onUpdate();
        check(
            "native_fireball_passthrough",
            target.isDodging() && !fireball.isDead && target.getHealth() == 20 && !target.isBurning(),
            "actual fireball collision hook");
        fireball.setDead();
        target.setPosition(x - 20, 180, z - 20);
        target.setAnimation(EntityEmu.NO_ANIMATION);
        target.motionX = target.motionY = target.motionZ = 0;
        target.hurtResistantTime = 0;
        EntityMosquitoSpit spit = add(new EntityMosquitoSpit(world, new EntityCow(world), false), -20, 180.8, -22);
        spit.motionX = spit.motionY = 0;
        spit.motionZ = 3;
        spit.onUpdate();
        check(
            "source_manual_spit_not_dodged",
            !target.isDodging() && target.getHealth() == 16,
            "do not broaden event coverage through legacy superclass");
        spit.setDead();
        target.setDead();
        arrow.setDead();
        ball.setDead();
    }

    private void itemChecks(EntityCow cow) throws Exception {
        player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "EmuQa")) {

            @Override
            public boolean isEntityInvulnerable() {
                return false;
            }
        };
        player.playerNetServerHandler = new NetHandlerPlayServer(
            MinecraftServer.getServer(),
            new NetworkManager(false),
            player);
        player.setPosition(x + 12, 180, z + 12);
        world.playerEntities.add(player);
        java.lang.reflect.Field shield = net.minecraft.entity.player.EntityPlayerMP.class
            .getDeclaredField("field_147101_bU");
        shield.setAccessible(true);
        shield.setInt(player, 0);
        ItemStack legs = new ItemStack(ModItems.EMU_LEGGINGS);
        player.inventory.armorInventory[1] = legs;
        check(
            "leggings_stats",
            legs.getMaxDamage() == 144 && ((net.minecraft.item.ItemArmor) legs.getItem()).damageReduceAmount == 4
                && legs.getItem()
                    .getItemEnchantability() == 20,
            "144/4/20");
        check(
            "leggings_repair",
            legs.getItem()
                .getIsRepairable(legs, new ItemStack(ModItems.EMU_FEATHER)),
            "feather");
        double old = MobConfig.emuPantsDodgeChance;
        MobConfig.emuPantsDodgeChance = 1;
        try {
            player.setAbsorptionAmount(2);
            player.hurtResistantTime = 0;
            player.attackEntityFrom(DamageSource.causeArrowDamage(new EntityArrow(world), cow), 10);
            check(
                "leggings_late_cancel",
                player.getHealth() == 20 && player.getAbsorptionAmount() == 0 && legs.getItemDamage() == 2,
                "hp=" + player.getHealth() + " abs=" + player.getAbsorptionAmount() + " wear=" + legs.getItemDamage());
            player.hurtResistantTime = 0;
            player.attackEntityFrom(DamageSource.causeMobDamage(cow), 3);
            check("leggings_melee", player.getHealth() < 20, "hp=" + player.getHealth());
            player.setHealth(20);
            player.hurtResistantTime = 0;
            MobConfig.emuPantsDodgeChance = 0;
            player.attackEntityFrom(DamageSource.causeArrowDamage(new EntityArrow(world), cow), 10);
            check("leggings_zero_chance", near(player.getHealth(), 10.32F), "hp=" + player.getHealth());
        } finally {
            MobConfig.emuPantsDodgeChance = old;
        }
        ItemStack stack = new ItemStack(ModItems.EMU_EGG, 3);
        player.inventory.mainInventory[0] = stack;
        player.inventory.currentItem = 0;
        int before = thrown;
        ModItems.EMU_EGG.onItemRightClick(stack, world, player);
        check("throw_survival", stack.stackSize == 2 && thrown == before + 1, "consume once");
        player.capabilities.isCreativeMode = true;
        ModItems.EMU_EGG.onItemRightClick(stack, world, player);
        check("throw_creative", stack.stackSize == 2 && thrown == before + 2, "free");
        player.capabilities.isCreativeMode = false;
        vetoSpawn = true;
        ModItems.EMU_EGG.onItemRightClick(stack, world, player);
        vetoSpawn = false;
        check("throw_spawn_veto", stack.stackSize == 2 && thrown == before + 2, "no consume");
        mutateThrow = true;
        ModItems.EMU_EGG.onItemRightClick(stack, world, player);
        mutateThrow = false;
        check("throw_mutated_stack", stack.stackSize == 2 && thrown == before + 2, "fresh stack validated");
        reenter = true;
        ModItems.EMU_EGG.onItemRightClick(stack, world, player);
        reenter = false;
        check("throw_reentrant", stack.stackSize == 1 && thrown == before + 3, "one projectile/consumption");
    }

    private void bindingAndDefenseChecks(EntityCow attacker) {
        EntityEmu bird = frozen(-5, -10);
        EntityCow first = add(new EntityCow(world), -5, 180, -8);
        EntityCow second = add(new EntityCow(world), -4, 180, -8);
        RattlesnakeQaCommand.freeze(first);
        RattlesnakeQaCommand.freeze(second);
        bird.setAttackTarget(first);
        bird.attackEntityAsMob(first);
        bird.onUpdate();
        bird.setAttackTarget(second);
        bird.setAnimationTick(8);
        bird.onUpdate();
        check(
            "scratch_binding_survives_sync",
            first.getHealth() == 10 && second.getHealth() == 10,
            "frame-zero broadcast must not lose victim binding");
        EntityCow wearer = add(new EntityCow(world), 25, 180, 25);
        RattlesnakeQaCommand.freeze(wearer);
        wearer.setCurrentItemOrArmor(2, new ItemStack(ModItems.EMU_LEGGINGS));
        double chance = MobConfig.emuPantsDodgeChance;
        MobConfig.emuPantsDodgeChance = 1;
        try {
            wearer.setAbsorptionAmount(2);
            wearer.attackEntityFrom(DamageSource.causeArrowDamage(new EntityArrow(world), attacker), 10);
            check(
                "leggings_nonplayer_final_damage",
                wearer.getHealth() == 10 && wearer.getAbsorptionAmount() == 0,
                "LivingBase branch distinct from player");
            player.setHealth(20);
            player.hurtResistantTime = 0;
            player.setAbsorptionAmount(0);
            player.inventory.armorInventory[3] = new ItemStack(ModItems.SPIKED_TURTLE_SHELL);
            int oldWear = player.inventory.armorInventory[1].getItemDamage();
            player.attackEntityFrom(DamageSource.causeArrowDamage(new EntityArrow(world), attacker), 8);
            check(
                "leggings_turtle_combination",
                player.getHealth() == 20 && player.inventory.armorInventory[1].getItemDamage() == oldWear + 2,
                "late cancel with shared armor path");
            player.inventory.armorInventory[3] = null;
        } finally {
            MobConfig.emuPantsDodgeChance = chance;
        }
        bird.setNoAI(true);
        bird.setGrowingAge(-24000);
        NBTTagCompound n = new NBTTagCompound();
        bird.writeEntityToNBT(n);
        EntityEmu restored = new EntityEmu(world);
        restored.readEntityFromNBT(n);
        check(
            "baby_noai_nbt",
            restored.isChild() && restored.width == .55F && restored.isNoAI(),
            "physical size and stopped AI survive reload");
    }

    private void craftingChecks() {
        net.minecraft.inventory.InventoryCrafting grid = new net.minecraft.inventory.InventoryCrafting(
            new net.minecraft.inventory.Container() {

                @Override
                public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer p) {
                    return true;
                }
            },
            3,
            3);
        for (int slot : new int[] { 0, 2, 6, 8 })
            grid.setInventorySlotContents(slot, new ItemStack(ModItems.EMU_FEATHER));
        for (int slot : new int[] { 1, 3, 5 })
            grid.setInventorySlotContents(slot, new ItemStack(ModItems.KANGAROO_HIDE));
        ItemStack result = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(grid, world);
        check(
            "leggings_recipe",
            result != null && result.getItem() == ModItems.EMU_LEGGINGS,
            "exact future kangaroo material");
        for (int slot : new int[] { 1, 3, 5 }) grid.setInventorySlotContents(slot, new ItemStack(Items.leather));
        result = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(grid, world);
        check(
            "no_leather_substitute",
            result == null || result.getItem() != ModItems.EMU_LEGGINGS,
            "source material not invented");
        for (int i = 0; i < 9; i++) grid.setInventorySlotContents(i, null);
        grid.setInventorySlotContents(0, new ItemStack(Items.paper));
        grid.setInventorySlotContents(1, new ItemStack(ModItems.EMU_FEATHER));
        result = net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(grid, world);
        check(
            "banner_pattern_recipe",
            result != null && result.getItem() == ModItems.EMU_BANNER_PATTERN,
            "paper + feather");
        result = net.minecraft.item.crafting.FurnaceRecipes.smelting()
            .getSmeltingResult(new ItemStack(ModItems.EMU_EGG));
        check("boiled_furnace", result != null && result.getItem() == ModItems.BOILED_EMU_EGG, "source output");
        check(
            "boiled_food",
            ((net.minecraft.item.ItemFood) ModItems.BOILED_EMU_EGG).func_150905_g(result) == 4
                && ((net.minecraft.item.ItemFood) ModItems.BOILED_EMU_EGG).func_150906_h(result) == 1,
            "4/1");
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) {
            result = ganymedes01.etfuturum.recipes.SmokerRecipes.smelting()
                .getSmeltingResult(new ItemStack(ModItems.EMU_EGG));
            check("efr_smoker", result != null && result.getItem() == ModItems.BOILED_EMU_EGG, "explicit recipe");
            if (ganymedes01.etfuturum.ModBlocks.BANNER.isEnabled()) {
                ganymedes01.etfuturum.tileentities.TileEntityBanner.EnumBannerPattern pattern = ganymedes01.etfuturum.tileentities.TileEntityBanner.EnumBannerPattern
                    .getPatternByID("mrau1");
                check(
                    "efr_banner_pattern",
                    pattern != null && pattern.getCraftingStack()
                        .getItem() == ModItems.EMU_BANNER_PATTERN,
                    "exact provider enum");
                for (int i = 0; i < 9; i++) grid.setInventorySlotContents(i, null);
                grid.setInventorySlotContents(0, new ItemStack(ganymedes01.etfuturum.ModBlocks.BANNER.get()));
                grid.setInventorySlotContents(1, new ItemStack(ModItems.EMU_BANNER_PATTERN));
                grid.setInventorySlotContents(2, new ItemStack(Items.dye, 1, 1));
                result = net.minecraft.item.crafting.CraftingManager.getInstance()
                    .findMatchingRecipe(grid, world);
                check(
                    "efr_pattern_application",
                    result != null && result.hasTagCompound()
                        && "mrau1".equals(
                            result.getTagCompound()
                                .getCompoundTag("BlockEntityTag")
                                .getTagList("Patterns", 10)
                                .getCompoundTagAt(0)
                                .getString("Pattern")),
                    "actual crafting recipe");
                check(
                    "pattern_reusable",
                    ModItems.EMU_BANNER_PATTERN.getContainerItem(new ItemStack(ModItems.EMU_BANNER_PATTERN))
                        .getItem() == ModItems.EMU_BANNER_PATTERN,
                    "loom-like reuse in crafting grid");
            }
        }
    }

    private void dispenserChecks() {
        world.setBlock(x + 25, 180, z - 20, Blocks.dispenser, 2, 2);
        net.minecraft.tileentity.TileEntityDispenser tile = (net.minecraft.tileentity.TileEntityDispenser) world
            .getTileEntity(x + 25, 180, z - 20);
        net.minecraft.dispenser.IBlockSource source = new net.minecraft.block.BlockSourceImpl(
            world,
            x + 25,
            180,
            z - 20);
        net.minecraft.dispenser.IBehaviorDispenseItem behavior = (net.minecraft.dispenser.IBehaviorDispenseItem) net.minecraft.block.BlockDispenser.dispenseBehaviorRegistry
            .getObject(ModItems.EMU_EGG);
        ItemStack stack = new ItemStack(ModItems.EMU_EGG, 3);
        tile.setInventorySlotContents(0, stack);
        int before = thrown;
        behavior.dispense(source, stack);
        check("dispenser_throw", stack.stackSize == 2 && thrown == before + 1, "native dispatcher");
        vetoSpawn = true;
        behavior.dispense(source, stack);
        vetoSpawn = false;
        check("dispenser_spawn_veto", stack.stackSize == 2 && thrown == before + 1, "no loss");
        veto = EmuActionEvent.Kind.THROW;
        behavior.dispense(source, stack);
        veto = null;
        check("dispenser_action_veto", stack.stackSize == 2 && thrown == before + 1, "no loss");
        mutatedDispenser = tile;
        ItemStack retained = behavior.dispense(source, stack);
        mutatedDispenser = null;
        check(
            "dispenser_replaced_slot",
            retained == tile.getStackInSlot(0) && retained.getItem() == Items.apple && thrown == before + 1,
            "hook replacement not overwritten");
        tile.setInventorySlotContents(0, null);
        world.setBlockToAir(x + 25, 180, z - 20);
    }

    private void setupLive() {
        for (Entity e : new ArrayList<>(owned)) e.setDead();
        owned.clear();
        hunter = add(new EntityEmu(world), -20, 180, 0);
        hunter.setCustomNameTag("EmuTraceHunter");
        hunter.func_110163_bv();
        prey = add(new EntitySkeleton(world), -10, 180, 0);
        RattlesnakeQaCommand.freeze(prey);
        prey.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        prey.setHealth(200);
        prey.setCurrentItemOrArmor(4, new ItemStack(Items.diamond_helmet));
        panicked = add(new EntityEmu(world), 15, 180, 15);
        indirect = add(new EntityEmu(world), 19, 180, 15);
        EntityCow attacker = add(new EntityCow(world), 14, 180, 15);
        RattlesnakeQaCommand.freeze(attacker);
        panicked.attackEntityFrom(DamageSource.causeMobDamage(attacker), 1);
        lastX = panicked.posX;
        lastZ = panicked.posZ;
        lastYaw = hunter.rotationYaw;
        maxYaw = 0;
        panicTravel = 0;
        acquired = accepted = false;
        pending = -1;
        for (int dx = -18; dx <= -10; dx++) for (int dz = -23; dz <= -17; dz++) {
            world.setBlock(x + dx, 180, z + dz, Blocks.stone, 0, 2);
            if (dx >= -16) world.setBlock(x + dx, 181, z + dz, Blocks.stone, 0, 2);
        }
        climber = add(new EntityEmu(world), -23, 180, -20);
        climber.setCustomNameTag("EmuTraceSlope");
        highPrey = add(new EntitySkeleton(world), -12, 182, -20);
        RattlesnakeQaCommand.freeze(highPrey);
        highPrey.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        highPrey.setHealth(200);
        highPrey.setCurrentItemOrArmor(4, new ItemStack(Items.diamond_helmet));
        highPending = -1;
        highYaw = climber.rotationYaw;
        highYawMax = 0;
        highAccepted = false;
        parentA = add(new EntityEmu(world), 23, 180, -20);
        parentB = add(new EntityEmu(world), 27, 180, -20);
        parentA.setVariant(2);
        parentB.setVariant(0);
        player.setPosition(x + 25, 180, z - 18);
        player.inventory.mainInventory[0] = new ItemStack(Items.wheat, 4);
        player.inventory.currentItem = 0;
        parentA.interact(player);
        parentB.interact(player);
        birthBaseline = babies;
        check(
            "breed_feed_conditions",
            parentA.isInLove() && parentB.isInLove() && player.getHeldItem().stackSize == 2,
            "adults + wheat; no taming");
        MobRewind.LOG.info("[EmuQA] LIVE_START");
    }

    @SubscribeEvent
    public void joined(EntityJoinWorldEvent event) {
        if (!active || event.world != world || event.entity.getDistanceSq(x, 180, z) > 10000) return;
        if (event.entity instanceof EntityItem) {
            if (vetoDrop) {
                event.setCanceled(true);
                return;
            }
            EntityItem item = (EntityItem) event.entity;
            if (item.getEntityItem()
                .getItem() == ModItems.EMU_EGG) eggDrops++;
            owned.add(item);
        }
        if (event.entity instanceof EntityEmu || event.entity instanceof EntityEmuEgg) {
            if (vetoSpawn) {
                event.setCanceled(true);
                return;
            }
            if (event.entity instanceof EntityEmu && ((EntityEmu) event.entity).isChild()) babies++;
            if (event.entity instanceof EntityEmuEgg) thrown++;
            if (!owned.contains(event.entity)) owned.add(event.entity);
        }
    }

    @SubscribeEvent
    public void action(EmuActionEvent event) {
        if (!active || event.actor.worldObj != world) return;
        if (event.kind == veto) event.setCanceled(true);
        if (mutatedDispenser != null && event.kind == EmuActionEvent.Kind.THROW && event.actor instanceof EntityEmuEgg)
            mutatedDispenser.setInventorySlotContents(0, new ItemStack(Items.apple));
        if (event.kind == EmuActionEvent.Kind.THROW && event.actor == player) {
            if (mutateThrow) player.getHeldItem()
                .setStackDisplayName("Changed by QA");
            if (reenter) ModItems.EMU_EGG.onItemRightClick(player.getHeldItem(), world, player);
        }
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent event) {
        if (!active || event.entityLiving.worldObj != world) return;
        if (vetoHurt && owned.contains(event.entityLiving)) event.setCanceled(true);
        if (event.entityLiving == prey && event.source.getEntity() == hunter && !event.isCanceled())
            pending = prey.getHealth();
        if (event.entityLiving == highPrey && event.source.getEntity() == climber && !event.isCanceled())
            highPending = highPrey.getHealth();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!active || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            acquired |= hunter.getAttackTarget() == prey;
            if (pending >= 0) {
                accepted |= prey.getHealth() < pending;
                pending = -1;
            }
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(hunter.rotationYaw - lastYaw)));
            lastYaw = hunter.rotationYaw;
            if (highPending >= 0) {
                highAccepted |= highPrey.getHealth() < highPending;
                highPending = -1;
            }
            highYawMax = Math.max(highYawMax, Math.abs(MathHelper.wrapAngleTo180_float(climber.rotationYaw - highYaw)));
            highYaw = climber.rotationYaw;
            double dx = panicked.posX - lastX, dz = panicked.posZ - lastZ;
            panicTravel += Math.sqrt(dx * dx + dz * dz);
            lastX = panicked.posX;
            lastZ = panicked.posZ;
            if (ticks == 150)
                check("native_indirect_forgives", indirect.getAITarget() == null, "unforced herd cooldown");
            if (ticks >= 400) {
                check("native_skeleton_acquire", acquired, "actual target selector");
                check("native_slope_pursuit", highAccepted, "two-height terrain target actually damaged");
                check("native_slope_yaw", highYawMax <= 15.01, "max=" + highYawMax);
                check("native_slope_survival", climber.getHealth() == 20, "no navigation fall damage");
                check(
                    "native_breed_over_held_wheat",
                    babies > birthBaseline && parentA.getGrowingAge() > 0 && parentB.getGrowingAge() > 0,
                    "normal goals prefer breeding over nearby held wheat");
                check("native_scratch_hit", accepted, "actual source + health decrease");
                check("native_yaw_bound", maxYaw <= 15.01, "max=" + maxYaw);
                check("native_panic_moves", panicTravel > 1, "distance=" + panicTravel);
                check(
                    "native_survival",
                    hunter.getHealth() == 20 && panicked.isEntityAlive() && indirect.isEntityAlive(),
                    "no movement self harm");
                finish();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[EmuQA] EXCEPTION", t);
        finish();
    }

    private void finish() {
        active = false;
        MobRewind.LOG.info("[EmuQA] SUMMARY passed={} failed={}", passed, failed);
        for (Entity e : new ArrayList<>(owned)) e.setDead();
        owned.clear();
        if (player != null && world != null) {
            world.playerEntities.remove(player);
            player = null;
        }
        for (QaChunkLease l : leases) l.close();
        leases.clear();
        veto = null;
        vetoHurt = vetoDrop = vetoSpawn = reenter = mutateThrow = false;
    }
}

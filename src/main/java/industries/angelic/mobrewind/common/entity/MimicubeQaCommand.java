package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCraftResult;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.SlotCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.behavioral.host.Hosts;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.common.item.MimicreamRecipe;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.config.MobConfig;

/** Opt-in disposable-world fixture. Every owned mob is explicitly persistent and chunk-leased. */
public final class MimicubeQaCommand extends CommandBase {

    private final QaChunkLease chunks = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private int x, z, stage, ticks, passed, failed, hops, hits, firstShot, shots;
    private EntityMimicube cube, cancelDamage;
    private EntityCow victim;
    private float lastHealth;
    private boolean ground;
    private double closest;
    private int lastShot, minShotGap;
    private net.minecraft.world.EnumDifficulty previousDifficulty;
    private static final net.minecraft.item.Item TEST_SHIELD = new net.minecraft.item.Item();

    public String getCommandName() {
        return "mobrewind_mimicubeqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_mimicubeqa <start|status|cleanup>";
    }

    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        industries.angelic.mobrewind.api.mimicube.MimicubeRegistry.registerShield(s -> s.getItem() == TEST_SHIELD);
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        MinecraftForge.EVENT_BUS.register(this);
    }

    public void processCommand(ICommandSender s, String[] a) {
        String action = a.length == 0 ? "status" : a[0];
        if (action.equals("start")) {
            if (stage != 0) throw new net.minecraft.command.CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            previousDifficulty = world.difficultySetting;
            world.difficultySetting = net.minecraft.world.EnumDifficulty.NORMAL;
            x = world.getSpawnPoint().posX + 3400;
            z = world.getSpawnPoint().posZ + 3400;
            passed = failed = 0;
            try {
                chunks.around(world, x, z);
                for (int dx = -23; dx <= 23; dx++) for (int dz = -23; dz <= 23; dz++) for (int y = 178; y <= 190; y++)
                    world.setBlock(x + dx, y, z + dz, y <= 180 ? Blocks.stone : Blocks.air, 0, 2);
                immediate();
                clean();
                next(1);
            } catch (Throwable t) {
                fail(t);
            }
        } else if (action.equals("cleanup")) finish();
        s.addChatMessage(
            new ChatComponentText("[MimicubeQA] stage=" + stage + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double dz) {
        e.setLocationAndAngles(x + dx, 181, z + dz, 0, 0);
        if (e instanceof EntityLiving) {
            ((EntityLiving) e).setCustomNameTag("MimicubeTraceQA");
            ((EntityLiving) e).func_110163_bv();
        }
        check(
            "spawn",
            world.spawnEntityInWorld(e),
            e.getClass()
                .getSimpleName());
        owned.add(e);
        return e;
    }

    private EntityMimicube cube(double dx, double dz, boolean freeze) {
        EntityMimicube m = add(new EntityMimicube(world), dx, dz);
        if (freeze) RattlesnakeQaCommand.freeze(m);
        return m;
    }

    private EntityCow cow(double dx, double dz) {
        EntityCow c = add(new EntityCow(world), dx, dz);
        RattlesnakeQaCommand.freeze(c);
        c.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(200);
        c.setHealth(200);
        return c;
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (e.entityLiving == cancelDamage) e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(net.minecraftforge.event.entity.EntityJoinWorldEvent e) {
        if (stage != 0 && e.world == world
            && e.entity instanceof EntityArrow
            && ((EntityArrow) e.entity).shootingEntity == cube) {
            shots++;
            if (lastShot > 0) minShotGap = Math.min(minShotGap, ticks - lastShot);
            lastShot = ticks;
            EntityArrow arrow = (EntityArrow) e.entity;
            check(
                "arrow_origin_and_damage",
                near(arrow.posX, cube.posX) && near(arrow.posZ, cube.posZ)
                    && near(arrow.posY, cube.posY + cube.getEyeHeight() - .1)
                    && arrow.getDamage() >= 2 + world.difficultySetting.getDifficultyId() * .11 - .57425
                    && arrow.getDamage() <= 2 + world.difficultySetting.getDifficultyId() * .11 + .57425,
                "centered modern origin; bounded full-draw triangular damage");
            if (firstShot == 0) firstShot = ticks;
            owned.add(e.entity);
        }
    }

    private void immediate() {
        EntityMimicube m = cube(.5, .5, true), attacker = cube(4.5, .5, true);
        check(
            "attributes",
            m.getMaxHealth() == 30 && near(m.width, .9)
                && near(m.height, .9)
                && near(
                    m.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue(),
                    .45)
                && m.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue() == 2,
            "30/.9/.45/2");
        ItemStack sword = new ItemStack(Items.diamond_sword);
        sword.setStackDisplayName("CopySpec");
        sword.addEnchantment(Enchantment.sharpness, 2);
        attacker.setCurrentItemOrArmor(0, sword);
        attacker.setCurrentItemOrArmor(4, new ItemStack(Items.diamond_helmet));
        attacker.setOffhandItem(new ItemStack(Items.apple, 4));
        check("damage_accepted", m.attackEntityFrom(DamageSource.causeMobDamage(attacker), 1), "hit");
        check(
            "copy_three_slots",
            m.getHeldItem()
                .getItem() == Items.diamond_sword
                && m.getEquipmentInSlot(4)
                    .getItem() == Items.diamond_helmet
                && m.getOffhandItem().stackSize == 4,
            "head/main/offhand");
        check(
            "copy_damage_and_nbt",
            m.getHeldItem()
                .getItemDamage() == sword.getMaxDamage() && m.getHeldItem()
                    .getDisplayName()
                    .equals("CopySpec")
                && sword.getItemDamage() == 0,
            "max damage, untouched original");
        m.getHeldItem()
            .setStackDisplayName("Independent");
        check(
            "deep_copy",
            attacker.getHeldItem()
                .getDisplayName()
                .equals("CopySpec"),
            "no NBT alias");
        attacker.setCurrentItemOrArmor(0, null);
        attacker.setCurrentItemOrArmor(4, null);
        attacker.setOffhandItem(null);
        m.hurtResistantTime = 0;
        m.attackEntityFrom(DamageSource.causeMobDamage(attacker), 1);
        check(
            "empty_retains",
            m.getHeldItem() != null && m.getEquipmentInSlot(4) != null && m.getOffhandItem() != null,
            "empty is not erase");
        cancelDamage = m;
        attacker.setCurrentItemOrArmor(0, new ItemStack(Items.bow));
        m.hurtResistantTime = 0;
        float hp = m.getHealth();
        m.attackEntityFrom(DamageSource.causeMobDamage(attacker), 1);
        cancelDamage = null;
        check(
            "cancelled_no_copy",
            m.getHealth() == hp && m.getHeldItem()
                .getItem() == Items.diamond_sword,
            "LivingHurtEvent");
        m.hurtResistantTime = 0;
        m.attackEntityFrom(DamageSource.causeMobDamage(attacker), 1);
        check("bow_switch", m.shouldShoot(), "ranged");
        NBTTagCompound n = new NBTTagCompound();
        m.writeEntityToNBT(n);
        EntityMimicube restored = new EntityMimicube(world);
        restored.readEntityFromNBT(n);
        check(
            "reload",
            restored.shouldShoot() && restored.getOffhandItem().stackSize == 4
                && restored.getEquipmentInSlot(4) != null
                && restored.getEatingTicks() == 0,
            "equipment retained, transient timer reset");
        restored.captureDrops = true;
        restored.dropEquipment(true, 100);
        check("no_equipment_loot_dupe", restored.capturedDrops.isEmpty(), "Looting100");
        n.setTag("MimicubeOffhand", new NBTTagCompound());
        restored.readEntityFromNBT(n);
        check("malformed_offhand", restored.getOffhandItem() == null, "empty compound");
        n.removeTag("MimicubeOffhand");
        restored.readEntityFromNBT(n);
        check("missing_offhand", restored.getOffhandItem() == null, "old save");

        EntityMimicube eater = cube(-8.5, -8.5, true);
        eater.setCurrentItemOrArmor(0, new ItemStack(Items.apple, 4));
        eater.setOffhandItem(new ItemStack(Items.bread, 2));
        RattlesnakeQaCommand.freeze(eater);
        eater.setHealth(5);
        for (int i = 0; i < 99; i++) eater.onUpdate();
        check("food_windup", eater.getHealth() == 5 && eater.getOffhandItem().stackSize == 2, "99 ticks");
        eater.onUpdate();
        check(
            "offhand_first",
            eater.getHealth() == 10 && eater.getOffhandItem().stackSize == 1
                && eater.getHeldItem().stackSize == 4
                && eater.getEatingTicks() == 0,
            "100 ticks");
        eater.setOffhandItem(null);
        for (int i = 0; i < 100; i++) eater.onUpdate();
        check(
            "main_eat",
            eater.getHealth() == 15 && eater.getHeldItem().stackSize == 3 && eater.getEatingTicks() == 0,
            "one per 100");
        for (int i = 0; i < 10; i++) eater.onUpdate();
        check(
            "main_timer_bug_fixed",
            eater.getHealth() == 15 && eater.getHeldItem().stackSize == 3,
            "no repeated heal after100");
        eater.setHealth(30);
        eater.onUpdate();
        check("full_stops_eating", eater.getEatingTicks() == 0 && eater.getHeldItem().stackSize == 3, "no waste");

        EntityMimicube melee = cube(10.5, 10.5, true);
        EntityCow target = cow(10.5, 12);
        melee.setAttackTarget(target);
        melee.attackEntityAsMob(target);
        for (int i = 0; i < 3; i++) melee.onUpdate();
        check("melee_windup", target.getHealth() == 200 && melee.getAttackTicks() == 2, "three no-hit ticks");
        melee.onUpdate();
        check("melee_hit_frame", target.getHealth() == 198, "countdown2/base2");
        crafting();
        EntityMimicube shielded = cube(-10.5, 10.5, true);
        EntityCow hitter = cow(-10.5, 13.5);
        shielded.setOffhandItem(new ItemStack(TEST_SHIELD));
        check(
            "shield_front",
            !shielded.attackEntityFrom(DamageSource.causeMobDamage(hitter), 4) && shielded.getHealth() == 30,
            "typed fixture provider; front blocked");
        hitter.setPosition(shielded.posX, 181, shielded.posZ - 3);
        check(
            "shield_rear",
            shielded.attackEntityFrom(DamageSource.causeMobDamage(hitter), 4) && shielded.getHealth() == 26,
            "rear passes");
        shielded.hurtResistantTime = 0;
        check(
            "shield_bypass",
            shielded.attackEntityFrom(DamageSource.magic, 2) && shielded.getHealth() == 24,
            "unblockable passes");
        shielded.setOffhandItem(null);
    }

    private void crafting() {
        FakePlayer p = FakePlayerFactory
            .get(world, new GameProfile(UUID.fromString("f3905e98-74ee-46d9-bb3a-ae45322633f6"), "MimicubeQaPlayer"));
        Container dummy = new Container() {

            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        };
        InventoryCrafting inv = new InventoryCrafting(dummy, 3, 3);
        MimicreamRecipe recipe = new MimicreamRecipe();
        for (int i = 0; i < 9; i++) inv.setInventorySlotContents(i, new ItemStack(ModItems.MIMICREAM, 3));
        ItemStack tool = new ItemStack(Items.iron_pickaxe);
        tool.setItemDamage(15);
        inv.setInventorySlotContents(4, tool);
        check("recipe_matches", recipe.matches(inv, world), "eight occupied cream slots");
        ItemStack result = recipe.getCraftingResult(inv);
        check(
            "recipe_null_nbt",
            result != null && result.getItemDamage() == tool.getMaxDamage()
                && !tool.hasTagCompound()
                && tool.getItemDamage() == 15,
            "plain tool does not crash");
        SlotCrafting slot = new SlotCrafting(p, inv, new InventoryCraftResult(), 0, 0, 0);
        slot.onPickupFromSlot(p, result);
        check(
            "actual_slot_retains_original",
            ItemStack.areItemStacksEqual(tool, inv.getStackInSlot(4)) && inv.getStackInSlot(0).stackSize == 2,
            "one cream/slot; original survives");
        slot.onPickupFromSlot(p, recipe.getCraftingResult(inv));
        check(
            "repeat_craft",
            inv.getStackInSlot(4)
                .getItemDamage() == 15 && inv.getStackInSlot(0).stackSize == 1,
            "repeat pickup");
        slot.onPickupFromSlot(p, recipe.getCraftingResult(inv));
        check(
            "last_cream",
            inv.getStackInSlot(0) == null && inv.getStackInSlot(4).stackSize == 1 && !recipe.matches(inv, world),
            "stop when exhausted");
        for (int i = 0; i < 9; i++) if (i != 4) inv.setInventorySlotContents(i, new ItemStack(ModItems.MIMICREAM));
        boolean enabled = MobConfig.mimicreamRepair;
        try {
            MobConfig.mimicreamRepair = false;
            check("recipe_config", !recipe.matches(inv, world), "disabled");
        } finally {
            MobConfig.mimicreamRepair = enabled;
        }
        inv.setInventorySlotContents(4, new ItemStack(ModItems.BLOOD_SPRAYER));
        check("blacklist", !recipe.matches(inv, world), "no sprayer copy");
        inv.setInventorySlotContents(4, new ItemStack(Items.iron_pickaxe));
        inv.setInventorySlotContents(0, new ItemStack(Items.diamond));
        check("foreign_ingredient", !recipe.matches(inv, world), "reject extra item");
        for (int i = 0; i < 9; i++) inv.setInventorySlotContents(i, new ItemStack(ModItems.MIMICREAM));
        ItemStack enchanted = new ItemStack(Items.iron_pickaxe);
        enchanted.setStackDisplayName("NBT retained");
        enchanted.addEnchantment(Enchantment.efficiency, 2);
        int mending = -1;
        for (Enchantment e : Enchantment.enchantmentsList)
            if (e != null && industries.angelic.mobrewind.api.mimicube.MimicubeRegistry.isMending(e.effectId)) {
                mending = e.effectId;
                enchanted.addEnchantment(e, 1);
                break;
            }
        inv.setInventorySlotContents(4, enchanted);
        ItemStack copy = recipe.getCraftingResult(inv);
        check(
            "recipe_enchanted",
            copy.getDisplayName()
                .equals("NBT retained")
                && net.minecraft.enchantment.EnchantmentHelper
                    .getEnchantmentLevel(Enchantment.efficiency.effectId, copy) == 2,
            "name and efficiency retained");
        if (mending >= 0) check(
            "recipe_mending_provider",
            net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(mending, copy) == 0
                && net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(mending, enchanted) == 1,
            "actual installed Mending provider; original untouched");
        else MobRewind.LOG.info("[MimicubeQA] PENDING no Mending provider installed");
        InventoryCrafting ordinary = new InventoryCrafting(dummy, 3, 3);
        ordinary.setInventorySlotContents(0, new ItemStack(Blocks.planks));
        new SlotCrafting(p, ordinary, new InventoryCraftResult(), 0, 0, 0)
            .onPickupFromSlot(p, new ItemStack(Items.stick));
        check(
            "unrelated_craft_consumes",
            ordinary.getStackInSlot(0) == null,
            "no remainder hook outside matching recipe");
    }

    private void next(int value) {
        clean();
        stage = value;
        ticks = hops = hits = shots = firstShot = 0;
        lastShot = 0;
        minShotGap = Integer.MAX_VALUE;
        closest = Double.MAX_VALUE;
        cube = cube(.5, .5, false);
        victim = cow(.5, 10.5);
        lastHealth = victim.getHealth();
        cube.setAttackTarget(victim);
        ground = cube.onGround;
        if (stage >= 2) cube.setCurrentItemOrArmor(0, new ItemStack(Items.bow));
        if (stage >= 4) {
            world.difficultySetting = stage == 5 ? net.minecraft.world.EnumDifficulty.HARD
                : net.minecraft.world.EnumDifficulty.NORMAL;
            for (int dx = -6; dx <= 6; dx++)
                for (int y = 181; y <= 187; y++) world.setBlock(x + dx, y, z + 5, Blocks.air, 0, 2);
            // Only its attacks
            Hosts.drive(cube, EntityMimicube.COMBAT);
        }
        if (stage == 3) {
            cube.setCurrentItemOrArmor(0, new ItemStack(Items.bow));
            for (int dx = -6; dx <= 6; dx++)
                for (int y = 181; y <= 187; y++) world.setBlock(x + dx, y, z + 5, Blocks.stone, 0, 2);
        }
        MobRewind.LOG.info("[MimicubeQA] STAGE {}", stage);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || stage == 0) return;
        try {
            ticks++;
            if (ground && !cube.onGround && cube.motionY > 0) hops++;
            ground = cube.onGround;
            closest = Math.min(closest, cube.getDistanceToEntity(victim));
            if (victim.getHealth() < lastHealth) {
                hits++;
                lastHealth = victim.getHealth();
            }
            if (ticks >= (stage == 1 ? 300 : 240)) {
                String detail = "hops=" + hops
                    + " hits="
                    + hits
                    + " closest="
                    + closest
                    + " shots="
                    + shots
                    + " firstShot="
                    + firstShot;
                check("alive_stage_" + stage, cube.isEntityAlive() && victim.isEntityAlive(), detail);
                if (stage == 1) {
                    check("full_ai_hops", hops >= 3, detail);
                    check("full_ai_melee", hits >= 2 && closest < 2.3, detail);
                } else if (stage == 2) {
                    check("full_ai_ranged", shots >= 2, detail);
                    check("draw_delay", firstShot >= 20, detail);
                } else if (stage == 3) check("wall_blocks_arrows", shots == 0, detail);
                else check(
                    "isolated_bow_cooldown_" + stage,
                    shots >= 2 && minShotGap == (stage == 5 ? 40 : 80),
                    detail + " minGap=" + minShotGap);
                if (stage < 5) next(stage + 1);
                else finish();
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .001;
    }

    private void check(String label, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[MimicubeQA] {} {} {}", ok ? "PASS" : "FAIL", label, detail);
    }

    private void clean() {
        for (Entity e : owned) e.setDead();
        owned.clear();
        cancelDamage = null;
    }

    private void finish() {
        MobRewind.LOG.info("[MimicubeQA] SUMMARY passed={} failed={}", passed, failed);
        stage = 0;
        clean();
        chunks.close();
        if (previousDifficulty != null) world.difficultySetting = previousDifficulty;
    }

    private void fail(Throwable t) {
        failed++;
        MobRewind.LOG.error("[MimicubeQA] FAIL exception", t);
        finish();
    }
}

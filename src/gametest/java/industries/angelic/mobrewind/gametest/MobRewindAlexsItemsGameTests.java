package industries.angelic.mobrewind.gametest;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
import industries.angelic.behavioral.gametest.TestPlayer;
import industries.angelic.mobrewind.api.seal.SealRegistry;
import industries.angelic.mobrewind.common.block.BlockRainbowGlass;
import industries.angelic.mobrewind.common.block.BlockSculkBoomer;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.block.TileEntityTransmutationTable;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.common.entity.EntityCombJelly;
import industries.angelic.mobrewind.common.entity.EntityCrimsonMosquito;
import industries.angelic.mobrewind.common.entity.EntityRockyRoller;
import industries.angelic.mobrewind.common.entity.EntitySquidGrapple;
import industries.angelic.mobrewind.common.entity.EntityTendonSegment;
import industries.angelic.mobrewind.common.entity.EntityVineLasso;
import industries.angelic.mobrewind.common.event.AlexsArmorHandler;
import industries.angelic.mobrewind.common.event.Lassos;
import industries.angelic.mobrewind.common.item.ItemBannerPattern;
import industries.angelic.mobrewind.common.item.ItemTendonWhip;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.common.rainbow.Rainbows;
import industries.angelic.mobrewind.common.transmutation.ContainerTransmutationTable;

/**
 * Alex's Mobs' later items: lava bottles, the rock shell chestplate's roll and the shells for it, and the recipes and
 * seal reward that bring the rest in.
 */
public final class MobRewindAlexsItemsGameTests {

    private MobRewindAlexsItemsGameTests() {}

    @GameTest(description = "each registered spawn egg can be picked from its mob")
    public static void pickSpawnEgg(TestContext t) {
        String prefix = "mobrewind:spawn_egg_";
        boolean endergrade = false;
        for (Object entry : Item.itemRegistry) {
            String key = Item.itemRegistry.getNameForObject(entry);
            if (key == null || !key.startsWith(prefix)) continue;
            String species = key.substring(prefix.length());
            Entity mob = EntityList.createEntityByName("mobrewind." + species, t.world());
            t.check(mob != null, "missing mob for " + key);
            ItemStack picked = mob.getPickedResult(new MovingObjectPosition(mob));
            t.check(picked != null && picked.getItem() == entry && picked.stackSize == 1, "wrong pick for " + key);
            if (entry == ModItems.ENDERGRADE_SPAWN_EGG) endergrade = true;
        }
        t.check(endergrade, "standalone endergrade egg missing");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "a grapple measures its slack from the feet even on the local player")
    public static void grappleSlack(TestContext t) {
        t.fill(3, 0, -2, 3, 4, 2, Blocks.stone);
        EntityPlayerMP player = t.player("Grappler", 0, 0)
            .entity();
        EntitySquidGrapple hook = new EntitySquidGrapple(t.world(), player, true);
        hook.shoot(1, 0, 0, 4, 0);
        hook.onUpdate();
        t.check(hook.isStuck(), "the grapple missed");
        // Simulate EntityPlayerSP, whose posY is above its feet. The hook is 1.7 east and 1.5 up.
        MobRewindAttachmentGameTests.localOrigin(player);
        player.setPosition(hook.posX - 1.7, hook.posY - 1.5 + player.yOffset, hook.posZ);
        player.motionX = player.motionY = player.motionZ = 0;
        hook.onUpdate();
        t.check(player.motionX > .15, "the grapple went slack too early");
        t.sequence()
            .succeed();
    }

    @GameTest(
        timeout = 20,
        description = "a glass bottle used on a lava source fills with lava and sets its filler alight")
    public static void lavaBottleFills(TestContext t) {
        t.fill(-1, 0, 2, 1, 0, 4, Blocks.lava);
        TestPlayer filler = t.player("Filler", 0, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        filler.undying();
        t.sequence()
            .then(() -> {
                filler.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Items.glass_bottle, 2));
                // South and down at the lava three blocks off, from the filler's eyes.
                filler.entity().rotationYaw = 0;
                filler.entity().rotationPitch = 20;
                t.check(AlexsArmorHandler.fillLavaBottle(t.world(), filler.entity()), "the bottle didn't fill");
                t.check(filler.entity().inventory.hasItem(ModItems.LAVA_BOTTLE), "the filler has no lava bottle");
                t.check(
                    filler.entity()
                        .isBurning(),
                    "the lava didn't burn the filler");
                t.check(
                    filler.entity()
                        .getCurrentEquippedItem().stackSize == 1,
                    "the glass bottle wasn't used up");
            })
            .succeed();
    }

    @GameTest(timeout = 20, description = "one click at lava with a block behind it fills one glass bottle, not two")
    public static void lavaBottleFillsOnce(TestContext t) {
        t.fill(-1, 0, 2, 1, 0, 4, Blocks.lava);
        TestPlayer filler = t.player("Filler", 0, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        filler.undying();
        t.sequence()
            .then(() -> {
                EntityPlayerMP player = filler.entity();
                player.setCurrentItemOrArmor(0, new ItemStack(Items.glass_bottle, 3));
                player.rotationYaw = 0;
                player.rotationPitch = 20;
                // The client sends both for one click, as a bottle does nothing to the block behind.
                for (net.minecraftforge.event.entity.player.PlayerInteractEvent.Action action : new net.minecraftforge.event.entity.player.PlayerInteractEvent.Action[] {
                    net.minecraftforge.event.entity.player.PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,
                    net.minecraftforge.event.entity.player.PlayerInteractEvent.Action.RIGHT_CLICK_AIR })
                    net.minecraftforge.event.ForgeEventFactory.onPlayerInteract(
                        player,
                        action,
                        (int) Math.floor(t.x(0)),
                        (int) t.y(0) - 1,
                        (int) Math.floor(t.z(3)),
                        1,
                        t.world());
                t.check(
                    player.getCurrentEquippedItem().stackSize == 2,
                    "bottles left: " + player.getCurrentEquippedItem().stackSize);
            })
            .succeed();
    }

    @GameTest(
        timeout = 60,
        description = "a sprinting player in a rock shell chestplate rolls into a ball and bowls over a pig")
    public static void rockyChestplateRolls(TestContext t) {
        TestPlayer roller = t.player("Roller", -3, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 1, 0);
        float health = pig.getHealth();
        t.sequence()
            // A roll waits a second after the last, counted from the roller's first tick.
            .waitTicks(25)
            .then(() -> {
                roller.entity()
                    .setCurrentItemOrArmor(3, new ItemStack(ModItems.ROCKY_CHESTPLATE));
                roller.entity().rotationYaw = -90;
                roller.sprint(true);
            })
            .waitUntil("it rolls", () -> AlexsArmorHandler.isRockyRolling(roller.entity()), 5)
            .waitUntil("the roll hurts the pig", () -> pig.getHealth() < health, 40)
            .then(() -> {
                roller.sprint(false);
                roller.sneak(true);
            })
            .waitUntil("sneaking ends the roll", () -> !AlexsArmorHandler.isRockyRolling(roller.entity()), 30)
            .succeed();
    }

    @GameTest(timeout = 300, description = "rocky rollers drop their shells three times in four")
    public static void rockyRollersDropShells(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(t.x(-12), t.y(-1), t.z(-12), t.x(12), t.y(6), t.z(12));
        int[] killed = new int[1];
        t.sequence()
            .then(() -> {
                for (int i = 0; i < 16; i++) {
                    EntityRockyRoller roller = t.spawn(EntityRockyRoller::new, -10 + (i % 4) * 6, -6 + (i / 4) * 4);
                    roller.attackEntityFrom(DamageSource.outOfWorld, 1000);
                    killed[0]++;
                }
            })
            .waitTicks(30)
            .then(() -> {
                int shells = 0;
                for (Object o : t.world()
                    .getEntitiesWithinAABB(EntityItem.class, box)) {
                    ItemStack stack = ((EntityItem) o).getEntityItem();
                    if (stack.getItem() == ModItems.ROCKY_SHELL) shells += stack.stackSize;
                }
                t.check(shells >= 6 && shells <= killed[0], shells + " shells from " + killed[0] + " rocky rollers");
            })
            .succeed();
    }

    @GameTest(timeout = 20, description = "the later items have their recipes, and seals can bring up the Thime disc")
    @SuppressWarnings("unchecked")
    public static void recipesAndRewards(TestContext t) {
        t.sequence()
            .then(() -> {
                boolean sopa = false, chestplate = false, boots = false, tack = false, saddle = false;
                for (IRecipe recipe : (List<IRecipe>) CraftingManager.getInstance()
                    .getRecipeList()) {
                    ItemStack out = recipe.getRecipeOutput();
                    if (out == null) continue;
                    sopa |= out.getItem() == ModItems.SOPA_DE_MACACO;
                    chestplate |= out.getItem() == ModItems.ROCKY_CHESTPLATE;
                    boots |= out.getItem() == ModItems.FLYING_FISH_BOOTS;
                    tack |= out.getItem() == ModItems.STRADDLE_HELMET;
                    saddle |= out.getItem() == ModItems.STRADDLE_SADDLE;
                }
                t.check(
                    sopa && chestplate && boots && tack && saddle,
                    "sopa " + sopa
                        + ", chestplate "
                        + chestplate
                        + ", boots "
                        + boots
                        + ", tack "
                        + tack
                        + ", saddle "
                        + saddle);
                ItemStack disc = SealRegistry.reward("alexsmobs:music_disc_thime");
                t.check(disc != null && disc.getItem() == ModItems.MUSIC_DISC_THIME, "seals don't bring up Thime");
            })
            .succeed();
    }

    @GameTest(
        timeout = 200,
        description = "a zombie leaves a kimono's wearer be until it is hit, and the kimono reaches further")
    public static void kimonoCalmsUndead(TestContext t) {
        TestPlayer wearer = t.player("Wearer", 0, -4)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        wearer.undying();
        EntityZombie zombie = t.spawnVanilla(EntityZombie::new, 0, 3);
        // A helmet keeps it from burning up in the sun.
        zombie.setCurrentItemOrArmor(4, new ItemStack(Items.leather_helmet));
        double reach = ((EntityPlayerMP) wearer.entity()).theItemInWorldManager.getBlockReachDistance();
        t.sequence()
            .then(
                () -> wearer.entity()
                    .setCurrentItemOrArmor(3, new ItemStack(ModItems.UNSETTLING_KIMONO)))
            .waitTicks(100)
            .then(() -> {
                t.check(zombie.getAttackTarget() != wearer.entity(), "the zombie went for the kimono's wearer");
                t.check(!wearer.wasHurt(), "the zombie hurt the kimono's wearer");
                double now = ((EntityPlayerMP) wearer.entity()).theItemInWorldManager.getBlockReachDistance();
                t.check(Math.abs(now - reach - 2) < .01, "the kimono reach is " + now + " over " + reach);
                zombie.attackEntityFrom(net.minecraft.util.DamageSource.causePlayerDamage(wearer.entity()), 1);
            })
            .waitUntil("the hit zombie fights back", () -> zombie.getAttackTarget() == wearer.entity(), 60)
            .succeed();
    }

    @GameTest(timeout = 300, description = "mosquito repellent stew keeps crimson mosquitoes away")
    public static void repellentStewRepels(TestContext t) {
        TestPlayer eater = t.player("Eater", 0, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        eater.undying();
        EntityCrimsonMosquito mosquito = t.spawnAt(EntityCrimsonMosquito::new, 4, 2, 0, false);
        t.sequence()
            .then(() -> {
                ItemStack stew = new ItemStack(ModItems.MOSQUITO_REPELLENT_STEW);
                ItemStack left = stew.getItem()
                    .onEaten(stew, t.world(), eater.entity());
                t.check(left != null && left.getItem() == Items.bowl, "the stew left no bowl");
                t.check(
                    eater.entity()
                        .isPotionActive(ModEffects.MOSQUITO_REPELLENT),
                    "the stew gave no repellent");
            })
            .waitUntil(
                "the mosquito keeps away",
                () -> mosquito.getFleeingEntityId() == eater.entity()
                    .getEntityId(),
                120)
            .waitTicks(100)
            .then(() -> {
                t.check(mosquito.getAttackTarget() != eater.entity(), "the mosquito hunts the repellent's wearer");
                t.check(!eater.wasHurt(), "the mosquito got at the repellent's wearer");
            })
            .succeed();
    }

    @GameTest(
        timeout = 100,
        description = "a banana slug slime block soaks up water as mucus, which wastes away without it")
    public static void slimeSoaksUpWater(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.fill(-3, 0, -3, 3, 0, 3, Blocks.glass);
        t.fill(-2, 0, -2, 2, 0, 2, Blocks.water);
        int x = (int) Math.floor(t.x(0)), y = (int) Math.floor(t.y(1)), z = (int) Math.floor(t.z(0));
        t.sequence()
            .then(
                () -> t.world()
                    .setBlock(x, y, z, ModBlocks.BANANA_SLUG_SLIME_BLOCK))
            .waitTicks(5)
            .then(() -> {
                int mucus = 0, water = 0;
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                    net.minecraft.block.Block block = t.world()
                        .getBlock(x + dx, y - 1, z + dz);
                    mucus += block == ModBlocks.CRYSTALIZED_BANANA_SLUG_MUCUS ? 1 : 0;
                    water += block.getMaterial() == net.minecraft.block.material.Material.water ? 1 : 0;
                }
                t.check(mucus == 25 && water == 0, mucus + " mucus and " + water + " water left");
                t.world()
                    .setBlockToAir(x, y, z);
            })
            .waitUntil("the mucus wastes away", () -> {
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (t.world()
                    .getBlock(x + dx, y - 1, z + dz) == ModBlocks.CRYSTALIZED_BANANA_SLUG_MUCUS) return false;
                return true;
            }, 80)
            .succeed();
    }

    @GameTest(
        timeout = 40,
        description = "rainbow jelly makes a pig rainbow, a renamed one a flag, and a sponge washes it off")
    public static void rainbowJellyAndSponge(TestContext t) {
        TestPlayer player = t.player("Painter", 0, -3)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 0, 0);
        t.sequence()
            .then(() -> {
                player.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(ModItems.RAINBOW_JELLY, 2));
                t.check(
                    player.entity()
                        .interactWith(pig),
                    "the jelly did nothing");
                t.check(Rainbows.get(pig) == 1, "the pig is " + Rainbows.get(pig) + ", not rainbow");
                ItemStack trans = new ItemStack(ModItems.RAINBOW_JELLY);
                trans.setStackDisplayName("Trans Jelly");
                player.entity()
                    .setCurrentItemOrArmor(0, trans);
                player.entity()
                    .interactWith(pig);
                t.check(Rainbows.get(pig) == 2, "the renamed jelly gave " + Rainbows.get(pig));
                player.entity()
                    .setCurrentItemOrArmor(0, new ItemStack(Blocks.sponge));
                player.entity()
                    .interactWith(pig);
                t.check(Rainbows.get(pig) == 0, "the sponge left " + Rainbows.get(pig));
            })
            .succeed();
    }

    @GameTest(
        timeout = 60,
        description = "comb jellies drop rainbow jelly, and rainbow glass drifts in colour from block to block")
    public static void rainbowJellyAndGlass(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(t.x(-12), t.y(-1), t.z(-12), t.x(12), t.y(6), t.z(12));
        t.sequence()
            .then(() -> {
                for (int i = 0; i < 8; i++) t.spawnAt(EntityCombJelly::new, -8 + i * 2, 1, 0, false)
                    .attackEntityFrom(DamageSource.outOfWorld, 1000);
            })
            .waitTicks(30)
            .then(() -> {
                int jellies = 0;
                for (Object o : t.world()
                    .getEntitiesWithinAABB(EntityItem.class, box)) {
                    ItemStack stack = ((EntityItem) o).getEntityItem();
                    if (stack.getItem() == ModItems.RAINBOW_JELLY) jellies += stack.stackSize;
                }
                t.check(jellies > 0, "eight comb jellies dropped no rainbow jelly");
                java.util.Set<Integer> colors = new java.util.HashSet<>();
                for (int x = 0; x < 64; x += 8) colors.add(BlockRainbowGlass.color(x, 64, 0));
                t.check(colors.size() >= 4, "rainbow glass along a row shows " + colors.size() + " colours");
            })
            .succeed();
    }

    @GameTest(
        timeout = 80,
        description = "a sculk boomer hears a roar and screams a ring that hurts a pig three blocks off; powered, it keeps quiet")
    public static void sculkBoomerScreams(TestContext t) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        int x = (int) Math.floor(t.x(0)), y = (int) Math.floor(t.y(0)), z = (int) Math.floor(t.z(0));
        int lx = (int) Math.floor(t.x(8));
        EntityPig pig = t.spawnVanilla(EntityPig::new, 3, 0);
        EntityPig calm = t.spawnVanilla(EntityPig::new, 11, 0);
        float health = pig.getHealth(), calmHealth = calm.getHealth();
        t.sequence()
            .then(() -> {
                t.world()
                    .setBlock(x, y, z, ModBlocks.SCULK_BOOMER);
                t.world()
                    .setBlock(lx, y, z, ModBlocks.SCULK_BOOMER);
                t.world()
                    .setBlock(lx, y + 1, z, Blocks.redstone_block);
            })
            .waitTicks(2)
            .then(() -> {
                BlockSculkBoomer.hear(t.world(), t.x(2), t.y(1), t.z(0));
                BlockSculkBoomer.hear(t.world(), t.x(10), t.y(1), t.z(0));
            })
            .waitUntil("the pig in the ring is hurt", () -> pig.getHealth() < health, 30)
            .waitTicks(25)
            .then(() -> t.check(calm.getHealth() == calmHealth, "the powered boomer screamed"))
            .succeed();
    }

    @GameTest(
        timeout = 200,
        description = "a thrown vine lasso catches a pig, which is dragged after its holder and untied by hand")
    public static void vineLassoLeadsAPig(TestContext t) {
        TestPlayer holder = t.player("Holder", -3, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        EntityPig pig = t.spawnVanilla(EntityPig::new, 1, 0);
        double[] far = new double[1];
        t.sequence()
            .then(() -> {
                EntityVineLasso lasso = new EntityVineLasso(t.world(), holder.entity());
                lasso.setThrowableHeading(
                    pig.posX - lasso.posX,
                    pig.posY + .5 - lasso.posY,
                    pig.posZ - lasso.posZ,
                    1,
                    0);
                t.world()
                    .spawnEntityInWorld(lasso);
            })
            .waitUntil("the lasso catches the pig", () -> Lassos.lassoedTo(pig) == holder.entity(), 40)
            .then(() -> {
                holder.entity()
                    .setPositionAndUpdate(t.x(-12), t.y(0), t.z(0));
                far[0] = pig.getDistanceToEntity(holder.entity());
            })
            .waitUntil(
                "the pig is dragged after its holder",
                () -> pig.getDistanceToEntity(holder.entity()) < far[0] - 3,
                80)
            .then(() -> {
                holder.entity()
                    .setCurrentItemOrArmor(0, null);
                holder.entity()
                    .interactWith(pig);
                t.check(!Lassos.isLassoed(pig), "the pig is still lassoed after untying");
            })
            .succeed();
    }

    @GameTest(
        timeout = 120,
        description = "a stink ray's cloud sickens a pig and sets a zombie on it, and a stink bottle reloads it")
    public static void stinkRayReeks(TestContext t) {
        TestPlayer shooter = t.player("Shooter", -4, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        shooter.undying();
        EntityPig pig = t.spawnVanilla(EntityPig::new, 0, 0);
        EntityZombie zombie = t.spawnVanilla(EntityZombie::new, 0, 8);
        zombie.setCurrentItemOrArmor(4, new ItemStack(Items.leather_helmet));
        ItemStack ray = new ItemStack(ModItems.STINK_RAY);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                shooter.entity().rotationYaw = -90;
                shooter.entity().rotationYawHead = -90;
                shooter.entity().rotationPitch = 15;
                shooter.entity()
                    .setCurrentItemOrArmor(0, ray);
                ray.getItem()
                    .onPlayerStoppedUsing(ray, t.world(), shooter.entity(), 72000 - 20);
                t.check(ray.getItemDamage() == 1, "the shot didn't use the ray: damage " + ray.getItemDamage());
            })
            .waitUntil("the cloud sickens the pig", () -> pig.isPotionActive(net.minecraft.potion.Potion.confusion), 40)
            .waitUntil("the zombie turns on the pig", () -> zombie.getAttackTarget() == pig, 10)
            .then(() -> {
                ray.setItemDamage(ray.getMaxDamage() - 1);
                shooter.entity().inventory.addItemStackToInventory(new ItemStack(ModItems.STINK_BOTTLE));
                ray.getItem()
                    .onItemRightClick(ray, t.world(), shooter.entity());
                t.check(ray.getItemDamage() == 0, "the stink bottle didn't load it");
                t.check(shooter.entity().inventory.hasItem(Items.glass_bottle), "no glass bottle came back");
            })
            .succeed();
    }

    /** Grappling squok tentacles stuck to a stone wall eight blocks east. */
    private static EntitySquidGrapple[] grapples(TestContext t, TestPlayer owner, int count) {
        EntitySquidGrapple[] hooks = new EntitySquidGrapple[count];
        for (int i = 0; i < count; i++) {
            hooks[i] = new EntitySquidGrapple(t.world(), owner.entity(), true);
            hooks[i].shoot(1, .05, (i - count / 2) * .1, 3, 0);
            t.world()
                .spawnEntityInWorld(hooks[i]);
            EntitySquidGrapple.fired(owner.entity(), hooks[i]);
        }
        return hooks;
    }

    @GameTest(
        timeout = 200,
        description = "a grappling squok's tentacle sticks to a wall and pulls its owner there, and lets go when they sneak")
    public static void squidGrapplePulls(TestContext t) {
        t.fill(8, 0, -3, 8, 6, 3, Blocks.stone);
        TestPlayer owner = t.player("Grappler", -3, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        ItemStack squok = new ItemStack(ModItems.SQUID_GRAPPLE);
        EntitySquidGrapple[] hook = new EntitySquidGrapple[1];
        t.sequence()
            .then(() -> {
                EntityPlayerMP player = owner.entity();
                player.rotationYaw = player.rotationYawHead = -90;
                player.rotationPitch = -5;
                player.setCurrentItemOrArmor(0, squok);
                squok.getItem()
                    .onPlayerStoppedUsing(squok, t.world(), player, squok.getMaxItemUseDuration() - 20);
                List<?> shot = t.world()
                    .getEntitiesWithinAABB(EntitySquidGrapple.class, player.boundingBox.expand(3, 3, 3));
                t.check(shot.size() == 1, shot.size() + " tentacles shot");
                t.check(squok.getItemDamage() == 1, "the squok took " + squok.getItemDamage() + " damage");
                hook[0] = (EntitySquidGrapple) shot.get(0);
            })
            .waitUntil("the tentacle sticks", () -> hook[0].isStuck(), 20)
            .then(() -> {
                t.check(hook[0].face() == ForgeDirection.WEST, "it stuck to the " + hook[0].face() + " face");
                t.check(hook[0].posX > t.x(7) && hook[0].posX < t.x(8), "it hangs at x " + hook[0].posX);
            })
            .waitUntil("it pulls its owner to the wall", () -> owner.entity().posX > t.x(4), 120)
            .then(() -> owner.sneak(true))
            .waitUntil("it lets go and comes back", () -> hook[0].isDead, 30)
            .succeed();
    }

    @GameTest(
        timeout = 100,
        description = "a fifth squid grapple tentacle makes the oldest let go, and one whose block goes lets go too")
    public static void squidGrapplesLetGo(TestContext t) {
        t.fill(8, 0, -3, 8, 6, 3, Blocks.stone);
        TestPlayer owner = t.player("Grappler", -3, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        EntitySquidGrapple[][] hooks = new EntitySquidGrapple[2][];
        t.sequence()
            .then(() -> hooks[0] = grapples(t, owner, 4))
            .waitUntil("four tentacles stick", () -> {
                for (EntitySquidGrapple hook : hooks[0]) if (!hook.isStuck()) return false;
                return true;
            }, 20)
            .then(() -> {
                hooks[1] = grapples(t, owner, 1);
                t.check(hooks[0][0].isWithdrawing(), "the oldest tentacle holds on");
                for (int i = 1; i < 4; i++) t.check(!hooks[0][i].isWithdrawing(), "tentacle " + i + " let go");
                EntitySquidGrapple hook = hooks[0][1];
                t.world()
                    .setBlockToAir(hook.stuckX(), hook.stuckY(), hook.stuckZ());
            })
            .waitUntil("the tentacle on the broken block lets go", () -> hooks[0][1].isWithdrawing(), 5)
            .then(() -> t.check(!hooks[0][2].isWithdrawing(), "another tentacle let go"))
            .succeed();
    }

    @GameTest(
        timeout = 120,
        description = "a tendon whip swung at nothing lashes the nearest pig and chains on to three more, weaker each time")
    public static void tendonWhipChains(TestContext t) {
        TestPlayer whipper = t.player("Whipper", -3, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        EntityPig[] pigs = new EntityPig[5];
        for (int i = 0; i < 5; i++) pigs[i] = t.spawnVanilla(EntityPig::new, i * 3, 0);
        ItemStack whip = new ItemStack(ModItems.TENDON_WHIP);
        float full = pigs[0].getMaxHealth();
        t.sequence()
            .then(() -> {
                whipper.entity()
                    .setCurrentItemOrArmor(0, whip);
                t.check(ItemTendonWhip.swing(whip, whipper.entity()), "no tendon lashed out");
                t.check(!ItemTendonWhip.swing(whip, whipper.entity()), "a second tendon lashed out at once");
                t.check(whip.getItemDamage() == 1, "the whip took " + whip.getItemDamage() + " damage");
            })
            .waitUntil("the chain strikes four pigs", () -> pigs[3].getHealth() < full, 60)
            .then(() -> {
                float[] dealt = { 4, 3, 2, 2 };
                for (int i = 0; i < 4; i++) t.check(
                    Math.abs(full - pigs[i].getHealth() - dealt[i]) < .01,
                    "pig " + i + " lost " + (full - pigs[i].getHealth()) + ", not " + dealt[i]);
            })
            .waitUntil("the chain draws back", () -> EntityTendonSegment.canLaunch(whipper.entity()), 40)
            .then(() -> t.check(pigs[4].getHealth() == full, "a fifth pig was struck"))
            .succeed();
    }

    @GameTest(timeout = 60, description = "a tendon whip's hit lashes a tendon that chains on to the next pig")
    public static void tendonWhipHitChains(TestContext t) {
        TestPlayer whipper = t.player("Whipper", -2, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        EntityPig first = t.spawnVanilla(EntityPig::new, 0, 0), second = t.spawnVanilla(EntityPig::new, 4, 0);
        t.sequence()
            .then(
                () -> {
                    whipper.entity()
                        .setCurrentItemOrArmor(0, new ItemStack(ModItems.TENDON_WHIP));
                })
            // A held item's attack damage counts from the next tick.
            .waitTicks(2)
            .then(() -> {
                whipper.attack(first);
                t.check(
                    Math.abs(first.getMaxHealth() - first.getHealth() - 5) < .01,
                    "the hit dealt " + (first.getMaxHealth() - first.getHealth()));
                t.check(!EntityTendonSegment.canLaunch(whipper.entity()), "the hit lashed no tendon");
            })
            .waitUntil("the tendon chains on to the second pig", () -> second.getHealth() < second.getMaxHealth(), 30)
            .succeed();
    }

    @GameTest(
        timeout = 60,
        description = "a transmutation table opens for a player, offers three things and turns a stack into one for three experience")
    public static void transmutationTableTransmutes(TestContext t) {
        t.setBlock(0, 0, 2, ModBlocks.TRANSMUTATION_TABLE);
        TestPlayer player = t.player("Transmuter", 0, 0)
            .gameMode(WorldSettings.GameType.SURVIVAL);
        int x = (int) Math.floor(t.x(0)), y = (int) t.y(0), z = (int) Math.floor(t.z(2));
        TileEntityTransmutationTable table = (TileEntityTransmutationTable) t.world()
            .getTileEntity(x, y, z);
        ContainerTransmutationTable[] menu = new ContainerTransmutationTable[1];
        t.sequence()
            .then(() -> {
                t.check(table != null, "the table has no tile entity");
                t.check(
                    ModBlocks.TRANSMUTATION_TABLE.onBlockActivated(t.world(), x, y, z, player.entity(), 1, .5F, 1, .5F),
                    "the table didn't open");
                t.check(
                    player.entity().openContainer instanceof ContainerTransmutationTable,
                    "the player has " + player.entity().openContainer + " open");
                menu[0] = (ContainerTransmutationTable) player.entity().openContainer;
            })
            .waitUntil("it offers three things", table::hasPossibilities, 5)
            .then(() -> {
                ItemStack cobble = new ItemStack(Blocks.cobblestone, 64);
                menu[0].transmuteSlot()
                    .putStack(cobble);
                player.entity()
                    .addExperienceLevel(2);
                t.check(!menu[0].transmute(player.entity(), 2), "it transmuted for two levels");
                player.entity()
                    .addExperienceLevel(3);
                ItemStack offer = table.getPossibility(2);
                t.check(menu[0].transmute(player.entity(), 2), "it didn't transmute for five levels");
                ItemStack result = menu[0].transmuteSlot()
                    .getStack();
                t.check(
                    result != null && result.getItem() == offer.getItem()
                        && result.stackSize == Math.max(1, 64 * offer.getMaxStackSize() / 64),
                    "the cobblestone became " + result);
                // Five levels are 85 points; three fewer leave level four and 14 of 17.
                t.check(
                    player.entity().experienceLevel == 4 && Math.round(
                        player.entity().experience * player.entity()
                            .xpBarCap())
                        == 14,
                    "the player has level " + player.entity().experienceLevel + " and " + player.entity().experience);
                t.check(
                    table.getData(player.entity())
                        .getWeight(cobble) > 0,
                    "it didn't remember the cobblestone");
                t.check(table.getTotalTransmuteCount() == 64, table.getTotalTransmuteCount() + " transmuted");
                NBTTagCompound tag = new NBTTagCompound();
                table.writeToNBT(tag);
                TileEntityTransmutationTable copy = new TileEntityTransmutationTable();
                copy.readFromNBT(tag);
                t.check(
                    copy.getTotalTransmuteCount() == 64 && copy.hasPossibilities()
                        && copy.getData(player.entity()) != null
                        && copy.getData(player.entity())
                            .getWeight(cobble)
                            == table.getData(player.entity())
                                .getWeight(cobble),
                    "the table didn't survive a save");
                boolean recipe = false;
                for (Object o : CraftingManager.getInstance()
                    .getRecipeList()) {
                    ItemStack output = ((IRecipe) o).getRecipeOutput();
                    recipe |= output != null
                        && output.getItem() == Item.getItemFromBlock(ModBlocks.TRANSMUTATION_TABLE);
                }
                t.check(recipe, "the table has no recipe");
                player.entity()
                    .closeScreen();
                t.check(
                    player.entity().inventory.hasItem(result.getItem()),
                    "closing the table didn't hand back its stack");
            })
            .succeed();
    }

    @GameTest(
        timeout = 20,
        description = "with Et Futurum Requiem's banners, each Alex's Mobs pattern crafts onto a banner and stays in the grid")
    public static void bannerPatternsCraft(TestContext t) {
        t.sequence()
            .then(() -> {
                if (!cpw.mods.fml.common.Loader.isModLoaded("etfuturum")
                    || !ganymedes01.etfuturum.ModBlocks.BANNER.isEnabled()) return;
                net.minecraft.inventory.InventoryCrafting grid = new net.minecraft.inventory.InventoryCrafting(
                    new net.minecraft.inventory.Container() {

                        @Override
                        public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer player) {
                            return true;
                        }
                    },
                    3,
                    3);
                Item[] patterns = { ModItems.HAWK_BANNER_PATTERN, ModItems.EMU_BANNER_PATTERN,
                    ModItems.KANGAROO_BANNER_PATTERN, ModItems.SNAKE_BANNER_PATTERN, ModItems.BEAR_BANNER_PATTERN };
                for (Item pattern : patterns) {
                    String name = "mobrewind_" + ((ItemBannerPattern) pattern).key();
                    for (int i = 0; i < 9; i++) grid.setInventorySlotContents(i, null);
                    grid.setInventorySlotContents(0, new ItemStack(ganymedes01.etfuturum.ModBlocks.BANNER.get()));
                    grid.setInventorySlotContents(1, new ItemStack(pattern));
                    grid.setInventorySlotContents(2, new ItemStack(Items.dye, 1, 1));
                    ItemStack banner = CraftingManager.getInstance()
                        .findMatchingRecipe(grid, t.world());
                    String id = banner == null || !banner.hasTagCompound() ? null
                        : banner.getTagCompound()
                            .getCompoundTag("BlockEntityTag")
                            .getTagList("Patterns", 10)
                            .getCompoundTagAt(0)
                            .getString("Pattern");
                    ganymedes01.etfuturum.tileentities.TileEntityBanner.EnumBannerPattern applied = id == null ? null
                        : ganymedes01.etfuturum.tileentities.TileEntityBanner.EnumBannerPattern.getPatternByID(id);
                    t.check(
                        applied != null && name.equals(applied.getPatternName()),
                        name + " crafted " + banner + " with pattern " + id);
                    t.check(
                        pattern.getContainerItem(new ItemStack(pattern))
                            .getItem() == pattern
                            && !pattern.doesContainerItemLeaveCraftingGrid(new ItemStack(pattern)),
                        name + " doesn't stay in the grid");
                }
            })
            .succeed();
    }
}

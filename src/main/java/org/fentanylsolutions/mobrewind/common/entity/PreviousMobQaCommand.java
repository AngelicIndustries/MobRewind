package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import org.fentanylsolutions.mobrewind.MobRewind;

import com.github.alexthe666.citadel.animation.Animation;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Engine smoke and negative-case review of the ten ports preceding Crimson Mosquito. */
public final class PreviousMobQaCommand extends CommandBase {

    private int passed, failed;

    @Override
    public String getCommandName() {
        return "mobrewind_previousqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_previousqa";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 4;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        WorldServer world = MinecraftServer.getServer()
            .worldServerForDimension(0);
        int x = world.getSpawnPoint().posX + 576, z = world.getSpawnPoint().posZ + 576;
        QaChunkLease chunks = new QaChunkLease();
        passed = failed = 0;
        try {
            chunks.around(world, x, z);
            for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
                world.setBlock(x + dx, 180, z + dz, Blocks.stone, 0, 2);
                for (int y = 181; y <= 187; y++) world.setBlockToAir(x + dx, y, z + dz);
            }
            EntityLiving[] entities = { new EntityGrizzlyBear(world), new EntityRoadrunner(world),
                new EntityBoneSerpent(world), new EntityGazelle(world), new EntityCrocodile(world),
                new EntityFly(world), new EntityHummingbird(world), new EntityOrca(world), new EntitySunbird(world),
                new EntityGorilla(world) };
            for (EntityLiving entity : entities) {
                String name = entity.getClass()
                    .getSimpleName();
                check(
                    name + "_attributes",
                    entity.getMaxHealth() > 0 && Double.isFinite(
                        entity.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                            .getAttributeValue()));
                float width = entity.width, height = entity.height;
                if (entity instanceof EntityAgeable) {
                    EntityAgeable ageable = (EntityAgeable) entity;
                    ageable.setGrowingAge(-1200);
                    check(
                        name + "_baby_dimensions",
                        Math.abs(entity.width - width * .5) < .001 && Math.abs(entity.height - height * .5) < .001);
                }
                entity.setLocationAndAngles(x + .5, 181, z + .5, 179, 0);
                entity.setHealth(entity.getMaxHealth() * .5F);
                NBTTagCompound saved = new NBTTagCompound();
                entity.writeToNBTOptional(saved); // Includes the registry id; writeToNBT alone does not.
                Entity restored = EntityList.createEntityFromNBT(saved, world);
                check(
                    name + "_registry_nbt",
                    restored != null && restored.getClass() == entity.getClass()
                        && restored.getUniqueID()
                            .equals(entity.getUniqueID()));
                if (restored instanceof EntityLiving) check(
                    name + "_reload_health",
                    Math.abs(((EntityLiving) restored).getHealth() - entity.getHealth()) < .001);
                if (restored instanceof EntityAgeable) {
                    check(name + "_reload_age", ((EntityAgeable) restored).getGrowingAge() == -1200);
                    dimensions(name + "_reload_baby_box", restored, width * .5, height * .5);
                    ((EntityAgeable) restored).setGrowingAge(0);
                    if (Math.abs(restored.width - width) >= .001 || Math.abs(restored.height - height) >= .001)
                        MobRewind.LOG.info(
                            "[PreviousQA] SIZE {} expected={}x{} actual={}x{} age={}",
                            name,
                            width,
                            height,
                            restored.width,
                            restored.height,
                            ((EntityAgeable) restored).getGrowingAge());
                    check(
                        name + "_adult_dimensions_restored",
                        Math.abs(restored.width - width) < .001 && Math.abs(restored.height - height) < .001);
                }
                if (restored != null) restored.setDead();
                entity.setDead();
            }
            growthReview(world, x, z);
            combatReview(world, x, z);
        } catch (Throwable error) {
            check("exception", false);
            MobRewind.LOG.error("[PreviousQA] exception", error);
        } finally {
            chunks.close();
        }
        MobRewind.LOG.info("[PreviousQA] COMPLETE passed={} failed={}", passed, failed);
        sender.addChatMessage(
            new ChatComponentText("[PreviousQA] passed=" + passed + " failed=" + failed + "; details in log"));
    }

    private void growthReview(WorldServer world, int x, int z) {
        EntityAgeable[] entities = { new EntityGrizzlyBear(world), new EntityCrocodile(world) };
        for (EntityAgeable entity : entities) {
            String name = entity.getClass()
                .getSimpleName();
            double width = entity instanceof EntityGrizzlyBear ? 1.6 : 2.15;
            double height = entity instanceof EntityGrizzlyBear ? 1.8 : .75;
            RattlesnakeQaCommand.freeze(entity);
            entity.setPosition(x + .5, 181, z + .5);
            dimensions(name + "_initial_adult_box", entity, width, height);
            entity.setGrowingAge(-5);
            for (int i = 0; i < 4; i++) {
                entity.onLivingUpdate();
                dimensions(name + "_baby_tick_" + i, entity, width * .5, height * .5);
            }
            check(name + "_last_baby_tick", entity.getGrowingAge() == -1);
            entity.onLivingUpdate();
            check(name + "_natural_adulthood", entity.getGrowingAge() == 0);
            dimensions(name + "_natural_adult_box", entity, width, height);
            entity.onLivingUpdate();
            dimensions(name + "_stable_adult_box", entity, width, height);

            if (entity instanceof EntityGrizzlyBear) {
                EntityGrizzlyBear bear = (EntityGrizzlyBear) entity;
                for (int cycle = 0; cycle < 3; cycle++) {
                    bear.setStanding(true);
                    dimensions("bear_adult_standing_" + cycle, bear, 1.7, 2.75);
                    bear.setGrowingAge(-1200);
                    dimensions("bear_baby_standing_" + cycle, bear, .85, 1.375);
                    bear.setStanding(false);
                    dimensions("bear_baby_quadruped_" + cycle, bear, .8, .9);
                    bear.setGrowingAge(0);
                    dimensions("bear_adult_quadruped_" + cycle, bear, 1.6, 1.8);
                }
            }
            entity.setDead();
        }
    }

    private void dimensions(String name, Entity entity, double width, double height) {
        boolean matches = Math.abs(entity.width - width) < .001 && Math.abs(entity.height - height) < .001
            && Math.abs(entity.boundingBox.maxX - entity.boundingBox.minX - width) < .001
            && Math.abs(entity.boundingBox.maxZ - entity.boundingBox.minZ - width) < .001
            && Math.abs(entity.boundingBox.maxY - entity.boundingBox.minY - height) < .001;
        if (!matches) MobRewind.LOG.info(
            "[PreviousQA] SIZE {} expected={}x{} actual={}x{} box={}",
            name,
            width,
            height,
            entity.width,
            entity.height,
            entity.boundingBox);
        check(name, matches);
    }

    private void combatReview(WorldServer world, int x, int z) {
        Animation[] attacks = { EntityGrizzlyBear.ANIMATION_SWIPE_LEFT, EntityGrizzlyBear.ANIMATION_SWIPE_RIGHT,
            EntityGrizzlyBear.ANIMATION_MAUL };
        String[] names = { "swipe_left", "swipe_right", "maul" };
        for (int i = 0; i < attacks.length; i++) {
            bearAttack(world, x, z, names[i], attacks[i], false);
            bearAttack(world, x, z, names[i], attacks[i], true);
        }
        for (int tick = 5; tick <= 9; tick++) {
            boolean contact = tick >= 6 && tick <= 8;
            crocodileBite(world, x, z, "frame_" + tick, healthyPig(world), tick, contact ? 10 : 0, contact, false);
        }
        EntityPig protectedTarget = new EntityPig(world) {

            @Override
            public boolean attackEntityFrom(DamageSource source, float amount) {
                return false;
            }
        };
        crocodileBite(world, x, z, "rejected", protectedTarget, 7, 0, false, false);
        crocodileBite(world, x, z, "forge_cancelled", healthyPig(world), 7, 0, false, true);
        EntityPig dyingTarget = healthyPig(world);
        dyingTarget.setHealth(5);
        crocodileBite(world, x, z, "lethal", dyingTarget, 7, 5, false, false);
        EntityPig sneakingTarget = healthyPig(world);
        sneakingTarget.setSneaking(true);
        crocodileBite(world, x, z, "sneaking", sneakingTarget, 7, 10, false, false);
        // A crocodile's eight armor points reduce the ten-point bite to 6.8 damage.
        crocodileBite(world, x, z, "equal_width", new EntityCrocodile(world), 7, 6.8F, false, false);
        EntityPig invulnerableTarget = healthyPig(world);
        invulnerableTarget.attackEntityFrom(DamageSource.generic, 10);
        crocodileBite(world, x, z, "hurt_immunity", invulnerableTarget, 7, 0, false, false);
    }

    private EntityPig healthyPig(WorldServer world) {
        EntityPig pig = new EntityPig(world);
        pig.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(100);
        pig.setHealth(100);
        return pig;
    }

    private void bearAttack(WorldServer world, int x, int z, String name, Animation attack, boolean wall) {
        EntityGrizzlyBear bear = new EntityGrizzlyBear(world);
        RattlesnakeQaCommand.freeze(bear);
        bear.setAnimation(attack);
        bear.setLocationAndAngles(x + .5, 181, z - .5, 0, 0);
        bear.onGround = true;
        EntityPig target = healthyPig(world);
        target.setPosition(x + .5, 181, z + 2.5);
        bear.setAttackTarget(target);
        String prefix = "bear_" + name + (wall ? "_wall" : "_clear");
        try {
            // The target is visible during wind-up; the obstruction appears only at contact.
            check(
                prefix + "_windup_visible",
                bear.getEntitySenses()
                    .canSee(target));
            int contactTick = attack == EntityGrizzlyBear.ANIMATION_MAUL ? 5 : 7;
            bear.setAnimationTick(contactTick - 1);
            bear.onLivingUpdate();
            check(prefix + "_no_early_damage", target.getHealth() == 100);
            if (wall) for (int y = 181; y <= 185; y++) world.setBlock(x, y, z + 1, Blocks.stone, 0, 2);
            check(prefix + "_contact_visibility", bear.canEntityBeSeen(target) != wall);
            bear.setAnimationTick(contactTick);
            bear.onLivingUpdate();
            check(prefix + "_contact_damage", target.getHealth() == (wall ? 100 : 92));
            if (wall)
                check(prefix + "_no_knockback", target.motionX == 0 && target.motionY == 0 && target.motionZ == 0);
        } finally {
            bear.setDead();
            target.setDead();
            if (wall) for (int y = 181; y <= 185; y++) world.setBlockToAir(x, y, z + 1);
        }
    }

    private void crocodileBite(WorldServer world, int x, int z, String name, EntityLivingBase target, int tick,
        float damage, boolean captured, boolean cancel) {
        EntityCrocodile crocodile = new EntityCrocodile(world);
        RattlesnakeQaCommand.freeze(crocodile);
        crocodile.setLocationAndAngles(x + .5, 181, z + .5, 0, 0);
        crocodile.onGround = true;
        target.setPosition(x + .5, 181, z + 1.8);
        crocodile.setAttackTarget(target);
        crocodile.setAnimation(EntityCrocodile.ANIMATION_LUNGE);
        crocodile.setAnimationTick(tick);
        AttackCanceller canceller = new AttackCanceller(target);
        float health = target.getHealth();
        if (cancel) MinecraftForge.EVENT_BUS.register(canceller);
        try {
            crocodile.onLivingUpdate();
            MobRewind.LOG.info(
                "[PreviousQA] BITE {} frame={} damage={} expected={} captured={} expectedCapture={}",
                name,
                tick,
                health - target.getHealth(),
                damage,
                target.ridingEntity == crocodile,
                captured);
            check("crocodile_" + name + "_damage", Math.abs(target.getHealth() - (health - damage)) < .001);
            check(
                "crocodile_" + name + "_capture",
                (target.ridingEntity == crocodile) == captured && (crocodile.riddenByEntity == target) == captured);
            if (cancel) check("crocodile_forge_cancellation_observed", canceller.cancelled);
        } finally {
            if (cancel) MinecraftForge.EVENT_BUS.unregister(canceller);
            target.mountEntity(null);
            target.setDead();
            crocodile.setDead();
        }
    }

    /** Scoped to one probe and unregistered in finally; never intercepts ordinary world combat. */
    public static final class AttackCanceller {

        private final EntityLivingBase target;
        private boolean cancelled;

        private AttackCanceller(EntityLivingBase target) {
            this.target = target;
        }

        @SubscribeEvent
        public void onAttack(LivingAttackEvent event) {
            if (event.entityLiving == target) {
                event.setCanceled(true);
                cancelled = true;
            }
        }
    }

    private void check(String name, boolean result) {
        if (result) passed++;
        else failed++;
        MobRewind.LOG.info("[PreviousQA] {} {}", result ? "PASS" : "FAIL", name);
    }
}

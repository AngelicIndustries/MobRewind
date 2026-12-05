package industries.angelic.mobrewind.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;

/** Every Mob Rewind mob's own saved state comes back as it was saved. */
public final class MobRewindReloadGameTests {

    private MobRewindReloadGameTests() {}

    /** What vanilla and Forge save for any living entity; each mob's own keys are the rest. */
    private static final Set<String> BASE = new HashSet<>(
        Arrays.asList(
            "Pos",
            "Motion",
            "Rotation",
            "FallDistance",
            "Fire",
            "Air",
            "OnGround",
            "Dimension",
            "Invulnerable",
            "PortalCooldown",
            "UUIDMost",
            "UUIDLeast",
            "HealF",
            "Health",
            "AbsorptionAmount",
            "HurtTime",
            "DeathTime",
            "AttackTime",
            "Attributes",
            "ActiveEffects",
            "CanPickUpLoot",
            "PersistenceRequired",
            "Equipment",
            "DropChances",
            "Leashed",
            "Leash",
            "CustomName",
            "CustomNameVisible",
            "Age",
            "InLove",
            "OwnerUUID",
            "Owner",
            "Sitting",
            "ForgeData",
            "id",
            "BehavioralMemory"));

    /** Keys each mob deliberately doesn't load as saved, and why. */
    private static final Set<String> DERIVED = new HashSet<>(
        Arrays.asList(
            // Counted only with a mushroom block to grow.
            "mobrewind.mungus.MushroomCount",
            // Panic is short-lived: a loaded gazelle walks.
            "mobrewind.gazelle.GazelleRunning",
            // A wandering trader's despawn delay is capped below 48000.
            "mobrewind.elephant.DespawnDelay",
            // Dragging and digging need a captured spider and a stage, which a bare save lacks.
            "mobrewind.tarantula_hawk.Dragging",
            "mobrewind.tarantula_hawk.Digging",
            // Shooting follows from its shooting ticks, which are loaded.
            "mobrewind.crimson_mosquito.Shooting",
            // Echoes from before the load are dropped by moving the epoch on.
            "mobrewind.cachalot_whale.EchoEpoch",
            // The segment count is rebuilt from the body.
            "mobrewind.bone_serpent.MobRewindSegments",
            // A rest is clamped to its maximum, which a bare save has at zero.
            "mobrewind.tasmanian_devil.RestTime",
            "mobrewind.tiger.RestTime",
            // Dancing follows a jukebox it hears.
            "mobrewind.cockroach.Dancing",
            // Only a worm that is dead keeps dying.
            "mobrewind.void_worm.WormDeathStarted",
            // Moisture is capped at 60000.
            "mobrewind.mantis_shrimp.Moisture"));

    @SuppressWarnings("unchecked")
    @GameTest(timeout = 40, description = "every Mob Rewind mob loads back each flag and count of its own it saved")
    public static void ownStateSurvivesAReload(TestContext t) {
        t.sequence()
            .then(() -> {
                List<String> lost = new ArrayList<>();
                int mobs = 0;
                for (Map.Entry<String, Class<? extends Entity>> entry : ((Map<String, Class<? extends Entity>>) (Map<?, ?>) EntityList.stringToClassMapping)
                    .entrySet()) {
                    if (!entry.getKey()
                        .startsWith("mobrewind.") || !EntityLiving.class.isAssignableFrom(entry.getValue())) continue;
                    Entity mob = EntityList.createEntityByName(entry.getKey(), t.world());
                    if (mob == null) continue;
                    mob.setLocationAndAngles(t.x(0), t.y(0), t.z(0), 0, 0);
                    NBTTagCompound saved = new NBTTagCompound();
                    if (!mob.writeToNBTOptional(saved)) continue;
                    mobs++;
                    // One key at a time, so no flag is refused for clashing with another flipped with it.
                    for (Object o : saved.func_150296_c()) {
                        String key = (String) o;
                        if (BASE.contains(key)) continue;
                        NBTBase value = saved.getTag(key);
                        List<NBTBase> changes = new ArrayList<>();
                        if (value instanceof NBTTagByte)
                            changes.add(new NBTTagByte((byte) (((NBTTagByte) value).func_150290_f() == 0 ? 1 : 0)));
                        else if (value instanceof NBTTagInt) {
                            // Up and down, so a time or count saved at either end of its range still has a valid
                            // neighbour to load back.
                            int number = ((NBTTagInt) value).func_150287_d();
                            changes.add(new NBTTagInt(number + 1));
                            changes.add(new NBTTagInt(number - 1));
                        } else continue;
                        String failure = null;
                        for (NBTBase changed : changes) {
                            NBTTagCompound tag = (NBTTagCompound) saved.copy();
                            tag.setTag(key, changed);
                            Entity loaded = EntityList.createEntityFromNBT(tag, t.world());
                            if (loaded == null) {
                                failure = entry.getKey() + " didn't load with " + key + " " + changed;
                                continue;
                            }
                            NBTTagCompound again = new NBTTagCompound();
                            loaded.writeToNBTOptional(again);
                            if (changed.equals(again.getTag(key)) || DERIVED.contains(entry.getKey() + "." + key)) {
                                failure = null;
                                break;
                            }
                            failure = entry.getKey() + "." + key + " " + changed + " -> " + again.getTag(key);
                        }
                        if (failure != null) lost.add(failure);
                    }
                }
                t.check(mobs > 80, "only " + mobs + " mobs saved");
                t.check(lost.isEmpty(), lost.size() + " lost: " + String.join(", ", lost));
            })
            .succeed();
    }
}

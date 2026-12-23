package industries.angelic.mobrewind.mixins.early.minecraft;

import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface AccessorEntity {

    @Accessor("rand")
    java.util.Random mobrewind$getRandom();

    @Invoker("setSize")
    void mobrewind$setSize(float width, float height);

    /** Forge's, null until something asks for {@code getEntityData}. */
    @Accessor(value = "customEntityData", remap = false)
    net.minecraft.nbt.NBTTagCompound mobrewind$getCustomData();

    @Accessor("isImmuneToFire")
    void mobrewind$setImmuneToFire(boolean immuneToFire);
}

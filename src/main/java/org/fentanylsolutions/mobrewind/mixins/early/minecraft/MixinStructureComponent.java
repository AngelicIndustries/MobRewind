package org.fentanylsolutions.mobrewind.mixins.early.minecraft;

import java.util.Random;

import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.gen.structure.ComponentScatteredFeaturePieces;
import net.minecraft.world.gen.structure.StructureComponent;

import org.fentanylsolutions.mobrewind.common.item.AncientDartLoot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(StructureComponent.class)
public abstract class MixinStructureComponent {

    @Redirect(
        method = "generateStructureChestContents",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/WeightedRandomChestContent;generateChestContents(Ljava/util/Random;[Lnet/minecraft/util/WeightedRandomChestContent;Lnet/minecraft/inventory/IInventory;I)V"),
        require = 1)
    private void mobrewind$templeChestDart(Random random, WeightedRandomChestContent[] entries, IInventory inventory,
        int count) {
        WeightedRandomChestContent.generateChestContents(random, entries, inventory, count);
        if ((Object) this instanceof ComponentScatteredFeaturePieces.JunglePyramid) AncientDartLoot.add(inventory);
    }

    @Redirect(
        method = "generateStructureDispenserContents",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/WeightedRandomChestContent;generateDispenserContents(Ljava/util/Random;[Lnet/minecraft/util/WeightedRandomChestContent;Lnet/minecraft/tileentity/TileEntityDispenser;I)V"),
        require = 1)
    private void mobrewind$templeDispenserDart(Random random, WeightedRandomChestContent[] entries,
        TileEntityDispenser inventory, int count) {
        WeightedRandomChestContent.generateDispenserContents(random, entries, inventory, count);
        if ((Object) this instanceof ComponentScatteredFeaturePieces.JunglePyramid) AncientDartLoot.add(inventory);
    }
}

package com.techmonkey.tablekeeper.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;

@Mixin(TransientCraftingContainer.class)
public interface TransientCraftingContainerAccessor {
    @Mutable
    @Accessor("items")
    void tablekeeper$setItems(NonNullList<ItemStack> items);
}

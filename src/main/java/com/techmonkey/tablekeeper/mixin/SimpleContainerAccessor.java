package com.techmonkey.tablekeeper.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

@Mixin(SimpleContainer.class)
public interface SimpleContainerAccessor {
    @Mutable
    @Accessor("items")
    void tablekeeper$setItems(NonNullList<ItemStack> items);
}

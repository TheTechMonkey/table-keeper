package com.techmonkey.tablekeeper.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;

/** Matches the server: no "Too Expensive!" label, except for a whole stack in the first slot. */
@Mixin(AnvilScreen.class)
public abstract class AnvilScreenMixin {
    @ModifyConstant(method = "extractLabels", constant = @Constant(intValue = 40))
    private int tablekeeper$noTooExpensive(int limit) {
        return ((AbstractContainerScreen<?>) (Object) this).getMenu().getSlot(0).getItem().getCount() > 1 ? limit : Integer.MAX_VALUE;
    }
}

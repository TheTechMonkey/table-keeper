package com.techmonkey.tablekeeper.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.item.ItemStack;

import com.techmonkey.tablekeeper.KeptCombiner;
import com.techmonkey.tablekeeper.KeptItems;
import com.techmonkey.tablekeeper.KeptItemsBlockEntity;
import com.techmonkey.tablekeeper.KeptMenu;

/**
 * Anvil and smithing screens: the input slots are the block's kept items. Linking happens at the end
 * of the anvil and smithing menu constructors (see those mixins), once their own fields exist.
 */
@Mixin(ItemCombinerMenu.class)
public abstract class ItemCombinerMenuMixin implements KeptMenu, KeptCombiner {
    @Shadow
    @Final
    protected ContainerLevelAccess access;

    @Shadow
    @Final
    protected Container inputSlots;

    @Unique
    private @Nullable KeptItemsBlockEntity tablekeeper$table;

    @Shadow
    public abstract void slotsChanged(Container container);

    @Override
    public void tablekeeper$attachToTable() {
        if (!(inputSlots instanceof SimpleContainer)) {
            return;
        }
        KeptItemsBlockEntity table = KeptItems.find(access, inputSlots.getContainerSize());
        if (table == null) {
            return;
        }
        ((SimpleContainerAccessor) inputSlots).tablekeeper$setItems(table.items());
        table.attach(this);
        tablekeeper$table = table;
        slotsChanged(inputSlots);
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void tablekeeper$detach(Player player, CallbackInfo ci) {
        KeptItemsBlockEntity table = tablekeeper$table;
        if (table == null) {
            return;
        }
        tablekeeper$table = null;
        table.detach(this);
        ((SimpleContainerAccessor) inputSlots).tablekeeper$setItems(NonNullList.withSize(inputSlots.getContainerSize(), ItemStack.EMPTY));
    }

    @Inject(method = "slotsChanged", at = @At("TAIL"))
    private void tablekeeper$changed(Container container, CallbackInfo ci) {
        if (tablekeeper$table != null && container == inputSlots) {
            tablekeeper$table.contentsChanged(this);
        }
    }

    @Override
    public void tablekeeper$refreshResult() {
        slotsChanged(inputSlots);
    }
}

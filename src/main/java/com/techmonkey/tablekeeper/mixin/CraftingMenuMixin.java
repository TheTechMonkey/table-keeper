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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;

import com.techmonkey.tablekeeper.KeptItems;
import com.techmonkey.tablekeeper.KeptItemsBlockEntity;
import com.techmonkey.tablekeeper.KeptMenu;

/** The crafting grid of a crafting table is the table's kept items, so closing the screen leaves them there. */
@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin extends AbstractCraftingMenu implements KeptMenu {
    @Unique
    private @Nullable KeptItemsBlockEntity tablekeeper$table;

    private CraftingMenuMixin(MenuType<?> menuType, int containerId, int width, int height) {
        super(menuType, containerId, width, height);
    }

    @Shadow
    public abstract void slotsChanged(Container container);

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
    private void tablekeeper$attach(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        if (!(craftSlots instanceof TransientCraftingContainer)) {
            return;
        }
        KeptItemsBlockEntity table = KeptItems.find(access, craftSlots.getContainerSize());
        if (table == null) {
            return;
        }
        ((TransientCraftingContainerAccessor) craftSlots).tablekeeper$setItems(table.items());
        table.attach(this);
        tablekeeper$table = table;
        slotsChanged(craftSlots);
    }

    /** Unlink before vanilla hands the grid back to the player, so the grid stays in the table. */
    @Inject(method = "removed", at = @At("HEAD"))
    private void tablekeeper$detach(Player player, CallbackInfo ci) {
        KeptItemsBlockEntity table = tablekeeper$table;
        if (table == null) {
            return;
        }
        tablekeeper$table = null;
        table.detach(this);
        ((TransientCraftingContainerAccessor) craftSlots).tablekeeper$setItems(NonNullList.withSize(craftSlots.getContainerSize(), ItemStack.EMPTY));
    }

    @Inject(method = "slotsChanged", at = @At("TAIL"))
    private void tablekeeper$changed(Container container, CallbackInfo ci) {
        if (tablekeeper$table != null && container == craftSlots) {
            tablekeeper$table.contentsChanged(this);
        }
    }

    @Override
    public void tablekeeper$refreshResult() {
        slotsChanged(craftSlots);
    }
}

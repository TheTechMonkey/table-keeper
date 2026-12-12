package com.techmonkey.tablekeeper.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import com.techmonkey.tablekeeper.KeptCombiner;

/**
 * Fairer anvil:
 * <ul>
 * <li>No work penalty. Vanilla makes every job on an item cost more than the last; here only what
 * you add counts, and results carry no penalty forward.</li>
 * <li>No "Too Expensive!" limit, except vanilla's guard against enchanting a whole stack at once.</li>
 * <li>Renaming on its own is free.</li>
 * </ul>
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {
    @Shadow
    @Final
    private DataSlot cost;

    private AnvilMenuMixin(MenuType<?> menuType, int containerId, Inventory inventory, ContainerLevelAccess access, ItemCombinerMenuSlotDefinition definition) {
        super(menuType, containerId, inventory, access, definition);
    }

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
    private void tablekeeper$attach(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        ((KeptCombiner) this).tablekeeper$attachToTable();
    }

    /** Every earlier job on either item counts as zero. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object tablekeeper$ignoreWorkPenalty(ItemStack stack, DataComponentType type, Object fallback) {
        if (type == DataComponents.REPAIR_COST) {
            return 0;
        }
        return stack.getOrDefault(type, fallback);
    }

    /** The result gets no penalty for the next job either. */
    @Redirect(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AnvilMenu;calculateIncreasedRepairCost(I)I"))
    private int tablekeeper$noNewWorkPenalty(int previousPenalty) {
        return 0;
    }

    /**
     * The third 40 in createResult is the "Too Expensive!" check. The first is vanilla pricing a
     * whole stack of items at 40 so it can't be enchanted at once; keep the limit for stacks.
     */
    @ModifyConstant(method = "createResult", constant = @Constant(intValue = 40, ordinal = 2))
    private int tablekeeper$noTooExpensive(int limit) {
        return inputSlots.getItem(0).getCount() > 1 ? limit : Integer.MAX_VALUE;
    }

    /** With nothing in the second slot the only job is renaming: make it free. */
    @Inject(method = "createResult", at = @At("RETURN"))
    private void tablekeeper$freeRename(CallbackInfo ci) {
        if (cost.get() > 0 && inputSlots.getItem(1).isEmpty() && !resultSlots.getItem(0).isEmpty()) {
            cost.set(0);
            broadcastChanges();
        }
    }

    /** Vanilla refuses any result that costs 0 levels. */
    @Inject(method = "mayPickup", at = @At("RETURN"), cancellable = true)
    private void tablekeeper$allowFree(Player player, boolean hasStack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && hasStack && cost.get() == 0) {
            cir.setReturnValue(true);
        }
    }
}

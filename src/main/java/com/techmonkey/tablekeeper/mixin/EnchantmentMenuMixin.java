package com.techmonkey.tablekeeper.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;

import com.techmonkey.tablekeeper.KeptLapis;

/**
 * Lapis left in an enchanting table stays in the table. Opening the screen takes it out of the table
 * into the lapis slot; closing puts it back. A second player opening the same table meanwhile finds
 * the slot empty, so lapis can never be in two screens at once.
 */
@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {
    private static final int LAPIS_SLOT = 1;

    @Shadow
    @Final
    private Container enchantSlots;

    @Shadow
    @Final
    private ContainerLevelAccess access;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
    private void tablekeeper$loadLapis(int containerId, Inventory inventory, ContainerLevelAccess levelAccess, CallbackInfo ci) {
        access.execute((level, pos) -> {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof KeptLapis table) {
                ItemStack lapis = table.tablekeeper$takeLapis();
                if (!lapis.isEmpty()) {
                    enchantSlots.setItem(LAPIS_SLOT, lapis);
                }
            }
        });
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void tablekeeper$storeLapis(Player player, CallbackInfo ci) {
        access.execute((level, pos) -> {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof KeptLapis table) {
                ItemStack lapis = enchantSlots.getItem(LAPIS_SLOT);
                if (!lapis.isEmpty()) {
                    // Whatever doesn't fit stays in the slot and goes back to the player as usual.
                    enchantSlots.setItem(LAPIS_SLOT, table.tablekeeper$storeLapis(lapis));
                }
            }
        });
    }
}

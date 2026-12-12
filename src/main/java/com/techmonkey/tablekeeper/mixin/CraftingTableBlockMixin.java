package com.techmonkey.tablekeeper.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.techmonkey.tablekeeper.KeptItemsBlockEntity;

/**
 * Gives the crafting table and smithing table (which extends it) somewhere to keep items. Other
 * tables built on this class (fletching, cartography, modded ones) get no block entity.
 */
@Mixin(CraftingTableBlock.class)
public abstract class CraftingTableBlockMixin implements EntityBlock {
    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return KeptItemsBlockEntity.supports(state) ? new KeptItemsBlockEntity(pos, state) : null;
    }
}

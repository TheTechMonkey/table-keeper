package com.techmonkey.tablekeeper.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.techmonkey.tablekeeper.KeptItemsBlockEntity;

/** Anvils keep their two input items, also when they wear down from anvil to chipped to damaged. */
@Mixin(AnvilBlock.class)
public abstract class AnvilBlockMixin extends FallingBlock implements EntityBlock {
    private AnvilBlockMixin(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return KeptItemsBlockEntity.supports(state) ? new KeptItemsBlockEntity(pos, state) : null;
    }

    /** Wearing down swaps the block, which would normally throw away the block entity and drop its items. */
    @Override
    protected boolean shouldChangedStateKeepBlockEntity(BlockState oldState) {
        return KeptItemsBlockEntity.isAnvil(oldState) || super.shouldChangedStateKeepBlockEntity(oldState);
    }
}

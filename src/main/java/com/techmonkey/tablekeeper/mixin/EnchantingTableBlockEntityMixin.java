package com.techmonkey.tablekeeper.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import com.techmonkey.tablekeeper.KeptLapis;

/** Stores the enchanting table's lapis: saved with the world, sent to players for drawing, dropped when broken. */
@Mixin(EnchantingTableBlockEntity.class)
public abstract class EnchantingTableBlockEntityMixin extends BlockEntity implements KeptLapis {
    @Unique
    private static final String TAG_LAPIS = "tablekeeper_lapis";

    @Unique
    private ItemStack tablekeeper$lapis = ItemStack.EMPTY;

    private EnchantingTableBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void tablekeeper$save(ValueOutput output, CallbackInfo ci) {
        if (!tablekeeper$lapis.isEmpty()) {
            output.store(TAG_LAPIS, ItemStack.CODEC, tablekeeper$lapis);
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void tablekeeper$load(ValueInput input, CallbackInfo ci) {
        tablekeeper$lapis = input.read(TAG_LAPIS, ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide() && !tablekeeper$lapis.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), tablekeeper$lapis);
            tablekeeper$lapis = ItemStack.EMPTY;
        }
    }

    @Override
    public ItemStack tablekeeper$getLapis() {
        return tablekeeper$lapis;
    }

    @Override
    public ItemStack tablekeeper$takeLapis() {
        ItemStack taken = tablekeeper$lapis;
        tablekeeper$lapis = ItemStack.EMPTY;
        if (!taken.isEmpty()) {
            tablekeeper$changed();
        }
        return taken;
    }

    @Override
    public ItemStack tablekeeper$storeLapis(ItemStack lapis) {
        if (tablekeeper$lapis.isEmpty()) {
            tablekeeper$lapis = lapis.copy();
            tablekeeper$changed();
            return ItemStack.EMPTY;
        }
        if (!ItemStack.isSameItemSameComponents(tablekeeper$lapis, lapis)) {
            return lapis;
        }
        int room = tablekeeper$lapis.getMaxStackSize() - tablekeeper$lapis.getCount();
        int moved = Math.min(room, lapis.getCount());
        if (moved <= 0) {
            return lapis;
        }
        tablekeeper$lapis.grow(moved);
        tablekeeper$changed();
        ItemStack rest = lapis.copy();
        rest.shrink(moved);
        return rest;
    }

    @Unique
    private void tablekeeper$changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}

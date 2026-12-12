package com.techmonkey.tablekeeper;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The items left in a crafting table (9), smithing table (3) or anvil (2). While a screen is open,
 * the screen's input slots use this list directly, so two players see the same grid and nothing is
 * copied. The items are saved with the world, sent to players for drawing, and drop when the block
 * is broken.
 */
public class KeptItemsBlockEntity extends BlockEntity {
    public enum Kind { CRAFTING, SMITHING, ANVIL }

    private final NonNullList<ItemStack> items;
    /** Screens open on this block right now (server only). */
    private final Set<KeptMenu> openMenus = Collections.newSetFromMap(new WeakHashMap<>());
    private boolean notifying;

    public KeptItemsBlockEntity(BlockPos pos, BlockState state) {
        super(TableKeeper.KEPT_ITEMS, pos, state);
        this.items = NonNullList.withSize(slotCount(state), ItemStack.EMPTY);
    }

    /** Whether this block gets kept items: only the vanilla blocks, never modded look-alikes. */
    public static boolean supports(BlockState state) {
        return state.is(Blocks.CRAFTING_TABLE) || state.is(Blocks.SMITHING_TABLE) || isAnvil(state);
    }

    public static boolean isAnvil(BlockState state) {
        return state.is(Blocks.ANVIL) || state.is(Blocks.CHIPPED_ANVIL) || state.is(Blocks.DAMAGED_ANVIL);
    }

    public static Kind kindOf(BlockState state) {
        if (state.is(Blocks.CRAFTING_TABLE)) {
            return Kind.CRAFTING;
        }
        return state.is(Blocks.SMITHING_TABLE) ? Kind.SMITHING : Kind.ANVIL;
    }

    private static int slotCount(BlockState state) {
        return switch (kindOf(state)) {
            case CRAFTING -> 9;
            case SMITHING -> 3;
            case ANVIL -> 2;
        };
    }

    /** The live list. Screens share it while open; never replace it. */
    public NonNullList<ItemStack> items() {
        return items;
    }

    public void attach(KeptMenu menu) {
        openMenus.add(menu);
    }

    public void detach(KeptMenu menu) {
        openMenus.remove(menu);
    }

    /** Called after a screen changed the items: save, redraw for players, and update the other open screens. */
    public void contentsChanged(KeptMenu source) {
        if (notifying) {
            return;
        }
        notifying = true;
        try {
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                for (KeptMenu menu : List.copyOf(openMenus)) {
                    if (menu != source) {
                        menu.tablekeeper$refreshResult();
                    }
                }
            }
        } finally {
            notifying = false;
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        // Clear in place: open screens hold this exact list.
        for (int slot = 0; slot < items.size(); slot++) {
            items.set(slot, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(input, items);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items, true);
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
        if (level != null && !level.isClientSide()) {
            // Dropping empties each stack, so a screen still open on this block holds nothing after.
            Containers.dropContents(level, pos, items);
        }
    }
}

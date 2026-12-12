package com.techmonkey.tablekeeper.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

import com.techmonkey.tablekeeper.KeptItemsBlockEntity;

public class KeptItemsRenderState extends BlockEntityRenderState {
    public final List<ItemStackRenderState> items = new ArrayList<>();
    public KeptItemsBlockEntity.Kind kind = KeptItemsBlockEntity.Kind.CRAFTING;
    /** Turn around the vertical axis, in degrees, so the layout faces the viewer (or runs along the anvil). */
    public float yaw;
    public boolean anyItems;

    void ensureSlots(int count) {
        while (items.size() < count) {
            items.add(new ItemStackRenderState());
        }
    }
}

package com.techmonkey.tablekeeper.client;

import net.minecraft.client.renderer.item.ItemStackRenderState;

/** Added to the enchanting table's render state: the stored lapis to draw on the table. */
public interface KeptLapisRenderState {
    ItemStackRenderState tablekeeper$lapis();
}

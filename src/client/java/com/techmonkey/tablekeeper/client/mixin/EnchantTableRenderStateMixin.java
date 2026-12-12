package com.techmonkey.tablekeeper.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.client.renderer.blockentity.state.EnchantTableRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

import com.techmonkey.tablekeeper.client.KeptLapisRenderState;

@Mixin(EnchantTableRenderState.class)
public abstract class EnchantTableRenderStateMixin implements KeptLapisRenderState {
    @Unique
    private final ItemStackRenderState tablekeeper$lapis = new ItemStackRenderState();

    @Override
    public ItemStackRenderState tablekeeper$lapis() {
        return tablekeeper$lapis;
    }
}

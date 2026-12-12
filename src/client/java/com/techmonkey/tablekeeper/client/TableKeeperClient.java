package com.techmonkey.tablekeeper.client;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.WritableRegistry;

import net.fabricmc.api.ClientModInitializer;

import com.techmonkey.tablekeeper.TableKeeper;

public class TableKeeperClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register((WritableRegistry<BlockEntityRendererProvider<?, ?>>) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                TableKeeper.KEPT_ITEMS, KeptItemsRenderer::new);
    }
}

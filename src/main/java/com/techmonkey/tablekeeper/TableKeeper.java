package com.techmonkey.tablekeeper;

import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;

import net.fabricmc.api.ModInitializer;

/**
 * Table Keeper: crafting tables, smithing tables and anvils keep whatever you leave in them when you
 * close the screen, enchanting tables keep their lapis, and the anvil loses its work penalty, its
 * "Too Expensive!" limit and its renaming cost.
 */
public class TableKeeper implements ModInitializer {
    public static final String MOD_ID = "tablekeeper";
    public static final Logger LOGGER = LoggerFactory.getLogger("Table Keeper");

    /** The one block entity type shared by crafting tables, smithing tables and the three anvils. */
    public static final BlockEntityType<KeptItemsBlockEntity> KEPT_ITEMS = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, id("kept_items"),
            new BlockEntityType<>(KeptItemsBlockEntity::new, Set.of(
                    Blocks.CRAFTING_TABLE, Blocks.SMITHING_TABLE, Blocks.ANVIL, Blocks.CHIPPED_ANVIL, Blocks.DAMAGED_ANVIL)));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        LOGGER.info("Table Keeper ready: {} keeps items", BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(KEPT_ITEMS));
    }
}

package com.techmonkey.tablekeeper;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.inventory.ContainerLevelAccess;

/** Finds the kept-items block entity behind a menu, on the server only. */
public final class KeptItems {
    private KeptItems() {
    }

    /**
     * The table at the menu's position, if it is one of ours and holds exactly {@code slotCount} items.
     * Menus opened without a block (or on the client) get null and work like vanilla.
     */
    public static @Nullable KeptItemsBlockEntity find(ContainerLevelAccess access, int slotCount) {
        return access.evaluate((level, pos) -> {
            if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof KeptItemsBlockEntity table)) {
                return Optional.<KeptItemsBlockEntity>empty();
            }
            return table.items().size() == slotCount ? Optional.of(table) : Optional.<KeptItemsBlockEntity>empty();
        }).flatMap(found -> found).orElse(null);
    }
}

package com.techmonkey.tablekeeper;

import net.minecraft.world.item.ItemStack;

/** Added to the enchanting table's block entity: the lapis left in the table between uses. */
public interface KeptLapis {
    /** The stored lapis, for drawing. Do not change it. */
    ItemStack tablekeeper$getLapis();

    /** Takes all the stored lapis out, leaving the table empty. */
    ItemStack tablekeeper$takeLapis();

    /** Puts lapis into the table. Returns whatever did not fit. */
    ItemStack tablekeeper$storeLapis(ItemStack lapis);
}

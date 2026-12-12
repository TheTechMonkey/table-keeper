package com.techmonkey.tablekeeper;

/** Added to the crafting, anvil and smithing menus so a table can tell its other open screens to update. */
public interface KeptMenu {
    /** Works out the result slot again after another player changed the shared grid. */
    void tablekeeper$refreshResult();
}

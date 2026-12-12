# Table Keeper

A Fabric mod for Minecraft 26.4 that makes crafting stations remember what you leave in them, and makes the anvil fair.

## Tables keep their items

Close the screen and the items stay where you put them:

- **Crafting table:** the 3x3 grid. Open it again and the result is already there.
- **Smithing table:** the template, the item and the material.
- **Anvil:** both input slots. They stay when the anvil wears down to chipped or damaged.
- **Enchanting table:** the lapis. Anything you're enchanting still comes back to you.

The kept items show on top of the block. Crafting and smithing tables turn the layout toward you, so a recipe reads the same way it does in the screen. The lapis lies in a corner of the enchanting table.

Breaking the block drops everything in it, like a chest. Two players at the same crafting table, smithing table or anvil share the same slots, also like a chest.

## Fairer anvil

- **No work penalty.** Vanilla charges more every time an item goes through the anvil, until it hits "Too Expensive!". Here a job only costs what you're adding now, and items with an old penalty are treated as if they had none.
- **No "Too Expensive!" limit.** Big jobs just cost what they cost. The one exception is vanilla's own guard against enchanting a whole stack of items at once.
- **Free renaming.** Renaming on its own costs no levels.

## Good to know

- Install on the server and on every player's game.
- Crafting tables, smithing tables and anvils now have block entities, so pistons can't push them. The same goes for fletching and cartography tables, which are built on the crafting table.
- Hoppers can't reach the kept items.
- Replaces Easy Anvils and Visual Workbench, and won't load next to them.

## License

MIT

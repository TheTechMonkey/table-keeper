package com.techmonkey.tablekeeper.selftest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import com.techmonkey.tablekeeper.KeptItemsBlockEntity;
import com.techmonkey.tablekeeper.KeptLapis;
import com.techmonkey.tablekeeper.TableKeeper;

/**
 * Dev-only checks, not part of the released mod. With -Dtablekeeper.selftest=server the dev server
 * runs the checks and stops. With =client the checks run in the singleplayer world, then a showcase
 * is built where the client self-test takes its screenshots.
 */
public final class TableKeeperSelfTest implements ModInitializer {
    public static final String MODE = System.getProperty("tablekeeper.selftest", "");
    private static final BlockPos BASE = new BlockPos(0, 200, 0);
    public static final BlockPos SHOWCASE = new BlockPos(0, 210, 16);

    private final List<String> failures = new ArrayList<>();
    private int serverTicks;
    private SmithingMenu openOnBrokenTable;

    @Override
    public void onInitialize() {
        if (MODE.isEmpty()) {
            return;
        }
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            try {
                runChecks(server);
            } catch (Throwable unexpected) {
                failures.add("unexpected exception: " + unexpected);
                TableKeeper.LOGGER.error("SELFTEST exception", unexpected);
            }
        });
        // Drops need an entity-ticking chunk, so break things a few seconds in.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++serverTicks != 80) {
                return;
            }
            try {
                runBreakChecks(server);
            } catch (Throwable unexpected) {
                failures.add("unexpected exception: " + unexpected);
                TableKeeper.LOGGER.error("SELFTEST exception", unexpected);
            }
            TableKeeper.LOGGER.info(failures.isEmpty() ? "SELFTEST PASS" : "SELFTEST FAIL " + failures);
            if (MODE.equals("client")) {
                buildShowcase(server.overworld());
            } else {
                server.halt(false);
            }
        });
    }

    private void check(String name, BooleanSupplier condition) {
        boolean passed;
        try {
            passed = condition.getAsBoolean();
        } catch (RuntimeException e) {
            TableKeeper.LOGGER.error("SELFTEST check threw: {}", name, e);
            passed = false;
        }
        TableKeeper.LOGGER.info("SELFTEST {} {}", passed ? "ok  " : "FAIL", name);
        if (!passed) {
            failures.add(name);
        }
    }

    private static BlockPos craftPos() { return BASE; }
    private static BlockPos smithPos() { return BASE.east(4); }
    private static BlockPos anvilPos() { return BASE.east(8); }
    private static BlockPos enchantPos() { return BASE.east(12); }

    private static int count(Inventory inventory, Item item) {
        int total = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(item)) {
                total += inventory.getItem(slot).getCount();
            }
        }
        return total;
    }

    private static KeptItemsBlockEntity kept(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof KeptItemsBlockEntity table ? table : null;
    }

    private static Holder<Enchantment> enchantment(ServerLevel level, ResourceKey<Enchantment> key) {
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private void runChecks(MinecraftServer server) {
        ServerLevel level = server.overworld();
        level.setChunkForced(BASE.getX() >> 4, BASE.getZ() >> 4, true);
        level.getChunk(BASE);
        FakePlayer player = FakePlayer.get(level);
        Inventory inventory = player.getInventory();

        // Crafting table.
        level.setBlockAndUpdate(craftPos(), Blocks.CRAFTING_TABLE.defaultBlockState());
        check("crafting table has kept items", () -> kept(level, craftPos()) != null && kept(level, craftPos()).items().size() == 9);
        check("fletching table has no block entity", () -> {
            level.setBlockAndUpdate(BASE.below(2), Blocks.FLETCHING_TABLE.defaultBlockState());
            return level.getBlockEntity(BASE.below(2)) == null;
        });
        inventory.clearContent();
        ContainerLevelAccess craftAccess = ContainerLevelAccess.create(level, craftPos());
        CraftingMenu first = new CraftingMenu(1, inventory, craftAccess);
        first.getSlot(1).set(new ItemStack(Items.OAK_LOG));
        check("grid shows the recipe result", () -> first.getSlot(0).getItem().is(Items.OAK_PLANKS));
        check("grid is the table's items", () -> kept(level, craftPos()).items().get(0).is(Items.OAK_LOG));
        CraftingMenu second = new CraftingMenu(2, inventory, craftAccess);
        check("second player sees the grid and result", () -> second.getSlot(1).getItem().is(Items.OAK_LOG) && second.getSlot(0).getItem().is(Items.OAK_PLANKS));
        first.getSlot(1).set(ItemStack.EMPTY);
        check("second player's result updates", () -> second.getSlot(0).getItem().isEmpty());
        first.getSlot(1).set(new ItemStack(Items.OAK_LOG));
        check("second player's result comes back", () -> second.getSlot(0).getItem().is(Items.OAK_PLANKS));
        first.removed(player);
        second.removed(player);
        check("closing leaves the log in the table", () -> kept(level, craftPos()).items().get(0).is(Items.OAK_LOG) && count(inventory, Items.OAK_LOG) == 0);
        CraftingMenu third = new CraftingMenu(3, inventory, craftAccess);
        check("reopening shows the grid and result", () -> third.getSlot(1).getItem().is(Items.OAK_LOG) && third.getSlot(0).getItem().is(Items.OAK_PLANKS));
        third.removed(player);
        check("crafting without a table doesn't touch any table", () -> {
            CraftingMenu portable = new CraftingMenu(4, inventory, ContainerLevelAccess.NULL);
            portable.getSlot(1).set(new ItemStack(Items.BIRCH_LOG));
            boolean untouched = kept(level, craftPos()).items().stream().noneMatch(stack -> stack.is(Items.BIRCH_LOG));
            portable.removed(player);
            return untouched;
        });
        check("kept items survive saving", () -> {
            KeptItemsBlockEntity table = kept(level, craftPos());
            CompoundTag saved = table.saveWithFullMetadata(level.registryAccess());
            BlockEntity loaded = BlockEntity.loadStatic(craftPos(), table.getBlockState(), saved, level.registryAccess());
            return loaded instanceof KeptItemsBlockEntity copy && copy.items().get(0).is(Items.OAK_LOG);
        });

        // Smithing table.
        level.setBlockAndUpdate(smithPos(), Blocks.SMITHING_TABLE.defaultBlockState());
        check("smithing table has kept items", () -> kept(level, smithPos()) != null && kept(level, smithPos()).items().size() == 3);
        ContainerLevelAccess smithAccess = ContainerLevelAccess.create(level, smithPos());
        SmithingMenu smithing = new SmithingMenu(5, inventory, smithAccess);
        smithing.getSlot(0).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
        smithing.getSlot(1).set(new ItemStack(Items.DIAMOND_SWORD));
        smithing.getSlot(2).set(new ItemStack(Items.NETHERITE_INGOT));
        check("smithing result", () -> smithing.getSlot(3).getItem().is(Items.NETHERITE_SWORD));
        smithing.removed(player);
        check("closing leaves smithing items in the table", () -> kept(level, smithPos()).items().get(2).is(Items.NETHERITE_INGOT) && count(inventory, Items.NETHERITE_INGOT) == 0);
        SmithingMenu smithingAgain = new SmithingMenu(6, inventory, smithAccess);
        check("reopening smithing shows the result", () -> smithingAgain.getSlot(3).getItem().is(Items.NETHERITE_SWORD));
        // Left open on purpose: the break checks break the table under this screen.
        openOnBrokenTable = smithingAgain;

        // Anvil.
        BlockState anvil = Blocks.ANVIL.defaultBlockState();
        // Something to stand on, or the anvil falls (and spills its items, as it should).
        level.setBlockAndUpdate(anvilPos().below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(anvilPos(), anvil);
        ContainerLevelAccess anvilAccess = ContainerLevelAccess.create(level, anvilPos());
        AnvilMenu worn = new AnvilMenu(7, inventory, anvilAccess);
        ItemStack wornSword = new ItemStack(Items.DIAMOND_SWORD);
        wornSword.set(DataComponents.REPAIR_COST, 39);
        ItemStack sharpnessBook = new ItemStack(Items.ENCHANTED_BOOK);
        sharpnessBook.enchant(enchantment(level, Enchantments.SHARPNESS), 1);
        worn.getSlot(0).set(wornSword);
        worn.getSlot(1).set(sharpnessBook);
        check("work penalty ignored (vanilla: Too Expensive)", () -> !worn.getSlot(2).getItem().isEmpty() && worn.getCost() == 1);
        check("result carries no work penalty", () -> worn.getSlot(2).getItem().getOrDefault(DataComponents.REPAIR_COST, -1) == 0);
        worn.removed(player);
        check("closing leaves anvil items in the anvil", () -> kept(level, anvilPos()).items().get(0).is(Items.DIAMOND_SWORD) && count(inventory, Items.DIAMOND_SWORD) == 0);

        AnvilMenu rename = new AnvilMenu(8, inventory, anvilAccess);
        rename.getSlot(1).set(ItemStack.EMPTY);
        rename.setItemName("Bob");
        check("renaming is free", () -> rename.getSlot(2).getItem().has(DataComponents.CUSTOM_NAME) && rename.getCost() == 0);
        check("free result can be taken at level 0", () -> player.experienceLevel == 0 && rename.getSlot(2).mayPickup(player));

        ItemStack loaded = new ItemStack(Items.DIAMOND_SWORD);
        loaded.enchant(enchantment(level, Enchantments.SHARPNESS), 5);
        loaded.enchant(enchantment(level, Enchantments.LOOTING), 3);
        loaded.enchant(enchantment(level, Enchantments.FIRE_ASPECT), 2);
        loaded.enchant(enchantment(level, Enchantments.KNOCKBACK), 2);
        loaded.enchant(enchantment(level, Enchantments.UNBREAKING), 3);
        loaded.enchant(enchantment(level, Enchantments.SWEEPING_EDGE), 3);
        loaded.enchant(enchantment(level, Enchantments.MENDING), 1);
        rename.setItemName("");
        rename.getSlot(0).set(loaded.copy());
        rename.getSlot(1).set(loaded.copy());
        check("no Too Expensive limit (cost " + rename.getCost() + ")", () -> rename.getCost() >= 40 && !rename.getSlot(2).getItem().isEmpty());
        rename.removed(player);

        level.setBlock(anvilPos(), Blocks.CHIPPED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, anvil.getValue(AnvilBlock.FACING)), 2);
        check("worn-down anvil keeps its items", () -> {
            KeptItemsBlockEntity table = kept(level, anvilPos());
            return table != null && table.items().get(0).is(Items.DIAMOND_SWORD) && table.items().get(1).is(Items.DIAMOND_SWORD);
        });

        // Enchanting table lapis.
        level.setBlockAndUpdate(enchantPos(), Blocks.ENCHANTING_TABLE.defaultBlockState());
        ContainerLevelAccess enchantAccess = ContainerLevelAccess.create(level, enchantPos());
        KeptLapis lapisTable = (KeptLapis) level.getBlockEntity(enchantPos());
        EnchantmentMenu enchanting = new EnchantmentMenu(9, inventory, enchantAccess);
        enchanting.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 10));
        enchanting.removed(player);
        check("lapis stays in the enchanting table", () -> lapisTable.tablekeeper$getLapis().getCount() == 10 && count(inventory, Items.LAPIS_LAZULI) == 0);
        EnchantmentMenu enchantingAgain = new EnchantmentMenu(10, inventory, enchantAccess);
        EnchantmentMenu enchantingTwice = new EnchantmentMenu(11, inventory, enchantAccess);
        check("reopening fills the lapis slot", () -> enchantingAgain.getSlot(1).getItem().getCount() == 10);
        check("lapis is only in one screen at a time", () -> enchantingTwice.getSlot(1).getItem().isEmpty() && lapisTable.tablekeeper$getLapis().isEmpty());
        enchantingTwice.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 60));
        enchantingAgain.removed(player);
        enchantingTwice.removed(player);
        check("extra lapis goes back to the player", () -> lapisTable.tablekeeper$getLapis().getCount() == 64 && count(inventory, Items.LAPIS_LAZULI) == 6);
        inventory.clearContent();
    }

    private void runBreakChecks(MinecraftServer server) {
        ServerLevel level = server.overworld();
        FakePlayer player = FakePlayer.get(level);
        Inventory inventory = player.getInventory();
        inventory.clearContent();

        level.destroyBlock(craftPos(), false);
        check("broken crafting table drops its grid", () -> dropped(level, craftPos(), Items.OAK_LOG) == 1);

        level.destroyBlock(smithPos(), false);
        openOnBrokenTable.removed(player);
        int ingots = dropped(level, smithPos(), Items.NETHERITE_INGOT);
        int swords = dropped(level, smithPos(), Items.DIAMOND_SWORD);
        int templates = dropped(level, smithPos(), Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
        check("broken smithing table drops its items (template " + templates + ", sword " + swords + ", ingot " + ingots + ")", () -> ingots == 1 && swords == 1 && templates == 1);
        check("screen open on a broken table gives nothing extra", () -> count(inventory, Items.NETHERITE_INGOT) == 0 && count(inventory, Items.DIAMOND_SWORD) == 0);

        level.destroyBlock(anvilPos(), false);
        check("broken anvil drops its items", () -> dropped(level, anvilPos(), Items.DIAMOND_SWORD) == 2);

        level.destroyBlock(enchantPos(), false);
        check("broken enchanting table drops its lapis", () -> dropped(level, enchantPos(), Items.LAPIS_LAZULI) == 64);
        level.getEntitiesOfClass(ItemEntity.class, new AABB(BASE).inflate(12)).forEach(ItemEntity::discard);
    }

    private static int dropped(ServerLevel level, BlockPos pos, Item item) {
        int total = 0;
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.5))) {
            if (drop.getItem().is(item)) {
                total += drop.getItem().getCount();
            }
        }
        return total;
    }

    /** Four blocks in a row, each holding items, for the client screenshots. */
    private static void buildShowcase(ServerLevel level) {
        level.setChunkForced(SHOWCASE.getX() >> 4, SHOWCASE.getZ() >> 4, true);
        level.getChunk(SHOWCASE);
        for (int x = -1; x <= 7; x++) {
            for (int z = -1; z <= 1; z++) {
                level.setBlockAndUpdate(SHOWCASE.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(SHOWCASE, Blocks.CRAFTING_TABLE.defaultBlockState());
        KeptItemsBlockEntity craft = kept(level, SHOWCASE);
        // A diamond pickaxe laid out as in the screen: diamonds across the top, sticks down the middle.
        Item[] pickaxe = {Items.DIAMOND, Items.DIAMOND, Items.DIAMOND, null, Items.STICK, null, null, Items.STICK, null};
        for (int slot = 0; slot < 9; slot++) {
            craft.items().set(slot, pickaxe[slot] == null ? ItemStack.EMPTY : new ItemStack(pickaxe[slot]));
        }
        craft.contentsChanged(null);

        level.setBlockAndUpdate(SHOWCASE.east(2), Blocks.SMITHING_TABLE.defaultBlockState());
        KeptItemsBlockEntity smith = kept(level, SHOWCASE.east(2));
        smith.items().set(0, new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
        smith.items().set(1, new ItemStack(Items.DIAMOND_CHESTPLATE));
        smith.items().set(2, new ItemStack(Items.NETHERITE_INGOT));
        smith.contentsChanged(null);

        level.setBlockAndUpdate(SHOWCASE.east(4), Blocks.ANVIL.defaultBlockState());
        KeptItemsBlockEntity anvil = kept(level, SHOWCASE.east(4));
        ItemStack named = new ItemStack(Items.IRON_SWORD);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Bob"));
        anvil.items().set(0, named);
        anvil.items().set(1, new ItemStack(Items.ENCHANTED_BOOK));
        anvil.contentsChanged(null);

        level.setBlockAndUpdate(SHOWCASE.east(6), Blocks.ENCHANTING_TABLE.defaultBlockState());
        ((KeptLapis) level.getBlockEntity(SHOWCASE.east(6))).tablekeeper$storeLapis(new ItemStack(Items.LAPIS_LAZULI, 32));
        TableKeeper.LOGGER.info("SELFTEST showcase built");
    }
}

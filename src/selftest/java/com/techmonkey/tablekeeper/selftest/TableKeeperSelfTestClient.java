package com.techmonkey.tablekeeper.selftest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import com.techmonkey.tablekeeper.TableKeeper;

/** Dev-only: once the showcase is built, takes screenshots of it from two sides (into run/screenshots) and closes the game. */
public final class TableKeeperSelfTestClient implements ClientModInitializer {
    private int ticksInWorld;

    @Override
    public void onInitializeClient() {
        if (!TableKeeperSelfTest.MODE.equals("client")) {
            return;
        }
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft client) {
        if (client.player == null || client.level == null || client.getSingleplayerServer() == null) {
            return;
        }
        ticksInWorld++;
        var server = client.getSingleplayerServer();
        BlockPos s = TableKeeperSelfTest.SHOWCASE;
        if (ticksInWorld == 120) {
            command(server, "time set noon");
            command(server, "weather clear");
            command(server, "gamerule doDaylightCycle false");
            command(server, "gamemode spectator @a");
            // From the north, looking south and down at the row.
            command(server, String.format("tp @a %.1f %.1f %.1f 0 40", s.getX() + 3.5, s.getY() + 3.2, s.getZ() - 3.0));
        }
        if (ticksInWorld == 260) {
            shot(client, "tablekeeper-north.png");
        }
        if (ticksInWorld == 280) {
            // From the south-east, looking north-west: tables turn to face this side.
            command(server, String.format("tp @a %.1f %.1f %.1f 150 45", s.getX() + 5.0, s.getY() + 3.0, s.getZ() + 3.5));
        }
        if (ticksInWorld == 380) {
            shot(client, "tablekeeper-southeast.png");
        }
        if (ticksInWorld == 400) {
            // Close above the crafting table.
            command(server, String.format("tp @a %.2f %.2f %.2f 0 70", s.getX() + 0.5, s.getY() + 2.1, s.getZ() - 0.4));
        }
        if (ticksInWorld == 500) {
            shot(client, "tablekeeper-crafting.png");
        }
        if (ticksInWorld == 520) {
            TableKeeper.LOGGER.info("SELFTEST client done");
            client.stop();
        }
    }

    private static void command(net.minecraft.server.MinecraftServer server, String command) {
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
    }

    private static void shot(Minecraft client, String name) {
        Screenshot.grab(client.gameDirectory, name, client.gameRenderer.mainRenderTarget(), 1,
                message -> TableKeeper.LOGGER.info("SELFTEST screenshot: {}", message.getString()));
    }
}

/*
 * Copyright (C) 2025  Remote-Bot-Fetch contributors
 * https://github.com/SGU-Server/Remote-Bot-Fetch

 * Remote Bot Fetch is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.

 * Remote Bot Fetch is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.

 * You should have received a copy of the GNU General Public License
 * along with Remote Bot Fetch.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.sguserver.remotebotfetch.selector;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Set;

import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import com.sguserver.remotebotfetch.Mod;
import com.sguserver.remotebotfetch.lib.AsyncTasks;
import com.sguserver.remotebotfetch.lib.NameRateLimiter;
import com.sguserver.remotebotfetch.lib.getvalue.GetPaths;

public final class SelectorServer implements ModInitializer {
    private final NameRateLimiter limiter = new NameRateLimiter();

    @Override
    public void onInitialize() {
        SelectorProtocol.register();
        ServerPlayNetworking.registerGlobalReceiver(SelectorProtocol.Upload.TYPE,
            (upload, context) -> receive(context.server(), context.player(), upload.json()));
    }

    private void receive(MinecraftServer server, ServerPlayer player, String json) {
        //#if MC>=12111
        boolean allowed = Commands.LEVEL_GAMEMASTERS.check(player.permissions());
        //#else
        //$$ boolean allowed = player.createCommandSourceStack().hasPermission(Commands.LEVEL_GAMEMASTERS);
        //#endif
        if (!allowed) {
            error(player, "permission");
            return;
        }
        try {
            limiter.check("selector", player.getUUID().toString(), 2);
        } catch (NameRateLimiter.RateLimitException e) {
            error(player, "cooldown");
            return;
        }

        Level level = player.level();
        String dimension = StorageSelection.dimension(level);
        Set<BlockPos> positions;
        try {
            positions = StorageSelection.parseUpload(json, dimension);
        } catch (RuntimeException e) {
            error(player, "invalid");
            return;
        }
        for (BlockPos pos : positions) {
            if (!level.isInWorldBounds(pos) || !level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)
                || !StorageSelection.supports(level.getBlockState(pos).getBlock())
                || !(level.getBlockEntity(pos) instanceof Container)) {
                error(player, "invalid");
                return;
            }
        }

        // Validate the world on the server thread, then serialize file changes on the storage executor.
        Path root = GetPaths.getLmsWorldPath();
        AsyncTasks.supply(() -> {
            try {
                return SelectorFiles.merge(root, dimension, positions);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }).whenComplete((added, failure) -> server.execute(() -> {
            if (failure != null) {
                Mod.LOGGER.error("Could not save warehouse selection from {}", player.getUUID(), failure);
                error(player, "saveFailed");
                return;
            }
            Mod.LOGGER.info("Player {} registered {} new storage containers in {}", player.getUUID(), added, dimension);
            if (ServerPlayNetworking.canSend(player, SelectorProtocol.Saved.TYPE)) {
                ServerPlayNetworking.send(player, new SelectorProtocol.Saved(added));
            }
        }));
    }

    private static void error(ServerPlayer player, String reason) {
        player.sendSystemMessage(Component.translatable("remote-bot-fetch.selector." + reason));
    }
}

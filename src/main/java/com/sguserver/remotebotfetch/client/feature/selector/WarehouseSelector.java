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
package com.sguserver.remotebotfetch.client.feature.selector;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.sguserver.remotebotfetch.client.feature.lms.ItemStorageDataManager;
import com.sguserver.remotebotfetch.client.utils.ChatHelper;
import com.sguserver.remotebotfetch.client.utils.CommandUtils;
import com.sguserver.remotebotfetch.selector.SelectorProtocol;
import com.sguserver.remotebotfetch.selector.StorageSelection;

public final class WarehouseSelector {
    private static final long MAX_VOLUME = 1048576;
    private static ClientLevel activeLevel;
    private static BlockPos first;
    private static BlockPos second;

    private WarehouseSelector() {}

    public static void init() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            var selector = literal("selector").executes(context -> toggle());
            selector.then(literal("upload").executes(context -> upload()));
            selector.then(literal("help").executes(context -> message("help")));
            dispatcher.register(literal("rbf").then(selector));
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (activeLevel != null && client.level != activeLevel) {
                reset();
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(SelectorProtocol.Saved.TYPE, (saved, context) -> {
            message("saved", saved.added());
            // The embedded server re-reads its configuration on each query. Refresh the panel after the write.
            if (CommandUtils.canUseCommand("getStorageData")) {
                ItemStorageDataManager.reflushCache();
            }
        });
        SelectionRenderer.init();
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) {
        return LiteralArgumentBuilder.literal(name);
    }

    private static void reset() {
        activeLevel = null;
        first = null;
        second = null;
    }

    private static int toggle() {
        ClientLevel level = Minecraft.getInstance().level;
        boolean wasEnabled = activeLevel == level;
        reset();
        if (wasEnabled) {
            return message("off");
        }
        if (level == null || StorageSelection.dimension(level) == null) {
            return message("dimension");
        }
        activeLevel = level;
        return message("on");
    }

    public static boolean click(Minecraft mc, int button) {
        if (activeLevel == null || mc.level != activeLevel
            || (button != InputConstants.MOUSE_BUTTON_LEFT && button != InputConstants.MOUSE_BUTTON_RIGHT)) {
            return false;
        }
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos().immutable();
            boolean left = button == InputConstants.MOUSE_BUTTON_LEFT;
            if (left) {
                first = pos;
            } else {
                second = pos;
            }
            ChatHelper.actionBar(
                Component.translatable("remote-bot-fetch.selector.point", left ? 1 : 2, pos.toShortString()));
        }
        return true;
    }

    static AABB outline() {
        if (activeLevel == null || activeLevel != Minecraft.getInstance().level || (first == null && second == null)) {
            return null;
        }
        return AABB.encapsulatingFullBlocks(first == null ? second : first, second == null ? first : second)
            .inflate(0.005);
    }

    private static int upload() {
        if (activeLevel == null || activeLevel != Minecraft.getInstance().level || first == null || second == null) {
            return message("incomplete");
        }
        if (!ClientPlayNetworking.canSend(SelectorProtocol.Upload.TYPE)) {
            return message("unsupported");
        }
        BlockPos min = BlockPos.min(first, second);
        BlockPos max = BlockPos.max(first, second);
        long volume = (max.getX() - min.getX() + 1L) * (max.getY() - min.getY() + 1L) * (max.getZ() - min.getZ() + 1L);
        if (volume > MAX_VOLUME) {
            return message("tooLarge");
        }
        // ClientLevel.hasChunk always returns true, even for placeholder chunks outside the view distance.
        var chunks = activeLevel.getChunkSource();
        for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) {
            for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) {
                if (!chunks.hasChunk(x, z)) {
                    return message("unloaded");
                }
            }
        }

        JsonObject root = StorageSelection.empty();
        JsonArray entries = root.getAsJsonArray(StorageSelection.dimension(activeLevel));
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (StorageSelection.supports(activeLevel.getBlockState(pos).getBlock())) {
                entries.add(StorageSelection.coordinates(pos));
                // Even the shortest coordinate triple takes eight bytes including the separator.
                if (entries.size() > SelectorProtocol.MAX_LENGTH / 8) {
                    return message("tooLarge");
                }
            }
        }
        if (entries.isEmpty()) {
            return message("empty");
        }
        String json = root.toString();
        if (json.length() > SelectorProtocol.MAX_LENGTH) {
            return message("tooLarge");
        }
        ClientPlayNetworking.send(new SelectorProtocol.Upload(json));
        return message("sent", entries.size());
    }

    private static int message(String key, Object... args) {
        ChatHelper.clientChat(Component.translatable("remote-bot-fetch.selector." + key, args));
        return 1;
    }
}

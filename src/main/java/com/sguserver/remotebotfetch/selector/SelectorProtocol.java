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

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class SelectorProtocol {
    // The compact coordinate list uses only ASCII and must fit in a single serverbound payload.
    public static final int MAX_LENGTH = 30000;

    private SelectorProtocol() {}

    public static void register() {
        //#if MC>=260100
        var uploads = PayloadTypeRegistry.serverboundPlay();
        var results = PayloadTypeRegistry.clientboundPlay();
        //#else
        //$$ var uploads = PayloadTypeRegistry.playC2S();
        //$$ var results = PayloadTypeRegistry.playS2C();
        //#endif
        uploads.register(Upload.TYPE, ByteBufCodecs.stringUtf8(MAX_LENGTH).map(Upload::new, Upload::json));
        results.register(Saved.TYPE, ByteBufCodecs.VAR_INT.map(Saved::new, Saved::added));
    }

    public record Upload(String json) implements CustomPacketPayload {
        public static final Type<Upload> TYPE = new Type<>(Identifier.parse("remote-bot-fetch:selector_upload"));

        @Override
        public Type<Upload> type() {
            return TYPE;
        }
    }

    public record Saved(int added) implements CustomPacketPayload {
        public static final Type<Saved> TYPE = new Type<>(Identifier.parse("remote-bot-fetch:selector_saved"));

        @Override
        public Type<Saved> type() {
            return TYPE;
        }
    }
}

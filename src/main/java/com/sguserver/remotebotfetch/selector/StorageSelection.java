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

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class StorageSelection {
    public static final List<String> DIMENSIONS = List.of("overworld", "nether", "end");

    private StorageSelection() {}

    public static String dimension(Level level) {
        if (level.dimension().equals(Level.OVERWORLD)) {
            return "overworld";
        }
        if (level.dimension().equals(Level.NETHER)) {
            return "nether";
        }
        if (level.dimension().equals(Level.END)) {
            return "end";
        }
        return null;
    }

    public static boolean supports(Block block) {
        // Includes trapped chests and droppers, subclasses of ChestBlock and DispenserBlock respectively.
        return block instanceof ChestBlock || block instanceof BarrelBlock || block instanceof ShulkerBoxBlock
            || block instanceof HopperBlock || block instanceof DispenserBlock || block instanceof BrewingStandBlock;
    }

    public static JsonObject empty() {
        JsonObject root = new JsonObject();
        DIMENSIONS.forEach(key -> root.add(key, new JsonArray()));
        return root;
    }

    public static JsonArray coordinates(BlockPos pos) {
        JsonArray entry = new JsonArray();
        entry.add(pos.getX());
        entry.add(pos.getY());
        entry.add(pos.getZ());
        return entry;
    }

    static Set<BlockPos> parseUpload(String json, String dimension) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (root.size() != DIMENSIONS.size()) {
            throw new IllegalArgumentException("Unexpected storage fields");
        }
        Set<BlockPos> positions = new LinkedHashSet<>();
        for (String key : DIMENSIONS) {
            JsonArray entries = root.getAsJsonArray(key);
            if (entries == null || (!key.equals(dimension) && !entries.isEmpty())) {
                throw new IllegalArgumentException("Wrong storage dimension");
            }
            for (JsonElement entry : entries) {
                positions.add(position(entry));
            }
        }
        if (positions.isEmpty()) {
            throw new IllegalArgumentException("Empty selection");
        }
        return positions;
    }

    static BlockPos position(JsonElement entry) {
        JsonArray array = entry.getAsJsonArray();
        if (array.size() != 3) {
            throw new IllegalArgumentException("Expected three coordinates");
        }
        return new BlockPos(integer(array.get(0)), integer(array.get(1)), integer(array.get(2)));
    }

    private static int integer(JsonElement element) {
        if (!element.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Expected numeric coordinate");
        }
        return Integer.parseInt(element.getAsString());
    }
}

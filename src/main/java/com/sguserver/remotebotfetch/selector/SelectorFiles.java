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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Only the server chooses the output file. Storage reads storageList afresh for each lookup. */
final class SelectorFiles {
    private static final String FILE_NAME = "rbf-selector.json";
    private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().create();

    private SelectorFiles() {}

    static synchronized int merge(Path root, String dimension, Set<BlockPos> positions) throws IOException {
        Path configFile = root.resolve("checkStorageConfig.json");
        Path directory = root.resolve("checkStorageList").normalize();
        Path target = directory.resolve(FILE_NAME);
        if (Files.isSymbolicLink(root) || Files.isSymbolicLink(directory) || Files.isSymbolicLink(target)
            || Files.isSymbolicLink(configFile)) {
            throw new IOException("Refusing to update linked storage files");
        }
        JsonObject config = read(configFile);
        JsonArray files = config.getAsJsonArray("storageList");
        if (files == null) {
            throw new IOException("Missing storageList");
        }
        Files.createDirectories(directory);
        boolean registered = false;
        Set<BlockPos> additions = new LinkedHashSet<>(positions);
        for (JsonElement entry : files) {
            if (!entry.isJsonPrimitive() || !entry.getAsJsonPrimitive().isString()) {
                throw new IOException("Invalid storageList entry");
            }
            Path path = directory.resolve(entry.getAsString()).normalize();
            if (path.equals(target)) {
                registered = true;
            } else if (path.startsWith(directory) && Files.isRegularFile(path)) {
                excludeExisting(read(path), dimension, additions);
            }
        }

        JsonObject storage = Files.exists(target) ? read(target) : StorageSelection.empty();
        for (String key : StorageSelection.DIMENSIONS) {
            if (!storage.has(key)) {
                storage.add(key, new JsonArray());
            } else if (!storage.get(key).isJsonArray()) {
                throw new IOException("Invalid dimension in " + FILE_NAME);
            }
        }
        excludeExisting(storage, dimension, additions);
        JsonArray entries = storage.getAsJsonArray(dimension);
        additions.forEach(pos -> entries.add(StorageSelection.coordinates(pos)));

        if (!additions.isEmpty()) {
            replace(target, storage.toString());
        }
        if (!registered && Files.exists(target)) {
            // Publish the list before referencing it. A retry can finish registration after an interrupted write.
            files.add(FILE_NAME);
            replace(configFile, PRETTY.toJson(config));
        }
        return additions.size();
    }

    private static void excludeExisting(JsonObject storage, String dimension, Set<BlockPos> additions) {
        if (storage.has(dimension)) {
            for (JsonElement entry : storage.getAsJsonArray(dimension)) {
                additions.remove(StorageSelection.position(entry));
            }
        }
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private static void replace(Path target, String json) throws IOException {
        Path temporary = Files.createTempFile(target.getParent(), ".rbf-selector-", ".tmp");
        try {
            Files.writeString(temporary, json + System.lineSeparator());
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}

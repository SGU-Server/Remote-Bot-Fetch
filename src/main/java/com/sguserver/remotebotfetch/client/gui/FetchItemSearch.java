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
package com.sguserver.remotebotfetch.client.gui;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.ibm.icu.text.Transliterator;

/** Names are shared across fetch screens, but stacks always come from the current creative tabs. */
public final class FetchItemSearch {
    private static final Pattern SEPARATORS = Pattern.compile("[\\s_-]+");
    private static Language language;
    private static CompletableFuture<Map<Item, List<String>>> index;

    private FetchItemSearch() {}

    public static void prepare(Minecraft minecraft) {
        language = Language.getInstance();
        var resources = minecraft.getResourceManager();
        Language chinese = ClientLanguage.loadFrom(resources, List.of("zh_cn"), false);
        Language english = ClientLanguage.loadFrom(resources, List.of("en_us"), false);
        // Snapshot names on the client thread. ICU's dictionary initialization and conversion can be expensive.
        Map<Item, Names> snapshot = new HashMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            String key = item.getDescriptionId();
            var id = BuiltInRegistries.ITEM.getKey(item);
            snapshot.put(item, new Names(chinese.getOrDefault(key, language.getOrDefault(key, "")),
                english.getOrDefault(key, ""), id.getPath(), id.toString()));
        }
        index = CompletableFuture.supplyAsync(() -> {
            Transliterator pinyin = Transliterator.getInstance("Han-Latin; Latin-ASCII; Lower");
            Map<Item, List<String>> aliases = new HashMap<>();
            snapshot.forEach((item, names) -> aliases.put(item, withPinyin(names, pinyin)));
            return aliases;
        });
    }

    public static List<ItemStack> find(List<CreativeModeTab> tabs, String query) {
        if (index == null || language != Language.getInstance()) {
            prepare(Minecraft.getInstance());
        }
        var aliases = index.join();
        String needle = normalize(query);
        Map<Item, Match> matches = new LinkedHashMap<>();
        for (CreativeModeTab tab : tabs) {
            for (ItemStack stack : tab.getDisplayItems()) {
                Item item = stack.getItem();
                Match previous = matches.get(item);
                if (previous != null && previous.rank == 0) {
                    continue;
                }
                int rank = rank(normalize(stack.getHoverName().getString()), needle);
                for (String alias : aliases.getOrDefault(item, List.of())) {
                    rank = Math.min(rank, rank(alias, needle));
                }
                if (rank < Integer.MAX_VALUE && (previous == null || rank < previous.rank)) {
                    matches.put(item, new Match(stack, rank));
                }
            }
        }
        return matches.values().stream().sorted(Comparator.comparingInt(Match::rank)).map(Match::stack).toList();
    }

    private static List<String> withPinyin(Names names, Transliterator transliterator) {
        String pinyin = transliterator.transliterate(names.chinese);
        StringBuilder initials = new StringBuilder();
        for (String syllable : SEPARATORS.split(pinyin)) {
            if (!syllable.isEmpty()) {
                initials.append(syllable.charAt(0));
            }
        }
        return List.of(normalize(names.chinese), normalize(names.english), normalize(names.path), normalize(names.id),
            normalize(pinyin), initials.toString());
    }

    private static String normalize(String text) {
        return SEPARATORS.matcher(text.toLowerCase(Locale.ROOT)).replaceAll("");
    }

    private static int rank(String name, String needle) {
        if (name.equals(needle)) {
            return 0;
        }
        if (name.startsWith(needle)) {
            return 1;
        }
        if (name.contains(needle)) {
            return 2;
        }
        // Avoid noisy short matches and matches spanning the namespace and the item path.
        if (needle.length() >= 3 && name.indexOf(':') < 0) {
            int next = 0;
            for (int i = 0; i < name.length(); i++) {
                if (name.charAt(i) == needle.charAt(next) && ++next == needle.length()) {
                    return 3;
                }
            }
        }
        return Integer.MAX_VALUE;
    }

    private record Names(String chinese, String english, String path, String id) {
    }

    private record Match(ItemStack stack, int rank) {
    }
}

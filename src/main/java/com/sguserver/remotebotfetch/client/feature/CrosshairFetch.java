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
package com.sguserver.remotebotfetch.client.feature;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import net.fabricmc.loader.api.FabricLoader;

import com.sguserver.remotebotfetch.client.config.Configs;
import com.sguserver.remotebotfetch.client.feature.lms.ItemStorageDataManager;
import com.sguserver.remotebotfetch.client.utils.PlayerUtils;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;

public final class CrosshairFetch {
    private CrosshairFetch() {}

    public static boolean tryFetch(Minecraft mc) {
        if (!Configs.LMS.CROSSHAIR_FETCH_MODIFIER.getKeybind().isKeybindHeld()
            || !PlayerUtils.isSurvivalMode(mc.player)
            || (FabricLoader.getInstance().isModLoaded("litematica") && Litematica.hasPlacement())) {
            return false;
        }
        ItemStack stack = pick(mc);
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        int stacks = mc.player.isShiftKeyDown() ? 27 : 1;
        ItemStorageDataManager.submit(stack.getItem(), stacks * stack.getMaxStackSize());
        return true;
    }

    private static ItemStack pick(Minecraft mc) {
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var pos = hit.getBlockPos();
            var state = mc.level.getBlockState(pos);
            //#if MC>=12104
            return state.getCloneItemStack(mc.level, pos, false);
            //#else
            //$$ return state.getBlock().getCloneItemStack(mc.level, pos, state);
            //#endif
        }
        if (mc.hitResult instanceof EntityHitResult hit) {
            return hit.getEntity() instanceof ItemEntity item ? item.getItem() : hit.getEntity().getPickResult();
        }
        return ItemStack.EMPTY;
    }

    // Keep references to Litematica out of the class loaded by clients without it.
    private static final class Litematica {
        static boolean hasPlacement() {
            return DataManager.getSchematicPlacementManager().getAllSchematicsPlacements().stream()
                .anyMatch(SchematicPlacement::isEnabled);
        }
    }
}

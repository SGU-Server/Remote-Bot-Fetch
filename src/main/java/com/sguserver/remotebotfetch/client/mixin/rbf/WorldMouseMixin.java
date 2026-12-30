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
package com.sguserver.remotebotfetch.client.mixin.rbf;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;

import com.mojang.blaze3d.platform.InputConstants;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.sguserver.remotebotfetch.client.feature.CrosshairFetch;
import com.sguserver.remotebotfetch.client.feature.selector.WarehouseSelector;
import com.sguserver.remotebotfetch.client.utils.MCUtils;

@Mixin(value = MouseHandler.class, priority = 1100)
public abstract class WorldMouseMixin {
    //#if MC>=12110
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void rbf$onButton(long window, net.minecraft.client.input.MouseButtonInfo info, int action,
        CallbackInfo ci) {
        int button = info.button();
        //#else
        //$$ @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
        //$$ private void rbf$onButton(long window, int button, int action, int modifiers, CallbackInfo ci) {
        //#endif
        Minecraft mc = Minecraft.getInstance();
        if (action != InputConstants.PRESS || mc.player == null || mc.level == null || MCUtils.getScreen() != null
            || !mc.mouseHandler.isMouseGrabbed() || !mc.isWindowActive()) {
            return;
        }
        if (WarehouseSelector.click(mc, button)
            || (button == InputConstants.MOUSE_BUTTON_MIDDLE && CrosshairFetch.tryFetch(mc))) {
            ci.cancel();
        }
    }
}

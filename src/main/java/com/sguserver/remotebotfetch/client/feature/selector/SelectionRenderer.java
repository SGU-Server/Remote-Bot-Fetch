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

import net.minecraft.world.phys.AABB;

final class SelectionRenderer {
    private SelectionRenderer() {}

    static void init() {
        //#if MC>=260100
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            AABB box = WarehouseSelector.outline();
            if (box != null) {
                var stroke = net.minecraft.gizmos.GizmoStyle.stroke(0xFFFFC833, 2.0F);
                net.minecraft.gizmos.Gizmos.cuboid(box, stroke).setAlwaysOnTop();
            }
        });
        //#else
        //#if MC>=12110
        //$$ net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(context -> {
        //$$     var matrices = context.matrices();
        //#else
        //$$ net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AFTER_ENTITIES.register(context -> {
        //$$     var matrices = context.matrixStack();
        //#endif
        //$$     AABB box = WarehouseSelector.outline();
        //$$     if (box == null || matrices == null) {
        //$$         return;
        //$$     }
        //$$     var client = net.minecraft.client.Minecraft.getInstance();
        //$$     var buffers = client.renderBuffers().bufferSource();
            //#if MC>=12111
        //$$     var lines = net.minecraft.client.renderer.rendertype.RenderTypes.lines();
        //$$     var camera = client.gameRenderer.getMainCamera().position();
        //$$     net.minecraft.client.renderer.ShapeRenderer.renderShape(matrices, buffers.getBuffer(lines),
        //$$         net.minecraft.world.phys.shapes.Shapes.create(box), -camera.x, -camera.y, -camera.z, 0xFFFFC833, 2.0F);
            //#else
        //$$     var lines = net.minecraft.client.renderer.RenderType.lines();
        //$$     var camera = client.gameRenderer.getMainCamera().getPosition();
        //$$     box = box.move(-camera.x, -camera.y, -camera.z);
            //#if MC>=12110
        //$$     net.minecraft.client.renderer.ShapeRenderer.renderLineBox(matrices.last(), buffers.getBuffer(lines),
        //$$         box, 1.0F, 0.78F, 0.2F, 1.0F);
            //#else
            //#if MC>=12103
        //$$     net.minecraft.client.renderer.ShapeRenderer.renderLineBox(matrices, buffers.getBuffer(lines),
        //$$         box, 1.0F, 0.78F, 0.2F, 1.0F);
            //#else
        //$$     net.minecraft.client.renderer.LevelRenderer.renderLineBox(matrices, buffers.getBuffer(lines),
        //$$         box, 1.0F, 0.78F, 0.2F, 1.0F);
            //#endif
            //#endif
            //#endif
        //$$     buffers.endBatch(lines);
        //$$ });
        //#endif
    }
}

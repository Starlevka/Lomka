/*
 * This file is part of Lomka (https://github.com/Starlevka/Lomka)
 * Copyright (C) 2026 Starlev (a.k.a. Starlevka) and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, version 3 of the License only.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package lomka.starl.mixins.render.immediate.sort;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.CompactVectorArray;
import com.mojang.blaze3d.vertex.MeshData;
//? if >=26.4 {
/*import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;*/
//?} else if >=26.3 {
/*import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormatElement;*/
//?} else {
//? if >=26.2 {
/*import com.mojang.blaze3d.GpuFormat;
*///?}
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
//?}
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Decodes quad centroids directly from the native vertex buffer and frees the temporary sort buffer when empty. */
@Mixin(MeshData.class)
public abstract class MeshDataM {
    
    //? if <26.2 {
    /** Keep the original allocation site, including wrappers which supply a pooled array. */
    @ModifyExpressionValue(
            method = "unpackQuadCentroids",
            at = @At(value = "NEW", target = "(I)Lcom/mojang/blaze3d/vertex/CompactVectorArray;"),
            require = 1, expect = 1, allow = 1
    )
    private static CompactVectorArray lomka$decodeCentroids(
            CompactVectorArray centers,
            @Local(argsOnly = true) ByteBuffer buffer,
            @Local(argsOnly = true) int vertices,
            @Local(argsOnly = true) VertexFormat format,
            @Cancellable CallbackInfoReturnable<CompactVectorArray> ci) {
        if (vertices < 4 || !buffer.isDirect() || buffer.order() != ByteOrder.nativeOrder()
                         || format.getOffset(VertexFormatElement.POSITION) != 0) {
            return centers;
        }

        int stride = format.getVertexSize();
        if (stride < 12 || (stride & 3) != 0) {
            return centers;
        }
        int count = vertices / 4;
        long quadStride = stride * 4L;
        long required = (count - 1L) * quadStride + stride * 2L + 12L;
        if (required > buffer.remaining()) {
            return centers;
        }

        long first = MemoryUtil.memAddress(buffer);
        for (int quad = 0; quad < count; quad++, first += quadStride) {
            long third = first + stride * 2L;
            float x0 = MemoryUtil.memGetFloat(first);
            float y0 = MemoryUtil.memGetFloat(first + 4L);
            float z0 = MemoryUtil.memGetFloat(first + 8L);
            float x2 = MemoryUtil.memGetFloat(third);
            float y2 = MemoryUtil.memGetFloat(third + 4L);
            float z2 = MemoryUtil.memGetFloat(third + 8L);
            centers.set(quad, (x0 + x2) / 2.0F, (y0 + y2) / 2.0F, (z0 + z2) / 2.0F);
        }
        ci.setReturnValue(centers);
        return centers;
    }
    //?} else {
    /*// Decode only validated native ranges; unsupported inputs retain vanilla reads and errors.
    @Inject(method = "decodeQuadCentroids", at = @At("HEAD"), cancellable = true,
            require = 1, expect = 1, allow = 1)
    private static void lomka$decodeCentroids(ByteBuffer buffer, int vertices, VertexFormat format,
            CompactVectorArray output, int outputIndex, CallbackInfo ci) {
        if (vertices < 4 || buffer == null || format == null || output == null
                         || !buffer.isDirect() || buffer.order() != ByteOrder.nativeOrder()) {
            return;
        }
        VertexFormatElement position = format.getElement("Position");
        if (position == null || position.format() != GpuFormat.RGB32_FLOAT) {
            return;
        }
        int stride = format.getVertexSize();
        int offset = position.offset();
        int count = vertices / 4;
        // Leave the 16-byte layout to renderer-specific packed-position decoders.
        if (stride < 12 || stride == 16 || offset < 0 || offset > stride - 12 || outputIndex < 0
                || (long) outputIndex + count > output.size()) {
            return;
        }
        long quadStride = stride * 4L;
        long required = (count - 1L) * quadStride + stride * 2L + offset + 12L;
        if (quadStride > Integer.MAX_VALUE || required > buffer.remaining()) {
            return;
        }

        long first = MemoryUtil.memAddress(buffer) + offset;
        for (int quad = 0; quad < count; quad++, first += quadStride) {
            long third = first + stride * 2L;
            float x0 = MemoryUtil.memGetFloat(first);
            float y0 = MemoryUtil.memGetFloat(first + 4L);
            float z0 = MemoryUtil.memGetFloat(first + 8L);
            float x2 = MemoryUtil.memGetFloat(third);
            float y2 = MemoryUtil.memGetFloat(third + 4L);
            float z2 = MemoryUtil.memGetFloat(third + 8L);
            output.set(outputIndex + quad, (x0 + x2) / 2.0F, (y0 + y2) / 2.0F, (z0 + z2) / 2.0F);
        }
        ci.cancel();
    }
    *///?}
}

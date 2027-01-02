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

package lomka.starl.mixins.render.gpu.opengl;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.ARBVertexAttribBinding;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.VertexArray$Separate")
public abstract class VertexArrayM {

    @Shadow @Final private boolean needsMesaWorkaround;
    @Shadow @Final private int[] strides;

    @Unique private GlBuffer[] lomka$lastBuffers;
    @Unique private long[] lomka$lastOffsets;
    @Unique private int[] lomka$lastStrides;

    // Cache per-slot (GlBuffer, offset, stride) after the vanilla VAO bind so redundant
    // glBindVertexBuffer calls are skipped without shadowing superclass vertexArrayId.
    @Inject(
        method = "bind",
        //? if >=26.4 {
        /*at = @At(
            value = "INVOKE",
            target = "Lorg/lwjgl/opengl/GL33C;glBindVertexArray(I)V",
            remap = false,
            shift = At.Shift.AFTER
        ),*/
        //?} else {
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_glBindVertexArray(I)V",
            shift = At.Shift.AFTER
        ),
        //?}
        cancellable = true
    )
    private void lomka$bindCached(final @Nullable GpuBufferSlice[] vertexBuffers, final CallbackInfo ci) {

        int[] strides = this.strides;
        GlBuffer[] lastBuffers = this.lomka$lastBuffers;
        if (lastBuffers == null) {
            int maxSlots = strides.length;
            this.lomka$lastBuffers = lastBuffers = new GlBuffer[maxSlots];
            this.lomka$lastOffsets = new long[maxSlots];
            this.lomka$lastStrides = new int[maxSlots];
        }
        long[] lastOffsets = this.lomka$lastOffsets;
        int[] lastStrides = this.lomka$lastStrides;

        for (int i = 0; i < vertexBuffers.length; ++i) {
            int stride = strides[i];
            if (stride == 0) {
                continue;
            }

            GpuBufferSlice slice = vertexBuffers[i];
            if (slice == null) {
                throw new IllegalStateException("Vertex buffer slot " + i + " not specified but required");
            }

            GlBuffer buffer = (GlBuffer) slice.buffer();
            long offset = slice.offset();
            GlBuffer prev = lastBuffers[i];
            if (prev == buffer && lastOffsets[i] == offset && lastStrides[i] == stride) {
                continue;
            }

            int handle = buffer.handle();
            if (this.needsMesaWorkaround && prev != null && prev.handle() == handle) {
                ARBVertexAttribBinding.glBindVertexBuffer(i, 0, 0L, 0);
            }

            ARBVertexAttribBinding.glBindVertexBuffer(i, handle, offset, stride);
            lastBuffers[i] = buffer;
            lastOffsets[i] = offset;
            lastStrides[i] = stride;
        }
        ci.cancel();
    }
}

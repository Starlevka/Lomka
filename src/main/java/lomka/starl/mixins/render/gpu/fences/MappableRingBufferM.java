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

package lomka.starl.mixins.render.gpu.fences;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.Supplier;
import lomka.starl.common.render.gpu.GlFrameTimeline;
import net.minecraft.client.renderer.MappableRingBuffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tracks OpenGL ring-buffer slots with primitive epoch timestamps from {@link GlFrameTimeline}
 * instead of allocating a {@code GlFence} and issuing {@code glFenceSync}/{@code glClientWaitSync} per ring.
 */
@Mixin(MappableRingBuffer.class)
public abstract class MappableRingBufferM {

    @Shadow @Final private GpuBuffer[] buffers;
    @Shadow private int current;

    @Unique private long[] lomka$slotEpochs;
    @Unique private boolean lomka$useTimeline;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void lomka$initTimeline(Supplier<String> label, int usage, int size, CallbackInfo ci) {
        this.lomka$useTimeline = GlFrameTimeline.isFrameHookActive()
                && "OpenGL".equals(RenderSystem.getDevice().getBackendName());
        if (this.lomka$useTimeline) {
            this.lomka$slotEpochs = new long[3];
        }
    }

    @WrapMethod(method = "currentBuffer")
    private GpuBuffer lomka$currentBuffer(Operation<GpuBuffer> original) {
        if (!this.lomka$useTimeline) {
            return original.call();
        }
        int idx = this.current;
        long epoch = this.lomka$slotEpochs[idx];
        if (epoch != 0L) {
            GlFrameTimeline.awaitEpoch(epoch);
            this.lomka$slotEpochs[idx] = 0L;
        }
        return this.buffers[idx];
    }

    @WrapMethod(method = "rotate")
    private void lomka$rotate(Operation<Void> original) {
        if (!this.lomka$useTimeline) {
            original.call();
            return;
        }
        int idx = this.current;
        this.lomka$slotEpochs[idx] = GlFrameTimeline.markCurrentEpoch();
        int next = idx + 1;
        this.current = next == 3 ? 0 : next;
    }
}

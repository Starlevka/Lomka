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

package lomka.starl.mixins.render.gpu.dynamic_uniforms;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import java.nio.ByteBuffer;
import lomka.starl.common.render.gpu.DynamicSliceCache;
import lomka.starl.common.render.gpu.IDynamicGpuData;
import lomka.starl.common.render.gpu.IPersistentGlBuffer;
import net.minecraft.client.renderer.DynamicGpuData;
import net.minecraft.client.renderer.DynamicGpuDataStorage;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(DynamicGpuDataStorageMapped.class)
public abstract class DynamicGpuDataStorageMappedM<T extends DynamicGpuDataStorage.DynamicGpuData> implements IDynamicGpuData {

    @Shadow private @Nullable T lastData;
    @Shadow private MappableRingBuffer ringBuffer;
    @Shadow private int nextBlock;
    @Shadow private int capacity;
    @Shadow @Final private int blockSize;
    @Shadow @Final private String label;
    @Shadow @Final private static Logger LOGGER;

    @Unique private DynamicSliceCache lomka$sliceCache;

    @Unique
    private DynamicSliceCache lomka$sliceCache() {
        DynamicSliceCache cache = this.lomka$sliceCache;
        if (cache == null) {
            cache = new DynamicSliceCache();
            this.lomka$sliceCache = cache;
        }
        return cache;
    }

    @Shadow
    private void resizeBuffers(int i) {
        throw new UnsupportedOperationException();
    }

    /**
     * @author Starlev
     * @reason Deduplicates identical writes via reference/equals checks, caches ringBuffer.currentBuffer(), and reuses GpuBufferSlice records.
     */
    @Overwrite
    public GpuBufferSlice writeData(T gpuData) {
        if (this.lastData != null && (gpuData == this.lastData || this.lastData.equals(gpuData))) {
            return this.lomka$sliceCache().get(this.ringBuffer.currentBuffer(), (this.nextBlock - 1) * this.blockSize, this.blockSize);
        }

        if (this.nextBlock >= this.capacity) {
            int newCapacity = this.capacity * 2;
            LOGGER.info(
                "Resizing {}, capacity limit of {} reached during a single frame. New capacity will be {}.",
                this.label, this.capacity, newCapacity);
            this.resizeBuffers(newCapacity);
        }

        int offset = this.nextBlock * this.blockSize;
        GpuBuffer currentBuffer = this.ringBuffer.currentBuffer();
        GpuBufferSlice written = currentBuffer.slice((long) offset, (long) this.blockSize);

        ByteBuffer persistent = currentBuffer instanceof IPersistentGlBuffer pbuf ? pbuf.lomka$persistentBuffer() : null;
        if (persistent != null && (currentBuffer.usage() & GpuBuffer.USAGE_MAP_WRITE) != 0 && offset + this.blockSize <= persistent.capacity()) {
            persistent.limit(offset + this.blockSize).position(offset);
            try {
                gpuData.write(persistent);
            } finally {
                persistent.clear();
            }
            ((IPersistentGlBuffer) currentBuffer).lomka$flushRange(offset, this.blockSize);
        } else {
            try (GpuBufferSlice.MappedView mappedView = written.map(false, true)) {
                gpuData.write(mappedView.data());
            }
        }

        ++this.nextBlock;
        this.lastData = gpuData;
        this.lomka$sliceCache().set(written);
        return written;
    }

    /**
     * @author Starlev
     * @reason Caches currentBuffer() across the batch write, uses persistent mapping when available, and primes lomka$sliceCache.
     */
    @Overwrite
    public GpuBufferSlice[] writeData(T[] dataArray) {
        if (dataArray.length == 0) {
            return new GpuBufferSlice[0];
        }

        if (this.nextBlock + dataArray.length > this.capacity) {
            int newCapacity = Mth.smallestEncompassingPowerOfTwo(Math.max(this.capacity + 1, dataArray.length));
            LOGGER.info(
                "Resizing {}, capacity limit of {} reached during a single frame. New capacity will be {}.",
                this.label, this.capacity, newCapacity);
            this.resizeBuffers(newCapacity);
        }

        int baseOffset = this.nextBlock * this.blockSize;
        int totalBytes = dataArray.length * this.blockSize;
        GpuBuffer currentBuffer = this.ringBuffer.currentBuffer();
        GpuBufferSlice[] slices = new GpuBufferSlice[dataArray.length];

        ByteBuffer persistent = currentBuffer instanceof IPersistentGlBuffer pbuf ? pbuf.lomka$persistentBuffer() : null;
        if (persistent != null && (currentBuffer.usage() & GpuBuffer.USAGE_MAP_WRITE) != 0 && baseOffset + totalBytes <= persistent.capacity()) {
            try {
                for (int j = 0; j < dataArray.length; ++j) {
                    int elementOffset = baseOffset + j * this.blockSize;
                    slices[j] = currentBuffer.slice((long) elementOffset, (long) this.blockSize);
                    persistent.limit(elementOffset + this.blockSize).position(elementOffset);
                    dataArray[j].write(persistent);
                }
            } finally {
                persistent.clear();
            }
            ((IPersistentGlBuffer) currentBuffer).lomka$flushRange(baseOffset, totalBytes);
        } else {
            try (GpuBufferSlice.MappedView mappedView = currentBuffer.slice((long) baseOffset, (long) totalBytes).map(false, true)) {
                ByteBuffer byteBuffer = mappedView.data();
                for (int j = 0; j < dataArray.length; ++j) {
                    T data = dataArray[j];
                    int elementOffset = j * this.blockSize;
                    slices[j] = currentBuffer.slice((long) (baseOffset + elementOffset), (long) this.blockSize);
                    byteBuffer.position(elementOffset);
                    data.write(byteBuffer);
                }
            }
        }

        this.nextBlock += dataArray.length;
        this.lastData = dataArray[dataArray.length - 1];
        this.lomka$sliceCache().set(slices[dataArray.length - 1]);
        return slices;
    }

    @Override
    @Unique
    @SuppressWarnings("unchecked")
    public GpuBufferSlice lomka$writeTransform(
            Matrix4fc modelView,
            Vector4fc colorModulator,
            Vector3fc modelOffset,
            Matrix4fc textureMatrix,
            Matrix4f scratchMv,
            Vector4f scratchCm,
            Vector3f scratchMo,
            Matrix4f scratchTm,
            DynamicGpuData.Transform scratchTransform
    ) {
        if (this.lastData instanceof DynamicGpuData.Transform last
                && IDynamicGpuData.lomka$matrixEquals(last.modelView(), modelView)
                && IDynamicGpuData.lomka$vec4Equals(last.colorModulator(), colorModulator)
                && IDynamicGpuData.lomka$vec3Equals(last.modelOffset(), modelOffset)
                && IDynamicGpuData.lomka$matrixEquals(last.textureMatrix(), textureMatrix)) {
            return this.lomka$sliceCache().get(this.ringBuffer.currentBuffer(), (this.nextBlock - 1) * this.blockSize, this.blockSize);
        }

        if (this.nextBlock >= this.capacity) {
            int newCapacity = this.capacity * 2;
            LOGGER.info(
                    "Resizing {}, capacity limit of {} reached during a single frame. New capacity will be {}.",
                    this.label, this.capacity, newCapacity);
            this.resizeBuffers(newCapacity);
        }

        int offset = this.nextBlock * this.blockSize;
        GpuBuffer currentBuffer = this.ringBuffer.currentBuffer();
        GpuBufferSlice written = currentBuffer.slice((long) offset, (long) this.blockSize);

        // 26.3 DynamicGpuData.Transform layout: modelView, textureMatrix, colorModulator, modelOffset
        ByteBuffer persistent = currentBuffer instanceof IPersistentGlBuffer pbuf ? pbuf.lomka$persistentBuffer() : null;
        if (persistent != null && (currentBuffer.usage() & GpuBuffer.USAGE_MAP_WRITE) != 0 && offset + this.blockSize <= persistent.capacity()) {
            modelView.get(offset, persistent);
            textureMatrix.get(offset + 64, persistent);
            colorModulator.get(offset + 128, persistent);
            modelOffset.get(offset + 144, persistent);
            ((IPersistentGlBuffer) currentBuffer).lomka$flushRange(offset, this.blockSize);
        } else {
            try (GpuBufferSlice.MappedView mappedView = written.map(false, true)) {
                ByteBuffer buf = mappedView.data();
                int pos = buf.position();
                modelView.get(pos, buf);
                textureMatrix.get(pos + 64, buf);
                colorModulator.get(pos + 128, buf);
                modelOffset.get(pos + 144, buf);
                buf.position(pos + 160);
            }
        }

        scratchMv.set(modelView);
        scratchCm.set(colorModulator);
        scratchMo.set(modelOffset);
        scratchTm.set(textureMatrix);
        ++this.nextBlock;
        this.lastData = (T) scratchTransform;
        this.lomka$sliceCache().set(written);
        return written;
    }
}

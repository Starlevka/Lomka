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

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
//? if <26.2 {
import com.mojang.blaze3d.systems.RenderSystem;
//?}
import java.nio.ByteBuffer;
import lomka.starl.common.render.gpu.DynamicSliceCache;
import lomka.starl.common.render.gpu.IDynamicGpuData;
import lomka.starl.common.render.gpu.IPersistentGlBuffer;
import net.minecraft.client.renderer.DynamicUniformStorage;
import net.minecraft.client.renderer.DynamicUniforms;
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

@Mixin(DynamicUniformStorage.class)
public abstract class DynamicUniformStorageM<T extends DynamicUniformStorage.DynamicUniform> implements IDynamicGpuData {

    @Shadow private @Nullable T lastUniform;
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

    /** Maps {@code (currentBuffer, offset, blockSize)}, writes the uniform into it and returns the resulting slice. */
    @Unique
    private GpuBufferSlice lomka$mapWrite(GpuBuffer currentBuffer, int offset, T t0) {
        //? if >=1.21.11 {
        GpuBufferSlice written = currentBuffer.slice((long) offset, (long) this.blockSize);
        //?} else {
        /*GpuBufferSlice written = currentBuffer.slice(offset, this.blockSize);*/
        //?}
        ByteBuffer persistent = currentBuffer instanceof IPersistentGlBuffer pbuf ? pbuf.lomka$persistentBuffer() : null;
        if (persistent != null && (currentBuffer.usage() & GpuBuffer.USAGE_MAP_WRITE) != 0 && offset + this.blockSize <= persistent.capacity()) {
            persistent.limit(offset + this.blockSize).position(offset);
            try {
                t0.write(persistent);
            } finally {
                persistent.clear();
            }
            ((IPersistentGlBuffer) currentBuffer).lomka$flushRange(offset, this.blockSize);
            return written;
        }
        //? if >=26.2 {
        /*try (GpuBufferSlice.MappedView mappedView = written.map(false, true)) {
            t0.write(mappedView.data());
        }
        return written;*/
        //?} else {
        try (GpuBuffer.MappedView mappedView = RenderSystem.getDevice().createCommandEncoder()
                .mapBuffer(written, false, true)) {
            t0.write(mappedView.data());
        }
        return written;
        //?}
    }

    @Shadow
    private void resizeBuffers(int i) {
        throw new UnsupportedOperationException();
    }

    /**
     * @author Starlev
     * @reason Adds a reference-equality short-circuit before the value-based equals() check.
     */
    @Overwrite
    public GpuBufferSlice writeUniform(T t0) {
        if (this.lastUniform != null && (t0 == this.lastUniform || this.lastUniform.equals(t0))) {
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
        GpuBufferSlice written = this.lomka$mapWrite(currentBuffer, offset, t0);

        ++this.nextBlock;
        this.lastUniform = t0;
        this.lomka$sliceCache().set(written);
        return written;
    }

    /**
     * @author Starlev
     * @reason Same currentBuffer() caching as writeUniform, scaled to matter much more here: vanilla re-fetches currentBuffer().
     */
    @Overwrite
    public GpuBufferSlice[] writeUniforms(T[] at) {
        if (at.length == 0) {
            return new GpuBufferSlice[0];
        }

        if (this.nextBlock + at.length > this.capacity) {
            int newCapacity = Mth.smallestEncompassingPowerOfTwo(Math.max(this.capacity + 1, at.length));
            LOGGER.info(
                "Resizing {}, capacity limit of {} reached during a single frame. New capacity will be {}.",
                this.label, this.capacity, newCapacity);
            this.resizeBuffers(newCapacity);
        }

        int baseOffset = this.nextBlock * this.blockSize;
        int totalBytes = at.length * this.blockSize;
        GpuBuffer currentBuffer = this.ringBuffer.currentBuffer();
        GpuBufferSlice[] slices = new GpuBufferSlice[at.length];

        ByteBuffer persistent = currentBuffer instanceof IPersistentGlBuffer pbuf ? pbuf.lomka$persistentBuffer() : null;
        if (persistent != null && (currentBuffer.usage() & GpuBuffer.USAGE_MAP_WRITE) != 0 && baseOffset + totalBytes <= persistent.capacity()) {
            try {
                for (int j = 0; j < at.length; ++j) {
                    int elementOffset = baseOffset + j * this.blockSize;
                    //? if >=1.21.11 {
                    slices[j] = currentBuffer.slice((long) elementOffset, (long) this.blockSize);
                    //?} else {
                    /*slices[j] = currentBuffer.slice(elementOffset, this.blockSize);*/
                    //?}
                    persistent.limit(elementOffset + this.blockSize).position(elementOffset);
                    at[j].write(persistent);
                }
            } finally {
                persistent.clear();
            }
            ((IPersistentGlBuffer) currentBuffer).lomka$flushRange(baseOffset, totalBytes);
        } else {
            //? if >=26.2 {
            /*try (GpuBufferSlice.MappedView mappedView = currentBuffer.slice((long) baseOffset, (long) totalBytes).map(false, true)) {*/
            //?} else if >=1.21.11 {
            try (GpuBuffer.MappedView mappedView = RenderSystem.getDevice().createCommandEncoder()
                    .mapBuffer(currentBuffer.slice((long) baseOffset, (long) totalBytes), false, true)) {
            //?} else {
            /*try (GpuBuffer.MappedView mappedView = RenderSystem.getDevice().createCommandEncoder()
                    .mapBuffer(currentBuffer.slice(baseOffset, totalBytes), false, true)) {
            *///?}
                ByteBuffer byteBuffer = mappedView.data();
                for (int j = 0; j < at.length; ++j) {
                    T uniform = at[j];
                    int elementOffset = j * this.blockSize;
                    //? if >=1.21.11 {
                    slices[j] = currentBuffer.slice((long) (baseOffset + elementOffset), (long) this.blockSize);
                    //?} else {
                    /*slices[j] = currentBuffer.slice(baseOffset + elementOffset, this.blockSize);
                    *///?}
                    byteBuffer.position(elementOffset);
                    uniform.write(byteBuffer);
                }
            }
        }

        this.nextBlock += at.length;
        this.lastUniform = at[at.length - 1];
        this.lomka$sliceCache().set(slices[at.length - 1]);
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
            //? if <1.21.11 {
            /*float lineWidth,*/
            //?}
            Matrix4f scratchMv,
            Vector4f scratchCm,
            Vector3f scratchMo,
            Matrix4f scratchTm,
            DynamicUniforms.Transform scratchTransform
    ) {
        if (this.lastUniform instanceof DynamicUniforms.Transform last
                //? if <1.21.11 {
                /*&& Float.floatToIntBits(last.lineWidth()) == Float.floatToIntBits(lineWidth)*/
                //?}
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
        GpuBufferSlice written;

        //? if >=26.2 {
        /*written = currentBuffer.slice((long) offset, (long) this.blockSize);
        ByteBuffer persistent = currentBuffer instanceof IPersistentGlBuffer glBuf ? glBuf.lomka$persistentBuffer() : null;
        if (persistent != null && (currentBuffer.usage() & GpuBuffer.USAGE_MAP_WRITE) != 0 && offset + this.blockSize <= persistent.capacity()) {
            modelView.get(offset, persistent);
            colorModulator.get(offset + 64, persistent);
            modelOffset.get(offset + 80, persistent);
            textureMatrix.get(offset + 96, persistent);
            ((IPersistentGlBuffer) currentBuffer).lomka$flushRange(offset, this.blockSize);
        } else {
            try (GpuBufferSlice.MappedView mappedView = written.map(false, true)) {
                ByteBuffer buf = mappedView.data();
                int pos = buf.position();
                modelView.get(pos, buf);
                colorModulator.get(pos + 64, buf);
                modelOffset.get(pos + 80, buf);
                textureMatrix.get(pos + 96, buf);
                buf.position(pos + 160);
            }
        }*/
        //?} else if >=1.21.11 {
        written = currentBuffer.slice((long) offset, (long) this.blockSize);
        ByteBuffer persistent = currentBuffer instanceof IPersistentGlBuffer glBuf ? glBuf.lomka$persistentBuffer() : null;
        if (persistent != null && (currentBuffer.usage() & GpuBuffer.USAGE_MAP_WRITE) != 0 && offset + this.blockSize <= persistent.capacity()) {
            modelView.get(offset, persistent);
            colorModulator.get(offset + 64, persistent);
            modelOffset.get(offset + 80, persistent);
            textureMatrix.get(offset + 96, persistent);
            ((IPersistentGlBuffer) currentBuffer).lomka$flushRange(offset, this.blockSize);
        } else {
            try (GpuBuffer.MappedView mappedView = RenderSystem.getDevice().createCommandEncoder()
                    .mapBuffer(written, false, true)) {
                ByteBuffer buf = mappedView.data();
                int pos = buf.position();
                modelView.get(pos, buf);
                colorModulator.get(pos + 64, buf);
                modelOffset.get(pos + 80, buf);
                textureMatrix.get(pos + 96, buf);
                buf.position(pos + 160);
            }
        }
        //?} else {
        /*written = currentBuffer.slice(offset, this.blockSize);
        ByteBuffer persistent = currentBuffer instanceof IPersistentGlBuffer glBuf ? glBuf.lomka$persistentBuffer() : null;
        if (persistent != null && (currentBuffer.usage() & GpuBuffer.USAGE_MAP_WRITE) != 0 && offset + this.blockSize <= persistent.capacity()) {
            modelView.get(offset, persistent);
            colorModulator.get(offset + 64, persistent);
            modelOffset.get(offset + 80, persistent);
            textureMatrix.get(offset + 96, persistent);
            persistent.putFloat(offset + 160, lineWidth);
            ((IPersistentGlBuffer) currentBuffer).lomka$flushRange(offset, this.blockSize);
        } else {
            try (GpuBuffer.MappedView mappedView = RenderSystem.getDevice().createCommandEncoder()
                    .mapBuffer(written, false, true)) {
                ByteBuffer buf = mappedView.data();
                int pos = buf.position();
                modelView.get(pos, buf);
                colorModulator.get(pos + 64, buf);
                modelOffset.get(pos + 80, buf);
                textureMatrix.get(pos + 96, buf);
                buf.putFloat(pos + 160, lineWidth);
                buf.position(pos + 164);
            }
        }*/
        //?}

        scratchMv.set(modelView);
        scratchCm.set(colorModulator);
        scratchMo.set(modelOffset);
        scratchTm.set(textureMatrix);
        ++this.nextBlock;
        //? if <1.21.11 {
        /*this.lastUniform = (T) (Float.floatToIntBits(scratchTransform.lineWidth()) == Float.floatToIntBits(lineWidth)
                ? scratchTransform
                : new DynamicUniforms.Transform(scratchMv, scratchCm, scratchMo, scratchTm, lineWidth));*/
        //?} else {
        this.lastUniform = (T) scratchTransform;
        //?}
        this.lomka$sliceCache().set(written);
        return written;
    }
}
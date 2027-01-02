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

package lomka.starl.common.render.gpu;

//? if >=26.3 {
/*import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
*///?} else if >=1.21.6 {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
//?}

/** Single-entry cache for the most recently returned {@link GpuBufferSlice} at (buffer, offset). */
public final class DynamicSliceCache {
    //? if >=1.21.6 {
    private GpuBufferSlice lastSlice;

    /** Returns the cached slice when {@code buffer}, {@code offset}, and {@code blockSize} match, or creates and caches a new one. */
    public GpuBufferSlice get(GpuBuffer buffer, int offset, int blockSize) {
        GpuBufferSlice cached = this.lastSlice;
        if (cached != null && cached.buffer() == buffer && cached.offset() == (long) offset && cached.length() == (long) blockSize) {
            return cached;
        }
        GpuBufferSlice fresh;
        //? if >=1.21.11 {
        fresh = buffer.slice((long) offset, (long) blockSize);
        //?} else {
        /*fresh = buffer.slice(offset, blockSize);
        *///?}
        this.lastSlice = fresh;
        return fresh;
    }

    /** Records {@code slice} as the most recently emitted slice. */
    public void set(GpuBufferSlice slice) {
        this.lastSlice = slice;
    }
    //?}
}

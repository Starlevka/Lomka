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

package lomka.starl.mixins.render.gpu.buffers;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GpuBuffer.class)
public abstract class GpuBufferM {

    //? if >=1.21.11 {
    @Shadow public abstract long size();
    //?} else {
    /*@Shadow public abstract int size();
    *///?}

    @Unique private GpuBufferSlice lomka$fullSlice;

    /**
     * @author Starlev
     * @reason Lazy-cache the full-buffer GpuBufferSlice instead of allocating a new slice object on every call.
     */
    @Overwrite
    public GpuBufferSlice slice() {
        //? if >=1.21.11 {
        GpuBufferSlice cached = this.lomka$fullSlice;
        if (cached == null) {
            this.lomka$fullSlice = cached = new GpuBufferSlice((GpuBuffer) (Object) this, 0L, this.size());
        }
        return cached;
        //?} else if >=1.21.9 {
        /*GpuBufferSlice cached = this.lomka$fullSlice;
        if (cached == null) {
            this.lomka$fullSlice = cached = new GpuBufferSlice((GpuBuffer) (Object) this, 0, this.size());
        }
        return cached;*/
        //?} else {
        /*int size = this.size();
        GpuBufferSlice cached = this.lomka$fullSlice;
        if (cached == null || cached.length() != size) {
            this.lomka$fullSlice = cached = new GpuBufferSlice((GpuBuffer) (Object) this, 0, size);
        }
        return cached;*/
        //?}
    }
}
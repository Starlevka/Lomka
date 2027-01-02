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

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//? if >=26.3 {
/*import com.mojang.renderpearl.api.buffers.GpuBufferSlice;*/
//?} else {
import com.mojang.blaze3d.buffers.GpuBufferSlice;
//?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = GpuBufferSlice.class, priority = 999) // Timyr optimization
public abstract class GpuBufferSliceM {

    @Shadow @Final private long length;

    @WrapMethod(method = "slice")
    private GpuBufferSlice lomka$reuseFullRangeSlice(long offset, long length, Operation<GpuBufferSlice> original) {
        if (offset == 0L && length == this.length) {
            return (GpuBufferSlice) (Object) this;
        }
        return original.call(offset, length);
    }
}

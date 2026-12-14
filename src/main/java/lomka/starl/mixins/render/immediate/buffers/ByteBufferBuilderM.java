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

package lomka.starl.mixins.render.immediate.buffers;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Expands ByteBufferBuilder's maximum single-step growth from 2 MB to 8 MB to prevent repeated native reallocations. */
@Mixin(ByteBufferBuilder.class)
public abstract class ByteBufferBuilderM {

    // Raises MAX_GROWTH_SIZE (2 MB -> 8 MB) inside ensureCapacity instead of overwriting reserve() or bypassing foreign hooks.
    //? if >=1.21.6 {
    @ModifyConstant(method = "ensureCapacity", constant = @Constant(longValue = 2097152L))
    private long lomka$maxGrowthSize(long original) {
        return 8388608L;
    }
    //?} else {
    /*@ModifyConstant(method = "ensureCapacity", constant = @Constant(intValue = 2097152))
    private int lomka$maxGrowthSize(int original) {
        return 8388608;
    }
    *///?}
}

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

import com.mojang.blaze3d.vertex.BufferBuilder;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BufferBuilder.class)
public abstract class BufferBuilderM {

    @Shadow @Final private static boolean IS_LITTLE_ENDIAN;

    @Unique
    private static int lomka$packColor(int argb) {
        return IS_LITTLE_ENDIAN
            ? Integer.rotateRight(Integer.reverseBytes(argb), 8)
            : Integer.reverseBytes(argb & -16711936
                                | (argb & 16711680) >> 16
                                | (argb & 255) << 16);
    }

    /**
     * @author Starlev
     * @reason Converts ARGB to ABGR with BSWAP + ROR instead of the 7-op mask chain.
     */
    @Overwrite
    private static void putRgba(long pointer, int argb) {
        MemoryUtil.memPutInt(pointer, lomka$packColor(argb));
    }
}

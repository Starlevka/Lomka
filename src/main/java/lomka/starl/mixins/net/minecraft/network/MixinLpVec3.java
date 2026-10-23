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

package lomka.starl.mixins.net.minecraft.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.LpVec3;
import net.minecraft.network.VarInt;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LpVec3.class)
public abstract class MixinLpVec3 {

    @Shadow
    private static double sanitize(double value) {
        throw new AssertionError();
    }

    @Shadow
    private static long pack(double value) {
        throw new AssertionError();
    }

    /**
     * @author Starlev
     * @reason Skip normalization divisions when the integral scale is one. Preserve the original
     *         quantization, byte-write sequence and partial-write behavior on bounded buffers.
     */
    @Overwrite
    public static void write(ByteBuf output, Vec3 value) {
        double x = sanitize(value.x);
        double y = sanitize(value.y);
        double z = sanitize(value.z);
        double magnitude = Mth.absMax(x, Mth.absMax(y, z));
        if (magnitude < 3.051944088384301E-5D) {
            output.writeByte(0);
            return;
        }

        long scale = Mth.ceilLong(magnitude);
        boolean continuation = (scale & 3L) != scale;
        long markers = continuation ? (scale & 3L) | 4L : scale;
        long packed;
        if (scale == 1L) {
            packed = markers | (pack(x) << 3)
                             | (pack(y) << 18)
                             | (pack(z) << 33);
        } else {
            packed = markers | (pack(x / (double) scale) << 3)
                             | (pack(y / (double) scale) << 18)
                             | (pack(z / (double) scale) << 33);
        }

        output.writeByte((byte) (int) packed);
        output.writeByte((byte) (int) (packed >> 8));
        output.writeInt((int) (packed >> 16));
        if (continuation) {
            VarInt.write(output, (int) (scale >> 2));
        }
    }
}

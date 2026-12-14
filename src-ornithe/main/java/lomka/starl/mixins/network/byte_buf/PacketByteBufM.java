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

package lomka.starl.mixins.network.byte_buf;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.PacketByteBuf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

/**
 * Optimizes VarInt size calculation via {@link Integer#numberOfLeadingZeros(int)} table lookup
 * and adds a single-byte fast path to {@code readVarLong()}.
 */
@Mixin(PacketByteBuf.class)
public abstract class PacketByteBufM extends ByteBuf {

    @Unique private static final int[] LOMKA_VARINT_EXACT_BYTE_LENGTHS = new int[33];

    static {
        for (int i = 0; i <= 32; ++i) {
            LOMKA_VARINT_EXACT_BYTE_LENGTHS[i] = (int) Math.ceil((31.0D - (i - 1)) / 7.0D);
        }
        LOMKA_VARINT_EXACT_BYTE_LENGTHS[32] = 1;
    }

    /**
     * @author Starlev
     * @reason Replaces the 5-iteration VarInt byte-size loop with an O(1) leading-zero table lookup.
     */
    @Overwrite
    public static int getVarIntSizeBytes(int value) {
        return LOMKA_VARINT_EXACT_BYTE_LENGTHS[Integer.numberOfLeadingZeros(value)];
    }

//$ if >=1.8
    /**
     * @author Starlev
     * @reason Fast-paths single-byte VarLongs without entering the continuation loop.
     */
    @Overwrite
    public long readVarLong() {
        byte b = this.readByte();
        if ((b & 128) == 0) {
            return b;
        }
        long result = b & 127L;
        int shift = 7;
        while (true) {
            b = this.readByte();
            result |= (long) (b & 127) << shift;
            shift += 7;
            if (shift > 70) {
                throw new RuntimeException("VarLong too big");
            }
            if ((b & 128) == 0) {
                return result;
            }
        }
    }
//$ end
}

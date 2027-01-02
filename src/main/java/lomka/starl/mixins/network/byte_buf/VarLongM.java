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
import net.minecraft.network.VarLong;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(value = VarLong.class, priority = 999)
public abstract class VarLongM {

    /**
     * @author Starlev
     * @reason Peels the single-byte case and computes multi-byte lengths without a loop.
     */
    @Overwrite
    public static int getByteSize(long i) {
        if ((i & -128L) == 0L) {
            return 1;
        }
        return (5184 - 73 * Long.numberOfLeadingZeros(i)) >>> 9;
    }

    /**
     * @author Starlev
     * @reason Uses a single readByte call site with direct shift accumulation and sign-bit exit to avoid multi-call inlining regressions on direct buffers.
     */
    @Overwrite
    public static long read(ByteBuf bytebuf) {
        long l = 0L;
        int shift = 0;
        while (true) {
            byte b = bytebuf.readByte();
            l |= (long) (b & 0x7FL) << shift;
            if (b >= 0) {
                return l;
            }
            shift += 7;
            if (shift > 63) {
                bytebuf.readByte();
                throw new RuntimeException("VarLong too big");
            }
        }
    }

    /**
     * @author Starlev
     * @reason Peels the 1-byte fast path while preserving vanilla's loop for multi-byte writes.
     */
    @Overwrite
    public static ByteBuf write(ByteBuf bytebuf, long i) {
        if ((i & ~0x7FL) == 0L) {
            bytebuf.writeByte((int) i);
            return bytebuf;
        }
        while ((i & -128L) != 0L) {
            bytebuf.writeByte((int) (i & 127L) | 128);
            i >>>= 7;
        }
        bytebuf.writeByte((int) i);
        return bytebuf;
    }
}

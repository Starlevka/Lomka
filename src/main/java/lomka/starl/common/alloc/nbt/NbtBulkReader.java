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

package lomka.starl.common.alloc.nbt;

import java.io.DataInput;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.LongBuffer;

/** Block-buffered DataInputStream readers for NBT int[] and long[] tags with thread-local scratch buffers. */
public final class NbtBulkReader {

    private static final int BLOCK_BYTES = 8192;
    private static final int INT_BLOCK = BLOCK_BYTES >> 2;
    private static final int LONG_BLOCK = BLOCK_BYTES >> 3;
    // Measured crossover on FastBufferedInputStream (JDK 25 & 8): >=16 elements beats readInt/readLong loops.
    private static final int MIN_BULK_ELEMENTS = 16;

    private static final ThreadLocal<Scratch> SCRATCH = ThreadLocal.withInitial(Scratch::new);

    private static final class Scratch {
        final byte[] bytes = new byte[BLOCK_BYTES];
        final ByteBuffer byteBuf = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN);
        final IntBuffer intBuf = byteBuf.asIntBuffer();
        final LongBuffer longBuf = byteBuf.asLongBuffer();
    }

    private NbtBulkReader() {}

    public static int[] readInts(DataInput input, int count) throws IOException {
        int[] result = new int[count];
        if (count < MIN_BULK_ELEMENTS || !(input instanceof DataInputStream)) {
            for (int i = 0; i < count; i++) {
                result[i] = input.readInt();
            }
            return result;
        }

        Scratch s = SCRATCH.get();
        int done = 0;
        while (done < count) {
            int block = Math.min(INT_BLOCK, count - done);
            input.readFully(s.bytes, 0, block << 2);
            ((Buffer) s.intBuf).position(0);
            s.intBuf.get(result, done, block);
            done += block;
        }
        return result;
    }

    public static long[] readLongs(DataInput input, int count) throws IOException {
        long[] result = new long[count];
        if (count < MIN_BULK_ELEMENTS || !(input instanceof DataInputStream)) {
            for (int i = 0; i < count; i++) {
                result[i] = input.readLong();
            }
            return result;
        }

        Scratch s = SCRATCH.get();
        int done = 0;
        while (done < count) {
            int block = Math.min(LONG_BLOCK, count - done);
            input.readFully(s.bytes, 0, block << 3);
            ((Buffer) s.longBuf).position(0);
            s.longBuf.get(result, done, block);
            done += block;
        }
        return result;
    }
}

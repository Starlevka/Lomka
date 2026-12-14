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
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Block-buffered DataInputStream readers for NBT int[] and long[] tags. */
public final class NbtBulkReader {

    private static final int INT_BLOCK = 2048;
    private static final int LONG_BLOCK = 1024;

    private NbtBulkReader() {}

    public static int[] readInts(DataInput input, int count) throws IOException {
        int[] result = new int[count];
        if (!(input instanceof DataInputStream)) {
            for (int i = 0; i < count; i++) {
                result[i] = input.readInt();
            }
            return result;
        }

        byte[] scratch = new byte[Math.min(count, INT_BLOCK) * 4];
        ByteBuffer buffer = ByteBuffer.wrap(scratch).order(ByteOrder.BIG_ENDIAN);
        int done = 0;
        while (done < count) {
            int block = Math.min(INT_BLOCK, count - done);
            input.readFully(scratch, 0, block * 4);
            buffer.clear();
            for (int i = 0; i < block; i++) {
                result[done + i] = buffer.getInt();
            }
            done += block;
        }
        return result;
    }

    public static long[] readLongs(DataInput input, int count) throws IOException {
        long[] result = new long[count];
        if (!(input instanceof DataInputStream)) {
            for (int i = 0; i < count; i++) {
                result[i] = input.readLong();
            }
            return result;
        }

        byte[] scratch = new byte[Math.min(count, LONG_BLOCK) * 8];
        ByteBuffer buffer = ByteBuffer.wrap(scratch).order(ByteOrder.BIG_ENDIAN);
        int done = 0;
        while (done < count) {
            int block = Math.min(LONG_BLOCK, count - done);
            input.readFully(scratch, 0, block * 8);
            buffer.clear();
            for (int i = 0; i < block; i++) {
                result[done + i] = buffer.getLong();
            }
            done += block;
        }
        return result;
    }
}

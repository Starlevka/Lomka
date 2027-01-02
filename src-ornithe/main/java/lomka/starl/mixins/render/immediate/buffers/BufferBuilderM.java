//$ if >=1.8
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

import java.nio.ByteOrder;
import java.nio.IntBuffer;
import net.minecraft.client.render.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BufferBuilder.class)
public abstract class BufferBuilderM {

    @Unique
    private static final boolean LOMKA$LITTLE_ENDIAN = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;

    @Shadow private IntBuffer intBuffer;
    @Shadow private boolean uncolored;
    @Shadow private int getColorIndex(int vertexIndex) { throw new AssertionError(); }

    /**
     * @author Starlev
     * @reason Uses cached host endianness and unsigned shifts instead of calling ByteOrder.nativeOrder() per vertex.
     */
    @Overwrite
    public void multiplyColor(float red, float green, float blue, int vertexIndex) {
        int i = this.getColorIndex(vertexIndex);
        int j = -1;
        if (!this.uncolored) {
            j = this.intBuffer.get(i);
            if (LOMKA$LITTLE_ENDIAN) {
                int r = (int) ((float) (j & 255) * red);
                int g = (int) ((float) ((j >>> 8) & 255) * green);
                int b = (int) ((float) ((j >>> 16) & 255) * blue);
                j = (j & 0xFF000000) | (b << 16) | (g << 8) | r;
            } else {
                int r = (int) ((float) (j >>> 24) * red);
                int g = (int) ((float) ((j >>> 16) & 255) * green);
                int b = (int) ((float) ((j >>> 8) & 255) * blue);
                j = (j & 255) | (r << 24) | (g << 16) | (b << 8);
            }
        }
        this.intBuffer.put(i, j);
    }

    //$ if >=1.12
    /**
     * @author Starlev
     * @reason Packs RGB with forced 0xFF alpha using reverseBytes instead of shift-mask chains and ByteOrder.nativeOrder().
     */
    @Overwrite
    private void setColor(int color, int vertexIndex) {
        int idx = this.getColorIndex(vertexIndex);
        int packed = LOMKA$LITTLE_ENDIAN
                ? (0xFF000000 | Integer.reverseBytes(color << 8))
                : ((color << 8) | 0xFF);
        this.intBuffer.put(idx, packed);
    }

    /**
     * @author Starlev
     * @reason Uses cached host endianness instead of calling ByteOrder.nativeOrder() per vertex.
     */
    @Overwrite
    private void setColor(int index, int red, int green, int blue) {
        if (LOMKA$LITTLE_ENDIAN) {
            this.intBuffer.put(index, 0xFF000000 | blue << 16 | green << 8 | red);
        } else {
            this.intBuffer.put(index, red << 24 | green << 16 | blue << 8 | 0xFF);
        }
    }
    //$ else
    /**
     * @author Starlev
     * @reason Packs ARGB to host ABGR/RGBA via reverseBytes + rotate instead of shift-mask chains and ByteOrder.nativeOrder().
     */
    @Overwrite
    private void setColor(int color, int vertexIndex) {
        int idx = this.getColorIndex(vertexIndex);
        int packed = LOMKA$LITTLE_ENDIAN
                ? Integer.rotateRight(Integer.reverseBytes(color), 8)
                : Integer.rotateLeft(color, 8);
        this.intBuffer.put(idx, packed);
    }

    /**
     * @author Starlev
     * @reason Uses cached host endianness instead of calling ByteOrder.nativeOrder() per vertex.
     */
    @Overwrite
    private void setColor(int index, int red, int green, int blue, int alpha) {
        if (LOMKA$LITTLE_ENDIAN) {
            this.intBuffer.put(index, alpha << 24 | blue << 16 | green << 8 | red);
        } else {
            this.intBuffer.put(index, red << 24 | green << 16 | blue << 8 | alpha);
        }
    }
    //$ end
}
//$ end

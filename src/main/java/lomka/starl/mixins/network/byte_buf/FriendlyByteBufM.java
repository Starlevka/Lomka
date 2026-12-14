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

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
//? if >=1.21 {
import net.minecraft.network.codec.StreamEncoder;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(FriendlyByteBuf.class)
public abstract class FriendlyByteBufM {

    @Shadow public abstract int readVarInt();
    @Shadow public abstract FriendlyByteBuf writeVarInt(int i);
    //? if >=1.21 {
    @Shadow public abstract FriendlyByteBuf writeByte(int i);
    //?}
    @Shadow public abstract byte readByte();

    //? if <26.3 {
    /**
     * @author Starlev
     * @reason Avoids Iterator allocation for List+RandomAccess collections (the common case: ArrayList-backed item/entity lists.
     */
    @Overwrite
    //? if >=1.21 {
    public <T> void writeCollection(Collection<T> collection, StreamEncoder<? super FriendlyByteBuf, T> streamencoder) {
    //?} else {
    /*public <T> void writeCollection(Collection<T> collection, FriendlyByteBuf.Writer<T> streamencoder) {*/
    //?}
        this.writeVarInt(collection.size());
        if (collection instanceof List && collection instanceof java.util.RandomAccess) {
            List<?> list = (List<?>) collection;
            int size = list.size();
            for (int i = 0; i < size; ++i) {
                @SuppressWarnings("unchecked")
                T element = (T) list.get(i);
                //? if >=1.21 {
                streamencoder.encode((FriendlyByteBuf) (Object) this, element);
                //?} else {
                /*streamencoder.accept((FriendlyByteBuf) (Object) this, element);*/
                //?}
            }
        } else {
            for (T object : collection) {
                //? if >=1.21 {
                streamencoder.encode((FriendlyByteBuf) (Object) this, object);
                //?} else {
                /*streamencoder.accept((FriendlyByteBuf) (Object) this, object);*/
                //?}
            }
        }
    }
    //?}

    //? if >=1.19.3 {
    /**
     * @author Starlev
     * @reason Packs sparse EnumSet elements directly into a long without BitSet allocations.
     */
    @Overwrite
    public <E extends Enum<E>> void writeEnumSet(EnumSet<E> enumset, Class<E> oclass) {
        int len = oclass.getEnumConstants().length;
        int byteCount = (len + 7) >> 3;
        if (len <= 64) {
            long bits = 0L;
            for (E e : enumset) {
                bits |= 1L << e.ordinal();
            }
            for (int i = 0; i < byteCount; ++i) {
                //? if >=1.21 {
                this.writeByte((int) (bits >>> (i << 3)) & 255);
                //?} else {
                /*((io.netty.buffer.ByteBuf) (Object) this).writeByte((int) (bits >>> (i << 3)) & 255);*/
                //?}
            }
            return;
        }
        byte[] out = new byte[byteCount];
        for (E e : enumset) {
            int ord = e.ordinal();
            out[ord >> 3] |= (byte) (1 << (ord & 7));
        }
        for (int i = 0; i < byteCount; ++i) {
            //? if >=1.21 {
            this.writeByte(out[i] & 255);
            //?} else {
            /*((io.netty.buffer.ByteBuf) (Object) this).writeByte(out[i] & 255);*/
            //?}
        }
    }

    /**
     * @author Starlev
     * @reason Sparse-aware unpack: iterate only set bits via trailingZeros instead of all 8 per byte.
     */
    @Overwrite
    public <E extends Enum<E>> EnumSet<E> readEnumSet(Class<E> oclass) {
        E[] aenum = oclass.getEnumConstants();
        int len = aenum.length;
        int byteCount = (len + 7) >> 3;
        EnumSet<E> enumset = EnumSet.noneOf(oclass);
        for (int i = 0; i < byteCount; ++i) {
            int b = this.readByte() & 255;
            int start = i << 3;
            while (b != 0) {
                int bit = Integer.numberOfTrailingZeros(b);
                int ord = start + bit;
                if (ord < len) enumset.add(aenum[ord]);
                b &= b - 1;
            }
        }
        return enumset;
    }
    //?}

    //? if <26.3 {
    /**
     * @author Starlev
     * @reason Pre-sizes the backing array to the declared element count to avoid geometric-growth reallocations.
     */
    @Overwrite
    public IntList readIntIdList() {
        int i = this.readVarInt();
        IntArrayList intarraylist = new IntArrayList(Math.max(0, Math.min(i, 1 << 16)));
        for (int j = 0; j < i; ++j) {
            intarraylist.add(this.readVarInt());
        }
        return intarraylist;
    }

    /**
     * @author Starlev
     * @reason Indexed getInt(i) instead of forEach(this::writeVarInt).
     */
    @Overwrite
    public void writeIntIdList(IntList intlist) {
        int size = intlist.size();
        this.writeVarInt(size);
        for (int i = 0; i < size; ++i) {
            this.writeVarInt(intlist.getInt(i));
        }
    }
    //?}

    //? if <1.21 {
    /*@Overwrite
    public static int getVarLongSize(long i) {
        if ((i & -128L) == 0L) {
            return 1;
        }
        return (5184 - 73 * Long.numberOfLeadingZeros(i)) >>> 9;
    }

    @Overwrite
    public long readVarLong() {
        byte b0 = this.readByte();
        if (b0 >= 0) {
            return b0;
        }
        byte b1 = this.readByte();
        long l = (b0 & 0x7FL) | ((long) (b1 & 0x7F) << 7);
        if (b1 >= 0) {
            return l;
        }
        for (int shift = 14; shift <= 63; shift += 7) {
            byte b = this.readByte();
            l |= (long) (b & 0x7F) << shift;
            if (b >= 0) {
                return l;
            }
        }
        this.readByte();
        throw new RuntimeException("VarLong too big");
    }
    *///?}
}

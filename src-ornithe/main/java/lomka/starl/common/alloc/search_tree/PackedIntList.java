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

//$ if >=1.12
package lomka.starl.common.alloc.search_tree;

import it.unimi.dsi.fastutil.chars.CharArrayList;
import it.unimi.dsi.fastutil.chars.CharList;
import it.unimi.dsi.fastutil.ints.AbstractIntList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;

/**
 * An int list view over a char backed list, so a long lived index keeps two bytes per
 * element instead of four. A value that does not fit into a char promotes the view to a
 * plain int list, so the view never truncates data: the promotion copies the values that
 * are already stored and the list continues to behave like an int list.
 */
public class PackedIntList extends AbstractIntList {

    private CharList chars;
    private IntList ints;

    public PackedIntList() {
        this(new CharArrayList());
    }

    public PackedIntList(CharList chars) {
        this.chars = chars;
        this.ints  = null;
    }

    /**
     * Creates an empty list of the same kind as the given one, so a permutation of a
     * packed list stays packed and a permutation of a plain list stays plain.
     */
    public static IntList like(IntList source) {
        if (source instanceof AdaptiveIntList) {
            return new AdaptiveIntList();
        }
        if (source instanceof PackedIntList) {
            return ((PackedIntList) source).createEmpty();
        }
        return new IntArrayList(source.size());
    }

    /** Trims owned primitive buffers without replacing the list or touching custom lists. */
    public static void trim(IntList source) {
        if (source instanceof AdaptiveIntList) {
            ((AdaptiveIntList) source).trim();
        } else if (source instanceof PackedIntList) {
            PackedIntList packed = (PackedIntList) source;
            if (packed.chars != null && packed.chars.getClass() == CharArrayList.class) {
                ((CharArrayList) packed.chars).trim();
            } else if (packed.ints != null && packed.ints.getClass() == IntArrayList.class) {
                ((IntArrayList) packed.ints).trim();
            }
        } else if (source.getClass() == IntArrayList.class) {
            ((IntArrayList) source).trim();
        }
    }

    protected PackedIntList createEmpty() {
        return new PackedIntList();
    }

    /** Whether the value can be stored in the packed representation. */
    protected boolean fits(int value) {
        return value >= 0 && value <= 0xFFFF;
    }

    /** Converts a stored value into its packed form. */
    protected char encode(int value) {
        return (char) value;
    }

    /** Converts a packed value back into the int it stands for. */
    protected int decode(char value) {
        return value;
    }

    private void promote() {
        CharList packed = this.chars;
        IntList unpacked = new IntArrayList(packed.size());
        for (int i = 0, size = packed.size(); i < size; i++) {
            unpacked.add(this.decode(packed.getChar(i)));
        }
        this.chars = null;
        this.ints  = unpacked;
    }

    @Override
    public int getInt(int index) {
        CharList packed = this.chars;
        return packed != null ? this.decode(packed.getChar(index)) : this.ints.getInt(index);
    }

    @Override
    public int size() {
        CharList packed = this.chars;
        return packed != null ? packed.size() : this.ints.size();
    }

    @Override
    public void size(int size) {
        CharList packed = this.chars;
        // IntList growth appends zeroes, which a specialized encoding may not represent.
        if (packed != null && size > packed.size() && !this.fits(0)) {
            this.promote();
            packed = null;
        }
        if (packed != null) {
            packed.size(size);
        } else {
            this.ints.size(size);
        }
    }

    @Override
    public boolean add(int value) {
        CharList packed = this.chars;
        if (packed == null) {
            return this.ints.add(value);
        }
        if (!this.fits(value)) {
            this.promote();
            return this.ints.add(value);
        }
        return packed.add(this.encode(value));
    }

    @Override
    public void add(int index, int value) {
        CharList packed = this.chars;
        if (packed == null) {
            this.ints.add(index, value);
            return;
        }
        if (!this.fits(value)) {
            this.promote();
            this.ints.add(index, value);
            return;
        }
        packed.add(index, this.encode(value));
    }

    @Override
    public int set(int index, int value) {
        CharList packed = this.chars;
        if (packed == null) {
            return this.ints.set(index, value);
        }
        if (!this.fits(value)) {
            this.promote();
            return this.ints.set(index, value);
        }
        return this.decode(packed.set(index, this.encode(value)));
    }

    @Override
    public int removeInt(int index) {
        CharList packed = this.chars;
        if (packed == null) {
            return this.ints.removeInt(index);
        }
        return this.decode(packed.removeChar(index));
    }

    @Override
    public int indexOf(int value) {
        CharList packed = this.chars;
        if (packed == null) {
            return this.ints.indexOf(value);
        }
        if (!this.fits(value)) {
            return -1;
        }
        return packed.indexOf(this.encode(value));
    }

    @Override
    public int lastIndexOf(int value) {
        CharList packed = this.chars;
        if (packed == null) {
            return this.ints.lastIndexOf(value);
        }
        if (!this.fits(value)) {
            return -1;
        }
        return packed.lastIndexOf(this.encode(value));
    }

    @Override
    public boolean rem(int value) {
        CharList packed = this.chars;
        if (packed == null) {
            return this.ints.rem(value);
        }
        if (!this.fits(value)) {
            return false;
        }
        return packed.rem(this.encode(value));
    }

    @Override
    public void clear() {
        CharList packed = this.chars;
        if (packed != null) {
            packed.clear();
        } else {
            this.ints.clear();
        }
    }

    @Override
    public void removeElements(int from, int to) {
        CharList packed = this.chars;
        if (packed != null) {
            packed.removeElements(from, to);
        } else {
            this.ints.removeElements(from, to);
        }
    }

    @Override
    public int[] toIntArray() {
        CharList packed = this.chars;
        if (packed == null) {
            return this.ints.toIntArray();
        }
        int size = packed.size();
        int[] values = new int[size];
        for (int i = 0; i < size; i++) {
            values[i] = this.decode(packed.getChar(i));
        }
        return values;
    }
}
//$ end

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

import it.unimi.dsi.fastutil.ints.AbstractIntList;
import it.unimi.dsi.fastutil.ints.IntCollection;
import java.util.Arrays;
import java.util.Collection;

/**
 * An int list that starts with unsigned bytes and widens to chars or ints as needed.
 * Promotion preserves existing entries; clearing or trimming never narrows the list.
 */
public final class AdaptiveIntList extends AbstractIntList {

    private static final byte[] EMPTY = new byte[0];

    private byte[] bytes = EMPTY;
    private char[] chars;
    private int[] ints;
    private int length;

    private int capacity() {
        return this.bytes != null ? this.bytes.length : this.chars != null ? this.chars.length : this.ints.length;
    }

    private void grow(int required) {
        int old = this.capacity();
        if (required <= old) {
            return;
        }
        int next = Math.max(required, old == 0 ? 10 : old + (old >> 1));
        if (next < 0) {
            next = Integer.MAX_VALUE - 8;
        }
        if (this.bytes != null) {
            this.bytes = Arrays.copyOf(this.bytes, next);
        } else if (this.chars != null) {
            this.chars = Arrays.copyOf(this.chars, next);
        } else {
            this.ints = Arrays.copyOf(this.ints, next);
        }
    }

    private void fit(int value) {
        if (this.bytes != null && (value < 0 || value > 0xFF)) {
            if (value >= 0 && value <= 0xFFFF) {
                this.chars = new char[this.bytes.length];
                for (int i = 0; i < this.length; i++) {
                    this.chars[i] = (char) (this.bytes[i] & 0xFF);
                }
            } else {
                this.ints = new int[this.bytes.length];
                for (int i = 0; i < this.length; i++) {
                    this.ints[i] = this.bytes[i] & 0xFF;
                }
            }
            this.bytes = null;
        } else if (this.chars != null && (value < 0 || value > 0xFFFF)) {
            this.ints = new int[this.chars.length];
            for (int i = 0; i < this.length; i++) {
                this.ints[i] = this.chars[i];
            }
            this.chars = null;
        }
    }

    private void write(int index, int value) {
        if (this.bytes != null) {
            this.bytes[index] = (byte) value;
        } else if (this.chars != null) {
            this.chars[index] = (char) value;
        } else {
            this.ints[index] = value;
        }
    }

    @Override
    public int size() {
        return this.length;
    }

    @Override
    public int getInt(int index) {
        this.ensureRestrictedIndex(index);
        return this.bytes != null ? this.bytes[index] & 0xFF : this.chars != null ? this.chars[index] : this.ints[index];
    }

    @Override
    public boolean add(int value) {
        this.fit(value);
        this.grow(this.length + 1);
        this.write(this.length++, value);
        return true;
    }

    @Override
    public void add(int index, int value) {
        this.ensureIndex(index);
        this.fit(value);
        this.grow(this.length + 1);
        if (this.bytes != null) {
            System.arraycopy(this.bytes, index, this.bytes, index + 1, this.length - index);
        } else if (this.chars != null) {
            System.arraycopy(this.chars, index, this.chars, index + 1, this.length - index);
        } else {
            System.arraycopy(this.ints, index, this.ints, index + 1, this.length - index);
        }
        this.write(index, value);
        this.length++;
    }

    @Override
    public int set(int index, int value) {
        int old = this.getInt(index);
        this.fit(value);
        this.write(index, value);
        return old;
    }

    @Override
    public int removeInt(int index) {
        int old = this.getInt(index);
        this.removeElements(index, index + 1);
        return old;
    }

    @Override
    public void removeElements(int from, int to) {
        this.ensureIndex(from);
        this.ensureIndex(to);
        if (from > to) {
            throw new IllegalArgumentException();
        }
        if (this.bytes != null) {
            System.arraycopy(this.bytes, to, this.bytes, from, this.length - to);
        } else if (this.chars != null) {
            System.arraycopy(this.chars, to, this.chars, from, this.length - to);
        } else {
            System.arraycopy(this.ints, to, this.ints, from, this.length - to);
        }
        this.length -= to - from;
    }

    @Override
    public void size(int size) {
        if (size < 0) {
            throw new IllegalArgumentException();
        }
        this.grow(size);
        if (size > this.length) {
            if (this.bytes != null) {
                Arrays.fill(this.bytes, this.length, size, (byte) 0);
            } else if (this.chars != null) {
                Arrays.fill(this.chars, this.length, size, (char) 0);
            } else {
                Arrays.fill(this.ints, this.length, size, 0);
            }
        }
        this.length = size;
    }

    @Override
    public void clear() {
        this.length = 0;
    }

    @Override
    public boolean removeAll(IntCollection values) {
        int old = this.length;
        int out = 0;
        for (int i = 0; i < old; i++) {
            int value = this.getInt(i);
            if (!values.contains(value)) {
                this.write(out++, value);
            }
        }
        this.length = out;
        return out != old;
    }

    @Override
    public boolean removeAll(Collection<?> values) {
        int old = this.length;
        int out = 0;
        for (int i = 0; i < old; i++) {
            int value = this.getInt(i);
            if (!values.contains(Integer.valueOf(value))) {
                this.write(out++, value);
            }
        }
        this.length = out;
        return out != old;
    }

    @Override
    public int[] toIntArray() {
        int[] result = new int[this.length];
        for (int i = 0; i < this.length; i++) {
            result[i] = this.getInt(i);
        }
        return result;
    }

    /** Removes unused capacity while keeping this list and its representation. */
    public void trim() {
        if (this.capacity() == this.length) {
            return;
        }
        if (this.bytes != null) {
            this.bytes = this.length == 0 ? EMPTY : Arrays.copyOf(this.bytes, this.length);
        } else if (this.chars != null) {
            this.chars = Arrays.copyOf(this.chars, this.length);
        } else {
            this.ints = Arrays.copyOf(this.ints, this.length);
        }
    }
}
//$ end

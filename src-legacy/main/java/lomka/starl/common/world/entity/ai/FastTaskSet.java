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

package lomka.starl.common.world.entity.ai;

import java.util.AbstractSet;
import java.util.Arrays;
import java.util.Iterator;
import java.util.NoSuchElementException;

/** Insertion-ordered array-backed Set for mob active AI tasks (zero-iterator scanning). */
public final class FastTaskSet<E> extends AbstractSet<E> {

    private Object[] elements = new Object[4];
    private int size;

    public Object[] backing() {
        return this.elements;
    }

    public int fastSize() {
        return this.size;
    }

    @Override
    public int size() {
        return this.size;
    }

    @Override
    public boolean isEmpty() {
        return this.size == 0;
    }

    public int indexOf(Object o) {
        if (o == null) {
            return -1;
        }
        Object[] arr = this.elements;
        int n = this.size;
        for (int i = 0; i < n; i++) {
            Object cur = arr[i];
            if (cur == o || cur.equals(o)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean contains(Object o) {
        return this.indexOf(o) >= 0;
    }

    @Override
    public boolean add(E e) {
        if (e == null || this.indexOf(e) >= 0) {
            return false;
        }
        int n = this.size;
        Object[] arr = this.elements;
        if (n == arr.length) {
            arr = Arrays.copyOf(arr, n << 1);
            this.elements = arr;
        }
        arr[n] = e;
        this.size = n + 1;
        return true;
    }

    public void removeAt(int index) {
        int newSize = this.size - 1;
        int moved = newSize - index;
        if (moved > 0) {
            System.arraycopy(this.elements, index + 1, this.elements, index, moved);
        }
        this.elements[newSize] = null;
        this.size = newSize;
    }

    @Override
    public boolean remove(Object o) {
        int idx = this.indexOf(o);
        if (idx < 0) {
            return false;
        }
        this.removeAt(idx);
        return true;
    }

    @Override
    public void clear() {
        Arrays.fill(this.elements, 0, this.size, null);
        this.size = 0;
    }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<E>() {
            private int cursor;
            private int lastRet = -1;

            @Override
            public boolean hasNext() {
                return this.cursor < FastTaskSet.this.size;
            }

            @Override
            @SuppressWarnings("unchecked")
            public E next() {
                if (this.cursor >= FastTaskSet.this.size) {
                    throw new NoSuchElementException();
                }
                this.lastRet = this.cursor++;
                return (E) FastTaskSet.this.elements[this.lastRet];
            }

            @Override
            public void remove() {
                if (this.lastRet < 0) {
                    throw new IllegalStateException();
                }
                FastTaskSet.this.removeAt(this.lastRet);
                this.cursor = this.lastRet;
                this.lastRet = -1;
            }
        };
    }
}

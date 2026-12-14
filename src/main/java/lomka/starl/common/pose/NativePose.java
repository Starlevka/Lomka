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

/*
 * Arithmetic adapted from JOML Matrix3f, Copyright (c) 2015-2026 JOML.
 * JOML is MIT-licensed; the notice is shipped in META-INF/licenses/JOML.txt.
 */

package lomka.starl.common.pose;

import java.io.ObjectStreamException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Spliterator;
import java.util.function.Consumer;
import java.util.function.Predicate;
//? if >=1.19 {
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionfc;
//? }
//? if >=1.21 {
import org.joml.Math;
import org.joml.Matrix4fc;
//? }

/**
 * Pose-stack helpers: indexed deque storage, fast axis-aligned quaternion rotation,
 * and allocation-free normal-matrix operations.
 */
public final class NativePose {

    private NativePose() {}

    //? if >=1.21 {
    /** Matches out.set(m).invert().transpose(), including the determinant expansion. */
    public static Matrix3f normal(Matrix4f m, Matrix3f out) {
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02();
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22();

        float a = Math.fma(m00, m11, -m01 * m10);
        float b = Math.fma(m02, m10, -m00 * m12);
        float c = Math.fma(m01, m12, -m02 * m11);

        float determinant = Math.fma(a, m22, Math.fma(b, m21, c * m20));
        float inverseDeterminant = 1.0F / determinant;

        // Store the inverse directly in transposed order.
        return out.set(
            Math.fma(m11, m22, -m21 * m12) * inverseDeterminant,
            Math.fma(m20, m12, -m10 * m22) * inverseDeterminant,
            Math.fma(m10, m21, -m20 * m11) * inverseDeterminant,
            Math.fma(m21, m02, -m01 * m22) * inverseDeterminant,
            Math.fma(m00, m22, -m20 * m02) * inverseDeterminant,
            Math.fma(m20, m01, -m00 * m21) * inverseDeterminant,

            c * inverseDeterminant,
            b * inverseDeterminant,
            a * inverseDeterminant
        );
    }

    /** Matches normal.mul(new Matrix3f(right)) without the temporary matrix. */
    public static Matrix3f multiplyNormal(Matrix3f normal, Matrix4fc right) {

        float r00 = right.m00(), r01 = right.m01(), r02 = right.m02();
        float r10 = right.m10(), r11 = right.m11(), r12 = right.m12();
        float r20 = right.m20(), r21 = right.m21(), r22 = right.m22();

        float n00 = normal.m00(), n01 = normal.m01(), n02 = normal.m02();
        float n10 = normal.m10(), n11 = normal.m11(), n12 = normal.m12();
        float n20 = normal.m20(), n21 = normal.m21(), n22 = normal.m22();

        float v00 = Math.fma(n00, r00, Math.fma(n10, r01, n20 * r02));
        float v01 = Math.fma(n01, r00, Math.fma(n11, r01, n21 * r02));
        float v02 = Math.fma(n02, r00, Math.fma(n12, r01, n22 * r02));
        float v10 = Math.fma(n00, r10, Math.fma(n10, r11, n20 * r12));
        float v11 = Math.fma(n01, r10, Math.fma(n11, r11, n21 * r12));
        float v12 = Math.fma(n02, r10, Math.fma(n12, r11, n22 * r12));
        float v20 = Math.fma(n00, r20, Math.fma(n10, r21, n20 * r22));
        float v21 = Math.fma(n01, r20, Math.fma(n11, r21, n21 * r22));
        float v22 = Math.fma(n02, r20, Math.fma(n12, r21, n22 * r22));

        return normal.set(v00, v01, v02, v10, v11, v12, v20, v21, v22);
    }
    //? }

    //? if >=1.19 {
    public static void mulPose(Matrix4f pose, Matrix3f normal, Quaternionfc q) {
        float x = q.x();
        float y = q.y();
        float z = q.z();
        float w = q.w();

        if (x * x + y * y + z * z + w * w != 1.0F) {
            pose.rotate(q);
            normal.rotate(q);
            return;
        }

        if (y == 0.0F && z == 0.0F) {
            float s = 2.0F * x * w;
            float c = w * w - x * x;
            rotateX(pose, normal, s, c);
        } else if (x == 0.0F && z == 0.0F) {
            float s = 2.0F * y * w;
            float c = w * w - y * y;
            rotateY(pose, normal, s, c);
        } else if (x == 0.0F && y == 0.0F) {
            float s = 2.0F * z * w;
            float c = w * w - z * z;
            rotateZ(pose, normal, s, c);
        } else {
            pose.rotate(q);
            normal.rotate(q);
        }
    }

    private static void rotateX(Matrix4f m, Matrix3f n, float s, float c) {
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12(), m13 = m.m13();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22(), m23 = m.m23();

        m.m10(m10 * c + m20 * s);
        m.m11(m11 * c + m21 * s);
        m.m12(m12 * c + m22 * s);
        m.m13(m13 * c + m23 * s);
        m.m20(m10 * -s + m20 * c);
        m.m21(m11 * -s + m21 * c);
        m.m22(m12 * -s + m22 * c);
        m.m23(m13 * -s + m23 * c);

        float n10 = n.m10, n11 = n.m11, n12 = n.m12;
        float n20 = n.m20, n21 = n.m21, n22 = n.m22;
        n.m10 = n10 * c + n20 * s;
        n.m11 = n11 * c + n21 * s;
        n.m12 = n12 * c + n22 * s;
        n.m20 = n10 * -s + n20 * c;
        n.m21 = n11 * -s + n21 * c;
        n.m22 = n12 * -s + n22 * c;
    }

    private static void rotateY(Matrix4f m, Matrix3f n, float s, float c) {
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02(), m03 = m.m03();
        float m20 = m.m20(), m21 = m.m21(), m22 = m.m22(), m23 = m.m23();

        m.m00(m00 * c - m20 * s);
        m.m01(m01 * c - m21 * s);
        m.m02(m02 * c - m22 * s);
        m.m03(m03 * c - m23 * s);
        m.m20(m00 * s + m20 * c);
        m.m21(m01 * s + m21 * c);
        m.m22(m02 * s + m22 * c);
        m.m23(m03 * s + m23 * c);

        float n00 = n.m00, n01 = n.m01, n02 = n.m02;
        float n20 = n.m20, n21 = n.m21, n22 = n.m22;
        n.m00 = n00 * c - n20 * s;
        n.m01 = n01 * c - n21 * s;
        n.m02 = n02 * c - n22 * s;
        n.m20 = n00 * s + n20 * c;
        n.m21 = n01 * s + n21 * c;
        n.m22 = n02 * s + n22 * c;
    }

    private static void rotateZ(Matrix4f m, Matrix3f n, float s, float c) {
        float m00 = m.m00(), m01 = m.m01(), m02 = m.m02(), m03 = m.m03();
        float m10 = m.m10(), m11 = m.m11(), m12 = m.m12(), m13 = m.m13();

        m.m00(m00 * c + m10 * s);
        m.m01(m01 * c + m11 * s);
        m.m02(m02 * c + m12 * s);
        m.m03(m03 * c + m13 * s);
        m.m10(m00 * -s + m10 * c);
        m.m11(m01 * -s + m11 * c);
        m.m12(m02 * -s + m12 * c);
        m.m13(m03 * -s + m13 * c);

        float n00 = n.m00, n01 = n.m01, n02 = n.m02;
        float n10 = n.m10, n11 = n.m11, n12 = n.m12;
        n.m00 = n00 * c + n10 * s;
        n.m01 = n01 * c + n11 * s;
        n.m02 = n02 * c + n12 * s;
        n.m10 = n00 * -s + n10 * c;
        n.m11 = n01 * -s + n11 * c;
        n.m12 = n02 * -s + n12 * c;
    }
    //? }

    // Keeps ArrayDeque's type and its complete API for constructor callbacks and foreign accessors.
    // Stack-end operations use contiguous storage. Other operations migrate once to ArrayDeque.
    public static final class Deque<E> extends ArrayDeque<E> {

        private static final long serialVersionUID = 1L;
        private Object[] values = new Object[16];
        private int count;

        public Deque() {
            super(0);
        }

        private void useDeque() {
            Object[] entries = this.values;
            if (entries == null) return;
            this.values = null;
            for (int i = 0; i < this.count; i++) {
                @SuppressWarnings("unchecked") E entry = (E) entries[i];
                super.addLast(entry);
            }
            this.count = 0;
        }

        @Override
        public void addLast(E entry) {
            if (this.values == null) {
                super.addLast(entry);
                return;
            }
            Objects.requireNonNull(entry);
            if (this.count == this.values.length) {
                int capacity = this.values.length;
                if (capacity >= Integer.MAX_VALUE / 2) {
                    useDeque();
                    super.addLast(entry);
                    return;
                }
                this.values = Arrays.copyOf(this.values, capacity * 2);
            }
            this.values[this.count++] = entry;
        }

        @Override public boolean add(E entry) { addLast(entry); return true; }
        @Override public boolean offerLast(E entry) { addLast(entry); return true; }

        @Override
        @SuppressWarnings("unchecked")
        public E getLast() {
            if (this.values == null) return super.getLast();
            if (this.count == 0) throw new NoSuchElementException();
            return (E) this.values[this.count - 1];
        }

        @Override
        @SuppressWarnings("unchecked")
        public E removeLast() {
            if (this.values == null) return super.removeLast();
            if (this.count == 0) throw new NoSuchElementException();
            int index = --this.count;
            E entry = (E) this.values[index];
            this.values[index] = null;
            return entry;
        }

        @Override public E peekLast() {
            return this.values == null ? super.peekLast() : this.count == 0 ? null : getLast();
        }
        @Override public E pollLast() {
            return this.values == null ? super.pollLast() : this.count == 0 ? null : removeLast();
        }
        @Override public int size() { return this.values == null ? super.size() : this.count; }
        @Override public boolean isEmpty() { return this.values == null ? super.isEmpty() : this.count == 0; }

        // Return real ArrayDeque iterators/views so later mutations keep their normal behavior.
        @Override public void addFirst(E entry) { useDeque(); super.addFirst(entry); }
        @Override public boolean offerFirst(E entry) { useDeque(); return super.offerFirst(entry); }
        @Override public E removeFirst() { useDeque(); return super.removeFirst(); }
        @Override public E pollFirst() { useDeque(); return super.pollFirst(); }
        @Override public E getFirst() { useDeque(); return super.getFirst(); }
        @Override public E peekFirst() { useDeque(); return super.peekFirst(); }
        @Override public boolean offer(E entry) { useDeque(); return super.offer(entry); }
        @Override public E remove() { useDeque(); return super.remove(); }
        @Override public E poll() { useDeque(); return super.poll(); }
        @Override public E element() { useDeque(); return super.element(); }
        @Override public E peek() { useDeque(); return super.peek(); }
        @Override public void push(E entry) { useDeque(); super.push(entry); }
        @Override public E pop() { useDeque(); return super.pop(); }
        @Override public boolean removeFirstOccurrence(Object entry) { useDeque(); return super.removeFirstOccurrence(entry); }
        @Override public boolean removeLastOccurrence(Object entry) { useDeque(); return super.removeLastOccurrence(entry); }
        @Override public boolean remove(Object entry) { useDeque(); return super.remove(entry); }
        @Override public boolean contains(Object entry) { useDeque(); return super.contains(entry); }
        @Override public void clear() { useDeque(); super.clear(); }
        @Override public Iterator<E> iterator() { useDeque(); return super.iterator(); }
        @Override public Iterator<E> descendingIterator() { useDeque(); return super.descendingIterator(); }
        @Override public Object[] toArray() { useDeque(); return super.toArray(); }
        @Override public <T> T[] toArray(T[] array) { useDeque(); return super.toArray(array); }
        @Override public boolean addAll(Collection<? extends E> entries) { useDeque(); return super.addAll(entries); }
        @Override public boolean removeAll(Collection<?> entries) { useDeque(); return super.removeAll(entries); }
        @Override public boolean retainAll(Collection<?> entries) { useDeque(); return super.retainAll(entries); }
        @Override public void forEach(Consumer<? super E> action) { useDeque(); super.forEach(action); }
        @Override public boolean removeIf(Predicate<? super E> filter) { useDeque(); return super.removeIf(filter); }
        @Override public Spliterator<E> spliterator() { useDeque(); return super.spliterator(); }
        @Override public ArrayDeque<E> clone() { useDeque(); return super.clone(); }

        private Object writeReplace() throws ObjectStreamException {
            useDeque();
            return new ArrayDeque<E>(this);
        }
    }
}

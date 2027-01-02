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

package lomka.starl.mixins.bugfix.deque_remove;

import java.util.AbstractList;

import net.minecraft.util.ArrayListDeque;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ArrayListDeque.class)
public abstract class ArrayListDequeM<T> extends AbstractList<T> {

    @Shadow private Object[] contents;
    @Shadow private int head;
    @Shadow private int size;

    @Shadow
    private int getIndex(int i) {
        return 0;
    }

    /**
     * @author Starlev
     * @reason Wrap head with getIndex(1) instead of ++head on i == 0 to prevent head int overflow causing negative getIndex() results (ArrayIndexOutOfBoundsException).
     */
    @SuppressWarnings("unchecked")
    @Overwrite
    public T remove(int i) {
        if (i < 0 || i >= this.size) throw new IndexOutOfBoundsException(i);
        int j = this.getIndex(i);
        T obj = (T) this.contents[j];

        if (i == 0) {
            this.contents[j] = null;
            this.head = this.getIndex(1);
        } else if (i == this.size - 1) {
            this.contents[j] = null;
        } else if (i < (this.size - 1) >> 1) {
            for (int k = i; k > 0; --k) {
                this.contents[this.getIndex(k)] = this.contents[this.getIndex(k - 1)];
            }
            this.contents[this.head] = null;
            this.head = this.getIndex(1);
        } else {
            for (int k = i + 1; k < this.size; ++k) {
                this.contents[this.getIndex(k - 1)] = this.contents[this.getIndex(k)];
            }
            this.contents[this.getIndex(this.size - 1)] = null;
        }

        this.modCount++;
        --this.size;
        return obj;
    }
}

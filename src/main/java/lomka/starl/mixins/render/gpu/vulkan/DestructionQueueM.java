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

package lomka.starl.mixins.render.gpu.vulkan;

//? if >=26.3 {
import com.mojang.renderpearl.backend.vulkan.DestructionQueue;
//? } else {
/*import com.mojang.blaze3d.vulkan.DestructionQueue;
*///?}
import it.unimi.dsi.fastutil.objects.ObjectArrays;
import java.util.Arrays;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DestructionQueue.class)
public abstract class DestructionQueueM<T> {

    @Unique private static final int LOMKA$DEFAULT_CAPACITY = 16;
    @Unique private static final int LOMKA$MAX_RETAINED_CAPACITY = 4096;

    @Shadow @Final private DestructionQueue.Destroyer<T> destroyCallback;
    @Shadow private int currentDestructionQueueIndex;

    @Unique private Object[][] lomka$slots;
    @Unique private int[] lomka$sizes;
    @Unique private Object[] lomka$spare;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void lomka$initRawSlots(final int internalQueueCount, final DestructionQueue.Destroyer<T> destroyCallback, final CallbackInfo ci) {
        Object[][] slots = new Object[internalQueueCount][];
        for (int i = 0; i < internalQueueCount; ++i) {
            slots[i] = ObjectArrays.EMPTY_ARRAY;
        }
        this.lomka$slots = slots;
        this.lomka$sizes = new int[internalQueueCount];
        this.lomka$spare = ObjectArrays.EMPTY_ARRAY;
    }

    /**
     * @author Starlev
     * @reason Stores queued items in raw per-slot Object[] arrays to avoid ReferenceArrayList overhead and allocations.
     */
    @Overwrite
    public void add(final T t) {
        int idx = this.currentDestructionQueueIndex;
        Object[] arr = this.lomka$slots[idx];
        int sz = this.lomka$sizes[idx];
        if (sz == arr.length) {
            int newLen = sz == 0 ? LOMKA$DEFAULT_CAPACITY : sz + (sz >> 1);
            arr = Arrays.copyOf(arr, newLen);
            this.lomka$slots[idx] = arr;
        }
        arr[sz] = t;
        this.lomka$sizes[idx] = sz + 1;
    }

    /**
     * @author Starlev
     * @reason Drains raw per-slot Object[] arrays with a re-entrancy-safe spare buffer, inline nulling, and peak capacity cap.
     */
    @SuppressWarnings("unchecked")
    @Overwrite
    public boolean rotate() {
        Object[][] slots = this.lomka$slots;
        int next = this.currentDestructionQueueIndex + 1;
        if (next >= slots.length) {
            next = 0;
        }
        this.currentDestructionQueueIndex = next;

        int[] sizes = this.lomka$sizes;
        int size = sizes[next];
        if (size == 0) {
            return false;
        }

        Object[] current = slots[next];
        Object[] nextArr = this.lomka$spare;
        this.lomka$spare = ObjectArrays.EMPTY_ARRAY;
        slots[next] = nextArr;
        sizes[next] = 0;

        int cleared = 0;
        try {
            DestructionQueue.Destroyer<T> callback = this.destroyCallback;
            callback.begin(size);
            for (int i = 0; i < size; ++i) {
                T item = (T) current[i];
                current[i] = null;
                cleared = i + 1;
                callback.destroy(item);
            }
            callback.end();
        } finally {
            if (cleared < size) {
                Arrays.fill(current, cleared, size, null);
            }
            if (current.length <= LOMKA$MAX_RETAINED_CAPACITY) {
                if (this.lomka$spare.length <= current.length) {
                    this.lomka$spare = current;
                }
            } else if (this.lomka$spare.length == 0) {
                this.lomka$spare = new Object[LOMKA$DEFAULT_CAPACITY];
            }
        }
        return true;
    }
}

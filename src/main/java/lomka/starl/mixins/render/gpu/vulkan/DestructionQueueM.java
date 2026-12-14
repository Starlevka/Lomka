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
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import it.unimi.dsi.fastutil.objects.ReferenceList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(DestructionQueue.class)
public abstract class DestructionQueueM<T> {

    @Shadow @Final private DestructionQueue.Destroyer<T> destroyCallback;
    @Shadow @Final private ReferenceList<ReferenceArrayList<T>> destructionQueues;
    @Shadow private int currentDestructionQueueIndex;

    @Unique private ReferenceArrayList<T> lomka$spareQueue;

    /**
     * @author Starlev
     * @reason Swaps with a single spare ReferenceArrayList in rotate() to avoid per-frame allocations.
     */
    @Overwrite
    public boolean rotate() {
        int next = this.currentDestructionQueueIndex + 1;
        if (next >= this.destructionQueues.size()) {
            next = 0;
        }
        this.currentDestructionQueueIndex = next;

        ReferenceArrayList<T> currentQueue = this.destructionQueues.get(next);
        int size = currentQueue.size();
        if (size == 0) {
            return false;
        }

        ReferenceArrayList<T> spare = this.lomka$spareQueue;
        if (spare == null) {
            spare = new ReferenceArrayList<>();
        }
        this.destructionQueues.set(next, spare);
        try {
            DestructionQueue.Destroyer<T> callback = this.destroyCallback;
            callback.begin(size);
            for (int i = 0; i < size; ++i) {
                callback.destroy(currentQueue.get(i));
            }
            callback.end();
        } finally {
            currentQueue.clear();
            this.lomka$spareQueue = currentQueue;
        }
        return true;
    }
}

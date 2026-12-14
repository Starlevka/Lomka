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

package lomka.starl.mixins.alloc.gizmos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.gizmos.SimpleGizmoCollector;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/** Skips per-frame list, clock, and lambda allocations when no debug gizmos are active. */
@Mixin(SimpleGizmoCollector.class)
public abstract class SimpleGizmoCollectorM {

    @Shadow @Final private List<SimpleGizmoCollector.GizmoInstance> gizmos;
    @Shadow @Final private List<SimpleGizmoCollector.GizmoInstance> temporaryGizmos;

    /**
     * @author Starlev
     * @reason Returns an empty list without allocations when both gizmo lists are empty and skips expiry scans when no persistent gizmos exist.
     */
    @Overwrite
    public List<SimpleGizmoCollector.GizmoInstance> drainGizmos() {
        boolean noGizmos = this.gizmos.isEmpty();
        boolean noTemp = this.temporaryGizmos.isEmpty();
        if (noGizmos && noTemp) {
            return List.of();
        }

        ArrayList<SimpleGizmoCollector.GizmoInstance> result = new ArrayList<>(this.gizmos.size() + this.temporaryGizmos.size());
        if (!noGizmos) {
            result.addAll(this.gizmos);
            long now = Util.getMillis();
            int size = this.gizmos.size();
            int write = 0;
            for (int i = 0; i < size; i++) {
                SimpleGizmoCollector.GizmoInstance instance = this.gizmos.get(i);
                if (instance.getExpireTimeMillis() >= now) {
                    if (write != i) {
                        this.gizmos.set(write, instance);
                    }
                    write++;
                }
            }
            if (write == 0) {
                this.gizmos.clear();
            } else if (write < size) {
                this.gizmos.subList(write, size).clear();
            }
        }
        if (!noTemp) {
            result.addAll(this.temporaryGizmos);
            this.temporaryGizmos.clear();
        }
        return result;
    }

    /**
     * @author Starlev
     * @reason Avoids collection copying when no temporary gizmos were drained.
     */
    @Overwrite
    public void addTemporaryGizmos(Collection<SimpleGizmoCollector.GizmoInstance> gizmos) {
        if (!gizmos.isEmpty()) {
            this.temporaryGizmos.addAll(gizmos);
        }
    }
}

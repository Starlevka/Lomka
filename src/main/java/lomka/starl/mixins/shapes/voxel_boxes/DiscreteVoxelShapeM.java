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

package lomka.starl.mixins.shapes.voxel_boxes;

import java.util.BitSet;
import lomka.starl.common.shapes.IBitSetDiscreteVoxelShape;
import lomka.starl.common.shapes.IDiscreteVoxelShape;
import lomka.starl.common.shapes.VoxelBoxCache;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Shares a bounded index decomposition between wrappers of a standard BitSet shape. */
@Mixin(DiscreteVoxelShape.class)
public abstract class DiscreteVoxelShapeM implements IDiscreteVoxelShape {

    @Unique private volatile VoxelBoxCache lomka$boxes;

    @Override
    public int[] lomka$boxes() {
        Object self = this;
        if (self.getClass() != BitSetDiscreteVoxelShape.class || !(self instanceof IBitSetDiscreteVoxelShape)) {
            return null;
        }
        BitSet storage = ((IBitSetDiscreteVoxelShape) self).lomka$storage();
        if (storage.getClass() != BitSet.class || storage.size() > VoxelBoxCache.MAX_BITS) {
            if (this.lomka$boxes != null) {
                this.lomka$boxes = null;
            }
            return null;
        }
        VoxelBoxCache cached = this.lomka$boxes;
        if (cached != null && cached.matches(storage)) {
            return cached.boxes();
        }
        VoxelBoxCache built = VoxelBoxCache.create((DiscreteVoxelShape) self, storage);
        this.lomka$boxes = built;
        return built == null ? null : built.boxes();
    }
}

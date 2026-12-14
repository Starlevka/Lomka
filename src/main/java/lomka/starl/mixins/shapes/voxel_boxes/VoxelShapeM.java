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

import it.unimi.dsi.fastutil.doubles.DoubleList;
import lomka.starl.common.shapes.IDiscreteVoxelShape;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(VoxelShape.class)
public abstract class VoxelShapeM {

    @Shadow @Final protected DiscreteVoxelShape shape;
    @Shadow public abstract DoubleList getCoords(Direction.Axis direction_axis);

    /**
     * @author Starlev
     * @reason Replays the shape's cached greedy decomposition instead of re-running it.
     */
    @Overwrite
    public void forAllBoxes(Shapes.DoubleLineConsumer consumer) {
        DoubleList xs = this.getCoords(Direction.Axis.X);
        DoubleList ys = this.getCoords(Direction.Axis.Y);
        DoubleList zs = this.getCoords(Direction.Axis.Z);
        int[] indices = null;
        //? if >=1.17 {
        if (this.shape instanceof IDiscreteVoxelShape cache) {
            indices = cache.lomka$boxes();
        }
        //? } else {
        /*if (this.shape instanceof IDiscreteVoxelShape) {
            indices = ((IDiscreteVoxelShape) this.shape).lomka$boxes();
        }
        *///?}
        if (indices != null) {
            for (int i = 0; i < indices.length; i += 6) {
                consumer.consume(
                        xs.getDouble(indices[i]), ys.getDouble(indices[i + 1]), zs.getDouble(indices[i + 2]),
                        xs.getDouble(indices[i + 3]), ys.getDouble(indices[i + 4]), zs.getDouble(indices[i + 5]));
            }
            return;
        }

        this.shape.forAllBoxes((i, j, k, l, i1, j1) -> {
            consumer.consume(
                    xs.getDouble(i), ys.getDouble(j), zs.getDouble(k),
                    xs.getDouble(l), ys.getDouble(i1), zs.getDouble(j1));
        }, true);
    }
}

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

package lomka.starl.mixins.ai.pathing.walk_node;

import java.util.Iterator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Eliminates transient {@code BlockPos}, {@code MutableBlockPos}, {@code BlockPos#below()}, and {@code Direction.Plane.HORIZONTAL} iterator allocations during pathfinding. */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorM {

    @Unique private static final Direction[] LOMKA_HORIZONTAL = new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    @Unique private BlockPos.MutableBlockPos lomka$floorPos;
    @Unique private BlockPos.MutableBlockPos lomka$belowPos;
    @Unique private BlockPos.MutableBlockPos lomka$nodePos;
    @Unique private Lomka$DirIterator lomka$dirIter;

    @Unique
    private static final class Lomka$DirIterator implements Iterator<Direction> {
        int index;

        @Override
        public boolean hasNext() {
            return this.index < 4;
        }

        @Override
        public Direction next() {
            return LOMKA_HORIZONTAL[this.index++];
        }
    }

    @Redirect(
            method = "getNeighbors",
            at = @At(value = "NEW", target = "(III)Lnet/minecraft/core/BlockPos;")
    )
    private BlockPos lomka$reuseFloorPos(int x, int y, int z) {
        BlockPos.MutableBlockPos floorPos = this.lomka$floorPos;
        if (floorPos == null) {
            this.lomka$floorPos = floorPos = new BlockPos.MutableBlockPos();
        }
        return floorPos.set(x, y, z);
    }

    @Redirect(
            method = "getNeighbors",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Direction$Plane;iterator()Ljava/util/Iterator;")
    )
    private Iterator<Direction> lomka$reuseHorizontalIterator(Direction.Plane plane) {
        if (plane != Direction.Plane.HORIZONTAL) {
            return plane.iterator();
        }
        Lomka$DirIterator iter = this.lomka$dirIter;
        if (iter == null) {
            this.lomka$dirIter = iter = new Lomka$DirIterator();
        }
        iter.index = 0;
        return iter;
    }

    @Redirect(
            method = "getFloorLevel(Lnet/minecraft/core/BlockPos;)D",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/pathfinder/WalkNodeEvaluator;getFloorLevel(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)D")
    )
    private double lomka$reuseBelowPos(BlockGetter level, BlockPos pos) {
        BlockPos.MutableBlockPos below = this.lomka$belowPos;
        if (below == null) {
            this.lomka$belowPos = below = new BlockPos.MutableBlockPos();
        }
        below.set(pos.getX(), pos.getY() - 1, pos.getZ());
        VoxelShape shape = level.getBlockState(below).getCollisionShape(level, below);
        return (double) below.getY() + (shape.isEmpty() ? 0.0D : shape.max(Direction.Axis.Y));
    }

    @Redirect(
            method = "findAcceptedNode",
            at = @At(value = "NEW", target = "()Lnet/minecraft/core/BlockPos$MutableBlockPos;")
    )
    private BlockPos.MutableBlockPos lomka$reuseNodePos() {
        BlockPos.MutableBlockPos nodePos = this.lomka$nodePos;
        if (nodePos == null) {
            this.lomka$nodePos = nodePos = new BlockPos.MutableBlockPos();
        }
        return nodePos;
    }
}

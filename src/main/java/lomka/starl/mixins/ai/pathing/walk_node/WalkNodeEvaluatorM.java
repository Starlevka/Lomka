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

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Eliminates transient {@code BlockPos}, {@code MutableBlockPos}, {@code BlockPos#below()}, and {@code Direction.Plane.HORIZONTAL} iterator allocations during pathfinding. */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorM extends NodeEvaluator {

    @Unique private static final Direction[] LOMKA_HORIZONTAL = new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    @Unique private BlockPos.MutableBlockPos lomka$floorPos;
    @Unique private BlockPos.MutableBlockPos lomka$belowPos;
    @Unique private BlockPos.MutableBlockPos lomka$nodePos;

    @Shadow @Final private Node[] reusableNeighbors;

    @Shadow protected abstract boolean isNeighborValid(Node neighbor, Node current);
    @Shadow protected abstract boolean isDiagonalValid(Node pos, Node ew, Node ns);
    @Shadow protected abstract boolean isDiagonalValid(Node diagonal);
    @Shadow protected abstract Node findAcceptedNode(int x, int y, int z, int jumpSize, double nodeHeight, Direction direction, PathType pathType);
    @Shadow protected abstract PathType getCachedPathType(int x, int y, int z);
    @Shadow protected abstract boolean isAmphibious();

    /**
     * @author Starlev
     * @reason Reuses a mutable {@code BlockPos} and iterates static horizontal directions without iterator allocations.
     */
    @Override
    @Overwrite
    public int getNeighbors(Node[] anode, Node node) {
        int i = 0;
        int j = 0;
        PathType pathtype = this.getCachedPathType(node.x, node.y + 1, node.z);
        PathType pathtype1 = this.getCachedPathType(node.x, node.y, node.z);
        //? if >=26.4 {
        /*if (this.mob.getPathfindingMalus(pathtype) >= 0.0F && pathtype1 != PathType.STICKY) {*/
        //?} else {
        if (this.mob.getPathfindingMalus(pathtype) >= 0.0F && pathtype1 != PathType.STICKY_HONEY) {
        //?}
            j = Mth.floor(Math.max(1.0F, this.mob.maxUpStep()));
        }

        BlockPos.MutableBlockPos floorPos = this.lomka$floorPos;
        if (floorPos == null) {
            this.lomka$floorPos = floorPos = new BlockPos.MutableBlockPos();
        }
        double d0 = this.getFloorLevel(floorPos.set(node.x, node.y, node.z));
        Direction[] dirs = LOMKA_HORIZONTAL;

        for (int d = 0; d < 4; ++d) {
            Direction direction = dirs[d];
            Node node1 = this.findAcceptedNode(node.x + direction.getStepX(), node.y, node.z + direction.getStepZ(), j, d0, direction, pathtype1);
            this.reusableNeighbors[direction.get2DDataValue()] = node1;
            if (this.isNeighborValid(node1, node)) {
                anode[i++] = node1;
            }
        }

        for (int d = 0; d < 4; ++d) {
            Direction direction = dirs[d];
            Direction direction1 = direction.getClockWise();
            if (this.isDiagonalValid(node, this.reusableNeighbors[direction.get2DDataValue()], this.reusableNeighbors[direction1.get2DDataValue()])) {
                Node node2 = this.findAcceptedNode(node.x + direction.getStepX() + direction1.getStepX(), node.y, node.z + direction.getStepZ() + direction1.getStepZ(), j, d0, direction, pathtype1);
                if (this.isDiagonalValid(node2)) {
                    anode[i++] = node2;
                }
            }
        }

        return i;
    }

    /**
     * @author Starlev
     * @reason Reuses a dedicated {@code MutableBlockPos} instead of allocating {@code blockpos.below()} on every floor-level check.
     */
    @Overwrite
    protected double getFloorLevel(BlockPos blockpos) {
        CollisionGetter collisiongetter = this.currentContext.level();
        //? if >=26.3 {
        /*boolean inFluid = (this.canFloat() || this.isAmphibious()) && collisiongetter.getFluidState(blockpos).is(FluidTags.ENTITY_FLOATABLE);*/
        //?} else {
        boolean inFluid = (this.canFloat() || this.isAmphibious()) && collisiongetter.getFluidState(blockpos).is(FluidTags.WATER);
        //?}
        if (inFluid) {
            return (double) blockpos.getY() + 0.5D;
        }
        BlockPos.MutableBlockPos below = this.lomka$belowPos;
        if (below == null) {
            this.lomka$belowPos = below = new BlockPos.MutableBlockPos();
        }
        below.set(blockpos.getX(), blockpos.getY() - 1, blockpos.getZ());
        VoxelShape voxelshape = collisiongetter.getBlockState(below).getCollisionShape(collisiongetter, below);
        return (double) below.getY() + (voxelshape.isEmpty() ? 0.0D : voxelshape.max(Direction.Axis.Y));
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

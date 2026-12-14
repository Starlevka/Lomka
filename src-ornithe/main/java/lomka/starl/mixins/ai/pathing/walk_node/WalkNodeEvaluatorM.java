//$ if >=1.12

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

import net.minecraft.entity.ai.pathing.WalkNodeEvaluator;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Eliminates transient {@link BlockPos} allocations in {@link WalkNodeEvaluator} hot pathfinding
 * queries by reusing per-evaluator {@link BlockPos.Mutable} instances.
 */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorM {

    @Unique private BlockPos.Mutable lomka$neighborPos;
    @Unique private BlockPos.Mutable lomka$safeNodeDownPos;
    @Unique private BlockPos.Mutable lomka$nodeTypePos;

    @Redirect(
        method = "getNeighbors",
        at = @At(
            value = "NEW",
            target = "(III)Lnet/minecraft/util/math/BlockPos;"
        ),
        require = 0
    )
    private BlockPos lomka$reuseNeighborPos(int x, int y, int z) {
        BlockPos.Mutable pos = this.lomka$neighborPos;
        if (pos == null) {
            this.lomka$neighborPos = pos = new BlockPos.Mutable();
        }
        return pos.set(x, y, z);
    }

    @Redirect(
        method = "getNeighbors",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/math/BlockPos;down()Lnet/minecraft/util/math/BlockPos;"
        ),
        require = 0
    )
    private BlockPos lomka$reuseNeighborDown(BlockPos pos) {
        BlockPos.Mutable scratch = this.lomka$neighborPos;
        if (scratch == null) {
            this.lomka$neighborPos = scratch = new BlockPos.Mutable();
        }
        return scratch.set(pos.getX(), pos.getY() - 1, pos.getZ());
    }

    // Only redirect blockPos.down() in getValidNode: blockPos itself is read after a recursive
    // getValidNode(x, y + 1, z, ...) call, so reusing a shared mutable instance for it would clobber it.
    @Redirect(
        method = "getValidNode",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/math/BlockPos;down()Lnet/minecraft/util/math/BlockPos;"
        ),
        require = 0
    )
    private BlockPos lomka$reuseSafeNodeDown(BlockPos pos) {
        BlockPos.Mutable scratch = this.lomka$safeNodeDownPos;
        if (scratch == null) {
            this.lomka$safeNodeDownPos = scratch = new BlockPos.Mutable();
        }
        return scratch.set(pos.getX(), pos.getY() - 1, pos.getZ());
    }

    @Redirect(
        method = {
            "getBlockingType(Lnet/minecraft/world/WorldView;III)Lnet/minecraft/entity/ai/pathing/PathBlockingType;",
            "getPathBlockingType(Lnet/minecraft/world/WorldView;III)Lnet/minecraft/entity/ai/pathing/PathBlockingType;"
        },
        at = @At(
            value = "NEW",
            target = "(III)Lnet/minecraft/util/math/BlockPos;"
        ),
        require = 0
    )
    private BlockPos lomka$reuseNodeTypePos(int x, int y, int z) {
        BlockPos.Mutable pos = this.lomka$nodeTypePos;
        if (pos == null) {
            this.lomka$nodeTypePos = pos = new BlockPos.Mutable();
        }
        return pos.set(x, y, z);
    }
}
//$ end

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

import net.minecraft.pathfinding.WalkNodeProcessor;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Eliminates transient {@link BlockPos} allocations in {@link WalkNodeProcessor} hot pathfinding
 * queries by reusing per-processor {@link BlockPos.MutableBlockPos} instances.
 */
@Mixin(WalkNodeProcessor.class)
public abstract class WalkNodeProcessorM {

    @Unique private BlockPos.MutableBlockPos lomka$neighborPos;
    @Unique private BlockPos.MutableBlockPos lomka$safePointDownPos;
    @Unique private BlockPos.MutableBlockPos lomka$nodeTypePos;

    @Redirect(
        method = "findPathOptions",
        at = @At(
            value = "NEW",
            target = "(III)Lnet/minecraft/util/math/BlockPos;"
        ),
        require = 0
    )
    private BlockPos lomka$reuseNeighborPos(int x, int y, int z) {
        BlockPos.MutableBlockPos pos = this.lomka$neighborPos;
        if (pos == null) {
            this.lomka$neighborPos = pos = new BlockPos.MutableBlockPos();
        }
        return pos.setPos(x, y, z);
    }

    @Redirect(
        method = "findPathOptions",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/math/BlockPos;down()Lnet/minecraft/util/math/BlockPos;"
        ),
        require = 0
    )
    private BlockPos lomka$reuseNeighborDown(BlockPos pos) {
        BlockPos.MutableBlockPos scratch = this.lomka$neighborPos;
        if (scratch == null) {
            this.lomka$neighborPos = scratch = new BlockPos.MutableBlockPos();
        }
        return scratch.setPos(pos.getX(), pos.getY() - 1, pos.getZ());
    }

    // Only redirect blockPos.down() in getSafePoint: blockPos itself is read after a recursive
    // getSafePoint(x, y + 1, z, ...) call, so reusing a shared mutable instance for it would clobber it.
    @Redirect(
        method = "getSafePoint",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/util/math/BlockPos;down()Lnet/minecraft/util/math/BlockPos;"
        ),
        require = 0
    )
    private BlockPos lomka$reuseSafePointDown(BlockPos pos) {
        BlockPos.MutableBlockPos scratch = this.lomka$safePointDownPos;
        if (scratch == null) {
            this.lomka$safePointDownPos = scratch = new BlockPos.MutableBlockPos();
        }
        return scratch.setPos(pos.getX(), pos.getY() - 1, pos.getZ());
    }

    @Redirect(
        method = {
            "getPathNodeType(Lnet/minecraft/world/IBlockAccess;III)Lnet/minecraft/pathfinding/PathNodeType;",
            "getPathNodeTypeRaw(Lnet/minecraft/world/IBlockAccess;III)Lnet/minecraft/pathfinding/PathNodeType;"
        },
        at = @At(
            value = "NEW",
            target = "(III)Lnet/minecraft/util/math/BlockPos;"
        ),
        require = 0
    )
    private BlockPos lomka$reuseNodeTypePos(int x, int y, int z) {
        BlockPos.MutableBlockPos pos = this.lomka$nodeTypePos;
        if (pos == null) {
            this.lomka$nodeTypePos = pos = new BlockPos.MutableBlockPos();
        }
        return pos.setPos(x, y, z);
    }
}
//$ end

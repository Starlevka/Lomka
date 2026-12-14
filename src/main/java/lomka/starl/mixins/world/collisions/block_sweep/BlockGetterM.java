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

package lomka.starl.mixins.world.collisions.block_sweep;

import lomka.starl.common.world.collisions.BlockStepSweep;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.BlockGetter.BlockStepVisitor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/** Ray-sweep between two points, as used by {@code Entity#checkInsideBlocks} on every entity move (client and server). */
@Mixin(BlockGetter.class)
public interface BlockGetterM {

    /**
     * @author Starlev
     * @reason Delegates the DDA block sweep to {@link BlockStepSweep} with a reused cursor and primitive clip.
     */
    @Overwrite
    static boolean forEachBlockIntersectedBetween(Vec3 from, Vec3 to, AABB aabb, BlockStepVisitor visitor) {
        return BlockStepSweep.forEachBlockIntersectedBetween(from, to, aabb, visitor);
    }
}

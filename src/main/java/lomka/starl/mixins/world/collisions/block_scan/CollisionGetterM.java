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

package lomka.starl.mixins.world.collisions.block_scan;

import lomka.starl.common.world.collisions.BlockCollisionsCheck;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/** Replaces {@code CollisionGetter#noBlockCollision}'s iterator-based scan with {@link BlockCollisionsCheck#noBlockCollision}. */
@Mixin(CollisionGetter.class)
public interface CollisionGetterM {

    /**
     * @author Starlev
     * @reason Performs a direct boolean block-collision scan without allocating {@code BlockCollisions} or moved full-cube shapes.
     */
    //? if >=1.21.9 && <1.21.11 {
    @Overwrite
    default boolean noBlockCollision(Entity entity, AABB aabb) {
        return BlockCollisionsCheck.noBlockCollision((CollisionGetter) (Object) this, entity, aabb, false);
    }
    //?} else if >=1.21.11 {
    @Overwrite
    default boolean noBlockCollision(Entity entity, AABB aabb, boolean flag) {
        return BlockCollisionsCheck.noBlockCollision((CollisionGetter) (Object) this, entity, aabb, flag);
    }
    //?}
}

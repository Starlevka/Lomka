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

package lomka.starl.mixins.thirdparty.efficienthashing;

import net.minecraft.core.Vec3i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Phi-mix {@code hashCode} adapted from EfficientHashing by ZZZank (LGPL-3.0-only). */
@Mixin(value = Vec3i.class, priority = 999)
public abstract class Vec3iM {

    @Shadow private int x;
    @Shadow private int y;
    @Shadow private int z;

    @Unique private static final int HASH = 0x9E3779B9;

    /**
     * @author ZZZank (original idea, EfficientHashing), Starlev (Lomka port)
     * @reason Replaces the low-entropy polynomial hash with a bijective phi-mix chain to eliminate dense block-coordinate collisions.
     */
    @Overwrite
    @Override
    public int hashCode() {
        int mixed = this.x * HASH;
        int h1 = mixed ^ (mixed >>> 16);
        int mixed2 = (h1 + this.y) * HASH;
        return (mixed2 ^ (mixed2 >>> 16)) + this.z;
    }
}
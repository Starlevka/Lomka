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

package lomka.starl.mixins.com.mojang.math;

import com.mojang.math.OctahedralGroup;
import com.mojang.math.Quadrant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

/** Caches immutable model rotations after the vanilla enum constants are initialized. */
@Mixin(Quadrant.class)
public abstract class MixinQuadrant {

    @Unique private static final OctahedralGroup[] lomka$xyRotations  = new OctahedralGroup[16];
    @Unique private static final OctahedralGroup[] lomka$xyzRotations = new OctahedralGroup[64];

    static {
        Quadrant[] quadrants = Quadrant.values();
        for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 4; y++) {
                OctahedralGroup xy = quadrants[y].rotationY.compose(quadrants[x].rotationX);
                lomka$xyRotations[(x << 2) | y] = xy;
                for (int z = 0; z < 4; z++) {
                    lomka$xyzRotations[(x << 4) | (y << 2) | z] = quadrants[z].rotationZ.compose(xy);
                }
            }
        }
    }

    /**
     * @author Starlev
     * @reason Read the precomputed XY rotation instead of composing two group elements.
     */
    @Overwrite
    public static OctahedralGroup fromXYAngles(Quadrant x, Quadrant y) {
        return lomka$xyRotations[(x.ordinal() << 2) | y.ordinal()];
    }

    /**
     * @author Starlev
     * @reason Read the precomputed XYZ rotation instead of performing two group compositions.
     */
    @Overwrite
    public static OctahedralGroup fromXYZAngles(Quadrant x, Quadrant y, Quadrant z) {
        return lomka$xyzRotations[(x.ordinal() << 4) | (y.ordinal() << 2) | z.ordinal()];
    }
}

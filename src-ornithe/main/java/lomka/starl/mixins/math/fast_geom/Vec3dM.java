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

package lomka.starl.mixins.math.fast_geom;

import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Vec3d.class)
public abstract class Vec3dM {

    @Shadow @Final public double x;
    @Shadow @Final public double y;
    @Shadow @Final public double z;

    /**
     * @author Starlev
     * @reason Compare raw IEEE-754 bits with exact NaN fallback instead of 3x Double.compare, preserving +-0.0, Infinity, and NaN semantics.
     */
    @Overwrite
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof Vec3d)) {
            return false;
        }
        Vec3d vec = (Vec3d) object;
        if (Double.doubleToRawLongBits(this.x) != Double.doubleToRawLongBits(vec.x)
                && !(Double.isNaN(this.x) && Double.isNaN(vec.x))) {
            return false;
        }
        if (Double.doubleToRawLongBits(this.y) != Double.doubleToRawLongBits(vec.y)
                && !(Double.isNaN(this.y) && Double.isNaN(vec.y))) {
            return false;
        }
        return Double.doubleToRawLongBits(this.z) == Double.doubleToRawLongBits(vec.z)
                || (Double.isNaN(this.z) && Double.isNaN(vec.z));
    }
}
//$ end

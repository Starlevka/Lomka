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

//? if >=1.18 {
import net.minecraft.core.Position;
//?}
import net.minecraft.core.Vec3i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Vec3i.class)
public abstract class Vec3iM {

    @Shadow public abstract int getX();
    @Shadow public abstract int getY();
    @Shadow public abstract int getZ();

    /**
     * @author Starlev
     * @reason Vanilla routes the integer deltas through float: three casts to float, an fadd sum, then a truncating cast back.
     */
    @Overwrite
    public int distManhattan(Vec3i vec3i) {
        return Math.abs(this.getX() - vec3i.getX())
             + Math.abs(this.getY() - vec3i.getY())
             + Math.abs(this.getZ() - vec3i.getZ());
    }

    //? if >=1.18 {
    /**
     * @author Starlev
     * @reason Rejects out-of-range pairs on partial squared deltas without class-guard overhead.
     */
    @Overwrite
    public boolean closerThan(Vec3i other, double radius) {
        double limit = radius * radius;
        double dx = (double) ((long) this.getX() - other.getX());
        double sum = dx * dx;
        if (sum >= limit) {
            return false;
        }
        double dy = (double) ((long) this.getY() - other.getY());
        sum += dy * dy;
        if (sum >= limit) {
            return false;
        }
        double dz = (double) ((long) this.getZ() - other.getZ());
        return sum + dz * dz < limit;
    }

    /**
     * @author Starlev
     * @reason Rejects out-of-range center queries on partial squared deltas without class-guard overhead.
     */
    @Overwrite
    public boolean closerToCenterThan(Position position, double radius) {
        double limit = radius * radius;
        double dx = (double) this.getX() + 0.5D - position.x();
        double sum = dx * dx;
        if (sum >= limit) {
            return false;
        }
        double dy = (double) this.getY() + 0.5D - position.y();
        sum += dy * dy;
        if (sum >= limit) {
            return false;
        }
        double dz = (double) this.getZ() + 0.5D - position.z();
        return sum + dz * dz < limit;
    }
    //?}
}

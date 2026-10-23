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

package lomka.starl.mixins.net.minecraft.client.renderer.block.model;

//? if >=26.1 {
/*import net.minecraft.client.resources.model.cuboid.FaceBakery;
*///?} else {
import net.minecraft.client.renderer.block.model.FaceBakery;
//?}
import net.minecraft.core.Direction;
//? if <1.19.3 {
/*import com.mojang.math.Vector3f;
*///?} else {
import org.joml.Vector3f;
//?}
//? if >=1.21.11 {
import org.jspecify.annotations.Nullable;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

@Mixin(FaceBakery.class)
public abstract class MixinFaceBakery {

    //? if <1.21.11 {
    /*
    /^*
     * @author Starlev
     * @reason Reuse local edge vectors and replace the direction-array/dot loop with
     *         component comparisons. Retain the original vector library's normalization.
     ^/
    @Overwrite
    //? if <1.21.4 {
    public
    //?} else {
    private
    //?}
    static Direction calculateFacing(int[] vertices) {
        Vector3f first = new Vector3f(
                Float.intBitsToFloat(vertices[0]),
                Float.intBitsToFloat(vertices[1]),
                Float.intBitsToFloat(vertices[2])
                );
        Vector3f origin = new Vector3f(
                Float.intBitsToFloat(vertices[8]),
                Float.intBitsToFloat(vertices[9]),
                Float.intBitsToFloat(vertices[10])
                );
        Vector3f normal = new Vector3f(
                Float.intBitsToFloat(vertices[16]),
                Float.intBitsToFloat(vertices[17]),
                Float.intBitsToFloat(vertices[18])
                );

        first.sub(origin);
        normal.sub(origin);
        normal.cross(first);
        normal.normalize();
        return lomka$direction(normal.x(), normal.y(), normal.z());
    }

    @Unique
    private static Direction lomka$direction(float x, float y, float z) {
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
            return Direction.UP;
        }
        float ax = Math.abs(x);
        float ay = Math.abs(y);
        float az = Math.abs(z);
        if (ay >= az && ay >= ax) {
            return ay > 0.0F ? (y > 0.0F ? Direction.UP : Direction.DOWN) : Direction.UP;
        }
        if (az >= ax) {
            return z > 0.0F ? Direction.SOUTH : Direction.NORTH;
        }
        return x > 0.0F ? Direction.EAST : Direction.WEST;
    }
    *///?} else {
    /**
     * @author Starlev
     * @reason Select the dominant finite normal component without a direction-array clone
     *         or dot-product loop. Preserve vanilla's Y/Z/X tie order and null for zero normals.
     */
    @Overwrite
    private static @Nullable Direction findClosestDirection(Vector3f normal) {
        if (!normal.isFinite()) {
            return null;
        }

        float x  = normal.x;
        float y  = normal.y;
        float z  = normal.z;
        float ax = Math.abs(x);
        float ay = Math.abs(y);
        float az = Math.abs(z);

        if (ay >= az && ay >= ax) {
            return ay > 0.0F ? (y > 0.0F ? Direction.UP : Direction.DOWN) : null;
        }
        if (az >= ax) {
            return z > 0.0F ? Direction.SOUTH : Direction.NORTH;
        }
        return x > 0.0F ? Direction.EAST : Direction.WEST;
    }
    //?}
}

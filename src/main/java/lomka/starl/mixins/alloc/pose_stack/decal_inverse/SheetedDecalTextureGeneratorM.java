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

package lomka.starl.mixins.alloc.pose_stack.decal_inverse;

import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import lomka.starl.common.pose.MatrixInverse;
import org.joml.Matrix3f;
import org.joml.Matrix3fc;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(SheetedDecalTextureGenerator.class)
public abstract class SheetedDecalTextureGeneratorM {

    // Each NEW/invert pair is changed together: construct an owned inverse, then keep it.
    // The constructor and its RETURN remain available to foreign initialization hooks.
    @Redirect(method = "<init>", at = @At(value = "NEW",
            target = "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;", remap = false),
            require = 1, expect = 1, allow = 1)
    private Matrix4f lomka$inversePose(Matrix4fc source) {
        return MatrixInverse.inverse(source);
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lorg/joml/Matrix4f;invert()Lorg/joml/Matrix4f;", remap = false),
            require = 1, expect = 1, allow = 1)
    private Matrix4f lomka$keepInversePose(Matrix4f inverse) {
        return inverse;
    }

    @Redirect(method = "<init>", at = @At(value = "NEW",
            target = "(Lorg/joml/Matrix3fc;)Lorg/joml/Matrix3f;", remap = false),
            require = 1, expect = 1, allow = 1)
    private Matrix3f lomka$inverseNormal(Matrix3fc source) {
        return MatrixInverse.inverse(source);
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lorg/joml/Matrix3f;invert()Lorg/joml/Matrix3f;", remap = false),
            require = 1, expect = 1, allow = 1)
    private Matrix3f lomka$keepInverseNormal(Matrix3f inverse) {
        return inverse;
    }
}
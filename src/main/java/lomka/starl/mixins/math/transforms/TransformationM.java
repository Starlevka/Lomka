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

package lomka.starl.mixins.math.transforms;

import com.mojang.math.Transformation;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = Transformation.class, priority = 2000)
public abstract class TransformationM {

    @Shadow @Final private static Transformation IDENTITY;

    //? if >=1.21.6 {
    @Shadow @Final private Matrix4fc matrix;
    //?} else {
    /*@Shadow @Final private Matrix4f matrix;*/
    //?}

    /**
     * @author Starlev
     * @reason Invert the stored matrix straight into a fresh destination, avoiding the defensive copy while preserving vanilla's finiteness check.
     */
    @Overwrite
    public Transformation inverse() {
        if ((Object) this == IDENTITY) {
            return (Transformation) (Object) this;
        }
        //? if <1.21.6 {
        /*Matrix4f result = this.matrix.invert(new Matrix4f());*/
        //?} else {
        Matrix4f result = this.matrix.invertAffine(new Matrix4f());
        //?}
        return result.isFinite() ? new Transformation(result) : null;
    }

    /**
     * @author Starlev
     * @reason Construct the rotation before setting translation, avoiding translation-first rotation dispatch while preserving the composed matrix.
     */
    @Overwrite
    //? if >=1.21.11 {
    private static Matrix4f compose(Vector3fc translation, Quaternionfc leftRotation, Vector3fc scale, Quaternionfc rightRotation) {
    //?} else {
    /*private static Matrix4f compose(Vector3f translation, Quaternionf leftRotation, Vector3f scale, Quaternionf rightRotation) {*/
    //?}
        Matrix4f result = new Matrix4f();
        if (leftRotation != null) {
            result.rotation(leftRotation);
            if (scale != null) {
                result.scale(scale);
            }
            if (translation != null) {
                result.setTranslation(translation);
            }
        } else {
            if (translation != null) {
                result.translation(translation);
            }
            if (scale != null) {
                result.scale(scale);
            }
        }
        if (rightRotation != null) {
            result.rotate(rightRotation);
        }
        return result;
    }
}

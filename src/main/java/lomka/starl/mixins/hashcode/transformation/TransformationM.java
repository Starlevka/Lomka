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

package lomka.starl.mixins.hashcode.transformation;

import com.mojang.math.Transformation;
//? if >=1.21.6 {
import org.joml.Matrix4fc;
//?} else {
/*import org.joml.Matrix4f;*/
//?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = Transformation.class, priority = 1001)
public abstract class TransformationM {

    //? if >=1.21.6 {
    @Shadow @Final private Matrix4fc matrix;
    //?} else {
    /*@Shadow @Final private Matrix4f matrix;*/
    //?}

    @Unique private int lomka$hashCode;

    /**
     * @author Starlev
     * @reason Caches the hash in a primitive int field to avoid recomputing 16-element matrix float hashes and avoid varargs.
     */
    @Overwrite(remap = false)
    public int hashCode() {
        int h = this.lomka$hashCode;
        if (h == 0) {
            h = 31 + (this.matrix == null ? 0 : this.matrix.hashCode());
            if (h == 0) {
                h = 1;
            }
            this.lomka$hashCode = h;
        }
        return h;
    }
}

//? if >=1.19.3 {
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

package lomka.starl.common.pose;

import org.joml.Matrix3f;
import org.joml.Matrix3fc;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/**
 * Fresh output matrices preserve the original snapshot ownership and subclass copy behavior.
 */
public final class MatrixInverse {

    private MatrixInverse() {}

    public static Matrix4f inverse(Matrix4fc source) {
        if (source != null && source.getClass() == Matrix4f.class) {
            return source.invert(new Matrix4f());
        }
        return new Matrix4f(source).invert();
    }

    public static Matrix3f inverse(Matrix3fc source) {
        if (source != null && source.getClass() == Matrix3f.class) {
            return source.invert(new Matrix3f());
        }
        return new Matrix3f(source).invert();
    }
}
//? }

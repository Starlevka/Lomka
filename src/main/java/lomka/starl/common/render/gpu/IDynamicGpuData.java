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

//? if >=1.21.6 {
package lomka.starl.common.render.gpu;

//? if >=26.3 {
/*import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicGpuData;
*///?} else {
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicUniforms;
//?}
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

public interface IDynamicGpuData {
    //? if >=26.3 {
    /*GpuBufferSlice lomka$writeTransform(
        Matrix4fc modelView,
        Vector4fc colorModulator,
        Vector3fc modelOffset,
        Matrix4fc textureMatrix,
        Matrix4f scratchMv,
        Vector4f scratchCm,
        Vector3f scratchMo,
        Matrix4f scratchTm,
        DynamicGpuData.Transform scratchTransform
    );*/
    //?} else if >=1.21.11 {
    GpuBufferSlice lomka$writeTransform(
        Matrix4fc modelView,
        Vector4fc colorModulator,
        Vector3fc modelOffset,
        Matrix4fc textureMatrix,
        Matrix4f scratchMv,
        Vector4f scratchCm,
        Vector3f scratchMo,
        Matrix4f scratchTm,
        DynamicUniforms.Transform scratchTransform
    );
    //?} else {
    /*GpuBufferSlice lomka$writeTransform(
        Matrix4fc modelView,
        Vector4fc colorModulator,
        Vector3fc modelOffset,
        Matrix4fc textureMatrix,
        float lineWidth,
        Matrix4f scratchMv,
        Vector4f scratchCm,
        Vector3f scratchMo,
        Matrix4f scratchTm,
        DynamicUniforms.Transform scratchTransform
    );*/
    //?}

    static boolean lomka$matrixEquals(Matrix4fc a, Matrix4fc b) {
        if (a == b) {
            return true;
        }
        if (a instanceof Matrix4f ma && b instanceof Matrix4f mb) {
            return ma.equals(mb);
        }
        return Float.floatToIntBits(a.m00()) == Float.floatToIntBits(b.m00())
                && Float.floatToIntBits(a.m01()) == Float.floatToIntBits(b.m01())
                && Float.floatToIntBits(a.m02()) == Float.floatToIntBits(b.m02())
                && Float.floatToIntBits(a.m03()) == Float.floatToIntBits(b.m03())
                && Float.floatToIntBits(a.m10()) == Float.floatToIntBits(b.m10())
                && Float.floatToIntBits(a.m11()) == Float.floatToIntBits(b.m11())
                && Float.floatToIntBits(a.m12()) == Float.floatToIntBits(b.m12())
                && Float.floatToIntBits(a.m13()) == Float.floatToIntBits(b.m13())
                && Float.floatToIntBits(a.m20()) == Float.floatToIntBits(b.m20())
                && Float.floatToIntBits(a.m21()) == Float.floatToIntBits(b.m21())
                && Float.floatToIntBits(a.m22()) == Float.floatToIntBits(b.m22())
                && Float.floatToIntBits(a.m23()) == Float.floatToIntBits(b.m23())
                && Float.floatToIntBits(a.m30()) == Float.floatToIntBits(b.m30())
                && Float.floatToIntBits(a.m31()) == Float.floatToIntBits(b.m31())
                && Float.floatToIntBits(a.m32()) == Float.floatToIntBits(b.m32())
                && Float.floatToIntBits(a.m33()) == Float.floatToIntBits(b.m33());
    }

    static boolean lomka$vec4Equals(Vector4fc a, Vector4fc b) {
        if (a == b) {
            return true;
        }
        return Float.floatToIntBits(a.x()) == Float.floatToIntBits(b.x())
                && Float.floatToIntBits(a.y()) == Float.floatToIntBits(b.y())
                && Float.floatToIntBits(a.z()) == Float.floatToIntBits(b.z())
                && Float.floatToIntBits(a.w()) == Float.floatToIntBits(b.w());
    }

    static boolean lomka$vec3Equals(Vector3fc a, Vector3fc b) {
        if (a == b) {
            return true;
        }
        return Float.floatToIntBits(a.x()) == Float.floatToIntBits(b.x())
                && Float.floatToIntBits(a.y()) == Float.floatToIntBits(b.y())
                && Float.floatToIntBits(a.z()) == Float.floatToIntBits(b.z());
    }
}
//?}

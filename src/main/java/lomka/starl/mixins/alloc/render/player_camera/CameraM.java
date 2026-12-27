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

package lomka.starl.mixins.alloc.render.player_camera;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Camera;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Camera.class)
public abstract class CameraM {

    @Shadow private float xRot;
    @Shadow private float yRot;
    @Shadow @Final private Quaternionf rotation;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;
    @Shadow private int matrixPropertiesDirty;

    @Unique private Matrix4f lomka$cullProjection;

    /**
     * @author Starlev
     * @reason Computes all three basis vectors from one quaternion norm reciprocal instead of three separate transforms.
     */
    @Overwrite
    protected void setRotation(final float yRot, final float xRot) {
        this.xRot = xRot;
        this.yRot = yRot;
        this.rotation.rotationYXZ(3.1415927F - yRot * 0.017453292F, -xRot * 0.017453292F, 0.0F);
        float x = this.rotation.x;
        float y = this.rotation.y;
        float z = this.rotation.z;
        float w = this.rotation.w;
        float xx = x * x;
        float yy = y * y;
        float zz = z * z;
        float ww = w * w;
        float xy = x * y;
        float xz = x * z;
        float yz = y * z;
        float xw = x * w;
        float yw = y * w;
        float zw = z * w;
        float k = 1.0F / (xx + yy + zz + ww);
        float k2 = 2.0F * k;
        this.forwards.set(-k2 * (xz + yw), -k2 * (yz - xw), -((zz - xx - yy + ww) * k));
        this.up.set(k2 * (xy - zw), (yy - xx - zz + ww) * k, k2 * (yz + xw));
        this.left.set(-((xx - yy - zz + ww) * k), -k2 * (xy + zw), -k2 * (xz - yw));
        this.matrixPropertiesDirty |= 3;
    }

    //? if >=26.4 {
    /*@WrapOperation(
        method = "createCullFrustum",
        at = @At(value = "NEW", target = "()Lorg/joml/Matrix4f;")
    )*/
    //?} else {
    @WrapOperation(
        method = "createProjectionMatrixForCulling",
        at = @At(value = "NEW", target = "()Lorg/joml/Matrix4f;")
    )
    //?}
    private Matrix4f lomka$reuseCullProjection(Operation<Matrix4f> original) {
        Matrix4f projection = this.lomka$cullProjection;
        if (projection == null) {
            projection = original.call();
            this.lomka$cullProjection = projection;
            return projection;
        }
        return projection.identity();
    }
}

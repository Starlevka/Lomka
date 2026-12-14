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

package lomka.starl.mixins.render.culling.frustum;

//? if >=1.21.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//?}
import lomka.starl.common.render.frustum.IFrustum;
import lomka.starl.common.render.frustum.NativeFrustum;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.AABB;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Direct plane-copy frustum initialization, fast AABB intersection testing,
 * and bounded adaptive-step camera cube inclusion.
 */
@Mixin(value = Frustum.class, priority = 999)
public abstract class FrustumM implements IFrustum {

    @Shadow @Final private FrustumIntersection intersection;
    @Shadow @Final private Matrix4f matrix;

    @Shadow private Vector4f viewVector;
    @Shadow private double camX;
    @Shadow private double camY;
    @Shadow private double camZ;

    @Unique private static final int MAX_CUBE_ITERATIONS = 12;
    @Unique private static final int CUBE_MAX_OFFSET_FACTOR = 8;
    @Unique private static final double CUBE_STEP_GROWTH = 1.6D;

    @Override
    @Unique
    public FrustumIntersection lomka$intersection() {
        return this.intersection;
    }

    @Override
    @Unique
    public Matrix4f lomka$matrix() {
        return this.matrix;
    }

    @Override
    @Unique
    public Vector4f lomka$viewVector() {
        return this.viewVector;
    }

    //? if <26.1 {
    @Redirect(method = "<init>(Lnet/minecraft/client/renderer/culling/Frustum;)V",
        at = @At(value = "INVOKE", target = "Lorg/joml/FrustumIntersection;set(Lorg/joml/Matrix4fc;)Lorg/joml/FrustumIntersection;", remap = false))
    private FrustumIntersection lomka$copyIntersection(FrustumIntersection target, Matrix4fc matrix, Frustum source) {
        if (!NativeFrustum.copy(((IFrustum) (Object) source).lomka$intersection(), target)) target.set(matrix);
        return target;
    }
    //?}

    /**
     * @author Starlev
     * @reason Transfer independent plane data while copying all vanilla state.
     */
    //? if >=26.1 {
    /*@Overwrite
    public void set(Frustum source) {
        IFrustum state = (IFrustum) (Object) source;
        if (!NativeFrustum.copy(state.lomka$intersection(), this.intersection)) this.intersection.set(state.lomka$matrix());
        this.matrix.set(state.lomka$matrix());
        this.camX = source.getCamX(); this.camY = source.getCamY(); this.camZ = source.getCamZ();
        this.viewVector = state.lomka$viewVector();
    }*/
    //?}

    //? if >=1.21.4 {
    @WrapOperation(
        method = "isVisible",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/culling/Frustum;cubeInFrustum(DDDDDD)I")
    )
    private int lomka$fastBoxTest(
        Frustum instance, double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
        Operation<Integer> original
    ) {
        return this.intersection.testAab(
            (float) (minX - this.camX), (float) (minY - this.camY), (float) (minZ - this.camZ),
            (float) (maxX - this.camX), (float) (maxY - this.camY), (float) (maxZ - this.camZ)
        ) ? FrustumIntersection.INTERSECT : FrustumIntersection.OUTSIDE;
    }
    //?}

    /**
     * @author Starlev
     * @reason Fast AABB intersection test avoiding cube plane-index resolution.
     */
    //? if <1.21.4 {
    /*@Overwrite
    public boolean isVisible(AABB box) {
        return this.intersection.testAab(
            (float)(box.minX - this.camX), (float)(box.minY - this.camY), (float)(box.minZ - this.camZ),
            (float)(box.maxX - this.camX), (float)(box.maxY - this.camY), (float)(box.maxZ - this.camZ));
    }*/
    //?}

    /**
     * @author Starlev
     * @reason Bound camera-cube adjustment and increase the step after each failed test.
     */
    @Overwrite
    public Frustum offsetToFullyIncludeCameraCube(int cubeSize) {
        if (cubeSize > 0 && this.viewVector != null) {
            double minX = Math.floor(this.camX / cubeSize) * cubeSize;
            double minY = Math.floor(this.camY / cubeSize) * cubeSize;
            double minZ = Math.floor(this.camZ / cubeSize) * cubeSize;
            double maxX = Math.ceil(this.camX / cubeSize) * cubeSize;
            double maxY = Math.ceil(this.camY / cubeSize) * cubeSize;
            double maxZ = Math.ceil(this.camZ / cubeSize) * cubeSize;
            double step = Frustum.OFFSET_STEP;
            double totalOffset = 0.0D;
            double maxOffset = cubeSize * (double) CUBE_MAX_OFFSET_FACTOR;

            Vector4f[] planes = NativeFrustum.planes(this.intersection);
            for (int i = 0; i < MAX_CUBE_ITERATIONS; i++) {
                if (planes != null ? NativeFrustum.fullyInside(planes,
                    (float) (minX - this.camX), (float) (minY - this.camY),
                    (float) (minZ - this.camZ), (float) (maxX - this.camX),
                    (float) (maxY - this.camY), (float) (maxZ - this.camZ)
                ) : this.intersection.intersectAab(
                    (float) (minX - this.camX), (float) (minY - this.camY),
                    (float) (minZ - this.camZ), (float) (maxX - this.camX),
                    (float) (maxY - this.camY), (float) (maxZ - this.camZ)
                ) == FrustumIntersection.INSIDE) break;
                if (totalOffset >= maxOffset) break;
                step = Math.min(step, maxOffset - totalOffset);
                this.camX -= this.viewVector.x() * step;
                this.camY -= this.viewVector.y() * step;
                this.camZ -= this.viewVector.z() * step;
                totalOffset += step;
                step *= CUBE_STEP_GROWTH;
            }
        }
        return (Frustum) (Object) this;
    }
}

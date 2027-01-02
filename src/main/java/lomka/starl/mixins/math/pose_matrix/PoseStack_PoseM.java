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

package lomka.starl.mixins.math.pose_matrix;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.MatrixUtil;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
//? if >=1.21.6 {
import org.joml.Quaternionfc;
//?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import lomka.starl.common.pose.NativePose;

/** Matrix mulPose, quaternion rotate, and normal-matrix calculations without temporary matrices. */
//? if >=1.21.6 {
@Mixin(PoseStack.Pose.class)
public abstract class PoseStack_PoseM {

    @Shadow @Final private Matrix4f pose;
    @Shadow @Final private Matrix3f normal;

    @Shadow private void computeNormalMatrix() {}

    /**
     * @author Starlev
     * @reason Multiplies the normal matrix directly without allocating a temporary Matrix3f on the orthonormal path.
     */
    @Overwrite
    public void mulPose(Matrix4fc m) {
        int props = m.properties();
        if ((props & Matrix4fc.PROPERTY_IDENTITY) != 0) {
            return;
        }
        if ((props & Matrix4fc.PROPERTY_TRANSLATION) != 0) {
            this.pose.translate(m.m30(), m.m31(), m.m32());
            return;
        }
        this.pose.mul(m);
        //? if >=26.1 {
        /*if ((props & Matrix4fc.PROPERTY_ORTHONORMAL) != 0) {*/
        //? } else {
        if ((props & Matrix4fc.PROPERTY_ORTHONORMAL) != 0 || MatrixUtil.isOrthonormal(m)) {
        //? }
            NativePose.multiplyNormal(this.normal, m);
        } else {
            this.computeNormalMatrix();
        }
    }

    /**
     * @author Starlev
     * @reason Covers PoseStack.mulPose(q) (1.21.6-26.2), PoseStack.rotate(q) (26.3+), and direct Pose.rotate(q) callers with shared 3x3 math.
     */
    @Overwrite
    public void rotate(Quaternionfc q) {
        NativePose.mulPose(this.pose, this.normal, q);
    }
}
//?} else if >=1.21 && <1.21.6 {
/*@Mixin(PoseStack.class)
public abstract class PoseStack_PoseM {

    @Shadow @Final private java.util.Deque<PoseStack.Pose> poseStack;

    // @author Starlev - Multiplies or inverts-and-transposes the normal matrix in place without temporary Matrix3f allocations.
    @Overwrite
    public void mulPose(Matrix4f m) {
        int props = m.properties();
        if ((props & org.joml.Matrix4fc.PROPERTY_IDENTITY) != 0) {
            return;
        }
        PoseStack.Pose pose = this.poseStack.getLast();
        if ((props & org.joml.Matrix4fc.PROPERTY_TRANSLATION) != 0) {
            pose.pose().translate(m.m30(), m.m31(), m.m32());
            return;
        }
        pose.pose().mul(m);
        if ((props & org.joml.Matrix4fc.PROPERTY_ORTHONORMAL) != 0 || MatrixUtil.isOrthonormal(m)) {
            NativePose.multiplyNormal(pose.normal(), m);
        } else {
            NativePose.normal(pose.pose(), pose.normal());
            pose.trustedNormals = false;
        }
    }
}
*///?}

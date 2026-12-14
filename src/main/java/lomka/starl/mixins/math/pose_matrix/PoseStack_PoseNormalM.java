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
import lomka.starl.common.pose.NativePose;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(PoseStack.Pose.class)
public abstract class PoseStack_PoseNormalM {

    @Shadow @Final private Matrix4f pose;
    @Shadow @Final private Matrix3f normal;

    @Shadow private boolean trustedNormals;

    /**
     * @author Starlev
     * @reason Compute the inverse-transpose directly in the existing normal matrix.
     */
    @Overwrite
    //? if >=1.21.6 {
    private void computeNormalMatrix() {
    //?} else {
    /*void computeNormalMatrix() {*/
    //?}
        NativePose.normal(this.pose, this.normal);
        this.trustedNormals = false;
    }
}

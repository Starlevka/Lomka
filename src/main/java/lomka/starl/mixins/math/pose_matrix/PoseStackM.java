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
//? if <1.19.3 {
/*import com.mojang.math.Matrix3f;
import com.mojang.math.Matrix4f;
import com.mojang.math.Quaternion;
*///?} else {
import lomka.starl.common.pose.NativePose;
//?}
//? if >=1.21.6 {
import org.joml.Quaternionfc;
//?} else {
/*import org.joml.Quaternionf;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
//? if <1.19.3 {
/*import org.spongepowered.asm.mixin.Unique;
*///?}

/** Quaternion pose rotation fast path. */
@Mixin(PoseStack.class)
public abstract class PoseStackM {

    //? if >=1.21.6 {
    @Shadow public abstract PoseStack.Pose last();
    //?} else {
    /*@Shadow @org.spongepowered.asm.mixin.Final private java.util.Deque<PoseStack.Pose> poseStack;
    *///?}

    //? if <1.19.3 {
    /*@Unique private Matrix4f lomka$scratch4;
    @Unique private Matrix3f lomka$scratch3;
    *///?}

    /**
     * @author Starlev
     * @reason Pure X/Y/Z quaternions (Axis.XP/YP/ZP path) recover sin/cos via double-angle identities sin(θ)=2xw, cos(θ)=w²-x².
     */
    //? if <1.19.3 {
    /*@Overwrite
    public void mulPose(Quaternion q) {
        PoseStack.Pose pose = this.poseStack.getLast();
        Matrix4f scratch4 = this.lomka$scratch4;
        if (scratch4 == null) {
            this.lomka$scratch4 = scratch4 = new Matrix4f();
        }
        scratch4.setIdentity();
        scratch4.multiply(q);
        pose.pose().multiply(scratch4);
        Matrix3f scratch3 = this.lomka$scratch3;
        if (scratch3 == null) {
            this.lomka$scratch3 = scratch3 = new Matrix3f();
        }
        scratch3.setIdentity();
        scratch3.mul(q);
        pose.normal().mul(scratch3);
    }
    *///?} else if >=1.21.6 {
    @Overwrite
    public void mulPose(Quaternionfc q) {
        PoseStack.Pose pose = this.last();
        NativePose.mulPose(pose.pose(), pose.normal(), q);
    }
    //?} else {
    /*@Overwrite
    public void mulPose(Quaternionf q) {
        PoseStack.Pose pose = this.poseStack.getLast();
        NativePose.mulPose(pose.pose(), pose.normal(), q);
    }
    *///?}

}
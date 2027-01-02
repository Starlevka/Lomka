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
import java.util.Deque;
import lomka.starl.common.pose.NativePose;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/** Quaternion pose rotation fast path for {@code 1.19.3–1.21.5} ({@code >=1.21.6} hooks {@code Pose.rotate} directly). */
@Mixin(PoseStack.class)
public abstract class PoseStackM {

    @Shadow @Final private Deque<PoseStack.Pose> poseStack;

    /**
     * @author Starlev
     * @reason Pure X/Y/Z quaternions recover sin/cos via double-angle identities without general 3x3 rotation math.
     */
    @Overwrite
    public void mulPose(Quaternionf q) {
        PoseStack.Pose pose = this.poseStack.getLast();
        NativePose.mulPose(pose.pose(), pose.normal(), q);
    }
}
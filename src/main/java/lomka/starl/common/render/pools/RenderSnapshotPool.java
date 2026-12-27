//? if >=1.21.9 {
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

package lomka.starl.common.render.pools;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Bounded per-frame pools for PoseStack.Pose and Matrix4f snapshots. */
public final class RenderSnapshotPool {

    private static final int MAX_POOL_SIZE = 4096;

    // Polydium's MixinSubmitPosePool wraps SubmitNodeCollection.submitModel with a global static pool.
    // Sharing PoseStack.Pose instances between both pools lets non-model submits overwrite model poses.
    public static final boolean DELEGATE_SUBMIT_MODEL = hasPolydiumSubmitPosePool();

    private static boolean hasPolydiumSubmitPosePool() {
        ClassLoader cl = RenderSnapshotPool.class.getClassLoader();
        return cl != null && cl.getResource("org/polyfrost/polydium/client/perf/SubmitPosePool.class") != null;
    }

    private RenderSnapshotPool() {}

    public static final class Pose {
        private final List<PoseStack.Pose> pool = new ArrayList<>();
        private int inUse;

        public PoseStack.Pose acquire(PoseStack.Pose source) {
            if (this.inUse < this.pool.size()) {
                PoseStack.Pose pose = this.pool.get(this.inUse++);
                pose.set(source);
                return pose;
            }
            PoseStack.Pose pose = source.copy();
            if (this.pool.size() < MAX_POOL_SIZE) {
                this.pool.add(pose);
            }
            this.inUse++;
            return pose;
        }

        public void reset() {
            this.inUse = 0;
        }
    }

    public static final class Matrix {
        private final List<Matrix4f> pool = new ArrayList<>();
        private int inUse;

        public Matrix4f acquire(Matrix4fc source) {
            if (this.inUse < this.pool.size()) {
                Matrix4f matrix = this.pool.get(this.inUse++);
                matrix.set(source);
                return matrix;
            }
            Matrix4f matrix = new Matrix4f(source);
            if (this.pool.size() < MAX_POOL_SIZE) {
                this.pool.add(matrix);
            }
            this.inUse++;
            return matrix;
        }

        public void reset() {
            this.inUse = 0;
        }
    }
}
//? }
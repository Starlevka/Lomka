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

package lomka.starl.mixins.alloc.render.submit_pools;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import lomka.starl.common.render.pools.ISubmitNodePools;
import lomka.starl.common.render.pools.RenderSnapshotPool;
import net.minecraft.client.renderer.SubmitNodeCollection;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reuses the pose and matrix snapshots stored by a render-order collection. */
@Mixin(SubmitNodeCollection.class)
public abstract class SubmitNodeCollectionM implements ISubmitNodePools {

    @Unique private RenderSnapshotPool.Pose lomka$posePool;
    @Unique private RenderSnapshotPool.Matrix lomka$matrixPool;

    @Unique
    private PoseStack.Pose lomka$acquirePose(PoseStack.Pose source) {
        RenderSnapshotPool.Pose pool = this.lomka$posePool;
        if (pool == null) {
            this.lomka$posePool = pool = new RenderSnapshotPool.Pose();
        }
        return pool.acquire(source);
    }

    @Unique
    private Matrix4f lomka$acquireMatrix(Matrix4fc source) {
        RenderSnapshotPool.Matrix pool = this.lomka$matrixPool;
        if (pool == null) {
            this.lomka$matrixPool = pool = new RenderSnapshotPool.Matrix();
        }
        return pool.acquire(source);
    }

    @Unique
    @Override
    public void lomka$resetPools() {
        if (this.lomka$posePool != null) {
            this.lomka$posePool.reset();
        }
        if (this.lomka$matrixPool != null) {
            this.lomka$matrixPool.reset();
        }
    }

    //? if <26.2 {
    @Inject(method = "clear", at = @At("HEAD"))
    private void lomka$resetPoolsOnClear(CallbackInfo ci) {
        this.lomka$resetPools();
    }
    //?}

    @WrapOperation(
        method = "submitFlame",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;copy()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;")
    )
    private PoseStack.Pose lomka$flamePose(PoseStack.Pose source, Operation<PoseStack.Pose> original) {
        return this.lomka$acquirePose(source);
    }

    @WrapOperation(
        method = "submitModel",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;copy()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;")
    )
    private PoseStack.Pose lomka$modelPose(PoseStack.Pose source, Operation<PoseStack.Pose> original) {
        if (RenderSnapshotPool.DELEGATE_SUBMIT_MODEL) {
            return original.call(source);
        }
        return this.lomka$acquirePose(source);
    }

    //? if <26.2 {
    @WrapOperation(
        method = "submitModelPart",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;copy()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;")
    )
    private PoseStack.Pose lomka$modelPartPose(PoseStack.Pose source, Operation<PoseStack.Pose> original) {
        return this.lomka$acquirePose(source);
    }
    //?}

    //? if <26.1 {
    @WrapOperation(
        method = "submitBlock",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;copy()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;")
    )
    private PoseStack.Pose lomka$blockPose(PoseStack.Pose source, Operation<PoseStack.Pose> original) {
        return this.lomka$acquirePose(source);
    }
    //?}

    @WrapOperation(
        method = "submitBlockModel",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;copy()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;")
    )
    private PoseStack.Pose lomka$blockModelPose(PoseStack.Pose source, Operation<PoseStack.Pose> original) {
        return this.lomka$acquirePose(source);
    }

    @WrapOperation(
        method = "submitItem",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;copy()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;")
    )
    private PoseStack.Pose lomka$itemPose(PoseStack.Pose source, Operation<PoseStack.Pose> original) {
        return this.lomka$acquirePose(source);
    }

    //? if >=26.1 {
    /*@WrapOperation(
        method = "submitBreakingBlockModel",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;copy()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;")
    )
    private PoseStack.Pose lomka$breakingBlockModelPose(PoseStack.Pose source, Operation<PoseStack.Pose> original) {
        return this.lomka$acquirePose(source);
    }
    *///?}

    //? if >=26.2 {
    /*@WrapOperation(
        method = "submitShapeOutline",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;copy()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;")
    )
    private PoseStack.Pose lomka$shapeOutlinePose(PoseStack.Pose source, Operation<PoseStack.Pose> original) {
        return this.lomka$acquirePose(source);
    }

    @WrapOperation(
        method = "submitCustomGeometry",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;copy()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;")
    )
    private PoseStack.Pose lomka$customGeometryPose(PoseStack.Pose source, Operation<PoseStack.Pose> original) {
        return this.lomka$acquirePose(source);
    }
    *///?}

    //? if >=26.3 {
    /*@WrapOperation(
        method = "submitCrumblingOverlay",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;copy()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;")
    )
    private PoseStack.Pose lomka$crumblingOverlayPose(PoseStack.Pose source, Operation<PoseStack.Pose> original) {
        return this.lomka$acquirePose(source);
    }
    *///?}

    //? if <1.21.11 {
    /*@WrapOperation(
        method = "submitHitbox",
        at = @At(value = "NEW", target = "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;", remap = false)
    )
    private Matrix4f lomka$hitboxMatrix(Matrix4fc source, Operation<Matrix4f> original) {
        return this.lomka$acquireMatrix(source);
    }
    *///?}

    @WrapOperation(
        method = "submitShadow",
        at = @At(value = "NEW", target = "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;", remap = false)
    )
    private Matrix4f lomka$shadowMatrix(Matrix4fc source, Operation<Matrix4f> original) {
        return this.lomka$acquireMatrix(source);
    }

    //? if >=26.3 {
    /*@WrapOperation(
        method = "submitTextPart",
        at = @At(value = "NEW", target = "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;", remap = false)
    )
    private Matrix4f lomka$textPartMatrix(Matrix4fc source, Operation<Matrix4f> original) {
        return this.lomka$acquireMatrix(source);
    }
    *///?} else {
    @WrapOperation(
        method = "submitText",
        at = @At(value = "NEW", target = "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;", remap = false)
    )
    private Matrix4f lomka$textMatrix(Matrix4fc source, Operation<Matrix4f> original) {
        return this.lomka$acquireMatrix(source);
    }
    //?}

    @WrapOperation(
        method = "submitLeash",
        at = @At(value = "NEW", target = "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;", remap = false)
    )
    private Matrix4f lomka$leashMatrix(Matrix4fc source, Operation<Matrix4f> original) {
        return this.lomka$acquireMatrix(source);
    }

    @WrapOperation(
        method = "submitMovingBlock",
        at = @At(value = "NEW", target = "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;", remap = false)
    )
    private Matrix4f lomka$movingBlockMatrix(Matrix4fc source, Operation<Matrix4f> original) {
        return this.lomka$acquireMatrix(source);
    }

    //? if >=26.2 {
    /*@WrapOperation(
        method = "submitNameTag",
        at = @At(value = "NEW", target = "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;", remap = false)
    )
    private Matrix4f lomka$nameTagMatrix(Matrix4fc source, Operation<Matrix4f> original) {
        return this.lomka$acquireMatrix(source);
    }
    *///?}
}
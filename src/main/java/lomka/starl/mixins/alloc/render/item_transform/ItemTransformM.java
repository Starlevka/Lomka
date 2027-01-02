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

package lomka.starl.mixins.alloc.render.item_transform;

import com.mojang.blaze3d.vertex.PoseStack;
//? if >=26.1 {
/*import net.minecraft.client.resources.model.cuboid.ItemTransform;*/
//?} else {
import net.minecraft.client.renderer.block.model.ItemTransform;
//?}
import org.joml.Quaternionf;
//? if >=1.21.6 {
import org.joml.Vector3fc;
//?} else {
/*import org.joml.Vector3f;*/
//?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lazily caches per-hand rotation {@link Quaternionf} instances on {@link ItemTransform} via a
 * {@code volatile} immutable pair and skips zero-angle rotations without overwriting {@code apply}.
 */
@Mixin(ItemTransform.class)
public abstract class ItemTransformM {

    @Shadow @Final public static ItemTransform NO_TRANSFORM;
    //? if >=1.21.6 {
    @Shadow @Final private Vector3fc rotation;
    @Shadow @Final private Vector3fc translation;
    @Shadow @Final private Vector3fc scale;
    //?} else {
    /*@Shadow @Final public Vector3f rotation;
    @Shadow @Final public Vector3f translation;
    @Shadow @Final public Vector3f scale;*/
    //?}

    @Unique
    private static final class Lomka$QuatCache {
        final float x, y, z;
        final Quaternionf right, left;

        Lomka$QuatCache(float x, float y, float z, Quaternionf right, Quaternionf left) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.right = right;
            this.left = left;
        }
    }

    @Unique private volatile Lomka$QuatCache lomka$cache;

    @Unique
    private Quaternionf lomka$getRotation(boolean leftHand) {
        float rx = this.rotation.x();
        float ry = this.rotation.y();
        float rz = this.rotation.z();
        if (rx == 0.0F && ry == 0.0F && rz == 0.0F) {
            return null;
        }
        if (Float.isNaN(rx) || Float.isNaN(ry) || Float.isNaN(rz)) {
            return new Quaternionf().rotationXYZ(
                rx * 0.017453292F,
                (leftHand ? -ry : ry) * 0.017453292F,
                (leftHand ? -rz : rz) * 0.017453292F
            );
        }
        Lomka$QuatCache cache = this.lomka$cache;
        if (cache == null || cache.x != rx || cache.y != ry || cache.z != rz) {
            Quaternionf quat = new Quaternionf().rotationXYZ(
                rx * 0.017453292F,
                (leftHand ? -ry : ry) * 0.017453292F,
                (leftHand ? -rz : rz) * 0.017453292F
            );
            this.lomka$cache = new Lomka$QuatCache(rx, ry, rz, leftHand ? null : quat, leftHand ? quat : null);
            return quat;
        }
        Quaternionf quat = leftHand ? cache.left : cache.right;
        if (quat == null) {
            quat = new Quaternionf().rotationXYZ(
                rx * 0.017453292F,
                (leftHand ? -ry : ry) * 0.017453292F,
                (leftHand ? -rz : rz) * 0.017453292F
            );
            this.lomka$cache = new Lomka$QuatCache(rx, ry, rz, leftHand ? cache.right : quat, leftHand ? quat : cache.left);
        }
        return quat;
    }

    //? if >=1.21.6 {
    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private void lomka$applyCached(boolean leftHand, PoseStack.Pose pose, CallbackInfo ci) {
        if ((Object) this == NO_TRANSFORM) {
            pose.translate(-0.5F, -0.5F, -0.5F);
            ci.cancel();
            return;
        }
        float tx = leftHand ? -this.translation.x() : this.translation.x();
        pose.translate(tx, this.translation.y(), this.translation.z());
        Quaternionf quat = this.lomka$getRotation(leftHand);
        if (quat != null) {
            pose.rotate(quat);
        }
        pose.scale(this.scale.x(), this.scale.y(), this.scale.z());
        pose.translate(-0.5F, -0.5F, -0.5F);
        ci.cancel();
    }
    //?} else {
    /*@Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private void lomka$applyCached(boolean leftHand, PoseStack poseStack, CallbackInfo ci) {
        if ((Object) this == NO_TRANSFORM) {
            ci.cancel();
            return;
        }
        float tx = leftHand ? -this.translation.x() : this.translation.x();
        poseStack.translate(tx, this.translation.y(), this.translation.z());
        Quaternionf quat = this.lomka$getRotation(leftHand);
        if (quat != null) {
            poseStack.mulPose(quat);
        }
        poseStack.scale(this.scale.x(), this.scale.y(), this.scale.z());
        ci.cancel();
    }*/
    //?}
}

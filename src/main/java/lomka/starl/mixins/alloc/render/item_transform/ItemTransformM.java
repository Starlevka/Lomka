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
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Caches precomputed left- and right-hand rotation {@link Quaternionf} instances on
 * {@link ItemTransform} and skips identity rotations, eliminating per-item {@code Quaternionf}
 * allocations and repeated trigonometric calls during rendering.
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

    @Unique private Quaternionf lomka$rightQuat;
    @Unique private Quaternionf lomka$leftQuat;
    @Unique private boolean lomka$quatInit;
    @Unique private boolean lomka$hasRotation;
    @Unique private float lomka$cachedRx;
    @Unique private float lomka$cachedRy;
    @Unique private float lomka$cachedRz;

    @Unique
    private Quaternionf lomka$getRotation(boolean leftHand) {
        float rx = this.rotation.x();
        float ry = this.rotation.y();
        float rz = this.rotation.z();
        if (!this.lomka$quatInit || rx != this.lomka$cachedRx || ry != this.lomka$cachedRy || rz != this.lomka$cachedRz) {
            this.lomka$cachedRx = rx;
            this.lomka$cachedRy = ry;
            this.lomka$cachedRz = rz;
            this.lomka$hasRotation = rx != 0.0F || ry != 0.0F || rz != 0.0F;
            if (this.lomka$hasRotation) {
                float radX = rx * 0.017453292F;
                float radY = ry * 0.017453292F;
                float radZ = rz * 0.017453292F;
                this.lomka$rightQuat = new Quaternionf().rotationXYZ(radX, radY, radZ);
                this.lomka$leftQuat = new Quaternionf().rotationXYZ(radX, -radY, -radZ);
            } else {
                this.lomka$rightQuat = null;
                this.lomka$leftQuat = null;
            }
            this.lomka$quatInit = true;
        }
        return this.lomka$hasRotation ? (leftHand ? this.lomka$leftQuat : this.lomka$rightQuat) : null;
    }

    /**
     * @author Starlev
     * @reason Reuses cached rotation quaternions and skips zero-angle rotations.
     */
    @Overwrite
    //? if >=1.21.6 {
    public void apply(boolean leftHand, PoseStack.Pose pose) {
        if ((Object) this == NO_TRANSFORM) {
            pose.translate(-0.5F, -0.5F, -0.5F);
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
    }
    //?} else {
    /*public void apply(boolean leftHand, PoseStack poseStack) {
        if ((Object) this == NO_TRANSFORM) {
            return;
        }
        float tx = leftHand ? -this.translation.x() : this.translation.x();
        poseStack.translate(tx, this.translation.y(), this.translation.z());
        Quaternionf quat = this.lomka$getRotation(leftHand);
        if (quat != null) {
            poseStack.mulPose(quat);
        }
        poseStack.scale(this.scale.x(), this.scale.y(), this.scale.z());
    }*/
    //?}
}

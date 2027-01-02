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

package lomka.starl.mixins.alloc.render.display_entity;

//? if >=1.21.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//?} else {
/*import org.spongepowered.asm.mixin.injection.Redirect;*/
//?}
import net.minecraft.client.renderer.entity.DisplayRenderer;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DisplayRenderer.class)
public abstract class DisplayRendererM {

    @Unique private static final ThreadLocal<Quaternionf> lomka$SCRATCH_ORIENTATION = ThreadLocal.withInitial(Quaternionf::new);

    /*
     * Serves the billboarding quaternion from a reusable scratch instead of allocating one per
     * display entity per frame. Vanilla passes new Quaternionf() into calculateOrientation purely
     * as a write target: every branch of that switch does quaternionf.rotationYXZ(...) and
     * returns `this`, and the returned object is only read by mulPose/rotate, which multiply
     * it into the pose and the normal matrix without storing it. rotationYXZ assigns rather
     * than accumulating, so no state carries between calls and a shared instance is sound.
     * Uncontested: the only mod that mixes into DisplayRenderer is Axiom, and it redirects
     * Display#renderState inside extractRenderState, a different method.
     */
    //? if <1.21 {
    /*@Redirect(
            method = "calculateOrientation",
            at = @At(value = "NEW", target = "org/joml/Quaternionf")
    )
    private Quaternionf lomka$reuseOrientation() {
        return lomka$SCRATCH_ORIENTATION.get();
    }
    *///? } else if <1.21.4 {
    /*@Redirect(
            method = "render",
            at = @At(value = "NEW", target = "org/joml/Quaternionf")
    )
    private Quaternionf lomka$reuseOrientation() {
        return lomka$SCRATCH_ORIENTATION.get();
    }
    *///? } else if <1.21.9 {
    /*@WrapOperation(
            method = "render",
            at = @At(value = "NEW", target = "()Lorg/joml/Quaternionf;")
    )
    private Quaternionf lomka$reuseOrientation(Operation<Quaternionf> original) {
        return lomka$SCRATCH_ORIENTATION.get();
    }
    *///? } else {
    @WrapOperation(
            method = "submit",
            at = @At(value = "NEW", target = "()Lorg/joml/Quaternionf;")
    )
    private Quaternionf lomka$reuseOrientation(Operation<Quaternionf> original) {
        return lomka$SCRATCH_ORIENTATION.get();
    }
    //?}
}

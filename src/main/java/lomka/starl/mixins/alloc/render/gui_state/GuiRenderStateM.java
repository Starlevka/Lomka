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

package lomka.starl.mixins.alloc.render.gui_state;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import lomka.starl.common.render.gui.IGuiRenderNode;
//? if >=26.1 {
/*import net.minecraft.client.renderer.state.gui.GuiRenderState;*/
//?} else {
import net.minecraft.client.gui.render.state.GuiRenderState;
//?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pools {@link GuiRenderState.Node} stratum trees across frames so {@link GuiRenderState#reset()}
 * does not discard and reallocate every GUI node and backing {@link ArrayList} each frame.
 */
@Mixin(GuiRenderState.class)
public abstract class GuiRenderStateM {

    @Unique private static final int LOMKA_MAX_POOLED_STRATA = 16;

    @Shadow @Final private List<GuiRenderState.Node> strata;
    @Shadow private GuiRenderState.Node current;

    @Unique private ArrayList<GuiRenderState.Node> lomka$stratumPool;
    @Unique private int lomka$poolCursor;

    @Inject(method = "reset", at = @At(value = "INVOKE", target = "Ljava/util/List;clear()V"))
    private void lomka$recycleStrata(CallbackInfo ci) {
        if (this.lomka$stratumPool == null) {
            this.lomka$stratumPool = new ArrayList<>();
        }
        int count = this.strata.size();
        for (int i = 0; i < count; i++) {
            GuiRenderState.Node root = this.strata.get(i);
            if (i < LOMKA_MAX_POOLED_STRATA) {
                ((IGuiRenderNode) (Object) root).lomka$clearChain(0);
                if (i >= this.lomka$stratumPool.size()) {
                    this.lomka$stratumPool.add(root);
                } else {
                    this.lomka$stratumPool.set(i, root);
                }
            }
        }
        this.lomka$poolCursor = 0;
    }

    @WrapOperation(
        method = "nextStratum",
        at = @At(
            value = "NEW",
            //? if >=26.1 {
            /*target = "(Lnet/minecraft/client/renderer/state/gui/GuiRenderState$Node;)Lnet/minecraft/client/renderer/state/gui/GuiRenderState$Node;"*/
            //?} else {
            target = "(Lnet/minecraft/client/gui/render/state/GuiRenderState$Node;)Lnet/minecraft/client/gui/render/state/GuiRenderState$Node;"
            //?}
        )
    )
    private GuiRenderState.Node lomka$reuseRootNode(GuiRenderState.Node parent, Operation<GuiRenderState.Node> original) {
        if (parent == null && this.lomka$stratumPool != null && this.lomka$poolCursor < this.lomka$stratumPool.size()) {
            return this.lomka$stratumPool.get(this.lomka$poolCursor++);
        }
        return original.call(parent);
    }

    @WrapOperation(
        method = "up",
        at = @At(
            value = "NEW",
            //? if >=26.1 {
            /*target = "(Lnet/minecraft/client/renderer/state/gui/GuiRenderState$Node;)Lnet/minecraft/client/renderer/state/gui/GuiRenderState$Node;"*/
            //?} else {
            target = "(Lnet/minecraft/client/gui/render/state/GuiRenderState$Node;)Lnet/minecraft/client/gui/render/state/GuiRenderState$Node;"
            //?}
        )
    )
    private GuiRenderState.Node lomka$reuseChildNode(GuiRenderState.Node parent, Operation<GuiRenderState.Node> original) {
        if (parent == this.current && parent != null) {
            Object recycled = ((IGuiRenderNode) (Object) parent).lomka$takeRecycledUp();
            if (recycled != null) {
                return (GuiRenderState.Node) recycled;
            }
        }
        return original.call(parent);
    }
}

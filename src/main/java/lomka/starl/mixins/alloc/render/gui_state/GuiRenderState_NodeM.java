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

import java.util.List;
import lomka.starl.common.render.gui.IGuiRenderNode;
//? if >=26.1 {
/*import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;*/
//?} else {
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.gui.render.state.GuiItemRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.GuiTextRenderState;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Recycles {@link GuiRenderState.Node} chains and their backing {@link List}s across frames
 * without mutating the {@code final parent} link or exposing inactive {@code up} nodes.
 */
@Mixin(GuiRenderState.Node.class)
public abstract class GuiRenderState_NodeM implements IGuiRenderNode {

    @Unique private static final int LOMKA_MAX_POOLED_DEPTH = 32;

    @Shadow public GuiRenderState.Node up;
    //? if <1.21.9 {
    /*@Shadow public GuiRenderState.Node down;*/
    //?}
    @Shadow public List<GuiElementRenderState> elementStates;
    @Shadow public List<GuiElementRenderState> glyphStates;
    @Shadow public List<GuiItemRenderState> itemStates;
    @Shadow public List<GuiTextRenderState> textStates;
    @Shadow public List<PictureInPictureRenderState> picturesInPictureStates;

    @Unique private GuiRenderState.Node lomka$recycledUp;

    @Override
    @Unique
    public void lomka$clearChain(int depth) {
        if (this.elementStates != null) {
            this.elementStates.clear();
        }
        if (this.glyphStates != null) {
            this.glyphStates.clear();
        }
        if (this.itemStates != null) {
            this.itemStates.clear();
        }
        if (this.textStates != null) {
            this.textStates.clear();
        }
        if (this.picturesInPictureStates != null) {
            this.picturesInPictureStates.clear();
        }
        //? if <1.21.9 {
        /*this.down = null;*/
        //?}
        GuiRenderState.Node child = this.up;
        if (child != null) {
            this.up = null;
            if (depth < LOMKA_MAX_POOLED_DEPTH) {
                ((IGuiRenderNode) (Object) child).lomka$clearChain(depth + 1);
                this.lomka$recycledUp = child;
            } else {
                this.lomka$recycledUp = null;
            }
        }
    }

    @Override
    @Unique
    public Object lomka$takeRecycledUp() {
        GuiRenderState.Node child = this.lomka$recycledUp;
        this.lomka$recycledUp = null;
        return child;
    }
}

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

import java.util.Comparator;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
//? if >=26.1 {
/*import net.minecraft.client.renderer.state.gui.GuiElementRenderState;*/
//?} else {
import net.minecraft.client.gui.render.state.GuiElementRenderState;
//?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces {@link GuiRenderer}'s boxing {@code Comparator.comparing(...)} chain with a flat
 * primitive comparator using {@link Integer#compare(int, int)}.
 */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererM {

    @Shadow @Final @Mutable
    private static Comparator<GuiElementRenderState> ELEMENT_SORT_COMPARATOR;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void lomka$replaceElementComparator(CallbackInfo ci) {
        ELEMENT_SORT_COMPARATOR = (a, b) -> {
            ScreenRectangle sa = a.scissorArea();
            ScreenRectangle sb = b.scissorArea();
            if (sa != sb) {
                if (sa == null) {
                    return -1;
                }
                if (sb == null) {
                    return 1;
                }
                int c = Integer.compare(sa.top(), sb.top());
                if (c != 0) {
                    return c;
                }
                c = Integer.compare(sa.bottom(), sb.bottom());
                if (c != 0) {
                    return c;
                }
                c = Integer.compare(sa.left(), sb.left());
                if (c != 0) {
                    return c;
                }
                c = Integer.compare(sa.right(), sb.right());
                if (c != 0) {
                    return c;
                }
            }
            int c = Integer.compare(a.pipeline().getSortKey(), b.pipeline().getSortKey());
            if (c != 0) {
                return c;
            }
            TextureSetup ta = a.textureSetup();
            TextureSetup tb = b.textureSetup();
            if (ta == tb) {
                return 0;
            }
            if (ta == null) {
                return -1;
            }
            if (tb == null) {
                return 1;
            }
            return Integer.compare(ta.getSortKey(), tb.getSortKey());
        };
    }
}
